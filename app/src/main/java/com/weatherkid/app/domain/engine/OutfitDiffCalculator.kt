package com.weatherkid.app.domain.engine

import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.OutfitChange
import com.weatherkid.app.domain.model.OutfitSlot
import com.weatherkid.app.domain.model.OutfitState
import com.weatherkid.app.domain.model.PrecipKind
import com.weatherkid.app.domain.model.Recommendation
import com.weatherkid.app.domain.model.Replacement
import com.weatherkid.app.domain.model.StoredOutfit
import com.weatherkid.app.domain.model.StoredSlot
import com.weatherkid.app.domain.model.formatTemp
import javax.inject.Inject
import kotlin.math.abs

/**
 * Функция 1 «Умное обновление комплекта»: сравнивает уже показанный комплект со свежим
 * расчётом и меняет только те вещи, которые перестали подходить, — с причиной замены.
 */
class OutfitDiffCalculator @Inject constructor(private val engine: RecommendationEngine) {

    data class Result(
        val recommendation: Recommendation,
        /** Что сохранить; null — сохранённый комплект не изменился. */
        val toStore: StoredOutfit?,
        val changes: List<OutfitChange>,
    )

    fun isSignificant(stored: StoredOutfit, fresh: Recommendation): Boolean =
        abs(fresh.dressTemp - stored.dressTemp) >= TEMP_THRESHOLD ||
            (fresh.assessment.precip != PrecipKind.NONE && !stored.precip)

    fun reconcile(
        stored: StoredOutfit?,
        fresh: Recommendation,
        child: ChildProfile,
        items: List<ClothingItem>,
    ): Result {
        if (stored == null) return Result(fresh, fresh.toStored(child.id, OutfitState.SUGGESTED), emptyList())

        val wardrobe = items.filter { it.childId == child.id }
        val byId = wardrobe.associateBy { it.id }
        val freshByLayer = fresh.slots.associateBy { it.layer }
        val significant = isSignificant(stored, fresh)
        val slots = mutableListOf<OutfitSlot>()
        val changes = mutableListOf<OutfitChange>()

        if (!significant) {
            // Погода почти не изменилась: сохраняем состав, меняем только пропавшие вещи.
            for (s in stored.slots) {
                val req = freshByLayer[s.layer]?.requirement
                    ?: engine.requirement(s.layer, fresh.assessment, fresh.personalization, child, force = true)
                    ?: continue
                val old = s.itemId?.let(byId::get)
                when {
                    old != null && old.isAvailable ->
                        slots += engine.buildSlot(req, old, old.category, s.replacement(), s.manual)
                    s.itemId == null -> {
                        val filled = engine.pick(req, wardrobe, fresh.date)
                        slots += engine.buildSlot(req, filled, filled?.category ?: s.category)
                    }
                    else -> {
                        val next = engine.pick(req, wardrobe, fresh.date)
                        val reason = if (old != null) "${old.name} ${old.status.short} — замена" else "Вещь удалена из гардероба"
                        val r = Replacement(old?.name ?: s.category.placeholder, reason)
                        val slot = engine.buildSlot(req, next, next?.category ?: s.category, r)
                        slots += slot
                        changes += OutfitChange(s.layer, r.fromTitle, slot.title, reason)
                    }
                }
            }
        } else {
            val trigger = trigger(stored, fresh)
            val storedByLayer = stored.slots.associateBy { it.layer }
            for (f in fresh.slots) {
                val s = storedByLayer[f.layer]
                val old = s?.itemId?.let(byId::get)
                when {
                    s == null -> {
                        val r = Replacement(null, "Добавлено: $trigger")
                        slots += f.copy(replacement = r)
                        changes += OutfitChange(f.layer, null, f.title, r.reason)
                    }
                    // Вещь остаётся; прежняя пометка о замене относилась к старому прогнозу — снимаем её.
                    old != null && old.isAvailable && (s.manual || engine.score(old, f.requirement) <= KEEP_SCORE) ->
                        slots += engine.buildSlot(f.requirement, old, old.category, null, s.manual)
                    s.itemId == null && (f.item != null || f.category == s.category) -> slots += f
                    f.item != null && f.item.id == old?.id -> slots += f
                    else -> {
                        val reason = when {
                            old != null && !old.isAvailable -> "${old.name} ${old.status.short} — замена"
                            s.itemId != null && old == null -> "Вещь удалена из гардероба"
                            else -> trigger
                        }
                        val r = Replacement(old?.name ?: s.category.placeholder, reason)
                        slots += f.copy(replacement = r)
                        changes += OutfitChange(f.layer, r.fromTitle, f.title, reason)
                    }
                }
            }
            for (s in stored.slots) {
                if (s.layer !in freshByLayer) {
                    val title = s.itemId?.let(byId::get)?.name ?: s.category.placeholder
                    changes += OutfitChange(s.layer, title, null, "Можно не надевать: $trigger")
                }
            }
        }

        val sorted = slots.sortedBy { it.layer.dressOrder }
        val missing = sorted.mapNotNull { slot ->
            if (wardrobe.isEmpty()) null else engine.missingFor(slot.requirement, slot.item, wardrobe)
        }
        val result = fresh.copy(
            slots = sorted,
            missing = missing,
            verdict = engine.verdict(fresh.headline, sorted),
            changes = changes,
            state = stored.state,
        )
        val newStored = StoredOutfit(
            childId = child.id,
            date = fresh.date,
            slots = sorted.map { it.toStored() },
            state = stored.state,
            dressTemp = if (significant) fresh.dressTemp else stored.dressTemp,
            precip = if (significant) fresh.assessment.precip != PrecipKind.NONE else stored.precip,
        )
        return Result(result, newStored.takeIf { it != stored }, changes)
    }

    /** Ручная замена вещи из списка альтернатив: такую вещь алгоритм больше не трогает. */
    fun withManualChoice(stored: StoredOutfit, slot: OutfitSlot, item: ClothingItem): StoredOutfit =
        stored.copy(
            slots = stored.slots.map {
                if (it.layer == slot.layer) StoredSlot(slot.layer, item.id, item.category, manual = true) else it
            },
        )

    private fun trigger(stored: StoredOutfit, fresh: Recommendation): String {
        val w = fresh.assessment.worst
        val time = RecommendationEngine.whenPhrase(w)
        return when {
            fresh.assessment.precip != PrecipKind.NONE && !stored.precip ->
                "${time.replaceFirstChar { it.uppercase() }} ${fresh.assessment.precip.title} — нужна защита от влаги"
            fresh.dressTemp < stored.dressTemp ->
                "${time.replaceFirstChar { it.uppercase() }} похолодает до ${formatTemp(w.effective)}"
            else -> "${time.replaceFirstChar { it.uppercase() }} потеплеет до ${formatTemp(w.effective)} — можно легче"
        }
    }

    companion object {
        /** Порог значимости: ощущаемая температура ушла на 3 °C и более. */
        const val TEMP_THRESHOLD = 3.0
        const val KEEP_SCORE = 2.5
    }
}

fun StoredSlot.replacement(): Replacement? = replaceReason?.let { Replacement(replacedFrom, it) }

fun OutfitSlot.toStored() = StoredSlot(
    layer = layer,
    itemId = item?.id,
    category = category,
    manual = manual,
    replacedFrom = replacement?.fromTitle,
    replaceReason = replacement?.reason,
)

fun Recommendation.toStored(childId: Long, state: OutfitState) = StoredOutfit(
    childId = childId,
    date = date,
    slots = slots.map { it.toStored() },
    state = state,
    dressTemp = dressTemp,
    precip = assessment.precip != PrecipKind.NONE,
)
