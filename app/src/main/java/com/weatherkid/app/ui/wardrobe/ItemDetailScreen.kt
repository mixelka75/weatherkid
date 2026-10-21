package com.weatherkid.app.ui.wardrobe

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.pluralTimes
import com.weatherkid.app.ui.components.CircleIconButton
import com.weatherkid.app.ui.components.IconBadge
import com.weatherkid.app.ui.components.ItemTile
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.components.WkCard
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.components.statusColor
import com.weatherkid.app.ui.components.statusIcon
import com.weatherkid.app.ui.shared.dateLabel
import com.weatherkid.app.ui.theme.Wk
import com.weatherkid.app.ui.theme.tempColor
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun ItemDetailScreen(id: Long, onBack: () -> Unit, onEdit: (Long) -> Unit, vm: ItemDetailViewModel = hiltViewModel()) {
    LaunchedEffect(id) { vm.init(id) }
    val item by vm.item.collectAsStateWithLifecycle()
    val wear by vm.wearDays.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    val c = Wk.colors
    StatusBarIcons(dark = !c.isDark)
    val it = item ?: return

    Column(
        Modifier
            .fillMaxSize()
            .background(c.paper)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.08f),
        ) {
            ItemTile(it.category, Color(it.color), Modifier.fillMaxSize(), photoPath = it.photoPath, corner = 0.dp, artPadding = 64.dp)
            Row(
                Modifier
                    .statusBarsPadding()
                    .padding(16.dp)
                    .fillMaxWidth(),
            ) {
                CircleIconButton(Icons.AutoMirrored.Rounded.ArrowBack, onBack, contentDescription = "Назад")
                Spacer(Modifier.weight(1f))
                CircleIconButton(Icons.Rounded.Edit, { onEdit(it.id) }, contentDescription = "Редактировать")
                Spacer(Modifier.width(8.dp))
                CircleIconButton(Icons.Rounded.DeleteOutline, { confirmDelete = true }, contentDescription = "Удалить", tint = c.danger)
            }
        }
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .padding(top = 20.dp),
        ) {
            Text(it.name, style = MaterialTheme.typography.headlineMedium, color = c.ink)
            Text("${it.layer.title} · ${it.category.title} · ${it.season.title.lowercase()}", style = MaterialTheme.typography.bodyMedium, color = c.inkSoft)
            Spacer(Modifier.height(16.dp))

            WkCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Для погоды", style = MaterialTheme.typography.bodyMedium, color = c.inkSoft, modifier = Modifier.weight(1f))
                    Text(it.rangeLabel, style = MaterialTheme.typography.titleSmall, color = c.ink)
                }
                Spacer(Modifier.height(10.dp))
                RangeScale(it.minTemp, it.maxTemp)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Feature(Icons.Rounded.Umbrella, if (it.waterproof) "Непромокаемая" else "Промокает", it.waterproof)
                    Feature(Icons.Rounded.Air, if (it.windproof) "Ветрозащита" else "Продувается", it.windproof)
                }
            }

            Text("Где сейчас", style = MaterialTheme.typography.titleMedium, color = c.ink, modifier = Modifier.padding(top = 20.dp, bottom = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ItemStatus.entries.forEach { s ->
                    val selected = it.status == s
                    val tone = statusColor(s)
                    val bg by animateColorAsState(if (selected) tone.copy(alpha = 0.16f) else c.card, label = "st")
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .press({ vm.setStatus(s) })
                            .background(bg)
                            .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) tone else c.hairline), RoundedCornerShape(20.dp))
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(statusIcon(s), null, tint = tone, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(s.short, style = MaterialTheme.typography.labelSmall, color = c.ink)
                    }
                }
            }
            Text(
                if (it.isAvailable) "Вещь участвует в подборе комплектов" else "Пока вещь не на месте, мы её не предлагаем",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkSoft,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )

            WkCard(Modifier.padding(top = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.History, c.mint, c.mintSoft)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        val last = wear.firstOrNull()
                        Text(
                            if (wear.isEmpty()) "Ещё не надевали" else "Носили ${wear.size} ${pluralTimes(wear.size)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.ink,
                        )
                        Text(
                            last?.let { "Последний раз — ${relative(it)}. Ротация работает: вещи не забываются" }
                                ?: "Появится в комплекте, когда подойдёт по погоде",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkSoft,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                WearHeatmap(wear.toSet())
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить «${it.name}»?") },
            text = { Text("Вещь и её фото удалятся с устройства, а история ношения — из статистики.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.delete(onBack) }) { Text("Удалить", color = c.danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Оставить", color = c.ink) } },
            containerColor = c.card,
        )
    }
}

private fun relative(date: LocalDate): String {
    val days = ChronoUnit.DAYS.between(date, LocalDate.now())
    return when (days) {
        0L -> "сегодня"
        1L -> "вчера"
        2L, 3L, 4L -> "$days дня назад"
        else -> dateLabel(date)
    }
}

@Composable
private fun Feature(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, on: Boolean) {
    val c = Wk.colors
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (on) c.frostSoft else c.muted)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (on) c.frost else c.inkFaint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (on) c.ink else c.inkSoft)
    }
}

@Composable
private fun RangeScale(min: Int, max: Int) {
    val c = Wk.colors
    Canvas(Modifier.fillMaxWidth().height(10.dp)) {
        val from = -30f
        val to = 35f
        val r = CornerRadius(size.height / 2)
        drawRoundRect(c.muted, cornerRadius = r)
        val l = (min - from) / (to - from) * size.width
        val rr = (max - from) / (to - from) * size.width
        drawRoundRect(
            Brush.horizontalGradient(listOf(tempColor(min.toDouble()), tempColor(max.toDouble())), startX = l, endX = rr),
            topLeft = Offset(l, 0f),
            size = Size(rr - l, size.height),
            cornerRadius = r,
        )
    }
}

/** Пять недель ношения: каждая клетка — день. */
@Composable
private fun WearHeatmap(days: Set<LocalDate>) {
    val c = Wk.colors
    val today = LocalDate.now()
    val start = today.minusDays(34)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        for (week in 0 until 5) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (d in 0 until 7) {
                    val date = start.plusDays((week * 7 + d).toLong())
                    val worn = date in days
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                when {
                                    worn -> c.mint
                                    date == today -> c.mutedStrong
                                    else -> c.muted
                                },
                            ),
                    )
                }
            }
        }
        Row {
            Text("5 недель назад", style = MaterialTheme.typography.labelSmall, color = c.inkFaint, modifier = Modifier.weight(1f))
            Text("сегодня", style = MaterialTheme.typography.labelSmall, color = c.inkFaint)
        }
    }
}
