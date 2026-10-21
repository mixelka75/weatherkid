package com.weatherkid.app.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.weatherkid.app.domain.model.ClothingShape

/** Плоская иллюстрация вещи в её собственном цвете. Рисуется в сетке 100×100. */
@Composable
fun ClothingArt(shape: ClothingShape, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawClothing(shape, color) }
}

fun Color.shade(f: Float) = lerp(this, Color(0xFF14122A), f)
fun Color.tint(f: Float) = lerp(this, Color.White, f)

fun DrawScope.drawClothing(shape: ClothingShape, color: Color) {
    val s = size.minDimension / 100f
    withTransform({
        translate((size.width - 100 * s) / 2, (size.height - 100 * s) / 2)
        scale(s, s, pivot = Offset.Zero)
    }) {
        when (shape) {
            ClothingShape.TSHIRT -> tshirt(color)
            ClothingShape.LONGSLEEVE -> longsleeve(color)
            ClothingShape.THERMAL -> thermal(color)
            ClothingShape.FLEECE -> fleece(color)
            ClothingShape.SWEATER -> sweater(color)
            ClothingShape.WINDBREAKER -> windbreaker(color)
            ClothingShape.RAINCOAT -> raincoat(color)
            ClothingShape.JACKET -> jacket(color)
            ClothingShape.PUFFER -> puffer(color)
            ClothingShape.OVERALL -> overall(color)
            ClothingShape.PANTS -> pants(color)
            ClothingShape.SHORTS -> shorts(color)
            ClothingShape.SNOW_PANTS -> snowPants(color)
            ClothingShape.SNEAKERS -> pair { sneaker(it) }.invoke(this, color)
            ClothingShape.SANDALS -> pair { sandal(it) }.invoke(this, color)
            ClothingShape.RAIN_BOOTS -> pair { rainBoot(it) }.invoke(this, color)
            ClothingShape.WINTER_BOOTS -> pair { winterBoot(it) }.invoke(this, color)
            ClothingShape.BEANIE -> beanie(color)
            ClothingShape.SUN_HAT -> sunHat(color)
            ClothingShape.MITTENS -> mittens(color)
            ClothingShape.SCARF -> scarf(color)
        }
    }
}

private fun line(a: Offset, b: Offset) = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y) }

// ---------- Верх ----------

private fun teePath() = Path().apply {
    moveTo(36f, 14f)
    cubicTo(40f, 22f, 60f, 22f, 64f, 14f)
    lineTo(80f, 20f); quadraticTo(84f, 21.5f, 86f, 25f)
    lineTo(95f, 40f); quadraticTo(96f, 43f, 93f, 45f)
    lineTo(83f, 50f); quadraticTo(80f, 51f, 79f, 48f)
    lineTo(77f, 44f); lineTo(77f, 86f); quadraticTo(77f, 90f, 73f, 90f)
    lineTo(27f, 90f); quadraticTo(23f, 90f, 23f, 86f)
    lineTo(23f, 44f); lineTo(21f, 48f); quadraticTo(20f, 51f, 17f, 50f)
    lineTo(7f, 45f); quadraticTo(4f, 43f, 5f, 40f)
    lineTo(14f, 25f); quadraticTo(16f, 21.5f, 20f, 20f)
    close()
}

private fun longPath(inset: Float = 0f) = Path().apply {
    moveTo(36f, 14f)
    cubicTo(40f, 22f, 60f, 22f, 64f, 14f)
    lineTo(78f - inset, 19f); quadraticTo(83f - inset, 20.5f, 85f - inset, 25f)
    lineTo(94f - inset, 70f); quadraticTo(95f - inset, 74f, 91f - inset, 75f)
    lineTo(85f - inset, 76f); quadraticTo(81f - inset, 76.5f, 80f - inset, 73f)
    lineTo(77f - inset, 52f); lineTo(77f - inset, 86f); quadraticTo(77f - inset, 90f, 73f - inset, 90f)
    lineTo(27f + inset, 90f); quadraticTo(23f + inset, 90f, 23f + inset, 86f)
    lineTo(23f + inset, 52f); lineTo(20f + inset, 73f); quadraticTo(19f + inset, 76.5f, 15f + inset, 76f)
    lineTo(9f + inset, 75f); quadraticTo(5f + inset, 74f, 6f + inset, 70f)
    lineTo(15f + inset, 25f); quadraticTo(17f + inset, 20.5f, 22f + inset, 19f)
    close()
}

private fun DrawScope.neckline(color: Color) {
    drawPath(
        Path().apply { moveTo(36f, 14f); cubicTo(40f, 22f, 60f, 22f, 64f, 14f) },
        color.shade(0.28f), style = Stroke(3.5f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.cuffs(color: Color) {
    val c = color.shade(0.16f)
    drawPath(line(Offset(80.5f, 70f), Offset(93.5f, 68f)), c, style = Stroke(5f, cap = StrokeCap.Round))
    drawPath(line(Offset(19.5f, 70f), Offset(6.5f, 68f)), c, style = Stroke(5f, cap = StrokeCap.Round))
    drawRoundRect(c, Offset(23f, 83f), Size(54f, 7f), CornerRadius(3f))
}

private fun DrawScope.tshirt(color: Color) {
    val p = teePath()
    drawPath(p, color)
    clipPath(p) { drawRect(color.shade(0.08f), Offset(23f, 80f), Size(54f, 10f)) }
    neckline(color)
    // принт на груди
    drawCircle(color.tint(0.55f), 8f, Offset(50f, 52f))
    drawCircle(color, 3.5f, Offset(50f, 52f))
}

private fun DrawScope.longsleeve(color: Color) {
    val p = longPath()
    drawPath(p, color)
    clipPath(p) {
        listOf(38f, 54f, 70f).forEach { y -> drawRect(color.tint(0.42f), Offset(0f, y), Size(100f, 6f)) }
    }
    neckline(color)
}

private fun DrawScope.thermal(color: Color) {
    val p = longPath()
    drawPath(p, color)
    clipPath(p) {
        val dot = color.shade(0.14f)
        var y = 30f
        var row = 0
        while (y < 88f) {
            var x = if (row % 2 == 0) 14f else 19f
            while (x < 90f) {
                drawCircle(dot, 1.3f, Offset(x, y)); x += 10f
            }
            y += 8f; row++
        }
    }
    cuffs(color)
    neckline(color)
}

private fun DrawScope.fleece(color: Color) {
    val p = longPath()
    drawPath(p, color)
    clipPath(p) { drawRect(color.tint(0.16f), Offset(23f, 30f), Size(27f, 60f)) }
    drawRoundRect(color.shade(0.18f), Offset(36f, 8f), Size(28f, 11f), CornerRadius(5f))
    drawPath(line(Offset(50f, 14f), Offset(50f, 89f)), color.shade(0.38f), style = Stroke(2.6f, cap = StrokeCap.Round))
    drawRoundRect(color.shade(0.45f), Offset(47.5f, 20f), Size(5f, 9f), CornerRadius(2.5f))
    cuffs(color)
}

private fun DrawScope.sweater(color: Color) {
    val p = longPath()
    drawPath(p, color)
    val knit = color.tint(0.5f)
    listOf(44f, 58f).forEach { y ->
        val z = Path().apply {
            moveTo(25f, y)
            var x = 25f
            var up = true
            while (x < 75f) { x += 5f; lineTo(x, if (up) y - 4f else y); up = !up }
        }
        clipPath(p) { drawPath(z, knit, style = Stroke(2.6f, cap = StrokeCap.Round)) }
    }
    cuffs(color)
    drawRoundRect(color.shade(0.2f), Offset(37f, 10f), Size(26f, 8f), CornerRadius(4f))
}

// ---------- Верхняя одежда ----------

private fun coatPath(bottom: Float = 92f, flare: Float = 0f) = Path().apply {
    moveTo(34f, 12f); lineTo(66f, 12f)
    lineTo(80f, 18f); quadraticTo(86f, 20f, 88f, 26f)
    lineTo(95f, 70f); quadraticTo(96f, 75f, 91f, 76f)
    lineTo(85f, 77f); quadraticTo(81f, 77.5f, 80f, 73f)
    lineTo(78f, 54f); lineTo(78f + flare, bottom - 4f); quadraticTo(78f + flare, bottom, 74f + flare, bottom)
    lineTo(26f - flare, bottom); quadraticTo(22f - flare, bottom, 22f - flare, bottom - 4f)
    lineTo(22f, 54f); lineTo(20f, 73f); quadraticTo(19f, 77.5f, 15f, 77f)
    lineTo(9f, 76f); quadraticTo(4f, 75f, 5f, 70f)
    lineTo(12f, 26f); quadraticTo(14f, 20f, 20f, 18f)
    close()
}

private fun DrawScope.zipper(color: Color, from: Float = 14f, to: Float = 91f) {
    drawPath(line(Offset(50f, from), Offset(50f, to)), color.shade(0.35f), style = Stroke(2.6f, cap = StrokeCap.Round))
}

private fun DrawScope.jacket(color: Color) {
    val p = coatPath()
    drawPath(p, color)
    clipPath(p) { drawRect(color.tint(0.14f), Offset(22f, 12f), Size(28f, 80f)) }
    drawRoundRect(color.shade(0.16f), Offset(33f, 5f), Size(34f, 14f), CornerRadius(6f))
    zipper(color)
    val pocket = color.shade(0.22f)
    drawPath(line(Offset(29f, 66f), Offset(40f, 61f)), pocket, style = Stroke(3.2f, cap = StrokeCap.Round))
    drawPath(line(Offset(60f, 61f), Offset(71f, 66f)), pocket, style = Stroke(3.2f, cap = StrokeCap.Round))
    drawPath(line(Offset(81f, 71f), Offset(94f, 69f)), pocket, style = Stroke(4f, cap = StrokeCap.Round))
    drawPath(line(Offset(19f, 71f), Offset(6f, 69f)), pocket, style = Stroke(4f, cap = StrokeCap.Round))
}

private fun DrawScope.puffer(color: Color) {
    drawRoundRect(color.shade(0.12f), Offset(29f, 0f), Size(42f, 22f), CornerRadius(11f))
    val p = coatPath()
    drawPath(p, color)
    clipPath(p) {
        val q = color.shade(0.2f)
        listOf(34f, 48f, 62f, 76f).forEach { y ->
            drawPath(Path().apply { moveTo(0f, y); quadraticTo(50f, y + 4f, 100f, y) }, q, style = Stroke(2.4f))
        }
        drawRect(color.tint(0.12f), Offset(22f, 12f), Size(28f, 80f))
    }
    drawRoundRect(color.shade(0.1f), Offset(34f, 8f), Size(32f, 10f), CornerRadius(5f))
    zipper(color)
}

private fun DrawScope.windbreaker(color: Color) {
    val p = coatPath(bottom = 88f)
    drawPath(p, color)
    clipPath(p) {
        drawRect(color.tint(0.45f), Offset(0f, 36f), Size(100f, 10f))
        drawRect(color.shade(0.14f), Offset(22f, 80f), Size(56f, 8f))
    }
    drawRoundRect(color.shade(0.14f), Offset(35f, 7f), Size(30f, 10f), CornerRadius(5f))
    zipper(color, to = 87f)
}

private fun DrawScope.raincoat(color: Color) {
    drawPath(Path().apply { moveTo(31f, 22f); cubicTo(31f, -2f, 69f, -2f, 69f, 22f); close() }, color.shade(0.1f))
    val p = coatPath(bottom = 95f, flare = 4f)
    drawPath(p, color)
    clipPath(p) { drawRect(color.tint(0.25f), Offset(20f, 12f), Size(12f, 84f)) }
    drawPath(Path().apply { moveTo(36f, 16f); quadraticTo(50f, 26f, 64f, 16f) }, color.shade(0.25f), style = Stroke(3f, cap = StrokeCap.Round))
    listOf(40f, 56f, 72f).forEach { drawCircle(color.shade(0.4f), 3f, Offset(50f, it)) }
}

private fun DrawScope.overall(color: Color) {
    val p = Path().apply {
        moveTo(34f, 8f); lineTo(66f, 8f)
        lineTo(78f, 14f); quadraticTo(84f, 16f, 86f, 22f)
        lineTo(94f, 56f); quadraticTo(95f, 60f, 91f, 61f)
        lineTo(86f, 62f); quadraticTo(82f, 62.5f, 81f, 59f)
        lineTo(78f, 46f); lineTo(78f, 90f); quadraticTo(78f, 94f, 74f, 94f)
        lineTo(56f, 94f); quadraticTo(53f, 94f, 53f, 91f)
        lineTo(51f, 62f); lineTo(49f, 62f)
        lineTo(47f, 91f); quadraticTo(47f, 94f, 44f, 94f)
        lineTo(26f, 94f); quadraticTo(22f, 94f, 22f, 90f)
        lineTo(22f, 46f); lineTo(19f, 59f); quadraticTo(18f, 62.5f, 14f, 62f)
        lineTo(9f, 61f); quadraticTo(5f, 60f, 6f, 56f)
        lineTo(14f, 22f); quadraticTo(16f, 16f, 22f, 14f)
        close()
    }
    drawPath(p, color)
    clipPath(p) {
        drawRect(color.tint(0.13f), Offset(22f, 8f), Size(28f, 54f))
        drawRect(Color.White.copy(alpha = 0.75f), Offset(0f, 84f), Size(100f, 3.5f))
    }
    drawRoundRect(color.shade(0.15f), Offset(35f, 2f), Size(30f, 12f), CornerRadius(6f))
    zipper(color, from = 10f, to = 58f)
    val pad = color.shade(0.14f)
    drawRoundRect(pad, Offset(26f, 70f), Size(18f, 9f), CornerRadius(4f))
    drawRoundRect(pad, Offset(56f, 70f), Size(18f, 9f), CornerRadius(4f))
}

// ---------- Низ ----------

private fun DrawScope.pants(color: Color) {
    val p = Path().apply {
        moveTo(26f, 10f); lineTo(74f, 10f)
        lineTo(78f, 88f); quadraticTo(78f, 92f, 74f, 92f)
        lineTo(58f, 92f); quadraticTo(54f, 92f, 54f, 88f)
        lineTo(50f, 36f); lineTo(46f, 88f); quadraticTo(46f, 92f, 42f, 92f)
        lineTo(26f, 92f); quadraticTo(22f, 92f, 22f, 88f)
        close()
    }
    drawPath(p, color)
    clipPath(p) { drawRect(color.tint(0.12f), Offset(22f, 10f), Size(28f, 82f)) }
    drawRoundRect(color.shade(0.18f), Offset(25f, 8f), Size(50f, 9f), CornerRadius(3f))
    val seam = color.shade(0.28f)
    drawPath(line(Offset(50f, 18f), Offset(50f, 32f)), seam, style = Stroke(2.2f, cap = StrokeCap.Round))
    drawPath(Path().apply { moveTo(29f, 18f); quadraticTo(33f, 27f, 40f, 24f) }, seam, style = Stroke(2.2f, cap = StrokeCap.Round))
    drawPath(Path().apply { moveTo(71f, 18f); quadraticTo(67f, 27f, 60f, 24f) }, seam, style = Stroke(2.2f, cap = StrokeCap.Round))
}

private fun DrawScope.shorts(color: Color) {
    val p = Path().apply {
        moveTo(24f, 22f); lineTo(76f, 22f)
        lineTo(82f, 70f); quadraticTo(83f, 74f, 79f, 74f)
        lineTo(58f, 74f); quadraticTo(54f, 74f, 54f, 70f)
        lineTo(50f, 46f); lineTo(46f, 70f); quadraticTo(46f, 74f, 42f, 74f)
        lineTo(21f, 74f); quadraticTo(17f, 74f, 18f, 70f)
        close()
    }
    drawPath(p, color)
    clipPath(p) { drawRect(color.shade(0.1f), Offset(0f, 66f), Size(100f, 8f)) }
    drawRoundRect(color.shade(0.18f), Offset(23f, 20f), Size(54f, 9f), CornerRadius(3f))
    drawCircle(Color.White.copy(alpha = 0.85f), 1.8f, Offset(46f, 25f))
    drawCircle(Color.White.copy(alpha = 0.85f), 1.8f, Offset(54f, 25f))
}

private fun DrawScope.snowPants(color: Color) {
    val strap = color.shade(0.2f)
    drawPath(line(Offset(35f, 16f), Offset(30f, 3f)), strap, style = Stroke(5f, cap = StrokeCap.Round))
    drawPath(line(Offset(65f, 16f), Offset(70f, 3f)), strap, style = Stroke(5f, cap = StrokeCap.Round))
    drawRoundRect(color, Offset(32f, 12f), Size(36f, 22f), CornerRadius(6f))
    val p = Path().apply {
        moveTo(23f, 26f); lineTo(77f, 26f)
        lineTo(81f, 88f); quadraticTo(81f, 93f, 76f, 93f)
        lineTo(57f, 93f); quadraticTo(53f, 93f, 53f, 89f)
        lineTo(50f, 50f); lineTo(47f, 89f); quadraticTo(47f, 93f, 43f, 93f)
        lineTo(24f, 93f); quadraticTo(19f, 93f, 19f, 88f)
        close()
    }
    drawPath(p, color)
    clipPath(p) {
        drawRect(color.tint(0.12f), Offset(19f, 26f), Size(31f, 67f))
        drawRect(Color.White.copy(alpha = 0.8f), Offset(0f, 82f), Size(100f, 3.5f))
    }
    drawRoundRect(color.shade(0.15f), Offset(25f, 62f), Size(19f, 10f), CornerRadius(4f))
    drawRoundRect(color.shade(0.15f), Offset(56f, 62f), Size(19f, 10f), CornerRadius(4f))
    drawRoundRect(color.shade(0.25f), Offset(43f, 16f), Size(14f, 8f), CornerRadius(3f))
}

// ---------- Обувь: рисуем парой, задняя чуть темнее ----------

private fun pair(single: DrawScope.(Color) -> Unit): DrawScope.(Color) -> Unit = { color ->
    translate(30f, 6f) { scale(0.92f, 0.92f, pivot = Offset.Zero) { single(color.shade(0.22f)) } }
    translate(6f, 22f) { single(color) }
}

private fun DrawScope.rainBoot(color: Color) {
    val p = Path().apply {
        moveTo(9f, 4f); lineTo(31f, 4f); quadraticTo(34f, 4f, 34f, 8f)
        lineTo(34f, 46f); lineTo(51f, 51f); quadraticTo(60f, 54f, 60f, 63f)
        lineTo(60f, 68f); lineTo(6f, 68f); lineTo(6f, 8f); quadraticTo(6f, 4f, 9f, 4f)
        close()
    }
    drawPath(p, color)
    drawRoundRect(color.shade(0.14f), Offset(4f, 2f), Size(32f, 9f), CornerRadius(4f))
    drawRoundRect(color.shade(0.45f), Offset(4f, 66f), Size(58f, 8f), CornerRadius(4f))
    drawPath(line(Offset(13f, 16f), Offset(13f, 48f)), color.tint(0.5f), style = Stroke(3f, cap = StrokeCap.Round))
}

private fun DrawScope.winterBoot(color: Color) {
    val p = Path().apply {
        moveTo(8f, 14f); lineTo(34f, 14f)
        lineTo(35f, 44f); lineTo(52f, 49f); quadraticTo(61f, 52f, 61f, 61f)
        lineTo(61f, 68f); lineTo(6f, 68f); lineTo(6f, 18f)
        close()
    }
    drawPath(p, color)
    val fur = Color(0xFFF4ECDD)
    for (i in 0..4) drawCircle(fur, 5.2f, Offset(9f + i * 6.4f, 12f))
    drawRect(fur, Offset(5f, 10f), Size(32f, 6f))
    val lace = color.tint(0.55f)
    listOf(26f, 33f, 40f).forEach { y -> drawPath(line(Offset(27f, y), Offset(36f, y + 2f)), lace, style = Stroke(2.4f, cap = StrokeCap.Round)) }
    drawRoundRect(color.shade(0.5f), Offset(4f, 65f), Size(59f, 10f), CornerRadius(4f))
}

private fun DrawScope.sneaker(color: Color) {
    val p = Path().apply {
        moveTo(6f, 46f); quadraticTo(6f, 32f, 17f, 32f)
        lineTo(28f, 32f); quadraticTo(34f, 32f, 38f, 38f)
        lineTo(44f, 46f); quadraticTo(48f, 50f, 56f, 51f)
        lineTo(61f, 52f); quadraticTo(70f, 54f, 70f, 62f)
        lineTo(70f, 64f); lineTo(6f, 64f)
        close()
    }
    drawPath(p, color)
    drawRoundRect(Color(0xFFF7F5F0), Offset(4f, 60f), Size(68f, 10f), CornerRadius(5f))
    drawRoundRect(Color(0x22000000), Offset(4f, 66f), Size(68f, 4f), CornerRadius(2f))
    drawPath(Path().apply { moveTo(12f, 54f); quadraticTo(30f, 56f, 50f, 46f) }, color.tint(0.55f), style = Stroke(3.5f, cap = StrokeCap.Round))
    val lace = color.shade(0.3f)
    listOf(36f to 38f, 40f to 43f).forEach { (x, y) -> drawPath(line(Offset(x - 6f, y - 3f), Offset(x, y)), lace, style = Stroke(2.2f, cap = StrokeCap.Round)) }
}

private fun DrawScope.sandal(color: Color) {
    drawRoundRect(color.shade(0.35f), Offset(4f, 60f), Size(66f, 9f), CornerRadius(4.5f))
    drawPath(Path().apply { moveTo(16f, 60f); quadraticTo(22f, 44f, 34f, 46f); quadraticTo(42f, 48f, 44f, 60f) }, color, style = Stroke(7f, cap = StrokeCap.Round))
    drawPath(Path().apply { moveTo(46f, 60f); quadraticTo(54f, 48f, 64f, 56f) }, color, style = Stroke(6f, cap = StrokeCap.Round))
    drawCircle(color.tint(0.5f), 3f, Offset(30f, 47f))
}

// ---------- Аксессуары ----------

private fun DrawScope.beanie(color: Color) {
    val dome = Path().apply { moveTo(18f, 66f); cubicTo(18f, 26f, 82f, 26f, 82f, 66f); close() }
    drawPath(dome, color)
    clipPath(dome) {
        val rib = color.shade(0.12f)
        listOf(34f, 50f, 66f).forEach { x ->
            drawPath(Path().apply { moveTo(x, 66f); quadraticTo(50f + (x - 50f) * 0.4f, 40f, 50f, 30f) }, rib, style = Stroke(2.2f))
        }
    }
    drawRoundRect(color.shade(0.18f), Offset(13f, 60f), Size(74f, 20f), CornerRadius(8f))
    val rib = color.shade(0.3f)
    var x = 20f
    while (x < 82f) { drawPath(line(Offset(x, 64f), Offset(x, 76f)), rib, style = Stroke(1.8f, cap = StrokeCap.Round)); x += 6f }
    val pom = color.tint(0.6f)
    drawCircle(pom, 10f, Offset(50f, 24f))
    drawCircle(pom.tint(0.4f), 4f, Offset(46f, 20f))
}

private fun DrawScope.sunHat(color: Color) {
    drawOval(color.shade(0.12f), Offset(6f, 54f), Size(88f, 24f))
    drawPath(Path().apply { moveTo(26f, 64f); cubicTo(26f, 26f, 74f, 26f, 74f, 64f); close() }, color)
    drawRoundRect(Color(0xFFFF7A5C), Offset(26.5f, 53f), Size(47f, 7f), CornerRadius(2f))
    drawOval(color.tint(0.3f), Offset(34f, 36f), Size(14f, 8f))
}

private fun DrawScope.mitten(color: Color) {
    val p = Path().apply {
        moveTo(10f, 22f); quadraticTo(10f, 4f, 25f, 4f); quadraticTo(40f, 4f, 40f, 22f)
        lineTo(40f, 54f); lineTo(10f, 54f)
        close()
    }
    drawPath(Path().apply { moveTo(11f, 32f); quadraticTo(-1f, 30f, 1f, 41f); quadraticTo(3f, 50f, 12f, 48f); close() }, color.shade(0.08f))
    drawPath(p, color)
    drawCircle(color.tint(0.55f), 5f, Offset(27f, 28f))
    drawRoundRect(color.shade(0.22f), Offset(8f, 52f), Size(34f, 13f), CornerRadius(4f))
    var x = 13f
    while (x < 40f) { drawPath(line(Offset(x, 55f), Offset(x, 62f)), color.shade(0.35f), style = Stroke(1.6f, cap = StrokeCap.Round)); x += 5f }
}

private fun DrawScope.mittens(color: Color) {
    translate(52f, 22f) { scale(-1f, 1f, pivot = Offset(25f, 35f)) { mitten(color.shade(0.18f)) } }
    translate(10f, 26f) { mitten(color) }
}

private fun DrawScope.scarf(color: Color) {
    drawPath(Path().apply { moveTo(20f, 30f); cubicTo(20f, 52f, 80f, 52f, 80f, 30f) }, color.shade(0.15f), style = Stroke(16f, cap = StrokeCap.Round))
    drawPath(Path().apply { moveTo(22f, 28f); cubicTo(26f, 44f, 74f, 44f, 78f, 28f) }, color, style = Stroke(13f, cap = StrokeCap.Round))
    withTransform({ rotate(-8f, pivot = Offset(64f, 40f)) }) {
        drawRoundRect(color, Offset(56f, 38f), Size(17f, 46f), CornerRadius(5f))
        drawRect(color.tint(0.5f), Offset(56f, 52f), Size(17f, 5f))
        drawRect(color.tint(0.5f), Offset(56f, 66f), Size(17f, 5f))
        var x = 58f
        while (x < 73f) { drawPath(line(Offset(x, 84f), Offset(x, 92f)), color.shade(0.1f), style = Stroke(2f, cap = StrokeCap.Round)); x += 4f }
    }
}
