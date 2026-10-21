package com.weatherkid.app.domain.engine

import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.PrecipKind
import com.weatherkid.app.domain.model.WalkPoint
import com.weatherkid.app.domain.model.WeatherAssessment
import com.weatherkid.app.domain.model.WeatherCondition
import com.weatherkid.app.domain.model.WeatherSnapshot
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import kotlin.math.pow
import kotlin.math.roundToInt

object WeatherNormalizer {
    /** На высоте роста ребёнка ветер слабее, чем на метеостанции (10 м). */
    private const val CHILD_HEIGHT_WIND = 0.67

    /**
     * «Ощущаемая» температура для ребёнка: ветро-холодовой индекс в холод,
     * поправка на влажность в жару и на сырость в межсезонье.
     */
    fun effective(temp: Double, wind: Double, humidity: Int): Double {
        var t = temp
        val kmh = wind * CHILD_HEIGHT_WIND * 3.6
        if (temp <= 10 && kmh > 4.8) {
            val v = kmh.pow(0.16)
            t = 13.12 + 0.6215 * temp - 11.37 * v + 0.3965 * temp * v
        } else if (temp >= 26 && humidity > 60) {
            t = temp + (humidity - 60) / 10.0
        }
        if (temp in -5.0..8.0 && humidity >= 85) t -= 1.0
        return (t * 10).roundToInt() / 10.0
    }
}

/** Этап 1 алгоритма: погода на маршруте ребёнка — утро, день, вечер — и худшая точка. */
class WeatherAssessor @Inject constructor() {

    fun assess(snapshot: WeatherSnapshot, date: LocalDate, child: ChildProfile): WeatherAssessment {
        val times = buildList {
            add("Утро" to child.leaveTime)
            if (child.leaveTime < MIDDAY && child.returnTime > MIDDAY) add("День" to MIDDAY)
            add("Вечер" to child.returnTime)
        }
        val points = times.map { (label, time) -> point(snapshot, date, label, time) }
        val worst = points.minBy { it.effective }

        val windowStart = date.atTime(child.leaveTime).minusHours(1)
        val windowEnd = date.atTime(child.returnTime).plusHours(1)
        val window = snapshot.hourly.filter { it.time >= windowStart && it.time <= windowEnd }
        val maxProb = window.maxOfOrNull { it.precipProbability } ?: 0
        val sum = window.sumOf { it.precipitation }
        val wetHour = window.filter { it.condition.isWet }.maxByOrNull { it.precipProbability }
        val precipExpected = maxProb >= 40 || sum >= 0.3
        val precip = if (!precipExpected) PrecipKind.NONE else when (wetHour?.condition) {
            WeatherCondition.SNOW -> PrecipKind.SNOW
            WeatherCondition.SLEET -> PrecipKind.SLEET
            WeatherCondition.RAIN, WeatherCondition.DRIZZLE, WeatherCondition.THUNDER -> PrecipKind.RAIN
            else -> when {
                worst.temp <= 0 -> PrecipKind.SNOW
                worst.temp <= 2 -> PrecipKind.SLEET
                else -> PrecipKind.RAIN
            }
        }
        val before = snapshot.hourly.filter {
            it.time < date.atTime(child.leaveTime) && it.time >= date.atTime(child.leaveTime).minusHours(12)
        }
        val puddles = worst.temp > 0 && (before.sumOf { it.precipitation } >= 1.0 || precip == PrecipKind.RAIN)
        val sunny = points.count { it.condition == WeatherCondition.CLEAR || it.condition == WeatherCondition.PARTLY_CLOUDY } >= 2 &&
            points.maxOf { it.temp } >= 18
        val spread = points.maxOf { it.effective } - points.minOf { it.effective }
        return WeatherAssessment(
            date = date,
            points = points,
            worst = worst,
            maxWind = points.maxOf { it.wind },
            precip = precip,
            precipProbability = maxProb,
            puddles = puddles,
            sunny = sunny,
            spread = spread,
        )
    }

    private fun point(snapshot: WeatherSnapshot, date: LocalDate, label: String, time: LocalTime): WalkPoint {
        val at = date.atTime(time)
        val hour = snapshot.hourAt(at) ?: snapshot.hoursOf(date).minByOrNull {
            kotlin.math.abs(java.time.Duration.between(it.time, at).toMinutes())
        }
        if (hour != null) {
            return WalkPoint(
                label = label,
                time = at,
                temp = hour.temp,
                effective = WeatherNormalizer.effective(hour.temp, hour.windSpeed, hour.humidity),
                wind = hour.windSpeed,
                precipProbability = hour.precipProbability,
                condition = hour.condition,
            )
        }
        val c = snapshot.current
        return WalkPoint(label, at, c.temp, WeatherNormalizer.effective(c.temp, c.windSpeed, c.humidity), c.windSpeed, 0, c.condition)
    }

    companion object {
        private val MIDDAY: LocalTime = LocalTime.of(12, 0)
    }
}
