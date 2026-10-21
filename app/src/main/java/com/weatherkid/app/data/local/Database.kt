package com.weatherkid.app.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "children")
data class ChildEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val age: Int,
    val gender: String?,
    val thermo: String,
    val mobility: String,
    val destination: String,
    val avatarColor: Long,
    val leaveMinutes: Int,
    val returnMinutes: Int,
    val learningResetEpochDay: Long?,
    val createdAt: Long,
)

@Entity(
    tableName = "items",
    foreignKeys = [ForeignKey(ChildEntity::class, ["id"], ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val name: String,
    val category: String,
    val layer: String,
    val color: Long,
    val photoPath: String?,
    val minTemp: Int,
    val maxTemp: Int,
    val waterproof: Boolean,
    val windproof: Boolean,
    val season: String,
    val status: String,
    val createdAt: Long,
)

data class ItemWithStats(
    @Embedded val item: ItemEntity,
    val wornCount: Int,
    val lastWornDay: Long?,
)

@Entity(
    tableName = "wear_log",
    primaryKeys = ["itemId", "epochDay"],
    foreignKeys = [ForeignKey(ItemEntity::class, ["id"], ["itemId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class WearEntity(val itemId: Long, val childId: Long, val epochDay: Long)

@Entity(
    tableName = "outfits",
    primaryKeys = ["childId", "epochDay"],
    foreignKeys = [ForeignKey(ChildEntity::class, ["id"], ["childId"], onDelete = ForeignKey.CASCADE)],
)
data class OutfitEntity(
    val childId: Long,
    val epochDay: Long,
    val slotsJson: String,
    val state: String,
    val dressTemp: Double,
    val precip: Boolean,
    val updatedAt: Long,
)

@Entity(
    tableName = "feedback",
    foreignKeys = [ForeignKey(ChildEntity::class, ["id"], ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["childId", "epochDay"], unique = true)],
)
data class FeedbackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val epochDay: Long,
    val rating: String,
    val tags: String,
    val effectiveTemp: Double,
    val wind: Double,
    val createdAt: Long,
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val key: String,
    val place: String,
    val json: String,
    val fetchedAt: Long,
)

@Dao
interface ChildDao {
    @Query("SELECT * FROM children ORDER BY createdAt")
    fun observeAll(): Flow<List<ChildEntity>>

    @Query("SELECT * FROM children ORDER BY createdAt")
    suspend fun all(): List<ChildEntity>

    @Query("SELECT * FROM children WHERE id = :id")
    fun observe(id: Long): Flow<ChildEntity?>

    @Upsert
    suspend fun upsert(child: ChildEntity): Long

    @Query("DELETE FROM children WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ItemDao {
    @Query(
        """
        SELECT items.*,
            (SELECT COUNT(*) FROM wear_log w WHERE w.itemId = items.id) AS wornCount,
            (SELECT MAX(epochDay) FROM wear_log w WHERE w.itemId = items.id) AS lastWornDay
        FROM items WHERE childId = :childId ORDER BY createdAt DESC
        """,
    )
    fun observeForChild(childId: Long): Flow<List<ItemWithStats>>

    @Query(
        """
        SELECT items.*,
            (SELECT COUNT(*) FROM wear_log w WHERE w.itemId = items.id) AS wornCount,
            (SELECT MAX(epochDay) FROM wear_log w WHERE w.itemId = items.id) AS lastWornDay
        FROM items WHERE childId = :childId ORDER BY createdAt DESC
        """,
    )
    suspend fun forChild(childId: Long): List<ItemWithStats>

    @Query(
        """
        SELECT items.*,
            (SELECT COUNT(*) FROM wear_log w WHERE w.itemId = items.id) AS wornCount,
            (SELECT MAX(epochDay) FROM wear_log w WHERE w.itemId = items.id) AS lastWornDay
        FROM items WHERE id = :id
        """,
    )
    fun observe(id: Long): Flow<ItemWithStats?>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun get(id: Long): ItemEntity?

    @Upsert
    suspend fun upsert(item: ItemEntity): Long

    @Insert
    suspend fun insertAll(items: List<ItemEntity>)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE items SET status = :status WHERE id IN (:ids)")
    suspend fun setStatus(ids: List<Long>, status: String)
}

@Dao
interface WearDao {
    @Query("SELECT epochDay FROM wear_log WHERE itemId = :itemId ORDER BY epochDay DESC")
    fun observeDays(itemId: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entries: List<WearEntity>)
}

@Dao
interface OutfitDao {
    @Query("SELECT * FROM outfits WHERE childId = :childId AND epochDay = :epochDay")
    fun observe(childId: Long, epochDay: Long): Flow<OutfitEntity?>

    @Query("SELECT * FROM outfits WHERE childId = :childId AND epochDay = :epochDay")
    suspend fun get(childId: Long, epochDay: Long): OutfitEntity?

    @Upsert
    suspend fun upsert(outfit: OutfitEntity)

    @Query("UPDATE outfits SET state = :state, updatedAt = :now WHERE childId = :childId AND epochDay = :epochDay")
    suspend fun setState(childId: Long, epochDay: Long, state: String, now: Long)
}

@Dao
interface FeedbackDao {
    @Query("SELECT * FROM feedback WHERE childId = :childId ORDER BY epochDay DESC")
    fun observe(childId: Long): Flow<List<FeedbackEntity>>

    @Query("SELECT * FROM feedback WHERE childId = :childId ORDER BY epochDay DESC")
    suspend fun all(childId: Long): List<FeedbackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(feedback: FeedbackEntity)
}

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE `key` = :key")
    suspend fun get(key: String): WeatherCacheEntity?

    @Upsert
    suspend fun upsert(entity: WeatherCacheEntity)
}

@Database(
    entities = [ChildEntity::class, ItemEntity::class, WearEntity::class, OutfitEntity::class, FeedbackEntity::class, WeatherCacheEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun children(): ChildDao
    abstract fun items(): ItemDao
    abstract fun wear(): WearDao
    abstract fun outfits(): OutfitDao
    abstract fun feedback(): FeedbackDao
    abstract fun weatherCache(): WeatherCacheDao
}
