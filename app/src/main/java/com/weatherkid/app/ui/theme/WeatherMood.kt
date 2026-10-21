package com.weatherkid.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.weatherkid.app.domain.model.WeatherCondition

/** Настроение неба: цвет шапки экрана «Сегодня» меняется вместе с погодой. */
enum class Mood { FROST, SNOW, COLD, RAIN, STORM, FOG, FRESH, SUNNY, HOT, NIGHT }

@Immutable
data class MoodPalette(
    val top: Color,
    val middle: Color,
    val content: Color,
    val contentSoft: Color,
    val chip: Color,
    val darkContent: Boolean,
)

fun moodFor(condition: WeatherCondition, temp: Double, isDay: Boolean): Mood = when {
    !isDay -> Mood.NIGHT
    condition == WeatherCondition.THUNDER -> Mood.STORM
    condition == WeatherCondition.SNOW || condition == WeatherCondition.SLEET -> Mood.SNOW
    condition == WeatherCondition.RAIN || condition == WeatherCondition.DRIZZLE -> Mood.RAIN
    condition == WeatherCondition.FOG -> Mood.FOG
    temp <= -5 -> Mood.FROST
    temp <= 5 -> Mood.COLD
    temp >= 24 && condition != WeatherCondition.CLOUDY -> Mood.HOT
    temp >= 14 && condition != WeatherCondition.CLOUDY -> Mood.SUNNY
    else -> Mood.FRESH
}

@Composable
fun moodPalette(mood: Mood): MoodPalette {
    val dark = Wk.colors.isDark
    if (mood == Mood.NIGHT) {
        return MoodPalette(Color(0xFF1F1C48), Color(0xFF36327A), Color.White, Color(0xCCFFFFFF), Color(0x26FFFFFF), darkContent = false)
    }
    if (dark) {
        val (top, mid) = when (mood) {
            Mood.FROST -> Color(0xFF26386E) to Color(0xFF1C2448)
            Mood.SNOW -> Color(0xFF2C3658) to Color(0xFF1E2340)
            Mood.COLD -> Color(0xFF2B2D4A) to Color(0xFF1D1D35)
            Mood.RAIN -> Color(0xFF1F3550) to Color(0xFF172238)
            Mood.STORM -> Color(0xFF2A2650) to Color(0xFF1B1934)
            Mood.FOG -> Color(0xFF2E3038) to Color(0xFF1E1E2A)
            Mood.FRESH -> Color(0xFF1C3D3A) to Color(0xFF15262A)
            Mood.SUNNY -> Color(0xFF4A3218) to Color(0xFF2A1F1A)
            Mood.HOT -> Color(0xFF5A2E14) to Color(0xFF2E1C18)
            Mood.NIGHT -> error("handled above")
        }
        return MoodPalette(top, mid, Color.White, Color(0xBFFFFFFF), Color(0x1FFFFFFF), darkContent = false)
    }
    return when (mood) {
        Mood.FROST -> MoodPalette(Color(0xFFB7CBFF), Color(0xFFDCE5FF), Color(0xFF15204A), Color(0xB315204A), Color(0x8CFFFFFF), true)
        Mood.SNOW -> MoodPalette(Color(0xFFC6D3EE), Color(0xFFE6ECF8), Color(0xFF19213F), Color(0xB319213F), Color(0x8CFFFFFF), true)
        Mood.COLD -> MoodPalette(Color(0xFFC5CBE2), Color(0xFFE6E7F0), Color(0xFF1E1C33), Color(0xB31E1C33), Color(0x8CFFFFFF), true)
        Mood.RAIN -> MoodPalette(Color(0xFFA6BBD3), Color(0xFFD8E2EC), Color(0xFF13233A), Color(0xB313233A), Color(0x80FFFFFF), true)
        Mood.STORM -> MoodPalette(Color(0xFF9C9EC4), Color(0xFFD6D7E9), Color(0xFF1A1A35), Color(0xB31A1A35), Color(0x80FFFFFF), true)
        Mood.FOG -> MoodPalette(Color(0xFFD0D3DA), Color(0xFFEAEAEC), Color(0xFF23242E), Color(0xB323242E), Color(0x8CFFFFFF), true)
        Mood.FRESH -> MoodPalette(Color(0xFFB9E0D7), Color(0xFFE3F2EC), Color(0xFF12302A), Color(0xB312302A), Color(0x8CFFFFFF), true)
        Mood.SUNNY -> MoodPalette(Color(0xFFFFD497), Color(0xFFFFEDD3), Color(0xFF3A2410), Color(0xB33A2410), Color(0x8CFFFFFF), true)
        Mood.HOT -> MoodPalette(Color(0xFFFFB574), Color(0xFFFFE3C2), Color(0xFF3A1E08), Color(0xB33A1E08), Color(0x80FFFFFF), true)
        Mood.NIGHT -> error("handled above")
    }
}

/** Цвет «по температуре» для графиков и шкал: от морозного синего до жаркого оранжевого. */
fun tempColor(t: Double): Color {
    val stops = listOf(
        -20.0 to Color(0xFF5468E8),
        -8.0 to Color(0xFF5B8CFF),
        0.0 to Color(0xFF55B7F0),
        8.0 to Color(0xFF3CC3A0),
        16.0 to Color(0xFFF2C14E),
        24.0 to Color(0xFFFF9248),
        32.0 to Color(0xFFFF5A3C),
    )
    if (t <= stops.first().first) return stops.first().second
    if (t >= stops.last().first) return stops.last().second
    val i = stops.indexOfLast { it.first <= t }
    val (t0, c0) = stops[i]
    val (t1, c1) = stops[i + 1]
    val f = ((t - t0) / (t1 - t0)).toFloat()
    return androidx.compose.ui.graphics.lerp(c0, c1, f)
}
