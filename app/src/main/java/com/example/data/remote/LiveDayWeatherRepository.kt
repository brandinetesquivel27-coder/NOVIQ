package com.example.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class LiveWeatherCondition(val label: String) {
    CLEAR("Despejado"),
    CLOUDY("Nublado"),
    RAINY("Lluvioso")
}

data class LiveDayWeatherState(
    val condition: LiveWeatherCondition = LiveWeatherCondition.CLEAR,
    val isDay: Boolean = isLocalClockDaytime(),
    val cloudCoverPercent: Int = 12,
    val precipitationMm: Float = 0f,
    val temperatureCelsius: Float? = null,
    val timezoneId: String = TimeZone.getDefault().id,
    val isFromNetwork: Boolean = false,
    val fetchedAtMillis: Long = 0L
) {
    companion object {
        fun isLocalClockDaytime(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Boolean =
            hour in 6..18
    }
}

class LiveDayWeatherRepository(
    context: Context? = null,
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    private val prefs = context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCachedOrFallback(): LiveDayWeatherState {
        val tzId = TimeZone.getDefault().id
        val fallbackDay = LiveDayWeatherState.isLocalClockDaytime()
        val stored = prefs ?: return LiveDayWeatherState(isDay = fallbackDay, timezoneId = tzId)
        val fetchedAt = stored.getLong(KEY_FETCHED_AT, 0L)
        val savedTz = stored.getString(KEY_TZ, tzId) ?: tzId
        if (fetchedAt <= 0L || savedTz != tzId) {
            return LiveDayWeatherState(isDay = fallbackDay, timezoneId = tzId)
        }
        val condName = stored.getString(KEY_CONDITION, LiveWeatherCondition.CLEAR.name)
            ?: LiveWeatherCondition.CLEAR.name
        val cond = runCatching { LiveWeatherCondition.valueOf(condName) }
            .getOrDefault(LiveWeatherCondition.CLEAR)
        val hasTemp = stored.contains(KEY_TEMP_C)
        return LiveDayWeatherState(
            condition = cond,
            isDay = fallbackDay,
            cloudCoverPercent = stored.getInt(KEY_CLOUD_COVER, 12),
            precipitationMm = stored.getFloat(KEY_PRECIP_MM, 0f),
            temperatureCelsius = if (hasTemp) stored.getFloat(KEY_TEMP_C, 20f) else null,
            timezoneId = savedTz,
            isFromNetwork = true,
            fetchedAtMillis = fetchedAt
        )
    }

    suspend fun fetchCurrentWeatherIfStale(forceRefresh: Boolean = false): LiveDayWeatherState {
        val cached = loadCachedOrFallback()
        val now = System.currentTimeMillis()
        if (!forceRefresh && cached.isFromNetwork && (now - cached.fetchedAtMillis) < CACHE_TTL_MS) {
            return cached
        }
        val tzId = TimeZone.getDefault().id
        val (lat, lon) = coordinatesForTimeZone(tzId)
        return withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lon" +
                    "&current=weather_code,is_day,cloud_cover,precipitation,temperature_2m" +
                    "&timezone=auto"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext cached
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) return@withContext cached
                    val parsed = parseOpenMeteoResponse(body, tzId, now)
                    saveCache(parsed)
                    parsed
                }
            }.getOrDefault(cached)
        }
    }

    private fun saveCache(state: LiveDayWeatherState) {
        val editor = prefs?.edit() ?: return
        editor.putString(KEY_CONDITION, state.condition.name)
            .putInt(KEY_CLOUD_COVER, state.cloudCoverPercent)
            .putFloat(KEY_PRECIP_MM, state.precipitationMm)
            .putString(KEY_TZ, state.timezoneId)
            .putLong(KEY_FETCHED_AT, state.fetchedAtMillis)
        if (state.temperatureCelsius != null) {
            editor.putFloat(KEY_TEMP_C, state.temperatureCelsius)
        } else {
            editor.remove(KEY_TEMP_C)
        }
        editor.apply()
    }

    companion object {
        private const val PREFS_NAME = "noviq_live_day_weather"
        private const val KEY_CONDITION = "condition"
        private const val KEY_CLOUD_COVER = "cloud_cover"
        private const val KEY_PRECIP_MM = "precip_mm"
        private const val KEY_TEMP_C = "temp_c"
        private const val KEY_TZ = "timezone_id"
        private const val KEY_FETCHED_AT = "fetched_at"
        private const val CACHE_TTL_MS = 30L * 60L * 1000L

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()

        internal fun parseOpenMeteoResponse(
            jsonBody: String,
            timezoneId: String,
            nowMillis: Long = System.currentTimeMillis()
        ): LiveDayWeatherState {
            val root = JSONObject(jsonBody)
            val current = root.optJSONObject("current") ?: JSONObject()
            val weatherCode = current.optInt("weather_code", 0)
            val cloudCover = current.optInt("cloud_cover", 10).coerceIn(0, 100)
            val precip = current.optDouble("precipitation", 0.0).toFloat().coerceAtLeast(0f)
            val temp = if (current.has("temperature_2m")) current.optDouble("temperature_2m").toFloat() else null
            val isDayApi = current.optInt("is_day", if (LiveDayWeatherState.isLocalClockDaytime()) 1 else 0) == 1

            val condition = classifyWmoWeather(
                weatherCode = weatherCode,
                cloudCover = cloudCover,
                precipitationMm = precip
            )
            return LiveDayWeatherState(
                condition = condition,
                isDay = isDayApi,
                cloudCoverPercent = cloudCover,
                precipitationMm = precip,
                temperatureCelsius = temp,
                timezoneId = timezoneId,
                isFromNetwork = true,
                fetchedAtMillis = nowMillis
            )
        }

        fun classifyWmoWeather(
            weatherCode: Int,
            cloudCover: Int,
            precipitationMm: Float
        ): LiveWeatherCondition {
            if (precipitationMm >= 0.15f) return LiveWeatherCondition.RAINY
            if (weatherCode in 51..67 || weatherCode in 71..77 || weatherCode in 80..99) {
                return LiveWeatherCondition.RAINY
            }
            if (weatherCode in 2..48 || cloudCover >= 55) {
                return LiveWeatherCondition.CLOUDY
            }
            return LiveWeatherCondition.CLEAR
        }

        fun coordinatesForTimeZone(tzId: String): Pair<Double, Double> {
            return TIMEZONE_COORDS[tzId] ?: when {
                tzId.startsWith("America/Lima") -> -12.0464 to -77.0428
                tzId.startsWith("America/") -> -12.0464 to -77.0428
                tzId.startsWith("Europe/") -> 40.4168 to -3.7038
                tzId.startsWith("Asia/") -> 35.6762 to 139.6503
                else -> -12.0464 to -77.0428
            }
        }

        private val TIMEZONE_COORDS = mapOf(
            "America/Lima" to (-12.0464 to -77.0428),
            "America/Bogota" to (4.7110 to -74.0721),
            "America/Santiago" to (-33.4489 to -70.6693),
            "America/Argentina/Buenos_Aires" to (-34.6037 to -58.3816),
            "America/Buenos_Aires" to (-34.6037 to -58.3816),
            "America/Mexico_City" to (19.4326 to -99.1332),
            "America/Guayaquil" to (-2.1894 to -79.8891),
            "America/La_Paz" to (-16.4897 to -68.1193),
            "America/Caracas" to (10.4806 to -66.9036),
            "America/Sao_Paulo" to (-23.5505 to -46.6333),
            "America/New_York" to (40.7128 to -74.0060),
            "America/Chicago" to (41.8781 to -87.6298),
            "America/Los_Angeles" to (34.0522 to -118.2437),
            "Europe/Madrid" to (40.4168 to -3.7038),
            "Europe/London" to (51.5072 to -0.1276),
            "Europe/Paris" to (48.8566 to 2.3522),
            "Asia/Tokyo" to (35.6762 to 139.6503),
            "UTC" to (-12.0464 to -77.0428)
        )
    }
}
