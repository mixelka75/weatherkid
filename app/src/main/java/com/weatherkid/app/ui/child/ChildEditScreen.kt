package com.weatherkid.app.ui.child

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.weatherkid.app.domain.engine.ComfortProfileCalculator
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.Destination
import com.weatherkid.app.domain.model.Mobility
import com.weatherkid.app.domain.model.Personalization
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.FeedbackRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.ui.components.Avatar
import com.weatherkid.app.ui.components.IconBadge
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.SoftButton
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.components.TopBar
import com.weatherkid.app.ui.components.WkCard
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.shared.ChoiceTile
import com.weatherkid.app.ui.shared.HHMM
import com.weatherkid.app.ui.theme.Wk
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

data class ChildEditState(
    val loaded: Boolean = false,
    val child: ChildProfile = ChildProfile(0, "", 5),
    val isNew: Boolean = true,
    val personalization: Personalization? = null,
    val canDelete: Boolean = false,
)

@HiltViewModel
class ChildEditViewModel @Inject constructor(
    private val children: ChildRepository,
    private val feedback: FeedbackRepository,
    private val settings: SettingsRepository,
    private val comfort: ComfortProfileCalculator,
) : ViewModel() {
    private val _state = MutableStateFlow(ChildEditState())
    val state = _state.asStateFlow()

    fun init(id: Long) {
        if (_state.value.loaded) return
        viewModelScope.launch {
            val all = children.children()
            val existing = all.firstOrNull { it.id == id }
            if (existing != null) {
                _state.value = ChildEditState(true, existing, false, comfort.personalize(existing, feedback.all(id), LocalDate.now()), all.size > 1)
            } else {
                _state.value = ChildEditState(true, ChildProfile(0, "", 5, avatarColor = AvatarColors[all.size % AvatarColors.size]), true)
            }
        }
    }

    fun edit(block: (ChildProfile) -> ChildProfile) = _state.update { it.copy(child = block(it.child)) }

    /** Сброс обучения: старые оценки перестают влиять на рекомендации. */
    fun resetLearning() = viewModelScope.launch {
        val child = _state.value.child.copy(learningResetAt = LocalDate.now().plusDays(1))
        children.save(child)
        _state.update { it.copy(child = child, personalization = comfort.personalize(child, emptyList(), LocalDate.now())) }
    }

    /** false — превышен лимит детей бесплатной версии. */
    suspend fun save(): Boolean {
        val s = settings.current()
        val child = _state.value.child
        if (_state.value.isNew && children.children().size >= s.maxChildren) return false
        val id = children.save(child.copy(name = child.name.trim()))
        if (_state.value.isNew) settings.update { it.copy(activeChildId = id) }
        return true
    }

    suspend fun delete() {
        val id = _state.value.child.id
        children.delete(id)
        val rest = children.children()
        settings.update { it.copy(activeChildId = rest.firstOrNull()?.id) }
    }
}

@Composable
fun ChildEditScreen(id: Long, onDone: () -> Unit, onPremium: () -> Unit, vm: ChildEditViewModel = hiltViewModel()) {
    LaunchedEffect(id) { vm.init(id) }
    val state by vm.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val c = Wk.colors
    var picking by remember { mutableStateOf<Boolean?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    StatusBarIcons(dark = !c.isDark)
    if (!state.loaded) return
    val child = state.child

    Column(Modifier.fillMaxSize().background(c.paper).imePadding()) {
        TopBar(if (state.isNew) "Новый профиль" else child.name.ifBlank { "Профиль ребёнка" }, onBack = onDone) {
            Avatar(child.copy(name = child.name.ifBlank { "?" }), 40.dp)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            ChildBasics(
                name = child.name, onName = { v -> vm.edit { it.copy(name = v) } },
                age = child.age, onAge = { v -> vm.edit { it.copy(age = v) } },
                gender = child.gender, onGender = { v -> vm.edit { it.copy(gender = v) } },
                thermo = child.thermo, onThermo = { v -> vm.edit { it.copy(thermo = v) } },
            )

            FormLabel("Как гуляет")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Mobility.entries.forEach { m ->
                    ChoiceTile(m.title, m.subtitle, child.mobility == m, { vm.edit { it.copy(mobility = m) } }, Modifier.weight(1f)) {
                        IconBadge(mobilityIcon(m), c.ink, c.muted, 48.dp)
                    }
                }
            }

            FormLabel("Куда ходит")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Destination.entries.forEach { d ->
                    ChoiceTile(d.title, null, child.destination == d, { vm.edit { it.copy(destination = d) } }, Modifier.weight(1f)) {
                        IconBadge(destinationIcon(d), c.ink, c.muted, 48.dp)
                    }
                }
            }

            FormLabel("Окно прогулки")
            Text(
                "Комплект считаем по худшей погоде между выходом и возвращением",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkSoft,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeTile(Icons.AutoMirrored.Rounded.Logout, "Выход", child.leaveTime, Modifier.weight(1f)) { picking = true }
                TimeTile(Icons.AutoMirrored.Rounded.Login, "Возвращение", child.returnTime, Modifier.weight(1f)) { picking = false }
            }

            state.personalization?.let { p ->
                FormLabel("Чему научились")
                WkCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.AutoMirrored.Rounded.TrendingUp, c.accent, c.accentSoft)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            val learned = p.learnedBias
                            Text(
                                when {
                                    p.feedbackCount == 0 -> "Пока нет оценок"
                                    learned > 0 -> "Одеваем на ${abs(learned).roundToInt()}° теплее стандарта"
                                    learned < 0 -> "Одеваем на ${abs(learned).roundToInt()}° легче стандарта"
                                    else -> "Стандартные советы подходят"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = c.ink,
                            )
                            Text(
                                if (p.feedbackCount == 0) "Отмечайте после прогулки «холодно / комфортно / жарко»"
                                else "По ${p.feedbackCount} оценкам, свежие весят больше",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkSoft,
                            )
                        }
                    }
                    if (p.feedbackCount > 0) {
                        Spacer(Modifier.height(12.dp))
                        SoftButton("Сбросить обучение", vm::resetLearning, Modifier.fillMaxWidth(), icon = Icons.Rounded.RestartAlt, height = 48.dp)
                        Text(
                            "Пригодится при смене сезона или гардероба: старые оценки перестанут влиять",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkFaint,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }

            if (state.canDelete) {
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .press({ confirmDelete = true })
                        .background(c.dangerSoft)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = c.danger)
                    Spacer(Modifier.width(10.dp))
                    Text("Удалить профиль и все его данные", style = MaterialTheme.typography.titleSmall, color = c.danger)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        PrimaryButton(
            "Сохранить",
            onClick = { scope.launch { if (vm.save()) onDone() else onPremium() } },
            enabled = child.name.isNotBlank(),
            icon = Icons.Rounded.Check,
            modifier = Modifier.navigationBarsPadding().padding(16.dp).fillMaxWidth(),
        )
    }

    picking?.let { leave ->
        val initial = if (leave) child.leaveTime else child.returnTime
        val pickerState = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = null },
            containerColor = c.card,
            title = { Text(if (leave) "Во сколько выходите" else "Во сколько возвращаетесь") },
            text = {
                TimePicker(
                    pickerState,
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
                    val t = LocalTime.of(pickerState.hour, pickerState.minute)
                    vm.edit { if (leave) it.copy(leaveTime = t) else it.copy(returnTime = t) }
                    picking = null
                }) { Text("Готово", color = c.ink) }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text("Отмена", color = c.inkSoft) } },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = c.card,
            title = { Text("Удалить профиль ${child.name}?") },
            text = { Text("Удалятся гардероб, фото вещей, комплекты и оценки этого ребёнка. Это нельзя отменить.") },
            confirmButton = { TextButton(onClick = { scope.launch { vm.delete(); onDone() } }) { Text("Удалить", color = c.danger) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Оставить", color = c.ink) } },
        )
    }
}

private fun mobilityIcon(m: Mobility): ImageVector = when (m) {
    Mobility.STROLLER -> Icons.Rounded.ChildFriendly
    Mobility.CALM -> Icons.AutoMirrored.Rounded.DirectionsWalk
    Mobility.ACTIVE -> Icons.AutoMirrored.Rounded.DirectionsRun
}

private fun destinationIcon(d: Destination): ImageVector = when (d) {
    Destination.KINDERGARTEN -> Icons.Rounded.ChildCare
    Destination.SCHOOL -> Icons.Rounded.School
    Destination.HOME -> Icons.Rounded.Home
}

@Composable
private fun TimeTile(icon: ImageVector, label: String, time: LocalTime, modifier: Modifier, onClick: () -> Unit) {
    val c = Wk.colors
    Row(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .press(onClick)
            .background(c.card)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.inkSoft, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
            Text(time.format(HHMM), style = MaterialTheme.typography.headlineSmall, color = c.ink)
        }
    }
}

