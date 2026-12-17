<div align="center">

# Veyra Launcher

**A modern, privacy-first Android launcher — adaptive home, universal search, Spaces, and deep customization.**

Built with Kotlin + Jetpack Compose. Design-first: every screen is implemented from the approved HTML prototypes in [`design/`](design/).

`minSdk 29` · `targetSdk 35` · Kotlin 2.1 · Compose BOM 2025.02 · AGP 8.9

</div>

---

## What is Veyra?

Veyra is a **real Android home launcher** — not a mock UI. It registers as your device's Home app, discovers every installed application through the system `PackageManager`, launches them, hosts real Android widgets, and persists your entire setup locally.

> **Design as source of truth** — the [`design/`](design/) folder contains the 21 approved prototype screens (onboarding, home moods, drawer, search, Flow Rail, widgets, Spaces, theming, gestures, backup…). The implementation matches them screen-for-screen.

## Features

| | |
|---|---|
| 🏠 **Real launcher** | Registers as Home (`CATEGORY_HOME`), survives process death, tracks app install/uninstall/update live |
| 🔍 **Universal Search** | Debounced search across apps, system settings ("wifi", "bluetooth"…), and Veyra's own settings — with recent searches |
| 🚄 **Flow Rail** | Edge-swipe quick panel with frequent apps and actions |
| 🗂 **App Drawer** | Grid · List · Smart categories · Alphabetical · Usage · Hybrid — all lazy-rendered |
| 🧩 **Real widgets** | Full `AppWidgetHost` integration: discover, bind (with system consent), render, resize, remove |
| 🌗 **Spaces** | Personal / Work / Gaming / Travel / Study — isolated home layout, favorites, hidden apps and theme per Space |
| 🎯 **Focus Mode** | Hide distracting apps across home, drawer and search; levels + schedule |
| 🎨 **Theming** | 6 theme presets × 6 accents, light/dark, Material You dynamic color, motion intensity |
| 👆 **Gesture mapping** | Swipe / double-tap / long-press / two-finger / pinch → configurable actions |
| 🔒 **Privacy-first** | Hidden apps, app-lock, privacy dashboard, local-only data, honest permission requests |
| 💾 **Backup & Restore** | Versioned `.veyra` files with strict validation — a failed restore never touches your config |
| ♿ **Accessibility** | TalkBack support, text scaling, high contrast, reduced motion |

## Screenshots

High-fidelity prototypes of every screen live in [`design/`](design/) — open `design/index.html` in a browser for the full gallery.

## Getting started

### Requirements

- JDK 17
- Android SDK (platform 35)
- Android device or emulator on Android 10 (API 29)+

### Build

```bash
git clone https://github.com/<your-username>/veyra-launcher.git
cd veyra-launcher

# point local.properties at your SDK (or set ANDROID_HOME)
./gradlew :app:assembleDebug
```

The debug APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

### Install & set as Home

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then: **System Settings → Apps → Default apps → Home app → Veyra**.

### Run tests

```bash
./gradlew :app:testDebugUnitTest
```

Covers app categorization, sorting, universal search ranking, gesture mapping, backup validation and the configuration model.

## Architecture

Clean, feature-packaged structure — UI → ViewModel/state → domain (pure Kotlin) → repositories → Android system APIs.

```
core/       design system, tokens, shared components, system actions
data/       PackageManager discovery, DataStore config, widgets, usage, backup
domain/     pure logic: sorting, categorizing, search, gestures, backup validation
feature/    home, drawer, search, flow rail, favorites, popup, onboarding, widgets
settings/   Settings hub + 10 sub-screens
```

Full details in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

## Documentation

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — packages, data flow, persistence
- [`docs/BACKUP_FORMAT.md`](docs/BACKUP_FORMAT.md) — the versioned `.veyra` schema
- [`docs/ANDROID_LIMITATIONS.md`](docs/ANDROID_LIMITATIONS.md) — what Android permits and how Veyra degrades gracefully
- [`docs/TESTING.md`](docs/TESTING.md) — 30-step manual QA checklist

## Honest about Android's limits

Veyra never fakes functionality. Where Android forbids something (remapping system Back/Home gestures, opening the notification shade, reading other launchers' proprietary backups), the UI says so explicitly instead of pretending. See [`docs/ANDROID_LIMITATIONS.md`](docs/ANDROID_LIMITATIONS.md).

## Permissions

Only `QUERY_ALL_PACKAGES` is essential (a launcher must enumerate installed apps). Everything else — location, calendar, usage access — is **optional** and features degrade gracefully when denied. No data ever leaves the device.

## License

[MIT](LICENSE)
