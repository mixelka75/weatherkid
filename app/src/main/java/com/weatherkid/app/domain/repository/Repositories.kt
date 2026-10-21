package com.weatherkid.app.domain.repository

import com.weatherkid.app.domain.model.AppSettings
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.City
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.Feedback
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.OutfitState
import com.weatherkid.app.domain.model.StoredOutfit
import com.weatherkid.app.domain.model.WeatherSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun current(): AppSettings
    suspend fun update(transform: (AppSettings) -> AppSettings)
}

interface ChildRepository {
    fun observeChildren(): Flow<List<ChildProfile>>
    fun observeChild(id: Long): Flow<ChildProfile?>
    suspend fun children(): List<ChildProfile>
    suspend fun save(child: ChildProfile): Long
    suspend fun delete(id: Long)
}

interface WardrobeRepository {
    fun observeItems(childId: Long): Flow<List<ClothingItem>>
    fun observeItem(id: Long): Flow<ClothingItem?>
    suspend fun items(childId: Long): List<ClothingItem>
    suspend fun save(item: ClothingItem): Long
    suspend fun delete(id: Long)
    suspend fun setStatus(ids: Collection<Long>, status: ItemStatus)
    fun observeWearDays(itemId: Long): Flow<List<LocalDate>>
    suspend fun markWorn(childId: Long, itemIds: Collection<Long>, date: LocalDate)
    suspend fun seedSample(childId: Long)
}

interface FeedbackRepository {
    fun observe(childId: Long): Flow<List<Feedback>>
    suspend fun all(childId: Long): List<Feedback>
    suspend fun save(feedback: Feedback)
}

interface OutfitRepository {
    fun observe(childId: Long, date: LocalDate): Flow<StoredOutfit?>
    suspend fun get(childId: Long, date: LocalDate): StoredOutfit?
    suspend fun save(outfit: StoredOutfit)
    suspend fun setState(childId: Long, date: LocalDate, state: OutfitState)
}

data class WeatherState(
    val snapshot: WeatherSnapshot? = null,
    val loading: Boolean = false,
    /** Последнее обновление не удалось — показываем кэш с пометкой. */
    val offline: Boolean = false,
    val error: String? = null,
)

interface WeatherRepository {
    val state: StateFlow<WeatherState>
    suspend fun refresh(force: Boolean = false): Boolean
    suspend fun searchCities(query: String): List<City>
}
