package com.weatherkid.app.work

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.weatherkid.app.di.AppScope
import com.weatherkid.app.domain.model.OutfitState
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.domain.repository.WeatherRepository
import com.weatherkid.app.domain.usecase.OutfitPlanner
import com.weatherkid.app.widget.WeatherKidWidget
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Планировщик фоновых задач: обновление прогноза раз в 3 часа, утро и вечер — по расписанию. */
@Singleton
class WorkScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    @AppScope private val scope: CoroutineScope,
) {
    private val wm get() = WorkManager.getInstance(context)

    fun start() {
        val refresh = PeriodicWorkRequestBuilder<ForecastRefreshWorker>(3, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        wm.enqueueUniquePeriodicWork(REFRESH, ExistingPeriodicWorkPolicy.KEEP, refresh)
        scope.launch { rescheduleDaily() }
    }

    suspend fun rescheduleDaily() {
        val s = settings.current()
        daily(MORNING, MorningWorker::class.java, s.morningTime)
        daily(EVENING, EveningWorker::class.java, s.eveningTime)
    }

    private fun daily(name: String, worker: Class<out CoroutineWorker>, time: LocalTime) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(time)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val request = PeriodicWorkRequest.Builder(worker, 24, TimeUnit.HOURS)
            .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    private companion object {
        const val REFRESH = "forecast-refresh"
        const val MORNING = "morning-outfit"
        const val EVENING = "evening-prep"
    }
}

/** Функция 1: каждые 3 часа сверяем свежий прогноз с уже показанным комплектом. */
@HiltWorker
class ForecastRefreshWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val weather: WeatherRepository,
    private val planner: OutfitPlanner,
    private val children: ChildRepository,
    private val settings: SettingsRepository,
    private val notifications: Notifications,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!weather.refresh(force = true)) return Result.retry()
        val s = settings.current()
        if (s.onboarded) {
            for (child in children.children()) {
                val (plan, changes) = planner.replan(child.id, LocalDate.now()) ?: continue
                if (changes.isNotEmpty() && s.notifyChange) notifications.forecastChange(plan, changes)
            }
        }
        WeatherKidWidget().updateAll(applicationContext)
        return Result.success()
    }
}

/** Утреннее уведомление: молчим, если комплект утверждён вечером и прогноз не изменился. */
@HiltWorker
class MorningWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val weather: WeatherRepository,
    private val planner: OutfitPlanner,
    private val children: ChildRepository,
    private val settings: SettingsRepository,
    private val notifications: Notifications,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val s = settings.current()
        if (!s.onboarded || !s.notifyMorning) return Result.success()
        weather.refresh(force = true)
        val list = children.children()
        val child = list.firstOrNull { it.id == s.activeChildId } ?: list.firstOrNull() ?: return Result.success()
        val (plan, changes) = planner.replan(child.id, LocalDate.now()) ?: return Result.success()
        val approved = plan.recommendation.state == OutfitState.APPROVED
        if (!approved || changes.isNotEmpty()) notifications.morning(plan, changedOvernight = approved && changes.isNotEmpty())
        WeatherKidWidget().updateAll(applicationContext)
        return Result.success()
    }
}

/** Вечерняя подготовка: комплект на завтра по свежему прогнозу. */
@HiltWorker
class EveningWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val weather: WeatherRepository,
    private val planner: OutfitPlanner,
    private val children: ChildRepository,
    private val settings: SettingsRepository,
    private val notifications: Notifications,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val s = settings.current()
        if (!s.onboarded || !s.notifyEvening) return Result.success()
        weather.refresh(force = true)
        val list = children.children()
        val child = list.firstOrNull { it.id == s.activeChildId } ?: list.firstOrNull() ?: return Result.success()
        planner.replan(child.id, LocalDate.now().plusDays(1))?.let { notifications.evening(it.first) }
        return Result.success()
    }
}
