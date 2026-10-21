package com.weatherkid.app.domain.model

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime

enum class ReasonKind { TEMPERATURE, WIND, PRECIPITATION, PUDDLES, SPREAD, SUN, PERSONAL, COMBO }

/** Один «след» сработавшего правила — из них собирается объяснение (функция 7). */
data class Reason(val kind: ReasonKind, val text: String)

data class SlotRequirement(
    val layer: Layer,
    /** Температура, на которую должна быть рассчитана вещь этого слоя. */
    val targetTemp: Double,
    /** Подходящие категории в порядке предпочтения. */
    val preferred: List<ClothingCategory>,
    val waterproof: Boolean = false,
    val windproof: Boolean = false,
    val reasons: List<Reason> = emptyList(),
)

data class Replacement(val fromTitle: String?, val reason: String)

data class OutfitSlot(
    val layer: Layer,
    val requirement: SlotRequirement,
    /** null — подходящей вещи в гардеробе нет, показываем категорию. */
    val item: ClothingItem?,
    val category: ClothingCategory,
    val reasons: List<Reason>,
    val risk: String? = null,
    val replacement: Replacement? = null,
    val manual: Boolean = false,
) {
    val title get() = item?.name ?: category.placeholder
    val isPlaceholder get() = item == null
    val color get() = item?.color ?: category.defaultColor
}

data class MissingItem(
    val layer: Layer,
    val category: ClothingCategory,
    val title: String,
    val risk: String,
    /** Подходящая вещь есть, но сейчас недоступна — можно вернуть. */
    val unavailable: ClothingItem? = null,
)

data class OutfitChange(val layer: Layer, val fromTitle: String?, val toTitle: String?, val reason: String)

enum class PrecipKind(val title: String) { NONE(""), RAIN("дождь"), SLEET("мокрый снег"), SNOW("снег") }

data class WalkPoint(
    val label: String,
    val time: LocalDateTime,
    val temp: Double,
    val effective: Double,
    val wind: Double,
    val precipProbability: Int,
    val condition: WeatherCondition,
)

data class WeatherAssessment(
    val date: LocalDate,
    val points: List<WalkPoint>,
    val worst: WalkPoint,
    val maxWind: Double,
    val precip: PrecipKind,
    val precipProbability: Int,
    val puddles: Boolean,
    val sunny: Boolean,
    val spread: Double,
) {
    val warmest get() = points.maxBy { it.effective }
}

data class Personalization(
    val thermoBias: Int,
    val learnedBias: Double,
    val ageBias: Int,
    val mobilityBias: Int,
    val layerBias: Map<Layer, Double> = emptyMap(),
    val wetFeet: Boolean = false,
    val feedbackCount: Int = 0,
) {
    /** Сдвиг «одеваем как будто холоднее на N °C». */
    val total get() = thermoBias + learnedBias + ageBias + mobilityBias

    /** Личная часть сдвига — то, что отличает ребёнка от сверстников. */
    val personal get() = thermoBias + learnedBias

    fun neutral() = copy(thermoBias = 0, learnedBias = 0.0, layerBias = emptyMap(), wetFeet = false)

    companion object {
        val NONE = Personalization(0, 0.0, 0, 0)
    }
}

data class Recommendation(
    val date: LocalDate,
    val assessment: WeatherAssessment,
    val personalization: Personalization,
    val dressTemp: Double,
    val slots: List<OutfitSlot>,
    val missing: List<MissingItem>,
    val headline: String,
    val verdict: String,
    val changes: List<OutfitChange> = emptyList(),
    val state: OutfitState = OutfitState.SUGGESTED,
) {
    val replacedCount get() = slots.count { it.replacement != null }
}

enum class OutfitState { SUGGESTED, APPROVED, WORN }

@Serializable
data class StoredSlot(
    val layer: Layer,
    val itemId: Long? = null,
    val category: ClothingCategory,
    val manual: Boolean = false,
    val replacedFrom: String? = null,
    val replaceReason: String? = null,
)

/** Комплект, который уже показан родителю: его меняем точечно, а не пересобираем. */
data class StoredOutfit(
    val childId: Long,
    val date: LocalDate,
    val slots: List<StoredSlot>,
    val state: OutfitState,
    val dressTemp: Double,
    val precip: Boolean,
)
