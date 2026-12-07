package com.entryway.runway.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

data class LocationWeatherInfo(
    val locationLabel: String?,
    val weatherKey: String?,
    val weatherLabel: String?,
    val tempC: Int?
)

class LocationWeatherService(private val context: Context) {

    private val weatherCache = ConcurrentHashMap<String, Triple<String, String, Int>>()

    suspend fun resolveForDate(date: LocalDate, photoUri: Uri? = null): LocationWeatherInfo = withContext(Dispatchers.IO) {
        val exifCoords = photoUri?.let { readExifLatLon(it) }
        val deviceCoords = if (exifCoords == null) getLastKnownCoarseLatLon() else null
        val (lat, lon) = exifCoords ?: deviceCoords ?: (37.5665 to 126.9780)
        val hasRealCoords = exifCoords != null || deviceCoords != null

        val locLabel = if (hasRealCoords) {
            reverseGeocodeKorean(lat, lon) ?: "현관"
        } else {
            "서울"
        }

        val weather = fetchWeatherForDate(lat, lon, date)
        LocationWeatherInfo(
            locationLabel = locLabel,
            weatherKey = weather?.first,
            weatherLabel = weather?.second,
            tempC = weather?.third
        )
    }

    private fun readExifLatLon(uri: Uri): Pair<Double, Double>? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            val latLong = FloatArray(2)
            if (exif.getLatLong(latLong)) {
                latLong[0].toDouble() to latLong[1].toDouble()
            } else null
        }
    }.getOrNull()

    private fun getLastKnownCoarseLatLon(): Pair<Double, Double>? {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@runCatching null
            val providers = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
                LocationManager.GPS_PROVIDER
            )
            val loc = providers.firstNotNullOfOrNull { p ->
                runCatching { lm.getLastKnownLocation(p) }.getOrNull()
            } ?: return@runCatching null
            loc.latitude to loc.longitude
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeKorean(lat: Double, lon: Double): String? = runCatching {
        val geocoder = Geocoder(context, Locale.KOREAN)
        val list = geocoder.getFromLocation(lat, lon, 1)
        val addr = list?.firstOrNull() ?: return@runCatching null
        val admin = addr.adminArea?.replace("특별시", "")?.replace("광역시", "")?.replace("특별자치시", "")?.replace("경기도", "경기")?.trim()
        val sub = (addr.subLocality ?: addr.locality)?.trim()
        listOfNotNull(admin?.takeIf { it.isNotBlank() }, sub?.takeIf { it.isNotBlank() && it != admin })
            .distinct()
            .joinToString(" ")
            .takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun fetchWeatherForDate(lat: Double, lon: Double, date: LocalDate): Triple<String, String, Int>? {
        val cacheKey = "%.2f_%.2f_%s".format(Locale.US, lat, lon, date.toString())
        weatherCache[cacheKey]?.let { return it }

        val today = LocalDate.now()
        val useForecast = !date.isBefore(today.minusDays(4)) && !date.isAfter(today.plusDays(7))
        val host = if (useForecast) "https://api.open-meteo.com/v1/forecast" else "https://archive-api.open-meteo.com/v1/archive"
        val urlStr = "$host?latitude=$lat&longitude=$lon&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=Asia%2FSeoul&start_date=$date&end_date=$date"

        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode != 200) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val daily = JSONObject(body).optJSONObject("daily") ?: return@runCatching null
                val codes = daily.optJSONArray("weather_code") ?: return@runCatching null
                val tMaxArr = daily.optJSONArray("temperature_2m_max") ?: return@runCatching null
                val tMinArr = daily.optJSONArray("temperature_2m_min") ?: return@runCatching null
                if (codes.length() == 0) return@runCatching null

                val code = codes.optInt(0, 0)
                val tMax = tMaxArr.optDouble(0, 18.0)
                val tMin = tMinArr.optDouble(0, 12.0)
                val repTemp = ((tMax + tMin) / 2.0).roundToInt()
                val (key, label) = mapWmoCode(code)
                Triple(key, label, repTemp).also { weatherCache[cacheKey] = it }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun mapWmoCode(code: Int): Pair<String, String> = when (code) {
        0, 1 -> "sun" to "맑음"
        in 2..3, in 45..48 -> "cloud" to "흐림"
        in 71..77, 85, 86 -> "snow" to "눈"
        in 51..67, in 80..82, in 95..99 -> "rain" to "비"
        else -> "cloud" to "흐림"
    }
}
