package com.weatherkid.app.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.City
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.Gender
import com.weatherkid.app.domain.model.ThermoProfile
import com.weatherkid.app.domain.model.WeatherCondition
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.ui.art.WeatherArt
import com.weatherkid.app.ui.child.AvatarColors
import com.weatherkid.app.ui.child.ChildBasics
import com.weatherkid.app.ui.components.CircleIconButton
import com.weatherkid.app.ui.components.IconBadge
import com.weatherkid.app.ui.components.ItemTile
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.shared.CitySearch
import com.weatherkid.app.ui.theme.Wk
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingState(
    val step: Int = 0,
    val name: String = "",
    val age: Int = 5,
    val gender: Gender? = null,
    val thermo: ThermoProfile = ThermoProfile.NORMAL,
    val city: City? = null,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val children: ChildRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state = _state.asStateFlow()

    fun update(block: (OnboardingState) -> OnboardingState) = _state.update(block)

    suspend fun finish() {
        val s = _state.value
        val city = s.city ?: return
        val id = children.save(
            ChildProfile(id = 0, name = s.name.trim(), age = s.age, gender = s.gender, thermo = s.thermo, avatarColor = AvatarColors.first()),
        )
        settings.update { it.copy(onboarded = true, city = city, activeChildId = id) }
    }
}

@Composable
fun OnboardingScreen(onDone: () -> Unit, vm: OnboardingViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val c = Wk.colors
    StatusBarIcons(dark = !c.isDark)
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        scope.launch { vm.finish(); onDone() }
    }
    BackHandler(state.step > 0) { vm.update { it.copy(step = it.step - 1) } }

    Column(Modifier.fillMaxSize().background(c.paper).imePadding()) {
        Row(
            Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .height(46.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.step > 0) {
                CircleIconButton(Icons.AutoMirrored.Rounded.ArrowBack, { vm.update { it.copy(step = it.step - 1) } }, contentDescription = "Назад")
                Spacer(Modifier.width(14.dp))
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { i ->
                    val color by animateColorAsState(if (i <= state.step) MaterialTheme.colorScheme.primary else c.mutedStrong, label = "progress")
                    Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(color))
                }
            }
        }
        AnimatedContent(
            state.step,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut())
            },
            modifier = Modifier.weight(1f),
            label = "step",
        ) { step ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                when (step) {
                    0 -> Welcome()
                    1 -> {
                        Text("Для кого собираем?", style = MaterialTheme.typography.headlineLarge, color = c.ink, modifier = Modifier.padding(top = 8.dp))
                        Text("Возраст и термопрофиль — основа первых рекомендаций", style = MaterialTheme.typography.bodyMedium, color = c.inkSoft, modifier = Modifier.padding(top = 4.dp))
                        ChildBasics(
                            name = state.name, onName = { v -> vm.update { it.copy(name = v) } },
                            age = state.age, onAge = { v -> vm.update { it.copy(age = v) } },
                            gender = state.gender, onGender = { v -> vm.update { it.copy(gender = v) } },
                            thermo = state.thermo, onThermo = { v -> vm.update { it.copy(thermo = v) } },
                        )
                        Spacer(Modifier.height(24.dp))
                    }
                    else -> {
                        Text("Где гуляем?", style = MaterialTheme.typography.headlineLarge, color = c.ink, modifier = Modifier.padding(top = 8.dp))
                        Text(
                            "Нужен прогноз для вашей улицы — погода во дворе часто отличается от средней по городу. Геолокацию можно не включать.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSoft,
                            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
                        )
                        CitySearch(state.city, onSelect = { city -> vm.update { it.copy(city = city) } })
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
        val enabled = when (state.step) {
            0 -> true
            1 -> state.name.isNotBlank()
            else -> state.city != null
        }
        PrimaryButton(
            when (state.step) {
                0 -> "Начать"
                1 -> "Дальше"
                else -> "Собрать первый комплект"
            },
            onClick = {
                if (state.step < 2) vm.update { it.copy(step = it.step + 1) }
                else if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                else scope.launch { vm.finish(); onDone() }
            },
            enabled = enabled,
            trailingIcon = if (state.step == 2) null else Icons.AutoMirrored.Rounded.ArrowForward,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(16.dp)
                .fillMaxWidth(),
        )
    }
}

@Composable
private fun Welcome() {
    val c = Wk.colors
    val t = rememberInfiniteTransition(label = "float")
    val bob by t.animateFloat(-6f, 6f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "bob")
    Box(
        Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .height(330.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFB7CBFF), Color(0xFFFFE1B8)))),
    ) {
        WeatherArt(WeatherCondition.PARTLY_CLOUDY, true, Modifier.size(190.dp).align(Alignment.TopCenter).offset(y = 6.dp))
        ItemTile(
            ClothingCategory.JACKET, Color(0xFF3F6FE8),
            Modifier.align(Alignment.BottomStart).offset(x = 22.dp, y = (-26 + bob).dp).size(104.dp).rotate(-8f),
            corner = 28.dp, artPadding = 14.dp,
        )
        ItemTile(
            ClothingCategory.BEANIE, Color(0xFFE8524F),
            Modifier.align(Alignment.BottomCenter).offset(y = (-58 - bob).dp).size(92.dp).rotate(4f),
            corner = 26.dp, artPadding = 12.dp,
        )
        ItemTile(
            ClothingCategory.RAIN_BOOTS, Color(0xFFFF7A45),
            Modifier.align(Alignment.BottomEnd).offset(x = (-22).dp, y = (-22 + bob).dp).size(104.dp).rotate(7f),
            corner = 28.dp, artPadding = 14.dp,
        )
    }
    Spacer(Modifier.height(26.dp))
    Text("Утро без вопроса «что надеть»", style = MaterialTheme.typography.headlineLarge, color = c.ink)
    Spacer(Modifier.height(8.dp))
    Text(
        "WeatherKid смотрит на погоду по маршруту и собирает комплект из вещей вашего ребёнка.",
        style = MaterialTheme.typography.bodyLarge,
        color = c.inkSoft,
    )
    Spacer(Modifier.height(18.dp))
    Bullet(Icons.Rounded.Checkroom, c.frost, c.frostSoft, "Из реального шкафа", "«Синяя мембранная куртка», а не «что-нибудь тёплое»")
    Bullet(Icons.Rounded.Lightbulb, c.sun, c.sunSoft, "С объяснением", "Почему каждая вещь: ветер, осадки, температура вечером")
    Bullet(Icons.AutoMirrored.Rounded.TrendingUp, c.mint, c.mintSoft, "Учится на оценках", "Отметили «было холодно» — завтра оденем теплее")
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun Bullet(icon: ImageVector, tint: Color, bg: Color, title: String, text: String) {
    Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, tint, bg, 44.dp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Wk.colors.ink)
            Text(text, style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft)
        }
    }
}
