package co.smarterphone.custom.ui

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.smarterphone.custom.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

@Composable
fun ToolsHubScreen(
    palette: LauncherPalette,
    font: FontFamily,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val tools = listOf(
        Triple("Calculator", "Big keys, last sum above answer", "tool_calc"),
        Triple("Checklist", "Simple to-do list with midnight archive", "tool_checklist"),
        Triple("Notes", "Plain memo pad, saved as you type", "tool_notes"),
        Triple("Timer & Stopwatch", "Exact alarm countdown + stopwatch", "tool_timer"),
        Triple("Days", "Countdowns to trips, birthdays, deadlines", "tool_days"),
        Triple("Unit Converter", "Offline length, weight, temp, volume", "tool_units"),
        Triple("Currency Converter", "160+ currencies, live + offline rates", "tool_currency"),
        Triple("Phone Cleanup", "Storage scanner, unused apps, vitals", "cleanup"),
        Triple("Lock Screen Studio", "12 pixel wallpapers + 1-bit photo dither", "wallpapers")
    )
    Column(
        modifier = Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()
    ) {
        RetroTopBar("TOOLS & UTILITIES", palette, font, onBack)
        LazyColumn(modifier = Modifier.weight(1f).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tools) { (title, sub, route) ->
                RetroCard(palette, Modifier.clickable { onNavigate(route) }) {
                    Text(title, color = palette.ink, fontFamily = font, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(sub, color = palette.dim, fontFamily = font, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun CalculatorScreen(palette: LauncherPalette, font: FontFamily, onBack: () -> Unit) {
    var display by remember { mutableStateOf("0") }
    var lastSum by remember { mutableStateOf("") }
    var operand by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var fresh by remember { mutableStateOf(true) }

    fun fmt(v: Double): String = if (v % 1.0 == 0.0 && v in -1e15..1e15) {
        v.toLong().toString()
    } else {
        String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
    }

    fun applyOp(a: Double, b: Double, op: String): Double? = when (op) {
        "+" -> a + b
        "-" -> a - b
        "×" -> a * b
        "÷" -> if (b == 0.0) null else a / b
        else -> b
    }

    fun press(k: String) {
        val isError = display == "Can't divide by 0"
        when (k) {
            "C" -> { display = "0"; lastSum = ""; operand = null; pendingOp = null; fresh = true }
            "±" -> {
                if (isError) { display = "0"; fresh = true }
                else display = if (display.startsWith("-")) display.drop(1) else if (display != "0") "-$display" else "0"
            }
            "⌫" -> {
                if (isError || display.length <= 1 || (display.length == 2 && display.startsWith("-"))) {
                    display = "0"; fresh = true
                } else {
                    display = display.dropLast(1)
                }
            }
            "+", "-", "×", "÷" -> {
                val cur = display.toDoubleOrNull() ?: 0.0
                if (operand != null && pendingOp != null && !fresh) {
                    val res = applyOp(operand!!, cur, pendingOp!!)
                    if (res == null) { display = "Can't divide by 0"; operand = null; pendingOp = null; fresh = true; return }
                    operand = res; display = fmt(res)
                } else operand = cur
                pendingOp = k; lastSum = "${fmt(operand!!)} $k"; fresh = true
            }
            "=" -> {
                val cur = display.toDoubleOrNull() ?: return
                val a = operand ?: return
                val op = pendingOp ?: return
                val res = applyOp(a, cur, op)
                if (res == null) { display = "Can't divide by 0" }
                else { lastSum = "${fmt(a)} $op ${fmt(cur)} ="; display = fmt(res) }
                operand = null; pendingOp = null; fresh = true
            }
            "." -> {
                if (fresh || isError) { display = "0."; fresh = false }
                else if (!display.contains(".")) display += "."
            }
            else -> {
                if (fresh || display == "0" || isError) { display = k; fresh = false }
                else if (display.length < 15) display += k
            }
        }
    }

    Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
        RetroTopBar("CALCULATOR", palette, font, onBack)
        Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.End) {
                Text(lastSum, color = palette.dim, fontFamily = font, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                Text(display, color = palette.ink, fontFamily = font, fontSize = 40.sp, fontWeight = FontWeight.SemiBold)
            }
            val grid = listOf(
                listOf("C", "±", "⌫", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "=")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                grid.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { key ->
                            val w = if (key == "0") 2f else 1f
                            RetroButton(
                                label = key, palette = palette, font = font,
                                filled = key in listOf("=", "+", "-", "×", "÷"),
                                modifier = Modifier.weight(w).height(58.dp)
                            ) { press(key) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChecklistScreen(
    settings: LauncherSettings,
    palette: LauncherPalette,
    font: FontFamily,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onBack: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    var showArchive by remember { mutableStateOf(false) }
    val today = LocalDate.now().toString()

    Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
        RetroTopBar(
            title = if (showArchive) "CHECKLIST ARCHIVE" else "CHECKLIST",
            palette = palette, font = font, onBack = onBack,
            trailing = {
                Text(
                    if (showArchive) "LIST" else "ARCHIVE",
                    color = palette.accent, fontFamily = font, fontSize = 12.sp,
                    modifier = Modifier.clickable { showArchive = !showArchive }
                )
            }
        )
        if (!showArchive) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                RetroTextField(
                    value = input,
                    onValueChange = { input = it },
                    palette = palette,
                    font = font,
                    placeholder = "Add a to-do...",
                    modifier = Modifier.weight(1f)
                )
                RetroButton("ADD", palette, font, filled = true) {
                    if (input.isNotBlank()) {
                        val item = ChecklistItem(UUID.randomUUID().toString(), input.trim())
                        onUpdateSettings(settings.copy(checklist = listOf(item) + settings.checklist))
                        input = ""
                    }
                }
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(settings.checklist, key = { it.id }) { item ->
                    Row(
                        Modifier.fillMaxWidth().background(palette.surface).border(1.dp, palette.border).padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (item.done) "[x] ${item.text}" else "[ ] ${item.text}",
                            color = if (item.done) palette.dim else palette.ink,
                            fontFamily = font, fontSize = 14.sp,
                            modifier = Modifier.weight(1f).clickable {
                                val next = settings.checklist.map {
                                    if (it.id == item.id) it.copy(done = !it.done, doneDate = if (!it.done) today else "") else it
                                }
                                onUpdateSettings(settings.copy(checklist = next))
                            }
                        )
                        Text("DEL", color = palette.dim, fontFamily = font, fontSize = 11.sp, modifier = Modifier.clickable {
                            onUpdateSettings(settings.copy(checklist = settings.checklist.filterNot { it.id == item.id }))
                        })
                    }
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(settings.checklistArchive, key = { it.id }) { item ->
                    Row(
                        Modifier.fillMaxWidth().background(palette.surface).border(1.dp, palette.border).padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.text, color = palette.dim, fontFamily = font, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text("RESTORE", color = palette.accent, fontFamily = font, fontSize = 11.sp, modifier = Modifier.clickable {
                            onUpdateSettings(settings.copy(
                                checklist = listOf(item.copy(done = false, doneDate = "")) + settings.checklist,
                                checklistArchive = settings.checklistArchive.filterNot { it.id == item.id }
                            ))
                        })
                    }
                }
            }
        }
    }
}

@Composable
fun NotesScreen(
    settings: LauncherSettings,
    palette: LauncherPalette,
    font: FontFamily,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onBack: () -> Unit
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }

    fun saveAndCloseEditor() {
        val id = editingId ?: return
        val next = if (draft.isBlank()) {
            settings.notes.filterNot { it.id == id }
        } else {
            val exists = settings.notes.any { it.id == id }
            if (exists) settings.notes.map { if (it.id == id) it.copy(body = draft, updatedAt = System.currentTimeMillis()) else it }
            else listOf(NoteItem(id, draft)) + settings.notes
        }
        onUpdateSettings(settings.copy(notes = next))
        editingId = null
    }

    BackHandler(enabled = editingId != null) {
        saveAndCloseEditor()
    }

    Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
        RetroTopBar(
            title = if (editingId == null) "NOTES" else "EDIT NOTE",
            palette = palette, font = font,
            onBack = {
                if (editingId != null) saveAndCloseEditor() else onBack()
            },
            trailing = if (editingId == null) {
                {
                    Text("+ NEW", color = palette.accent, fontFamily = font, fontSize = 12.sp, modifier = Modifier.clickable {
                        editingId = UUID.randomUUID().toString(); draft = ""
                    })
                }
            } else {
                {
                    Text("SAVE", color = palette.accent, fontFamily = font, fontSize = 12.sp, modifier = Modifier.clickable {
                        saveAndCloseEditor()
                    })
                }
            }
        )

        if (editingId != null) {
            RetroTextField(
                value = draft,
                onValueChange = { draft = it },
                palette = palette,
                font = font,
                placeholder = "First line is the title. Clear text to delete.",
                singleLine = false,
                modifier = Modifier.fillMaxSize().padding(12.dp)
            )
        } else {
            if (settings.notes.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No notes yet. Tap + NEW to write one.", color = palette.dim, fontFamily = font, fontSize = 13.sp)
                }
            } else {
                LazyColumn(Modifier.weight(1f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(settings.notes, key = { it.id }) { note ->
                        val title = note.body.lines().firstOrNull().orEmpty().ifBlank { "Untitled" }
                        RetroCard(palette, Modifier.clickable { editingId = note.id; draft = note.body }) {
                            Text(title, color = palette.ink, fontFamily = font, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            val rest = note.body.lines().drop(1).joinToString(" ").take(80)
                            if (rest.isNotBlank()) Text(rest, color = palette.dim, fontFamily = font, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimerStopwatchScreen(palette: LauncherPalette, font: FontFamily, onBack: () -> Unit) {
    val context = LocalContext.current
    var timerSec by remember { mutableStateOf(300) }
    var timerRunning by remember { mutableStateOf(false) }
    var swBaseMs by remember { mutableStateOf(0L) }
    var swStartMs by remember { mutableStateOf(0L) }
    var swDisplayMs by remember { mutableStateOf(0L) }
    var swRunning by remember { mutableStateOf(false) }

    fun alarmPendingIntent(): PendingIntent {
        val intent = Intent(context, TimerAlarmReceiver::class.java).putExtra("label", "Countdown complete!")
        return PendingIntent.getBroadcast(context, 42, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun scheduleAlarm(seconds: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmPendingIntent()
        val triggerAt = System.currentTimeMillis() + seconds * 1000L
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    fun cancelAlarm() {
        runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(alarmPendingIntent())
        }
    }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSec > 0) {
            delay(1000L)
            timerSec--
            if (timerSec == 0) timerRunning = false
        }
    }

    LaunchedEffect(swRunning) {
        if (swRunning) {
            swStartMs = System.currentTimeMillis()
            while (swRunning) {
                swDisplayMs = swBaseMs + (System.currentTimeMillis() - swStartMs)
                delay(50L)
            }
        }
    }

    Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
        RetroTopBar("TIMER & STOPWATCH", palette, font, onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            RetroCard(palette) {
                Text("COUNTDOWN TIMER", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    String.format(Locale.getDefault(), "%02d:%02d", timerSec / 60, timerSec % 60),
                    color = palette.ink, fontFamily = font, fontSize = 40.sp, fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RetroButton("+1m", palette, font) { timerSec += 60; if (timerRunning) scheduleAlarm(timerSec) }
                    RetroButton("+5m", palette, font) { timerSec += 300; if (timerRunning) scheduleAlarm(timerSec) }
                    RetroButton("+10m", palette, font) { timerSec += 600; if (timerRunning) scheduleAlarm(timerSec) }
                    RetroButton("RESET", palette, font) { cancelAlarm(); timerRunning = false; timerSec = 0 }
                }
                Spacer(Modifier.height(8.dp))
                RetroButton(if (timerRunning) "PAUSE TIMER" else "START TIMER", palette, font, filled = true, modifier = Modifier.fillMaxWidth()) {
                    if (timerRunning) {
                        cancelAlarm()
                        timerRunning = false
                    } else if (timerSec > 0) {
                        scheduleAlarm(timerSec)
                        timerRunning = true
                    }
                }
            }

            RetroCard(palette) {
                Text("STOPWATCH", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                val totalSec = swDisplayMs / 1000
                val tenths = (swDisplayMs % 1000) / 100
                Text(
                    String.format(Locale.getDefault(), "%02d:%02d.%d", totalSec / 60, totalSec % 60, tenths),
                    color = palette.ink, fontFamily = font, fontSize = 36.sp, fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetroButton(if (swRunning) "STOP" else "START", palette, font, filled = true, modifier = Modifier.weight(1f)) {
                        if (swRunning) {
                            swBaseMs = swDisplayMs
                            swRunning = false
                        } else {
                            swRunning = true
                        }
                    }
                    RetroButton("RESET", palette, font, modifier = Modifier.weight(1f)) {
                        swRunning = false; swBaseMs = 0L; swDisplayMs = 0L
                    }
                }
            }
        }
    }
}

@Composable
fun DaysScreen(
    settings: LauncherSettings,
    palette: LauncherPalette,
    font: FontFamily,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var daysAhead by remember { mutableStateOf("30") }
    var yearly by remember { mutableStateOf(false) }
    val todayDate = LocalDate.now()
    val today = todayDate.toEpochDay()

    Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
        RetroTopBar("DAYS COUNTDOWNS", palette, font, onBack)
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroTextField(
                    value = name,
                    onValueChange = { name = it },
                    palette = palette,
                    font = font,
                    placeholder = "Event name",
                    modifier = Modifier.weight(2f)
                )
                RetroTextField(
                    value = daysAhead,
                    onValueChange = { daysAhead = it.filter { ch -> ch.isDigit() } },
                    palette = palette,
                    font = font,
                    placeholder = "Days",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroButton(if (yearly) "EVERY YEAR: ON" else "EVERY YEAR: OFF", palette, font, filled = yearly, modifier = Modifier.weight(1f)) { yearly = !yearly }
                RetroButton("ADD COUNTDOWN", palette, font, filled = true, modifier = Modifier.weight(1f)) {
                    val d = daysAhead.toLongOrNull() ?: return@RetroButton
                    if (name.isNotBlank() && settings.countdowns.size < 50) {
                        val item = CountdownItem(UUID.randomUUID().toString(), name.trim(), today + d, yearly)
                        onUpdateSettings(settings.copy(countdowns = (settings.countdowns + item).sortedBy { daysUntilCountdown(it, todayDate) }))
                        name = ""
                    }
                }
            }
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(settings.countdowns, key = { it.id }) { item ->
                val diff = daysUntilCountdown(item, todayDate)
                Row(
                    Modifier.fillMaxWidth().background(palette.surface).border(1.dp, palette.border).padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.name, color = palette.ink, fontFamily = font, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        val yearlyTag = if (item.yearly) " · Yearly" else ""
                        val diffLabel = when {
                            diff == 0L -> "Today!"
                            diff > 0 -> "$diff days to go"
                            else -> "${-diff} days ago"
                        }
                        Text("$diffLabel$yearlyTag", color = palette.accent, fontFamily = font, fontSize = 12.sp)
                    }
                    Text("DEL", color = palette.dim, fontFamily = font, fontSize = 11.sp, modifier = Modifier.clickable {
                        onUpdateSettings(settings.copy(countdowns = settings.countdowns.filterNot { it.id == item.id }))
                    })
                }
            }
        }
    }
}

@Composable
fun UnitConverterScreen(palette: LauncherPalette, font: FontFamily, onBack: () -> Unit) {
    var category by remember { mutableStateOf(0) }
    var input by remember { mutableStateOf("1") }
    val cats = listOf("Length (km ↔ mi)", "Weight (kg ↔ lb)", "Temp (°C ↔ °F)", "Volume (L ↔ gal)")
    val v = input.toDoubleOrNull() ?: 0.0
    val outText = when (category) {
        0 -> String.format(Locale.getDefault(), "%.3f km = %.3f mi\n%.3f mi = %.3f km", v, v * 0.621371, v, v * 1.60934)
        1 -> String.format(Locale.getDefault(), "%.3f kg = %.3f lb\n%.3f lb = %.3f kg", v, v * 2.20462, v, v * 0.453592)
        2 -> String.format(Locale.getDefault(), "%.1f °C = %.1f °F\n%.1f °F = %.1f °C", v, v * 9.0 / 5.0 + 32.0, v, (v - 32.0) * 5.0 / 9.0)
        else -> String.format(Locale.getDefault(), "%.3f L = %.3f gal (US)\n%.3f gal = %.3f L", v, v * 0.264172, v, v * 3.78541)
    }

    Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
        RetroTopBar("UNIT CONVERTER (OFFLINE)", palette, font, onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            cats.forEachIndexed { idx, label ->
                RetroButton(label, palette, font, filled = category == idx, modifier = Modifier.fillMaxWidth()) { category = idx }
            }
            RetroTextField(
                value = input,
                onValueChange = { input = it },
                palette = palette,
                font = font,
                label = "Value",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            RetroCard(palette) {
                Text(outText, color = palette.ink, fontFamily = font, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun CurrencyConverterScreen(palette: LauncherPalette, font: FontFamily, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var rates by remember { mutableStateOf(SystemRepos.offlineCurrencyRates) }
    var liveStatus by remember { mutableStateOf("Offline bundled rates") }
    var fromCode by remember { mutableStateOf("USD") }
    var toCode by remember { mutableStateOf("LKR") }
    var amount by remember { mutableStateOf("100") }
    var codeSearch by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val (r, isLive) = SystemRepos.fetchCurrencyRates()
        rates = r
        liveStatus = if (isLive) "Live rates synced (${r.size} currencies)" else "Offline bundled rates (${r.size})"
    }

    val amt = amount.toDoubleOrNull() ?: 0.0
    val fromRate = rates[fromCode] ?: 1.0
    val toRate = rates[toCode] ?: 1.0
    val converted = (amt / fromRate) * toRate
    val quickCodes = listOf("USD", "LKR", "EUR", "GBP", "INR", "JPY", "AUD", "SGD", "AED", "CAD")
    val matchingCodes = remember(rates, codeSearch) {
        val q = codeSearch.trim().uppercase()
        if (q.isEmpty()) emptyList()
        else rates.keys.filter { it.contains(q) }.sorted().take(6)
    }

    Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
        RetroTopBar("CURRENCY CONVERTER", palette, font, onBack)
        LazyColumn(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(liveStatus, color = palette.dim, fontFamily = font, fontSize = 12.sp) }
            item {
                RetroTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    palette = palette,
                    font = font,
                    label = "Amount in $fromCode",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                RetroCard(palette) {
                    Text(
                        String.format(Locale.getDefault(), "%.2f %s = %.2f %s", amt, fromCode, converted, toCode),
                        color = palette.ink, fontFamily = font, fontSize = 20.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetroButton("SWAP $fromCode ↔ $toCode", palette, font, filled = true, modifier = Modifier.weight(1f)) {
                        val tmp = fromCode; fromCode = toCode; toCode = tmp
                    }
                    RetroButton("REFRESH", palette, font) {
                        scope.launch {
                            val (r, ok) = SystemRepos.fetchCurrencyRates()
                            rates = r; liveStatus = if (ok) "Live rates synced (${r.size} currencies)" else "Offline bundled rates"
                        }
                    }
                }
            }
            item {
                RetroTextField(
                    value = codeSearch,
                    onValueChange = { codeSearch = it.take(6) },
                    palette = palette,
                    font = font,
                    placeholder = "Search any code (e.g. CHF, BRL, ZAR)...",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (matchingCodes.isNotEmpty()) {
                items(matchingCodes, key = { it }) { code ->
                    Row(
                        Modifier.fillMaxWidth().background(palette.surface).border(1.dp, palette.border).padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(code, color = palette.ink, fontFamily = font, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RetroButton("SET FROM", palette, font, filled = fromCode == code) { fromCode = code; codeSearch = "" }
                            RetroButton("SET TO", palette, font, filled = toCode == code) { toCode = code; codeSearch = "" }
                        }
                    }
                }
            }
            item { Text("FROM CURRENCY", color = palette.dim, fontFamily = font, fontSize = 11.sp) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    quickCodes.chunked(5).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { c -> RetroButton(c, palette, font, filled = fromCode == c, modifier = Modifier.weight(1f)) { fromCode = c } }
                        }
                    }
                }
            }
            item { Text("TO CURRENCY", color = palette.dim, fontFamily = font, fontSize = 11.sp) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    quickCodes.chunked(5).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { c -> RetroButton(c, palette, font, filled = toCode == c, modifier = Modifier.weight(1f)) { toCode = c } }
                        }
                    }
                }
            }
        }
    }
}
