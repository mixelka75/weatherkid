package com.weatherkid.app.ui.wardrobe

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.weatherkid.app.data.device.PhotoStorage
import com.weatherkid.app.domain.model.AppSettings
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.Layer
import com.weatherkid.app.domain.model.Season
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.domain.repository.WardrobeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class LayerFilter(val title: String, val layers: Set<Layer>?) {
    ALL("Все", null),
    BASE("Базовый", setOf(Layer.BASE)),
    MID("Средний", setOf(Layer.MID)),
    OUTER("Верхний", setOf(Layer.OUTER)),
    BOTTOM("Низ", setOf(Layer.BOTTOM)),
    FEET("Обувь", setOf(Layer.FEET)),
    ACCESSORIES("Аксессуары", setOf(Layer.HEAD, Layer.HANDS, Layer.NECK)),
}

data class WardrobeUiState(
    val loaded: Boolean = false,
    val child: ChildProfile? = null,
    val items: List<ClothingItem> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val layer: LayerFilter = LayerFilter.ALL,
    val status: ItemStatus? = null,
    val selection: Set<Long> = emptySet(),
) {
    val visible get() = items.filter { (layer.layers == null || it.layer in layer.layers) && (status == null || it.status == status) }
    val atLimit get() = items.size >= settings.maxItems
}

private fun activeChildFlow(settings: SettingsRepository, children: ChildRepository) =
    combine(settings.settings, children.observeChildren()) { s, list -> list.firstOrNull { it.id == s.activeChildId } ?: list.firstOrNull() }
        .distinctUntilChanged()

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WardrobeViewModel @Inject constructor(
    settings: SettingsRepository,
    children: ChildRepository,
    private val wardrobe: WardrobeRepository,
) : ViewModel() {
    private val filters = MutableStateFlow(Triple(LayerFilter.ALL, null as ItemStatus?, emptySet<Long>()))
    private val child = activeChildFlow(settings, children)
    private val items = child.flatMapLatest { c -> if (c == null) flowOf(emptyList()) else wardrobe.observeItems(c.id) }

    val state: StateFlow<WardrobeUiState> = combine(child, items, settings.settings, filters) { c, list, s, f ->
        WardrobeUiState(true, c, list, s, f.first, f.second, f.third.filter { id -> list.any { it.id == id } }.toSet())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WardrobeUiState())

    fun setLayer(f: LayerFilter) = filters.update { it.copy(first = f) }
    fun setStatus(s: ItemStatus?) = filters.update { it.copy(second = if (it.second == s) null else s) }
    fun toggleSelect(id: Long) = filters.update { it.copy(third = if (id in it.third) it.third - id else it.third + id) }
    fun clearSelection() = filters.update { it.copy(third = emptySet()) }

    /** Пакетная смена статуса; возвращает функцию отмены для Snackbar. */
    fun applyStatus(status: ItemStatus): () -> Unit {
        val selected = state.value.items.filter { it.id in state.value.selection }
        viewModelScope.launch { wardrobe.setStatus(selected.map { it.id }, status) }
        clearSelection()
        return {
            viewModelScope.launch {
                selected.groupBy { it.status }.forEach { (s, list) -> wardrobe.setStatus(list.map { it.id }, s) }
            }
        }
    }

    fun seed() = viewModelScope.launch { state.value.child?.let { wardrobe.seedSample(it.id) } }
}

data class ItemForm(
    val id: Long = 0,
    val name: String = "",
    val category: ClothingCategory? = null,
    val layer: Layer? = null,
    val color: Long = 0xFF3F6FE8,
    val photoPath: String? = null,
    val minTemp: Int = -5,
    val maxTemp: Int = 10,
    val waterproof: Boolean = false,
    val windproof: Boolean = false,
    val season: Season = Season.DEMI,
    val status: ItemStatus = ItemStatus.AVAILABLE,
    val importing: Boolean = false,
) {
    val canSave get() = category != null && name.isNotBlank()
}

sealed interface SaveResult {
    data object Saved : SaveResult
    data object LimitReached : SaveResult
}

@HiltViewModel
class ItemEditViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val children: ChildRepository,
    private val wardrobe: WardrobeRepository,
    private val photos: PhotoStorage,
) : ViewModel() {
    private val _form = MutableStateFlow(ItemForm())
    val form = _form.asStateFlow()
    private var original: ClothingItem? = null
    private var nameTouched = false
    private var initialized = false

    fun init(id: Long, preset: String?) {
        if (initialized) return
        initialized = true
        viewModelScope.launch {
            if (id != 0L) {
                val item = wardrobe.observeItem(id).first() ?: return@launch
                original = item
                nameTouched = true
                _form.value = ItemForm(
                    id = item.id, name = item.name, category = item.category, layer = item.layer, color = item.color,
                    photoPath = item.photoPath, minTemp = item.minTemp, maxTemp = item.maxTemp, waterproof = item.waterproof,
                    windproof = item.windproof, season = item.season, status = item.status,
                )
            } else {
                preset?.let { runCatching { ClothingCategory.valueOf(it) }.getOrNull() }?.let(::setCategory)
            }
        }
    }

    fun setCategory(c: ClothingCategory) = _form.update {
        it.copy(
            category = c,
            layer = c.layer,
            name = if (nameTouched) it.name else c.placeholder,
            minTemp = c.defaultMin,
            maxTemp = c.defaultMax,
            waterproof = c.defaultWaterproof,
            windproof = c.defaultWindproof,
            season = c.defaultSeason,
            color = if (it.id == 0L && !colorTouched) c.defaultColor else it.color,
        )
    }

    private var colorTouched = false

    fun setName(v: String) { nameTouched = true; _form.update { it.copy(name = v) } }
    fun setLayer(l: Layer) = _form.update { it.copy(layer = l) }
    fun setColor(c: Long) { colorTouched = true; _form.update { it.copy(color = c) } }
    fun setRange(min: Int, max: Int) = _form.update { it.copy(minTemp = min, maxTemp = max) }
    fun setWaterproof(v: Boolean) = _form.update { it.copy(waterproof = v) }
    fun setWindproof(v: Boolean) = _form.update { it.copy(windproof = v) }
    fun setSeason(s: Season) = _form.update { it.copy(season = s) }
    fun setStatus(s: ItemStatus) = _form.update { it.copy(status = s) }

    fun importPhoto(uri: Uri) = viewModelScope.launch {
        _form.update { it.copy(importing = true) }
        val path = photos.importPhoto(uri)
        val previous = _form.value.photoPath
        if (previous != null && previous != original?.photoPath && previous != path) photos.delete(previous)
        _form.update { it.copy(photoPath = path ?: it.photoPath, importing = false) }
    }

    fun removePhoto() {
        val previous = _form.value.photoPath
        if (previous != null && previous != original?.photoPath) photos.delete(previous)
        _form.update { it.copy(photoPath = null) }
    }

    fun cameraTarget() = photos.cameraTarget()

    suspend fun save(): SaveResult {
        val f = _form.value
        val category = f.category ?: return SaveResult.Saved
        val s = settings.current()
        val list = children.children()
        val child = list.firstOrNull { it.id == s.activeChildId } ?: list.firstOrNull() ?: return SaveResult.Saved
        if (f.id == 0L && wardrobe.items(child.id).size >= s.maxItems) return SaveResult.LimitReached
        val base = original
        wardrobe.save(
            ClothingItem(
                id = f.id,
                childId = base?.childId ?: child.id,
                name = f.name.trim(),
                category = category,
                layer = f.layer ?: category.layer,
                color = f.color,
                photoPath = f.photoPath,
                minTemp = minOf(f.minTemp, f.maxTemp),
                maxTemp = maxOf(f.minTemp, f.maxTemp),
                waterproof = f.waterproof,
                windproof = f.windproof,
                season = f.season,
                status = f.status,
            ),
        )
        return SaveResult.Saved
    }
}

@HiltViewModel
class ItemDetailViewModel @Inject constructor(
    private val wardrobe: WardrobeRepository,
) : ViewModel() {
    private val id = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val item: StateFlow<ClothingItem?> = id.flatMapLatest { if (it == null) flowOf(null) else wardrobe.observeItem(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val wearDays: StateFlow<List<LocalDate>> = id.flatMapLatest { if (it == null) flowOf(emptyList()) else wardrobe.observeWearDays(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun init(itemId: Long) { id.value = itemId }

    fun setStatus(status: ItemStatus) = viewModelScope.launch { id.value?.let { wardrobe.setStatus(listOf(it), status) } }

    fun delete(onDone: () -> Unit) = viewModelScope.launch {
        id.value?.let { wardrobe.delete(it) }
        onDone()
    }
}
