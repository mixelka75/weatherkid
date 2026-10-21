package com.weatherkid.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.weatherkid.app.domain.model.AppSettings
import com.weatherkid.app.domain.model.City
import com.weatherkid.app.domain.model.DemoWeather
import com.weatherkid.app.domain.model.TempFormat
import com.weatherkid.app.domain.model.TempUnit
import com.weatherkid.app.domain.model.ThemeMode
import com.weatherkid.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val store: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = store.data
        .map { it.toSettings() }
        .onEach { TempFormat.unit = it.unit }

    override suspend fun current(): AppSettings = settings.first()

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { prefs ->
            val next = transform(prefs.toSettings())
            prefs[ONBOARDED] = next.onboarded
            val city = next.city
            if (city == null) {
                prefs.remove(CITY_NAME); prefs.remove(CITY_REGION); prefs.remove(CITY_LAT); prefs.remove(CITY_LON)
            } else {
                prefs[CITY_NAME] = city.name
                if (city.region != null) prefs[CITY_REGION] = city.region else prefs.remove(CITY_REGION)
                prefs[CITY_LAT] = city.latitude
                prefs[CITY_LON] = city.longitude
            }
            if (next.activeChildId != null) prefs[ACTIVE_CHILD] = next.activeChildId else prefs.remove(ACTIVE_CHILD)
            prefs[UNIT] = next.unit.name
            prefs[MORNING] = next.morningTime.toSecondOfDay() / 60
            prefs[EVENING] = next.eveningTime.toSecondOfDay() / 60
            prefs[NOTIFY_MORNING] = next.notifyMorning
            prefs[NOTIFY_CHANGE] = next.notifyChange
            prefs[NOTIFY_EVENING] = next.notifyEvening
            prefs[THEME] = next.theme.name
            prefs[DYNAMIC] = next.dynamicColor
            prefs[PREMIUM] = next.premium
            prefs[DEMO] = next.demoWeather.name
        }
    }

    private fun Preferences.toSettings(): AppSettings {
        val name = this[CITY_NAME]
        val lat = this[CITY_LAT]
        val lon = this[CITY_LON]
        return AppSettings(
            loaded = true,
            onboarded = this[ONBOARDED] ?: false,
            city = if (name != null && lat != null && lon != null) City(name, this[CITY_REGION], lat, lon) else null,
            activeChildId = this[ACTIVE_CHILD],
            unit = this[UNIT]?.let { runCatching { TempUnit.valueOf(it) }.getOrNull() } ?: TempUnit.CELSIUS,
            morningTime = (this[MORNING] ?: 7 * 60).let { LocalTime.of(it / 60, it % 60) },
            eveningTime = (this[EVENING] ?: 20 * 60).let { LocalTime.of(it / 60, it % 60) },
            notifyMorning = this[NOTIFY_MORNING] ?: true,
            notifyChange = this[NOTIFY_CHANGE] ?: true,
            notifyEvening = this[NOTIFY_EVENING] ?: true,
            theme = this[THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            dynamicColor = this[DYNAMIC] ?: false,
            premium = this[PREMIUM] ?: false,
            demoWeather = this[DEMO]?.let { runCatching { DemoWeather.valueOf(it) }.getOrNull() } ?: DemoWeather.OFF,
        )
    }

    private companion object {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val CITY_NAME = stringPreferencesKey("city_name")
        val CITY_REGION = stringPreferencesKey("city_region")
        val CITY_LAT = doublePreferencesKey("city_lat")
        val CITY_LON = doublePreferencesKey("city_lon")
        val ACTIVE_CHILD = longPreferencesKey("active_child")
        val UNIT = stringPreferencesKey("unit")
        val MORNING = intPreferencesKey("morning_minutes")
        val EVENING = intPreferencesKey("evening_minutes")
        val NOTIFY_MORNING = booleanPreferencesKey("notify_morning")
        val NOTIFY_CHANGE = booleanPreferencesKey("notify_change")
        val NOTIFY_EVENING = booleanPreferencesKey("notify_evening")
        val THEME = stringPreferencesKey("theme")
        val DYNAMIC = booleanPreferencesKey("dynamic_color")
        val PREMIUM = booleanPreferencesKey("premium")
        val DEMO = stringPreferencesKey("demo_weather")
    }
}
