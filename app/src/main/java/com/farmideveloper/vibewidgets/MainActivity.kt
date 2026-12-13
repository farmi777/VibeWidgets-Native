package com.farmideveloper.vibewidgets

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val openNote = intent?.getStringExtra("open") == "note"

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF0E1116),
                    surface = Color(0xFF161A20),
                    primary = Color(0xFF6EA8FF),
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                VibeScreen(openNote)
            }
        }
    }
}

private data class Drop(
    val x: Float,          // 0..1
    val startY: Float,     // 0..1
    val speed: Float,      // 0.6..1.6
    val size: Float,       // толщина / радиус
    val alpha: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibeScreen(openNote: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var city by rememberSaveable { mutableStateOf(context.city) }
    var scene by rememberSaveable { mutableStateOf(context.scene) }
    var temperature by rememberSaveable { mutableStateOf(context.temperature) }
    var weatherCode by rememberSaveable { mutableStateOf(context.weatherCode) }
    var wind by rememberSaveable { mutableStateOf(context.windSpeed) }
    var note by rememberSaveable { mutableStateOf(context.noteText) }
    var cityQuery by rememberSaveable { mutableStateOf("") }
    var showNoteDialog by rememberSaveable { mutableStateOf(openNote) }
    var busy by remember { mutableStateOf(false) }
    var bgVersion by remember { mutableStateOf(0L) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Загрузка изображения галереи
    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                val ok = BackgroundManager.saveUserImage(context, uri)
                if (ok) {
                    context.scene = SceneType.CUSTOM
                    scene = SceneType.CUSTOM
                    bgVersion = System.currentTimeMillis()
                    refreshAllWidgets(context)
                } else {
                    errorMsg = "Не удалось сохранить фото"
                }
                busy = false
            }
        }
    }

    // Загружаем фон, если его нет
    LaunchedEffect(Unit) {
        if (!BackgroundManager.hasBackground(context)) {
            busy = true
            if (scene != SceneType.CUSTOM) {
                BackgroundManager.downloadForScene(context, scene, weatherCode)
            }
            busy = false
            bgVersion = System.currentTimeMillis()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1116))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- Заголовок ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Vibe Widgets",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Живые виджеты с атмосферными пейзажами",
                    color = Color(0xFF98A2B3),
                    fontSize = 12.sp
                )
            }
            IconButton(onClick = {
                scope.launch {
                    busy = true
                    refreshWeather(context) {
                        temperature = context.temperature
                        weatherCode = context.weatherCode
                        wind = context.windSpeed
                        city = context.city
                    }
                    if (scene != SceneType.CUSTOM) {
                        BackgroundManager.downloadForScene(context, scene, weatherCode)
                    }
                    bgVersion = System.currentTimeMillis()
                    refreshAllWidgets(context)
                    busy = false
                }
            }) {
                Icon(Icons.Default.Refresh, null, tint = Color.White)
            }
        }

        // --- Превью с живым эффектом ---
        PreviewCard(
            bgVersion = bgVersion,
            isSnow = WeatherApi.isSnow(weatherCode),
            isRain = WeatherApi.isRain(weatherCode),
            city = city,
            temperature = temperature,
            weatherCode = weatherCode,
            wind = wind
        )

        if (busy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF6EA8FF)
            )
        }

        errorMsg?.let {
            Text(it, color = Color(0xFFFF6E6E), fontSize = 12.sp)
        }

        // --- Поиск города ---
        SectionTitle("Город")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = cityQuery,
                onValueChange = { cityQuery = it },
                placeholder = { Text("Москва, Сочи, Тверь…") },
                leadingIcon = { Icon(Icons.Default.LocationOn, null) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF6EA8FF),
                    unfocusedBorderColor = Color(0xFF2A303A)
                )
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                scope.launch {
                    if (cityQuery.isBlank()) return@launch
                    busy = true
                    errorMsg = null
                    val geo = WeatherApi.searchCity(cityQuery)
                    if (geo == null) {
                        errorMsg = "Город не найден"
                    } else {
                        context.city = geo.name
                        context.lat = geo.lat
                        context.lon = geo.lon
                        city = geo.name

                        val w = WeatherApi.fetchWeather(geo.lat, geo.lon)
                        if (w != null) {
                            context.temperature = w.temp
                            context.weatherCode = w.code
                            context.windSpeed = w.windSpeed
                            temperature = w.temp
                            weatherCode = w.code
                            wind = w.windSpeed

                            if (scene != SceneType.CUSTOM) {
                                BackgroundManager.downloadForScene(
                                    context, scene, w.code
                                )
                                bgVersion = System.currentTimeMillis()
                            }
                        }
                        refreshAllWidgets(context)
                    }
                    busy = false
                }
            }, colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF6EA8FF),
                contentColor = Color.Black
            )) {
                Text("Найти")
            }
        }

        // --- Выбор сцены ---
        SectionTitle("Сцена")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SceneChip(
                label = "🏙 Мегаполис",
                selected = scene == SceneType.CITY,
                modifier = Modifier.weight(1f)
            ) {
                scope.launch {
                    scene = SceneType.CITY
                    context.scene = SceneType.CITY
                    busy = true
                    BackgroundManager.downloadForScene(context, SceneType.CITY, weatherCode)
                    bgVersion = System.currentTimeMillis()
                    refreshAllWidgets(context)
                    busy = false
                }
            }
            SceneChip(
                label = "🌿 Деревня",
                selected = scene == SceneType.VILLAGE,
                modifier = Modifier.weight(1f)
            ) {
                scope.launch {
                    scene = SceneType.VILLAGE
                    context.scene = SceneType.VILLAGE
                    busy = true
                    BackgroundManager.downloadForScene(context, SceneType.VILLAGE, weatherCode)
                    bgVersion = System.currentTimeMillis()
                    refreshAllWidgets(context)
                    busy = false
                }
            }
        }
        SceneChip(
            label = "📷 Своё фото из галереи",
            selected = scene == SceneType.CUSTOM,
            modifier = Modifier.fillMaxWidth()
        ) {
            pickImage.launch("image/*")
        }

        // --- Виджет Часов: матовое стекло ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF161A20))
                .clickable {
                    val v = !context.clockGlass
                    context.clockGlass = v
                    scope.launch { refreshAllWidgets(context) }
                }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Матовое стекло для часов", color = Color.White, fontSize = 14.sp)
                Text(
                    "Если выключено — HD-пейзаж на фоне",
                    color = Color(0xFF98A2B3), fontSize = 11.sp
                )
            }
            Switch(
                checked = false,
                onCheckedChange = { },
                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF6EA8FF))
            )
        }

        // --- Заметка ---
        SectionTitle("Заметка")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF161A20))
                .clickable { showNoteDialog = true }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Edit, null, tint = Color(0xFF6EA8FF))
            Spacer(Modifier.width(12.dp))
            Text(
                note,
                color = Color.White,
                fontSize = 14.sp,
                maxLines = 3
            )
        }

        Spacer(Modifier.height(12.dp))

        // --- Футер ---
        Text(
            "by @farmideveloper",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            color = Color(0xFF6A7383),
            fontSize = 12.sp
        )
    }

    if (showNoteDialog) {
        var text by remember { mutableStateOf(note) }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Заметка для виджета") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    placeholder = { Text("Например: купить молоко, полить цветы…") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    context.noteText = text
                    note = text
                    showNoteDialog = false
                    scope.launch { refreshAllWidgets(context) }
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        color = Color(0xFF98A2B3),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun SceneChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0xFF2A3A55) else Color(0xFF161A20))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF6EA8FF) else Color(0xFFD6DCE6),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun PreviewCard(
    bgVersion: Long,
    isSnow: Boolean,
    isRain: Boolean,
    city: String,
    temperature: Float,
    weatherCode: Int,
    wind: Float
) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(bgVersion) {
        bitmap = withContext(Dispatchers.IO) {
            val f = BackgroundManager.getBackgroundFile(context)
            if (!f.exists()) return@withContext null
            try {
                BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
            } catch (e: Exception) { null }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF1E2630))
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x33000000), Color(0x99000000))
                    )
                )
        )

        // Плавный дождь / снег
        WeatherEffect(
            modifier = Modifier.fillMaxSize(),
            isSnow = isSnow,
            isRain = isRain
        )

        // Текст поверх
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                city,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "${temperature.toInt()}°",
                    color = Color.White,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.padding(bottom = 12.dp)) {
                    Text(
                        WeatherApi.weatherDescription(weatherCode),
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Text(
                        "Ветер ${"%.1f".format(wind)} м/с",
                        color = Color(0xCCFFFFFF),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherEffect(
    modifier: Modifier,
    isSnow: Boolean,
    isRain: Boolean
) {
    if (!isSnow && !isRain) {
        // лёгкая дымка для настроения
        return
    }

    val drops = remember(isSnow) {
        val count = if (isSnow) 55 else 110
        List(count) {
            Drop(
                x = Random.nextFloat(),
                startY = Random.nextFloat(),
                speed = 0.6f + Random.nextFloat() * 1.0f,
                size = if (isSnow) 1.2f + Random.nextFloat() * 2.5f
                       else 0.8f + Random.nextFloat() * 1.4f,
                alpha = 0.25f + Random.nextFloat() * 0.5f
            )
        }
    }

    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var lastFrame = 0L
        while (true) {
            androidx.compose.runtime.withFrameMillis { frame ->
                if (lastFrame == 0L) lastFrame = frame
                elapsed += frame - lastFrame
                lastFrame = frame
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = elapsed / 1000f

        drops.forEach { d ->
            if (isSnow) {
                val y = ((d.startY * h) + t * 70f * d.speed) % h
                val sway = sin(t * 1.4f * d.speed + d.x * 8f) * 14f
                drawCircle(
                    color = Color.White.copy(alpha = d.alpha),
                    radius = d.size * 1.7f,
                    center = Offset(d.x * w + sway, y)
                )
            } else {
                val fallSpeed = 900f * d.speed
                val y = ((d.startY * (h + 120f)) + t * fallSpeed) % (h + 120f) - 40f
                val len = 30f * d.speed + 10f
                drawLine(
                    color = Color(0xFFB8D4FF).copy(alpha = d.alpha * 0.7f),
                    start = Offset(d.x * w, y),
                    end = Offset(d.x * w, y + len),
                    strokeWidth = d.size,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private suspend fun refreshWeather(
    context: android.content.Context,
    onDone: () -> Unit
) {
    val w = WeatherApi.fetchWeather(context.lat, context.lon) ?: return
    context.temperature = w.temp
    context.weatherCode = w.code
    context.windSpeed = w.windSpeed
    onDone()
}

private suspend fun refreshAllWidgets(context: android.content.Context) {
    WeatherWidget().updateAll(context)
    ClockWidget().updateAll(context)
    NoteWidget().updateAll(context)
}
