<p align="center">
  <img src="assets/habitflow-icon-512.png" width="112" alt="HabitFlow App Icon" />
</p>

<h1 align="center">HabitFlow</h1>

<p align="center">
  <strong>Offline-first Android habit, routine, task, focus timer, and hydration companion built with Kotlin, Jetpack Compose, Material 3, Room, and Liquid Glass Spatial UI.</strong>
</p>

<p align="center">
  <img src="assets/icon-preview.png" width="540" alt="HabitFlow Adaptive and Themed Icons" />
</p>

---

## Screenshots

| Home | Habits | Routine |
| :---: | :---: | :---: |
| <img src="assets/screenshots/home.jpg" width="220" alt="HabitFlow Home" /> | <img src="assets/screenshots/habits.jpg" width="220" alt="HabitFlow Habits" /> | <img src="assets/screenshots/routine.jpg" width="220" alt="HabitFlow Routine" /> |

| Tasks | Hydration | Settings |
| :---: | :---: | :---: |
| <img src="assets/screenshots/tasks.jpg" width="220" alt="HabitFlow Tasks" /> | <img src="assets/screenshots/hydration.jpg" width="220" alt="HabitFlow Hydration" /> | <img src="assets/screenshots/settings.jpg" width="220" alt="HabitFlow Settings" /> |

## Key Features

- **Habits, Streaks & Scheduling (`HabitScheduleEngine` + `StreakCalculator`)**:
  - Supports daily, flexible weekly (`1..6x/week`), interval (`Every X days`), negative/avoid, and quantitative habits with custom increments, sub-step checklists, vacations, and optional Second Chances.
  - Timezone-safe local calendar streak computation with logical day-cutoff support, planned time-of-day, duration, snooze, and hourly repeat windows.
- **Tasks & 155+ Icons / Emojis**:
  - Prioritize, pin, reorder, search, and tag tasks with natural-language smart schedule parsing (`SmartTitleParser`), custom due times, and a shared searchable **155+ Material Rounded Icon & Emoji picker** across Habits and Tasks.
- **Focus & Pomodoro Timer**:
  - Dedicated Focus timer sheet with interactive dial & quick-preset time selection, custom focus/break intervals and round counts, and Room-persisted session logs (`FocusSessionEntity`).
- **Daily Routines & Hydration Tracker**:
  - Morning / Afternoon / Evening routines with drag-and-drop ordering.
  - Zero-allocation sculpted Liquid Glass carafe vessel (`SpatialLiquidVessel`), beverage switcher, single-tap `+150` / `+250` / `+500` ml containers, beverage mix breakdown, and 7-day rhythm chart.
- **Liquid Glass Spatial UI (Vitro AGSL + Manual Power Controls)**:
  - Floating glass pill bottom navigation bar & wide-screen navigation rail powered by Vitro shaders with gravity-sensor tilt specular highlights and Spring Physics motion.
  - Full optical controls (Subtle / Balanced / Liquid presets, refraction, dispersion, blur, Fresnel, glare, JSON import/export), **manual Tonal Translucent (Power Saver) ON/OFF toggle**, **Auto 60 FPS step-down toggle**, and **Reduce Transparency** support.
  - Built-in curated art, mesh gradients, geometric patterns, solid tones, or personal gallery photos with HCT Material 3 dynamic theme generation.
- **Interactive Home Screen Widgets (with Optional Glass Mode)**:
  - **Today's Habits (`HabitsWidgetProvider`)**, **To-Do List (`TodosWidgetProvider`)**, **Hydration Quick-Log (`WaterWidgetProvider`)**, **Consistency Heatmap (`HeatmapWidgetProvider`)**, and **Stats Overview (`StatsWidgetProvider`)** with per-widget glass/solid style, light/dark/system theme, and transparency controls (`WidgetConfigActivity`).
- **100% Offline & Private**:
  - Room `2.7.0` (schema `v33`, non-destructive migrations `v24 -> v33`), DataStore Preferences, local JSON backup/restore via Storage Access Framework, and zero cloud tracking.

## Project Structure (`com.habitflow.app`)

- `data/` — Room entities/DAO/migrations (`db/`), `repository/`, `preferences/`, `backup/`, `time/`
- `notification/` — `AlarmManager` exact/inexact scheduling & broadcast receivers
- `ui/features/` — Screen & sheet modules (`home`, `habits`, `routine`, `tasks`, `water`, `focus`, `monthly`, `settings`, `onboarding`)
- `ui/glass/` & `ui/theme/` & `ui/wallpaper/` — Vitro AGSL glass engine, spring motion tokens, HCT color schemes, dynamic wallpapers
- `ui/components/` — Reusable design-system cards, icons/emojis catalog (`HabitIconCatalog`), pickers (`IconPickerComponents`), time selectors, progress rings
- `widget/` — AppWidget providers, RemoteViews list factories, and per-widget glass configurator

## Downloads & Assets

- **GitHub Releases**: [Latest Release (`v2.1.0`)](https://github.com/Shadow-240809/Habitflow/releases/latest)
- [`assets/HabitFlow-debug.apk`](assets/HabitFlow-debug.apk) — Installable Android Debug APK (`com.habitflow.app`, `minSdk 24`, `targetSdk 36`)
- [`assets/habitflow-source.zip`](assets/habitflow-source.zip) — Tracked project source code archive
- [`assets/habitflow-icon-512.png`](assets/habitflow-icon-512.png) — 512x512 app icon
- [`assets/habitflow-mark.svg`](assets/habitflow-mark.svg) — Master vector brand mark (`HabitFlowMark`)
- [`assets/icon-preview.png`](assets/icon-preview.png) — Squircle, Round, and Android 13+ monochrome icon preview

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & Build | Kotlin `2.4.21`, AGP `9.1.1`, KSP `2.3.5`, `minSdk 24` / `targetSdk 36` |
| UI & Navigation | Jetpack Compose (`2026.11.01` BOM), Material 3 `1.5.0`, Navigation Compose `2.8.9` |
| Glass & Motion | Vitro `0.1.0` AGSL Liquid Glass + Spring Physics Motion System |
| Persistence & Backup | Room `2.7.0` (`v33`), DataStore Preferences `1.1.7`, Kotlinx Serialization JSON `1.7.3` |
| Background & Widgets | WorkManager `2.10.0`, AlarmManager Reminders, 5 Native `AppWidgetProvider`s |

## Build & Test

```bash
# Run pure JVM domain, streak, focus, backup & widget unit tests
./gradlew testDebugUnitTest --tests "com.habitflow.app.ExampleUnitTest" --tests "com.habitflow.app.StreakParityUnitTest"

# Build debug APK
./gradlew assembleDebug
```
