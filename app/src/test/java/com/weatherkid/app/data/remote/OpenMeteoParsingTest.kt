package com.weatherkid.app.data.remote

import com.weatherkid.app.domain.engine.ComfortProfileCalculator
import com.weatherkid.app.domain.engine.RecommendationEngine
import com.weatherkid.app.domain.engine.WeatherAssessor
import com.weatherkid.app.domain.model.ChildProfile
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** Реальный ответ Open-Meteo для Москвы: проверяем, что DTO разбираются и алгоритм работает на живых данных. */
class OpenMeteoParsingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private fun load(): ForecastResponse {
        val text = javaClass.classLoader!!.getResource("open_meteo_moscow.json")!!.readText()
        return json.decodeFromString(ForecastResponse.serializer(), text)
    }

    @Test
    fun `parses real forecast into snapshot`() {
        val snapshot = load().toSnapshot("Москва", LocalDateTime.now())
        assertEquals(24 * 9, snapshot.hourly.size)
        assertTrue(snapshot.daily.size >= 8)
        assertTrue(snapshot.hourly.all { it.windSpeed >= 0 && it.precipProbability in 0..100 })
    }

    @Test
    fun `engine builds outfit from real forecast`() {
        val snapshot = load().toSnapshot("Москва", LocalDateTime.now())
        val day = snapshot.daily[1].date
        val engine = RecommendationEngine(WeatherAssessor(), ComfortProfileCalculator())
        val rec = engine.recommend(snapshot, day, ChildProfile(1, "Миша", 5), emptyList(), emptyList(), day)
        assertTrue(rec.slots.isNotEmpty())
        assertTrue(rec.verdict.isNotBlank())
    }
}
