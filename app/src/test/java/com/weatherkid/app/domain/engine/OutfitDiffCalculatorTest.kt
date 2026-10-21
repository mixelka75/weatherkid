package com.weatherkid.app.domain.engine

import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.Layer
import com.weatherkid.app.domain.model.OutfitState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutfitDiffCalculatorTest {

    private val engine = engine()
    private val diff = OutfitDiffCalculator(engine)
    private val child = child()

    private val wardrobe = listOf(
        item(ClothingCategory.THERMAL, "Термобельё", id = 1),
        item(ClothingCategory.FLEECE, "Флиска синяя", id = 2),
        item(ClothingCategory.SWEATER, "Шерстяная кофта", id = 3),
        item(ClothingCategory.JACKET, "Мембранная куртка", id = 4),
        item(ClothingCategory.PUFFER, "Пуховик", id = 5),
        item(ClothingCategory.SNOW_PANTS, "Утеплённые штаны", id = 6),
        item(ClothingCategory.WINTER_BOOTS, "Зимние ботинки", id = 7),
        item(ClothingCategory.BEANIE, "Шапка с помпоном", id = 8),
        item(ClothingCategory.MITTENS, "Варежки", id = 9),
        item(ClothingCategory.SCARF, "Снуд", id = 10),
        item(ClothingCategory.PANTS, "Джинсы", id = 11),
    )

    private fun rec(temp: Double, evening: Double = temp, items: List<com.weatherkid.app.domain.model.ClothingItem> = wardrobe) =
        engine.recommend(snapshot(temp, evening), DAY, child, items, emptyList(), DAY)

    @Test
    fun `first plan is stored as is`() {
        val fresh = rec(2.0)
        val result = diff.reconcile(null, fresh, child, wardrobe)
        assertNotNull(result.toStore)
        assertEquals(OutfitState.SUGGESTED, result.toStore!!.state)
        assertTrue(result.changes.isEmpty())
    }

    @Test
    fun `small change keeps the outfit untouched`() {
        val stored = rec(2.0).toStored(child.id, OutfitState.APPROVED)
        val result = diff.reconcile(stored, rec(1.0), child, wardrobe)
        assertNull(result.toStore)
        assertTrue(result.changes.isEmpty())
        assertEquals(stored.slots.map { it.itemId }, result.recommendation.slots.map { it.item?.id })
        assertEquals(OutfitState.APPROVED, result.recommendation.state)
    }

    @Test
    fun `evening frost replaces only what no longer fits`() {
        val stored = rec(4.0).toStored(child.id, OutfitState.SUGGESTED)
        val result = diff.reconcile(stored, rec(4.0, evening = -6.0), child, wardrobe)
        assertTrue(result.changes.isNotEmpty())
        assertTrue(result.changes.any { it.reason.contains("похолодает") })
        val keptBoots = result.recommendation.slots.first { it.layer == Layer.FEET }
        assertNull(keptBoots.replacement)
        assertNotNull(result.toStore)
    }

    @Test
    fun `next big change drops stale replacement reasons`() {
        val first = diff.reconcile(rec(4.0).toStored(child.id, OutfitState.SUGGESTED), rec(4.0, evening = -6.0), child, wardrobe)
        val second = diff.reconcile(first.toStore!!, rec(10.0), child, wardrobe)
        assertTrue(second.recommendation.slots.none { it.replacement?.reason?.contains("похолодает") == true })
    }

    @Test
    fun `item sent to laundry is replaced with explanation`() {
        val stored = rec(0.0).toStored(child.id, OutfitState.SUGGESTED)
        val outerId = stored.slots.first { it.layer == Layer.OUTER }.itemId!!
        val updated = wardrobe.map { if (it.id == outerId) it.copy(status = ItemStatus.LAUNDRY) else it }
        val result = diff.reconcile(stored, rec(0.0, items = updated), child, updated)
        val outer = result.recommendation.slots.first { it.layer == Layer.OUTER }
        assertTrue(outer.item?.id != outerId)
        assertTrue(outer.replacement!!.reason.contains("в стирке"))
    }
}
