package com.weatherkid.app.ui.outfit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weatherkid.app.domain.engine.RecommendationEngine
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.OutfitSlot
import com.weatherkid.app.domain.model.OutfitState
import com.weatherkid.app.domain.model.formatTemp
import com.weatherkid.app.ui.art.WeatherArt
import com.weatherkid.app.ui.components.ItemTile
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.SegmentedControl
import com.weatherkid.app.ui.components.SoftButton
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.components.StatusTag
import com.weatherkid.app.ui.components.TopBar
import com.weatherkid.app.ui.components.WkCard
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.components.reasonColor
import com.weatherkid.app.ui.components.reasonIcon
import com.weatherkid.app.ui.navigation.LocalSnackbar
import com.weatherkid.app.ui.shared.MissingRow
import com.weatherkid.app.ui.shared.WkSheet
import com.weatherkid.app.ui.shared.dateLabel
import com.weatherkid.app.ui.theme.Unbounded
import com.weatherkid.app.ui.theme.Wk
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun OutfitScreen(
    date: LocalDate,
    startInChecklist: Boolean,
    onBack: () -> Unit,
    onOpenItem: (Long) -> Unit,
    onAddItem: (String?) -> Unit,
    vm: OutfitViewModel = hiltViewModel(),
) {
    val plan by vm.plan.collectAsStateWithLifecycle()
    val checked by vm.checked.collectAsStateWithLifecycle()
    var checklist by rememberSaveable { mutableStateOf(startInChecklist) }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var replacing by remember { mutableStateOf<OutfitSlot?>(null) }
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    StatusBarIcons(dark = !Wk.colors.isDark)

    val title = when (date) {
        today -> "Комплект на сегодня"
        today.plusDays(1) -> "Комплект на завтра"
        else -> "Комплект на ${dateLabel(date)}"
    }

    Column(Modifier.fillMaxSize().background(Wk.colors.paper)) {
        val rec = plan?.recommendation
        TopBar(
            title = title,
            subtitle = rec?.headline,
            onBack = onBack,
        )
        SegmentedControl(
            options = listOf("Состав и причины", "Чек-лист сборов"),
            selected = if (checklist) 1 else 0,
            onSelect = { checklist = it == 1 },
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
        )
        if (rec == null) {
            Box(Modifier.weight(1f))
            return@Column
        }
        AnimatedContent(checklist, Modifier.weight(1f), label = "mode") { isChecklist ->
            if (!isChecklist) {
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)) {
                    item {
                        val a = rec.assessment
                        WkCard(Modifier.padding(bottom = 16.dp), contentPadding = PaddingValues(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                WeatherArt(a.worst.condition, true, Modifier.size(56.dp), animate = false)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Ощущается ${formatTemp(a.worst.effective)} ${RecommendationEngine.phrase(a.worst)}", style = MaterialTheme.typography.titleSmall, color = Wk.colors.ink)
                                    Text(
                                        "Ветер до ${a.maxWind.roundToInt()} м/с · осадки ${a.precipProbability}%" +
                                            if (a.spread >= 6) " · перепад ${a.spread.roundToInt()}°" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Wk.colors.inkSoft,
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(rec.slots, key = { _, s -> s.layer.name }) { index, slot ->
                        SlotRow(
                            index = index,
                            slot = slot,
                            isLast = index == rec.slots.lastIndex && rec.missing.isEmpty(),
                            expanded = expanded == slot.layer.name,
                            onToggle = { expanded = if (expanded == slot.layer.name) null else slot.layer.name },
                            onReplace = { replacing = slot },
                            onOpenItem = { slot.item?.let { onOpenItem(it.id) } },
                            onLaundry = {
                                slot.item?.let { item ->
                                    vm.setStatus(item, ItemStatus.LAUNDRY)
                                    scope.launch {
                                        val r = snackbar.showSnackbar("«${item.name}» — в стирке. Подобрали замену", actionLabel = "Отменить")
                                        if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) vm.setStatus(item, ItemStatus.AVAILABLE)
                                    }
                                }
                            },
                            onAdd = { onAddItem(slot.category.name) },
                        )
                    }
                    if (rec.missing.isNotEmpty()) {
                        item {
                            Text("Не хватает в гардеробе", style = MaterialTheme.typography.titleMedium, color = Wk.colors.ink, modifier = Modifier.padding(top = 8.dp, bottom = 10.dp))
                        }
                        itemsIndexed(rec.missing) { _, m ->
                            MissingRow(
                                m,
                                onAction = { m.unavailable?.let { vm.setStatus(it, ItemStatus.AVAILABLE) } ?: onAddItem(m.category.name) },
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }
                }
            } else {
                ChecklistContent(rec.slots, checked, vm::toggle, onDone = { vm.markWorn() }, worn = rec.state == OutfitState.WORN)
            }
        }
        Row(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SoftButton(
                if (checklist) "Состав" else "Чек-лист",
                onClick = { checklist = !checklist },
                icon = if (checklist) Icons.Rounded.ViewAgenda else Icons.Rounded.Checklist,
                modifier = Modifier.weight(1f),
                container = Wk.colors.card,
            )
            val worn = rec.state == OutfitState.WORN
            PrimaryButton(
                if (worn) "Собрано" else "Собрали",
                onClick = {
                    if (!worn) {
                        vm.markWorn()
                        scope.launch { snackbar.showSnackbar("Отлично! Вечером спросим, как прошла прогулка") }
                    }
                },
                icon = if (worn) Icons.Rounded.CheckCircle else Icons.Rounded.Check,
                modifier = Modifier.weight(1.5f),
                container = if (worn) Wk.colors.mint else MaterialTheme.colorScheme.primary,
                content = if (worn) Color.White else MaterialTheme.colorScheme.onPrimary,
            )
        }
    }

    replacing?.let { slot ->
        AlternativesSheet(
            slot = slot,
            alternatives = vm.alternatives(slot),
            onPick = { item ->
                vm.choose(slot, item)
                replacing = null
                scope.launch { snackbar.showSnackbar("Заменили на «${item.name}»") }
            },
            onReturn = { vm.setStatus(it, ItemStatus.AVAILABLE) },
            onAdd = { replacing = null; onAddItem(slot.category.name) },
            onDismiss = { replacing = null },
        )
    }
}

@Composable
private fun SlotRow(
    index: Int,
    slot: OutfitSlot,
    isLast: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onReplace: () -> Unit,
    onOpenItem: () -> Unit,
    onLaundry: () -> Unit,
    onAdd: () -> Unit,
) {
    val c = Wk.colors
    val replaced = slot.replacement != null
    Row(Modifier.height(IntrinsicSize.Min)) {
        Column(Modifier.width(34.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .padding(top = 18.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (replaced) c.accent else MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text("${index + 1}", fontFamily = Unbounded, fontWeight = FontWeight.SemiBold, color = if (replaced) Color.White else MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
            }
            if (!isLast) {
                Box(
                    Modifier
                        .padding(vertical = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .clip(CircleShape)
                        .background(c.mutedStrong),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            Modifier
                .weight(1f)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(24.dp))
                .press(onToggle)
                .background(if (replaced) c.accentSoft else c.card)
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemTile(slot.category, Color(slot.color), Modifier.size(68.dp), photoPath = slot.item?.photoPath, corner = 18.dp, artPadding = 8.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(slot.title, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 2)
                    Text(
                        slot.layer.title + (slot.item?.let { " · ${it.rangeLabel}" } ?: " · нет в гардеробе"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSoft,
                    )
                    slot.reasons.firstOrNull()?.let { r ->
                        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(reasonIcon(r.kind), null, tint = reasonColor(r.kind), modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(r.text, style = MaterialTheme.typography.labelMedium, color = reasonColor(r.kind), maxLines = 2)
                        }
                    }
                }
                val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
                Icon(Icons.Rounded.ExpandMore, null, tint = c.inkFaint, modifier = Modifier.rotate(rotation))
            }
            slot.replacement?.let { r ->
                Column(
                    Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.card.copy(alpha = 0.7f))
                        .padding(10.dp),
                ) {
                    r.fromTitle?.let {
                        Text("было: $it", style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough), color = c.inkSoft)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SwapHoriz, null, tint = c.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(r.reason, style = MaterialTheme.typography.labelMedium, color = c.accent)
                    }
                }
            }
            slot.risk?.let {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = c.sun, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(it, style = MaterialTheme.typography.labelMedium, color = c.sun)
                }
            }
            AnimatedVisibility(expanded, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Column(Modifier.padding(top = 12.dp)) {
                    Text("Почему эта вещь", style = MaterialTheme.typography.labelMedium, color = c.inkSoft)
                    Spacer(Modifier.height(6.dp))
                    slot.reasons.forEach { r ->
                        Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(26.dp).clip(CircleShape).background(reasonColor(r.kind).copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                Icon(reasonIcon(r.kind), null, tint = reasonColor(r.kind), modifier = Modifier.size(15.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(r.text, style = MaterialTheme.typography.bodySmall, color = c.ink)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (slot.item != null) {
                            SmallAction("Заменить", Icons.Rounded.SwapHoriz, onReplace)
                            SmallAction("Карточка", Icons.AutoMirrored.Rounded.OpenInNew, onOpenItem)
                            SmallAction("В стирку", Icons.Rounded.LocalLaundryService, onLaundry)
                        } else {
                            SmallAction("Добавить вещь", Icons.Rounded.Add, onAdd)
                            SmallAction("Выбрать", Icons.Rounded.SwapHoriz, onReplace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallAction(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .press(onClick)
            .background(Wk.colors.muted)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Wk.colors.ink, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = Wk.colors.ink)
    }
}

/** Чек-лист: крупные строки, чтобы школьник мог одеться сам, глядя в телефон. */
@Composable
private fun ChecklistContent(
    slots: List<OutfitSlot>,
    checked: Set<com.weatherkid.app.domain.model.Layer>,
    onToggle: (com.weatherkid.app.domain.model.Layer) -> Unit,
    onDone: () -> Unit,
    worn: Boolean,
) {
    val c = Wk.colors
    val done = slots.count { it.layer in checked }
    val progress by animateFloatAsState(if (slots.isEmpty()) 0f else done / slots.size.toFloat(), label = "progress")
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 14.dp)) {
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                val track = c.muted
                val mint = c.mint
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 7.dp.toPx()
                    drawArc(track, 0f, 360f, false, topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke))
                    drawArc(mint, -90f, 360f * progress, false, topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Text("$done", fontFamily = Unbounded, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleLarge, color = c.ink)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("$done из ${slots.size} собрано", style = MaterialTheme.typography.headlineSmall, color = c.ink)
                Text("Надеваем сверху вниз по списку", style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
            }
        }
        slots.forEachIndexed { i, slot ->
            val on = slot.layer in checked
            val bg by animateColorAsState(if (on) c.mintSoft else c.card, label = "row")
            Row(
                Modifier
                    .padding(bottom = 10.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .press({ onToggle(slot.layer) })
                    .background(bg)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemTile(slot.category, Color(slot.color), Modifier.size(76.dp), photoPath = slot.item?.photoPath, corner = 20.dp, artPadding = 9.dp, dimmed = on)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Шаг ${i + 1}", style = MaterialTheme.typography.labelSmall, color = c.inkSoft)
                    Text(
                        slot.title,
                        style = MaterialTheme.typography.titleLarge.copy(textDecoration = if (on) TextDecoration.LineThrough else null),
                        color = if (on) c.inkSoft else c.ink,
                    )
                }
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (on) c.mint else Color.Transparent)
                        .border(BorderStroke(2.dp, if (on) c.mint else c.mutedStrong), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (on) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
        }
        AnimatedVisibility(done == slots.size && slots.isNotEmpty() && !worn) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(c.mint, Color(0xFF2BB6A0))))
                    .padding(20.dp),
            ) {
                Text("Всё надето — можно выходить!", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("Отметим комплект как собранный, а вечером спросим, как прошла прогулка.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Собрали", onDone, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check, container = Color.White, content = c.mint)
            }
        }
    }
}

@Composable
private fun AlternativesSheet(
    slot: OutfitSlot,
    alternatives: List<Pair<com.weatherkid.app.domain.model.ClothingItem, Double>>,
    onPick: (com.weatherkid.app.domain.model.ClothingItem) -> Unit,
    onReturn: (com.weatherkid.app.domain.model.ClothingItem) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Wk.colors
    WkSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp).verticalScroll(rememberScrollState())) {
            Text("Чем заменить", style = MaterialTheme.typography.headlineSmall, color = c.ink)
            Text("${slot.layer.title} · нужно под ${formatTemp(slot.requirement.targetTemp)}" + if (slot.requirement.waterproof) ", непромокаемое" else "", style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
            Spacer(Modifier.height(14.dp))
            if (alternatives.isEmpty()) {
                Text("В гардеробе пока нет вещей этого слоя.", style = MaterialTheme.typography.bodyMedium, color = c.inkSoft)
            }
            alternatives.forEach { (item, score) ->
                val current = item.id == slot.item?.id
                val req = slot.requirement
                val fit = when {
                    !item.isAvailable -> null
                    req.waterproof && !item.waterproof -> "Не непромокаемая"
                    score <= 1.3 -> "Подходит идеально"
                    req.targetTemp < item.minTemp - 2 -> "Может быть холодно"
                    req.targetTemp > item.maxTemp + 2 -> "Может быть жарко"
                    score <= 3.5 -> "Подходит"
                    else -> "Подходит хуже"
                }
                Row(
                    Modifier
                        .padding(bottom = 8.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .press({ if (item.isAvailable && !current) onPick(item) })
                        .background(if (current) c.mintSoft else c.card)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ItemTile(item.category, Color(item.color), Modifier.size(56.dp), photoPath = item.photoPath, corner = 16.dp, artPadding = 7.dp, dimmed = !item.isAvailable)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text(
                            if (current) "Сейчас в комплекте" else fit ?: item.status.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                current -> c.mint
                                fit == "Подходит идеально" -> c.mint
                                fit == null -> c.inkSoft
                                score > 3.5 -> c.sun
                                else -> c.inkSoft
                            },
                        )
                    }
                    if (!item.isAvailable) {
                        StatusTag(item.status)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Вернуть",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = c.ink,
                            modifier = Modifier.clip(CircleShape).press({ onReturn(item) }).background(c.muted).padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    } else {
                        Text(item.rangeLabel, style = MaterialTheme.typography.labelSmall, color = c.inkFaint)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            SoftButton("Добавить новую вещь", onAdd, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
        }
    }
}
