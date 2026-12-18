# SmarterPhone Custom

[![Download Latest APK](https://img.shields.io/github/v/release/LahiruPramuditha2003/SmarterPhone-Custom-Android12?label=Download%20APK&color=2EA043&logo=android&logoColor=white)](https://github.com/LahiruPramuditha2003/SmarterPhone-Custom-Android12/releases/latest)
[![Build APK](https://github.com/LahiruPramuditha2003/SmarterPhone-Custom-Android12/actions/workflows/build-apk.yml/badge.svg)](https://github.com/LahiruPramuditha2003/SmarterPhone-Custom-Android12/actions/workflows/build-apk.yml)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)

A clean-room, open-source **minimalist retro Android launcher** built with Kotlin and Jetpack Compose. Designed for distraction-free daily use with **zero ads, zero telemetry, zero Play Billing, and zero cloud lock-in**.

> **[Download the Latest APK directly from Releases](https://github.com/LahiruPramuditha2003/SmarterPhone-Custom-Android12/releases/latest)** — no GitHub account required.

---

## Features

### Minimalist Home & Modular Widgets
- **Clean Typography-First Home**: Large clock with up to 3 world time zones (powered by a bundled 1,100+ city offline GeoNames database), live temperature (`°C` / `°F` / both), battery level, and a visual **Daily Screen-Time Budget Bar**.
- **Gesture Navigation**: Swipe left anywhere on Home for **All Apps**, swipe right for **Insights**, or use the bottom retro dock (`GAMES · TOOLS · INSIGHTS · APPS · SET`).
- **8 Toggleable Home Widgets**:
  - **Quick Hardware Strip** (Torch, Pager Mode, Calculator, Phone Cleanup)
  - **Today's Calendar Events**
  - **Daily Habits** (3 daily check-off slots)
  - **Checklist Preview**
  - **Quick Notes Preview**
  - **Pomodoro Focus Timer** (25-minute deep focus timer with haptic alert)
  - **Now Playing Bar** (live media metadata + prev / play-pause / next controls)
  - **Next Countdown**
- **Customizable Essentials**: Pin up to 12 essential apps in 1-column list or 2-column grid layout, rename or hide apps, and launch Work Profile apps seamlessly.

### Mindful Focus & Pager Mode
- **Focus Code Friction Gate**: Require typing a random 4-, 6-, or 8-digit code before opening non-essential apps so you pause and decide intentionally.
- **Per-App Daily Limits**: Long-press any app in the App Drawer to assign a daily limit (`15m`, `30m`, `60m`) that escalates to an 8-digit Focus Code once exceeded.
- **Pager Mode**: Strips your phone down to a clock, battery indicator, and notifications that broke through Do Not Disturb. Supports auto-triggering on DND, overnight schedule (`22:00–07:00`), and a 3-second hold-to-leave guard.
- **Insights & Digital Wellbeing**: Real on-device screen time, unlock count, longest phone-free break, daily notification counter, and per-app breakdown.

### 9 Themes, 4 Fonts & Wallpaper Studio
- **9 Built-in Themes**: *Paper*, *Organizer LCD*, *Backlight*, *Amber*, *Terminal*, *Crash*, *Color*, *AMOLED Black*, and **Custom Hex Studio** (live Paper / Ink / Accent color previews).
- **Display Modes**: Light/Dark toggle, High Contrast mode, optional status bar hiding, and 4 fonts (*IBM Plex Mono*, *Silkscreen Pixel*, *Clean Sans*, *Classic Serif*).
- **Lock Screen & Wallpaper Studio**: 12 procedural pixel wallpapers (*Plain, Cassette, Cubes, Equaliser, Floppy, Globe, Grid, Hills, Moon, Rays, Skyline, Telly*) plus a **Floyd-Steinberg 1-bit Photo Dither** generator with optional lock-screen reminder text.

### 9 Built-in Utilities & Phone Cleanup
- **Calculator** with expression history line
- **Checklist** with automatic midnight archiving and restore
- **Plain-Text Notes** saved locally with instant back-save
- **Timer & Stopwatch** with Android `AlarmManager` countdown alerts
- **Days Countdowns** with yearly recurring rollover
- **Offline Unit Converter** (length, weight, temperature, volume)
- **Currency Converter** (160+ live currencies via ExchangeRate-API + bundled offline fallback)
- **Phone Cleanup & Hygiene** (live RAM/storage/battery vitals, Downloads/Documents scanner for APKs, temp/log files, large files >25 MB, empty folders, and 30-day unused app audit)

### 12 Offline Retro Games + Game Guard
- **Arcade Collection**: *Snake, Blocks (Tetris), 2048 (touch swipe + D-pad), Minesweeper (flood-fill + safe first click), Pairs, Sudoku, Retro Pong, Bricks, Raiders, Checkers, Chess, Solitaire*.
- **Daily Game Guard**: Optional daily play-time cap (`Off / 15m / 20m / 30m`) to keep quick breaks short.

### Privacy & Local Backup
- All settings, notes, checklists, habits, and countdowns stay on your device.
- **Zero-Cloud JSON Backup**: Copy your full configuration to clipboard or paste it back to restore on any device.

---

## Download & Install APK

### Option 1: From GitHub Releases (Recommended)
1. Open the [**Releases**](https://github.com/LahiruPramuditha2003/SmarterPhone-Custom-Android12/releases) page.
2. Download `SmarterPhone-Custom-v*.apk` on your Android device.
3. Open the downloaded file and allow **Install unknown apps** if prompted.

### Option 2: Latest Build from GitHub Actions
1. Open the [**Actions**](https://github.com/LahiruPramuditha2003/SmarterPhone-Custom-Android12/actions/workflows/build-apk.yml) tab.
2. Click the latest green workflow run (or click **Run workflow** to trigger a fresh build).
3. Scroll to **Artifacts** → download **SmarterPhone-Custom-APK**, unzip it, and install the `.apk`.

---

## First-Time Android Setup

After installing, open **SET → PHONE** inside the launcher. Each item displays its live grant status:

1. **Set as Default Home Launcher** — makes SmarterPhone your Home screen.
2. **Usage Access** — enables Screen Time, Longest Break, Insights, Per-App Limits, and the 30-day Unused Apps audit.
3. **Notification Access** — enables Pager Mode inbox, daily notification count, and Now Playing media controls.
4. **All Files Access** *(optional, inside Tools → Phone Cleanup)* — enables scanning `Downloads` and `Documents` for old APKs, temp files, and large files.

---

## Building from Source

### Cloud Build (GitHub Actions — No PC Required)
Fork this repository and run the **Build SmarterPhone Custom APK** workflow from the **Actions** tab. Pushing a version tag (for example `v2.0.1`) automatically builds and attaches the APK and its `.sha256` checksum to a new GitHub Release.

### Local Build
Requirements: **JDK 17**, **Android SDK (API 34)**, and **Gradle 8.7**.

```bash
git clone https://github.com/LahiruPramuditha2003/SmarterPhone-Custom-Android12.git
cd SmarterPhone-Custom-Android12
gradle assembleRelease --no-daemon
```

The output APK is generated at `app/build/outputs/apk/release/app-release.apk`.

### Optional: Signing Releases with Your Own Keystore
By default, release builds fall back to Android's debug signing key so anyone can build and sideload with zero setup. To sign CI builds with your own persistent release keystore, add these four repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Description |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded `.jks` / `.keystore` file (`base64 -w 0 release.keystore`) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias inside the keystore |
| `KEY_PASSWORD` | Key password |

---

## Permissions Transparency

| Permission | Purpose | Required? |
| :--- | :--- | :--- |
| `QUERY_ALL_PACKAGES` | List and launch installed apps in Essentials & App Drawer | Yes (core launcher) |
| `PACKAGE_USAGE_STATS` | Screen time, unlocks, longest break, per-app limits, unused apps | Optional |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Pager Mode inbox, notification counter, Now Playing controls | Optional |
| `ACCESS_NOTIFICATION_POLICY` | Detect Do Not Disturb state to auto-enter Pager Mode | Optional |
| `READ_CALENDAR` | Show today's upcoming events in the Calendar widget | Optional |
| `ACCESS_COARSE_LOCATION` | Fetch local temperature from Open-Meteo | Optional |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Fetch optional weather (Open-Meteo) & live currency rates (ExchangeRate-API) | Optional |
| `SET_WALLPAPER` | Apply pixel wallpapers & 1-bit dithered photos | Optional |
| `SCHEDULE_EXACT_ALARM` / `POST_NOTIFICATIONS` / `VIBRATE` | Countdown timer alerts & Pomodoro haptics | Optional |
| `MANAGE_EXTERNAL_STORAGE` / storage | Scan & delete selected APK/temp/large files in Phone Cleanup | Optional |

---

## Project Structure

```text
app/src/main/
├── assets/
│   ├── cities.tsv                  # Offline world clock database (GeoNames)
│   └── licenses/                   # Font OFL licenses
├── java/co/smarterphone/custom/
│   ├── MainActivity.kt             # Navigation, lifecycle refresh, Home intent handling
│   ├── data/
│   │   ├── PrefsStore.kt           # Local JSON persistence & midnight rollover
│   │   ├── SystemRepos.kt          # Apps, UsageStats, Calendar, Weather, Storage, Vitals
│   │   ├── ThemeEngine.kt          # 9 palettes + Custom Hex + 4 font families
│   │   ├── NotificationMonitorService.kt # Pager inbox & live MediaSession controller
│   │   └── TimerAlarmReceiver.kt   # Countdown alarm notifications
│   └── ui/
│       ├── UiCommon.kt             # Shared RetroTopBar, RetroCard, RetroButton, RetroTextField
│       ├── HomeScreen.kt           # Clock, budget bar, swipe nav, widgets, essentials
│       ├── AppDrawerScreen.kt      # Search, pin, rename, hide, per-app daily limits
│       ├── FocusAndPagerScreens.kt # Focus Code gate, Pager Mode, Insights
│       ├── ToolsScreens.kt         # Calculator, Checklist, Notes, Timer, Days, Units, Currency
│       ├── CleanupScreen.kt        # System vitals, junk/large file scanner, unused apps
│       ├── WallpaperStudioScreen.kt# 12 procedural pixel wallpapers + 1-bit photo dither
│       ├── GamesHubScreen.kt       # 12 offline retro games + Game Guard
│       └── SettingsScreen.kt       # Screen, Home, Focus, Phone & JSON backup tabs
└── res/                            # Fonts, vector launcher icon, themes, strings
```

---

## Credits & Third-Party Assets
- **IBM Plex Mono** & **Silkscreen** fonts — SIL Open Font License 1.1 (see `app/src/main/assets/licenses/`).
- **World Cities Database** — [GeoNames](https://www.geonames.org/) (CC BY 4.0).
- **Optional Online Data** — Weather via [Open-Meteo](https://open-meteo.com/) and exchange rates via [ExchangeRate-API](https://www.exchangerate-api.com/).
