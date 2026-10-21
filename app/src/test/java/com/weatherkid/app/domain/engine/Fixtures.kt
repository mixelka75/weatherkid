package com.weatherkid.app.domain.engine

import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.CurrentWeather
import com.weatherkid.app.domain.model.DailyWeather
import com.weatherkid.app.domain.model.HourlyWeather
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.ThermoProfile
import com.weatherkid.app.domain.model.WeatherCondition
import com.weatherkid.app.domain.model.WeatherSnapshot
import java.time.LocalDate

val DAY: LocalDate = LocalDate.of(2026, 11, 11)

fun child(thermo: ThermoProfile = ThermoProfile.NORMAL, age: Int = 5) =
    ChildProfile(id = 1, name = "Миша", age = age, thermo = thermo)

/** Прогноз на сутки: [temp] утром, [evening] вечером (линейно), постоянный ветер и осадки. */
fun snapshot(
    temp: Double,
    evening: Double = temp,
    wind: Double = 2.0,
    humidity: Int = 70,
    precipProb: Int = 0,
    precipitation: Double = 0.0,
    condition: WeatherCondition = WeatherCondition.CLOUDY,
    date: LocalDate = DAY,
): WeatherSnapshot {
    val hourly = (0..47).map { h ->
        val time = date.atStartOfDay().plusHours(h.toLong())
        val hour = h % 24
        val t = when {
            hour <= 8 -> temp
            hour >= 18 -> evening
            else -> temp + (evening - temp) * (hour - 8) / 10.0
        }
        HourlyWeather(time, t, t, humidity, precipProb, precipitation, wind, condition, hour in 7..18)
    }
    return WeatherSnapshot(
        place = "Москва",
        fetchedAt = date.atTime(7, 30),
        current = CurrentWeather(temp, temp, humidity, wind, precipitation, condition, true),
        hourly = hourly,
        daily = listOf(DailyWeather(date, condition, maxOf(temp, evening), minOf(temp, evening), precipProb)),
    )
}

private var nextId = 100L

fun item(
    category: ClothingCategory,
    name: String = category.title,
    status: ItemStatus = ItemStatus.AVAILABLE,
    lastWorn: LocalDate? = null,
    waterproof: Boolean = category.defaultWaterproof,
    id: Long = nextId++,
) = ClothingItem(
    id = id,
    childId = 1,
    name = name,
    category = category,
    status = status,
    lastWorn = lastWorn,
    waterproof = waterproof,
)

fun engine() = RecommendationEngine(WeatherAssessor(), ComfortProfileCalculator())
