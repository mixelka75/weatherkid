package com.weatherkid.app.ui.today

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weatherkid.app.domain.engine.RecommendationEngine
import com.weatherkid.app.domain.engine.WeatherNormalizer
import com.weatherkid.app.domain.model.OutfitState
import com.weatherkid.app.domain.model.Rating
import com.weatherkid.app.domain.model.formatTemp
import com.weatherkid.app.domain.model.pluralItems
import com.weatherkid.app.ui.art.WeatherArt
import com.weatherkid.app.ui.art.star
import com.weatherkid.app.ui.components.Avatar
import com.weatherkid.app.ui.components.CircleIconButton
import com.weatherkid.app.ui.components.CurveMarker
import com.weatherkid.app.ui.components.DayCurve
import com.weatherkid.app.ui.components.IconBadge
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.SectionHeader
import com.weatherkid.app.ui.components.SoftButton
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.components.StatusBarScrim
import com.weatherkid.app.ui.components.WkCard
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.navigation.LocalSnackbar
import com.weatherkid.app.ui.shared.ChildSwitcherSheet
import com.weatherkid.app.ui.shared.FaceArt
import com.weatherkid.app.ui.shared.FeedbackSheet
import com.weatherkid.app.ui.shared.HHMM
import com.weatherkid.app.ui.shared.HourlySheet
import com.weatherkid.app.ui.shared.MissingRow
import com.weatherkid.app.ui.shared.OutfitStrip
import com.weatherkid.app.ui.shared.dateLabel
import com.weatherkid.app.ui.theme.Mood
import com.weatherkid.app.ui.theme.MoodPalette
import com.weatherkid.app.ui.theme.Wk
import com.weatherkid.app.ui.theme.moodFor
import com.weatherkid.app.ui.theme.moodPalette
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class TodaySheet { CHILD, HOURLY, FEEDBACK }

@Composable
fun TodayScreen(
    request: String?,
    onRequestHandled: () -> Unit,
    onOpenOutfit: (LocalDate, Boolean) -> Unit,
    onAddItem: () -> Unit,
    onAddChild: () -> Unit,
    onPremium: () -> Unit,
    onNotifications: () -> Unit,
    vm: TodayViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<TodaySheet?>(null) }
    // Оцениваемый день фиксируем при открытии: после ответа «вчера» вопрос сменится на «сегодня».
    var feedbackFor by remember { mutableStateOf<FeedbackTarget?>(null) }
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()

    LaunchedEffect(request, state.plan != null) {
        if (request == "feedback" && state.plan != null) {
            feedbackFor = state.feedbackTarget
            sheet = TodaySheet.FEEDBACK
            onRequestHandled()
        }
    }

    val snapshot = state.weather.snapshot
    val plan = state.plan
    val mood = snapshot?.let { moodFor(it.current.condition, it.current.temp, it.current.isDay) } ?: Mood.COLD
    val palette = moodPalette(mood)
    val listState = rememberLazyListState()
    val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 420 } }
    StatusBarIcons(dark = if (scrolled) !Wk.colors.isDark else palette.darkContent)

    PullToRefreshBox(
        isRefreshing = state.weather.loading && snapshot != null,
        onRefresh = { vm.refresh() },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 128.dp)) {
            item(key = "hero") {
                Hero(state, palette, mood, onChild = { sheet = TodaySheet.CHILD }, onHourly = { sheet = TodaySheet.HOURLY }, onNotifications = onNotifications)
            }
            when {
                snapshot == null && !state.weather.loading && state.weather.error != null -> item(key = "error") {
                    WkCard(Modifier.padding(horizontal = 16.dp)) {
                        IconBadge(Icons.Rounded.CloudOff, Wk.colors.inkSoft, Wk.colors.muted)
                        Spacer(Modifier.height(12.dp))
                        Text("Не получилось загрузить прогноз", style = MaterialTheme.typography.titleMedium, color = Wk.colors.ink)
                        Text("Проверьте интернет — как только он появится, комплект будет готов.", style = MaterialTheme.typography.bodyMedium, color = Wk.colors.inkSoft)
                        Spacer(Modifier.height(14.dp))
                        PrimaryButton("Повторить", { vm.refresh() }, Modifier.fillMaxWidth())
                    }
                }
                plan == null -> item(key = "skeleton") { Skeleton() }
                else -> {
                    val rec = plan.recommendation
                    if (state.weather.offline) item(key = "offline") {
                        Banner(
                            icon = Icons.Rounded.CloudOff,
                            title = "Нет сети",
                            text = "Показываем прогноз на ${plan.snapshot.fetchedAt.format(HHMM)}",
                            container = Wk.colors.sunSoft,
                            tint = Wk.colors.sun,
                            action = "Повторить",
                            onClick = { vm.refresh() },
                        )
                    }
                    val replaced = rec.slots.firstOrNull { it.replacement != null }
                    if (replaced != null) item(key = "changed") {
                        Banner(
                            icon = Icons.Rounded.SwapHoriz,
                            title = "Комплект обновлён: ${rec.replacedCount} ${pluralItems(rec.replacedCount)}",
                            text = replaced.replacement!!.reason,
                            container = Wk.colors.accentSoft,
                            tint = Wk.colors.accent,
                            onClick = { onOpenOutfit(today, false) },
                        )
                    }
                    item(key = "outfit") {
                        WkCard(Modifier.padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 20.dp)) {
                            SectionHeader(
                                "Что надеть",
                                subtitle = if (rec.state == OutfitState.WORN) "Собрали · ${rec.slots.size} ${pluralItems(rec.slots.size)}" else "${rec.slots.size} ${pluralItems(rec.slots.size)} · одеваем по порядку",
                                action = "Подробнее",
                                onAction = { onOpenOutfit(today, false) },
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            Spacer(Modifier.height(16.dp))
                            OutfitStrip(rec.slots, onClick = { onOpenOutfit(today, false) })
                            val p = rec.personalization
                            val cause = if (p.personal != 0.0) personalNote(plan.child.name, p.personal, p.learnedBias != 0.0) else null
                            if (cause != null) {
                                Row(Modifier.padding(horizontal = 20.dp).padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconBadge(Icons.Rounded.Face, Wk.colors.accent, Wk.colors.accentSoft, 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(cause, style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft)
                                }
                            }
                            if (rec.missing.isNotEmpty()) {
                                Column(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rec.missing.take(2).forEach { m ->
                                        MissingRow(m, onAction = { m.unavailable?.let { vm.returnItem(it.id) } ?: onAddItem() })
                                    }
                                }
                            }
                            if (plan.items.isEmpty()) {
                                EmptyWardrobeCta(onSample = { vm.seedWardrobe() }, onAdd = onAddItem)
                            }
                        }
                    }
                    item(key = "route") {
                        val a = rec.assessment
                        val hours = plan.snapshot.hoursOf(today).filter { it.time.hour in 7..21 }
                        WkCard(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp), onClick = { sheet = TodaySheet.HOURLY }) {
                            SectionHeader(
                                "Погода на маршруте",
                                subtitle = "Комплект рассчитан на ${a.worst.label.lowercase()}: ${formatTemp(a.worst.effective)}" +
                                    if (a.maxWind >= RecommendationEngine.WINDY) " и ветер" else "",
                            )
                            Spacer(Modifier.height(4.dp))
                            DayCurve(
                                points = hours.map { it.time.hour.toFloat() to WeatherNormalizer.effective(it.temp, it.windSpeed, it.humidity) },
                                markers = a.points.map {
                                    CurveMarker(it.time.hour + it.time.minute / 60f, it.effective, "${it.label} ${it.time.format(HHMM)}", it == a.worst)
                                },
                                modifier = Modifier.fillMaxWidth().height(190.dp),
                            )
                            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Почасовой прогноз и неделя", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = Wk.colors.frost)
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Wk.colors.frost, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    item(key = "actions") {
                        Row(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val target = state.feedbackTarget
                            ActionTile(
                                title = target?.title ?: "Как было?",
                                subtitle = target?.existing?.let { "Ответ: ${it.rating.title.lowercase()}" } ?: "Два касания — и советы точнее",
                                container = Wk.colors.card,
                                content = Wk.colors.ink,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    feedbackFor = target
                                    sheet = TodaySheet.FEEDBACK
                                },
                            ) { FaceArt(target?.existing?.rating ?: Rating.OK, Modifier.size(46.dp)) }
                            ActionTile(
                                title = "Чек-лист сборов",
                                subtitle = "Отмечайте, что уже надели",
                                container = MaterialTheme.colorScheme.primary,
                                content = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenOutfit(today, true) },
                            ) {
                                IconBadge(Icons.Rounded.Checklist, MaterialTheme.colorScheme.onPrimary, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f), 46.dp)
                            }
                        }
                    }
                }
            }
        }
        StatusBarScrim(scrolled)
    }

    when (sheet) {
        TodaySheet.CHILD -> ChildSwitcherSheet(
            children = state.children,
            activeId = plan?.child?.id,
            canAdd = state.children.size < state.settings.maxChildren,
            onSelect = { vm.selectChild(it); sheet = null },
            onAdd = {
                sheet = null
                if (state.children.size < state.settings.maxChildren) onAddChild() else onPremium()
            },
            onDismiss = { sheet = null },
        )
        TodaySheet.HOURLY -> if (snapshot != null) {
            val now = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS)
            val child = plan?.child
            HourlySheet(
                hours = snapshot.hourly.filter { !it.time.isBefore(now) }.take(24),
                days = snapshot.daily.filter { !it.date.isBefore(today) }.take(7),
                leave = child?.leaveTime ?: java.time.LocalTime.of(8, 0),
                back = child?.returnTime ?: java.time.LocalTime.of(17, 30),
                onDismiss = { sheet = null },
            )
        }
        TodaySheet.FEEDBACK -> feedbackFor?.let { target ->
            var thanked by remember { mutableStateOf(false) }
            FeedbackSheet(
                title = target.title,
                subtitle = "${dateLabel(target.date)} · учтём в следующих комплектах",
                outfit = target.outfit.map { it.first to Color(it.second) },
                initial = target.existing?.rating,
                initialTags = target.existing?.tags.orEmpty(),
                onRate = { rating, tags ->
                    vm.saveFeedback(target.date, rating, tags)
                    if (!thanked) {
                        thanked = true
                        scope.launch { snackbar.showSnackbar("Спасибо, учту в следующих комплектах") }
                    }
                },
                onDismiss = { sheet = null },
            )
        }
        null -> Unit
    }
}

private fun personalNote(name: String, shift: Double, learned: Boolean): String {
    val deg = abs(shift).roundToInt()
    val how = if (shift > 0) "теплее" else "легче"
    val source = if (learned) "по вашим оценкам" else "по термопрофилю"
    return "Учитываем, что $name ${if (shift > 0) "мёрзнет" else "быстро греется"}: одеваем на $deg° $how ($source)"
}

@Composable
private fun Hero(
    state: TodayUiState,
    palette: MoodPalette,
    mood: Mood,
    onChild: () -> Unit,
    onHourly: () -> Unit,
    onNotifications: () -> Unit,
) {
    val c = Wk.colors
    val snapshot = state.weather.snapshot
    val child = state.plan?.child ?: state.children.firstOrNull { it.id == state.settings.activeChildId } ?: state.children.firstOrNull()
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to palette.top, 0.62f to palette.middle, 1f to c.paper)),
    ) {
        if (mood == Mood.NIGHT) NightSky(Modifier.matchParentSize())
        Column(
            Modifier
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 18.dp),
        ) {
            Row(Modifier.height(46.dp), verticalAlignment = Alignment.CenterVertically) {
                if (child != null) Row(
                    Modifier
                        .clip(CircleShape)
                        .press(onChild)
                        .background(palette.chip)
                        .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(child, 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${child.name}, ${child.ageLabel}", style = MaterialTheme.typography.titleSmall, color = palette.content)
                        Text(
                            "${child.destination.short} в ${child.leaveTime.format(HHMM)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.contentSoft,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.ExpandMore, null, tint = palette.contentSoft, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.weight(1f))
                if (snapshot?.isDemo == true) {
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(palette.chip)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Science, null, tint = palette.content, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("демо", style = MaterialTheme.typography.labelSmall, color = palette.content)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                CircleIconButton(Icons.Rounded.NotificationsNone, onNotifications, contentDescription = "Уведомления", container = palette.chip, tint = palette.content, size = 44.dp)
            }
            Spacer(Modifier.height(22.dp))
            if (snapshot == null) {
                Text("Загружаем прогноз…", style = MaterialTheme.typography.headlineSmall, color = palette.content)
                Spacer(Modifier.height(140.dp))
                return@Column
            }
            val cur = snapshot.current
            Row(Modifier.press(onHourly), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${snapshot.place} · ${if (state.weather.offline) "данные на" else "обновлено"} ${snapshot.fetchedAt.format(HHMM)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.contentSoft,
                        maxLines = 1,
                    )
                    Text(formatTemp(cur.temp), style = MaterialTheme.typography.displayLarge, color = palette.content)
                    Text(cur.condition.title, style = MaterialTheme.typography.titleMedium, color = palette.content)
                }
                WeatherArt(cur.condition, cur.isDay, Modifier.size(136.dp))
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip(Icons.Rounded.Thermostat, "ощущается ${formatTemp(WeatherNormalizer.effective(cur.temp, cur.windSpeed, cur.humidity))}", palette)
                HeroChip(Icons.Rounded.Air, "${cur.windSpeed.roundToInt()} м/с", palette)
                val prob = snapshot.hourAt(LocalDateTime.now())?.precipProbability ?: 0
                HeroChip(Icons.Rounded.WaterDrop, "$prob%", palette)
            }
            val rec = state.plan?.recommendation
            if (rec != null) {
                Spacer(Modifier.height(24.dp))
                Text(rec.headline, style = MaterialTheme.typography.headlineMedium, color = palette.content)
                val key = rec.verdict.substringAfter(": ", "").replace(" + ", " и ")
                if (key.isNotBlank()) {
                    Text("Главное — $key", style = MaterialTheme.typography.bodyLarge, color = palette.contentSoft, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun HeroChip(icon: ImageVector, text: String, palette: MoodPalette) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(palette.chip)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = palette.content, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = palette.content, maxLines = 1)
    }
}

@Composable
private fun NightSky(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "stars")
    val twinkle by t.animateFloat(0.4f, 1f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "tw")
    Canvas(modifier) {
        val stars = listOf(0.12f to 0.18f, 0.32f to 0.08f, 0.55f to 0.22f, 0.78f to 0.12f, 0.9f to 0.34f, 0.2f to 0.42f, 0.66f to 0.46f, 0.44f to 0.36f)
        stars.forEachIndexed { i, (x, y) ->
            val a = if (i % 2 == 0) twinkle else 1.4f - twinkle
            star(Offset(size.width * x, size.height * y), if (i % 3 == 0) 3.2f else 2.2f, Color.White.copy(alpha = a.coerceIn(0.2f, 1f) * 0.8f))
        }
    }
}

@Composable
private fun Banner(
    icon: ImageVector,
    title: String,
    text: String,
    container: Color,
    tint: Color,
    action: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .press(onClick)
            .background(container)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, tint, Wk.colors.card, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Wk.colors.ink)
            Text(text, style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft)
        }
        if (action != null) {
            Text(action, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = Wk.colors.ink)
        } else {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Wk.colors.ink, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ActionTile(
    title: String,
    subtitle: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    art: @Composable () -> Unit,
) {
    Column(
        modifier
            .height(164.dp)
            .clip(RoundedCornerShape(28.dp))
            .press(onClick)
            .background(container)
            .padding(18.dp),
    ) {
        art()
        Spacer(Modifier.weight(1f))
        Text(title, style = MaterialTheme.typography.titleMedium, color = content)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.7f), maxLines = 2)
    }
}

@Composable
private fun EmptyWardrobeCta(onSample: () -> Unit, onAdd: () -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Wk.colors.frostSoft)
            .padding(16.dp),
    ) {
        Text("Пока это общие советы", style = MaterialTheme.typography.titleSmall, color = Wk.colors.ink)
        Text(
            "Добавьте 5 основных вещей — куртку, шапку, обувь и пару кофт — и комплект соберётся из шкафа вашего ребёнка.",
            style = MaterialTheme.typography.bodySmall,
            color = Wk.colors.inkSoft,
            modifier = Modifier.padding(top = 2.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoftButton("Пример", onSample, Modifier.weight(1f), container = Wk.colors.card, height = 48.dp)
            PrimaryButton("Добавить вещь", onAdd, Modifier.weight(1.4f).height(48.dp))
        }
    }
}

@Composable
private fun Skeleton() {
    val t = rememberInfiniteTransition(label = "skeleton")
    val a by t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Column(Modifier.padding(horizontal = 16.dp).alpha(a), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(28.dp)).background(Wk.colors.muted))
        Box(Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(28.dp)).background(Wk.colors.muted))
    }
}
