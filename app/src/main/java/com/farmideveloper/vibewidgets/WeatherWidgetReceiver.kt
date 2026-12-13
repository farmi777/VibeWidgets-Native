package com.farmideveloper.vibewidgets

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val w = WeatherApi.fetchWeather(context.lat, context.lon)
                if (w != null) {
                    context.temperature = w.temp
                    context.weatherCode = w.code
                    context.windSpeed = w.windSpeed

                    if (context.scene != SceneType.CUSTOM &&
                        !BackgroundManager.hasBackground(context)
                    ) {
                        BackgroundManager.downloadForScene(context, context.scene, w.code)
                    }
                }
                glanceAppWidget.updateAll(context)
            } finally {
                pending.finish()
            }
        }
    }
}
