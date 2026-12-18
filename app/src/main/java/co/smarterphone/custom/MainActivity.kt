package co.smarterphone.custom

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.*
import co.smarterphone.custom.data.*
import co.smarterphone.custom.ui.*
import kotlinx.coroutines.delay
import java.time.LocalTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        requestOptionalPermissions()

        val store = PrefsStore(this)
        val cities = SystemRepos.loadCities(this)

        setContent {
            var settings by remember { mutableStateOf(store.load()) }
            var route by remember { mutableStateOf("home") }
            var pendingApp by remember { mutableStateOf<InstalledApp?>(null) }
            var apps by remember { mutableStateOf(SystemRepos.listInstalledApps(this)) }
            var usage by remember { mutableStateOf(SystemRepos.readDailyUsage(this, apps)) }
            var events by remember { mutableStateOf(SystemRepos.readTodayCalendar(this)) }
            var weather by remember { mutableStateOf(WeatherSnapshot()) }
            var pagerDismissed by remember { mutableStateOf(false) }

            val pagerMessages by LiveNotificationBus.messages.collectAsState()
            val notifCount by LiveNotificationBus.todayCount.collectAsState()
            val media by LiveNotificationBus.media.collectAsState()

            val palette = remember(
                settings.themeId, settings.darkMode, settings.highContrast,
                settings.customPaperHex, settings.customInkHex, settings.customAccentHex
            ) {
                ThemeEngine.palette(
                    settings.themeId, settings.darkMode, settings.highContrast,
                    settings.customPaperHex, settings.customInkHex, settings.customAccentHex
                )
            }
            val font = remember(settings.fontId) { ThemeEngine.fontFamily(settings.fontId) }

            LaunchedEffect(settings.hideStatusBar, palette.isDark) {
                val ctrl = WindowInsetsControllerCompat(window, window.decorView)
                ctrl.isAppearanceLightStatusBars = !palette.isDark
                ctrl.isAppearanceLightNavigationBars = !palette.isDark
                if (settings.hideStatusBar) {
                    ctrl.hide(WindowInsetsCompat.Type.statusBars())
                    ctrl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                } else {
                    ctrl.show(WindowInsetsCompat.Type.statusBars())
                }
            }

            LaunchedEffect(Unit) {
                weather = SystemRepos.fetchWeather(this@MainActivity)
                while (true) {
                    apps = SystemRepos.listInstalledApps(this@MainActivity)
                    usage = SystemRepos.readDailyUsage(this@MainActivity, apps)
                    events = SystemRepos.readTodayCalendar(this@MainActivity)
                    val nowHour = LocalTime.now().hour
                    val inSchedule = settings.pagerScheduleEnabled &&
                        (nowHour >= settings.pagerStartHour || nowHour < settings.pagerEndHour)
                    val dndTrigger = settings.pagerOnDnd && SystemRepos.isDndActive(this@MainActivity)
                    if ((dndTrigger || inSchedule) && !pagerDismissed && route == "home") {
                        route = "pager"
                    }
                    delay(30_000L)
                }
            }

            fun updateSettings(next: LauncherSettings) {
                settings = next
                store.save(next)
            }

            fun requestLaunch(app: InstalledApp) {
                val isEssential = app.id in settings.essentials
                if (!settings.focusCodeEnabled || isEssential) {
                    SystemRepos.launchApp(this, app)
                } else {
                    pendingApp = app
                    route = "focus_code"
                }
            }

            BackHandler(enabled = route != "home") {
                if (route != "pager") route = "home"
            }

            when (route) {
                "home" -> HomeScreen(
                    settings = settings, palette = palette, font = font,
                    apps = apps, usage = usage, events = events, weather = weather, media = media,
                    onUpdateSettings = ::updateSettings,
                    onLaunchApp = { SystemRepos.launchApp(this, it) },
                    onNavigate = { route = it }
                )
                "apps" -> AppDrawerScreen(
                    settings = settings, palette = palette, font = font, apps = apps,
                    onUpdateSettings = ::updateSettings,
                    onRequestLaunch = ::requestLaunch,
                    onBack = { route = "home" }
                )
                "focus_code" -> {
                    val app = pendingApp
                    if (app == null) {
                        route = "home"
                    } else {
                        val usedMin = (usage.perApp.find { it.packageName == app.packageName }?.totalMs ?: 0L) / 60_000L
                        val limit = settings.perAppLimitsMin[app.packageName]
                        val over = limit != null && usedMin >= limit
                        FocusCodeScreen(
                            appName = settings.renamedApps[app.id] ?: app.label,
                            codeLength = if (over) 8 else settings.focusCodeLength,
                            overLimit = over,
                            palette = palette, font = font,
                            onSuccess = {
                                SystemRepos.launchApp(this, app)
                                pendingApp = null
                                route = "home"
                            },
                            onCancel = { pendingApp = null; route = "home" }
                        )
                    }
                }
                "pager" -> PagerScreen(
                    hold3Sec = settings.pagerHold3Sec, palette = palette, font = font,
                    messages = pagerMessages,
                    onLeavePager = { pagerDismissed = true; route = "home" }
                )
                "insights" -> InsightsScreen(
                    usage = usage, notifCount = notifCount, palette = palette, font = font,
                    onBack = { route = "home" }
                )
                "tools" -> ToolsHubScreen(
                    palette = palette, font = font,
                    onNavigate = { route = it },
                    onBack = { route = "home" }
                )
                "tool_calc" -> CalculatorScreen(palette, font) { route = "tools" }
                "tool_checklist" -> ChecklistScreen(settings, palette, font, ::updateSettings) { route = "tools" }
                "tool_notes" -> NotesScreen(settings, palette, font, ::updateSettings) { route = "tools" }
                "tool_timer" -> TimerStopwatchScreen(palette, font) { route = "tools" }
                "tool_days" -> DaysScreen(settings, palette, font, ::updateSettings) { route = "tools" }
                "tool_units" -> UnitConverterScreen(palette, font) { route = "tools" }
                "tool_currency" -> CurrencyConverterScreen(palette, font) { route = "tools" }
                "cleanup" -> CleanupScreen(apps, usage, palette, font) { route = "home" }
                "wallpapers" -> WallpaperStudioScreen(settings, palette, font, ::updateSettings) { route = "home" }
                "games" -> GamesHubScreen(settings, palette, font, ::updateSettings) { route = "home" }
                "settings" -> SettingsScreen(
                    settings = settings, store = store, palette = palette, font = font, cities = cities,
                    onUpdateSettings = ::updateSettings,
                    onNavigate = { route = it },
                    onBack = { route = "home" }
                )
                else -> route = "home"
            }
        }
    }

    private fun requestOptionalPermissions() {
        val perms = arrayOf(
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ).filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (perms.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, perms.toTypedArray(), 101)
        }
    }
}
