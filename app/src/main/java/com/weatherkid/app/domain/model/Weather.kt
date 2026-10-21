package com.weatherkid.app.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

enum class WeatherCondition(val title: String) {
    CLEAR("Ясно"),
    PARTLY_CLOUDY("Переменная облачность"),
    CLOUDY("Пасмурно"),
    FOG("Туман"),
    DRIZZLE("Морось"),
    RAIN("Дождь"),
    SLEET("Мокрый снег"),
    SNOW("Снег"),
    THUNDER("Гроза");

    val isWet get() = this == DRIZZLE || this == RAIN || this == SLEET || this == SNOW || this == THUNDER

    companion object {
        /** Коды WMO, которые возвращает Open-Meteo. */
        fun fromWmo(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1, 2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            51, 53, 55 -> DRIZZLE
            56, 57, 66, 67 -> SLEET
            61, 63, 65, 80, 81, 82 -> RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> THUNDER
            else -> CLOUDY
        }
    }
}

data class CurrentWeather(
    val temp: Double,
    val feelsLike: Double,
    val humidity: Int,
    val windSpeed: Double,
    val precipitation: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
)

data class HourlyWeather(
    val time: LocalDateTime,
    val temp: Double,
    val feelsLike: Double,
    val humidity: Int,
    val precipProbability: Int,
    val precipitation: Double,
    val windSpeed: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
)

data class DailyWeather(
    val date: LocalDate,
    val condition: WeatherCondition,
    val tempMax: Double,
    val tempMin: Double,
    val precipProbability: Int,
)

data class WeatherSnapshot(
    val place: String,
    val fetchedAt: LocalDateTime,
    val current: CurrentWeather,
    val hourly: List<HourlyWeather>,
    val daily: List<DailyWeather>,
    val isDemo: Boolean = false,
) {
    fun hourAt(time: LocalDateTime): HourlyWeather? {
        val target = time.withMinute(0).withSecond(0).withNano(0).let { if (time.minute >= 30) it.plusHours(1) else it }
        return hourly.firstOrNull { it.time == target }
    }

    fun hoursOf(date: LocalDate) = hourly.filter { it.time.toLocalDate() == date }
}
