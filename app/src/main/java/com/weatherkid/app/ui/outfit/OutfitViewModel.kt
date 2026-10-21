package com.weatherkid.app.ui.outfit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.Layer
import com.weatherkid.app.domain.model.OutfitSlot
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.domain.repository.WardrobeRepository
import com.weatherkid.app.domain.usecase.OutfitPlanner
import com.weatherkid.app.ui.navigation.OutfitRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OutfitViewModel @Inject constructor(
    savedState: SavedStateHandle,
    settings: SettingsRepository,
    children: ChildRepository,
    private val planner: OutfitPlanner,
    private val wardrobe: WardrobeRepository,
) : ViewModel() {

    val date: LocalDate = LocalDate.ofEpochDay(savedState.toRoute<OutfitRoute>().epochDay)

    val plan: StateFlow<OutfitPlanner.Plan?> = combine(settings.settings, children.observeChildren()) { s, list ->
        (list.firstOrNull { it.id == s.activeChildId } ?: list.firstOrNull())?.id
    }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(null) else planner.observe(id, date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _checked = MutableStateFlow<Set<Layer>>(emptySet())
    val checked = _checked.asStateFlow()

    fun toggle(layer: Layer) {
        _checked.value = if (layer in _checked.value) _checked.value - layer else _checked.value + layer
    }

    fun alternatives(slot: OutfitSlot) = plan.value?.let { planner.alternatives(it, slot) }.orEmpty()

    fun choose(slot: OutfitSlot, item: ClothingItem) = viewModelScope.launch {
        val p = plan.value ?: return@launch
        planner.chooseManually(p.child.id, date, slot, item)
    }

    fun setStatus(item: ClothingItem, status: ItemStatus) = viewModelScope.launch {
        wardrobe.setStatus(listOf(item.id), status)
    }

    fun markWorn() = viewModelScope.launch {
        plan.value?.let { planner.markWorn(it) }
    }
}
