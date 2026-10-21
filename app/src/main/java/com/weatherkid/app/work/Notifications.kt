package com.weatherkid.app.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.weatherkid.app.MainActivity
import com.weatherkid.app.R
import com.weatherkid.app.domain.model.Layer
import com.weatherkid.app.domain.model.OutfitChange
import com.weatherkid.app.domain.model.formatTemp
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.domain.usecase.OutfitPlanner
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Три канала уведомлений (раздел 3.5): каждый отключается отдельно. */
@Singleton
class Notifications @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val children: ChildRepository,
    private val planner: OutfitPlanner,
) {

    fun morning(plan: OutfitPlanner.Plan, changedOvernight: Boolean) {
        val rec = plan.recommendation
        val a = rec.assessment
        val title = if (changedOvernight) "Комплект изменился за ночь" else "Комплект на сегодня готов: ${formatTemp(a.worst.effective)}" +
            if (a.maxWind >= 7) ", ветер" else ""
        val text = rec.verdict + " · " + rec.slots.joinToString(", ") { it.title.lowercase() }
        show(CH_MORNING, ID_MORNING, title, text, "outfit")
    }

    fun forecastChange(plan: OutfitPlanner.Plan, changes: List<OutfitChange>) {
        val first = changes.first()
        val title = first.reason.substringBefore(" — ").substringAfter("Добавлено: ").substringAfter("Можно не надевать: ")
        val text = changes.joinToString(" ") { change ->
            when {
                change.fromTitle != null && change.toTitle != null -> "Замените «${change.fromTitle}» на «${change.toTitle}»."
                change.toTitle != null -> "Добавьте: ${change.toTitle}."
                else -> "Можно не надевать: ${change.fromTitle}."
            }
        } + " Остальное оставьте как есть."
        show(CH_CHANGE, ID_CHANGE, "${plan.child.name}: $title", text, "outfit")
    }

    fun evening(plan: OutfitPlanner.Plan) {
        val a = plan.recommendation.assessment
        show(
            CH_EVENING,
            ID_EVENING,
            "Завтра ${formatTemp(a.worst.effective)} — подготовьте комплект",
            plan.recommendation.verdict + ". Проверьте, всё ли на месте.",
            "tomorrow",
            action = "Как было сегодня?" to "feedback",
        )
    }

    /** Пример уведомления по реальным данным — для демонстрации каналов. */
    suspend fun sendTest(kind: String) {
        val s = settings.current()
        val list = children.children()
        val child = list.firstOrNull { it.id == s.activeChildId } ?: list.firstOrNull() ?: return
        val today = LocalDate.now()
        when (kind) {
            "morning" -> planner.replan(child.id, today)?.let { morning(it.first, changedOvernight = false) }
            "evening" -> planner.replan(child.id, today.plusDays(1))?.let { evening(it.first) }
            else -> planner.replan(child.id, today)?.let { (plan, changes) ->
                // Пример: «похолодало» — ищем в гардеробе вещь теплее той, что сейчас в комплекте.
                val slots = plan.recommendation.slots.filter { it.item != null && (it.layer == Layer.MID || it.layer == Layer.OUTER) }
                val swap = slots.firstNotNullOfOrNull { slot ->
                    planner.alternatives(plan, slot).map { it.first }
                        .filter { it.isAvailable && it.minTemp < slot.item!!.minTemp }
                        .minByOrNull { it.minTemp }
                        ?.let { slot to it }
                }
                val example = changes.ifEmpty {
                    if (swap != null) listOf(OutfitChange(swap.first.layer, swap.first.title, swap.second.name, "К вечеру похолодает на 6°"))
                    else listOf(OutfitChange(Layer.MID, null, "тёплую кофту", "К вечеру похолодает на 6°"))
                }
                forecastChange(plan, example)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun show(channel: String, id: Int, title: String, text: String, destination: String, action: Pair<String, String>? = null) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_weatherkid)
            .setColor(0xFFFF6A3D.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(intent(destination, id))
            .setAutoCancel(true)
            .setPriority(if (channel == CH_CHANGE) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
        action?.let { (label, dest) -> builder.addAction(0, label, intent(dest, id + 100)) }
        NotificationManagerCompat.from(context).notify(id, builder.build())
    }

    private fun intent(destination: String, request: Int): PendingIntent {
        val i = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_DESTINATION, destination)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, request, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val CH_MORNING = "morning_outfit"
        const val CH_CHANGE = "forecast_change"
        const val CH_EVENING = "evening_prep"
        const val EXTRA_DESTINATION = "wk_destination"
        private const val ID_MORNING = 1
        private const val ID_CHANGE = 2
        private const val ID_EVENING = 3

        fun createChannels(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannels(
                listOf(
                    NotificationChannel(CH_MORNING, "Утренний комплект", NotificationManager.IMPORTANCE_DEFAULT).apply {
                        description = "Что надеть сегодня — в выбранное время утром"
                    },
                    NotificationChannel(CH_CHANGE, "Смена прогноза", NotificationManager.IMPORTANCE_HIGH).apply {
                        description = "Только при заметных изменениях погоды — с конкретной заменой вещи"
                    },
                    NotificationChannel(CH_EVENING, "Вечерняя подготовка", NotificationManager.IMPORTANCE_DEFAULT).apply {
                        description = "Комплект на завтра и вопрос «как было сегодня?»"
                    },
                ),
            )
        }
    }
}
