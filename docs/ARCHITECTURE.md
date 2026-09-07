# Veyra Launcher — Architecture

## Module layout

Single `:app` module, organised by feature rather than by layer:

```
app/src/main/java/com/veyra/launcher/
  core/          design system (tokens, themes, components, containers, system actions)
  data/          repositories + Android data sources
  data/apps      PackageManager discovery, icon cache, package event receiver
  data/prefs     DataStore-backed LauncherPrefs (single versioned JSON blob)
  data/usage     optional UsageStatsManager ranking (degrades gracefully)
  data/widget    AppWidgetManager/AppWidgetHost integration
  data/backup    .veyra export/import
  domain/        pure Kotlin logic (no Android imports): sorting, categorising,
                 search, gestures, backup validation
  launcher/      MainActivity, HOME intent handling, navigation, app root
  feature/       home, drawer, search, flow rail, favorites, popup, onboarding, widgets
  settings/      Settings hub + sub-screens
```

## Dependency direction

```
UI (Compose)
  └── ViewModel / screen state
        └── Use cases / domain objects (pure)
              └── Repositories (AppRepository, SettingsRepository, …)
                    └── Android / system data sources
```

Business logic does not live in composables. Android calls never happen directly
inside UI components — they go through `core/util` (e.g. `AppLauncher`,
`SystemActions`) or repositories.

## State management

- `SettingsRepository.prefs` is a single `StateFlow<LauncherPrefs>` for the whole
  persisted config; UI computes derived state per screen.
- `AppRepository.state` is a `StateFlow<AppLibraryState>` refreshed on resume and
  on package add/remove/change broadcasts while the process is alive.
- All writes are copy-on-write `LauncherPrefs.update { copy(...) }`; the blob is
  small, atomic and versioned, which keeps migration and backup trivial.
- No static mutable globals, no UI references in ViewModels, no stored Contexts.

## Launcher lifecycle

- `MainActivity` registers the HOME intent filters (see manifest).
- On every `STARTED`, `AppRepository.refresh()` re-scans installed apps cheaply.
- A dynamically-registered `PackageEventsReceiver` forwards
  `PACKAGE_ADDED/REMOVED/CHANGED/REPLACED` while the process is alive; combined
  with the resume refresh this covers process death and launcher switches too.
- The home surface stores overlays (drawer/search/rail/favorites/widgets/popup) in
  composition state; Settings is a separate navigation stack so returning from an
  app always restores the launcher.

## Persistence

- **DataStore Preferences** -> one key `veyra_prefs_v1` holding a JSON
  `LauncherPrefs` (kotlinx-serialization). All persisted config lives here,
  including per-space home layouts.
- **Files** -> exported `.veyra` backups (user chosen location) and wallpaper pick.
- Backups are the *only* large/personal payloads and intentionally never live in
  DataStore.

`LauncherPrefs.VERSION` gates future migrations via `LauncherPrefs.migrate()`.

## Icons

`AppIconCache` decodes each package icon once per size into a bounded
`LruCache<BitMap>`; nothing is re-decoded per recomposition and sizes are capped.

## Widgets

`WidgetHostManager` wraps `AppWidgetManager` and `AppWidgetHost`. Host views are
created once per widget id and reused (`remember` keyed by id), the host is only
listening while a widget surface is visible, and bind failures surface a message
instead of crashing.

## Theming

`ThemeConfig` (persisted) -> `VeyraTheme()` maps to a Material `ColorScheme` plus a
`VeyraTokens` CompositionLocal carrying the exact design palette (bg/surfaces/
fg/muted/border/accent/warm/blue/purple/danger). Dynamic colors (S+) are supported
with the user accent re-applied on top.

## Accessing the container

`appContainer()` reads `VeyraApp.container` via `LocalContext` — a tiny manual-DI
node that keeps dependencies explicit without a framework.