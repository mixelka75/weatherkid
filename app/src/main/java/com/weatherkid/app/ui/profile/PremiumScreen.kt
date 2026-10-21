package com.weatherkid.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weatherkid.app.ui.components.CircleIconButton
import com.weatherkid.app.ui.components.Hairline
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.components.WkCard
import com.weatherkid.app.ui.theme.Wk

/** Таблица 3 курсовой: что бесплатно, а что в Premium. */
private val features = listOf(
    Triple("Профили детей", "1 ребёнок", "до 5 детей"),
    Triple("Цифровой гардероб", "до 30 вещей", "без лимита"),
    Triple("Прогноз", "на сегодня", "почасовой + неделя"),
    Triple("Обучение на оценках", "базовое", "+ статистика точности"),
    Triple("Планирование", "комплект на завтра", "план на 3–7 дней"),
    Triple("Маршрут", "одна точка", "дом – сад – дом"),
    Triple("Уведомления", "утро и смена прогноза", "+ виджет, умное время"),
)

@Composable
fun PremiumScreen(onBack: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val premium = state.settings.premium
    val c = Wk.colors
    StatusBarIcons(dark = true)

    Column(
        Modifier
            .fillMaxSize()
            .background(c.paper)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFFFFC66B), Color(0xFFFFA06B), c.paper))),
        ) {
            Column(Modifier.statusBarsPadding().padding(20.dp)) {
                CircleIconButton(Icons.Rounded.Close, onBack, contentDescription = "Закрыть", container = Color.White.copy(alpha = 0.5f), tint = Color(0xFF3A1E08))
                Spacer(Modifier.height(18.dp))
                Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF3A1E08), modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text("WeatherKid\nPremium", style = MaterialTheme.typography.displaySmall, color = Color(0xFF3A1E08))
                Text(
                    "Больше детей, больше гардероба, длиннее горизонт планирования. Базовый сценарий «что надеть сегодня» остаётся бесплатным.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xCC3A1E08),
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                )
            }
        }
        WkCard(Modifier.padding(horizontal = 16.dp)) {
            Row {
                Spacer(Modifier.weight(1.2f))
                Text("Бесплатно", style = MaterialTheme.typography.labelMedium, color = c.inkSoft, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("Premium", style = MaterialTheme.typography.labelMedium, color = c.sun, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }
            features.forEach { (name, free, pro) ->
                Hairline(Modifier.padding(vertical = 10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.titleSmall, color = c.ink, modifier = Modifier.weight(1.2f))
                    Text(free, style = MaterialTheme.typography.bodySmall, color = c.inkSoft, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text(pro, style = MaterialTheme.typography.bodySmall, color = c.ink, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
        }
        Row(Modifier.padding(16.dp)) {
            PriceCard("Месяц", "249 ₽", "в месяц", Modifier.weight(1f), highlight = false)
            Spacer(Modifier.width(10.dp))
            PriceCard("Год", "1 790 ₽", "≈ 149 ₽ в месяц", Modifier.weight(1f), highlight = true)
        }
        PrimaryButton(
            if (premium) "Отключить Premium" else "Включить Premium",
            onClick = { vm.setPremium(!premium) },
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            container = if (premium) c.muted else MaterialTheme.colorScheme.primary,
            content = if (premium) c.ink else MaterialTheme.colorScheme.onPrimary,
        )
        Text(
            "Демо-режим: в учебной сборке Premium включается переключателем. В релизе — подписка через Google Play Billing с восстановлением покупок.",
            style = MaterialTheme.typography.bodySmall,
            color = c.inkFaint,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
        )
    }
}

@Composable
private fun PriceCard(title: String, price: String, note: String, modifier: Modifier, highlight: Boolean) {
    val c = Wk.colors
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (highlight) c.sunSoft else c.card)
            .padding(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = c.inkSoft)
        Text(price, style = MaterialTheme.typography.headlineMedium, color = c.ink)
        Text(note, style = MaterialTheme.typography.bodySmall, color = if (highlight) c.sun else c.inkSoft)
    }
}
