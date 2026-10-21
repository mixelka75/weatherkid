package com.weatherkid.app.domain.model

import java.time.LocalDate

/** Слой одежды. [dressOrder] — порядок, в котором ребёнка одевают. */
enum class Layer(val title: String, val dressOrder: Int) {
    BASE("Базовый слой", 1),
    MID("Средний слой", 2),
    BOTTOM("Низ", 3),
    FEET("Обувь", 4),
    OUTER("Верхний слой", 5),
    NECK("Шея", 6),
    HEAD("Головной убор", 7),
    HANDS("Руки", 8),
}

/** Как рисовать вещь: несколько категорий делят один силуэт. */
enum class ClothingShape { TSHIRT, LONGSLEEVE, THERMAL, FLEECE, SWEATER, WINDBREAKER, RAINCOAT, JACKET, PUFFER, OVERALL, PANTS, SHORTS, SNOW_PANTS, SNEAKERS, SANDALS, RAIN_BOOTS, WINTER_BOOTS, BEANIE, SUN_HAT, MITTENS, SCARF }

enum class ClothingCategory(
    val title: String,
    val placeholder: String,
    val layer: Layer,
    val defaultMin: Int,
    val defaultMax: Int,
    val defaultWaterproof: Boolean,
    val defaultWindproof: Boolean,
    val defaultSeason: Season,
    val defaultColor: Long,
    val shape: ClothingShape,
) {
    TSHIRT("Футболка", "Футболка", Layer.BASE, 18, 35, false, false, Season.SUMMER, 0xFFFFB547, ClothingShape.TSHIRT),
    LONGSLEEVE("Лонгслив", "Лонгслив", Layer.BASE, 6, 22, false, false, Season.DEMI, 0xFF5CC8A8, ClothingShape.LONGSLEEVE),
    THERMAL("Термобельё", "Термобельё", Layer.BASE, -30, 6, false, false, Season.WINTER, 0xFF9AA6C9, ClothingShape.THERMAL),
    FLEECE("Флиска", "Флисовая кофта", Layer.MID, -6, 14, false, false, Season.DEMI, 0xFF6C8CFF, ClothingShape.FLEECE),
    SWEATER("Кофта", "Тёплая кофта", Layer.MID, -20, 6, false, false, Season.WINTER, 0xFF9B7BEA, ClothingShape.SWEATER),
    WINDBREAKER("Ветровка", "Ветровка", Layer.OUTER, 8, 20, false, true, Season.DEMI, 0xFF36B3C9, ClothingShape.WINDBREAKER),
    RAINCOAT("Дождевик", "Дождевик", Layer.OUTER, 4, 25, true, true, Season.DEMI, 0xFFFFC93C, ClothingShape.RAINCOAT),
    JACKET("Куртка", "Демисезонная куртка", Layer.OUTER, -8, 10, true, true, Season.DEMI, 0xFF3F6FE8, ClothingShape.JACKET),
    PUFFER("Пуховик", "Тёплый пуховик", Layer.OUTER, -30, -4, true, true, Season.WINTER, 0xFFE8524F, ClothingShape.PUFFER),
    OVERALL("Комбинезон", "Зимний комбинезон", Layer.OUTER, -30, 0, true, true, Season.WINTER, 0xFF2F9E8F, ClothingShape.OVERALL),
    PANTS("Штаны", "Штаны", Layer.BOTTOM, 4, 24, false, false, Season.DEMI, 0xFF4E6A9E, ClothingShape.PANTS),
    SHORTS("Шорты", "Шорты", Layer.BOTTOM, 21, 35, false, false, Season.SUMMER, 0xFF7FB4F0, ClothingShape.SHORTS),
    SNOW_PANTS("Утеплённые штаны", "Утеплённые штаны", Layer.BOTTOM, -25, 4, true, true, Season.WINTER, 0xFF3DAA6B, ClothingShape.SNOW_PANTS),
    SNEAKERS("Кроссовки", "Кроссовки", Layer.FEET, 5, 30, false, false, Season.DEMI, 0xFF8D7BF0, ClothingShape.SNEAKERS),
    SANDALS("Сандалии", "Сандалии", Layer.FEET, 20, 35, false, false, Season.SUMMER, 0xFFE59A55, ClothingShape.SANDALS),
    RAIN_BOOTS("Резиновые сапоги", "Резиновые сапоги", Layer.FEET, 0, 18, true, false, Season.DEMI, 0xFFFF7A45, ClothingShape.RAIN_BOOTS),
    WINTER_BOOTS("Зимние ботинки", "Зимние ботинки", Layer.FEET, -30, 3, true, true, Season.WINTER, 0xFF8A5A44, ClothingShape.WINTER_BOOTS),
    BEANIE("Шапка", "Шапка", Layer.HEAD, -30, 12, false, true, Season.WINTER, 0xFFE8524F, ClothingShape.BEANIE),
    SUN_HAT("Панама", "Панама", Layer.HEAD, 18, 35, false, false, Season.SUMMER, 0xFFF2C14E, ClothingShape.SUN_HAT),
    MITTENS("Варежки", "Варежки", Layer.HANDS, -30, 5, false, true, Season.WINTER, 0xFF3DAA6B, ClothingShape.MITTENS),
    SCARF("Шарф", "Шарф или снуд", Layer.NECK, -30, 6, false, true, Season.WINTER, 0xFFFF8A5C, ClothingShape.SCARF);

    companion object {
        fun forLayer(layer: Layer) = entries.filter { it.layer == layer }
    }
}

enum class Season(val title: String) { WINTER("Зима"), DEMI("Демисезон"), SUMMER("Лето"), ALL("Всесезонная") }

enum class ItemStatus(val title: String, val short: String) {
    AVAILABLE("Доступна", "на месте"),
    LAUNDRY("В стирке", "в стирке"),
    AT_SCHOOL("В саду", "в саду"),
    STORED("Мала / убрана", "убрана"),
}

data class ClothingItem(
    val id: Long,
    val childId: Long,
    val name: String,
    val category: ClothingCategory,
    val layer: Layer = category.layer,
    val color: Long = category.defaultColor,
    val photoPath: String? = null,
    val minTemp: Int = category.defaultMin,
    val maxTemp: Int = category.defaultMax,
    val waterproof: Boolean = category.defaultWaterproof,
    val windproof: Boolean = category.defaultWindproof,
    val season: Season = category.defaultSeason,
    val status: ItemStatus = ItemStatus.AVAILABLE,
    val wornCount: Int = 0,
    val lastWorn: LocalDate? = null,
) {
    val isAvailable get() = status == ItemStatus.AVAILABLE
    val rangeLabel get() = "${formatSigned(minTemp)}…${formatSigned(maxTemp)} ${TempFormat.unit.symbol}"
}

/** Единицы отображения температуры. Расчёты всегда идут в °C, переводим только при выводе. */
object TempFormat {
    @Volatile
    var unit: TempUnit = TempUnit.CELSIUS

    fun convert(celsius: Double): Double = if (unit == TempUnit.FAHRENHEIT) celsius * 9 / 5 + 32 else celsius
}

fun formatSigned(t: Int): String {
    val v = Math.round(TempFormat.convert(t.toDouble())).toInt()
    return when {
        v > 0 -> "+$v"
        v < 0 -> "−${-v}"
        else -> "0"
    }
}

fun formatTemp(t: Double): String {
    val v = Math.round(TempFormat.convert(t)).toInt()
    return when {
        v > 0 -> "+$v°"
        v < 0 -> "−${-v}°"
        else -> "0°"
    }
}
