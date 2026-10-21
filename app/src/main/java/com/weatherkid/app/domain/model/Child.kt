package com.weatherkid.app.domain.model

import java.time.LocalDate
import java.time.LocalTime

enum class ThermoProfile(val title: String, val subtitle: String, val bias: Int) {
    CHILLY("Мёрзнет", "Одеваем теплее", 2),
    NORMAL("Обычный", "Стандартные советы", 0),
    WARM("Горячий", "Одеваем легче", -2),
}

enum class Gender(val title: String) { BOY("Мальчик"), GIRL("Девочка") }

/** Как ребёнок проводит время на улице — влияет на теплоту комплекта. */
enum class Mobility(val title: String, val subtitle: String, val bias: Int) {
    STROLLER("В коляске", "Сидит без движения", 3),
    CALM("Спокойно гуляет", "Песочница, прогулка шагом", 1),
    ACTIVE("Много бегает", "Горки, футбол, догонялки", -1),
}

enum class Destination(val title: String, val short: String) {
    KINDERGARTEN("Детский сад", "сад"),
    SCHOOL("Школа", "школа"),
    HOME("Дома и на прогулках", "прогулка"),
}

data class ChildProfile(
    val id: Long,
    val name: String,
    val age: Int,
    val gender: Gender? = null,
    val thermo: ThermoProfile = ThermoProfile.NORMAL,
    val mobility: Mobility = Mobility.CALM,
    val destination: Destination = Destination.KINDERGARTEN,
    val avatarColor: Long = 0xFF6C8CFF,
    val leaveTime: LocalTime = LocalTime.of(8, 0),
    val returnTime: LocalTime = LocalTime.of(17, 30),
    val learningResetAt: LocalDate? = null,
) {
    val initial get() = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val ageLabel get() = "$age ${pluralYears(age)}"
}

fun pluralYears(n: Int): String {
    val m10 = n % 10
    val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> "год"
        m10 in 2..4 && m100 !in 12..14 -> "года"
        else -> "лет"
    }
}

fun pluralItems(n: Int): String {
    val m10 = n % 10
    val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> "вещь"
        m10 in 2..4 && m100 !in 12..14 -> "вещи"
        else -> "вещей"
    }
}

fun pluralTimes(n: Int): String {
    val m10 = n % 10
    val m100 = n % 100
    return when {
        m10 in 2..4 && m100 !in 12..14 -> "раза"
        else -> "раз"
    }
}

enum class Rating(val title: String, val value: Int) {
    COLD("Холодно", -1),
    OK("Комфортно", 0),
    HOT("Жарко", 1),
}

/** Уточнения к оценке: влияют на конкретный слой, а не на весь комплект. */
enum class FeedbackTag(val title: String, val layer: Layer?, val direction: Int) {
    COLD_HANDS("мёрзли руки", Layer.HANDS, 1),
    COLD_FEET("мёрзли ноги", Layer.FEET, 1),
    COLD_NECK("продуло шею", Layer.NECK, 1),
    WET_FEET("промокли ноги", Layer.FEET, 0),
    SWEATY("вспотела спина", Layer.MID, -1),
    ALL_OK("всё ок", null, 0),
}

data class Feedback(
    val id: Long,
    val childId: Long,
    val date: LocalDate,
    val rating: Rating,
    val tags: Set<FeedbackTag>,
    val effectiveTemp: Double,
    val wind: Double,
)
