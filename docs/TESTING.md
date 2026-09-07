# Testing

## Automated

```bash
./gradlew :app:testDebugUnitTest
```

Covers (pure domain, no device needed):

- `AppCategorizerTest` — rule bank for communication/social/finance/shopping/
  entertainment/media/travel/productivity/tools/system + override behaviour.
- `AppSorterTest` — alphabetical, usage, custom ordering, empty input.
- `SearchEngineTest` — prefix/exact ranking, settings actions (wifi/bluetooth),
  Veyra routes, hidden-app exclusion, recents priority.
- `GestureMapperTest` — defaults, persisted overrides, unknown-value fallback, reset.
- `BackupValidatorTest` — valid JSON passes; blank/garbage/wrong-format/too-new/
  too-old/empty-spaces rejected with a friendly reason.
- `LauncherPrefsTest` — Spaces defaults, active-space fallback, theme/drawer/focus
  enum resolution, migration identity.

## Manual QA flow (from the approved design)

Run the app fresh (Home intent) and walk this list:

1. **Install → first launch** → onboarding appears.
2. **Onboarding** → pick a personality → Continue → lands on Home.
3. **Default launcher** → set Veyra as Home in system settings.
4. **Home** → tap an app → launches; missing/removed package shows a toast.
5. **Home → swipe up** (empty area) → drawer opens.
6. **App Drawer** → search filters instantly; long-press shows popup.
7. **Search → "wifi"** → Wi-Fi settings action; "gestures" → Veyra gesture settings.
8. **Home → Flow Rail** (edge pill or swipe left) → frequent apps + actions work.
9. **Flow Rail** → favorite app launches.
10. **Home → long-press on wall** → mapped gesture (default Settings).
11. **App → long press** → popup: shortcuts (real), widgets (real), Manage rows.
12. **Widget Shelf → Add Widget** → choose provider → binds (system consent) → renders.
13. **Widget → resize** in edit mode → options updated.
14. **Spaces** → create a Space → switch → home/favorites/hidden isolate per Space.
15. **Focus Mode** → enable → drawer/search/home filter blocked apps; disable restores.
16. **Theme** → change preset/accent → whole UI re-themes instantly.
17. **Icon settings** → icon style persists.
18. **Gestures** → remap a gesture → verify the new action fires.
19. **Hidden Apps** → hide an app → gone from home + drawer + search; unhide restores.
20. **Backup** → Export Now → `.veyra` saved; **Restore** → confirm dialog, validate, apply.
21. **Migration** → external launchers marked Not supported; Veyra file path works.
22. **Permission deny** → (location/calendar/usage) → feature absent, launcher fine.
23. **Error → retry** → any failed launch/import presents recoverable state.
24. **Empty state** → drawer with no hits shows "No results found".
25. **System back** → from settings pops; from home does nothing (launcher convention).
26. **Rotation / resize** → state restores via DataStore + composition state.
27. **Kill process** → relaunch → home restored, apps re-scanned.
28. **Uninstall an app** → launcher updates list (receiver + resume refresh).
29. **Install an app** → appears after return to launcher.
30. **App update** → launcher stays stable (resolve-on-launch guards).

## Accessibility spot-checks

- TalkBack reads app tiles with meaningful names/descriptions.
- Text-size stepper updates preview and persists.
- High contrast bolds text preview.
- Reduce animations gates transitions.
- All rows have ≥ 44dp touch targets where interactive.