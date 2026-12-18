package co.smarterphone.custom.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import java.util.Date
import java.util.Locale
import kotlin.random.Random

@Composable
fun FocusCodeScreen(
    appName: String,
    codeLength: Int,
    overLimit: Boolean,
    palette: LauncherPalette,
    font: FontFamily,
    onSuccess: () -> Unit,
    onCancel: () -> Unit
) {
    val targetCode = remember(appName, codeLength) {
        (1..codeLength).map { Random.nextInt(0, 10) }.joinToString("")
    }
    var typed by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("MINDFUL PAUSE", color = palette.dim, fontFamily = font, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Text("Opening $appName", color = palette.ink, fontFamily = font, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            if (overLimit) {
                Spacer(Modifier.height(4.dp))
                Text("Daily limit reached — 8-digit code required.", color = palette.accent, fontFamily = font, fontSize = 12.sp)
            }
            Spacer(Modifier.height(18.dp))
            Text("Type this code to continue:", color = palette.dim, fontFamily = font, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = targetCode.chunked(2).joinToString(" "),
                color = palette.accent,
                fontFamily = font,
                fontSize = 32.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = typed.padEnd(codeLength, '_').chunked(2).joinToString(" "),
                color = palette.ink,
                fontFamily = font,
                fontSize = 26.sp
            )
            if (wrong) {
                Text("Wrong code, try again.", color = palette.accent, fontFamily = font, fontSize = 12.sp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("CLR", "0", "⌫"))
            rows.forEach { r ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    r.forEach { key ->
                        RetroButton(key, palette, font, modifier = Modifier.weight(1f).height(52.dp)) {
                            wrong = false
                            when (key) {
                                "CLR" -> typed = ""
                                "⌫" -> if (typed.isNotEmpty()) typed = typed.dropLast(1)
                                else -> {
                                    if (typed.length < codeLength) {
                                        typed += key
                                        if (typed.length == codeLength) {
                                            if (typed == targetCode) onSuccess()
                                            else { wrong = true; typed = "" }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            RetroButton("NEVER MIND — STAY ON HOME", palette, font, filled = true, modifier = Modifier.fillMaxWidth()) {
                onCancel()
            }
        }
    }
}

@Composable
fun PagerScreen(
    hold3Sec: Boolean,
    palette: LauncherPalette,
    font: FontFamily,
    messages: List<PagerMessage>,
    onLeavePager: () -> Unit
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var holding by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(holding) {
        if (!holding) {
            holdProgress = 0
        } else {
            val targetMs = if (hold3Sec) 3000 else 600
            val steps = 30
            for (i in 1..steps) {
                delay((targetMs / steps).toLong())
                if (!holding) break
                holdProgress = (i * 100) / steps
                if (i == steps) onLeavePager()
            }
        }
    }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val battery = remember(now / 15000) { SystemRepos.batteryPercent(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("PAGER MODE", color = palette.dim, fontFamily = font, fontSize = 12.sp)
                Text("BAT $battery%", color = palette.dim, fontFamily = font, fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(timeFmt.format(Date(now)), color = palette.ink, fontFamily = font, fontSize = 54.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(16.dp))
            Text("PAGES THAT GOT THROUGH", color = palette.dim, fontFamily = font, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            if (messages.isEmpty()) {
                Text("No pages.", color = palette.dim, fontFamily = font, fontSize = 15.sp)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 320.dp)) {
                    items(messages.take(10), key = { it.key }) { msg ->
                        RetroCard(palette) {
                            Text("${msg.appName} · ${timeFmt.format(Date(msg.postTime))}", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            if (msg.title.isNotBlank()) Text(msg.title, color = palette.ink, fontFamily = font, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            if (msg.text.isNotBlank()) Text(msg.text, color = palette.ink, fontFamily = font, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(palette.surface)
                .border(1.dp, palette.accent)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            holding = true
                            tryAwaitRelease()
                            holding = false
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(holdProgress / 100f)
                    .align(Alignment.CenterStart)
                    .background(palette.accent.copy(alpha = 0.25f))
            )
            Text(
                text = if (holding) "LEAVING... $holdProgress%" else if (hold3Sec) "HOLD 3s TO LEAVE PAGER" else "HOLD TO LEAVE PAGER",
                color = palette.ink,
                fontFamily = font,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun InsightsScreen(
    usage: DailyUsageSummary,
    notifCount: Int,
    palette: LauncherPalette,
    font: FontFamily,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        RetroTopBar("INSIGHTS & DIGITAL WELLBEING", palette, font, onBack)
        LazyColumn(
            modifier = Modifier.weight(1f).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!usage.hasPermission) {
                item {
                    RetroCard(palette) {
                        Text("Usage Access Required", color = palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text("Allow Usage Access to see your real screen time, unlocks, longest break, and per-app stats.", color = palette.dim, fontFamily = font, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        RetroButton("OPEN USAGE ACCESS SETTINGS", palette, font, filled = true) {
                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                }
            } else {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RetroCard(palette, Modifier.weight(1f)) {
                            Text("SCREEN TIME", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Text(formatDurationShort(usage.totalScreenMs), color = palette.ink, fontFamily = font, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                        RetroCard(palette, Modifier.weight(1f)) {
                            Text("UNLOCKS", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Text("${usage.unlocks}", color = palette.ink, fontFamily = font, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RetroCard(palette, Modifier.weight(1f)) {
                            Text("LONGEST BREAK", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Text(formatDurationShort(usage.longestBreakMs), color = palette.ink, fontFamily = font, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                        RetroCard(palette, Modifier.weight(1f)) {
                            Text("NOTIFICATIONS", color = palette.dim, fontFamily = font, fontSize = 11.sp)
                            Text("$notifCount", color = palette.ink, fontFamily = font, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                item {
                    Text("TODAY BY APP", color = palette.dim, fontFamily = font, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                }
                items(usage.perApp.take(20), key = { it.packageName }) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(palette.surface).border(1.dp, palette.border).padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            entry.appName,
                            color = palette.ink,
                            fontFamily = font,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(formatDurationShort(entry.totalMs), color = palette.accent, fontFamily = font, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
