package com.weatherkid.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.weatherkid.app.data.local.AppDatabase
import com.weatherkid.app.data.local.WeatherCacheDao
import com.weatherkid.app.data.remote.OpenMeteoApi
import com.weatherkid.app.data.repository.ChildRepositoryImpl
import com.weatherkid.app.data.repository.FeedbackRepositoryImpl
import com.weatherkid.app.data.repository.OutfitRepositoryImpl
import com.weatherkid.app.data.repository.SettingsRepositoryImpl
import com.weatherkid.app.data.repository.WardrobeRepositoryImpl
import com.weatherkid.app.data.repository.WeatherRepositoryImpl
import com.weatherkid.app.domain.repository.ChildRepository
import com.weatherkid.app.domain.repository.FeedbackRepository
import com.weatherkid.app.domain.repository.OutfitRepository
import com.weatherkid.app.domain.repository.SettingsRepository
import com.weatherkid.app.domain.repository.WardrobeRepository
import com.weatherkid.app.domain.repository.WeatherRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppScope

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @AppScope
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun dataStore(@ApplicationContext context: Context): DataStore<Preferences> = context.dataStore

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "weatherkid.db").build()

    @Provides
    fun weatherCacheDao(db: AppDatabase): WeatherCacheDao = db.weatherCache()

    @Provides
    @Singleton
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun okHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun openMeteo(client: OkHttpClient, json: Json): OpenMeteoApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(OpenMeteoApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun settings(impl: SettingsRepositoryImpl): SettingsRepository
    @Binds abstract fun children(impl: ChildRepositoryImpl): ChildRepository
    @Binds abstract fun wardrobe(impl: WardrobeRepositoryImpl): WardrobeRepository
    @Binds abstract fun feedback(impl: FeedbackRepositoryImpl): FeedbackRepository
    @Binds abstract fun outfits(impl: OutfitRepositoryImpl): OutfitRepository
    @Binds abstract fun weather(impl: WeatherRepositoryImpl): WeatherRepository
}
