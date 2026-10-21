package com.weatherkid.app.domain.usecase

import com.weatherkid.app.domain.engine.OutfitDiffCalculator
import com.weatherkid.app.domain.engine.RecommendationEngine
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.Feedback
import com.weatherkid.app.domain.model.OutfitChange
import com.weatherkid.app.domain.model.OutfitSlot
import com.weatherkid.app.domain.model.OutfitState
import com.weatherkid.app.domain.model.Recommendation
import com.weatherkid.app.domain.model.StoredOutfit
import com.weatherkid.app.domain.model.WeatherSnapshot
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.FeedbackRepository
import com.weatherkid.app.domain.repository.OutfitRepository
import com.weatherkid.app.domain.repository.WardrobeRepository
import com.weatherkid.app.domain.repository.WeatherRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Связывает алгоритм с данными: собирает свежую рекомендацию, сверяет её с уже
 * показанным комплектом и сохраняет точечные замены.
 */
@Singleton
class OutfitPlanner @Inject constructor(
    private val engine: RecommendationEngine,
    private val diff: OutfitDiffCalculator,
    private val children: ChildRepository,
    private val wardrobe: WardrobeRepository,
    private val feedback: FeedbackRepository,
    private val outfits: OutfitRepository,
    private val weather: WeatherRepository,
) {
    data class Plan(
        val child: ChildProfile,
        val items: List<ClothingItem>,
        val recommendation: Recommendation,
        val snapshot: WeatherSnapshot,
        val feedback: List<Feedback>,
    )

    private val mutex = Mutex()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(childId: Long, date: LocalDate): Flow<Plan?> = combine(
        children.observeChild(childId),
        wardrobe.observeItems(childId),
        feedback.observe(childId),
        outfits.observe(childId, date),
        weather.state.map { it.snapshot }.distinctUntilChanged(),
    ) { child, items, fb, stored, snapshot -> Inputs(child, items, fb, stored, snapshot) }
        .mapLatest { inputs ->
            val child = inputs.child ?: return@mapLatest null
            val snapshot = inputs.snapshot ?: return@mapLatest null
            resolve(child, inputs.items, inputs.feedback, inputs.stored, snapshot, date).first
        }

    /** Для фоновых задач: пересчитать комплект и вернуть, что изменилось. */
    suspend fun replan(childId: Long, date: LocalDate): Pair<Plan, List<OutfitChange>>? {
        val child = children.children().firstOrNull { it.id == childId } ?: return null
        val snapshot = weather.state.value.snapshot ?: return null
        return resolve(child, wardrobe.items(childId), feedback.all(childId), outfits.get(childId, date), snapshot, date)
    }

    suspend fun chooseManually(childId: Long, date: LocalDate, slot: OutfitSlot, item: ClothingItem) = mutex.withLock {
        val stored = outfits.get(childId, date) ?: return@withLock
        outfits.save(diff.withManualChoice(stored, slot, item))
    }

    suspend fun setState(childId: Long, date: LocalDate, state: OutfitState) = outfits.setState(childId, date, state)

    /** «Собрали»: фиксируем комплект как надетый — это история для ротации и обратной связи. */
    suspend fun markWorn(plan: Plan) {
        val ids = plan.recommendation.slots.mapNotNull { it.item?.id }
        wardrobe.markWorn(plan.child.id, ids, plan.recommendation.date)
        outfits.setState(plan.child.id, plan.recommendation.date, OutfitState.WORN)
    }

    fun alternatives(plan: Plan, slot: OutfitSlot) = engine.alternatives(slot.requirement, plan.items)

    private suspend fun resolve(
        child: ChildProfile,
        items: List<ClothingItem>,
        fb: List<Feedback>,
        stored: StoredOutfit?,
        snapshot: WeatherSnapshot,
        date: LocalDate,
    ): Pair<Plan, List<OutfitChange>> {
        val fresh = engine.recommend(snapshot, date, child, items, fb, LocalDate.now())
        val result = diff.reconcile(stored, fresh, child, items)
        result.toStore?.let { mutex.withLock { outfits.save(it) } }
        return Plan(child, items, result.recommendation, snapshot, fb) to result.changes
    }

    private data class Inputs(
        val child: ChildProfile?,
        val items: List<ClothingItem>,
        val feedback: List<Feedback>,
        val stored: StoredOutfit?,
        val snapshot: WeatherSnapshot?,
    )
}
