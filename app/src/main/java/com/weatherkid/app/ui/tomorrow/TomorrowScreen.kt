package com.weatherkid.app.ui.tomorrow

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.OutfitState
import com.weatherkid.app.domain.model.formatTemp
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.domain.repository.WardrobeRepository
import com.weatherkid.app.domain.usecase.OutfitPlanner
import com.weatherkid.app.ui.art.WeatherArt
import com.weatherkid.app.ui.art.star
import com.weatherkid.app.ui.components.ItemTile
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.SectionHeader
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.components.StatusBarScrim
import com.weatherkid.app.ui.components.WkCard
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.shared.HHMM
import com.weatherkid.app.ui.shared.MissingRow
import com.weatherkid.app.ui.shared.OutfitStrip
import com.weatherkid.app.ui.shared.RU
import com.weatherkid.app.ui.shared.dateLabel
import com.weatherkid.app.ui.theme.Wk
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import javax.inject.Inject
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TomorrowViewModel @Inject constructor(
    settings: SettingsRepository,
    children: ChildRepository,
    private val planner: OutfitPlanner,
    private val wardrobe: WardrobeRepository,
) : ViewModel() {
    val date: LocalDate = LocalDate.now().plusDays(1)

    val plan: StateFlow<OutfitPlanner.Plan?> = combine(settings.settings, children.observeChildren()) { s, list ->
        (list.firstOrNull { it.id == s.activeChildId } ?: list.firstOrNull())?.id
    }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(null) else planner.observe(id, date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setStatus(item: ClothingItem, status: ItemStatus) = viewModelScope.launch { wardrobe.setStatus(listOf(item.id), status) }

    fun setApproved(approved: Boolean) = viewModelScope.launch {
        val p = plan.value ?: return@launch
        planner.setState(p.child.id, date, if (approved) OutfitState.APPROVED else OutfitState.SUGGESTED)
    }
}

private val NightTop = Color(0xFF1B1842)
private val NightMid = Color(0xFF332F72)

@Composable
fun TomorrowScreen(onOpenOutfit: (LocalDate) -> Unit, vm: TomorrowViewModel = hiltViewModel()) {
    val plan by vm.plan.collectAsStateWithLifecycle()
    val c = Wk.colors
    val scroll = rememberScrollState()
    val scrolled = scroll.value > 700
    StatusBarIcons(dark = scrolled && !c.isDark)
    val date = vm.date

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(bottom = 128.dp),
    ) {
        Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(0f to NightTop, 0.7f to NightMid, 1f to c.paper))) {
            Canvas(Modifier.matchParentSize()) {
                listOf(0.08f to 0.12f, 0.24f to 0.3f, 0.42f to 0.08f, 0.6f to 0.2f, 0.86f to 0.42f, 0.14f to 0.5f, 0.5f to 0.42f).forEachIndexed { i, (x, y) ->
                    star(Offset(size.width * x, size.height * y), if (i % 3 == 0) 3f else 2f, Color.White.copy(alpha = 0.7f))
                }
            }
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 20.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text("Вечерняя подготовка", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                        Spacer(Modifier.height(6.dp))
                        Text("Завтра,\n${dateLabel(date)}", style = MaterialTheme.typography.displaySmall, color = Color.White)
                        val day = plan?.snapshot?.daily?.firstOrNull { it.date == date }
                        Text(
                            date.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, RU) +
                                (day?.let { " · ${it.condition.title.lowercase()}, ${formatTemp(it.tempMin)}…${formatTemp(it.tempMax)}" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    WeatherArt(com.weatherkid.app.domain.model.WeatherCondition.CLEAR, isDay = false, modifier = Modifier.size(96.dp))
                }
                val a = plan?.recommendation?.assessment
                if (a != null) {
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        a.points.forEach { p ->
                            val worst = p == a.worst
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (worst) c.accent else Color.White.copy(alpha = 0.12f))
                                    .padding(vertical = 14.dp, horizontal = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("${p.label} ${p.time.format(HHMM)}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                Spacer(Modifier.height(4.dp))
                                WeatherArt(p.condition, p.time.hour in 8..17, Modifier.size(34.dp), animate = false)
                                Text(formatTemp(p.effective), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                Text(
                                    if (worst) "худшая точка" else "ветер ${p.wind.roundToInt()} м/с",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }
        }

        val p = plan ?: return@Column
        val rec = p.recommendation
        WkCard(Modifier.padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 20.dp)) {
            SectionHeader(
                "Комплект на завтра",
                subtitle = rec.verdict,
                action = "Изменить",
                onAction = { onOpenOutfit(date) },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(16.dp))
            OutfitStrip(rec.slots, onClick = { onOpenOutfit(date) })
        }

        val withItems = rec.slots.filter { it.item != null }
        if (withItems.isNotEmpty()) {
            WkCard(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp)) {
                Text("Всё на месте?", style = MaterialTheme.typography.headlineSmall, color = c.ink)
                Text("Если вещь в стирке или осталась в саду — выключите, подберём замену", style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
                Spacer(Modifier.height(10.dp))
                val replacedNow = rec.slots.filter { it.replacement != null }
                withItems.forEach { slot ->
                    val item = slot.item!!
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ItemTile(item.category, Color(item.color), Modifier.size(46.dp), photoPath = item.photoPath, corner = 14.dp, artPadding = 6.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1)
                            Text(slot.layer.title, style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
                        }
                        Switch(
                            checked = item.isAvailable,
                            onCheckedChange = { on -> vm.setStatus(item, if (on) ItemStatus.AVAILABLE else ItemStatus.LAUNDRY) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = c.mint,
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = c.muted,
                                uncheckedBorderColor = c.hairline,
                            ),
                        )
                    }
                }
                replacedNow.forEach { slot ->
                    Row(
                        Modifier
                            .padding(top = 8.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.accentSoft)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, null, tint = c.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${slot.replacement!!.reason}: ${slot.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.ink,
                        )
                    }
                }
            }
        }

        if (rec.missing.isNotEmpty()) {
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rec.missing.forEach { m -> MissingRow(m, onAction = { m.unavailable?.let { vm.setStatus(it, ItemStatus.AVAILABLE) } ?: onOpenOutfit(date) }) }
            }
        }

        AnimatedContent(rec.state != OutfitState.SUGGESTED, Modifier.padding(horizontal = 16.dp).padding(top = 16.dp), label = "approve") { approved ->
            if (!approved) {
                Column {
                    PrimaryButton("Всё готово", { vm.setApproved(true) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check)
                    Text(
                        "Утром напомним, только если прогноз изменится",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSoft,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            } else {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(c.mintSoft)
                        .press({ vm.setApproved(false) })
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(c.mint), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Комплект утверждён", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text("Утром не побеспокоим, если прогноз не изменится. Нажмите, чтобы снять отметку", style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
                    }
                }
            }
        }
        Text(
            "Подготовка необязательна: утром комплект всё равно будет готов",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = c.inkFaint,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )
    }
    StatusBarScrim(scrolled)
    }
}
