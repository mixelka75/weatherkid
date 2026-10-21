package com.weatherkid.app.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.weatherkid.app.MainActivity
import com.weatherkid.app.domain.model.formatTemp
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.domain.repository.WeatherRepository
import com.weatherkid.app.domain.usecase.OutfitPlanner
import com.weatherkid.app.ui.art.drawClothing
import com.weatherkid.app.ui.art.drawWeather
import com.weatherkid.app.domain.model.Layer
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun weather(): WeatherRepository
    fun planner(): OutfitPlanner
    fun children(): ChildRepository
    fun settings(): SettingsRepository
}

private data class WidgetData(
    val temp: String,
    val place: String,
    val verdict: String,
    val weatherArt: Bitmap,
    val items: List<Pair<String, Bitmap>>,
)

/** Виджет 4×2 «Что надеть сегодня»: ответ без запуска приложения. */
class WeatherKidWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = runCatching { load(context) }.getOrNull()
        provideContent { Content(data) }
    }

    private suspend fun load(context: Context): WidgetData? {
        val entry = EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java)
        val s = entry.settings().current()
        if (!s.onboarded) return null
        if (entry.weather().state.value.snapshot == null) entry.weather().refresh(force = false)
        val list = entry.children().children()
        val child = list.firstOrNull { it.id == s.activeChildId } ?: list.firstOrNull() ?: return null
        val (plan, _) = entry.planner().replan(child.id, LocalDate.now()) ?: return null
        val cur = plan.snapshot.current
        val priority = listOf(Layer.OUTER, Layer.MID, Layer.HEAD, Layer.FEET, Layer.BOTTOM, Layer.HANDS, Layer.NECK, Layer.BASE)
        val key = plan.recommendation.slots.sortedBy { priority.indexOf(it.layer) }.take(4)
        return WidgetData(
            temp = formatTemp(cur.temp),
            place = "${plan.snapshot.place} · ${plan.snapshot.fetchedAt.format(DateTimeFormatter.ofPattern("HH:mm"))}",
            verdict = plan.recommendation.verdict,
            weatherArt = render(160) { drawWeather(cur.condition, cur.isDay, 0f, 0f, 0.3f) },
            items = key.map { slot ->
                val color = Color(slot.color)
                slot.title to render(144) {
                    drawRoundRect(color.copy(alpha = 0.16f).compositeOver(Color.White), cornerRadius = CornerRadius(36f))
                    inset(size.width * 0.16f) { drawClothing(slot.category.shape, color) }
                }
            },
        )
    }

    private fun render(px: Int, block: DrawScope.() -> Unit): Bitmap {
        val image = ImageBitmap(px, px)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image), Size(px.toFloat(), px.toFloat()), block)
        return image.asAndroidBitmap()
    }

    @androidx.compose.runtime.Composable
    private fun Content(data: WidgetData?) {
        val ink = ColorProvider(day = Color(0xFF1E1C33), night = Color(0xFFF2F0FA))
        val soft = ColorProvider(day = Color(0xFF68657D), night = Color(0xFFA9A6BE))
        Column(
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(26.dp)
                .background(ColorProvider(day = Color(0xFFF5F2EC), night = Color(0xFF1C1B2F)))
                .clickable(actionStartActivity<MainActivity>())
                .padding(14.dp),
        ) {
            if (data == null) {
                Text("WeatherKid", style = TextStyle(color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                Text("Откройте приложение, чтобы собрать первый комплект", style = TextStyle(color = soft, fontSize = 13.sp))
                return@Column
            }
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(data.weatherArt), contentDescription = null, modifier = GlanceModifier.size(44.dp))
                Spacer(GlanceModifier.width(8.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Text(data.temp, style = TextStyle(color = ink, fontSize = 26.sp, fontWeight = FontWeight.Bold))
                    Text(data.place, style = TextStyle(color = soft, fontSize = 11.sp), maxLines = 1)
                }
            }
            Spacer(GlanceModifier.height(4.dp))
            Text(data.verdict, style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium), maxLines = 2)
            Spacer(GlanceModifier.defaultWeight())
            Row(GlanceModifier.fillMaxWidth()) {
                data.items.forEachIndexed { i, (name, bmp) ->
                    if (i > 0) Spacer(GlanceModifier.width(6.dp))
                    Image(ImageProvider(bmp), contentDescription = name, modifier = GlanceModifier.size(54.dp))
                }
            }
        }
    }
}

class WeatherKidWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherKidWidget()
}
