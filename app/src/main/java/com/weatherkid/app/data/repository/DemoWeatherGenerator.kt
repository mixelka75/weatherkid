package com.weatherkid.app.data.repository

import com.weatherkid.app.domain.model.CurrentWeather
import com.weatherkid.app.domain.model.DailyWeather
import com.weatherkid.app.domain.model.DemoWeather
import com.weatherkid.app.domain.model.HourlyWeather
import com.weatherkid.app.domain.model.WeatherCondition
import com.weatherkid.app.domain.model.WeatherSnapshot
import java.time.LocalDateTime

/** Синтетический прогноз для демонстрации: суточный ход температуры по опорным точкам. */
object DemoWeatherGenerator {

    private class Scenario(
        val curve: List<Pair<Int, Double>>,
        val wind: (hour: Int) -> Double,
        val humidity: Int,
        val condition: (hour: Int) -> WeatherCondition,
        val precipProbability: (hour: Int) -> Int,
        val precipitation: (hour: Int) -> Double,
    )

    private val scenarios = mapOf(
        DemoWeather.FROST to Scenario(
            curve = listOf(0 to -17.0, 7 to -16.0, 9 to -15.0, 13 to -11.0, 15 to -10.0, 18 to -13.0, 23 to -16.0),
            wind = { 4.0 },
            humidity = 75,
            condition = { if (it in 10..16) WeatherCondition.SNOW else WeatherCondition.CLOUDY },
            precipProbability = { if (it in 10..16) 55 else 15 },
            precipitation = { if (it in 10..16) 0.3 else 0.0 },
        ),
        DemoWeather.COLD_WIND to Scenario(
            curve = listOf(0 to -4.0, 7 to -3.0, 8 to -2.0, 12 to 1.0, 14 to 2.0, 17 to -4.0, 18 to -5.0, 23 to -8.0),
            wind = { if (it >= 16) 9.0 else 8.0 },
            humidity = 72,
            condition = { if (it in 10..14) WeatherCondition.PARTLY_CLOUDY else WeatherCondition.CLOUDY },
            precipProbability = { if (it in 15..19) 30 else 10 },
            precipitation = { 0.0 },
        ),
        DemoWeather.RAIN to Scenario(
            curve = listOf(0 to 6.0, 7 to 7.0, 9 to 8.0, 13 to 10.0, 15 to 11.0, 18 to 9.0, 23 to 7.0),
            wind = { 5.0 },
            humidity = 90,
            condition = { if (it in 6..20) WeatherCondition.RAIN else WeatherCondition.DRIZZLE },
            precipProbability = { if (it in 6..20) 85 else 50 },
            precipitation = { if (it in 6..20) 1.2 else 0.2 },
        ),
        DemoWeather.MILD to Scenario(
            curve = listOf(0 to 8.0, 7 to 9.0, 9 to 11.0, 13 to 15.0, 15 to 16.0, 18 to 13.0, 23 to 10.0),
            wind = { 3.0 },
            humidity = 60,
            condition = { if (it in 9..17) WeatherCondition.PARTLY_CLOUDY else WeatherCondition.CLOUDY },
            precipProbability = { 10 },
            precipitation = { 0.0 },
        ),
        DemoWeather.HOT to Scenario(
            curve = listOf(0 to 19.0, 7 to 21.0, 9 to 23.0, 13 to 28.0, 15 to 29.0, 18 to 26.0, 23 to 21.0),
            wind = { 2.0 },
            humidity = 45,
            condition = { WeatherCondition.CLEAR },
            precipProbability = { 0 },
            precipitation = { 0.0 },
        ),
    )

    /** Сдвиг по дням: вчера, сегодня, завтра… — чтобы неделя не была одинаковой. */
    private val dayShift = listOf(1.0, 0.0, -3.0, 1.0, 3.0, 2.0, 0.0, -1.0, -2.0)

    fun generate(demo: DemoWeather, place: String, now: LocalDateTime): WeatherSnapshot {
        val s = scenarios.getValue(demo)
        val start = now.toLocalDate().minusDays(1).atStartOfDay()
        val hourly = (0 until 24 * 9).map { i ->
            val time = start.plusHours(i.toLong())
            val hour = time.hour
            val temp = interpolate(s.curve, hour) + dayShift[i / 24]
            HourlyWeather(
                time = time,
                temp = temp,
                feelsLike = temp - s.wind(hour) / 3,
                humidity = s.humidity,
                precipProbability = s.precipProbability(hour),
                precipitation = s.precipitation(hour),
                windSpeed = s.wind(hour),
                condition = s.condition(hour),
                isDay = hour in 8..17,
            )
        }
        val daily = hourly.groupBy { it.time.toLocalDate() }.map { (date, hours) ->
            DailyWeather(
                date = date,
                condition = hours.filter { it.time.hour in 9..18 }.groupingBy { it.condition }.eachCount().maxBy { it.value }.key,
                tempMax = hours.maxOf { it.temp },
                tempMin = hours.minOf { it.temp },
                precipProbability = hours.maxOf { it.precipProbability },
            )
        }
        val nowHour = hourly.first { it.time == now.withMinute(0).withSecond(0).withNano(0) }
        return WeatherSnapshot(
            place = place,
            fetchedAt = now,
            current = CurrentWeather(
                temp = nowHour.temp,
                feelsLike = nowHour.feelsLike,
                humidity = nowHour.humidity,
                windSpeed = nowHour.windSpeed,
                precipitation = nowHour.precipitation,
                condition = nowHour.condition,
                isDay = nowHour.isDay,
            ),
            hourly = hourly,
            daily = daily.drop(1),
            isDemo = true,
        )
    }

    private fun interpolate(curve: List<Pair<Int, Double>>, hour: Int): Double {
        val after = curve.firstOrNull { it.first >= hour } ?: return curve.last().second
        val before = curve.lastOrNull { it.first <= hour } ?: return curve.first().second
        if (after.first == before.first) return before.second
        val f = (hour - before.first).toDouble() / (after.first - before.first)
        return before.second + (after.second - before.second) * f
    }
}
