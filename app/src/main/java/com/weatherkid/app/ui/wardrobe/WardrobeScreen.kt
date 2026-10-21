package com.weatherkid.app.ui.wardrobe

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.pluralItems
import com.weatherkid.app.domain.model.pluralTimes
import com.weatherkid.app.ui.components.ItemTile
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.SoftButton
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.components.StatusBarScrim
import com.weatherkid.app.ui.components.StatusTag
import com.weatherkid.app.ui.components.WkChip
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.components.statusColor
import com.weatherkid.app.ui.components.statusIcon
import com.weatherkid.app.ui.navigation.LocalSnackbar
import com.weatherkid.app.ui.theme.Unbounded
import com.weatherkid.app.ui.theme.Wk
import kotlinx.coroutines.launch

@Composable
fun WardrobeScreen(
    onOpenItem: (Long) -> Unit,
    onAddItem: () -> Unit,
    onPremium: () -> Unit,
    vm: WardrobeViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val c = Wk.colors
    StatusBarIcons(dark = !c.isDark)
    val selecting = state.selection.isNotEmpty()
    val gridState = rememberLazyGridState()
    val scrolled by remember { derivedStateOf { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 40 } }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 180.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(2) }) {
                Column(Modifier.statusBarsPadding().padding(top = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Гардероб", style = MaterialTheme.typography.headlineLarge, color = c.ink)
                            val available = state.items.count { it.status == ItemStatus.AVAILABLE }
                            Text(
                                state.child?.let { "Вещи: ${it.name} · $available из ${state.items.size} на месте" } ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkSoft,
                            )
                        }
                        LimitRing(state.items.size, state.settings.maxItems, onClick = onPremium)
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier
                            .offset(x = (-16).dp)
                            .fillMaxWidth(1f)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LayerFilter.entries.forEach { f ->
                            val count = state.items.count { f.layers == null || it.layer in f.layers }
                            WkChip("${f.title} $count", state.layer == f, onClick = { vm.setLayer(f) })
                        }
                        Spacer(Modifier.width(16.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier
                            .offset(x = (-16).dp)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ItemStatus.entries.forEach { s ->
                            StatusFilterChip(s, state.status == s, state.items.count { it.status == s }) { vm.setStatus(s) }
                        }
                        Spacer(Modifier.width(16.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
            if (state.loaded && state.items.isEmpty()) {
                item(span = { GridItemSpan(2) }) { EmptyWardrobe(onAdd = onAddItem, onSample = vm::seed) }
            } else if (state.loaded && state.visible.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    Text("Под этот фильтр вещей нет", style = MaterialTheme.typography.bodyMedium, color = c.inkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(32.dp))
                }
            }
            items(state.visible, key = { it.id }) { item ->
                ItemCard(
                    item = item,
                    selected = item.id in state.selection,
                    selecting = selecting,
                    onClick = { if (selecting) vm.toggleSelect(item.id) else onOpenItem(item.id) },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.toggleSelect(item.id)
                    },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        StatusBarScrim(scrolled)

        AnimatedContent(
            selecting,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, start = 18.dp, bottom = 96.dp),
            label = "fab",
        ) { batch ->
            if (batch) {
                BatchBar(
                    count = state.selection.size,
                    onStatus = { status ->
                        val undo = vm.applyStatus(status)
                        scope.launch {
                            val r = snackbar.showSnackbar("Отмечено: ${status.title.lowercase()}", actionLabel = "Отменить")
                            if (r == SnackbarResult.ActionPerformed) undo()
                        }
                    },
                    onClose = vm::clearSelection,
                )
            } else if (state.items.isNotEmpty()) {
                Row(
                    Modifier
                        .shadow(16.dp, RoundedCornerShape(22.dp), spotColor = Color(0x661E1C33))
                        .clip(RoundedCornerShape(22.dp))
                        .press({ if (state.atLimit) onPremium() else onAddItem() })
                        .background(c.accent)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Добавить вещь", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun LimitRing(count: Int, max: Int, onClick: () -> Unit) {
    val c = Wk.colors
    val unlimited = max == Int.MAX_VALUE
    Box(Modifier.size(58.dp).clip(CircleShape).press(onClick), contentAlignment = Alignment.Center) {
        val track = c.muted
        val color = if (!unlimited && count >= max) c.accent else c.mint
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val tl = Offset(stroke / 2, stroke / 2)
            val sz = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(stroke))
            val sweep = if (unlimited) 360f else 360f * (count / max.toFloat()).coerceAtMost(1f)
            drawArc(color, -90f, sweep, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$count", fontFamily = Unbounded, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = c.ink)
            Text(if (unlimited) "∞" else "из $max", fontSize = 9.sp, color = c.inkSoft)
        }
    }
}

@Composable
private fun StatusFilterChip(status: ItemStatus, selected: Boolean, count: Int, onClick: () -> Unit) {
    WkChip(
        "${status.title} $count",
        selected,
        onClick,
        leading = {
            Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor(status)))
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemCard(
    item: ClothingItem,
    selected: Boolean,
    selecting: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Wk.colors
    Column(
        modifier
            .clip(RoundedCornerShape(26.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .background(c.card)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(26.dp)) else Modifier)
            .padding(8.dp),
    ) {
        ItemTile(
            item.category,
            Color(item.color),
            Modifier.fillMaxWidth().aspectRatio(1f),
            photoPath = item.photoPath,
            dimmed = !item.isAvailable,
            corner = 20.dp,
            artPadding = 18.dp,
        ) {
            if (!item.isAvailable) StatusTag(item.status, Modifier.align(Alignment.TopStart).padding(8.dp))
            Row(Modifier.align(Alignment.BottomStart).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (item.waterproof) MiniBadge(Icons.Rounded.Umbrella)
                if (item.windproof) MiniBadge(Icons.Rounded.Air)
            }
            if (selecting) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else c.card.copy(alpha = 0.9f))
                        .border(1.5.dp, if (selected) MaterialTheme.colorScheme.primary else c.mutedStrong, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
        Text(item.name, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp))
        Text(
            item.rangeLabel + if (item.wornCount > 0) " · ${item.wornCount} ${pluralTimes(item.wornCount)}" else "",
            style = MaterialTheme.typography.bodySmall,
            color = c.inkSoft,
            maxLines = 1,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 4.dp),
        )
    }
}

@Composable
private fun MiniBadge(icon: ImageVector) {
    Box(Modifier.size(24.dp).clip(CircleShape).background(Wk.colors.card.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Wk.colors.inkSoft, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun BatchBar(count: Int, onStatus: (ItemStatus) -> Unit, onClose: () -> Unit) {
    val c = Wk.colors
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(c.card)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).press(onClose).background(c.muted),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Close, "Снять выделение", tint = c.ink) }
        Spacer(Modifier.width(8.dp))
        Text("$count", fontFamily = Unbounded, fontWeight = FontWeight.SemiBold, color = c.ink, modifier = Modifier.padding(end = 6.dp))
        listOf(ItemStatus.LAUNDRY, ItemStatus.AT_SCHOOL, ItemStatus.AVAILABLE).forEach { s ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .press({ onStatus(s) })
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(statusIcon(s), null, tint = statusColor(s), modifier = Modifier.size(22.dp))
                Text(if (s == ItemStatus.AVAILABLE) "вернуть" else s.short, style = MaterialTheme.typography.labelSmall, color = c.ink)
            }
        }
    }
}

@Composable
private fun EmptyWardrobe(onAdd: () -> Unit, onSample: () -> Unit) {
    val c = Wk.colors
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(c.card)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(150.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            listOf(
                Triple(ClothingCategory.JACKET, -78, -6f),
                Triple(ClothingCategory.BEANIE, 0, 4f),
                Triple(ClothingCategory.RAIN_BOOTS, 78, -4f),
            ).forEach { (cat, dx, rot) ->
                ItemTile(
                    cat, Color(cat.defaultColor),
                    Modifier
                        .offset(x = dx.dp, y = if (dx == 0) (-12).dp else 8.dp)
                        .size(96.dp)
                        .rotate(rot),
                    corner = 26.dp, artPadding = 14.dp,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Шкаф пока пуст", style = MaterialTheme.typography.headlineSmall, color = c.ink)
        Text(
            "Сфотографируйте 5 основных вещей — куртку, шапку, обувь и пару кофт. Этого хватит для первых комплектов.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.inkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(18.dp))
        PrimaryButton("Добавить первую вещь", onAdd, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
        Spacer(Modifier.height(8.dp))
        SoftButton("Заполнить примером — ${18} ${pluralItems(18)}", onSample, Modifier.fillMaxWidth())
    }
}

