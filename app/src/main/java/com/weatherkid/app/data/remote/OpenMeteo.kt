package com.weatherkid.app.data.remote

import com.weatherkid.app.domain.model.CurrentWeather
import com.weatherkid.app.domain.model.DailyWeather
import com.weatherkid.app.domain.model.HourlyWeather
import com.weatherkid.app.domain.model.WeatherCondition
import com.weatherkid.app.domain.model.WeatherSnapshot
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query
import java.time.LocalDate
import java.time.LocalDateTime

/** Open-Meteo: бесплатный погодный API без ключа — почасовой прогноз, ветер, осадки, «ощущается как». */
interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,weather_code,wind_speed_10m,is_day",
        @Query("hourly") hourly: String = "temperature_2m,apparent_temperature,relative_humidity_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m,is_day",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",
        @Query("wind_speed_unit") windUnit: String = "ms",
        @Query("timezone") timezone: String = "auto",
        @Query("past_days") pastDays: Int = 1,
        @Query("forecast_days") forecastDays: Int = 8,
    ): ForecastResponse

    @GET("https://geocoding-api.open-meteo.com/v1/search")
    suspend fun searchCity(
        @Query("name") name: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "ru",
        @Query("format") format: String = "json",
    ): GeocodingResponse
}

@Serializable
data class ForecastResponse(
    val current: CurrentDto? = null,
    val hourly: HourlyDto? = null,
    val daily: DailyDto? = null,
)

@Serializable
data class CurrentDto(
    @SerialName("temperature_2m") val temperature: Double = 0.0,
    @SerialName("apparent_temperature") val apparent: Double = 0.0,
    @SerialName("relative_humidity_2m") val humidity: Int = 70,
    @SerialName("wind_speed_10m") val wind: Double = 0.0,
    val precipitation: Double = 0.0,
    @SerialName("weather_code") val code: Int = 3,
    @SerialName("is_day") val isDay: Int = 1,
)

@Serializable
data class HourlyDto(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
    @SerialName("apparent_temperature") val apparent: List<Double?> = emptyList(),
    @SerialName("relative_humidity_2m") val humidity: List<Int?> = emptyList(),
    @SerialName("precipitation_probability") val precipProbability: List<Int?> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    @SerialName("weather_code") val code: List<Int?> = emptyList(),
    @SerialName("wind_speed_10m") val wind: List<Double?> = emptyList(),
    @SerialName("is_day") val isDay: List<Int?> = emptyList(),
)

@Serializable
data class DailyDto(
    val time: List<String> = emptyList(),
    @SerialName("weather_code") val code: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max") val max: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val min: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max") val precipProbability: List<Int?> = emptyList(),
)

@Serializable
data class GeocodingResponse(val results: List<GeoResult> = emptyList())

@Serializable
data class GeoResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null,
)

fun ForecastResponse.toSnapshot(place: String, fetchedAt: LocalDateTime): WeatherSnapshot {
    val h = hourly ?: HourlyDto()
    val hours = h.time.indices.mapNotNull { i ->
        val temp = h.temperature.getOrNull(i) ?: return@mapNotNull null
        HourlyWeather(
            time = LocalDateTime.parse(h.time[i]),
            temp = temp,
            feelsLike = h.apparent.getOrNull(i) ?: temp,
            humidity = h.humidity.getOrNull(i) ?: 70,
            precipProbability = h.precipProbability.getOrNull(i) ?: 0,
            precipitation = h.precipitation.getOrNull(i) ?: 0.0,
            windSpeed = h.wind.getOrNull(i) ?: 0.0,
            condition = WeatherCondition.fromWmo(h.code.getOrNull(i) ?: 3),
            isDay = (h.isDay.getOrNull(i) ?: 1) == 1,
        )
    }
    val d = daily ?: DailyDto()
    val days = d.time.indices.mapNotNull { i ->
        DailyWeather(
            date = LocalDate.parse(d.time[i]),
            condition = WeatherCondition.fromWmo(d.code.getOrNull(i) ?: 3),
            tempMax = d.max.getOrNull(i) ?: return@mapNotNull null,
            tempMin = d.min.getOrNull(i) ?: return@mapNotNull null,
            precipProbability = d.precipProbability.getOrNull(i) ?: 0,
        )
    }
    val c = current ?: CurrentDto()
    return WeatherSnapshot(
        place = place,
        fetchedAt = fetchedAt,
        current = CurrentWeather(
            temp = c.temperature,
            feelsLike = c.apparent,
            humidity = c.humidity,
            windSpeed = c.wind,
            precipitation = c.precipitation,
            condition = WeatherCondition.fromWmo(c.code),
            isDay = c.isDay == 1,
        ),
        hourly = hours,
        daily = days,
    )
}
