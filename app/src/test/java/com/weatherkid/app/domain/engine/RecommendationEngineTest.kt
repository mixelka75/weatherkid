package com.weatherkid.app.domain.engine

import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.Layer
import com.weatherkid.app.domain.model.ReasonKind
import com.weatherkid.app.domain.model.ThermoProfile
import com.weatherkid.app.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {

    private val engine = engine()

    private fun recommend(
        snapshot: com.weatherkid.app.domain.model.WeatherSnapshot,
        items: List<com.weatherkid.app.domain.model.ClothingItem> = emptyList(),
        child: com.weatherkid.app.domain.model.ChildProfile = child(),
    ) = engine.recommend(snapshot, DAY, child, items, emptyList(), DAY)

    @Test
    fun `wind makes it feel colder for a child`() {
        assertEquals(5.0, WeatherNormalizer.effective(5.0, 0.5, 60), 0.01)
        assertTrue(WeatherNormalizer.effective(-3.0, 8.0, 70) < -7.0)
    }

    @Test
    fun `cold windy day needs full winter set`() {
        val rec = recommend(snapshot(temp = -2.0, evening = -5.0, wind = 8.0))
        val layers = rec.slots.map { it.layer }.toSet()
        assertTrue(layers.containsAll(listOf(Layer.BASE, Layer.MID, Layer.OUTER, Layer.FEET, Layer.HEAD, Layer.HANDS, Layer.NECK)))
        val outer = rec.slots.first { it.layer == Layer.OUTER }
        assertTrue(outer.requirement.windproof)
        assertTrue(outer.reasons.any { it.kind == ReasonKind.WIND })
        assertEquals("Вечер", rec.assessment.worst.label)
        assertTrue(rec.headline.contains("ветрено"))
    }

    @Test
    fun `hot sunny day is light`() {
        val rec = recommend(snapshot(temp = 26.0, evening = 27.0, condition = WeatherCondition.CLEAR, humidity = 40))
        val categories = rec.slots.map { it.category }
        assertTrue(ClothingCategory.TSHIRT in categories)
        assertTrue(ClothingCategory.SHORTS in categories)
        assertTrue(ClothingCategory.SUN_HAT in categories)
        assertFalse(rec.slots.any { it.layer == Layer.OUTER })
        assertFalse(rec.slots.any { it.layer == Layer.MID })
    }

    @Test
    fun `rain requires waterproof outer and boots`() {
        val rec = recommend(snapshot(temp = 10.0, precipProb = 80, precipitation = 1.2, condition = WeatherCondition.RAIN))
        assertTrue(rec.slots.first { it.layer == Layer.OUTER }.requirement.waterproof)
        assertEquals(ClothingCategory.RAIN_BOOTS, rec.slots.first { it.layer == Layer.FEET }.category)
    }

    @Test
    fun `never suggests item in laundry`() {
        val washing = item(ClothingCategory.FLEECE, "Флиска синяя", status = ItemStatus.LAUNDRY)
        val sweater = item(ClothingCategory.SWEATER, "Шерстяная кофта")
        val rec = recommend(snapshot(temp = 3.0), listOf(washing, sweater))
        assertEquals(sweater.id, rec.slots.first { it.layer == Layer.MID }.item?.id)
    }

    @Test
    fun `rotation prefers item not worn yesterday`() {
        val yesterday = item(ClothingCategory.FLEECE, "Флиска синяя", lastWorn = DAY.minusDays(1))
        val other = item(ClothingCategory.FLEECE, "Флиска зелёная", lastWorn = DAY.minusDays(5))
        val rec = recommend(snapshot(temp = 6.0), listOf(yesterday, other))
        assertEquals(other.id, rec.slots.first { it.layer == Layer.MID }.item?.id)
    }

    @Test
    fun `reports missing waterproof footwear and laundry candidate`() {
        val sneakers = item(ClothingCategory.SNEAKERS)
        val boots = item(ClothingCategory.RAIN_BOOTS, "Резиновые сапоги", status = ItemStatus.LAUNDRY)
        val rec = recommend(snapshot(temp = 9.0, precipProb = 90, precipitation = 2.0, condition = WeatherCondition.RAIN), listOf(sneakers, boots))
        val missing = rec.missing.first { it.layer == Layer.FEET }
        assertEquals("Нет непромокаемой обуви", missing.title)
        assertEquals(boots.id, missing.unavailable?.id)
        assertNotNull(rec.slots.first { it.layer == Layer.FEET }.risk)
    }

    @Test
    fun `overall covers bottom layer`() {
        val overall = item(ClothingCategory.OVERALL, "Зимний комбинезон")
        val rec = recommend(snapshot(temp = -12.0), listOf(overall), child(age = 3))
        assertEquals(overall.id, rec.slots.first { it.layer == Layer.OUTER }.item?.id)
        assertNull(rec.slots.firstOrNull { it.layer == Layer.BOTTOM })
    }

    @Test
    fun `chilly child gets personal reason and warmer set`() {
        val normal = recommend(snapshot(temp = 13.0))
        val chilly = recommend(snapshot(temp = 13.0), child = child(ThermoProfile.CHILLY))
        assertTrue(chilly.dressTemp < normal.dressTemp)
        assertTrue(chilly.slots.flatMap { it.reasons }.any { it.kind == ReasonKind.PERSONAL && it.text.contains("Миша") })
    }

    @Test
    fun `empty wardrobe gives placeholders without missing block`() {
        val rec = recommend(snapshot(temp = 0.0))
        assertTrue(rec.slots.all { it.isPlaceholder })
        assertTrue(rec.missing.isEmpty())
        assertTrue(rec.verdict.startsWith(rec.headline))
    }
}
