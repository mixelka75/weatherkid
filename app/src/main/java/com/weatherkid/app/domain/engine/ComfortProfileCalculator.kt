package com.weatherkid.app.domain.engine

import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.Feedback
import com.weatherkid.app.domain.model.FeedbackTag
import com.weatherkid.app.domain.model.Layer
import com.weatherkid.app.domain.model.Personalization
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Этап 2 алгоритма: персональная поправка ΔT (функция 2 «Обучение на обратной связи»).
 *
 * Оценки «холодно / комфортно / жарко» усредняются с весами: недавние важнее старых
 * (период полураспада — [HALF_LIFE_DAYS] дней), а оценки при похожей погоде важнее,
 * чем при совсем другой. Пока оценок мало, поправка применяется частично.
 */
class ComfortProfileCalculator @Inject constructor() {

    fun personalize(
        child: ChildProfile,
        feedback: List<Feedback>,
        today: LocalDate,
        currentEffective: Double? = null,
    ): Personalization {
        val relevant = feedback.filter {
            it.childId == child.id && !it.date.isAfter(today) &&
                (child.learningResetAt == null || !it.date.isBefore(child.learningResetAt))
        }
        var weightSum = 0.0
        var ratingSum = 0.0
        val layerBias = mutableMapOf<Layer, Double>()
        var wetFeet = false
        for (f in relevant) {
            val ageDays = ChronoUnit.DAYS.between(f.date, today).coerceAtLeast(0)
            val decay = 0.5.pow(ageDays / HALF_LIFE_DAYS)
            val similarity = currentEffective?.let { max(0.3, exp(-(abs(f.effectiveTemp - it) / 10.0).pow(2))) } ?: 1.0
            val w = decay * similarity
            weightSum += w
            ratingSum += w * f.rating.value
            if (ageDays <= TAG_WINDOW_DAYS) {
                for (tag in f.tags) {
                    if (tag == FeedbackTag.WET_FEET) wetFeet = true
                    val layer = tag.layer ?: continue
                    if (tag.direction != 0) layerBias[layer] = (layerBias[layer] ?: 0.0) + TAG_STEP * tag.direction * decay
                }
            }
        }
        val learned = if (weightSum == 0.0) 0.0 else {
            val mean = ratingSum / weightSum
            val confidence = min(1.0, weightSum / FULL_CONFIDENCE_WEIGHT)
            (-STEP * mean * confidence).coerceIn(-MAX_SHIFT, MAX_SHIFT)
        }
        return Personalization(
            thermoBias = child.thermo.bias,
            learnedBias = roundHalf(learned),
            ageBias = ageBias(child.age),
            mobilityBias = child.mobility.bias,
            layerBias = layerBias.mapValues { roundHalf(it.value.coerceIn(-3.0, 3.0)) }.filterValues { it != 0.0 },
            wetFeet = wetFeet,
            feedbackCount = relevant.size,
        )
    }

    /** Дошкольнику при прочих равных теплее, чем школьнику; малышу — ещё теплее. */
    fun ageBias(age: Int) = when {
        age < 3 -> 2
        age < 7 -> 1
        else -> 0
    }

    private fun roundHalf(v: Double) = (v * 2).roundToInt() / 2.0

    companion object {
        const val HALF_LIFE_DAYS = 14.0
        const val STEP = 3.0
        const val MAX_SHIFT = 4.0
        const val FULL_CONFIDENCE_WEIGHT = 3.0
        const val TAG_WINDOW_DAYS = 21
        const val TAG_STEP = 2.0
    }
}
