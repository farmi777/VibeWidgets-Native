package com.farmideveloper.vibewidgets

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class GeoResult(
    val name: String,
    val lat: Double,
    val lon: Double,
    val country: String
)

data class WeatherData(
    val temp: Float,
    val windSpeed: Float,
    val code: Int
)

object WeatherApi {

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("User-Agent", "VibeWidgets/1.0")
        }
        conn.connect()
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        return body
    }

    suspend fun searchCity(query: String): GeoResult? = withContext(Dispatchers.IO) {
        try {
            val q = URLEncoder.encode(query, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=ru&format=json"
            val json = JSONObject(httpGet(url))
            val results = json.optJSONArray("results") ?: return@withContext null
            if (results.length() == 0) return@withContext null
            val first = results.getJSONObject(0)
            GeoResult(
                name = first.getString("name"),
                lat = first.getDouble("latitude"),
                lon = first.getDouble("longitude"),
                country = first.optString("country", "")
            )
        } catch (e: Exception) {
            e.printStackTrace(); null
        }
    }

    suspend fun fetchWeather(lat: Double, lon: Double): WeatherData? =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.open-meteo.com/v1/forecast" +
                        "?latitude=$lat&longitude=$lon" +
                        "&current=temperature_2m,weather_code,wind_speed_10m" +
                        "&wind_speed_unit=ms"
                val json = JSONObject(httpGet(url))
                val current = json.getJSONObject("current")
                WeatherData(
                    temp = current.getDouble("temperature_2m").toFloat(),
                    windSpeed = current.getDouble("wind_speed_10m").toFloat(),
                    code = current.getInt("weather_code")
                )
            } catch (e: Exception) {
                e.printStackTrace(); null
            }
        }

    fun weatherDescription(code: Int): String = when (code) {
        0 -> "Ясно"
        1 -> "Преимущественно ясно"
        2 -> "Переменная облачность"
        3 -> "Пасмурно"
        45, 48 -> "Туман"
        51, 53, 55 -> "Морось"
        56, 57 -> "Ледяная морось"
        61 -> "Небольшой дождь"
        63 -> "Дождь"
        65 -> "Сильный дождь"
        66, 67 -> "Ледяной дождь"
        71 -> "Небольшой снег"
        73 -> "Снег"
        75 -> "Сильный снег"
        77 -> "Снежная крупа"
        80, 81, 82 -> "Ливень"
        85, 86 -> "Снегопад"
        95 -> "Гроза"
        96, 99 -> "Гроза с градом"
        else -> "Погода"
    }

    fun isSnow(code: Int) = code in listOf(71, 73, 75, 77, 85, 86)
    fun isRain(code: Int) = code in listOf(
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99
    )
}
