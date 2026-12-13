package com.farmideveloper.vibewidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

enum class SceneType { CITY, VILLAGE, CUSTOM }

object BackgroundManager {

    private const val FILE_NAME = "bg.jpg"

    fun getBackgroundFile(context: Context): File =
        File(context.applicationContext.cacheDir, FILE_NAME)

    fun hasBackground(context: Context): Boolean = getBackgroundFile(context).exists()

    /** Возвращает реальный HD-URL Unsplash под сцену и код погоды. */
    private fun urlFor(scene: SceneType, weatherCode: Int): String? {
        val rain = weatherCode in listOf(
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99
        )
        val snow = weatherCode in listOf(71, 73, 75, 77, 85, 86)

        return when (scene) {
            SceneType.CITY -> when {
                // Мокрый мегаполис, дождь
                snow -> "https://images.unsplash.com/photo-1516110833967-0b5716ca1387?w=1080&q=80"
                rain -> "https://images.unsplash.com/photo-1519692933481-e162a57d6721?w=1080&q=80"
                else -> "https://images.unsplash.com/photo-1449824913935-59a10b8d2000?w=1080&q=80"
            }
            SceneType.VILLAGE -> when {
                // Деревенский пейзаж
                snow -> "https://images.unsplash.com/photo-1418985991508-e47386d96a71?w=1080&q=80"
                rain -> "https://images.unsplash.com/photo-1518022525094-218670c9b745?w=1080&q=80"
                else -> "https://images.unsplash.com/photo-1500382017468-9049fed747ef?w=1080&q=80"
            }
            SceneType.CUSTOM -> null
        }
    }

    suspend fun downloadForScene(
        context: Context,
        scene: SceneType,
        weatherCode: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val url = urlFor(scene, weatherCode) ?: return@withContext false
        try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 25000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (VibeWidgets)")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) {
                conn.disconnect(); return@withContext false
            }
            val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
            conn.disconnect()
            if (bmp == null) return@withContext false

            saveBitmap(context, bmp)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun saveUserImage(context: Context, uri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: return@withContext false
                val src = input.use { BitmapFactory.decodeStream(it) }
                    ?: return@withContext false
                val maxW = 1440
                val scaled = if (src.width > maxW) {
                    val ratio = maxW.toFloat() / src.width
                    Bitmap.createScaledBitmap(
                        src, maxW, (src.height * ratio).toInt(), true
                    )
                } else src
                saveBitmap(context, scaled)
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }

    private fun saveBitmap(context: Context, bmp: Bitmap): Boolean = try {
        getBackgroundFile(context).outputStream().use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
