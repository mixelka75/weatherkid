package com.weatherkid.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.weatherkid.app.domain.engine.ComfortProfileCalculator
import com.weatherkid.app.domain.model.AppSettings
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.City
import com.weatherkid.app.domain.model.DemoWeather
import com.weatherkid.app.domain.model.Feedback
import com.weatherkid.app.domain.model.Personalization
import com.weatherkid.app.domain.model.Rating
import com.weatherkid.app.domain.model.TempUnit
import com.weatherkid.app.domain.model.ThemeMode
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.FeedbackRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.domain.repository.WardrobeRepository
import com.weatherkid.app.work.Notifications
import com.weatherkid.app.work.WorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class AccuracyStats(val percent: Int?, val weekly: List<Float>, val count: Int)

data class ProfileUiState(
    val settings: AppSettings = AppSettings(),
    val children: List<Pair<ChildProfile, Personalization>> = emptyList(),
    val stats: AccuracyStats = AccuracyStats(null, emptyList(), 0),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val childRepo: ChildRepository,
    private val feedback: FeedbackRepository,
    private val wardrobe: WardrobeRepository,
    private val comfort: ComfortProfileCalculator,
    private val scheduler: WorkScheduler,
    private val notifications: Notifications,
) : ViewModel() {

    private val children = childRepo.observeChildren().mapLatest { list ->
        list.map { it to comfort.personalize(it, feedback.all(it.id), LocalDate.now()) }
    }

    private val activeFeedback = combine(settings.settings, childRepo.observeChildren()) { s, list ->
        (list.firstOrNull { it.id == s.activeChildId } ?: list.firstOrNull())?.id
    }.flatMapLatest { id -> if (id == null) flowOf(emptyList()) else feedback.observe(id) }

    val state: StateFlow<ProfileUiState> = combine(settings.settings, children, activeFeedback) { s, c, fb ->
        ProfileUiState(s, c, stats(fb))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    /** Точность: доля оценок «комфортно» за 30 дней и по неделям. */
    private fun stats(fb: List<Feedback>): AccuracyStats {
        val today = LocalDate.now()
        val month = fb.filter { ChronoUnit.DAYS.between(it.date, today) in 0..29 }
        val percent = if (month.isEmpty()) null else month.count { it.rating == Rating.OK } * 100 / month.size
        val weekly = (5 downTo 0).map { w ->
            val week = fb.filter { ChronoUnit.DAYS.between(it.date, today) in (w * 7L)..(w * 7L + 6) }
            if (week.isEmpty()) 0f else week.count { it.rating == Rating.OK } / week.size.toFloat()
        }
        return AccuracyStats(percent, weekly, month.size)
    }

    fun setCity(city: City) = update { it.copy(city = city) }
    fun setUnit(unit: TempUnit) = update { it.copy(unit = unit) }
    fun setTheme(theme: ThemeMode) = update { it.copy(theme = theme) }
    fun setDynamic(on: Boolean) = update { it.copy(dynamicColor = on) }
    fun setDemo(demo: DemoWeather) = update { it.copy(demoWeather = demo) }
    fun setPremium(on: Boolean) = update { it.copy(premium = on) }
    fun setActive(id: Long) = update { it.copy(activeChildId = id) }

    fun setMorning(t: LocalTime) = viewModelScope.launch {
        settings.update { it.copy(morningTime = t) }
        scheduler.rescheduleDaily()
    }

    fun setEvening(t: LocalTime) = viewModelScope.launch {
        settings.update { it.copy(eveningTime = t) }
        scheduler.rescheduleDaily()
    }
    fun setChannel(morning: Boolean? = null, change: Boolean? = null, evening: Boolean? = null) = update {
        it.copy(
            notifyMorning = morning ?: it.notifyMorning,
            notifyChange = change ?: it.notifyChange,
            notifyEvening = evening ?: it.notifyEvening,
        )
    }

    fun seedWardrobe() = viewModelScope.launch {
        val s = settings.current()
        val list = childRepo.children()
        (list.firstOrNull { it.id == s.activeChildId } ?: list.firstOrNull())?.let { wardrobe.seedSample(it.id) }
    }

    fun sendTest(kind: String) = viewModelScope.launch { notifications.sendTest(kind) }

    private fun update(block: (AppSettings) -> AppSettings) = viewModelScope.launch { settings.update(block) }
}
