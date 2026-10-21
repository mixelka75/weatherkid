package com.weatherkid.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.weatherkid.app.domain.model.ThemeMode

/** Фирменные токены поверх Material 3: тёплая «бумага», чернильный текст, погодные акценты. */
@Immutable
data class WkColors(
    val paper: Color,
    val card: Color,
    val muted: Color,
    val mutedStrong: Color,
    val hairline: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val accent: Color,
    val accentSoft: Color,
    val mint: Color,
    val mintSoft: Color,
    val frost: Color,
    val frostSoft: Color,
    val sun: Color,
    val sunSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val nav: Color,
    val onNav: Color,
    val isDark: Boolean,
)

private val LightWk = WkColors(
    paper = Color(0xFFF5F2EC),
    card = Color(0xFFFFFFFF),
    muted = Color(0xFFEEEAE2),
    mutedStrong = Color(0xFFE3DDD2),
    hairline = Color(0xFFE7E1D7),
    ink = Color(0xFF1E1C33),
    inkSoft = Color(0xFF68657D),
    inkFaint = Color(0xFFA29EB1),
    accent = Color(0xFFFF6A3D),
    accentSoft = Color(0xFFFFE6DB),
    mint = Color(0xFF1E9E68),
    mintSoft = Color(0xFFDDF3E8),
    frost = Color(0xFF4C7BF3),
    frostSoft = Color(0xFFE2EAFE),
    sun = Color(0xFFE59A0C),
    sunSoft = Color(0xFFFFF0D2),
    danger = Color(0xFFE5484D),
    dangerSoft = Color(0xFFFDE7E8),
    nav = Color(0xFF1E1C33),
    onNav = Color(0xFFFFFFFF),
    isDark = false,
)

private val DarkWk = WkColors(
    paper = Color(0xFF121120),
    card = Color(0xFF1C1B2F),
    muted = Color(0xFF26253C),
    mutedStrong = Color(0xFF302F49),
    hairline = Color(0xFF2C2B43),
    ink = Color(0xFFF2F0FA),
    inkSoft = Color(0xFFA9A6BE),
    inkFaint = Color(0xFF6E6B86),
    accent = Color(0xFFFF8A65),
    accentSoft = Color(0xFF3F2622),
    mint = Color(0xFF41D493),
    mintSoft = Color(0xFF173528),
    frost = Color(0xFF86A3FF),
    frostSoft = Color(0xFF222C4E),
    sun = Color(0xFFFFC24D),
    sunSoft = Color(0xFF3A2E16),
    danger = Color(0xFFFF6B70),
    dangerSoft = Color(0xFF3D1F24),
    nav = Color(0xFFF2F0FA),
    onNav = Color(0xFF1E1C33),
    isDark = true,
)

private val LightScheme = lightColorScheme(
    primary = LightWk.ink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E5F7),
    onPrimaryContainer = LightWk.ink,
    secondary = LightWk.frost,
    onSecondary = Color.White,
    secondaryContainer = LightWk.frostSoft,
    onSecondaryContainer = Color(0xFF1B2F6B),
    tertiary = LightWk.accent,
    onTertiary = Color.White,
    tertiaryContainer = LightWk.accentSoft,
    onTertiaryContainer = Color(0xFF5A1D08),
    background = LightWk.paper,
    onBackground = LightWk.ink,
    surface = Color(0xFFFBF9F5),
    onSurface = LightWk.ink,
    surfaceVariant = LightWk.muted,
    onSurfaceVariant = LightWk.inkSoft,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF3F0EA),
    surfaceContainerHigh = LightWk.muted,
    surfaceContainerHighest = LightWk.mutedStrong,
    outline = Color(0xFFCFC8BC),
    outlineVariant = LightWk.hairline,
    error = LightWk.danger,
    inverseSurface = LightWk.ink,
    inverseOnSurface = Color(0xFFF5F2EC),
    inversePrimary = Color(0xFFC9C5FF),
    scrim = Color(0xFF0D0C18),
)

private val DarkScheme = darkColorScheme(
    primary = DarkWk.ink,
    onPrimary = Color(0xFF1E1C33),
    primaryContainer = Color(0xFF34316A),
    onPrimaryContainer = DarkWk.ink,
    secondary = DarkWk.frost,
    onSecondary = Color(0xFF0E1A44),
    secondaryContainer = DarkWk.frostSoft,
    onSecondaryContainer = Color(0xFFD9E2FF),
    tertiary = DarkWk.accent,
    onTertiary = Color(0xFF3A1206),
    tertiaryContainer = DarkWk.accentSoft,
    onTertiaryContainer = Color(0xFFFFDBCF),
    background = DarkWk.paper,
    onBackground = DarkWk.ink,
    surface = Color(0xFF17162A),
    onSurface = DarkWk.ink,
    surfaceVariant = DarkWk.muted,
    onSurfaceVariant = DarkWk.inkSoft,
    surfaceContainerLowest = Color(0xFF0F0E1A),
    surfaceContainerLow = DarkWk.card,
    surfaceContainer = Color(0xFF212035),
    surfaceContainerHigh = DarkWk.muted,
    surfaceContainerHighest = DarkWk.mutedStrong,
    outline = Color(0xFF4A4865),
    outlineVariant = DarkWk.hairline,
    error = DarkWk.danger,
    inverseSurface = DarkWk.ink,
    inverseOnSurface = Color(0xFF1E1C33),
    inversePrimary = Color(0xFF4B47A0),
    scrim = Color.Black,
)

val WkShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

val LocalWk = staticCompositionLocalOf { LightWk }

object Wk {
    val colors: WkColors
        @Composable @ReadOnlyComposable get() = LocalWk.current
}

@Composable
fun isAppInDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun WeatherKidTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = isAppInDarkTheme(mode)
    var wk = if (dark) DarkWk else LightWk
    val scheme: ColorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= 31) {
        val context = LocalContext.current
        val dyn = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        // Динамический цвет Material You: берём акценты обоев, но сохраняем фирменный характер.
        wk = wk.copy(
            paper = dyn.background,
            card = dyn.surfaceContainerLow,
            muted = dyn.surfaceContainerHigh,
            mutedStrong = dyn.surfaceContainerHighest,
            hairline = dyn.outlineVariant,
            ink = dyn.onSurface,
            inkSoft = dyn.onSurfaceVariant,
            frost = dyn.primary,
            frostSoft = dyn.primaryContainer,
            nav = dyn.primary,
            onNav = dyn.onPrimary,
        )
        dyn
    } else if (dark) DarkScheme else LightScheme

    CompositionLocalProvider(LocalWk provides wk) {
        MaterialTheme(
            colorScheme = scheme,
            typography = WkTypography,
            shapes = WkShapes,
            content = content,
        )
    }
}
