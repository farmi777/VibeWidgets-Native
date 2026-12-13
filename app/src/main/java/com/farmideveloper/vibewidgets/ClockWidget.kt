package com.farmideveloper.vibewidgets

import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ClockWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val bg = BackgroundManager.getBackgroundFile(context)
        val glass = context.clockGlass
        val rv = RemoteViews(context.packageName, R.layout.widget_clock_text)

        val localeRu = Locale("ru")
        val dayName = SimpleDateFormat("EEEE", localeRu).format(Date())
        val dayNameCap = dayName.replaceFirstChar { it.uppercase() }
        val date = SimpleDateFormat("d MMMM", localeRu).format(Date())

        provideContent {
            ClockContent(bg.exists(), bg, glass, rv, dayNameCap, date)
        }
    }

    @Composable
    private fun ClockContent(
        hasBg: Boolean,
        bg: java.io.File,
        glass: Boolean,
        rv: RemoteViews,
        dayName: String,
        date: String
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.Center
        ) {
            if (hasBg && !glass) {
                Image(
                    provider = ImageProvider(bg),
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
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AndroidRemoteViews(
                    remoteViews = rv,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(90.dp)
                )
                Text(
                    text = dayName,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Text(
                    text = date,
                    style = TextStyle(
                        color = ColorProvider(Color(0xCCFFFFFF)),
                        fontSize = 12.sp
                    )
                )
            }
        }
    }
}
