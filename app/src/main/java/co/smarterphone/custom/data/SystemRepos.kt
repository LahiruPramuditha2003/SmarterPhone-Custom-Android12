package co.smarterphone.custom.data

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.UserHandle
import android.os.UserManager
import android.provider.CalendarContract
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

data class InstalledApp(
    val id: String,
    val packageName: String,
    val componentClass: String,
    val label: String,
    val isWorkProfile: Boolean,
    val userHandle: UserHandle
)

data class CalendarEventItem(
    val title: String,
    val startMs: Long,
    val allDay: Boolean
)

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val totalMs: Long
)

data class DailyUsageSummary(
    val hasPermission: Boolean,
    val totalScreenMs: Long,
    val unlocks: Int,
    val longestBreakMs: Long,
    val perApp: List<AppUsageEntry>,
    val unused30dPackages: List<String>
)

data class WeatherSnapshot(
    val tempC: Double? = null,
    val tempF: Double? = null,
    val locationHint: String = "Offline"
)

data class JunkFileEntry(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val category: String
)

data class SystemVitals(
    val availRamMb: Long,
    val totalRamMb: Long,
    val freeStorageGb: Double,
    val totalStorageGb: Double,
    val batteryPct: Int
)

data class CityZone(val city: String, val country: String, val zoneId: String)

object SystemRepos {
    fun loadCities(context: Context): List<CityZone> = runCatching {
        context.assets.open("cities.tsv").bufferedReader().useLines { lines ->
            lines.mapNotNull { line ->
                if (line.isBlank() || line.startsWith("#")) return@mapNotNull null
                val p = line.split("\t")
                if (p.size >= 3) CityZone(p[0], p[1], p[2]) else null
            }.toList()
        }
    }.getOrDefault(emptyList())

    fun listInstalledApps(context: Context): List<InstalledApp> {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
        val myUser = Process.myUserHandle()
        val result = mutableListOf<InstalledApp>()
        for (profile in userManager.userProfiles) {
            val isWork = profile != myUser
            val activities = runCatching { launcherApps.getActivityList(null, profile) }.getOrDefault(emptyList())
            for (info in activities) {
                val pkg = info.applicationInfo.packageName
                if (pkg == context.packageName) continue
                val suffix = if (isWork) "#work" else ""
                result.add(
                    InstalledApp(
                        id = pkg + suffix,
                        packageName = pkg,
                        componentClass = info.componentName.className,
                        label = info.label.toString() + if (isWork) " (Work)" else "",
                        isWorkProfile = isWork,
                        userHandle = profile
                    )
                )
            }
        }
        return result.distinctBy { it.id }.sortedBy { it.label.lowercase() }
    }

    fun launchApp(context: Context, app: InstalledApp) {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        runCatching {
            val cn = android.content.ComponentName(app.packageName, app.componentClass)
            launcherApps.startMainActivity(cn, app.userHandle, null, null)
        }.onFailure {
            val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        }
    }

    fun openAppInfo(context: Context, pkg: String) {
        val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(i)
    }

    fun requestUninstall(context: Context, pkg: String) {
        val i = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(i)
    }

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasNotificationAccess(context: Context): Boolean = runCatching {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        enabled.contains(context.packageName)
    }.getOrDefault(false)

    fun isDefaultHomeLauncher(context: Context): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        resolveInfo?.activityInfo?.packageName == context.packageName
    }.getOrDefault(false)

    fun isDndActive(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val filter = nm.currentInterruptionFilter
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }

    fun batteryPercent(context: Context): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    }

    fun toggleFlashlight(context: Context, enable: Boolean): Boolean = runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val camId = cm.cameraIdList.firstOrNull { id ->
            runCatching {
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }.getOrDefault(false)
        } ?: cm.cameraIdList.firstOrNull() ?: return false
        cm.setTorchMode(camId, enable)
        true
    }.getOrDefault(false)

    fun readDailyUsage(context: Context, apps: List<InstalledApp>): DailyUsageSummary {
        if (!hasUsageAccess(context)) {
            return DailyUsageSummary(false, 0L, 0, 0L, emptyList(), emptyList())
        }
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val startOfDay = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

            val events = usm.queryEvents(startOfDay, now)
            val ev = UsageEvents.Event()
            var unlocks = 0
            var lastScreenOff = startOfDay
            var longestBreak = 0L
            val fgStart = mutableMapOf<String, Long>()
            val perPkg = mutableMapOf<String, Long>()

            while (events != null && events.hasNextEvent()) {
                events.getNextEvent(ev)
                when (ev.eventType) {
                    UsageEvents.Event.KEYGUARD_HIDDEN -> {
                        unlocks++
                        val gap = ev.timeStamp - lastScreenOff
                        if (gap > longestBreak) longestBreak = gap
                    }
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                        lastScreenOff = ev.timeStamp
                    }
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        fgStart[ev.packageName] = ev.timeStamp
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED -> {
                        val s = fgStart.remove(ev.packageName)
                        if (s != null && ev.timeStamp > s) {
                            val dur = (ev.timeStamp - s).coerceAtMost(3_600_000L)
                            perPkg[ev.packageName] = (perPkg[ev.packageName] ?: 0L) + dur
                        }
                    }
                }
            }
            val labelMap = apps.associate { it.packageName to it.label }
            val sorted = perPkg
                .filterKeys { it != context.packageName }
                .map { (pkg, ms) -> AppUsageEntry(pkg, labelMap[pkg] ?: pkg, ms) }
                .sortedByDescending { it.totalMs }

            val thirtyDaysAgo = now - 30L * 24 * 60 * 60 * 1000
            val recent30 = usm.queryUsageStats(UsageStatsManager.INTERVAL_MONTHLY, thirtyDaysAgo, now)
                ?.filter { it.totalTimeInForeground > 60_000L }
                ?.map { it.packageName }
                ?.toSet() ?: emptySet()

            val unused = apps.map { it.packageName }.distinct().filter { it !in recent30 }

            DailyUsageSummary(
                hasPermission = true,
                totalScreenMs = sorted.sumOf { it.totalMs },
                unlocks = unlocks,
                longestBreakMs = longestBreak,
                perApp = sorted,
                unused30dPackages = unused
            )
        }.getOrDefault(DailyUsageSummary(true, 0L, 0, 0L, emptyList(), emptyList()))
    }

    fun readTodayCalendar(context: Context): List<CalendarEventItem> = runCatching {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis
        val end = start + 24L * 60 * 60 * 1000
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(start.toString()).appendPath(end.toString()).build()
        val proj = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY
        )
        val out = mutableListOf<CalendarEventItem>()
        context.contentResolver.query(uri, proj, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
            while (c.moveToNext()) {
                out.add(
                    CalendarEventItem(
                        title = c.getString(0) ?: "Untitled event",
                        startMs = c.getLong(1),
                        allDay = c.getInt(2) == 1
                    )
                )
            }
        }
        out.sortedByDescending { it.allDay }
    }.getOrDefault(emptyList())

    suspend fun fetchWeather(context: Context): WeatherSnapshot = withContext(Dispatchers.IO) {
        val loc = runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            @Suppress("MissingPermission")
            (lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER))
        }.getOrNull()
        val lat = loc?.latitude ?: 6.9271
        val lon = loc?.longitude ?: 79.8612
        runCatching {
            val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m&timezone=auto")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "SmarterPhoneCustom/2.0")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching WeatherSnapshot()
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val tempC = JSONObject(text).getJSONObject("current").getDouble("temperature_2m")
                WeatherSnapshot(
                    tempC = tempC,
                    tempF = tempC * 9.0 / 5.0 + 32.0,
                    locationHint = if (loc != null) "Local" else "Default"
                )
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(WeatherSnapshot())
    }

    val offlineCurrencyRates: Map<String, Double> = mapOf(
        "USD" to 1.0, "EUR" to 0.92, "GBP" to 0.79, "LKR" to 295.0, "INR" to 84.0,
        "JPY" to 154.0, "AUD" to 1.53, "CAD" to 1.39, "SGD" to 1.34, "AED" to 3.67,
        "CHF" to 0.88, "CNY" to 7.24, "MYR" to 4.45, "THB" to 34.5, "KRW" to 1390.0
    )

    suspend fun fetchCurrencyRates(): Pair<Map<String, Double>, Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("https://open.er-api.com/v6/latest/USD")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "SmarterPhoneCustom/2.0")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching offlineCurrencyRates to false
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val ratesObj = JSONObject(text).getJSONObject("rates")
                val map = mutableMapOf<String, Double>()
                ratesObj.keys().forEach { k -> map[k] = ratesObj.getDouble(k) }
                map to true
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(offlineCurrencyRates to false)
    }

    fun readSystemVitals(context: Context): SystemVitals {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
        val totalGb = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
        return SystemVitals(
            availRamMb = mi.availMem / (1024 * 1024),
            totalRamMb = mi.totalMem / (1024 * 1024),
            freeStorageGb = freeGb,
            totalStorageGb = totalGb,
            batteryPct = batteryPercent(context)
        )
    }

    suspend fun scanJunkFiles(): List<JunkFileEntry> = withContext(Dispatchers.IO) {
        val out = mutableListOf<JunkFileEntry>()
        val roots = listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        )
        fun walk(dir: File, depth: Int) {
            runCatching {
                if (!dir.exists() || !dir.isDirectory || depth > 4) return
                val children = dir.listFiles() ?: return
                if (children.isEmpty() && depth > 0) {
                    out.add(JunkFileEntry(dir.absolutePath, dir.name, 0L, "Empty folder"))
                    return
                }
                for (f in children) {
                    if (f.isDirectory) {
                        walk(f, depth + 1)
                    } else {
                        val lower = f.name.lowercase()
                        when {
                            lower.endsWith(".apk") -> out.add(JunkFileEntry(f.absolutePath, f.name, f.length(), "APK Installer"))
                            lower.endsWith(".tmp") || lower.endsWith(".log") -> out.add(JunkFileEntry(f.absolutePath, f.name, f.length(), "Temp / Log"))
                            f.length() >= 25L * 1024 * 1024 -> out.add(JunkFileEntry(f.absolutePath, f.name, f.length(), "Large File (>25MB)"))
                        }
                    }
                }
            }
        }
        roots.forEach { walk(it, 0) }
        out.sortedByDescending { it.sizeBytes }
    }
}
