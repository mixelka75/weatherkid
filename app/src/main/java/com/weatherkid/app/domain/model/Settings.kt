package com.weatherkid.app.domain.model

import java.time.LocalTime

data class City(
    val name: String,
    val region: String? = null,
    val latitude: Double,
    val longitude: Double,
)

enum class TempUnit(val symbol: String) { CELSIUS("°C"), FAHRENHEIT("°F") }

enum class ThemeMode(val title: String) { SYSTEM("Системная"), LIGHT("Светлая"), DARK("Тёмная") }

/** Сценарии погоды для демонстрации алгоритма без ожидания нужной погоды за окном. */
enum class DemoWeather(val title: String, val subtitle: String) {
    OFF("Реальная погода", "Прогноз Open-Meteo для вашего города"),
    FROST("Мороз", "−15°, снег"),
    COLD_WIND("Холод и ветер", "−2° утром, −5° вечером, ветер 8 м/с"),
    RAIN("Дождь", "+8°, ливни весь день"),
    MILD("Свежо", "+15°, переменная облачность"),
    HOT("Жара", "+28°, солнце"),
}

data class AppSettings(
    val loaded: Boolean = false,
    val onboarded: Boolean = false,
    val city: City? = null,
    val activeChildId: Long? = null,
    val unit: TempUnit = TempUnit.CELSIUS,
    val morningTime: LocalTime = LocalTime.of(7, 0),
    val eveningTime: LocalTime = LocalTime.of(20, 0),
    val notifyMorning: Boolean = true,
    val notifyChange: Boolean = true,
    val notifyEvening: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val premium: Boolean = false,
    val demoWeather: DemoWeather = DemoWeather.OFF,
) {
    val maxChildren get() = if (premium) 5 else 1
    val maxItems get() = if (premium) Int.MAX_VALUE else FREE_ITEMS

    companion object {
        const val FREE_ITEMS = 30
    }
}
