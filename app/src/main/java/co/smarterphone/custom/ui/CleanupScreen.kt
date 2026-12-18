package co.smarterphone.custom.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.smarterphone.custom.data.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun CleanupScreen(
    apps: List<InstalledApp>,
    usage: DailyUsageSummary,
    palette: LauncherPalette,
    font: FontFamily,
    resumeTick: Int = 0,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var vitals by remember(resumeTick) { mutableStateOf(SystemRepos.readSystemVitals(context)) }
    var junkFiles by remember { mutableStateOf<List<JunkFileEntry>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("Tap SCAN STORAGE to find large files, old APKs, temp files & empty folders.") }
    val hasAllFiles = remember(resumeTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager() else true
    }

    val unusedApps = remember(apps, usage.unused30dPackages) {
        apps.filter { it.packageName in usage.unused30dPackages }.take(25)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        RetroTopBar("PHONE CLEANUP & HYGIENE", palette, font, onBack)

        LazyColumn(
            modifier = Modifier.weight(1f).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                RetroCard(palette) {
                    Text("LIVE SYSTEM VITALS", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("RAM Free: ${vitals.availRamMb} MB / ${vitals.totalRamMb} MB", color = palette.ink, fontFamily = font, fontSize = 13.sp)
                    Text(String.format(Locale.getDefault(), "Storage Free: %.1f GB / %.1f GB", vitals.freeStorageGb, vitals.totalStorageGb), color = palette.ink, fontFamily = font, fontSize = 13.sp)
                    Text("Battery: ${vitals.batteryPct}%", color = palette.ink, fontFamily = font, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RetroButton("REFRESH", palette, font) { vitals = SystemRepos.readSystemVitals(context) }
                        RetroButton("ANDROID STORAGE", palette, font) {
                            context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                }
            }

            item {
                RetroCard(palette) {
                    Text("JUNK & LARGE FILE SCANNER", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(statusMsg, color = palette.ink, fontFamily = font, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!hasAllFiles && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            RetroButton("GRANT FILE ACCESS", palette, font, filled = true) {
                                val i = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                                context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                        RetroButton(if (scanning) "SCANNING..." else "SCAN STORAGE", palette, font, filled = hasAllFiles) {
                            if (!scanning) {
                                scope.launch {
                                    scanning = true
                                    junkFiles = SystemRepos.scanJunkFiles()
                                    val total = junkFiles.sumOf { it.sizeBytes }
                                    statusMsg = "Found ${junkFiles.size} items (${formatBytes(total)})."
                                    scanning = false
                                }
                            }
                        }
                    }
                }
            }

            items(junkFiles, key = { it.path }) { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().background(palette.surface).border(1.dp, palette.border).padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(item.name, color = palette.ink, fontFamily = font, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${item.category} · ${formatBytes(item.sizeBytes)}", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                    }
                    RetroButton("DELETE", palette, font) {
                        val deleted = runCatching { File(item.path).delete() }.getOrDefault(false)
                        if (deleted) {
                            val remaining = junkFiles.filterNot { it.path == item.path }
                            junkFiles = remaining
                            vitals = SystemRepos.readSystemVitals(context)
                            statusMsg = "Deleted ${item.name}. ${remaining.size} items left (${formatBytes(remaining.sumOf { it.sizeBytes })})."
                        } else {
                            statusMsg = "Could not delete ${item.name} (grant All Files Access if needed)."
                        }
                    }
                }
            }

            item {
                Text("UNUSED APPS (30+ DAYS)", color = palette.dim, fontFamily = font, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
            }

            if (!usage.hasPermission) {
                item {
                    Text("Grant Usage Access in Insights or Settings to audit unused apps.", color = palette.dim, fontFamily = font, fontSize = 12.sp)
                }
            } else {
                items(unusedApps, key = { it.id }) { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(palette.surface).border(1.dp, palette.border).padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            app.label,
                            color = palette.ink,
                            fontFamily = font,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RetroButton("CACHE", palette, font) { SystemRepos.openAppInfo(context, app.packageName) }
                            RetroButton("REMOVE", palette, font) { SystemRepos.requestUninstall(context, app.packageName) }
                        }
                    }
                }
            }
        }
    }
}
