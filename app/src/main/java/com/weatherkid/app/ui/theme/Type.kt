package com.weatherkid.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.weatherkid.app.R

private fun variable(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

/** Unbounded — крупные цифры температуры и заголовки: характер без «кукольности». */
val Unbounded = FontFamily(
    variable(R.font.unbounded, 400),
    variable(R.font.unbounded, 500),
    variable(R.font.unbounded, 600),
    variable(R.font.unbounded, 700),
)

/** Onest — основной текст: спокойный, хорошо читается на кириллице мелким кеглем. */
val Onest = FontFamily(
    variable(R.font.onest, 400),
    variable(R.font.onest, 500),
    variable(R.font.onest, 600),
    variable(R.font.onest, 700),
)

val WkTypography = Typography(
    displayLarge = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.Medium, fontSize = 92.sp, lineHeight = 96.sp, letterSpacing = (-0.04).em),
    displayMedium = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.Medium, fontSize = 52.sp, lineHeight = 58.sp, letterSpacing = (-0.03).em),
    displaySmall = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.Medium, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.02).em),
    headlineLarge = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.02).em),
    headlineMedium = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.Medium, fontSize = 23.sp, lineHeight = 29.sp, letterSpacing = (-0.01).em),
    headlineSmall = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 25.sp, letterSpacing = (-0.01).em),
    titleLarge = TextStyle(fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Onest, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Onest, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Onest, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Onest, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.02.em),
)
