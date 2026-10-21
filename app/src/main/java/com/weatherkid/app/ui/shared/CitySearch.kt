package com.weatherkid.app.ui.shared

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.weatherkid.app.data.device.LocationProvider
import com.weatherkid.app.domain.model.City
import com.weatherkid.app.domain.repository.WeatherRepository
import com.weatherkid.app.ui.components.PrimaryButton
import com.weatherkid.app.ui.components.WkChip
import com.weatherkid.app.ui.components.WkTextField
import com.weatherkid.app.ui.components.press
import com.weatherkid.app.ui.theme.Wk
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private val PopularCities = listOf(
    City("Москва", "Россия", 55.7558, 37.6173),
    City("Санкт-Петербург", "Россия", 59.9386, 30.3141),
    City("Новосибирск", "Россия", 55.0415, 82.9346),
    City("Екатеринбург", "Россия", 56.8389, 60.6057),
    City("Казань", "Россия", 55.7887, 49.1221),
    City("Нижний Новгород", "Россия", 56.3269, 44.0059),
    City("Краснодар", "Россия", 45.0355, 38.9753),
)

data class CitySearchState(
    val query: String = "",
    val results: List<City> = emptyList(),
    val searching: Boolean = false,
    val locating: Boolean = false,
    val message: String? = null,
)

@OptIn(FlowPreview::class)
@HiltViewModel
class CitySearchViewModel @Inject constructor(
    private val weather: WeatherRepository,
    private val location: LocationProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(CitySearchState())
    val state = _state.asStateFlow()
    private val query = MutableStateFlow("")

    init {
        viewModelScope.launch {
            query.debounce(350).distinctUntilChanged().collect { q ->
                if (q.length < 2) {
                    _state.update { it.copy(results = emptyList(), searching = false) }
                    return@collect
                }
                _state.update { it.copy(searching = true, message = null) }
                val result = runCatching { weather.searchCities(q) }
                _state.update {
                    it.copy(
                        results = result.getOrDefault(emptyList()),
                        searching = false,
                        message = when {
                            result.isFailure -> "Нет сети — попробуйте позже"
                            result.getOrNull().isNullOrEmpty() -> "Ничего не нашли"
                            else -> null
                        },
                    )
                }
            }
        }
    }

    fun onQuery(q: String) {
        _state.update { it.copy(query = q) }
        query.value = q
    }

    fun locate(onFound: (City) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(locating = true, message = null) }
            val city = runCatching { location.currentCity() }.getOrNull()
            _state.update { it.copy(locating = false, message = if (city == null) "Не удалось определить — выберите город вручную" else null) }
            city?.let(onFound)
        }
    }
}

/** Город: геолокация или ручной поиск. Отказ в доступе к геолокации — не проблема. */
@Composable
fun CitySearch(selected: City?, onSelect: (City) -> Unit, modifier: Modifier = Modifier, vm: CitySearchViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) vm.locate(onSelect)
    }
    Column(modifier) {
        PrimaryButton(
            if (state.locating) "Определяем…" else "Определить автоматически",
            onClick = { permission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) },
            icon = Icons.Rounded.MyLocation,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.locating,
        )
        Spacer(Modifier.height(14.dp))
        WkTextField(
            value = state.query,
            onValueChange = vm::onQuery,
            placeholder = "Или найдите город",
            leadingIcon = Icons.Rounded.Search,
            trailing = if (state.searching) ({ CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Wk.colors.inkSoft) }) else null,
        )
        state.message?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft, modifier = Modifier.padding(top = 10.dp, start = 4.dp))
        }
        AnimatedVisibility(selected != null && state.results.isEmpty()) {
            selected?.let { CityRow(it, true) { } }
        }
        if (state.query.isBlank()) {
            Text("Популярные", style = MaterialTheme.typography.labelMedium, color = Wk.colors.inkSoft, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PopularCities.forEach { city ->
                    WkChip(city.name, selected?.name == city.name, onClick = { onSelect(city) })
                }
            }
        }
        state.results.forEach { city ->
            CityRow(city, selected?.latitude == city.latitude && selected.longitude == city.longitude) {
                onSelect(city)
                vm.onQuery("")
            }
        }
    }
}

@Composable
private fun CityRow(city: City, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .press(onClick)
            .background(if (selected) Wk.colors.mintSoft else Wk.colors.card)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.LocationOn, null, tint = if (selected) Wk.colors.mint else Wk.colors.inkSoft, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(city.name, style = MaterialTheme.typography.titleSmall, color = Wk.colors.ink)
            city.region?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft) }
        }
        if (selected) Icon(Icons.Rounded.CheckCircle, null, tint = Wk.colors.mint)
    }
}
