package co.smarterphone.custom.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.smarterphone.custom.data.*

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    store: PrefsStore,
    palette: LauncherPalette,
    font: FontFamily,
    cities: List<CityZone>,
    resumeTick: Int = 0,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var tab by remember { mutableStateOf(0) }
    var cityQuery by remember { mutableStateOf("") }
    var backupMsg by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }

    val isDefaultHome = remember(resumeTick) { SystemRepos.isDefaultHomeLauncher(context) }
    val hasUsage = remember(resumeTick) { SystemRepos.hasUsageAccess(context) }
    val hasNotif = remember(resumeTick) { SystemRepos.hasNotificationAccess(context) }

    Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
        RetroTopBar("SETTINGS", palette, font, onBack)

        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("SCREEN", "HOME", "FOCUS", "PHONE").forEachIndexed { idx, label ->
                RetroButton(label, palette, font, filled = tab == idx, modifier = Modifier.weight(1f)) { tab = idx }
            }
        }

        LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (tab) {
                0 -> {
                    // SCREEN & THEME STUDIO
                    item {
                        RetroCard(palette) {
                            Text("DISPLAY OPTIONS", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RetroButton(if (settings.darkMode) "DARK: ON" else "DARK: OFF", palette, font, filled = settings.darkMode, modifier = Modifier.weight(1f)) {
                                    onUpdateSettings(settings.copy(darkMode = !settings.darkMode))
                                }
                                RetroButton(if (settings.highContrast) "CONTRAST: HIGH" else "CONTRAST: NORM", palette, font, filled = settings.highContrast, modifier = Modifier.weight(1f)) {
                                    onUpdateSettings(settings.copy(highContrast = !settings.highContrast))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RetroButton(if (settings.hideStatusBar) "STATUS BAR: HIDE" else "STATUS BAR: SHOW", palette, font, filled = settings.hideStatusBar, modifier = Modifier.weight(1f)) {
                                    onUpdateSettings(settings.copy(hideStatusBar = !settings.hideStatusBar))
                                }
                                RetroButton("LOCK WALLPAPERS", palette, font, modifier = Modifier.weight(1f)) {
                                    onNavigate("wallpapers")
                                }
                            }
                        }
                    }

                    item {
                        RetroCard(palette) {
                            Text("TYPOGRAPHY", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            LauncherFontId.entries.chunked(2).forEach { pair ->
                                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    pair.forEach { f ->
                                        RetroButton(f.title, palette, font, filled = settings.fontId == f, modifier = Modifier.weight(1f)) {
                                            onUpdateSettings(settings.copy(fontId = f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        RetroCard(palette) {
                            Text("ALL THEMES", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            LauncherThemeId.entries.forEach { t ->
                                Row(
                                    Modifier.fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .background(if (settings.themeId == t) palette.accent else palette.paper)
                                        .border(1.dp, palette.border)
                                        .clickable { onUpdateSettings(settings.copy(themeId = t)) }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(t.title, color = if (settings.themeId == t) palette.onAccent else palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(t.blurb, color = if (settings.themeId == t) palette.onAccent.copy(alpha = 0.8f) else palette.dim, fontFamily = font, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    if (settings.themeId == LauncherThemeId.CUSTOM) {
                        item {
                            RetroCard(palette) {
                                Text("CUSTOM HEX THEME STUDIO", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                HexColorRow(
                                    label = "Paper Hex (e.g. #0E1117)",
                                    value = settings.customPaperHex,
                                    preview = ThemeEngine.parseHex(settings.customPaperHex, Color(0xFF121212)),
                                    palette = palette,
                                    font = font
                                ) { onUpdateSettings(settings.copy(customPaperHex = it)) }
                                Spacer(Modifier.height(6.dp))
                                HexColorRow(
                                    label = "Ink Hex (e.g. #E6EDF3)",
                                    value = settings.customInkHex,
                                    preview = ThemeEngine.parseHex(settings.customInkHex, Color(0xFFEEEEEE)),
                                    palette = palette,
                                    font = font
                                ) { onUpdateSettings(settings.copy(customInkHex = it)) }
                                Spacer(Modifier.height(6.dp))
                                HexColorRow(
                                    label = "Accent Hex (e.g. #58A6FF)",
                                    value = settings.customAccentHex,
                                    preview = ThemeEngine.parseHex(settings.customAccentHex, Color(0xFF4D82FF)),
                                    palette = palette,
                                    font = font
                                ) { onUpdateSettings(settings.copy(customAccentHex = it)) }
                            }
                        }
                    }
                }

                1 -> {
                    // HOME & WIDGETS
                    item {
                        RetroCard(palette) {
                            Text("ESSENTIALS LAYOUT", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            RetroButton(
                                if (settings.twoColumnEssentials) "LAYOUT: 2-COLUMN GRID" else "LAYOUT: 1-COLUMN LIST",
                                palette, font, filled = settings.twoColumnEssentials, modifier = Modifier.fillMaxWidth()
                            ) { onUpdateSettings(settings.copy(twoColumnEssentials = !settings.twoColumnEssentials)) }
                        }
                    }

                    item {
                        RetroCard(palette) {
                            Text("HOME WIDGETS (TOGGLE ANY)", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            HomeWidgetType.entries.forEach { w ->
                                val on = w in settings.activeWidgets
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable {
                                            val next = if (on) settings.activeWidgets - w else settings.activeWidgets + w
                                            onUpdateSettings(settings.copy(activeWidgets = next))
                                        }
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(if (on) "[x] ${w.title}" else "[ ] ${w.title}", color = palette.ink, fontFamily = font, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    item {
                        RetroCard(palette) {
                            Text("DAILY HABITS (3 SLOTS)", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            settings.habits.forEachIndexed { idx, h ->
                                RetroTextField(
                                    value = h.name,
                                    onValueChange = { txt ->
                                        val next = settings.habits.toMutableList()
                                        next[idx] = h.copy(name = txt)
                                        onUpdateSettings(settings.copy(habits = next))
                                    },
                                    palette = palette,
                                    font = font,
                                    label = "Habit ${idx + 1}",
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                                )
                            }
                        }
                    }

                    if (settings.hiddenApps.isNotEmpty()) {
                        item {
                            RetroCard(palette) {
                                Text("HIDDEN APPS (${settings.hiddenApps.size})", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                RetroButton("UNHIDE ALL APPS", palette, font, modifier = Modifier.fillMaxWidth()) {
                                    onUpdateSettings(settings.copy(hiddenApps = emptySet()))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // FOCUS & PAGER
                    item {
                        RetroCard(palette) {
                            Text("FOCUS CODE (NON-ESSENTIAL APPS)", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            RetroButton(
                                if (settings.focusCodeEnabled) "FOCUS CODE: ON" else "FOCUS CODE: OFF",
                                palette, font, filled = settings.focusCodeEnabled, modifier = Modifier.fillMaxWidth()
                            ) { onUpdateSettings(settings.copy(focusCodeEnabled = !settings.focusCodeEnabled)) }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(4, 6, 8).forEach { len ->
                                    RetroButton("$len DIGITS", palette, font, filled = settings.focusCodeLength == len, modifier = Modifier.weight(1f)) {
                                        onUpdateSettings(settings.copy(focusCodeLength = len))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        RetroCard(palette) {
                            Text("DAILY BUDGETS", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            Text("Screen-Time Goal: ${settings.dailyScreenGoalMin} min/day", color = palette.ink, fontFamily = font, fontSize = 13.sp)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(60, 90, 120, 180).forEach { m ->
                                    RetroButton("${m}m", palette, font, filled = settings.dailyScreenGoalMin == m, modifier = Modifier.weight(1f)) {
                                        onUpdateSettings(settings.copy(dailyScreenGoalMin = m))
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Retro Game Time Guard: ${if (settings.dailyGameCapMin == 0) "Off" else "${settings.dailyGameCapMin}m/day"}", color = palette.ink, fontFamily = font, fontSize = 13.sp)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0, 15, 20, 30).forEach { m ->
                                    RetroButton(if (m == 0) "OFF" else "${m}m", palette, font, filled = settings.dailyGameCapMin == m, modifier = Modifier.weight(1f)) {
                                        onUpdateSettings(settings.copy(dailyGameCapMin = m))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        RetroCard(palette) {
                            Text("PAGER MODE", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            RetroButton(if (settings.pagerOnDnd) "AUTO-PAGER ON DND: ON" else "AUTO-PAGER ON DND: OFF", palette, font, filled = settings.pagerOnDnd, modifier = Modifier.fillMaxWidth()) {
                                onUpdateSettings(settings.copy(pagerOnDnd = !settings.pagerOnDnd))
                            }
                            Spacer(Modifier.height(6.dp))
                            RetroButton(if (settings.pagerHold3Sec) "HOLD 3s TO LEAVE: ON" else "HOLD 3s TO LEAVE: OFF", palette, font, filled = settings.pagerHold3Sec, modifier = Modifier.fillMaxWidth()) {
                                onUpdateSettings(settings.copy(pagerHold3Sec = !settings.pagerHold3Sec))
                            }
                            Spacer(Modifier.height(6.dp))
                            RetroButton(if (settings.pagerScheduleEnabled) "NIGHT SCHEDULE (22:00-07:00): ON" else "NIGHT SCHEDULE: OFF", palette, font, filled = settings.pagerScheduleEnabled, modifier = Modifier.fillMaxWidth()) {
                                onUpdateSettings(settings.copy(pagerScheduleEnabled = !settings.pagerScheduleEnabled))
                            }
                        }
                    }
                }

                else -> {
                    // REGION & PHONE
                    item {
                        RetroCard(palette) {
                            Text("TEMPERATURE UNIT", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TempUnit.entries.forEach { u ->
                                    RetroButton(u.label, palette, font, filled = settings.tempUnit == u, modifier = Modifier.weight(1f)) {
                                        onUpdateSettings(settings.copy(tempUnit = u))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        RetroCard(palette) {
                            Text("WORLD CLOCK TIME ZONES (OFFLINE DB)", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(4.dp))
                            Text("TZ1 (Main): ${settings.tz1.ifBlank { "Device Local" }}", color = palette.ink, fontFamily = font, fontSize = 12.sp)
                            Text("TZ2: ${settings.tz2.ifBlank { "None" }} · TZ3: ${settings.tz3.ifBlank { "None" }}", color = palette.ink, fontFamily = font, fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            RetroTextField(
                                value = cityQuery,
                                onValueChange = { cityQuery = it },
                                palette = palette,
                                font = font,
                                placeholder = "Search city (e.g. Tokyo, London, Colombo)",
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (cityQuery.length >= 2) {
                                cities.filter { it.city.contains(cityQuery, true) || it.country.contains(cityQuery, true) }.take(5).forEach { c ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${c.city}, ${c.country}", color = palette.ink, fontFamily = font, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            RetroButton("TZ1", palette, font) { onUpdateSettings(settings.copy(tz1 = c.zoneId)); cityQuery = "" }
                                            RetroButton("TZ2", palette, font) { onUpdateSettings(settings.copy(tz2 = c.zoneId)); cityQuery = "" }
                                            RetroButton("TZ3", palette, font) { onUpdateSettings(settings.copy(tz3 = c.zoneId)); cityQuery = "" }
                                        }
                                    }
                                }
                            }
                            if (settings.tz1.isNotBlank() || settings.tz2.isNotBlank() || settings.tz3.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                RetroButton("CLEAR EXTRA TIME ZONES", palette, font, modifier = Modifier.fillMaxWidth()) {
                                    onUpdateSettings(settings.copy(tz1 = "", tz2 = "", tz3 = ""))
                                }
                            }
                        }
                    }

                    item {
                        RetroCard(palette) {
                            Text("ANDROID PERMISSIONS & DEFAULT HOME", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RetroButton(
                                    label = if (isDefaultHome) "DEFAULT HOME LAUNCHER [ACTIVE]" else "SET AS DEFAULT HOME LAUNCHER",
                                    palette = palette, font = font, filled = !isDefaultHome, modifier = Modifier.fillMaxWidth()
                                ) {
                                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                                RetroButton(
                                    label = if (hasUsage) "USAGE ACCESS [GRANTED]" else "GRANT USAGE ACCESS (SCREEN TIME)",
                                    palette = palette, font = font, filled = !hasUsage, modifier = Modifier.fillMaxWidth()
                                ) {
                                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                                RetroButton(
                                    label = if (hasNotif) "NOTIFICATION ACCESS [GRANTED]" else "GRANT NOTIFICATION ACCESS (PAGER)",
                                    palette = palette, font = font, filled = !hasNotif, modifier = Modifier.fillMaxWidth()
                                ) {
                                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                                RetroButton("ANDROID SYSTEM SETTINGS", palette, font, modifier = Modifier.fillMaxWidth()) {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                        }
                    }

                    item {
                        RetroCard(palette) {
                            Text("LOCAL JSON BACKUP (ZERO CLOUD)", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            if (backupMsg.isNotEmpty()) Text(backupMsg, color = palette.accent, fontFamily = font, fontSize = 12.sp)
                            RetroButton("COPY BACKUP JSON TO CLIPBOARD", palette, font, modifier = Modifier.fillMaxWidth()) {
                                clipboard.setText(AnnotatedString(store.exportJson(settings)))
                                backupMsg = "Settings JSON copied to clipboard!"
                            }
                            Spacer(Modifier.height(6.dp))
                            RetroTextField(
                                value = importText,
                                onValueChange = { importText = it },
                                palette = palette,
                                font = font,
                                placeholder = "Paste JSON backup here",
                                singleLine = false,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            RetroButton("RESTORE FROM JSON", palette, font, modifier = Modifier.fillMaxWidth()) {
                                val parsed = store.importJson(importText)
                                if (parsed != null) { onUpdateSettings(parsed); backupMsg = "Restored successfully!" }
                                else backupMsg = "Invalid JSON."
                            }
                            Spacer(Modifier.height(8.dp))
                            RetroButton("RESET ALL SETTINGS", palette, font, modifier = Modifier.fillMaxWidth()) {
                                showResetConfirm = true
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.surface,
            titleContentColor = palette.ink,
            textContentColor = palette.ink,
            title = { Text("Reset All Settings?", fontFamily = font, color = palette.ink) },
            text = {
                Text(
                    "This clears your theme, pinned essentials, habits, checklist, notes, and countdowns back to defaults.",
                    fontFamily = font,
                    color = palette.dim,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSettings(store.resetAll())
                    backupMsg = "Settings reset to defaults."
                    showResetConfirm = false
                }) { Text("Reset", fontFamily = font, color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", fontFamily = font, color = palette.dim)
                }
            }
        )
    }
}

@Composable
private fun HexColorRow(
    label: String,
    value: String,
    preview: Color,
    palette: LauncherPalette,
    font: FontFamily,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(preview)
                .border(1.dp, palette.border)
        )
        RetroTextField(
            value = value,
            onValueChange = onValueChange,
            palette = palette,
            font = font,
            label = label,
            modifier = Modifier.weight(1f)
        )
    }
}
