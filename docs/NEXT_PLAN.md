# What next — plan after paged All apps and haptics

## 0. Finish and verify the current change first

Nothing below starts until this is green:

1. Install the new debug APK, re-bind the accessibility service, and confirm two
   Seeker windows in `dumpsys window windows`.
2. Open the Apps ring, hold the last chosen app, and confirm the hub reads
   `All apps 1/n` with launcher icons; launch one app from a later page and check
   `dumpsys activity activities | grep topResumedActivity`.
3. Hold the first app once to step back a page, and again to reach `Apps ›`;
   dwell in the hub to return to the parent fan.
4. Confirm `VIBRATE` is granted, logcat shows `haptic=PRESS / RING / PAGE / FIRE`,
   and the Settings switch and strength survive a restart.
5. Commit, run gitleaks, push.

## 1. Sensu reverse-engineering pass · done 2026-12-06

See `docs/sensu-rea-gaps.md`. Only differences from Seeker were re-analysed;
`docs/evidence.md` already covers the shared package facts and catalogues.
Key result: Sensu uses only `View.performHapticFeedback` (six sites, no
`Vibrator`), so Seeker's waveform haptics exceed it. The exact all-apps trigger
could not be recovered because the overlay classes are obfuscated and REA's
`queryIntentActivities` trace is ambiguous; Seeker's version is based on the
observed gesture and device evidence.

## 2. Next implementation steps, in order

| Order | Step | Why now | Acceptance |
| --- | --- | --- | --- |
| 1 | Step 4 — per-slice icon picker · done 2026-12-06 | Personalisation is cheap and visible; the app-icons layer already exists | Searchable grid, override persisted per slice, selected icon shown, no clipping at font 1.3 — verified |
| 2 | Step 7 — handle extras: `Thread`, hidden mode | Small geometry work, reuses the existing painter | New shape renders; hidden strip stays touchable at 0 % opacity; no mid-gesture resize |
| 3 | Step 8 — colour/surface/motion depth · done 2026-12-06 | Builds on six themes and the new surface controls | Hue/hex accent, vividness, motion presets, all persisted — verified |
| 4 | Step 6 — Tier-B actions | High value, needs careful capability gating | Every action declares a capability; unavailable ones say why |
| 5 | Step 9 — reliability + scheduled backup | Needs the app to be dependable before more features | Uptime readout, watchdog, WorkManager backup with honest failure states |
| 6 | Step 5 — Shizuku advanced access | Optional, device-specific; never blocks the rest | Honest "Shizuku not installed" state; secure settings only when a grant exists |
| 7 | Step 10 — About, what's-new, translations | Last polish pass | Privacy per permission, bug report intent, changelog, first locale |

## 3. Sensu-inspired ideas to evaluate after the REA pass

Only adopt these if the reverse-engineering evidence supports them and they fit
the two-window architecture:

- A floating label pill for the current layer (`Apps ›`, `All apps 1/n`) rather
  than the hub-only label.
- Search or jump-to-letter inside the all-apps pages.
- Recently used / suggested apps as the first page before the alphabetical list.
- Per-app long-press actions from a page (app info, force stop) without leaving
  the gesture.
- Distinct haptics for the "reached the end" latch, so the layer change is
  discoverable without looking.

## 4. Rules that stay true

- Two windows only; never resize while a finger is down.
- Every step ends with device evidence (`dumpsys`, real gesture, screenshots),
  not screenshots alone.
- No network permission, no analytics, no accounts; no copied Sensu code/assets.
- Commit at each green checkpoint, gitleaks before push, author stays
  `Avithegod2010 <258314859+Avithegod2010@users.noreply.github.com>`.
- Test at font scale 1.0 and 1.3; restore device settings afterwards.
