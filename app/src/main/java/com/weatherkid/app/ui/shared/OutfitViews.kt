package com.weatherkid.app.ui.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weatherkid.app.domain.model.MissingItem
import com.weatherkid.app.domain.model.OutfitSlot
import com.weatherkid.app.domain.model.Rating
import com.weatherkid.app.ui.art.star
import com.weatherkid.app.ui.components.ItemTile
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.theme.Unbounded
import com.weatherkid.app.ui.theme.Wk

/** Комплект горизонтальной лентой: вещи в порядке одевания, с номерами шагов. */
@Composable
fun OutfitStrip(
    slots: List<OutfitSlot>,
    onClick: (OutfitSlot) -> Unit,
    modifier: Modifier = Modifier,
    tile: Dp = 96.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
) {
    LazyRow(modifier, contentPadding = contentPadding, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(slots, key = { _, s -> s.layer.name }) { index, slot ->
            Column(
                Modifier
                    .width(tile)
                    .press({ onClick(slot) }),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ItemTile(
                    category = slot.category,
                    color = Color(slot.color),
                    photoPath = slot.item?.photoPath,
                    modifier = Modifier
                        .size(tile)
                        .then(
                            if (slot.isPlaceholder) Modifier.border(
                                BorderStroke(1.5.dp, Wk.colors.inkFaint.copy(alpha = 0.5f)),
                                RoundedCornerShape(22.dp),
                            ) else Modifier,
                        ),
                    artPadding = tile * 0.14f,
                ) {
                    StepBadge(index + 1, Modifier.align(Alignment.TopStart).padding(7.dp))
                    if (slot.replacement != null) {
                        Text(
                            "замена",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(Wk.colors.accent)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    } else if (slot.risk != null) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Wk.colors.sun),
                            contentAlignment = Alignment.Center,
                        ) { Text("!", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    slot.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (slot.isPlaceholder) Wk.colors.inkSoft else Wk.colors.ink,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2,
                )
            }
        }
    }
}

@Composable
fun StepBadge(n: Int, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Wk.colors.card.copy(alpha = 0.94f)),
        contentAlignment = Alignment.Center,
    ) {
        Text("$n", fontFamily = Unbounded, fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.48f).sp, color = Wk.colors.ink)
    }
}

/** Честное предупреждение о незакрытом слое. */
@Composable
fun MissingRow(missing: MissingItem, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val c = Wk.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.sunSoft)
            .drawDashedBorder(c.sun.copy(alpha = 0.55f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.WarningAmber, null, tint = c.sun, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(missing.title, style = MaterialTheme.typography.titleSmall, color = c.ink)
            Text(missing.risk, style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            if (missing.unavailable != null) "Вернуть" else "Добавить",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = c.ink,
            modifier = Modifier
                .clip(CircleShape)
                .press(onAction)
                .background(c.card)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

fun Modifier.drawDashedBorder(color: Color, radius: Dp = 20.dp): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()),
    )
}

/** Лицо для оценки «холодно / комфортно / жарко». */
@Composable
fun FaceArt(rating: Rating, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension / 100f
        translate((size.width - 100 * s) / 2, (size.height - 100 * s) / 2) {
            scale(s, s, pivot = Offset.Zero) {
                val base = when (rating) {
                    Rating.COLD -> Color(0xFF7FA4FF)
                    Rating.OK -> Color(0xFF3FCB8E)
                    Rating.HOT -> Color(0xFFFFA24C)
                }
                drawCircle(base.copy(alpha = 0.22f), 48f, Offset(50f, 52f))
                drawCircle(base, 38f, Offset(50f, 52f))
                val ink = Color(0xFF1E1C33)
                drawCircle(ink, 4.6f, Offset(37f, 46f))
                drawCircle(ink, 4.6f, Offset(63f, 46f))
                when (rating) {
                    Rating.COLD -> {
                        val z = Path().apply {
                            moveTo(34f, 66f)
                            listOf(39f to 62f, 44f to 66f, 50f to 62f, 56f to 66f, 61f to 62f, 66f to 66f).forEach { (x, y) -> lineTo(x, y) }
                        }
                        drawPath(z, ink, style = Stroke(3.6f, cap = StrokeCap.Round))
                        star(Offset(84f, 18f), 4.5f, Color.White)
                        star(Offset(14f, 30f), 3f, Color.White)
                    }
                    Rating.OK -> {
                        drawPath(Path().apply { moveTo(35f, 60f); quadraticTo(50f, 75f, 65f, 60f) }, ink, style = Stroke(4f, cap = StrokeCap.Round))
                        drawCircle(Color(0xFFFF8E9E).copy(alpha = 0.55f), 5.5f, Offset(28f, 58f))
                        drawCircle(Color(0xFFFF8E9E).copy(alpha = 0.55f), 5.5f, Offset(72f, 58f))
                    }
                    Rating.HOT -> {
                        drawOval(ink, Offset(43f, 60f), androidx.compose.ui.geometry.Size(14f, 11f))
                        val drop = Path().apply {
                            moveTo(80f, 24f); quadraticTo(88f, 36f, 80f, 40f); quadraticTo(72f, 36f, 80f, 24f); close()
                        }
                        drawPath(drop, Color(0xFF4F86F7))
                    }
                }
            }
        }
    }
}
