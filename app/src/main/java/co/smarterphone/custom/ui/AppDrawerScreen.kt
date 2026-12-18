package co.smarterphone.custom.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.smarterphone.custom.data.InstalledApp
import co.smarterphone.custom.data.LauncherPalette
import co.smarterphone.custom.data.LauncherSettings
import co.smarterphone.custom.data.SystemRepos

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    settings: LauncherSettings,
    palette: LauncherPalette,
    font: FontFamily,
    apps: List<InstalledApp>,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onRequestLaunch: (InstalledApp) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<InstalledApp?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }

    val visibleApps = remember(apps, settings.hiddenApps, settings.renamedApps, query) {
        apps.filter { it.id !in settings.hiddenApps }
            .filter {
                val name = settings.renamedApps[it.id] ?: it.label
                query.isBlank() || name.contains(query, ignoreCase = true)
            }
            .sortedBy { (settings.renamedApps[it.id] ?: it.label).lowercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        RetroTopBar("ALL APPS (${visibleApps.size})", palette, font, onBack)

        RetroTextField(
            value = query,
            onValueChange = { query = it },
            palette = palette,
            font = font,
            placeholder = "Search apps...",
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        )

        Text(
            text = "Tip: Long-press any app to pin to Essentials, set a Daily Limit, Rename, Hide, or open App Info.",
            color = palette.dim,
            fontFamily = font,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(visibleApps, key = { it.id }) { app ->
                val displayName = settings.renamedApps[app.id] ?: app.label
                val isEss = app.id in settings.essentials
                val limit = settings.perAppLimitsMin[app.packageName]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface)
                        .border(1.dp, palette.border)
                        .combinedClickable(
                            onClick = { onRequestLaunch(app) },
                            onLongClick = { selectedApp = app }
                        )
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        displayName,
                        color = palette.ink,
                        fontFamily = font,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (limit != null) {
                            Text("${limit}m", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                        }
                        if (isEss) {
                            Text("HOME", color = palette.accent, fontFamily = font, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        val isEss = app.id in settings.essentials
        val currentLimit = settings.perAppLimitsMin[app.packageName] ?: 0
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            containerColor = palette.surface,
            titleContentColor = palette.ink,
            textContentColor = palette.ink,
            title = { Text(settings.renamedApps[app.id] ?: app.label, fontFamily = font, color = palette.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetroButton(
                        if (isEss) "Remove from Essentials" else "Add to Essentials (max 12)",
                        palette, font, filled = !isEss, modifier = Modifier.fillMaxWidth()
                    ) {
                        val next = if (isEss) settings.essentials - app.id else (settings.essentials + app.id).take(12)
                        onUpdateSettings(settings.copy(essentials = next))
                        selectedApp = null
                    }
                    Text(
                        "DAILY LIMIT (TRIGGERS 8-DIGIT FOCUS CODE)",
                        color = palette.dim,
                        fontFamily = font,
                        fontSize = 10.sp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0, 15, 30, 60).forEach { mins ->
                            RetroButton(
                                label = if (mins == 0) "OFF" else "${mins}m",
                                palette = palette,
                                font = font,
                                filled = currentLimit == mins,
                                modifier = Modifier.weight(1f)
                            ) {
                                val nextLimits = settings.perAppLimitsMin.toMutableMap()
                                if (mins == 0) nextLimits.remove(app.packageName) else nextLimits[app.packageName] = mins
                                onUpdateSettings(settings.copy(perAppLimitsMin = nextLimits))
                            }
                        }
                    }
                    RetroButton("Rename App", palette, font, modifier = Modifier.fillMaxWidth()) {
                        renameText = settings.renamedApps[app.id] ?: app.label
                        showRenameDialog = true
                    }
                    RetroButton("Hide App", palette, font, modifier = Modifier.fillMaxWidth()) {
                        onUpdateSettings(settings.copy(hiddenApps = settings.hiddenApps + app.id, essentials = settings.essentials - app.id))
                        selectedApp = null
                    }
                    RetroButton("Android App Info", palette, font, modifier = Modifier.fillMaxWidth()) {
                        SystemRepos.openAppInfo(context, app.packageName)
                        selectedApp = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedApp = null }) {
                    Text("Close", fontFamily = font, color = palette.accent)
                }
            }
        )
    }

    if (showRenameDialog && selectedApp != null) {
        val app = selectedApp!!
        AlertDialog(
            onDismissRequest = { showRenameDialog = false; selectedApp = null },
            containerColor = palette.surface,
            titleContentColor = palette.ink,
            textContentColor = palette.ink,
            title = { Text("Rename App", fontFamily = font, color = palette.ink) },
            text = {
                RetroTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(20) },
                    palette = palette,
                    font = font,
                    placeholder = "Leave blank for original name",
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val map = settings.renamedApps.toMutableMap()
                    if (renameText.isBlank()) map.remove(app.id) else map[app.id] = renameText.trim()
                    onUpdateSettings(settings.copy(renamedApps = map))
                    showRenameDialog = false
                    selectedApp = null
                }) { Text("Save", fontFamily = font, color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false; selectedApp = null }) {
                    Text("Cancel", fontFamily = font, color = palette.dim)
                }
            }
        )
    }
}
