package co.smarterphone.custom.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search apps...", fontFamily = font, color = palette.dim) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        )

        Text(
            text = "Tip: Long-press any app to pin to Essentials, Rename, Hide, or view App Info.",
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(displayName, color = palette.ink, fontFamily = font, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    if (isEss) {
                        Text("HOME", color = palette.accent, fontFamily = font, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        val isEss = app.id in settings.essentials
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            title = { Text(settings.renamedApps[app.id] ?: app.label, fontFamily = font) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetroButton(if (isEss) "Remove from Essentials" else "Add to Essentials (max 12)", palette, font, filled = !isEss) {
                        val next = if (isEss) settings.essentials - app.id else (settings.essentials + app.id).take(12)
                        onUpdateSettings(settings.copy(essentials = next))
                        selectedApp = null
                    }
                    RetroButton("Rename App", palette, font) {
                        renameText = settings.renamedApps[app.id] ?: app.label
                        showRenameDialog = true
                    }
                    RetroButton("Hide App", palette, font) {
                        onUpdateSettings(settings.copy(hiddenApps = settings.hiddenApps + app.id, essentials = settings.essentials - app.id))
                        selectedApp = null
                    }
                    RetroButton("Android App Info", palette, font) {
                        SystemRepos.openAppInfo(context, app.packageName)
                        selectedApp = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedApp = null }) { Text("Close", fontFamily = font) }
            }
        )
    }

    if (showRenameDialog && selectedApp != null) {
        val app = selectedApp!!
        AlertDialog(
            onDismissRequest = { showRenameDialog = false; selectedApp = null },
            title = { Text("Rename App", fontFamily = font) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(20) },
                    singleLine = true,
                    placeholder = { Text("Leave blank for original name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val map = settings.renamedApps.toMutableMap()
                    if (renameText.isBlank()) map.remove(app.id) else map[app.id] = renameText.trim()
                    onUpdateSettings(settings.copy(renamedApps = map))
                    showRenameDialog = false
                    selectedApp = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false; selectedApp = null }) { Text("Cancel") }
            }
        )
    }
}
