package com.weatherkid.app.ui.profile

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.platform.LocalContext
import com.weatherkid.app.widget.WeatherKidWidgetReceiver
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.DemoWeather
import com.weatherkid.app.domain.model.Personalization
import com.weatherkid.app.domain.model.TempUnit
import com.weatherkid.app.domain.model.ThemeMode
import com.weatherkid.app.ui.components.AccuracyBars
import com.weatherkid.app.ui.components.Avatar
import com.weatherkid.app.ui.components.Hairline
import com.weatherkid.app.ui.components.IconBadge
import com.weatherkid.app.ui.components.SegmentedControl
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.components.StatusBarScrim
import com.weatherkid.app.ui.components.ToggleRow
import com.weatherkid.app.ui.components.WkCard
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.navigation.LocalSnackbar
import com.weatherkid.app.ui.shared.CitySearch
import com.weatherkid.app.ui.shared.HHMM
import com.weatherkid.app.ui.shared.PremiumBadge
import com.weatherkid.app.ui.shared.WkSheet
import com.weatherkid.app.ui.shared.drawDashedBorder
import com.weatherkid.app.ui.theme.Unbounded
import com.weatherkid.app.ui.theme.Wk
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ProfileSheet { CITY, THEME, DEMO }

@Composable
fun ProfileScreen(
    onOpenChild: (Long) -> Unit,
    onAddChild: () -> Unit,
    onPremium: () -> Unit,
    onNotifications: () -> Unit,
    vm: ProfileViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val s = state.settings
    val c = Wk.colors
    var sheet by remember { mutableStateOf<ProfileSheet?>(null) }
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    StatusBarIcons(dark = !c.isDark)
    val scroll = rememberScrollState()

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 128.dp),
    ) {
        Text("Профиль", style = MaterialTheme.typography.headlineLarge, color = c.ink)
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Shield, null, tint = c.mint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("Данные детей хранятся только на этом телефоне", style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
        }

        GroupLabel("Дети")
        state.children.forEach { (child, p) ->
            ChildCard(child, p, active = child.id == (s.activeChildId ?: state.children.firstOrNull()?.first?.id), onClick = { onOpenChild(child.id) })
            Spacer(Modifier.height(8.dp))
        }
        val canAdd = state.children.size < s.maxChildren
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .press({ if (canAdd) onAddChild() else onPremium() })
                .drawDashedBorder(c.inkFaint, 24.dp)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Add, null, tint = c.ink)
            Spacer(Modifier.width(12.dp))
            Text("Добавить ребёнка", style = MaterialTheme.typography.titleSmall, color = c.ink, modifier = Modifier.weight(1f))
            if (!canAdd) PremiumBadge()
        }

        GroupLabel("Точность советов")
        AccuracyCard(state.stats, s.premium, onPremium)

        GroupLabel("Настройки")
        WkCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
            SettingRow(Icons.Rounded.LocationOn, "Город", s.city?.name ?: "Не выбран") { sheet = ProfileSheet.CITY }
            Hairline()
            Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Rounded.Thermostat, c.ink, c.muted)
                Spacer(Modifier.width(14.dp))
                Text("Единицы", style = MaterialTheme.typography.titleSmall, color = c.ink, modifier = Modifier.weight(1f))
                SegmentedControl(
                    listOf("°C", "°F"),
                    selected = if (s.unit == TempUnit.CELSIUS) 0 else 1,
                    onSelect = { vm.setUnit(if (it == 0) TempUnit.CELSIUS else TempUnit.FAHRENHEIT) },
                    modifier = Modifier.width(132.dp),
                )
            }
            Hairline()
            SettingRow(
                Icons.Rounded.Notifications,
                "Уведомления",
                if (s.notifyMorning || s.notifyEvening) "${s.morningTime.format(HHMM)} и ${s.eveningTime.format(HHMM)}" else "выключены",
                onClick = onNotifications,
            )
            Hairline()
            SettingRow(Icons.Rounded.Contrast, "Тема", s.theme.title + if (s.dynamicColor) " · Material You" else "") { sheet = ProfileSheet.THEME }
            Hairline()
            val context = LocalContext.current
            SettingRow(Icons.Rounded.Widgets, "Виджет на рабочий стол", "4×2") {
                val manager = AppWidgetManager.getInstance(context)
                if (manager.isRequestPinAppWidgetSupported) {
                    manager.requestPinAppWidget(ComponentName(context, WeatherKidWidgetReceiver::class.java), null, null)
                } else {
                    scope.launch { snackbar.showSnackbar("Добавьте виджет «Что надеть сегодня» с рабочего стола") }
                }
            }
        }

        GroupLabel("Для демонстрации")
        WkCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
            SettingRow(Icons.Rounded.Science, "Сценарий погоды", s.demoWeather.title) { sheet = ProfileSheet.DEMO }
            Hairline()
            SettingRow(Icons.Rounded.Checkroom, "Заполнить гардероб примером", "18 вещей") {
                vm.seedWardrobe()
                scope.launch { snackbar.showSnackbar("Добавили пример гардероба с историей ношения") }
            }
        }

        Spacer(Modifier.height(20.dp))
        PremiumBanner(s.premium, onPremium)

        Text(
            "WeatherKid 1.0 · прогноз погоды: Open-Meteo",
            style = MaterialTheme.typography.labelSmall,
            color = c.inkFaint,
            modifier = Modifier.padding(top = 20.dp).fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
    StatusBarScrim(scroll.value > 40)
    }

    when (sheet) {
        ProfileSheet.CITY -> WkSheet({ sheet = null }) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
                Text("Город для прогноза", style = MaterialTheme.typography.headlineSmall, color = c.ink, modifier = Modifier.padding(bottom = 16.dp))
                CitySearch(s.city, onSelect = { vm.setCity(it); sheet = null })
            }
        }
        ProfileSheet.THEME -> WkSheet({ sheet = null }) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                Text("Оформление", style = MaterialTheme.typography.headlineSmall, color = c.ink, modifier = Modifier.padding(bottom = 16.dp))
                SegmentedControl(ThemeMode.entries.map { it.title }, ThemeMode.entries.indexOf(s.theme), { vm.setTheme(ThemeMode.entries[it]) })
                if (Build.VERSION.SDK_INT >= 31) {
                    Spacer(Modifier.height(12.dp))
                    ToggleRow(
                        "Динамический цвет",
                        s.dynamicColor,
                        vm::setDynamic,
                        subtitle = "Material You: акценты из обоев телефона",
                        icon = Icons.Rounded.Palette,
                    )
                }
            }
        }
        ProfileSheet.DEMO -> WkSheet({ sheet = null }) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                Text("Сценарий погоды", style = MaterialTheme.typography.headlineSmall, color = c.ink)
                Text(
                    "Чтобы показать, как меняются комплекты, не дожидаясь нужной погоды. Демо-данные помечены в шапке.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkSoft,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
                DemoWeather.entries.forEach { d ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .press({ vm.setDemo(d); sheet = null })
                            .background(if (s.demoWeather == d) c.card else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(s.demoWeather == d, onClick = { vm.setDemo(d); sheet = null }, colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary))
                        Column {
                            Text(d.title, style = MaterialTheme.typography.titleSmall, color = c.ink)
                            Text(d.subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
                        }
                    }
                }
            }
        }
        null -> Unit
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = Wk.colors.ink, modifier = Modifier.padding(top = 24.dp, bottom = 10.dp, start = 4.dp))
}

@Composable
private fun ChildCard(child: ChildProfile, p: Personalization, active: Boolean, onClick: () -> Unit) {
    val c = Wk.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .press(onClick)
            .background(c.card)
            .then(if (active) Modifier.border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(24.dp)) else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(child, 52.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${child.name}, ${child.ageLabel}", style = MaterialTheme.typography.titleMedium, color = c.ink)
                if (active) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "сейчас",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            val shift = p.personal
            Text(
                when {
                    shift > 0 -> "${child.thermo.title}: одеваем на ${abs(shift).roundToInt()}° теплее"
                    shift < 0 -> "${child.thermo.title}: одеваем на ${abs(shift).roundToInt()}° легче"
                    else -> "${child.thermo.title} термопрофиль"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (shift != 0.0) c.accent else c.inkSoft,
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.inkFaint)
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    val c = Wk.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .press(onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, c.ink, c.muted)
        Spacer(Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = c.inkSoft, maxLines = 1)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.inkFaint)
    }
}

@Composable
private fun AccuracyCard(stats: AccuracyStats, premium: Boolean, onPremium: () -> Unit) {
    val c = Wk.colors
    Box {
        WkCard(Modifier.then(if (!premium) Modifier.blur(10.dp) else Modifier)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stats.percent?.let { "$it%" } ?: "—",
                        fontFamily = Unbounded,
                        fontWeight = FontWeight.Medium,
                        fontSize = 44.sp,
                        color = c.mint,
                    )
                    Text(
                        if (stats.count == 0) "Оценок пока нет — отметьте после прогулки, как было" else "оценок «комфортно» за месяц · всего ${stats.count}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSoft,
                    )
                }
                AccuracyBars(if (stats.weekly.isEmpty()) List(6) { 0f } else stats.weekly, Modifier.height(64.dp))
            }
        }
        if (!premium) {
            Row(
                Modifier
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .press(onPremium)
                    .background(c.card)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Lock, null, tint = c.sun, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Статистика в Premium", style = MaterialTheme.typography.labelLarge, color = c.ink)
            }
        }
    }
}

@Composable
private fun PremiumBanner(active: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .press(onClick)
            .background(Brush.linearGradient(listOf(Color(0xFFFFC66B), Color(0xFFFF8A5C))))
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(if (active) "Premium активен" else "WeatherKid Premium", style = MaterialTheme.typography.headlineSmall, color = Color(0xFF3A1E08))
            Text(
                if (active) "До 5 детей, гардероб без лимита, статистика" else "До 5 детей, безлимитный гардероб, план на неделю",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xCC3A1E08),
            )
        }
        Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF3A1E08))
        }
    }
}
