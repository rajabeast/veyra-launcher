# Veyra Launcher

A production-quality Android launcher built from the approved design in `design/`.
The design folder is the source of truth for the UX; this repository is the real,
functional Android implementation.

## What it is

- A real **Home application** (`ACTION_MAIN` / `CATEGORY_HOME` / `CATEGORY_DEFAULT`).
- Discovers every **installed launchable app** through `PackageManager`.
- Launches apps safely, handles installs/uninstalls/updates while running.
- Home screen with live clock, mood selector, real context cards (Now Playing via
  `MediaSession`, next calendar event via `CalendarContract`, weather via Open-Meteo),
  an app grid + dock persisted per Space.
- **App Drawer** with Grid / List / Smart Categories / Alphabetical / Usage / Hybrid.
- **Universal Search** — debounced, async: apps, system settings intents
  (wifi, bluetooth, battery…), Veyra settings routes, recent searches.
- **Flow Rail**, **Favorites**, long-press **App Popup** with real shortcuts and widgets.
- **Widget Shelf / home widgets** — a real `AppWidgetHost`.
- **Spaces** (Personal/Work/Gaming/Travel/Study + custom) that isolate home layout,
  favorites, hidden-apps overlay and theme.
- **Focus Mode**, **Hidden Apps**, **Theming** (6 presets × 6 accents, light/dark,
  dynamic colors, motion intensity), **Gesture Mapping**, **Backup & Restore**
  (versioned `.veyra` files), **Migration** (honest about unsupported formats),
  **Smart Suggestions**, **Privacy dashboard**, **Accessibility** settings.
- Everything is persisted via **DataStore** (versioned JSON config) with migration
  hooks and full backup/restore.

Non-goals stated up front: system alert "Back"/"Home"/"Overview" gestures cannot be
remapped by a launcher; the notification shade cannot be opened programmatically;
other launchers' proprietary backup formats are not claimed to be readable.

## Building

Requires JDK 17 and the Android SDK (platform 35).

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
./gradlew :app:assembleDebug
```

Install:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Set as Home: system Settings → Apps → Default apps → Home app → Veyra.

## Tests

```bash
./gradlew :app:testDebugUnitTest
```

Unit tests cover categorization, sorting, search, gestures, backup validation and
configuration models (see `app/src/test/java/com/veyra/launcher`).

## Documentation

See `docs/`:

- `docs/ARCHITECTURE.md` — packages, data flow, state management, persistence.
- `docs/BACKUP_FORMAT.md` — the versioned `.veyra` schema and restore rules.
- `docs/ANDROID_LIMITATIONS.md` — what Android permits and how the launcher degrades.
- `docs/TESTING.md` — manual QA checklist mapped from the 21 design screens.