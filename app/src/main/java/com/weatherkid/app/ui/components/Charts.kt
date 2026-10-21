package com.weatherkid.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weatherkid.app.domain.model.HourlyWeather
import com.weatherkid.app.domain.model.formatTemp
import com.weatherkid.app.ui.art.WeatherArt
import com.weatherkid.app.ui.theme.Unbounded
import com.weatherkid.app.ui.theme.Wk
import com.weatherkid.app.ui.theme.tempColor

@Immutable
data class CurveMarker(val hour: Float, val value: Double, val caption: String, val highlighted: Boolean)

/** Плавная кривая через точки (Catmull-Rom → кубические Безье). */
private fun smooth(points: List<Offset>): Path = Path().apply {
    if (points.isEmpty()) return@apply
    moveTo(points[0].x, points[0].y)
    for (i in 0 until points.size - 1) {
        val p0 = points.getOrElse(i - 1) { points[i] }
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points.getOrElse(i + 2) { p2 }
        val c1 = Offset(p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f)
        val c2 = Offset(p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f)
        cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
    }
}

/**
 * Температура «как ощущается» в течение дня с отметками выхода и возвращения.
 * Худшая точка, под которую рассчитан комплект, подсвечена.
 */
@Composable
fun DayCurve(
    points: List<Pair<Float, Double>>,
    markers: List<CurveMarker>,
    modifier: Modifier = Modifier,
    startHour: Float = 7f,
    endHour: Float = 21f,
) {
    if (points.size < 2) return
    val measurer = rememberTextMeasurer()
    val c = Wk.colors
    val valueStyle = MaterialTheme.typography.labelLarge.copy(fontFamily = Unbounded, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = c.ink)
    val captionStyle = MaterialTheme.typography.labelSmall.copy(color = c.inkSoft)
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = c.inkFaint, fontWeight = FontWeight.Medium)
    Canvas(modifier) {
        val top = 46.dp.toPx()
        val bottom = size.height - 26.dp.toPx()
        val values = points.map { it.second } + markers.map { it.value }
        val minT = values.min() - 1.5
        val maxT = values.max() + 1.5
        fun x(h: Float) = ((h - startHour) / (endHour - startHour)) * size.width
        fun y(t: Double) = bottom - ((t - minT) / (maxT - minT)).toFloat() * (bottom - top)

        val pts = points.map { Offset(x(it.first), y(it.second)) }
        val curve = smooth(pts)
        val avg = points.map { it.second }.average()
        val fill = Path().apply {
            addPath(curve)
            lineTo(pts.last().x, bottom)
            lineTo(pts.first().x, bottom)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(tempColor(avg).copy(alpha = 0.26f), tempColor(avg).copy(alpha = 0f)), top, bottom))
        drawPath(
            curve,
            Brush.horizontalGradient(points.map { tempColor(it.second) }, startX = pts.first().x, endX = pts.last().x),
            style = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round),
        )
        drawLine(c.hairline, Offset(0f, bottom), Offset(size.width, bottom), 1.dp.toPx())

        listOf(8, 12, 16, 20).forEach { h ->
            val label = measurer.measure("$h:00", axisStyle)
            drawText(label, topLeft = Offset((x(h.toFloat()) - label.size.width / 2f).coerceIn(0f, size.width - label.size.width), bottom + 6.dp.toPx()))
        }

        markers.forEach { m ->
            val p = Offset(x(m.hour), y(m.value))
            val accent = if (m.highlighted) c.accent else c.ink
            drawLine(
                accent.copy(alpha = 0.35f), Offset(p.x, p.y + 8.dp.toPx()), Offset(p.x, bottom), 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
            if (m.highlighted) drawCircle(c.accent.copy(alpha = 0.2f), 11.dp.toPx(), p)
            drawCircle(c.card, 6.5.dp.toPx(), p)
            drawCircle(accent, 4.5.dp.toPx(), p)
            val value = measurer.measure(formatTemp(m.value), valueStyle.copy(color = if (m.highlighted) c.accent else c.ink))
            val caption = measurer.measure(m.caption, captionStyle)
            val w = maxOf(value.size.width, caption.size.width)
            val left = (p.x - w / 2f).coerceIn(0f, size.width - w)
            val labelTop = (p.y - 14.dp.toPx() - value.size.height - caption.size.height).coerceAtLeast(0f)
            drawText(caption, topLeft = Offset(left + (w - caption.size.width) / 2f, labelTop))
            drawText(value, topLeft = Offset(left + (w - value.size.width) / 2f, labelTop + caption.size.height))
        }
    }
}

/** Почасовая лента: иконка, температура на кривой, вероятность осадков; часы прогулки выделены. */
@Composable
fun HourlyStrip(hours: List<HourlyWeather>, highlighted: (HourlyWeather) -> Boolean, modifier: Modifier = Modifier) {
    if (hours.isEmpty()) return
    val cell = 60.dp
    val measurer = rememberTextMeasurer()
    val c = Wk.colors
    val tempStyle = MaterialTheme.typography.labelLarge.copy(fontFamily = Unbounded, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = c.ink)
    Box(modifier.horizontalScroll(rememberScrollState())) {
        Box(Modifier.width(cell * hours.size).height(196.dp)) {
            Row(Modifier.fillMaxSize()) {
                hours.forEach { h ->
                    val hl = highlighted(h)
                    Column(
                        Modifier
                            .width(cell)
                            .fillMaxHeight()
                            .padding(horizontal = 3.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (hl) c.sunSoft else Color.Transparent)
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "%02d:00".format(h.time.hour),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hl) c.sun else c.inkSoft,
                        )
                        Spacer(Modifier.height(6.dp))
                        WeatherArt(h.condition, h.isDay, Modifier.size(32.dp), animate = false)
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (h.precipProbability > 0) "${h.precipProbability}%" else "—",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (h.precipProbability >= 40) Color(0xFF4F86F7) else c.inkFaint,
                        )
                    }
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                val cw = cell.toPx()
                val top = 92.dp.toPx()
                val bottom = 150.dp.toPx()
                val minT = hours.minOf { it.temp }
                val maxT = hours.maxOf { it.temp }
                val span = (maxT - minT).coerceAtLeast(1.0)
                val pts = hours.mapIndexed { i, h ->
                    Offset(cw * i + cw / 2, bottom - ((h.temp - minT) / span).toFloat() * (bottom - top))
                }
                drawPath(
                    smooth(pts),
                    Brush.horizontalGradient(hours.map { tempColor(it.temp) }, startX = pts.first().x, endX = pts.last().x),
                    style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round),
                )
                pts.forEachIndexed { i, p ->
                    drawCircle(c.card, 4.dp.toPx(), p)
                    drawCircle(tempColor(hours[i].temp), 2.6.dp.toPx(), p)
                    val label = measurer.measure(formatTemp(hours[i].temp), tempStyle)
                    drawText(label, topLeft = Offset(p.x - label.size.width / 2f, p.y - label.size.height - 6.dp.toPx()))
                }
            }
        }
    }
}

/** Полоса диапазона min…max дня на общей шкале недели. */
@Composable
fun RangeBar(min: Double, max: Double, weekMin: Double, weekMax: Double, modifier: Modifier = Modifier) {
    val track = Wk.colors.muted
    Canvas(modifier.height(8.dp)) {
        val span = (weekMax - weekMin).coerceAtLeast(1.0)
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        val from = ((min - weekMin) / span).toFloat() * size.width
        val to = ((max - weekMin) / span).toFloat() * size.width
        drawRoundRect(
            Brush.horizontalGradient(listOf(tempColor(min), tempColor(max)), startX = from, endX = to),
            topLeft = Offset(from, 0f),
            size = Size((to - from).coerceAtLeast(size.height), size.height),
            cornerRadius = r,
        )
    }
}

/** Столбики точности рекомендаций по неделям. */
@Composable
fun AccuracyBars(values: List<Float>, modifier: Modifier = Modifier) {
    val c = Wk.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            Box(
                Modifier
                    .width(12.dp)
                    .fillMaxHeight(v.coerceIn(0.08f, 1f))
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (i == values.lastIndex) c.mint else c.mint.copy(alpha = 0.28f)),
            )
        }
    }
}
