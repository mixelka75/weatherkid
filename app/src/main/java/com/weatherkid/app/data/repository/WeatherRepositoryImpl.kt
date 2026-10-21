package com.weatherkid.app.data.repository

import com.weatherkid.app.data.local.WeatherCacheDao
import com.weatherkid.app.data.local.WeatherCacheEntity
import com.weatherkid.app.data.remote.ForecastResponse
import com.weatherkid.app.data.remote.OpenMeteoApi
import com.weatherkid.app.data.remote.toSnapshot
import com.weatherkid.app.di.AppScope
import com.weatherkid.app.domain.model.City
import com.weatherkid.app.domain.model.DemoWeather
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.domain.repository.WeatherRepository
import com.weatherkid.app.domain.repository.WeatherState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Прогноз + кэш последнего ответа: без сети показываем последние данные с пометкой времени. */
@Singleton
class WeatherRepositoryImpl @Inject constructor(
    private val api: OpenMeteoApi,
    private val cache: WeatherCacheDao,
    private val settings: SettingsRepository,
    private val json: Json,
    @AppScope scope: CoroutineScope,
) : WeatherRepository {

    private val _state = MutableStateFlow(WeatherState(loading = true))
    override val state: StateFlow<WeatherState> = _state.asStateFlow()
    private val mutex = Mutex()

    init {
        scope.launch {
            settings.settings
                .map { it.city to it.demoWeather }
                .distinctUntilChanged()
                .collect { (city, demo) ->
                    if (city == null && demo == DemoWeather.OFF) {
                        _state.value = WeatherState()
                        return@collect
                    }
                    if (demo == DemoWeather.OFF && city != null) loadCache(city)
                    refresh(force = false)
                }
        }
    }

    override suspend fun refresh(force: Boolean): Boolean = mutex.withLock {
        val s = settings.current()
        val city = s.city
        if (s.demoWeather != DemoWeather.OFF) {
            _state.value = WeatherState(DemoWeatherGenerator.generate(s.demoWeather, city?.name ?: "Москва", LocalDateTime.now()))
            return true
        }
        if (city == null) return false
        val now = LocalDateTime.now()
        val current = _state.value.snapshot
        if (!force && current != null && !current.isDemo && current.place == city.name &&
            Duration.between(current.fetchedAt, now) < FRESH && !_state.value.offline
        ) {
            _state.update { it.copy(loading = false) }
            return true
        }
        _state.update { it.copy(loading = true) }
        return try {
            val response = api.forecast(city.latitude, city.longitude)
            cache.upsert(WeatherCacheEntity(key(city), city.name, json.encodeToString(ForecastResponse.serializer(), response), System.currentTimeMillis()))
            _state.value = WeatherState(response.toSnapshot(city.name, now))
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(loading = false, offline = it.snapshot != null, error = "Нет связи с сервером погоды") }
            false
        }
    }

    override suspend fun searchCities(query: String): List<City> {
        if (query.isBlank()) return emptyList()
        return api.searchCity(query.trim()).results.map {
            City(name = it.name, region = listOfNotNull(it.admin1, it.country).distinct().joinToString(", ").ifBlank { null }, latitude = it.latitude, longitude = it.longitude)
        }
    }

    private suspend fun loadCache(city: City) {
        if (_state.value.snapshot?.place == city.name && _state.value.snapshot?.isDemo == false) return
        val cached = cache.get(key(city)) ?: run {
            _state.value = WeatherState(loading = true)
            return
        }
        val response = runCatching { json.decodeFromString(ForecastResponse.serializer(), cached.json) }.getOrNull() ?: return
        val fetchedAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(cached.fetchedAt), ZoneId.systemDefault())
        _state.value = WeatherState(response.toSnapshot(cached.place, fetchedAt), loading = true)
    }

    private fun key(city: City) = String.format(Locale.US, "%.2f,%.2f", city.latitude, city.longitude)

    private companion object {
        val FRESH: Duration = Duration.ofMinutes(30)
    }
}
