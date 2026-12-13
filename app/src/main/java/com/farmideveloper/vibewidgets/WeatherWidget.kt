package com.farmideveloper.vibewidgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionCallback
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Arrangement
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class WeatherWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val city = context.city
        val temp = context.temperature
        val code = context.weatherCode
        val wind = context.windSpeed
        val bg = BackgroundManager.getBackgroundFile(context)

        provideContent {
            WeatherContent(city, temp, code, wind, bg.exists(), bg)
        }
    }

    @Composable
    private fun WeatherContent(
        city: String,
        temp: Float,
        code: Int,
        wind: Float,
        hasBg: Boolean,
        bg: java.io.File
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.Center
        ) {
            if (hasBg) {
                Image(
                    provider = ImageProvider(bg),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = GlanceModifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color(0xFF1E2630))
                ) {}
            }
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
            ) {}

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = city,
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Box(
                        modifier = GlanceModifier
                            .size(32.dp)
                            .cornerRadius(16.dp)
                            .background(Color(0x55000000))
                            .clickable(actionRunCallback<RefreshWeatherAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⟳",
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 18.sp
                            )
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${temp.toInt()}°",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.size(12.dp))
                    Column {
                        Text(
                            text = WeatherApi.weatherDescription(code),
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 14.sp
                            )
                        )
                        Text(
                            text = "Ветер ${"%.1f".format(wind)} м/с",
                            style = TextStyle(
                                color = ColorProvider(Color(0xCCFFFFFF)),
                                fontSize = 12.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

class RefreshWeatherAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val w = WeatherApi.fetchWeather(context.lat, context.lon)
        if (w != null) {
            context.temperature = w.temp
            context.weatherCode = w.code
            context.windSpeed = w.windSpeed

            // Обновляем фон, если сцена не кастомная
            if (context.scene != SceneType.CUSTOM) {
                BackgroundManager.downloadForScene(context, context.scene, w.code)
            }
        }
        WeatherWidget().updateAll(context)
        ClockWidget().updateAll(context)
    }
}
