package com.weatherkid.app.ui.shared

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.DailyWeather
import com.weatherkid.app.domain.model.FeedbackTag
import com.weatherkid.app.domain.model.HourlyWeather
import com.weatherkid.app.domain.model.Rating
import com.weatherkid.app.domain.model.formatTemp
import com.weatherkid.app.ui.art.WeatherArt
import com.weatherkid.app.ui.components.Avatar
import com.weatherkid.app.ui.components.Hairline
import com.weatherkid.app.ui.components.ItemTile
import com.weatherkid.app.ui.components.HourlyStrip
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.RangeBar
import com.weatherkid.app.ui.components.WkChip
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.theme.Wk
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val RU: Locale = Locale.forLanguageTag("ru")
val HHMM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun dayName(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Сегодня"
    today.plusDays(1) -> "Завтра"
    else -> date.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, RU).replaceFirstChar { it.uppercase() }
}

fun dateLabel(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMMM", RU))

@Composable
fun WkSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Wk.colors.paper,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Wk.colors.mutedStrong) },
    ) {
        Box(Modifier.navigationBarsPadding()) { content() }
    }
}

@Composable
fun ChildSwitcherSheet(
    children: List<ChildProfile>,
    activeId: Long?,
    canAdd: Boolean,
    onSelect: (Long) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    WkSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
            Text("Для кого собираем?", style = MaterialTheme.typography.headlineSmall, color = Wk.colors.ink)
            Spacer(Modifier.height(16.dp))
            children.forEach { child ->
                val active = child.id == activeId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .press({ onSelect(child.id) })
                        .background(if (active) Wk.colors.card else Color.Transparent)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(child, 48.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${child.name}, ${child.ageLabel}", style = MaterialTheme.typography.titleMedium, color = Wk.colors.ink)
                        Text(child.thermo.title + " · " + child.destination.title.lowercase(), style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft)
                    }
                    if (active) Icon(Icons.Rounded.Check, null, tint = Wk.colors.mint)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .press(onAdd)
                    .drawDashedBorder(Wk.colors.inkFaint, 22.dp)
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Add, null, tint = Wk.colors.ink)
                Spacer(Modifier.width(12.dp))
                Text("Добавить ребёнка", style = MaterialTheme.typography.titleSmall, color = Wk.colors.ink, modifier = Modifier.weight(1f))
                if (!canAdd) PremiumBadge()
            }
        }
    }
}

@Composable
fun PremiumBadge(modifier: Modifier = Modifier) {
    Text(
        "Premium",
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFF8A5300),
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFFFFE3A6))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun HourlySheet(
    hours: List<HourlyWeather>,
    days: List<DailyWeather>,
    leave: LocalTime,
    back: LocalTime,
    onDismiss: () -> Unit,
) {
    WkSheet(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("Почасовой прогноз", style = MaterialTheme.typography.headlineSmall, color = Wk.colors.ink)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Wk.colors.sunSoft)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, null, tint = Wk.colors.sun, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Прогулка: выход ${leave.format(HHMM)}, обратно ${back.format(HHMM)}", style = MaterialTheme.typography.labelMedium, color = Wk.colors.ink)
                }
            }
            Spacer(Modifier.height(12.dp))
            HourlyStrip(
                hours = hours,
                highlighted = { h -> h.time.hour == leave.hour || h.time.hour == back.hour || (back.minute >= 30 && h.time.hour == back.hour + 1) },
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            Spacer(Modifier.height(16.dp))
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("На неделю", style = MaterialTheme.typography.titleMedium, color = Wk.colors.ink)
                Spacer(Modifier.height(6.dp))
                val weekMin = days.minOfOrNull { it.tempMin } ?: 0.0
                val weekMax = days.maxOfOrNull { it.tempMax } ?: 1.0
                days.forEachIndexed { i, d ->
                    if (i > 0) Hairline()
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(dayName(d.date), style = MaterialTheme.typography.titleSmall, color = Wk.colors.ink, modifier = Modifier.width(112.dp))
                        WeatherArt(d.condition, true, Modifier.size(28.dp), animate = false)
                        Text(
                            if (d.precipProbability >= 20) "${d.precipProbability}%" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF4F86F7),
                            modifier = Modifier.width(38.dp).padding(start = 4.dp),
                        )
                        Text(formatTemp(d.tempMin), style = MaterialTheme.typography.labelLarge, color = Wk.colors.inkSoft, modifier = Modifier.width(44.dp))
                        RangeBar(d.tempMin, d.tempMax, weekMin, weekMax, Modifier.weight(1f))
                        Text(formatTemp(d.tempMax), style = MaterialTheme.typography.labelLarge, color = Wk.colors.ink, modifier = Modifier.width(48.dp).padding(start = 10.dp))
                    }
                }
            }
        }
    }
}

/** «Как было?» — два касания: оценка сохраняется сразу, уточнения необязательны. */
@Composable
fun FeedbackSheet(
    title: String,
    subtitle: String,
    outfit: List<Pair<ClothingCategory, Color>>,
    initial: Rating?,
    initialTags: Set<FeedbackTag>,
    onRate: (Rating, Set<FeedbackTag>) -> Unit,
    onDismiss: () -> Unit,
) {
    var rating by rememberSaveable { mutableStateOf(initial) }
    var tags by remember { mutableStateOf(initialTags) }
    WkSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Wk.colors.ink)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft)
            if (outfit.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    outfit.take(7).forEach { (category, color) ->
                        ItemTile(category, color, Modifier.size(40.dp), corner = 12.dp, artPadding = 5.dp)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Rating.entries.forEach { r ->
                    val selected = rating == r
                    val tone = when (r) {
                        Rating.COLD -> Wk.colors.frost
                        Rating.OK -> Wk.colors.mint
                        Rating.HOT -> Wk.colors.sun
                    }
                    val bg by animateColorAsState(if (selected) tone.copy(alpha = 0.16f) else Wk.colors.card, label = "rate")
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(26.dp))
                            .press({
                                rating = r
                                if (r == Rating.OK) tags = tags - setOf(FeedbackTag.COLD_HANDS, FeedbackTag.COLD_FEET, FeedbackTag.SWEATY)
                                onRate(r, tags)
                            })
                            .background(bg)
                            .then(if (selected) Modifier.border(BorderStroke(2.dp, tone), RoundedCornerShape(26.dp)) else Modifier)
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        FaceArt(r, Modifier.size(64.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(r.title, style = MaterialTheme.typography.titleSmall, color = Wk.colors.ink)
                    }
                }
            }
            AnimatedVisibility(rating != null, enter = fadeIn() + expandVertically()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(18.dp))
                    Text("Уточнить (необязательно)", style = MaterialTheme.typography.labelMedium, color = Wk.colors.inkSoft)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FeedbackTag.entries.forEach { tag ->
                            WkChip(tag.title, tag in tags, onClick = {
                                tags = if (tag in tags) tags - tag else if (tag == FeedbackTag.ALL_OK) setOf(tag) else tags - FeedbackTag.ALL_OK + tag
                                rating?.let { onRate(it, tags) }
                            })
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    PrimaryButton("Готово", onDismiss, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/** Плитка с выбранным/невыбранным состоянием для выбора из нескольких вариантов. */
@Composable
fun ChoiceTile(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    art: @Composable () -> Unit,
) {
    val border = if (selected) MaterialTheme.colorScheme.primary else Wk.colors.hairline
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .press(onClick)
            .background(Wk.colors.card)
            .border(BorderStroke(if (selected) 2.dp else 1.dp, border), RoundedCornerShape(24.dp))
            .padding(horizontal = 10.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(52.dp).aspectRatio(1f), contentAlignment = Alignment.Center) { art() }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = Wk.colors.ink, maxLines = 1)
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
