package com.weatherkid.app.ui.wardrobe

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.Layer
import com.weatherkid.app.domain.model.Season
import com.weatherkid.app.domain.model.formatSigned
import com.weatherkid.app.domain.model.TempFormat
import com.weatherkid.app.ui.art.ClothingArt
import com.weatherkid.app.ui.components.ItemTile
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.SegmentedControl
import com.weatherkid.app.ui.components.StatusBarIcons
import com.weatherkid.app.ui.components.TopBar
import com.weatherkid.app.ui.components.WkChip
import com.weatherkid.app.ui.components.WkTextField
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.components.tileColor
import com.weatherkid.app.ui.theme.Wk
import com.weatherkid.app.ui.theme.tempColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

val ItemColors = listOf(
    0xFF3F6FE8, 0xFF6C8CFF, 0xFF36B3C9, 0xFF2F9E8F, 0xFF3DAA6B, 0xFF9BC53D, 0xFFF2C14E,
    0xFFFF9F43, 0xFFE8524F, 0xFFE86FA0, 0xFF9B7BEA, 0xFF8A5A44, 0xFF7C8496, 0xFF2B2D42,
)

private val suggestions = mapOf(
    ClothingCategory.JACKET to listOf("Мембранная куртка", "Демисезонная куртка", "Куртка-парка"),
    ClothingCategory.PUFFER to listOf("Пуховик", "Зимняя куртка"),
    ClothingCategory.OVERALL to listOf("Зимний комбинезон", "Утеплённый комбинезон"),
    ClothingCategory.FLEECE to listOf("Флиска", "Флисовая кофта на молнии"),
    ClothingCategory.SWEATER to listOf("Шерстяная кофта", "Свитер", "Худи"),
    ClothingCategory.THERMAL to listOf("Термобельё", "Термокофта"),
    ClothingCategory.PANTS to listOf("Джинсы", "Штаны на флисе", "Спортивные штаны"),
    ClothingCategory.SNOW_PANTS to listOf("Утеплённые штаны", "Полукомбинезон"),
    ClothingCategory.RAIN_BOOTS to listOf("Резиновые сапоги", "Сапоги-непромокайки"),
    ClothingCategory.WINTER_BOOTS to listOf("Зимние ботинки", "Дутики", "Валенки"),
    ClothingCategory.BEANIE to listOf("Шапка с помпоном", "Тонкая шапка", "Шлем-балаклава"),
    ClothingCategory.MITTENS to listOf("Варежки", "Непромокаемые варежки", "Перчатки"),
    ClothingCategory.SCARF to listOf("Снуд", "Шарф"),
)

@Composable
fun ItemEditScreen(
    id: Long,
    presetCategory: String?,
    onDone: () -> Unit,
    onPremium: () -> Unit,
    vm: ItemEditViewModel = hiltViewModel(),
) {
    LaunchedEffect(id, presetCategory) { vm.init(id, presetCategory) }
    val form by vm.form.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = Wk.colors
    StatusBarIcons(dark = !c.isDark)

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(vm::importPhoto) }
    val cameraUri = remember {
        FileProvider.getUriForFile(context, "${context.packageName}.files", vm.cameraTarget())
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) vm.importPhoto(cameraUri) }

    Column(Modifier.fillMaxSize().background(c.paper).imePadding()) {
        TopBar(if (id == 0L) "Новая вещь" else "Редактирование", onBack = onDone)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // Превью вещи: обновляется сразу при выборе категории, цвета и фото.
            val category = form.category ?: ClothingCategory.JACKET
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(tileColor(Color(form.color))),
                contentAlignment = Alignment.Center,
            ) {
                if (form.photoPath != null || form.category != null) {
                    ItemTile(category, Color(form.color), Modifier.fillMaxSize(), photoPath = form.photoPath, corner = 30.dp, artPadding = 36.dp)
                } else {
                    ClothingArt(category.shape, c.inkFaint.copy(alpha = 0.5f), Modifier.size(130.dp))
                }
                if (form.importing) CircularProgressIndicator(color = c.ink)
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PhotoButton(Icons.Rounded.PhotoCamera, "Снять") { camera.launch(cameraUri) }
                    PhotoButton(Icons.Rounded.PhotoLibrary, "Галерея") {
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    if (form.photoPath != null) PhotoButton(Icons.Rounded.Delete, "Убрать", onClick = vm::removePhoto)
                }
            }
            Text(
                "Фото необязательно — без него покажем иллюстрацию в цвете вещи",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkSoft,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )

            FieldLabel("Что это")
            var layerTab by rememberSaveable { mutableStateOf(Layer.OUTER) }
            LaunchedEffect(form.category) { form.category?.let { layerTab = it.layer } }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Layer.entries.sortedBy { it.dressOrder }.forEach { layer ->
                    WkChip(layerChip(layer), layerTab == layer, onClick = { layerTab = layer })
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ClothingCategory.forLayer(layerTab).forEach { cat ->
                    CategoryCard(cat, form.category == cat, Color(if (form.category == cat) form.color else cat.defaultColor)) { vm.setCategory(cat) }
                }
            }

            FieldLabel("Название")
            WkTextField(form.name, vm::setName, placeholder = "Например, синяя мембранная куртка")
            form.category?.let { cat ->
                val options = suggestions[cat].orEmpty().filter { it != form.name }
                if (options.isNotEmpty()) {
                    Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        options.forEach { s -> WkChip(s, false, onClick = { vm.setName(s) }) }
                    }
                }
            }

            FieldLabel("Цвет")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ItemColors.forEach { col ->
                    val selected = form.color == col
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .press({ vm.setColor(col) })
                            .border(BorderStroke(if (selected) 3.dp else 0.dp, if (selected) c.ink else Color.Transparent), CircleShape)
                            .padding(if (selected) 5.dp else 0.dp)
                            .clip(CircleShape)
                            .background(Color(col)),
                    )
                }
            }

            FieldLabel("Для какой погоды", trailing = "${formatSigned(form.minTemp)}…${formatSigned(form.maxTemp)} ${TempFormat.unit.symbol}")
            TempRange(form.minTemp, form.maxTemp, onChange = vm::setRange)

            FieldLabel("Защита")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProtectionTile(Icons.Rounded.Umbrella, "Непромокаемая", "дождь, лужи, мокрый снег", form.waterproof, vm::setWaterproof, Modifier.weight(1f))
                ProtectionTile(Icons.Rounded.Air, "Ветрозащита", "не продувает", form.windproof, vm::setWindproof, Modifier.weight(1f))
            }

            FieldLabel("Сезон")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Season.entries.forEach { s -> WkChip(s.title, form.season == s, onClick = { vm.setSeason(s) }) }
            }

            FieldLabel("Где сейчас")
            SegmentedControl(
                options = ItemStatus.entries.map { it.short.replaceFirstChar { ch -> ch.uppercase() } },
                selected = ItemStatus.entries.indexOf(form.status),
                onSelect = { vm.setStatus(ItemStatus.entries[it]) },
            )
            Spacer(Modifier.height(24.dp))
        }
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (!form.canSave) {
                Text(
                    "Обязательны только категория и название — остальное можно уточнить позже",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkSoft,
                    modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
                )
            }
            PrimaryButton(
                "Сохранить",
                onClick = {
                    scope.launch {
                        when (vm.save()) {
                            SaveResult.Saved -> onDone()
                            SaveResult.LimitReached -> onPremium()
                        }
                    }
                },
                enabled = form.canSave,
                icon = Icons.Rounded.Check,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun layerChip(layer: Layer) = when (layer) {
    Layer.BASE -> "Базовый слой"
    Layer.MID -> "Средний слой"
    Layer.BOTTOM -> "Низ"
    Layer.FEET -> "Обувь"
    Layer.OUTER -> "Верхняя одежда"
    Layer.NECK -> "Шея"
    Layer.HEAD -> "Голова"
    Layer.HANDS -> "Руки"
}

@Composable
private fun FieldLabel(text: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 10.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.Bottom) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = Wk.colors.ink, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.titleSmall, color = Wk.colors.frost)
    }
}

@Composable
private fun PhotoButton(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .press(onClick)
            .background(Wk.colors.card.copy(alpha = 0.95f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Wk.colors.ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = Wk.colors.ink)
    }
}

@Composable
private fun CategoryCard(cat: ClothingCategory, selected: Boolean, color: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) tileColor(color) else Wk.colors.card, label = "cat")
    Column(
        Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(20.dp))
            .press(onClick)
            .background(bg)
            .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Wk.colors.hairline), RoundedCornerShape(20.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ClothingArt(cat.shape, color, Modifier.size(44.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            cat.title,
            style = MaterialTheme.typography.labelSmall,
            color = Wk.colors.ink,
            maxLines = 2,
            minLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/** Диапазон температур поверх шкалы «мороз → жара». */
@Composable
private fun TempRange(min: Int, max: Int, onChange: (Int, Int) -> Unit) {
    val c = Wk.colors
    val from = -30f
    val to = 35f
    Column {
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(14.dp)) {
                val stops = (0..6).map { i -> tempColor(from + (to - from) * i / 6.0) }
                drawRoundRect(Brush.horizontalGradient(stops), cornerRadius = CornerRadius(size.height / 2))
                val l = (min - from) / (to - from) * size.width
                val r = (max - from) / (to - from) * size.width
                val veil = c.paper.copy(alpha = 0.78f)
                drawRoundRect(veil, size = androidx.compose.ui.geometry.Size(l, size.height), cornerRadius = CornerRadius(size.height / 2))
                drawRoundRect(
                    veil,
                    topLeft = androidx.compose.ui.geometry.Offset(r, 0f),
                    size = androidx.compose.ui.geometry.Size(size.width - r, size.height),
                    cornerRadius = CornerRadius(size.height / 2),
                )
            }
            RangeSlider(
                value = min.toFloat()..max.toFloat(),
                onValueChange = { onChange(it.start.roundToInt(), it.endInclusive.roundToInt()) },
                valueRange = from..to,
                colors = SliderDefaults.colors(
                    thumbColor = c.ink,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
            Text("мороз", style = MaterialTheme.typography.labelSmall, color = c.inkSoft, modifier = Modifier.weight(1f))
            Text("межсезонье", style = MaterialTheme.typography.labelSmall, color = c.inkSoft, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text("жара", style = MaterialTheme.typography.labelSmall, color = c.inkSoft, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
    }
}

@Composable
private fun ProtectionTile(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier) {
    val c = Wk.colors
    val bg by animateColorAsState(if (checked) c.frostSoft else c.card, label = "prot")
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .press({ onChange(!checked) })
            .background(bg)
            .border(BorderStroke(if (checked) 2.dp else 1.dp, if (checked) c.frost else c.hairline), RoundedCornerShape(22.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (checked) c.frost else c.inkSoft, modifier = Modifier.size(26.dp))
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(if (checked) c.frost else Color.Transparent)
                    .border(1.5.dp, if (checked) c.frost else c.mutedStrong, CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkSoft)
    }
}
