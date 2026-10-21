package com.weatherkid.app.ui.art

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.weatherkid.app.domain.model.WeatherCondition
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SunCore = Color(0xFFFFC53D)
private val SunEdge = Color(0xFFFF9F1C)
private val MoonColor = Color(0xFFFFE3A3)
private val Drop = Color(0xFF4F86F7)
private val Bolt = Color(0xFFFFC83D)

/** Погодная иллюстрация. [animate] — лёгкая анимация для шапки экрана, без неё — статичная иконка. */
@Composable
fun WeatherArt(condition: WeatherCondition, isDay: Boolean, modifier: Modifier = Modifier, animate: Boolean = true) {
    if (!animate) {
        Canvas(modifier) { drawWeather(condition, isDay, 0f, 0f, 0f) }
        return
    }
    val t = rememberInfiniteTransition(label = "weather")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "spin")
    val drift by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(4_200), RepeatMode.Reverse), label = "drift")
    val fall by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1_400, easing = LinearEasing)), label = "fall")
    Canvas(modifier) { drawWeather(condition, isDay, spin, drift, fall) }
}

fun DrawScope.drawWeather(condition: WeatherCondition, isDay: Boolean, spin: Float, drift: Float, fall: Float) {
    val s = size.minDimension / 100f
    withTransform({
        translate((size.width - 100 * s) / 2, (size.height - 100 * s) / 2)
        scale(s, s, pivot = Offset.Zero)
    }) {
        val d = drift * 3f
        when (condition) {
            WeatherCondition.CLEAR -> if (isDay) sun(Offset(50f, 50f), 24f, spin) else moon(Offset(52f, 48f), 28f, withStars = true)
            WeatherCondition.PARTLY_CLOUDY -> {
                if (isDay) sun(Offset(38f, 38f), 19f, spin) else moon(Offset(38f, 36f), 20f, withStars = false)
                cloud(Offset(58f + d, 64f), 62f, light = true)
            }
            WeatherCondition.CLOUDY -> {
                cloud(Offset(40f - d, 44f), 50f, light = false)
                cloud(Offset(58f + d, 62f), 64f, light = true)
            }
            WeatherCondition.FOG -> {
                cloud(Offset(50f + d, 44f), 60f, light = true)
                val c = Color(0xFFB9C0CF)
                listOf(68f to 0f, 78f to 8f, 88f to -6f).forEach { (y, dx) ->
                    drawLine(c, Offset(18f + dx + d, y), Offset(82f + dx + d, y), 5f, StrokeCap.Round)
                }
            }
            WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> {
                drops(fall, heavy = condition == WeatherCondition.RAIN)
                cloud(Offset(50f + d, 46f), 66f, light = true)
            }
            WeatherCondition.SLEET -> {
                drops(fall, heavy = false)
                flakes(fall, offsetX = 10f)
                cloud(Offset(50f + d, 46f), 66f, light = true)
            }
            WeatherCondition.SNOW -> {
                flakes(fall, offsetX = 0f)
                cloud(Offset(50f + d, 44f), 66f, light = true)
            }
            WeatherCondition.THUNDER -> {
                drops(fall, heavy = true)
                cloud(Offset(50f + d, 44f), 68f, light = false, stormy = true)
                val bolt = Path().apply {
                    moveTo(52f, 54f); lineTo(42f, 72f); lineTo(50f, 72f); lineTo(45f, 90f); lineTo(62f, 66f); lineTo(53f, 66f); lineTo(58f, 54f); close()
                }
                drawPath(bolt, Bolt)
            }
        }
    }
}

private fun DrawScope.sun(c: Offset, r: Float, spin: Float) {
    rotate(spin, pivot = c) {
        for (i in 0 until 12) {
            val a = (i * 30.0) * PI / 180
            val from = Offset(c.x + (r * 1.28f) * cos(a).toFloat(), c.y + (r * 1.28f) * sin(a).toFloat())
            val len = if (i % 2 == 0) 1.62f else 1.48f
            val to = Offset(c.x + (r * len) * cos(a).toFloat(), c.y + (r * len) * sin(a).toFloat())
            drawLine(SunEdge.copy(alpha = 0.9f), from, to, r * 0.16f, StrokeCap.Round)
        }
    }
    drawCircle(SunEdge.copy(alpha = 0.18f), r * 1.18f, c)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE27A), SunCore, SunEdge), center = c - Offset(r * 0.3f, r * 0.3f), radius = r * 1.5f), r, c)
}

private fun DrawScope.moon(c: Offset, r: Float, withStars: Boolean) {
    val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c + Offset(r * 0.55f, -r * 0.35f), r * 0.9f)) }
    val crescent = Path().apply { op(disc, bite, PathOperation.Difference) }
    drawCircle(MoonColor.copy(alpha = 0.16f), r * 1.25f, c)
    drawPath(crescent, MoonColor)
    if (withStars) {
        listOf(Offset(78f, 26f) to 3f, Offset(84f, 52f) to 2f, Offset(70f, 76f) to 2.4f).forEach { (p, sr) -> star(p, sr) }
    }
}

fun DrawScope.star(p: Offset, r: Float, color: Color = MoonColor) {
    val path = Path().apply {
        moveTo(p.x, p.y - r * 2)
        quadraticTo(p.x, p.y, p.x + r * 2, p.y)
        quadraticTo(p.x, p.y, p.x, p.y + r * 2)
        quadraticTo(p.x, p.y, p.x - r * 2, p.y)
        quadraticTo(p.x, p.y, p.x, p.y - r * 2)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.cloud(c: Offset, w: Float, light: Boolean, stormy: Boolean = false) {
    val path = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                c.x - w / 2, c.y - w * 0.06f, c.x + w / 2, c.y + w * 0.26f,
                CornerRadius(w * 0.16f),
            ),
        )
        addOval(androidx.compose.ui.geometry.Rect(Offset(c.x - w * 0.2f, c.y - w * 0.02f), w * 0.22f))
        addOval(androidx.compose.ui.geometry.Rect(Offset(c.x + w * 0.08f, c.y - w * 0.1f), w * 0.29f))
        addOval(androidx.compose.ui.geometry.Rect(Offset(c.x + w * 0.33f, c.y + w * 0.06f), w * 0.17f))
    }
    val colors = when {
        stormy -> listOf(Color(0xFFA5A9C9), Color(0xFF7D82A8))
        light -> listOf(Color.White, Color(0xFFE4E9F4))
        else -> listOf(Color(0xFFE2E6F0), Color(0xFFBCC4D6))
    }
    translate(0f, 2.5f) { drawPath(path, Color(0x1A1E1C33)) }
    drawPath(path, Brush.verticalGradient(colors, startY = c.y - w * 0.4f, endY = c.y + w * 0.26f))
}

private fun DrawScope.drops(fall: Float, heavy: Boolean) {
    val xs = if (heavy) listOf(30f, 42f, 54f, 66f, 78f) else listOf(36f, 52f, 68f)
    xs.forEachIndexed { i, x ->
        val phase = (fall + i * 0.37f) % 1f
        val y = 62f + phase * 30f
        val alpha = 1f - phase * 0.8f
        drawLine(Drop.copy(alpha = alpha), Offset(x - 2f, y), Offset(x - 4.5f, y + 8f), 4f, StrokeCap.Round)
    }
}

private fun DrawScope.flakes(fall: Float, offsetX: Float) {
    listOf(30f, 46f, 62f, 76f).forEachIndexed { i, x ->
        val phase = (fall * 0.5f + i * 0.29f) % 1f
        val y = 64f + phase * 28f
        val p = Offset(x + offsetX + sin((phase + i) * 6f) * 2f, y)
        val alpha = 1f - phase * 0.7f
        drawCircle(Color(0xFF7E9BEB).copy(alpha = alpha), 4.2f, p)
        drawCircle(Color.White.copy(alpha = alpha), 2.8f, p)
    }
}
