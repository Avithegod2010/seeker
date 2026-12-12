# Sensu REA — differences only

Scope: this note records only what is **new** or **different from Seeker**. Package
facts, component names, action labels, ring types, hub options and handle shapes
are already in `docs/evidence.md`; do not repeat that pass.

## Method and provenance

- Target: `com.piyush.pie`, pulled from the test phone's installed copy
  (4,716,027 bytes; the APK is not published).
- SHA-256: `19AA70DA2CE66A80445ED2F8586431BACDCF61B74BCF7665B87CAA1FF2E5AA59`.
- REA CLI 7.0.0 with jadx-headless-mcp 0.8.0
  (`4B9A01C23845C123C217840182D2B5F2C26A7CA20DEC3D08810B310FC80A2372`,
  verified locally). The APK was never executed.
- Evidence: `inspect_artifact` `ev_ea46b12488b2bc18f6428bf9fad3b829f1119d68bf6190a401c834d2dc119863`
  (2,816 archive entries); `inspect_android_package` `ev_b065ef3830519dfbd90193820b20e6d375e6dc1dd23ea1f2bff253b23945ac49`
  (package `com.piyush.pie`, 0.1.3 / code 5, minSdk 32, target 36, 2,667 classes,
  940 resources, 20 components); `trace_android_references` for haptics
  `ev_…` in the local haptic reference dump (not published).

## Observed differences

### 1. Haptics — Seeker is now ahead

REA found **no direct `android.os.Vibrator.vibrate` calls** in Sensu. It uses
`View.performHapticFeedback(int)` at six direct-invoke sites (five in obfuscated
`defpackage` classes, one in `com.piyush.pie.ui.settings.color.HueRingView`).
That is a single system tick per interaction.

Seeker now has `Haptics.kt`: six named events with distinct VibrationEffect
waveforms, strength scaling, a master switch and a view-feedback fallback. No
change needed to match Sensu; do not downgrade to its simpler model.

### 2. All-apps layer — REA boundary

There is no class named `AllApps`, `Drawer` or `Pie` outside the four named pie
classes; the overlay logic sits in obfuscated `defpackage` classes. A trace of
`PackageManager.queryIntentActivities` is blocked by REA's ambiguous
`defpackage.a` class identity, so the exact trigger in Sensu remains
**unverified**. Seeker's implementation is based on the user's observed gesture
(dwell at the end of the chosen-app list → paged all apps) and is device
verified; it does not claim to reproduce Sensu's internal code.

### 3. Capabilities Seeker does not have yet

From the manifest and class inventory (not from runtime):

| Gap | Evidence | Seeker state |
| --- | --- | --- |
| `WRITE_SECURE_SETTINGS` | package permissions | not requested; Step 5 (Shizuku) |
| Shizuku API v23 permission | `moe.shizuku.manager.permission.API_V23` | not implemented |
| `ACCESS_NOTIFICATION_POLICY`, `READ_CALENDAR` | package permissions | DND and Calendar ring absent |
| `FOREGROUND_SERVICE` + `specialUse` `edge_gesture_overlay`, boot receiver | `KeepAliveService`, `WatchdogJob`, `SystemEventsReceiver` | Step 9 reliability not done |
| `HueRingView`, `HexFieldView`, `GradientSliderView` | class names | Step 8 custom accent not done |
| `RingWayStage` | class name | Seeker's ring editor is Compose; no direct equivalent |
| Material Symbols variable TTFs + name→glyph table | prior evidence | Seeker bundles Material Icons → Step 4 |
| `Thread` handle shape, corner handles, hidden-but-working mode | prior evidence | Step 7 |
| `INTERNET`, `BILLING`, `CHECK_LICENSE` | package permissions | deliberately absent; do not add |

### 4. What to do next, one at a time

1. **Step 4 — per-slice icon picker.** Close the icon-font gap first: add a
   symbol→glyph subset (or swap the font) and persist a per-slice override.
2. **Step 8 — custom accent** (hue ring, hex, vividness) using the existing
   palette system, not a copied widget.
3. **Step 7 — Thread/corner/hidden handle.**
4. **Step 6 — Tier-B actions**, each capability-gated.
5. **Step 9 — keep-alive/watchdog and scheduled backup.**
6. **Step 5 — Shizuku secure settings**, only with an honest unavailable state.
7. Optional: Calendar ring and DND if the user wants the extra permissions.

Rules: no network/billing/licensing permission, no copied code or assets, and
each item gets its own build → device evidence → commit checkpoint.
