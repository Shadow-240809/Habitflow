<p align="center">
  <img src="assets/habitflow-icon-512.png" width="112" alt="HabitFlow App Icon" />
</p>

<h1 align="center">HabitFlow</h1>

<p align="center">
  <strong>Offline-first Android habit, routine, task, and hydration companion built with Kotlin, Jetpack Compose, Material 3, Room, and Liquid Glass Spatial UI.</strong>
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

- **Habits & Daily Streaks**: Daily (`7x/week`) and flexible weekly (`1..6x/week`) habit tracking powered by timezone-safe local calendar streak calculation (`StreakCalculator`), detailed habit views, and monthly completion heatmaps.
- **Daily Routines & Priority Tasks**: Structured Morning / Afternoon / Evening routines with drag-and-drop ordering, alongside prioritized tasks with completion tracking and undo snackbars.
- **Redesigned Hydration Panel**: Zero-allocation sculpted Liquid Glass carafe vessel (`SpatialLiquidVessel`), direct beverage switcher (`Water`, `Sparkling`, `Herbal Tea`, `Electrolytes`), single-tap container pills (`+150` / `+250` / `+500` ml), beverage mix breakdown bar, 7-day goal-line chart, and custom target sheets.
- **Interactive Android Home Screen Widgets**:
  - **Today's Habits (`4x2`)**: Live completion progress bar, streak badges, and 1-tap checklist toggles synced directly with Room.
  - **Hydration Quick-Log (`3x2`)**: Live goal progress bar, `+150` / `+250` / `+500` quick logging, contextual `Undo`, and 1-tap widget pinning from Settings.
- **Liquid Glass & Custom Wallpapers**:
  - Floating glass pill bottom navigation bar & wide-screen navigation rail powered by Vitro shaders with automatic **60 FPS Power Saver step-down**.
  - Built-in curated art, animated mesh gradients, geometric patterns, solid tones, or personal gallery photos (Photo Picker + `OpenDocument` fallback) with HCT accent extraction.
- **100% Offline & Private**: Room database, DataStore Preferences, local JSON backup/restore via Storage Access Framework, and zero cloud tracking.

## Downloads & Assets

- **GitHub Releases**: [Latest Release (`v2.0.0`)](https://github.com/Shadow-240809/Habitflow/releases/latest)
- [`assets/HabitFlow-debug.apk`](assets/HabitFlow-debug.apk) — Installable Android Debug APK (`minSdk 24`, `targetSdk 36`)
- [`assets/habitflow-source.zip`](assets/habitflow-source.zip) — Full tracked project source code archive
- [`assets/habitflow-icon-512.png`](assets/habitflow-icon-512.png) — 512x512 app icon
- [`assets/habitflow-mark.svg`](assets/habitflow-mark.svg) — Master vector brand mark (`HabitFlowMark`)
- [`assets/icon-preview.png`](assets/icon-preview.png) — Squircle, Round, and Android 13+ monochrome icon preview

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & Build | Kotlin `2.4.21`, AGP `9.1.1`, KSP `2.3.5`, `minSdk 24` / `targetSdk 36` |
| UI & Navigation | Jetpack Compose (`2026.11.01` BOM), Material 3 `1.5.0`, Navigation Compose `2.8.9` |
| Glass & Motion | Vitro `0.1.0` AGSL Liquid Glass + Spring Physics Motion System |
| Persistence & Sync | Room `2.7.0`, DataStore Preferences `1.1.7`, Kotlinx Serialization JSON `1.7.3` |
| Background & Widgets | WorkManager `2.10.0`, AlarmManager Reminders, Native `AppWidgetProvider` + `RemoteViewsService` |

## Build & Test

```bash
# Run pure JVM domain/widget unit tests
./gradlew testDebugUnitTest --tests "com.example.ExampleUnitTest"

# Build debug APK
./gradlew assembleDebug
```
