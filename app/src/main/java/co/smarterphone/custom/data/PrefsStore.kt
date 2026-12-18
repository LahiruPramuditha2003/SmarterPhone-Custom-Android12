package co.smarterphone.custom.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

enum class HomeWidgetType(val title: String) {
    CALENDAR("Today's Events"),
    HABITS("Daily Habits"),
    CHECKLIST("Checklist"),
    NOTES("Quick Notes"),
    POMODORO("Pomodoro Focus"),
    NOW_PLAYING("Now Playing"),
    COUNTDOWN("Next Countdown"),
    QUICK_STRIP("Quick Hardware Strip")
}

enum class TempUnit(val label: String) { C("°C"), F("°F"), BOTH("Both") }

data class HabitItem(val id: String, val name: String, val doneDate: String = "")
data class ChecklistItem(val id: String, val text: String, val done: Boolean = false, val doneDate: String = "")
data class NoteItem(val id: String, val body: String, val updatedAt: Long = System.currentTimeMillis())
data class CountdownItem(val id: String, val name: String, val epochDay: Long, val yearly: Boolean = false)

fun daysUntilCountdown(item: CountdownItem, today: LocalDate = LocalDate.now()): Long {
    if (!item.yearly) return item.epochDay - today.toEpochDay()
    val target = LocalDate.ofEpochDay(item.epochDay)
    var next = runCatching { target.withYear(today.year) }
        .getOrElse { LocalDate.of(today.year, target.month, 28) }
    if (next.isBefore(today)) {
        val nextYear = today.year + 1
        next = runCatching { target.withYear(nextYear) }
            .getOrElse { LocalDate.of(nextYear, target.month, 28) }
    }
    return next.toEpochDay() - today.toEpochDay()
}

data class LauncherSettings(
    val themeId: LauncherThemeId = LauncherThemeId.PAPER,
    val darkMode: Boolean = false,
    val highContrast: Boolean = false,
    val fontId: LauncherFontId = LauncherFontId.PLEX_MONO,
    val customPaperHex: String = "#0E1117",
    val customInkHex: String = "#E6EDF3",
    val customAccentHex: String = "#58A6FF",
    val hideStatusBar: Boolean = false,
    val twoColumnEssentials: Boolean = false,
    val essentials: List<String> = emptyList(),
    val hiddenApps: Set<String> = emptySet(),
    val renamedApps: Map<String, String> = emptyMap(),
    val activeWidgets: List<HomeWidgetType> = listOf(
        HomeWidgetType.QUICK_STRIP,
        HomeWidgetType.CALENDAR,
        HomeWidgetType.HABITS
    ),
    val focusCodeEnabled: Boolean = true,
    val focusCodeLength: Int = 4,
    val perAppLimitsMin: Map<String, Int> = emptyMap(),
    val dailyScreenGoalMin: Int = 120,
    val dailyGameCapMin: Int = 20,
    val gameUsedTodaySec: Int = 0,
    val gameUsedDate: String = "",
    val pagerOnDnd: Boolean = true,
    val pagerHold3Sec: Boolean = true,
    val pagerScheduleEnabled: Boolean = false,
    val pagerStartHour: Int = 22,
    val pagerEndHour: Int = 7,
    val tempUnit: TempUnit = TempUnit.C,
    val tz1: String = "",
    val tz2: String = "",
    val tz3: String = "",
    val lockScreenText: String = "",
    val habits: List<HabitItem> = listOf(
        HabitItem("h1", "Read 10 pages"),
        HabitItem("h2", "Walk 20 minutes"),
        HabitItem("h3", "No phone in bed")
    ),
    val checklist: List<ChecklistItem> = emptyList(),
    val checklistArchive: List<ChecklistItem> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val countdowns: List<CountdownItem> = emptyList(),
    val lastArchiveDay: String = ""
)

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("smarterphone_custom_v2", Context.MODE_PRIVATE)

    fun load(): LauncherSettings {
        val raw = prefs.getString("state_json", null) ?: return LauncherSettings()
        return try {
            fromJson(JSONObject(raw)).let { archiveMidnightChecklist(it) }
        } catch (_: Exception) {
            LauncherSettings()
        }
    }

    fun save(s: LauncherSettings) {
        prefs.edit().putString("state_json", toJson(s).toString()).apply()
    }

    fun exportJson(s: LauncherSettings): String = toJson(s).toString(2)

    fun importJson(raw: String): LauncherSettings? = try {
        val s = fromJson(JSONObject(raw))
        save(s)
        s
    } catch (_: Exception) {
        null
    }

    fun resetAll(): LauncherSettings {
        prefs.edit().clear().apply()
        return LauncherSettings()
    }

    fun applyDailyRollover(s: LauncherSettings): LauncherSettings {
        val today = LocalDate.now().toString()
        if (s.lastArchiveDay == today && s.gameUsedDate == today) return s
        val stillActive = s.checklist.filter { !it.done || it.doneDate == today }
        val newlyArchived = s.checklist.filter { it.done && it.doneDate != today }
        val updated = s.copy(
            checklist = stillActive,
            checklistArchive = (newlyArchived + s.checklistArchive).take(100),
            lastArchiveDay = today,
            gameUsedTodaySec = if (s.gameUsedDate == today) s.gameUsedTodaySec else 0,
            gameUsedDate = today
        )
        save(updated)
        return updated
    }

    private fun archiveMidnightChecklist(s: LauncherSettings): LauncherSettings = applyDailyRollover(s)

    private fun toJson(s: LauncherSettings): JSONObject = JSONObject().apply {
        put("themeId", s.themeId.name)
        put("darkMode", s.darkMode)
        put("highContrast", s.highContrast)
        put("fontId", s.fontId.name)
        put("customPaperHex", s.customPaperHex)
        put("customInkHex", s.customInkHex)
        put("customAccentHex", s.customAccentHex)
        put("hideStatusBar", s.hideStatusBar)
        put("twoColumnEssentials", s.twoColumnEssentials)
        put("essentials", JSONArray(s.essentials))
        put("hiddenApps", JSONArray(s.hiddenApps.toList()))
        put("renamedApps", JSONObject(s.renamedApps))
        put("activeWidgets", JSONArray(s.activeWidgets.map { it.name }))
        put("focusCodeEnabled", s.focusCodeEnabled)
        put("focusCodeLength", s.focusCodeLength)
        put("perAppLimitsMin", JSONObject(s.perAppLimitsMin))
        put("dailyScreenGoalMin", s.dailyScreenGoalMin)
        put("dailyGameCapMin", s.dailyGameCapMin)
        put("gameUsedTodaySec", s.gameUsedTodaySec)
        put("gameUsedDate", s.gameUsedDate)
        put("pagerOnDnd", s.pagerOnDnd)
        put("pagerHold3Sec", s.pagerHold3Sec)
        put("pagerScheduleEnabled", s.pagerScheduleEnabled)
        put("pagerStartHour", s.pagerStartHour)
        put("pagerEndHour", s.pagerEndHour)
        put("tempUnit", s.tempUnit.name)
        put("tz1", s.tz1)
        put("tz2", s.tz2)
        put("tz3", s.tz3)
        put("lockScreenText", s.lockScreenText)
        put("lastArchiveDay", s.lastArchiveDay)
        put("habits", JSONArray().apply {
            s.habits.forEach { h ->
                put(JSONObject().put("id", h.id).put("name", h.name).put("doneDate", h.doneDate))
            }
        })
        put("checklist", JSONArray().apply {
            s.checklist.forEach { c ->
                put(JSONObject().put("id", c.id).put("text", c.text).put("done", c.done).put("doneDate", c.doneDate))
            }
        })
        put("checklistArchive", JSONArray().apply {
            s.checklistArchive.forEach { c ->
                put(JSONObject().put("id", c.id).put("text", c.text).put("done", c.done).put("doneDate", c.doneDate))
            }
        })
        put("notes", JSONArray().apply {
            s.notes.forEach { n ->
                put(JSONObject().put("id", n.id).put("body", n.body).put("updatedAt", n.updatedAt))
            }
        })
        put("countdowns", JSONArray().apply {
            s.countdowns.forEach { d ->
                put(JSONObject().put("id", d.id).put("name", d.name).put("epochDay", d.epochDay).put("yearly", d.yearly))
            }
        })
    }

    private fun fromJson(j: JSONObject): LauncherSettings {
        fun strList(key: String): List<String> {
            val arr = j.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotEmpty() } }
        }
        val renamed = mutableMapOf<String, String>()
        j.optJSONObject("renamedApps")?.let { obj ->
            obj.keys().forEach { k -> renamed[k] = obj.optString(k) }
        }
        val limits = mutableMapOf<String, Int>()
        j.optJSONObject("perAppLimitsMin")?.let { obj ->
            obj.keys().forEach { k -> limits[k] = obj.optInt(k, 30) }
        }
        val widgets = if (j.has("activeWidgets")) {
            strList("activeWidgets").mapNotNull { name ->
                runCatching { HomeWidgetType.valueOf(name) }.getOrNull()
            }
        } else {
            listOf(HomeWidgetType.QUICK_STRIP, HomeWidgetType.CALENDAR, HomeWidgetType.HABITS)
        }

        val habits = j.optJSONArray("habits")?.let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HabitItem(o.optString("id"), o.optString("name"), o.optString("doneDate"))
            }
        } ?: LauncherSettings().habits

        fun parseCheck(key: String): List<ChecklistItem> = j.optJSONArray(key)?.let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ChecklistItem(o.optString("id"), o.optString("text"), o.optBoolean("done"), o.optString("doneDate"))
            }
        } ?: emptyList()

        val notes = j.optJSONArray("notes")?.let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                NoteItem(o.optString("id"), o.optString("body"), o.optLong("updatedAt"))
            }
        } ?: emptyList()

        val countdowns = j.optJSONArray("countdowns")?.let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                CountdownItem(o.optString("id"), o.optString("name"), o.optLong("epochDay"), o.optBoolean("yearly"))
            }
        } ?: emptyList()

        return LauncherSettings(
            themeId = runCatching { LauncherThemeId.valueOf(j.optString("themeId", "PAPER")) }.getOrDefault(LauncherThemeId.PAPER),
            darkMode = j.optBoolean("darkMode", false),
            highContrast = j.optBoolean("highContrast", false),
            fontId = runCatching { LauncherFontId.valueOf(j.optString("fontId", "PLEX_MONO")) }.getOrDefault(LauncherFontId.PLEX_MONO),
            customPaperHex = j.optString("customPaperHex", "#0E1117"),
            customInkHex = j.optString("customInkHex", "#E6EDF3"),
            customAccentHex = j.optString("customAccentHex", "#58A6FF"),
            hideStatusBar = j.optBoolean("hideStatusBar", false),
            twoColumnEssentials = j.optBoolean("twoColumnEssentials", false),
            essentials = strList("essentials"),
            hiddenApps = strList("hiddenApps").toSet(),
            renamedApps = renamed,
            activeWidgets = widgets,
            focusCodeEnabled = j.optBoolean("focusCodeEnabled", true),
            focusCodeLength = j.optInt("focusCodeLength", 4),
            perAppLimitsMin = limits,
            dailyScreenGoalMin = j.optInt("dailyScreenGoalMin", 120),
            dailyGameCapMin = j.optInt("dailyGameCapMin", 20),
            gameUsedTodaySec = j.optInt("gameUsedTodaySec", 0),
            gameUsedDate = j.optString("gameUsedDate", ""),
            pagerOnDnd = j.optBoolean("pagerOnDnd", true),
            pagerHold3Sec = j.optBoolean("pagerHold3Sec", true),
            pagerScheduleEnabled = j.optBoolean("pagerScheduleEnabled", false),
            pagerStartHour = j.optInt("pagerStartHour", 22),
            pagerEndHour = j.optInt("pagerEndHour", 7),
            tempUnit = runCatching { TempUnit.valueOf(j.optString("tempUnit", "C")) }.getOrDefault(TempUnit.C),
            tz1 = j.optString("tz1", ""),
            tz2 = j.optString("tz2", ""),
            tz3 = j.optString("tz3", ""),
            lockScreenText = j.optString("lockScreenText", ""),
            habits = habits,
            checklist = parseCheck("checklist"),
            checklistArchive = parseCheck("checklistArchive"),
            notes = notes,
            countdowns = countdowns,
            lastArchiveDay = j.optString("lastArchiveDay", "")
        )
    }
}
