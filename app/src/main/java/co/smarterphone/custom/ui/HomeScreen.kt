package co.smarterphone.custom.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.smarterphone.custom.data.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    settings: LauncherSettings,
    palette: LauncherPalette,
    font: FontFamily,
    apps: List<InstalledApp>,
    usage: DailyUsageSummary,
    events: List<CalendarEventItem>,
    weather: WeatherSnapshot,
    media: MediaNowPlaying,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var torchOn by remember { mutableStateOf(false) }
    var pomoRunning by remember { mutableStateOf(false) }
    var pomoLeftSec by remember { mutableStateOf(25 * 60) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
            if (pomoRunning && pomoLeftSec > 0) {
                pomoLeftSec--
                if (pomoLeftSec == 0) {
                    pomoRunning = false
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                            vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
                        } else {
                            @Suppress("DEPRECATION")
                            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                            v.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
                        }
                    }
                }
            }
        }
    }

    val battery = remember(nowMillis / 15000) { SystemRepos.batteryPercent(context) }
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val todayStr = remember(nowMillis / 60000) { LocalDate.now().toString() }

    val essentialApps = remember(settings.essentials, apps) {
        if (settings.essentials.isEmpty()) apps.take(6)
        else settings.essentials.mapNotNull { id -> apps.find { it.id == id || it.packageName == id } }
    }

    val goalMs = (settings.dailyScreenGoalMin.coerceAtLeast(15)) * 60_000L
    val budgetFrac = (usage.totalScreenMs.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f)
    val latestOnNavigate by rememberUpdatedState(onNavigate)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .pointerInput(Unit) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                    onDragEnd = {
                        if (totalDrag < -110f) latestOnNavigate("apps")
                        else if (totalDrag > 110f) latestOnNavigate("insights")
                    }
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header: Date, Weather, Battery
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateFmt.format(Date(nowMillis)).uppercase(),
                color = palette.dim,
                fontFamily = font,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val weatherText = when {
                    weather.tempC == null -> ""
                    settings.tempUnit == TempUnit.C -> "${weather.tempC.toInt()}°C"
                    settings.tempUnit == TempUnit.F -> "${weather.tempF?.toInt()}°F"
                    else -> "${weather.tempC.toInt()}°C/${weather.tempF?.toInt()}°F"
                }
                if (weatherText.isNotEmpty()) {
                    Text(weatherText, color = palette.dim, fontFamily = font, fontSize = 13.sp)
                }
                Text("BAT $battery%", color = palette.dim, fontFamily = font, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(4.dp))

        // Main Clock + Timezones
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            val tz1Clock = remember(nowMillis / 1000, settings.tz1) {
                if (settings.tz1.isBlank()) timeFmt.format(Date(nowMillis))
                else runCatching {
                    ZonedDateTime.now(ZoneId.of(settings.tz1)).format(DateTimeFormatter.ofPattern("HH:mm"))
                }.getOrDefault(timeFmt.format(Date(nowMillis)))
            }
            Text(
                text = tz1Clock,
                color = palette.ink,
                fontFamily = font,
                fontSize = 44.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onNavigate("tool_timer") }
            )
            Column(horizontalAlignment = Alignment.End) {
                listOf(settings.tz2, settings.tz3).filter { it.isNotBlank() }.forEach { z ->
                    val zTime = runCatching {
                        val city = z.substringAfterLast("/").replace("_", " ")
                        "$city ${ZonedDateTime.now(ZoneId.of(z)).format(DateTimeFormatter.ofPattern("HH:mm"))}"
                    }.getOrDefault("")
                    if (zTime.isNotEmpty()) {
                        Text(zTime, color = palette.dim, fontFamily = font, fontSize = 11.sp)
                    }
                }
                Text(
                    text = "SCREEN ${formatDurationShort(usage.totalScreenMs)} · BRK ${formatDurationShort(usage.longestBreakMs)}",
                    color = palette.dim,
                    fontFamily = font,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { onNavigate("insights") }
                )
            }
        }

        // Daily Screen-Time Budget Bar
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(3.dp))
                .clickable { onNavigate("insights") }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(budgetFrac)
                    .background(palette.accent)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Scrollable Body: Widgets + Essentials
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Active Widgets
            settings.activeWidgets.forEach { w ->
                item(key = w.name) {
                    when (w) {
                        HomeWidgetType.QUICK_STRIP -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RetroButton(
                                    label = if (torchOn) "TORCH ON" else "TORCH",
                                    palette = palette, font = font, filled = torchOn,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (SystemRepos.toggleFlashlight(context, !torchOn)) torchOn = !torchOn
                                }
                                RetroButton(
                                    label = "PAGER",
                                    palette = palette, font = font,
                                    modifier = Modifier.weight(1f)
                                ) { onNavigate("pager") }
                                RetroButton(
                                    label = "CALC",
                                    palette = palette, font = font,
                                    modifier = Modifier.weight(1f)
                                ) { onNavigate("tool_calc") }
                                RetroButton(
                                    label = "CLEAN",
                                    palette = palette, font = font,
                                    modifier = Modifier.weight(1f)
                                ) { onNavigate("cleanup") }
                            }
                        }

                        HomeWidgetType.NOW_PLAYING -> {
                            if (media.title.isNotBlank()) {
                                RetroCard(palette) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(media.title, color = palette.ink, fontFamily = font, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (media.artist.isNotBlank()) {
                                                Text(media.artist, color = palette.dim, fontFamily = font, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("⏮", color = palette.ink, fontSize = 18.sp, modifier = Modifier.clickable { LiveNotificationBus.prevTrack() }.padding(6.dp))
                                            Text(if (media.isPlaying) "⏸" else "▶", color = palette.accent, fontSize = 18.sp, modifier = Modifier.clickable { LiveNotificationBus.togglePlayPause() }.padding(6.dp))
                                            Text("⏭", color = palette.ink, fontSize = 18.sp, modifier = Modifier.clickable { LiveNotificationBus.nextTrack() }.padding(6.dp))
                                        }
                                    }
                                }
                            }
                        }

                        HomeWidgetType.POMODORO -> {
                            RetroCard(palette) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("DEEP FOCUS POMODORO", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                                        Text(
                                            String.format(Locale.getDefault(), "%02d:%02d", pomoLeftSec / 60, pomoLeftSec % 60),
                                            color = palette.ink, fontFamily = font, fontSize = 20.sp, fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        RetroButton(if (pomoRunning) "PAUSE" else "START", palette, font, filled = pomoRunning) {
                                            pomoRunning = !pomoRunning
                                        }
                                        RetroButton("RESET", palette, font) {
                                            pomoRunning = false; pomoLeftSec = 25 * 60
                                        }
                                    }
                                }
                            }
                        }

                        HomeWidgetType.CALENDAR -> {
                            RetroCard(palette) {
                                Text("TODAY'S EVENTS", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                                Spacer(Modifier.height(4.dp))
                                if (events.isEmpty()) {
                                    Text("No remaining events today.", color = palette.dim, fontFamily = font, fontSize = 12.sp)
                                } else {
                                    events.take(3).forEach { ev ->
                                        val prefix = if (ev.allDay) "ALL DAY" else timeFmt.format(Date(ev.startMs))
                                        Text("$prefix  ${ev.title}", color = palette.ink, fontFamily = font, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        HomeWidgetType.HABITS -> {
                            RetroCard(palette) {
                                Text("DAILY HABITS", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                                Spacer(Modifier.height(4.dp))
                                settings.habits.take(3).forEach { h ->
                                    val done = h.doneDate == todayStr
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val updated = settings.habits.map {
                                                    if (it.id == h.id) it.copy(doneDate = if (done) "" else todayStr) else it
                                                }
                                                onUpdateSettings(settings.copy(habits = updated))
                                            }
                                            .padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (done) "[x] ${h.name}" else "[ ] ${h.name}",
                                            color = if (done) palette.dim else palette.ink,
                                            fontFamily = font,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }

                        HomeWidgetType.CHECKLIST -> {
                            RetroCard(palette) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("CHECKLIST", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                                    Text("OPEN →", color = palette.accent, fontFamily = font, fontSize = 11.sp, modifier = Modifier.clickable { onNavigate("tool_checklist") })
                                }
                                Spacer(Modifier.height(4.dp))
                                val open = settings.checklist.filter { !it.done }.take(3)
                                if (open.isEmpty()) Text("All clear.", color = palette.dim, fontFamily = font, fontSize = 12.sp)
                                else open.forEach { c ->
                                    Text("• ${c.text}", color = palette.ink, fontFamily = font, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        HomeWidgetType.NOTES -> {
                            RetroCard(palette) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("NOTES", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                                    Text("OPEN →", color = palette.accent, fontFamily = font, fontSize = 11.sp, modifier = Modifier.clickable { onNavigate("tool_notes") })
                                }
                                val latest = settings.notes.firstOrNull()?.body?.lines()?.firstOrNull().orEmpty()
                                Text(latest.ifBlank { "Tap to write a note." }, color = palette.ink, fontFamily = font, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        HomeWidgetType.COUNTDOWN -> {
                            val today = LocalDate.now()
                            val next = settings.countdowns
                                .map { it to daysUntilCountdown(it, today) }
                                .filter { it.second >= 0 }
                                .minByOrNull { it.second }
                            RetroCard(palette) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("NEXT COUNTDOWN", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                                    Text("ALL →", color = palette.accent, fontFamily = font, fontSize = 11.sp, modifier = Modifier.clickable { onNavigate("tool_days") })
                                }
                                if (next == null) {
                                    Text("No upcoming countdowns.", color = palette.dim, fontFamily = font, fontSize = 12.sp)
                                } else {
                                    val label = if (next.second == 0L) "Today!" else "${next.second} days left"
                                    Text("${next.first.name}: $label", color = palette.ink, fontFamily = font, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Essentials Section
            item(key = "essentials_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ESSENTIALS", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                    Text(
                        "EDIT",
                        color = palette.accent,
                        fontFamily = font,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { onNavigate("apps") }
                    )
                }
            }

            if (settings.twoColumnEssentials) {
                val rows = essentialApps.chunked(2)
                items(rows.size) { idx ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows[idx].forEach { app ->
                            val label = settings.renamedApps[app.id] ?: app.label
                            RetroButton(
                                label = label,
                                palette = palette,
                                font = font,
                                modifier = Modifier.weight(1f)
                            ) { onLaunchApp(app) }
                        }
                        if (rows[idx].size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(essentialApps.size) { idx ->
                    val app = essentialApps[idx]
                    val label = settings.renamedApps[app.id] ?: app.label
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.border, RoundedCornerShape(4.dp))
                            .clickable { onLaunchApp(app) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, color = palette.ink, fontFamily = font, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text("→", color = palette.dim, fontFamily = font, fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Bottom Dock Navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.border, RoundedCornerShape(4.dp))
                .background(palette.surface)
                .padding(6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(
                "GAMES" to "games",
                "TOOLS" to "tools",
                "INSIGHTS" to "insights",
                "APPS" to "apps",
                "SET" to "settings"
            ).forEach { (label, route) ->
                Text(
                    text = label,
                    color = palette.ink,
                    fontFamily = font,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { onNavigate(route) }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
        }
    }
}
