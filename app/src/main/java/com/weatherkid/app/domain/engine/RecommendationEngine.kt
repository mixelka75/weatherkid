package com.weatherkid.app.domain.engine

import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.ClothingCategory.BEANIE
import com.weatherkid.app.domain.model.ClothingCategory.FLEECE
import com.weatherkid.app.domain.model.ClothingCategory.JACKET
import com.weatherkid.app.domain.model.ClothingCategory.LONGSLEEVE
import com.weatherkid.app.domain.model.ClothingCategory.MITTENS
import com.weatherkid.app.domain.model.ClothingCategory.OVERALL
import com.weatherkid.app.domain.model.ClothingCategory.PANTS
import com.weatherkid.app.domain.model.ClothingCategory.PUFFER
import com.weatherkid.app.domain.model.ClothingCategory.RAINCOAT
import com.weatherkid.app.domain.model.ClothingCategory.RAIN_BOOTS
import com.weatherkid.app.domain.model.ClothingCategory.SANDALS
import com.weatherkid.app.domain.model.ClothingCategory.SCARF
import com.weatherkid.app.domain.model.ClothingCategory.SHORTS
import com.weatherkid.app.domain.model.ClothingCategory.SNEAKERS
import com.weatherkid.app.domain.model.ClothingCategory.SNOW_PANTS
import com.weatherkid.app.domain.model.ClothingCategory.SUN_HAT
import com.weatherkid.app.domain.model.ClothingCategory.SWEATER
import com.weatherkid.app.domain.model.ClothingCategory.THERMAL
import com.weatherkid.app.domain.model.ClothingCategory.TSHIRT
import com.weatherkid.app.domain.model.ClothingCategory.WINDBREAKER
import com.weatherkid.app.domain.model.ClothingCategory.WINTER_BOOTS
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.Feedback
import com.weatherkid.app.domain.model.Layer
import com.weatherkid.app.domain.model.MissingItem
import com.weatherkid.app.domain.model.OutfitSlot
import com.weatherkid.app.domain.model.Personalization
import com.weatherkid.app.domain.model.PrecipKind
import com.weatherkid.app.domain.model.Reason
import com.weatherkid.app.domain.model.ReasonKind
import com.weatherkid.app.domain.model.Recommendation
import com.weatherkid.app.domain.model.Replacement
import com.weatherkid.app.domain.model.SlotRequirement
import com.weatherkid.app.domain.model.WalkPoint
import com.weatherkid.app.domain.model.WeatherAssessment
import com.weatherkid.app.domain.model.WeatherSnapshot
import com.weatherkid.app.domain.model.formatSigned
import com.weatherkid.app.domain.model.formatTemp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Детерминированный алгоритм рекомендаций (раздел 4.3): погода → персональная поправка →
 * набор слоёв → конкретные вещи из доступных → проверка полноты → объяснения.
 * Каждое сработавшее правило оставляет [Reason], поэтому любое решение можно объяснить.
 */
class RecommendationEngine @Inject constructor(
    private val assessor: WeatherAssessor,
    private val comfort: ComfortProfileCalculator,
) {

    fun recommend(
        snapshot: WeatherSnapshot,
        date: LocalDate,
        child: ChildProfile,
        items: List<ClothingItem>,
        feedback: List<Feedback>,
        today: LocalDate,
    ): Recommendation {
        val assessment = assessor.assess(snapshot, date, child)
        val personalization = comfort.personalize(child, feedback, today, assessment.worst.effective)
        return recommend(assessment, personalization, child, items)
    }

    fun recommend(
        a: WeatherAssessment,
        p: Personalization,
        child: ChildProfile,
        items: List<ClothingItem>,
    ): Recommendation {
        val wardrobe = items.filter { it.childId == child.id }
        val neutral = requirements(a, p.neutral(), child).associateBy { it.layer }
        val reqs = requirements(a, p, child).map { it.withPersonalReason(neutral[it.layer], p, child) }

        // Верх выбираем первым: комбинезон закрывает и низ.
        val outerReq = reqs.firstOrNull { it.layer == Layer.OUTER }
        val outerItem = outerReq?.let { pick(it, wardrobe, a.date) }
        val outerCategory = outerItem?.category ?: outerReq?.preferred?.first()
        val overall = outerCategory == OVERALL

        val slots = mutableListOf<OutfitSlot>()
        val missing = mutableListOf<MissingItem>()
        for (req in reqs) {
            if (req.layer == Layer.BOTTOM && overall) continue
            val item = if (req.layer == Layer.OUTER) outerItem else pick(req, wardrobe, a.date)
            val slotReq = if (req.layer == Layer.OUTER && overall) {
                req.copy(reasons = req.reasons + Reason(ReasonKind.COMBO, "Комбинезон закрывает и верх, и низ"))
            } else req
            slots += buildSlot(slotReq, item)
            if (wardrobe.isNotEmpty()) missingFor(slotReq, item, wardrobe)?.let { missing += it }
        }
        val sorted = slots.sortedBy { it.layer.dressOrder }
        val headline = headline(a)
        return Recommendation(
            date = a.date,
            assessment = a,
            personalization = p,
            dressTemp = a.worst.effective - p.total,
            slots = sorted,
            missing = missing,
            headline = headline,
            verdict = verdict(headline, sorted),
        )
    }

    // ---------- Этап 3: какие слои нужны ----------

    fun requirements(a: WeatherAssessment, p: Personalization, child: ChildProfile): List<SlotRequirement> =
        Layer.entries.mapNotNull { requirement(it, a, p, child, force = false) }

    /** Требование к слою. С [force] возвращает требование, даже если по погоде слой не нужен. */
    fun requirement(layer: Layer, a: WeatherAssessment, p: Personalization, child: ChildProfile, force: Boolean): SlotRequirement? {
        val t = a.worst.effective - p.total - (p.layerBias[layer] ?: 0.0)
        val wet = a.precip != PrecipKind.NONE
        val snowy = a.precip == PrecipKind.SNOW || a.precip == PrecipKind.SLEET
        val windy = a.maxWind >= WINDY
        val wind = "${a.maxWind.roundToInt()} м/с"
        val felt = formatTemp(a.worst.effective)
        val tempReason = Reason(ReasonKind.TEMPERATURE, "Ощущается $felt ${phrase(a.worst)}")
        val precipReason = Reason(ReasonKind.PRECIPITATION, "Возможен ${a.precip.title} (${a.precipProbability}%)")

        return when (layer) {
            Layer.BASE -> {
                val pref = when {
                    t >= 20 -> listOf(TSHIRT, LONGSLEEVE)
                    t >= 6 -> listOf(LONGSLEEVE, TSHIRT, THERMAL)
                    else -> listOf(THERMAL, LONGSLEEVE)
                }
                val reason = when (pref.first()) {
                    THERMAL -> Reason(ReasonKind.TEMPERATURE, "Термослой удержит тепло: ощущается $felt")
                    TSHIRT -> Reason(ReasonKind.TEMPERATURE, "Тепло: днём до ${formatTemp(a.warmest.effective)}")
                    else -> Reason(ReasonKind.TEMPERATURE, "Базовый слой: ощущается $felt")
                }
                SlotRequirement(Layer.BASE, t, pref, reasons = listOf(reason))
            }

            Layer.MID -> {
                if (t >= 14 && !force) return null
                val pref = if (t < -6) listOf(SWEATER, FLEECE) else listOf(FLEECE, SWEATER)
                val reasons = buildList {
                    add(Reason(ReasonKind.TEMPERATURE, "Дополнительный слой: ощущается $felt"))
                    if (a.spread >= 6) {
                        val warm = a.warmest
                        add(Reason(ReasonKind.SPREAD, "${warm.label} ${formatTemp(warm.effective)}, ${a.worst.label.lowercase()} $felt — в тепле можно снять"))
                    }
                }
                SlotRequirement(Layer.MID, t, pref, reasons = reasons)
            }

            Layer.OUTER -> {
                val pref = when {
                    t >= 18 -> when {
                        wet -> listOf(RAINCOAT, WINDBREAKER)
                        windy -> listOf(WINDBREAKER, RAINCOAT)
                        else -> null
                    }
                    t >= 10 -> if (wet) listOf(RAINCOAT, JACKET, WINDBREAKER) else listOf(WINDBREAKER, JACKET)
                    t >= -4 -> if (wet && t >= 6) listOf(RAINCOAT, JACKET) else listOf(JACKET, OVERALL, PUFFER)
                    else -> if (child.age <= 4) listOf(OVERALL, PUFFER, JACKET) else listOf(PUFFER, OVERALL, JACKET)
                }
                if (pref == null && !force) return null
                val reasons = buildList {
                    if (wet) add(precipReason.copy(text = "${precipReason.text} — нужна непромокаемая"))
                    if (windy) add(Reason(ReasonKind.WIND, "Ветер $wind — нужна ветрозащита"))
                    add(tempReason)
                }
                SlotRequirement(Layer.OUTER, t, pref ?: listOf(WINDBREAKER, JACKET), waterproof = wet, windproof = windy || t < 0, reasons = reasons)
            }

            Layer.BOTTOM -> {
                val pref = when {
                    t >= 22 && !wet -> listOf(SHORTS, PANTS)
                    t >= 3 && !snowy -> listOf(PANTS, SNOW_PANTS)
                    else -> listOf(SNOW_PANTS, PANTS)
                }
                val reasons = buildList {
                    if (snowy) add(Reason(ReasonKind.PRECIPITATION, "${a.precip.title.replaceFirstChar { it.uppercase() }} — непромокаемый низ"))
                    add(
                        when (pref.first()) {
                            SHORTS -> Reason(ReasonKind.TEMPERATURE, "Жарко: днём до ${formatTemp(a.warmest.effective)}")
                            else -> tempReason
                        },
                    )
                }
                SlotRequirement(Layer.BOTTOM, t, pref, waterproof = snowy, windproof = t < -5, reasons = reasons)
            }

            Layer.FEET -> {
                val needWater = (wet || a.puddles || p.wetFeet) && t < 21
                val pref = when {
                    t < 3 -> listOf(WINTER_BOOTS, RAIN_BOOTS)
                    needWater -> listOf(RAIN_BOOTS, WINTER_BOOTS, SNEAKERS)
                    t >= 21 -> listOf(SANDALS, SNEAKERS)
                    else -> listOf(SNEAKERS, RAIN_BOOTS)
                }
                val reasons = buildList {
                    if (a.puddles) add(Reason(ReasonKind.PUDDLES, "Осадки и лужи по маршруту"))
                    else if (wet) add(precipReason.copy(text = "${precipReason.text} — непромокаемая обувь"))
                    if (p.wetFeet) add(Reason(ReasonKind.PERSONAL, "Недавно промокли ноги — только непромокаемая"))
                    if (t < 3) add(Reason(ReasonKind.TEMPERATURE, "Холодно ногам: ощущается $felt"))
                    if (isEmpty()) add(tempReason)
                }
                SlotRequirement(Layer.FEET, t, pref, waterproof = needWater || (t < 3 && snowy), reasons = reasons)
            }

            Layer.HEAD -> {
                val pref = when {
                    t < 12 || (windy && t < 16) -> listOf(BEANIE)
                    a.sunny && t >= 18 -> listOf(SUN_HAT)
                    force -> if (t < 16) listOf(BEANIE) else listOf(SUN_HAT)
                    else -> return null
                }
                val reason = when {
                    pref.first() == SUN_HAT -> Reason(ReasonKind.SUN, "Солнце — защищаем голову")
                    windy -> Reason(ReasonKind.WIND, "Ветер $wind — закрываем уши")
                    t < 3 -> Reason(ReasonKind.TEMPERATURE, "Тёплая шапка: ощущается $felt")
                    else -> Reason(ReasonKind.TEMPERATURE, "Тонкая шапка: прохладно, $felt")
                }
                SlotRequirement(Layer.HEAD, t, pref, windproof = windy, reasons = listOf(reason))
            }

            Layer.HANDS -> {
                if (!(t < 4 || (windy && t < 8)) && !force) return null
                val reasons = buildList {
                    if (snowy) add(Reason(ReasonKind.PRECIPITATION, "${a.precip.title.replaceFirstChar { it.uppercase() }} — варежки не должны промокать"))
                    add(Reason(ReasonKind.TEMPERATURE, "Рукам холодно: ощущается $felt"))
                }
                SlotRequirement(Layer.HANDS, t, listOf(MITTENS), waterproof = snowy, windproof = windy, reasons = reasons)
            }

            Layer.NECK -> {
                if (!(t < 1 || (windy && t < 7)) && !force) return null
                val reason = if (windy) Reason(ReasonKind.WIND, "Ветер $wind — закрываем шею") else Reason(ReasonKind.TEMPERATURE, "Закрываем шею: ощущается $felt")
                SlotRequirement(Layer.NECK, t, listOf(SCARF), windproof = windy, reasons = listOf(reason))
            }
        }
    }

    private fun SlotRequirement.withPersonalReason(neutral: SlotRequirement?, p: Personalization, child: ChildProfile): SlotRequirement {
        val tagBias = p.layerBias[layer]
        val reason = when {
            tagBias != null && tagBias > 0 -> Reason(ReasonKind.PERSONAL, "Теплее обычного: недавно ${coldPhrase(layer)}")
            tagBias != null && tagBias < 0 -> Reason(ReasonKind.PERSONAL, "Легче обычного: недавно было жарко")
            else -> {
                val cause = personalCause(p, child) ?: return this
                when {
                    neutral == null && p.personal > 0 -> Reason(ReasonKind.PERSONAL, "+1 слой: $cause")
                    neutral != null && neutral.preferred.first() != preferred.first() ->
                        Reason(ReasonKind.PERSONAL, if (p.personal > 0) "Теплее стандарта: $cause" else "Легче стандарта: $cause")
                    else -> return this
                }
            }
        }
        return copy(reasons = listOf(reason) + reasons)
    }

    fun personalCause(p: Personalization, child: ChildProfile): String? = when {
        p.learnedBias >= 1 -> "${child.name} обычно мёрзнет"
        p.learnedBias <= -1 -> "${child.name} часто бывает жарко"
        p.thermoBias > 0 -> "${child.name} мёрзнет"
        p.thermoBias < 0 -> "${child.name} не любит кутаться"
        else -> null
    }

    private fun coldPhrase(layer: Layer) = when (layer) {
        Layer.HANDS -> "мёрзли руки"
        Layer.FEET -> "мёрзли ноги"
        Layer.NECK -> "продувало шею"
        else -> "было холодно"
    }

    // ---------- Этап 4: конкретные вещи ----------

    /** Штраф несоответствия вещи требованию: 0 — идеально. */
    fun score(item: ClothingItem, req: SlotRequirement): Double {
        val t = req.targetTemp
        var s = 0.0
        if (t < item.minTemp) s += (item.minTemp - t) * 1.6
        if (t > item.maxTemp) s += (t - item.maxTemp) * 1.0
        if (req.waterproof && !item.waterproof) s += 5.0
        if (req.windproof && !item.windproof) s += 2.5
        val idx = req.preferred.indexOf(item.category)
        s += if (idx >= 0) idx * 1.2 else 3.0
        return s
    }

    /** Лучшая доступная вещь; среди почти равных — та, что дольше не надевали (ротация). */
    fun pick(req: SlotRequirement, items: List<ClothingItem>, date: LocalDate): ClothingItem? {
        val scored = items.filter { it.layer == req.layer && it.isAvailable }
            .map { it to score(it, req) }
            .sortedBy { it.second }
        if (scored.isEmpty()) return null
        val best = scored.first().second
        return scored.filter { it.second <= best + ROTATION_TOLERANCE }
            .map { it.first }
            .minWith(
                compareBy<ClothingItem> { it.lastWorn != null && it.lastWorn == date.minusDays(1) }
                    .thenBy { it.lastWorn ?: LocalDate.MIN }
                    .thenBy { it.wornCount },
            )
    }

    /** Альтернативы для замены вручную: тот же слой, от лучшей к худшей. */
    fun alternatives(req: SlotRequirement, items: List<ClothingItem>): List<Pair<ClothingItem, Double>> =
        items.filter { it.layer == req.layer }
            .map { it to score(it, req) }
            .sortedWith(compareBy<Pair<ClothingItem, Double>> { !it.first.isAvailable }.thenBy { it.second })

    fun buildSlot(
        req: SlotRequirement,
        item: ClothingItem?,
        category: ClothingCategory = item?.category ?: req.preferred.first(),
        replacement: Replacement? = null,
        manual: Boolean = false,
    ): OutfitSlot {
        val risk = when {
            item == null -> null
            req.waterproof && !item.waterproof -> "Не непромокаемая — может промокнуть"
            req.targetTemp < item.minTemp - 3 -> "Рассчитана до ${formatSigned(item.minTemp)}° — может быть холодно"
            req.targetTemp > item.maxTemp + 4 -> "Рассчитана до ${formatSigned(item.maxTemp)}° — может быть жарко"
            else -> null
        }
        return OutfitSlot(req.layer, req, item, category, req.reasons, risk, replacement, manual)
    }

    // ---------- Этап 5: проверка полноты ----------

    fun missingFor(req: SlotRequirement, picked: ClothingItem?, wardrobe: List<ClothingItem>): MissingItem? {
        val lacksWater = picked != null && req.waterproof && !picked.waterproof
        if (picked != null && !lacksWater) return null
        val unavailable = wardrobe
            .filter { it.layer == req.layer && !it.isAvailable && (!req.waterproof || it.waterproof) }
            .minByOrNull { score(it, req) }
            ?.takeIf { score(it, req) < 6 }
        return MissingItem(
            layer = req.layer,
            category = req.preferred.first(),
            title = missingTitle(req),
            risk = missingRisk(req),
            unavailable = unavailable,
        )
    }

    private fun missingTitle(req: SlotRequirement) = when (req.layer) {
        Layer.FEET -> if (req.waterproof) "Нет непромокаемой обуви" else "Нет подходящей обуви"
        Layer.OUTER -> if (req.waterproof) "Нет непромокаемой куртки" else "Нет подходящей верхней одежды"
        Layer.HANDS -> if (req.waterproof) "Нет непромокаемых варежек" else "Нет варежек"
        Layer.HEAD -> if (req.preferred.first() == SUN_HAT) "Нет панамы" else "Нет шапки"
        Layer.NECK -> "Нет шарфа"
        Layer.BOTTOM -> if (req.preferred.first() == SNOW_PANTS) "Нет утеплённых штанов" else "Нет подходящих штанов"
        Layer.BASE -> if (req.preferred.first() == THERMAL) "Нет термобелья" else "Нет базового слоя"
        Layer.MID -> "Нет тёплой кофты"
    }

    private fun missingRisk(req: SlotRequirement) = when (req.layer) {
        Layer.FEET -> if (req.waterproof) "Комплект без неё — риск мокрых ног" else "Ногам может быть холодно"
        Layer.OUTER -> if (req.waterproof) "Риск промокнуть на прогулке" else "Может быть холодно"
        Layer.HANDS -> if (req.waterproof) "В снегу варежки быстро промокнут" else "Риск замёрзших рук"
        Layer.HEAD -> "Голова останется без защиты"
        Layer.NECK -> "Шею может продуть"
        Layer.BOTTOM -> "Ногам будет холодно"
        Layer.BASE, Layer.MID -> "Может быть холодно"
    }

    // ---------- Этап 6: вердикт дня ----------

    fun headline(a: WeatherAssessment): String {
        val e = a.worst.effective
        val word = when {
            e <= -15 -> "Сильный мороз"
            e <= -5 -> "Морозно"
            e <= 3 -> "Холодно"
            e <= 10 -> "Прохладно"
            e <= 17 -> "Свежо"
            e <= 24 -> "Тепло"
            else -> "Жарко"
        }
        val mods = buildList {
            if (a.maxWind >= WINDY) add("ветрено")
            when (a.precip) {
                PrecipKind.RAIN -> add("дождливо")
                PrecipKind.SNOW -> add("снежно")
                PrecipKind.SLEET -> add("слякоть")
                PrecipKind.NONE -> if (a.sunny && e > 17) add("солнечно")
            }
        }
        val base = when (mods.size) {
            0 -> word
            1 -> "$word и ${mods[0]}"
            else -> "$word, ${mods.dropLast(1).joinToString(", ")} и ${mods.last()}"
        }
        // При заметном перепаде уточняем, когда именно так: «К вечеру морозно и ветрено».
        return if (a.spread >= 4 && a.points.size > 1) {
            whenPhrase(a.worst).replaceFirstChar { it.uppercase() } + " " + base.replaceFirstChar { it.lowercase() }
        } else base
    }

    fun verdict(headline: String, slots: List<OutfitSlot>): String {
        val outer = slots.firstOrNull { it.layer == Layer.OUTER }
        val mid = slots.firstOrNull { it.layer == Layer.MID }
        val key = if (outer != null) listOfNotNull(outer, mid) else listOfNotNull(
            slots.firstOrNull { it.layer == Layer.BASE },
            slots.firstOrNull { it.layer == Layer.BOTTOM },
        )
        if (key.isEmpty()) return headline
        return "$headline: " + key.joinToString(" + ") { it.category.title.lowercase() }
    }

    companion object {
        const val WINDY = 7.0
        const val ROTATION_TOLERANCE = 0.8
        private val HHMM: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm")

        fun phrase(p: WalkPoint): String {
            val word = when (p.label) {
                "Утро" -> "утром"
                "День" -> "днём"
                else -> "вечером"
            }
            return "$word в ${p.time.format(HHMM)}"
        }

        fun whenPhrase(p: WalkPoint) = when (p.label) {
            "Утро" -> "утром"
            "День" -> "днём"
            else -> "к вечеру"
        }
    }
}
