package co.smarterphone.custom.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.smarterphone.custom.data.LauncherPalette
import co.smarterphone.custom.data.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class PixelWallpaperStyle(val title: String, val desc: String) {
    PLAIN("Plain", "Solid theme color, ultra clean."),
    CASSETTE("Cassette", "A tape cassette wound part of the way."),
    CUBES("Cubes", "Isometric stacked cubes pattern."),
    EQUALISER("Equaliser", "Hi-fi audio bars with peak markers."),
    FLOPPY("Floppy", "Classic 3.5-inch floppy disk."),
    GLOBE("Globe", "Wireframe globe tilted on its axis."),
    GRID("Grid", "Striped sun over a retro grid floor."),
    HILLS("Hills", "Rolling hills with a low sun."),
    MOON("Moon", "Full shaded moon over a calm sea."),
    RAYS("Rays", "Rising sun with fading retro rays."),
    SKYLINE("Skyline", "City at night with a few lit windows."),
    TELLY("Telly", "Retro television test pattern.")
}

@Composable
fun WallpaperStudioScreen(
    settings: LauncherSettings,
    palette: LauncherPalette,
    font: FontFamily,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("Pick any of the 12 pixel wallpapers or convert a gallery photo into 1-bit pixel art.") }
    var lockText by remember { mutableStateOf(settings.lockScreenText) }
    var busy by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busy = true
                status = "Dithering photo to 1-bit pixel art..."
                val ok = applyDitheredPhotoWallpaper(context, uri, palette, lockText)
                status = if (ok) "1-Bit Dithered Photo applied to Lock Screen!" else "Could not apply lock screen."
                busy = false
            }
        }
    }

    Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
        RetroTopBar("LOCK SCREEN & WALLPAPER STUDIO", palette, font, onBack)
        LazyColumn(Modifier.weight(1f).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                RetroCard(palette) {
                    Text(status, color = palette.accent, fontFamily = font, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    RetroTextField(
                        value = lockText,
                        onValueChange = {
                            lockText = it.take(48)
                            onUpdateSettings(settings.copy(lockScreenText = lockText))
                        },
                        palette = palette,
                        font = font,
                        label = "Optional Lock Screen Note / Reminder",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RetroButton(if (busy) "WORKING..." else "1-BIT PHOTO DITHER", palette, font, filled = true, modifier = Modifier.weight(1f)) {
                            if (!busy) photoPicker.launch("image/*")
                        }
                        RetroButton("MATCH HOME COLOR", palette, font, modifier = Modifier.weight(1f)) {
                            if (!busy) {
                                scope.launch {
                                    busy = true
                                    val ok = applyPixelWallpaper(context, PixelWallpaperStyle.PLAIN, palette, "", WallpaperManager.FLAG_SYSTEM)
                                    status = if (ok) "Home wallpaper matched to theme!" else "Failed to set wallpaper."
                                    busy = false
                                }
                            }
                        }
                    }
                }
            }

            items(PixelWallpaperStyle.entries) { wpStyle ->
                Row(
                    Modifier.fillMaxWidth().background(palette.surface).border(1.dp, palette.border).padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(wpStyle.title, color = palette.ink, fontFamily = font, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(wpStyle.desc, color = palette.dim, fontFamily = font, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RetroButton("LOCK", palette, font) {
                            if (!busy) {
                                scope.launch {
                                    busy = true
                                    val ok = applyPixelWallpaper(context, wpStyle, palette, lockText, WallpaperManager.FLAG_LOCK)
                                    status = if (ok) "${wpStyle.title} set as Lock Screen!" else "Could not set lock screen."
                                    busy = false
                                }
                            }
                        }
                        RetroButton("BOTH", palette, font, filled = true) {
                            if (!busy) {
                                scope.launch {
                                    busy = true
                                    val ok = applyPixelWallpaper(
                                        context, wpStyle, palette, lockText,
                                        WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM
                                    )
                                    status = if (ok) "${wpStyle.title} set on Lock & Home!" else "Could not set wallpaper."
                                    busy = false
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun applyPixelWallpaper(
    context: Context,
    wallpaperStyle: PixelWallpaperStyle,
    palette: LauncherPalette,
    noteText: String,
    flag: Int
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val w = 720
        val h = 1440
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            val c = Canvas(bmp)
            val bg = palette.paper.toArgb()
            val fg = palette.ink.toArgb()
            val acc = palette.accent.toArgb()
            c.drawColor(bg)
            val p = Paint().apply {
                color = fg
                strokeWidth = 6f
                isAntiAlias = false
                this.style = Paint.Style.STROKE
            }
            val fill = Paint().apply {
                color = fg
                isAntiAlias = false
                this.style = Paint.Style.FILL
            }
            val accPaint = Paint().apply {
                color = acc
                strokeWidth = 6f
                isAntiAlias = false
                this.style = Paint.Style.STROKE
            }
            val bgFill = Paint().apply {
                color = bg
                isAntiAlias = false
                this.style = Paint.Style.FILL
            }

            when (wallpaperStyle) {
                PixelWallpaperStyle.PLAIN -> {}
                PixelWallpaperStyle.GRID -> {
                    c.drawCircle(w / 2f, h * 0.42f, 150f, fill)
                    for (i in 0..12) c.drawLine(0f, h * 0.55f + i * 50f, w.toFloat(), h * 0.55f + i * 50f, p)
                    for (i in -6..6) c.drawLine(w / 2f + i * 35f, h * 0.55f, w / 2f + i * 160f, h.toFloat(), p)
                }
                PixelWallpaperStyle.MOON -> {
                    c.drawCircle(w / 2f, h * 0.40f, 140f, fill)
                    for (i in 0..16) {
                        val y = h * 0.62f + i * 26f
                        val span = (220f - i * 10f).coerceAtLeast(30f)
                        c.drawLine(w / 2f - span, y, w / 2f + span, y, p)
                    }
                }
                PixelWallpaperStyle.SKYLINE -> {
                    val heights = listOf(220, 340, 180, 420, 290, 380, 240, 310, 190)
                    val bw = w / heights.size
                    heights.forEachIndexed { idx, bh ->
                        val left = idx * bw + 6f
                        val top = h - bh.toFloat() - 120f
                        c.drawRect(left, top, left + bw - 12f, h - 120f, fill)
                        for (wy in (top.toInt() + 20) until (h - 150) step 36) {
                            if ((idx + wy) % 3 == 0) c.drawRect(left + 14f, wy.toFloat(), left + 28f, wy + 16f, bgFill)
                        }
                    }
                }
                PixelWallpaperStyle.EQUALISER -> {
                    val bars = listOf(5, 9, 12, 8, 14, 10, 6, 11, 7)
                    val bw = (w - 120) / bars.size
                    bars.forEachIndexed { i, v ->
                        val x = 60f + i * bw
                        for (b in 0 until v) {
                            val y = h * 0.72f - b * 24f
                            c.drawRect(x + 6f, y - 16f, x + bw - 10f, y, fill)
                        }
                        c.drawRect(x + 6f, h * 0.72f - (v + 1) * 24f - 10f, x + bw - 10f, h * 0.72f - (v + 1) * 24f, accPaint)
                    }
                }
                PixelWallpaperStyle.CASSETTE -> {
                    c.drawRect(110f, 520f, 610f, 860f, p)
                    c.drawRect(190f, 600f, 530f, 710f, p)
                    c.drawCircle(270f, 655f, 38f, p)
                    c.drawCircle(450f, 655f, 38f, p)
                    c.drawRect(220f, 770f, 500f, 860f, p)
                }
                PixelWallpaperStyle.FLOPPY -> {
                    c.drawRect(140f, 440f, 580f, 880f, p)
                    c.drawRect(220f, 440f, 500f, 580f, fill)
                    c.drawRect(200f, 660f, 520f, 880f, p)
                }
                PixelWallpaperStyle.GLOBE -> {
                    val cx = w / 2f; val cy = h * 0.48f; val r = 200f
                    c.drawCircle(cx, cy, r, p)
                    for (i in -3..3) c.drawLine(cx - r, cy + i * 50f, cx + r, cy + i * 50f, p)
                    for (i in -2..2) c.drawOval(cx - r * (0.25f * (i + 3) / 2f), cy - r, cx + r * (0.25f * (i + 3) / 2f), cy + r, p)
                }
                PixelWallpaperStyle.RAYS -> {
                    val cx = w / 2f; val cy = h * 0.55f
                    c.drawCircle(cx, cy, 80f, fill)
                    for (a in 0 until 360 step 15) {
                        val rad = Math.toRadians(a.toDouble())
                        c.drawLine(cx, cy, cx + (cos(rad) * 520).toFloat(), cy + (sin(rad) * 520).toFloat(), p)
                    }
                }
                PixelWallpaperStyle.HILLS -> {
                    c.drawCircle(w * 0.72f, h * 0.38f, 70f, fill)
                    c.drawOval(-160f, h * 0.58f, w * 0.75f, h * 0.95f, p)
                    c.drawOval(w * 0.25f, h * 0.64f, w + 160f, h * 1.05f, p)
                }
                PixelWallpaperStyle.CUBES -> {
                    for (y in 380..1020 step 120) {
                        for (x in 100..600 step 120) {
                            c.drawRect(x.toFloat(), y.toFloat(), x + 70f, y + 70f, p)
                            c.drawRect(x + 25f, y - 25f, x + 95f, y + 45f, accPaint)
                        }
                    }
                }
                PixelWallpaperStyle.TELLY -> {
                    val cols = 7
                    val cw = w / cols
                    for (i in 0 until cols) {
                        if (i % 2 == 0) c.drawRect(i * cw.toFloat(), 360f, (i + 1) * cw.toFloat(), 960f, fill)
                    }
                    c.drawCircle(w / 2f, 660f, 160f, accPaint)
                }
            }

            if (noteText.isNotBlank()) {
                val tp = Paint().apply {
                    color = fg; textSize = 36f; textAlign = Paint.Align.CENTER
                    typeface = Typeface.MONOSPACE; isAntiAlias = true
                }
                c.drawText(noteText, w / 2f, h - 160f, tp)
            }

            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) wm.setBitmap(bmp, null, true, flag)
            else wm.setBitmap(bmp)
            true
        } finally {
            bmp.recycle()
        }
    }.getOrDefault(false)
}

private suspend fun applyDitheredPhotoWallpaper(
    context: Context,
    uri: Uri,
    palette: LauncherPalette,
    noteText: String
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@withContext false
        val sw = 240
        val sh = 480
        // Center-crop to 1:2 portrait ratio so photos never stretch
        val targetAspect = sw.toFloat() / sh.toFloat()
        val srcAspect = raw.width.toFloat() / raw.height.toFloat()
        val cropW: Int
        val cropH: Int
        if (srcAspect > targetAspect) {
            cropH = raw.height
            cropW = min(raw.width, (raw.height * targetAspect).toInt().coerceAtLeast(1))
        } else {
            cropW = raw.width
            cropH = min(raw.height, (raw.width / targetAspect).toInt().coerceAtLeast(1))
        }
        val cropped = Bitmap.createBitmap(raw, (raw.width - cropW) / 2, (raw.height - cropH) / 2, cropW, cropH)
        if (cropped !== raw) raw.recycle()

        val scaled = Bitmap.createScaledBitmap(cropped, sw, sh, true)
        if (scaled !== cropped) cropped.recycle()

        val gray = FloatArray(sw * sh)
        for (y in 0 until sh) {
            for (x in 0 until sw) {
                val px = scaled.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                gray[y * sw + x] = 0.299f * r + 0.587f * g + 0.114f * b
            }
        }
        scaled.recycle()

        val bg = palette.paper.toArgb()
        val fg = palette.ink.toArgb()
        val dithered = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
        for (y in 0 until sh) {
            for (x in 0 until sw) {
                val idx = y * sw + x
                val old = gray[idx]
                val newVal = if (old < 128f) 0f else 255f
                val err = old - newVal
                dithered.setPixel(x, y, if (newVal == 0f) fg else bg)
                if (x + 1 < sw) gray[idx + 1] += err * 7f / 16f
                if (y + 1 < sh) {
                    if (x > 0) gray[idx + sw - 1] += err * 3f / 16f
                    gray[idx + sw] += err * 5f / 16f
                    if (x + 1 < sw) gray[idx + sw + 1] += err * 1f / 16f
                }
            }
        }
        val finalBmp = Bitmap.createScaledBitmap(dithered, 720, 1440, false)
        dithered.recycle()

        try {
            if (noteText.isNotBlank()) {
                val c = Canvas(finalBmp)
                val tp = Paint().apply {
                    color = fg; textSize = 36f; textAlign = Paint.Align.CENTER; typeface = Typeface.MONOSPACE; isAntiAlias = true
                }
                c.drawText(noteText, 360f, 1300f, tp)
            }
            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) wm.setBitmap(finalBmp, null, true, WallpaperManager.FLAG_LOCK)
            else wm.setBitmap(finalBmp)
            true
        } finally {
            finalBmp.recycle()
        }
    }.getOrDefault(false)
}
