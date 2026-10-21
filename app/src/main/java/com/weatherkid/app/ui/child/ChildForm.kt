package com.weatherkid.app.ui.child

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weatherkid.app.domain.model.Gender
import com.weatherkid.app.domain.model.Rating
import com.weatherkid.app.domain.model.ThermoProfile
import com.weatherkid.app.domain.model.pluralYears
import com.weatherkid.app.ui.components.SegmentedControl
import com.weatherkid.app.ui.components.WkTextField
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.shared.ChoiceTile
import com.weatherkid.app.ui.shared.FaceArt
import com.weatherkid.app.ui.theme.Unbounded
import com.weatherkid.app.ui.theme.Wk

val AvatarColors = listOf(0xFF6C8CFF, 0xFFFF8A5C, 0xFF2BB673, 0xFFB57BEA, 0xFFF5A524)

@Composable
fun FormLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = Wk.colors.ink, modifier = modifier.padding(top = 22.dp, bottom = 10.dp, start = 4.dp))
}

/** Основные поля профиля ребёнка — общие для онбординга и редактирования. */
@Composable
fun ChildBasics(
    name: String,
    onName: (String) -> Unit,
    age: Int,
    onAge: (Int) -> Unit,
    gender: Gender?,
    onGender: (Gender?) -> Unit,
    thermo: ThermoProfile,
    onThermo: (ThermoProfile) -> Unit,
) {
    FormLabel("Как зовут")
    WkTextField(name, onName, placeholder = "Имя или прозвище")
    FormLabel("Сколько лет")
    AgePicker(age, onAge)
    FormLabel("Пол (необязательно)")
    SegmentedControl(
        options = listOf("Не указывать", Gender.BOY.title, Gender.GIRL.title),
        selected = when (gender) {
            null -> 0
            Gender.BOY -> 1
            Gender.GIRL -> 2
        },
        onSelect = { onGender(listOf(null, Gender.BOY, Gender.GIRL)[it]) },
    )
    FormLabel("Как переносит холод")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThermoProfile.entries.forEach { t ->
            ChoiceTile(
                title = t.title,
                subtitle = t.subtitle,
                selected = thermo == t,
                onClick = { onThermo(t) },
                modifier = Modifier.weight(1f),
            ) {
                FaceArt(
                    when (t) {
                        ThermoProfile.CHILLY -> Rating.COLD
                        ThermoProfile.NORMAL -> Rating.OK
                        ThermoProfile.WARM -> Rating.HOT
                    },
                    Modifier.size(52.dp),
                )
            }
        }
    }
    Text(
        "Можно поменять позже — а по вашим оценкам после прогулок приложение подстроится само",
        style = MaterialTheme.typography.bodySmall,
        color = Wk.colors.inkSoft,
        modifier = Modifier.padding(top = 10.dp, start = 4.dp),
    )
}

@Composable
fun AgePicker(age: Int, onAge: (Int) -> Unit) {
    val state = rememberLazyListState()
    LaunchedEffect(Unit) { state.scrollToItem((age - 3).coerceAtLeast(0)) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
            items((1..11).toList()) { n ->
                val selected = n == age
                val bg by animateColorAsState(if (selected) androidx.compose.material3.MaterialTheme.colorScheme.primary else Wk.colors.card, label = "age")
                Box(
                    Modifier
                        .size(if (selected) 62.dp else 54.dp)
                        .clip(CircleShape)
                        .press({ onAge(n) })
                        .background(bg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$n",
                        fontFamily = Unbounded,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (selected) 24.sp else 18.sp,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else Wk.colors.inkSoft,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(pluralYears(age), style = MaterialTheme.typography.labelMedium, color = Wk.colors.inkSoft)
    }
}
