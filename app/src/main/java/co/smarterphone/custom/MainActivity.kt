package co.smarterphone.custom

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import co.smarterphone.custom.data.*
import co.smarterphone.custom.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalTime

class MainActivity : ComponentActivity() {
    private val homeSignal = MutableStateFlow(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) {
            homeSignal.value = homeSignal.value + 1
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        requestOptionalPermissions()

        val store = PrefsStore(this)

        setContent {
            var settings by remember { mutableStateOf(store.load()) }
            var cities by remember { mutableStateOf<List<CityZone>>(emptyList()) }
            var route by remember { mutableStateOf("home") }
            var pendingApp by remember { mutableStateOf<InstalledApp?>(null) }
            var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
            var usage by remember {
                mutableStateOf(DailyUsageSummary(false, 0L, 0, 0L, emptyList(), emptyList()))
            }
            var events by remember { mutableStateOf<List<CalendarEventItem>>(emptyList()) }
            var weather by remember { mutableStateOf(WeatherSnapshot()) }
            var lastWeatherFetchMs by remember { mutableStateOf(0L) }
            var pagerDismissed by remember { mutableStateOf(false) }
            var resumeTick by remember { mutableStateOf(0) }

            val pagerMessages by LiveNotificationBus.messages.collectAsState()
            val notifCount by LiveNotificationBus.todayCount.collectAsState()
            val media by LiveNotificationBus.media.collectAsState()
            val homeTapCount by homeSignal.collectAsState()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        resumeTick++
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(homeTapCount) {
                if (homeTapCount > 0 && route != "pager") {
                    pendingApp = null
                    route = "home"
                }
            }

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
                cities = withContext(Dispatchers.IO) { SystemRepos.loadCities(this@MainActivity) }
            }

            suspend fun refreshSystemData() {
                settings = store.applyDailyRollover(settings)
                LiveNotificationBus.ensureDateCurrent()
                val loadedApps = withContext(Dispatchers.IO) { SystemRepos.listInstalledApps(this@MainActivity) }
                val loadedUsage = withContext(Dispatchers.IO) { SystemRepos.readDailyUsage(this@MainActivity, loadedApps) }
                val loadedEvents = withContext(Dispatchers.IO) { SystemRepos.readTodayCalendar(this@MainActivity) }
                apps = loadedApps
                usage = loadedUsage
                events = loadedEvents

                val nowMs = System.currentTimeMillis()
                if (weather.tempC == null || nowMs - lastWeatherFetchMs >= 30L * 60_000L) {
                    val fetched = SystemRepos.fetchWeather(this@MainActivity)
                    if (fetched.tempC != null) {
                        weather = fetched
                        lastWeatherFetchMs = nowMs
                    }
                }

                val nowHour = LocalTime.now().hour
                val inSchedule = settings.pagerScheduleEnabled && if (settings.pagerStartHour > settings.pagerEndHour) {
                    nowHour >= settings.pagerStartHour || nowHour < settings.pagerEndHour
                } else {
                    nowHour in settings.pagerStartHour until settings.pagerEndHour
                }
                val dndTrigger = settings.pagerOnDnd && SystemRepos.isDndActive(this@MainActivity)
                if (!dndTrigger && !inSchedule) {
                    pagerDismissed = false
                } else if (!pagerDismissed && route == "home") {
                    route = "pager"
                }
            }

            LaunchedEffect(resumeTick) {
                refreshSystemData()
            }

            LaunchedEffect(Unit) {
                while (true) {
                    delay(30_000L)
                    refreshSystemData()
                }
            }

            fun updateSettings(next: LauncherSettings) {
                settings = next
                store.save(next)
            }

            fun requestLaunch(app: InstalledApp, fromEssentials: Boolean = false) {
                val isEssential = fromEssentials || app.id in settings.essentials
                val usedMin = (usage.perApp.find { it.packageName == app.packageName }?.totalMs ?: 0L) / 60_000L
                val limit = settings.perAppLimitsMin[app.packageName]
                val over = limit != null && usedMin >= limit
                if ((!settings.focusCodeEnabled || isEssential) && !over) {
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
                    onLaunchApp = { requestLaunch(it, fromEssentials = true) },
                    onNavigate = { route = it }
                )
                "apps" -> AppDrawerScreen(
                    settings = settings, palette = palette, font = font, apps = apps,
                    onUpdateSettings = ::updateSettings,
                    onRequestLaunch = { requestLaunch(it, fromEssentials = false) },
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
                "cleanup" -> CleanupScreen(apps, usage, palette, font, resumeTick) { route = "home" }
                "wallpapers" -> WallpaperStudioScreen(settings, palette, font, ::updateSettings) { route = "home" }
                "games" -> GamesHubScreen(settings, palette, font, ::updateSettings) { route = "home" }
                "settings" -> SettingsScreen(
                    settings = settings, store = store, palette = palette, font = font,
                    cities = cities, resumeTick = resumeTick,
                    onUpdateSettings = ::updateSettings,
                    onNavigate = { route = it },
                    onBack = { route = "home" }
                )
                else -> route = "home"
            }
        }
    }

    private fun requestOptionalPermissions() {
        val wanted = mutableListOf(
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            wanted.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            wanted.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = wanted.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 101)
        }
    }
}
