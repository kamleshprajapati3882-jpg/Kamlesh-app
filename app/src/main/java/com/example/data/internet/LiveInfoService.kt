package com.example.data.internet

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LiveWeatherReport(
    val city: String,
    val temperatureC: Double,
    val windKmh: Double,
    val humidityPct: Int,
    val fetchedAt: String,
    val isLive: Boolean
)

data class LiveCurrencyReport(
    val base: String,
    val rates: Map<String, Double>,
    val fetchedAt: String,
    val isLive: Boolean
)

object LiveInfoService {

    suspend fun fetchFreeWeather(city: String): Result<LiveWeatherReport> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = java.net.URLEncoder.encode(city.trim(), "UTF-8")
            val geoJson = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1")
            val results = JSONObject(geoJson).optJSONArray("results")
                ?: error("City '$city' not found.")
            if (results.length() == 0) error("City '$city' not found.")
            val top = results.getJSONObject(0)
            val lat = top.getDouble("latitude")
            val lon = top.getDouble("longitude")
            val label = buildString {
                append(top.optString("name", city))
                val country = top.optString("country", "")
                if (country.isNotBlank()) append(", $country")
            }

            val wxJson = httpGet(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,wind_speed_10m"
            )
            val current = JSONObject(wxJson).getJSONObject("current")
            val stamp = SimpleDateFormat("HH:mm dd MMM", Locale.getDefault()).format(Date())
            LiveWeatherReport(
                city = label,
                temperatureC = current.optDouble("temperature_2m", 0.0),
                windKmh = current.optDouble("wind_speed_10m", 0.0),
                humidityPct = current.optInt("relative_humidity_2m", 0),
                fetchedAt = stamp,
                isLive = true
            )
        }
    }

    suspend fun fetchFreeCurrencyRates(base: String = "USD"): Result<LiveCurrencyReport> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeBase = base.trim().uppercase().take(3)
                val body = httpGet("https://open.er-api.com/v6/latest/$safeBase")
                val json = JSONObject(body)
                val ratesObj = json.getJSONObject("rates")
                val picked = listOf("INR", "USD", "EUR", "GBP", "AED", "JPY")
                val map = LinkedHashMap<String, Double>()
                picked.forEach { code ->
                    if (ratesObj.has(code)) map[code] = ratesObj.getDouble(code)
                }
                val stamp = SimpleDateFormat("HH:mm dd MMM", Locale.getDefault()).format(Date())
                LiveCurrencyReport(base = safeBase, rates = map, fetchedAt = stamp, isLive = true)
            }
        }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code from free public source")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
