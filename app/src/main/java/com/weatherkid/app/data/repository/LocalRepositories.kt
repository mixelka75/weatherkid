package com.weatherkid.app.data.repository

import androidx.room.withTransaction
import com.weatherkid.app.data.device.PhotoStorage
import com.weatherkid.app.data.local.AppDatabase
import com.weatherkid.app.data.local.ItemEntity
import com.weatherkid.app.data.local.WearEntity
import com.weatherkid.app.data.local.toDomain
import com.weatherkid.app.data.local.toEntity
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.Feedback
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.OutfitState
import com.weatherkid.app.domain.model.StoredOutfit
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.FeedbackRepository
import com.weatherkid.app.domain.repository.OutfitRepository
import com.weatherkid.app.domain.repository.WardrobeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChildRepositoryImpl @Inject constructor(
    private val db: AppDatabase,
    private val photos: PhotoStorage,
) : ChildRepository {
    private val dao = db.children()

    override fun observeChildren() = dao.observeAll().map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeChild(id: Long) = dao.observe(id).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun children() = dao.all().map { it.toDomain() }

    override suspend fun save(child: ChildProfile): Long {
        val createdAt = dao.all().firstOrNull { it.id == child.id }?.createdAt ?: System.currentTimeMillis()
        val id = dao.upsert(child.toEntity(createdAt))
        return if (child.id == 0L) id else child.id
    }

    /** Удаление профиля удаляет все связанные данные без остатка, включая фото вещей. */
    override suspend fun delete(id: Long) {
        db.items().forChild(id).mapNotNull { it.item.photoPath }.forEach(photos::delete)
        dao.delete(id)
    }
}

@Singleton
class WardrobeRepositoryImpl @Inject constructor(
    private val db: AppDatabase,
    private val photos: PhotoStorage,
) : WardrobeRepository {
    private val dao = db.items()

    override fun observeItems(childId: Long): Flow<List<ClothingItem>> =
        dao.observeForChild(childId).map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeItem(id: Long) = dao.observe(id).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun items(childId: Long) = dao.forChild(childId).map { it.toDomain() }

    override suspend fun save(item: ClothingItem): Long {
        val existing = if (item.id != 0L) dao.get(item.id) else null
        if (existing?.photoPath != null && existing.photoPath != item.photoPath) photos.delete(existing.photoPath)
        val id = dao.upsert(item.toEntity(existing?.createdAt ?: System.currentTimeMillis()))
        return if (item.id == 0L) id else item.id
    }

    override suspend fun delete(id: Long) {
        dao.get(id)?.photoPath?.let(photos::delete)
        dao.delete(id)
    }

    override suspend fun setStatus(ids: Collection<Long>, status: ItemStatus) = dao.setStatus(ids.toList(), status.name)

    override fun observeWearDays(itemId: Long) = db.wear().observeDays(itemId).map { days -> days.map(LocalDate::ofEpochDay) }

    override suspend fun markWorn(childId: Long, itemIds: Collection<Long>, date: LocalDate) =
        db.wear().insertAll(itemIds.map { WearEntity(it, childId, date.toEpochDay()) })

    /** Пример гардероба для демонстрации: реальные вещи с историей ношения. */
    override suspend fun seedSample(childId: Long) {
        val now = System.currentTimeMillis()
        val sample = listOf(
            Sample("Термобельё серое", ClothingCategory.THERMAL),
            Sample("Лонгслив в полоску", ClothingCategory.LONGSLEEVE),
            Sample("Футболка с динозавром", ClothingCategory.TSHIRT),
            Sample("Флиска синяя", ClothingCategory.FLEECE, color = 0xFF5B8DEF, status = ItemStatus.LAUNDRY),
            Sample("Флиска зелёная", ClothingCategory.FLEECE, color = 0xFF34B58A),
            Sample("Шерстяная кофта", ClothingCategory.SWEATER, color = 0xFF8E6FE0),
            Sample("Мембранная куртка", ClothingCategory.JACKET, color = 0xFF2F66E0, min = -10, max = 8),
            Sample("Утеплённый комбинезон", ClothingCategory.OVERALL),
            Sample("Жёлтый дождевик", ClothingCategory.RAINCOAT),
            Sample("Утеплённые штаны", ClothingCategory.SNOW_PANTS, min = -15, max = 2),
            Sample("Джинсы на флисе", ClothingCategory.PANTS, min = -2, max = 18),
            Sample("Резиновые сапоги", ClothingCategory.RAIN_BOOTS, min = -5, max = 15, status = ItemStatus.AT_SCHOOL),
            Sample("Зимние ботинки", ClothingCategory.WINTER_BOOTS),
            Sample("Кроссовки", ClothingCategory.SNEAKERS),
            Sample("Шапка с помпоном", ClothingCategory.BEANIE, min = -15, max = 5),
            Sample("Варежки", ClothingCategory.MITTENS, waterproof = false),
            Sample("Снуд", ClothingCategory.SCARF),
            Sample("Панама", ClothingCategory.SUN_HAT),
        )
        db.withTransaction {
            dao.insertAll(
                sample.mapIndexed { i, s ->
                    ItemEntity(
                        childId = childId,
                        name = s.name,
                        category = s.category.name,
                        layer = s.category.layer.name,
                        color = s.color ?: s.category.defaultColor,
                        photoPath = null,
                        minTemp = s.min ?: s.category.defaultMin,
                        maxTemp = s.max ?: s.category.defaultMax,
                        waterproof = s.waterproof ?: s.category.defaultWaterproof,
                        windproof = s.category.defaultWindproof,
                        season = s.category.defaultSeason.name,
                        status = s.status.name,
                        createdAt = now - i * 1000L,
                    )
                },
            )
            // История ношения за последний месяц — чтобы было видно ротацию.
            val today = LocalDate.now().toEpochDay()
            val items = dao.forChild(childId)
            val wear = items.flatMapIndexed { index, it ->
                val step = 2 + index % 4
                (1L..30L).filter { day -> (day + index) % step == 0L }.map { day -> WearEntity(it.item.id, childId, today - day) }
            }
            db.wear().insertAll(wear)
        }
    }

    private data class Sample(
        val name: String,
        val category: ClothingCategory,
        val color: Long? = null,
        val min: Int? = null,
        val max: Int? = null,
        val waterproof: Boolean? = null,
        val status: ItemStatus = ItemStatus.AVAILABLE,
    )
}

@Singleton
class FeedbackRepositoryImpl @Inject constructor(db: AppDatabase) : FeedbackRepository {
    private val dao = db.feedback()

    override fun observe(childId: Long) = dao.observe(childId).map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override suspend fun all(childId: Long) = dao.all(childId).map { it.toDomain() }

    override suspend fun save(feedback: Feedback) {
        val existing = dao.all(feedback.childId).firstOrNull { it.epochDay == feedback.date.toEpochDay() }
        dao.insert(feedback.toEntity().copy(id = existing?.id ?: 0))
    }
}

@Singleton
class OutfitRepositoryImpl @Inject constructor(db: AppDatabase) : OutfitRepository {
    private val dao = db.outfits()

    override fun observe(childId: Long, date: LocalDate) =
        dao.observe(childId, date.toEpochDay()).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun get(childId: Long, date: LocalDate) = dao.get(childId, date.toEpochDay())?.toDomain()

    override suspend fun save(outfit: StoredOutfit) = dao.upsert(outfit.toEntity())

    override suspend fun setState(childId: Long, date: LocalDate, state: OutfitState) =
        dao.setState(childId, date.toEpochDay(), state.name, System.currentTimeMillis())
}
