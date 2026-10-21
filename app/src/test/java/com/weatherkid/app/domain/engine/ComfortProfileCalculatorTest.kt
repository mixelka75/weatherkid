package com.weatherkid.app.domain.engine

import com.weatherkid.app.domain.model.Feedback
import com.weatherkid.app.domain.model.FeedbackTag
import com.weatherkid.app.domain.model.Layer
import com.weatherkid.app.domain.model.Rating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComfortProfileCalculatorTest {

    private val calc = ComfortProfileCalculator()

    private fun fb(daysAgo: Long, rating: Rating, temp: Double = 0.0, tags: Set<FeedbackTag> = emptySet()) =
        Feedback(0, 1, DAY.minusDays(daysAgo), rating, tags, temp, 3.0)

    @Test
    fun `no feedback means no learned shift`() {
        val p = calc.personalize(child(), emptyList(), DAY)
        assertEquals(0.0, p.learnedBias, 0.0)
        assertEquals(1, p.ageBias)
    }

    @Test
    fun `regular cold ratings dress warmer`() {
        val feedback = (1L..5L).map { fb(it, Rating.COLD) }
        val p = calc.personalize(child(), feedback, DAY, 0.0)
        assertTrue(p.learnedBias >= 2.5)
    }

    @Test
    fun `single rating applies only partially`() {
        val p = calc.personalize(child(), listOf(fb(1, Rating.HOT)), DAY, 0.0)
        assertTrue(p.learnedBias < 0 && p.learnedBias > -2.0)
    }

    @Test
    fun `recent ratings outweigh old ones`() {
        val feedback = (40L..50L).map { fb(it, Rating.COLD) } + (1L..3L).map { fb(it, Rating.HOT) }
        val p = calc.personalize(child(), feedback, DAY, 0.0)
        assertTrue(p.learnedBias < 0)
    }

    @Test
    fun `reset ignores earlier feedback`() {
        val feedback = (3L..6L).map { fb(it, Rating.COLD) }
        val p = calc.personalize(child().copy(learningResetAt = DAY.minusDays(2)), feedback, DAY)
        assertEquals(0.0, p.learnedBias, 0.0)
        assertEquals(0, p.feedbackCount)
    }

    @Test
    fun `cold hands tag warms only hands`() {
        val p = calc.personalize(child(), listOf(fb(1, Rating.OK, tags = setOf(FeedbackTag.COLD_HANDS))), DAY)
        assertTrue((p.layerBias[Layer.HANDS] ?: 0.0) > 0)
        assertEquals(null, p.layerBias[Layer.MID])
    }
}
