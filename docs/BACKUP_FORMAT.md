# Veyra Backup Format (`*.veyra`)

Backups are UTF-8 JSON, exported via the Storage Access Framework
(`ACTION_CREATE_DOCUMENT`) and imported via `ACTION_OPEN_DOCUMENT`.

## Schema

```jsonc
{
  "format": "veyra",            // fixed discriminator
  "version": 1,                 // bumped on breaking changes
  "exportedAt": 1757000000000,  // epoch millis
  "appVersion": "1.0.0",
  "deviceModel": "Google Pixel 9",
  "settings": { ...LauncherPrefs JSON... }
}
```

`settings` is exactly the persisted `LauncherPrefs` object (spaces, themes,
drawer, gestures, focus, hidden apps, favorites, …), so restore reproduces the
running configuration 1:1.

## Validation (import path)

`BackupValidator` (pure, unit-tested):

1. Parseable JSON ?
2. `format == "veyra"` ?
3. `MinSupportedVersion <= version <= CURRENT_VERSION` ?
4. `settings.spaces` non-empty ?

On any failure the import is **rejected with a message** and the current
configuration is untouched. On success `LauncherPrefs.migrate()` runs, applying
any forward migrations before the config replaces the live state.

`BackupManager.restore()` performs `readAndValidate()` then a single atomic write.
A failed restore never destroys existing data.

## Version policy

- `version` is bumped for breaking model changes.
- New fields are added with defaults so old backups keep working
  (`ignoreUnknownKeys = true` + `encodeDefaults = true` are set on the codec).
- Future importers will still accept older `version`s through migration chains if
  they ever diverge from `CURRENT_VERSION`.

## What is NOT in the backup (by design)

- App icons, widgets host ids, usage stats, cached weather — all rebuildable.
- App binaries. Restore only re-validates package presence at runtime and drops
  placements whose package is gone.