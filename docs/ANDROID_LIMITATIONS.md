# Android Platform Limitations & Fallbacks

Veyra only does what Android actually allows. Where the design asks for something
the platform forbids, the neighbourly behaviour is implemented and a clear message
is shown instead.

| Design feature | Android reality | Veyra behaviour |
|---|---|---|
| Gesture → open notification shade | No public API for a non-system app to pull the shade | Info toast: "Android doesn't allow launchers to open the notification shade" |
| Gesture → lock screen | Requires Device Admin (never requested) | Info toast |
| Gesture → Overview / Recents | System-owned gesture | Info toast |
| Remap system Back / Home / Overview edges | Locked by system | Locked rows in Gesture Mapping with lock badge |
| Wi-Fi / Bluetooth "toggle" | `WifiManager.setWifiEnabled` is disabled on modern Android; global BT toggle needs runtime `BLUETOOTH_CONNECT` | Opens the real system settings page |
| Flashlight toggle | Needs CAMERA capability at runtime | `CameraManager.setTorchMode`, guarded, with permission-free-camera fallback message |
| Weather card | Needs location + network | Open-Meteo; card hidden until `ACCESS_COARSE_LOCATION` granted |
| Calendar card | `READ_CALENDAR` | Card hidden until granted |
| Usage ranking (drawer/flow rail) | `PACKAGE_USAGE_STATS` must be user-granted | In-memory session ranking fallback; never blocks |
| Hidden apps "privacy" | Launcher hiding is not secure storage | Warning banner: "does not provide Android-level security" |
| Private Space | Android 14+ only | Button is disabled with an explanatory note on older devices |
| Third-party launcher backups (Nova/Lawnchair…) | Proprietary/undocumented formats | Marked "Not supported" in Migration; Veyra `.veyra` is the supported import path |
| App icon from icon packs | Icon pack = set of Activity aliases potentially | Detected/ignored; icons resolve to providers at runtime (safe, no executables) |

## Package visibility

A launcher is one of the legitimate uses of `QUERY_ALL_PACKAGES`; it is declared
with an explanatory comment. Alternative `PackageManager` filtering is used where
it is sufficient.

## Notifications

No notification listener is requested. The app itself posts no notifications, so
no `POST_NOTIFICATIONS` is demanded at runtime; if the user revokes it the
launcher keeps working.

## Process death / re-creation

App discovery re-runs on every `STARTED`; the config store is DataStore (survives
kills); widget host ids persist in config; after process death the launcher simply
re-renders the persisted home.

## Permissions summary

Everything except `QUERY_ALL_PACKAGES` is optional. Denials degrade features;
basic launcher operation never depends on them.