package com.weatherkid.app.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.SoftButton
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.components.ToggleRow
import com.weatherkid.app.ui.components.TopBar
import com.weatherkid.app.ui.components.WkCard
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.shared.HHMM
import com.weatherkid.app.ui.theme.Wk
import java.time.LocalTime

@Composable
fun NotificationsScreen(onBack: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val s = state.settings
    val c = Wk.colors
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var picking by remember { mutableStateOf<Boolean?>(null) }
    StatusBarIcons(dark = !c.isDark)

    Column(Modifier.fillMaxSize().background(c.paper)) {
        TopBar("Уведомления", onBack = onBack, subtitle = "Три канала — каждый можно выключить")
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
        ) {
            if (!granted) {
                WkCard(Modifier.padding(bottom = 12.dp), color = c.sunSoft) {
                    Text("Уведомления запрещены", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    Text("Без них не узнаете о смене погоды и комплекте на завтра", style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton("Разрешить", { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }, Modifier.fillMaxWidth())
                }
            }
            Channel(
                icon = Icons.Rounded.WbTwilight,
                title = "Утренний комплект",
                text = "Вердикт дня. Не придёт, если вечером комплект утверждён и прогноз не изменился",
                enabled = s.notifyMorning,
                onToggle = { vm.setChannel(morning = it) },
                time = s.morningTime,
                onTime = { picking = true },
                onTest = { vm.sendTest("morning") },
            )
            Channel(
                icon = Icons.Rounded.SwapHoriz,
                title = "Смена прогноза",
                text = "Только при заметных изменениях: ±3° по ощущению или появились осадки — с конкретной заменой вещи",
                enabled = s.notifyChange,
                onToggle = { vm.setChannel(change = it) },
                time = null,
                onTime = {},
                onTest = { vm.sendTest("change") },
            )
            Channel(
                icon = Icons.Rounded.Bedtime,
                title = "Вечерняя подготовка",
                text = "Комплект на завтра и вопрос «как было сегодня?»",
                enabled = s.notifyEvening,
                onToggle = { vm.setChannel(evening = it) },
                time = s.eveningTime,
                onTime = { picking = false },
                onTest = { vm.sendTest("evening") },
            )
            Text(
                "Прогноз обновляется в фоне раз в 3 часа через WorkManager — без лишних пробуждений телефона",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkFaint,
                modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp),
            )
        }
    }

    picking?.let { morning ->
        val initial = if (morning) s.morningTime else s.eveningTime
        val picker = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = null },
            containerColor = c.card,
            title = { Text(if (morning) "Утреннее уведомление" else "Вечернее уведомление") },
            text = {
                TimePicker(
                    picker,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = c.muted,
                        selectorColor = MaterialTheme.colorScheme.primary,
                        timeSelectorSelectedContainerColor = c.frostSoft,
                        timeSelectorUnselectedContainerColor = c.muted,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val t = LocalTime.of(picker.hour, picker.minute)
                    if (morning) vm.setMorning(t) else vm.setEvening(t)
                    picking = null
                }) { Text("Готово", color = c.ink) }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text("Отмена", color = c.inkSoft) } },
        )
    }
}

@Composable
private fun Channel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    text: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    time: LocalTime?,
    onTime: () -> Unit,
    onTest: () -> Unit,
) {
    val c = Wk.colors
    WkCard(Modifier.padding(bottom = 12.dp), contentPadding = PaddingValues(16.dp)) {
        ToggleRow(title, enabled, onToggle, icon = icon)
        Text(text, style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (time != null) {
                Text(
                    time.format(HHMM),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (enabled) c.ink else c.inkFaint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .press(onTime)
                        .background(c.muted)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            SoftButton("Пример", onTest, icon = Icons.Rounded.NotificationsActive, height = 42.dp)
        }
    }
}

