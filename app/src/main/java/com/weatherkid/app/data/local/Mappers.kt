package com.weatherkid.app.data.local

import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.ClothingItem
import com.weatherkid.app.domain.model.Destination
import com.weatherkid.app.domain.model.Feedback
import com.weatherkid.app.domain.model.FeedbackTag
import com.weatherkid.app.domain.model.Gender
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.Mobility
import com.weatherkid.app.domain.model.OutfitState
import com.weatherkid.app.domain.model.Rating
import com.weatherkid.app.domain.model.Season
import com.weatherkid.app.domain.model.StoredOutfit
import com.weatherkid.app.domain.model.StoredSlot
import com.weatherkid.app.domain.model.ThermoProfile
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalTime

private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
    name?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default

fun ChildEntity.toDomain() = ChildProfile(
    id = id,
    name = name,
    age = age,
    gender = gender?.let { enumOr<Gender>(it, Gender.BOY) },
    thermo = enumOr(thermo, ThermoProfile.NORMAL),
    mobility = enumOr(mobility, Mobility.CALM),
    destination = enumOr(destination, Destination.KINDERGARTEN),
    avatarColor = avatarColor,
    leaveTime = LocalTime.of(leaveMinutes / 60, leaveMinutes % 60),
    returnTime = LocalTime.of(returnMinutes / 60, returnMinutes % 60),
    learningResetAt = learningResetEpochDay?.let(LocalDate::ofEpochDay),
)

fun ChildProfile.toEntity(createdAt: Long) = ChildEntity(
    id = id,
    name = name,
    age = age,
    gender = gender?.name,
    thermo = thermo.name,
    mobility = mobility.name,
    destination = destination.name,
    avatarColor = avatarColor,
    leaveMinutes = leaveTime.hour * 60 + leaveTime.minute,
    returnMinutes = returnTime.hour * 60 + returnTime.minute,
    learningResetEpochDay = learningResetAt?.toEpochDay(),
    createdAt = createdAt,
)

fun ItemWithStats.toDomain(): ClothingItem {
    val category = enumOr(item.category, ClothingCategory.TSHIRT)
    return ClothingItem(
        id = item.id,
        childId = item.childId,
        name = item.name,
        category = category,
        layer = enumOr(item.layer, category.layer),
        color = item.color,
        photoPath = item.photoPath,
        minTemp = item.minTemp,
        maxTemp = item.maxTemp,
        waterproof = item.waterproof,
        windproof = item.windproof,
        season = enumOr(item.season, Season.ALL),
        status = enumOr(item.status, ItemStatus.AVAILABLE),
        wornCount = wornCount,
        lastWorn = lastWornDay?.let(LocalDate::ofEpochDay),
    )
}

fun ClothingItem.toEntity(createdAt: Long) = ItemEntity(
    id = id,
    childId = childId,
    name = name,
    category = category.name,
    layer = layer.name,
    color = color,
    photoPath = photoPath,
    minTemp = minTemp,
    maxTemp = maxTemp,
    waterproof = waterproof,
    windproof = windproof,
    season = season.name,
    status = status.name,
    createdAt = createdAt,
)

fun FeedbackEntity.toDomain() = Feedback(
    id = id,
    childId = childId,
    date = LocalDate.ofEpochDay(epochDay),
    rating = enumOr(rating, Rating.OK),
    tags = tags.split(',').filter { it.isNotBlank() }.mapNotNull { runCatching { FeedbackTag.valueOf(it) }.getOrNull() }.toSet(),
    effectiveTemp = effectiveTemp,
    wind = wind,
)

fun Feedback.toEntity() = FeedbackEntity(
    id = id,
    childId = childId,
    epochDay = date.toEpochDay(),
    rating = rating.name,
    tags = tags.joinToString(",") { it.name },
    effectiveTemp = effectiveTemp,
    wind = wind,
    createdAt = System.currentTimeMillis(),
)

private val slotsSerializer = ListSerializer(StoredSlot.serializer())
private val json = Json { ignoreUnknownKeys = true }

fun OutfitEntity.toDomain() = StoredOutfit(
    childId = childId,
    date = LocalDate.ofEpochDay(epochDay),
    slots = runCatching { json.decodeFromString(slotsSerializer, slotsJson) }.getOrDefault(emptyList())
        .sortedBy { it.layer.dressOrder },
    state = enumOr(state, OutfitState.SUGGESTED),
    dressTemp = dressTemp,
    precip = precip,
)

fun StoredOutfit.toEntity() = OutfitEntity(
    childId = childId,
    epochDay = date.toEpochDay(),
    slotsJson = json.encodeToString(slotsSerializer, slots),
    state = state.name,
    dressTemp = dressTemp,
    precip = precip,
    updatedAt = System.currentTimeMillis(),
)
