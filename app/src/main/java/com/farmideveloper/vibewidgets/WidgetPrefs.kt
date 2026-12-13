package com.farmideveloper.vibewidgets

import android.content.Context

object WidgetPrefs {
    private const val PREF = "vibe_widgets_prefs"
    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    var Context.city: String
        get() = prefs(this).getString("city", "Москва") ?: "Москва"
        set(v) { prefs(this).edit().putString("city", v).apply() }

    var Context.lat: Double
        get() = prefs(this).getFloat("lat", 55.7558f).toDouble()
        set(v) { prefs(this).edit().putFloat("lat", v.toFloat()).apply() }

    var Context.lon: Double
        get() = prefs(this).getFloat("lon", 37.6173f).toDouble()
        set(v) { prefs(this).edit().putFloat("lon", v.toFloat()).apply() }

    var Context.scene: SceneType
        get() = try {
            SceneType.valueOf(prefs(this).getString("scene", "CITY") ?: "CITY")
        } catch (e: Exception) { SceneType.CITY }
        set(v) { prefs(this).edit().putString("scene", v.name).apply() }

    var Context.temperature: Float
        get() = prefs(this).getFloat("temp", 0f)
        set(v) { prefs(this).edit().putFloat("temp", v).apply() }

    var Context.weatherCode: Int
        get() = prefs(this).getInt("wcode", 0)
        set(v) { prefs(this).edit().putInt("wcode", v).apply() }

    var Context.windSpeed: Float
        get() = prefs(this).getFloat("wind", 0f)
        set(v) { prefs(this).edit().putFloat("wind", v).apply() }

    var Context.noteText: String
        get() = prefs(this).getString("note", "Нажмите, чтобы добавить заметку")
            ?: "Нажмите, чтобы добавить заметку"
        set(v) { prefs(this).edit().putString("note", v).apply() }

    var Context.clockGlass: Boolean
        get() = prefs(this).getBoolean("clock_glass", false)
        set(v) { prefs(this).edit().putBoolean("clock_glass", v).apply() }
}
