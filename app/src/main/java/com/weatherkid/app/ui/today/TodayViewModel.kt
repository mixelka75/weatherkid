package com.weatherkid.app.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.weatherkid.app.domain.engine.WeatherAssessor
import com.weatherkid.app.domain.model.AppSettings
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.Feedback
import com.weatherkid.app.domain.model.FeedbackTag
import com.weatherkid.app.domain.model.Rating
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.FeedbackRepository
import com.weatherkid.app.domain.repository.OutfitRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.domain.repository.WardrobeRepository
import com.weatherkid.app.domain.repository.WeatherRepository
import com.weatherkid.app.domain.repository.WeatherState
import com.weatherkid.app.domain.usecase.OutfitPlanner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class FeedbackTarget(
    val date: LocalDate,
    val title: String,
    val outfit: List<Pair<ClothingCategory, Long>>,
    val existing: Feedback?,
)

data class TodayUiState(
    val loading: Boolean = true,
    val settings: AppSettings = AppSettings(),
    val children: List<ChildProfile> = emptyList(),
    val weather: WeatherState = WeatherState(loading = true),
    val plan: OutfitPlanner.Plan? = null,
    val feedbackTarget: FeedbackTarget? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    childRepo: ChildRepository,
    private val weatherRepo: WeatherRepository,
    private val planner: OutfitPlanner,
    private val feedbackRepo: FeedbackRepository,
    private val outfitRepo: OutfitRepository,
    private val wardrobe: WardrobeRepository,
    private val assessor: WeatherAssessor,
) : ViewModel() {

    private val activeChild = combine(settingsRepo.settings, childRepo.observeChildren()) { s, children ->
        children.firstOrNull { it.id == s.activeChildId } ?: children.firstOrNull()
    }.map { it?.id }.distinctUntilChanged()

    private val plan = activeChild.flatMapLatest { id ->
        if (id == null) flowOf(null) else planner.observe(id, LocalDate.now())
    }

    val state: StateFlow<TodayUiState> = combine(
        settingsRepo.settings,
        childRepo.observeChildren(),
        weatherRepo.state,
        plan,
    ) { settings, children, weather, plan ->
        TodayUiState(
            loading = plan == null && (weather.loading || weather.snapshot != null),
            settings = settings,
            children = children,
            weather = weather,
            plan = plan,
            feedbackTarget = plan?.let { feedbackTarget(it) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    /** Вечером спрашиваем про сегодня, утром — про вчера, если оценки ещё нет. */
    private suspend fun feedbackTarget(plan: OutfitPlanner.Plan): FeedbackTarget? {
        val today = LocalDate.now()
        val byDate = plan.feedback.associateBy { it.date }
        val evening = LocalTime.now().hour >= 15
        val date = when {
            evening -> today
            byDate[today.minusDays(1)] == null -> today.minusDays(1)
            else -> today
        }
        val existing = byDate[date]
        val itemsById = plan.items.associateBy { it.id }
        val outfit = if (date == today) {
            plan.recommendation.slots.map { it.category to it.color }
        } else {
            outfitRepo.get(plan.child.id, date)?.slots?.map { s ->
                val item = s.itemId?.let(itemsById::get)
                (item?.category ?: s.category) to (item?.color ?: s.category.defaultColor)
            }.orEmpty()
        }
        return FeedbackTarget(date, if (date == today) "Как было сегодня?" else "Как было вчера?", outfit, existing)
    }

    fun refresh() = viewModelScope.launch { weatherRepo.refresh(force = true) }

    fun selectChild(id: Long) = viewModelScope.launch { settingsRepo.update { it.copy(activeChildId = id) } }

    fun saveFeedback(date: LocalDate, rating: Rating, tags: Set<FeedbackTag>) = viewModelScope.launch {
        val plan = state.value.plan ?: return@launch
        val snapshot = plan.snapshot
        val assessment = runCatching { assessor.assess(snapshot, date, plan.child) }.getOrNull()
        feedbackRepo.save(
            Feedback(
                id = 0,
                childId = plan.child.id,
                date = date,
                rating = rating,
                tags = tags,
                effectiveTemp = assessment?.worst?.effective ?: plan.recommendation.assessment.worst.effective,
                wind = assessment?.maxWind ?: plan.recommendation.assessment.maxWind,
            ),
        )
    }

    fun returnItem(id: Long) = viewModelScope.launch {
        wardrobe.setStatus(listOf(id), com.weatherkid.app.domain.model.ItemStatus.AVAILABLE)
    }

    fun seedWardrobe() = viewModelScope.launch {
        val id = state.value.plan?.child?.id ?: return@launch
        wardrobe.seedSample(id)
    }
}
