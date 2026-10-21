package com.weatherkid.app.data.device

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.weatherkid.app.domain.model.City
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** Геолокация используется только для запроса прогноза и нигде не сохраняется вместе с данными ребёнка. */
@Singleton
class LocationProvider @Inject constructor(@ApplicationContext private val context: Context) {

    @SuppressLint("MissingPermission")
    suspend fun currentCity(): City? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val location = runCatching {
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token).await()
        }.getOrNull() ?: runCatching { client.lastLocation.await() }.getOrNull() ?: return null
        val name = reverseGeocode(location.latitude, location.longitude) ?: "Моё местоположение"
        return City(name = name, latitude = location.latitude, longitude = location.longitude)
    }

    private suspend fun reverseGeocode(lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.forLanguageTag("ru"))
        return runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1) { list ->
                        cont.resume(list.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea })
                    }
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
                }
            }
        }.getOrNull()
    }
}

/** Фото вещей хранятся только во внутренней памяти приложения и не покидают устройство. */
@Singleton
class PhotoStorage @Inject constructor(@ApplicationContext private val context: Context) {

    private val dir get() = File(context.filesDir, "photos").apply { mkdirs() }

    fun cameraTarget(): File = File(context.cacheDir, "camera").apply { mkdirs() }.let { File(it, "shot.jpg") }

    /** Квадратная обрезка по центру и сжатие до [SIZE] пикселей. */
    suspend fun importPhoto(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val source = if (Build.VERSION.SDK_INT >= 28) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                    val side = minOf(info.size.width, info.size.height)
                    if (side > SIZE * 2) decoder.setTargetSampleSize(side / (SIZE * 2) + 1)
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it) }
            }
            val side = minOf(source.width, source.height)
            val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
            val scaled = if (side > SIZE) Bitmap.createScaledBitmap(square, SIZE, SIZE, true) else square
            val file = File(dir, "${UUID.randomUUID()}.jpg")
            file.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            file.absolutePath
        }.getOrNull()
    }

    fun delete(path: String) {
        runCatching { File(path).takeIf { it.parentFile == dir }?.delete() }
    }

    private companion object {
        const val SIZE = 900
    }
}
