package com.farmideveloper.vibewidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class WeatherWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val bg = BackgroundManager.getBackgroundFile(context)
        val bitmap: Bitmap? = if (bg.exists()) {
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeFile(bg.absolutePath, opts)
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }

        val city = context.city
        val temp = context.temperature.toInt()
        val code = context.weatherCode
        val wind = context.windSpeed
        val desc = WeatherApi.weatherDescription(code)

        provideContent {
            WeatherContent(bitmap, city, temp, desc, wind)
        }
    }

    @Composable
    private fun WeatherContent(
        bitmap: Bitmap?,
        city: String,
        temp: Int,
        desc: String,
        wind: Float
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.BottomStart
        ) {
            if (bitmap != null) {
                Image(
                    provider = ImageProvider(bitmap),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = GlanceModifier.fillMaxSize()
                )
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color(0x66000000))
                ) {}
            } else {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color(0xE61E2228))
                ) {}
            }

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalAlignment = Alignment.Vertical.Bottom
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = city,
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = "↻",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .clickable(actionRunCallback<RefreshWeatherAction>())
                    )
                }

                Row(
                    verticalAlignment = Alignment.Vertical.Bottom
                ) {
                    Text(
                        text = "${temp}°",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.padding(bottom = 6.dp)) {
                        Text(
                            text = desc,
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Text(
                            text = "Ветер ${"%.1f".format(wind)} м/с",
                            style = TextStyle(
                                color = ColorProvider(Color(0xCCFFFFFF)),
                                fontSize = 11.sp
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
            if (context.scene != SceneType.CUSTOM) {
                BackgroundManager.downloadForScene(context, context.scene, w.code)
            }
        }
        WeatherWidget().updateAll(context)
        ClockWidget().updateAll(context)
    }
}
