# Seeker — agent plan and working rules

This file is the single place for everything planned, in progress, or still to
verify. Update it at every checkpoint. If a task is not here, it is not planned.

## Working rules

- Two overlay windows only: touchable handle (never resizes mid-gesture) and
  non-touchable fan. The fan stops drawing when closed.
- The **Look preview fan is visual only**. It is centred with the hub at the
  bottom and never opens or runs anything. The real launcher fan stays
  edge-anchored in the accessibility overlay.
- Verify on the phone with `dumpsys` and real gestures; screenshots alone are not
  proof. Test font scale 1.0 and 1.3; restore device settings afterwards.
- Commit at every green checkpoint, run
  `gitleaks detect --source . --log-opts="--all"`, push.
- Author stays `Avithegod2010 <258314859+Avithegod2010@users.noreply.github.com>`.
- Build: CI (`.github/workflows/build.yml`) assembles a debug APK on every push.
  Agents on this project use the central cloud builder, never a local Gradle.
- Device: a Samsung test phone, 1080×2340 at 480 dpi.
- If another app takes the foreground, **let it be** and come back later; do not
  fight it.
- Never repackage, re-sign or redistribute Sensu. Decompiled code is for study
  only (see `docs/sensu-decompiled.md`).

## Done and pushed

| Commit | What |
| --- | --- |
| `7186622` | Rings: nested fan, child editor, persisted groups |
| `aa34558` | Built-in rings: Apps, Actions, Now playing, Current app |
| `4c36cb9` | Six themes, Look redesign, hub content |
| `61fd41b` | Paged All apps + full haptic event set |
| `5f8a41b` | Per-slice icon picker |
| `92d1407` | Custom accent (hue, vividness, hex) |
| `08c8526` | Floating name pill above the pointed slice |
| `97cfe73` | Mixed ring children + All apps layer button |
| `0315b3b` | Fan arc clamped so every slice is visible |
| `9917be2` | Landscape rail + two-column Home |
| `c9106f5` | Sensu decompiled evidence notes |
| `ceb6069` | Extras revealed on overscroll past the child end |
| `e855526` | Look reshaped after the reference customizer |
| `efe5ced` | Look portrait/landscape split like the reference |
| `3d6f566` | Six motion styles, six synthesised sounds, livelier cards |
| `c46d63a` | Landscape frame: no rail or preview cut at the screen edges |
| `efe3315` | Shizuku user service extends the AIDL stub directly, bind timeout |
| `171fcb4` | Shizuku timeout token declared before the finish closure |
| `1deb2b6` | Keep awake wired through Shizuku; PRIVILEGED capability reports real state |

## Look — exact-replica checklist

Reference captured from the installed Sensu app and decompiled resources:
`res/layout/aa.xml`, `res/layout-land/aa.xml`, `defpackage.EnumC1254`,
`defpackage.EnumC1257`.

Done:
- [x] Title “Look”, subtitle “Pick a theme, then fine-tune it”
- [x] Visual-only centred preview fan, hub at the bottom, Home pill above
- [x] Horizontal Theme rail (two cards visible, second clipped)
- [x] Accent-coloured section labels
- [x] Separate card per control group (Color, Shape, Surface, Icons, Motion)
- [x] Separate Reset card
- [x] “In every theme” cards: Pie size, Fill the edge, Center, Sound
- [x] Sound is an expandable row with On/Off, not a toggle row
- [x] Noir and Dot themes added beside Expressive, Glass, Retro, Monolith,
      Midnight, Ember
- [x] Real Slice gap, Outline width, Shadow softness, Depth, Sweep motion
- [x] Ranges aligned to the reference
- [x] **Motion styles** as a card list (Fan, Ripple, Cascade, Flip, Gather,
      Sweep) with icon bubble, subtitle and an accent check on the chosen row.
      All six open for real in `FanView`; the preview replays on theme/motion
      change.
- [x] **Sound styles** (Tile, Pebble, Glass, Keys, Noir, Wood) synthesised on
      device in `SoundPlayer.kt`. No bundled or copied audio, no lock. Silent
      mode wins; the in-app switch still gates playback.
- [x] Motion **Speed** now scales the real entrance duration (it was unused).
- [x] Card polish: 44 dp icon bubbles, accent fill + check on selected rows,
      press scale on rows, staggered card entrance, animated expand.
- [x] Theme cards show the theme name only, like the reference (the mode line
      is gone).
- [x] **Frost** on Glass, 0–100, stored as `look_frost`. It drives the glass
      fill opacity and a white tint; 40 is the default and leaves the theme
      exactly as it looked before. The slider only appears for Glass, the one
      surface a frost value can change.

Verified on the test phone (2026-12-06 and 13):
- Look in portrait and landscape at font 1.0 and 1.3: no clipping; the six
  motion rows and six sound rows render with their glyphs, checks and wrapped
  subtitles.
- Preview replay: tapping a style clears the preview and re-runs the entrance
  (frames captured empty → mid-flight → complete for Fan and for Gather). A
  black flash on replay was found and fixed by keeping the overlay's `CLEAR`
  out of in-app previews.
- Persistence: theme Ember, motion Ripple and speed 55 % survived a reinstall
  and restart; the stored preferences hold `look_sound_style=GLASS`.
- Real overlay fan: on 2026-12-13 the service was enabled (appended to the
  existing Nudge/Sensu/SD Maid list, never replacing it) and a slow swipe from
  the handle opened the fan over Sensu, Recents and Seeker itself. Captured
  fully open with the edge-anchored hub, rounded slices and the hub readout.
  The gaps between slices show the app beneath, which is correct for a
  translucent overlay. A distinct mid-entrance overlay frame was not captured:
  `adb`/screencap latency is 1–4 s on this link, longer than the 210–360 ms
  entrance. The entrance path is the same `FanView` code verified frame by
  frame in the preview.
- The app was uninstalled between passes, so its DataStore reset to defaults;
  reinstalled the existing APK, restored motion speed to 100 %, and left the
  accessibility service enabled.
- 2026-12-14: Frost and the theme-card change verified on the phone. The
  private builder's artifacts still hit GitHub's storage quota, so the APK came
  from the public repo's CI run (`b08347f`) and was re-signed with the local
  debug keystore (`apksigner`, cert `a9fc7fe0…`) so it installed over the old
  build without wiping data. Frost 4 % is nearly clear, 95 % dense and white;
  the value survived a force-stop/restart, and the Surface summary shows
  "frost n%" only for Glass.

Still to do for a pixel-level match:
- [x] Landscape no longer cuts the rail or the preview at the screen edge: the
      whole landscape layout sits in one 12 dp frame and the rail is a rounded
      floating panel.
- [x] **Real overlay fan** opened and rendered correctly (2026-12-13); only a
      distinct mid-entrance frame is missing, because adb screencap latency
      outlasts the 210–360 ms entrance.
- [ ] Listen to all six sound styles by ear. The audio path is proven: with
      Sound on, a style produced a 22 050 Hz mono
      `USAGE_ASSISTANCE_SONIFICATION` track, routed to the speaker and played
      to completion (logcat + `audio_hw`).
- [ ] Decide on Sensu’s lock badges for Noir/Dot. We do not have a paywall; do
      not fake one. Either keep them unlocked or mark them honestly as “extra”.
- [x] **Frost** (see above).
- [ ] **Blur** — deferred on purpose. Sensu records its own content into a
      quarter-size RenderNode and applies `RenderEffect.createBlurEffect`
      (C0825 / EdgeStage), i.e. a backdrop blur. An accessibility overlay cannot
      read the app behind it without `AccessibilityService.takeScreenshot`
      (async, can fail on secure windows) or cross-window blur, which is
      unproven for `TYPE_ACCESSIBILITY_OVERLAY` on this device. A slider
      without one of those would be dead, so it stays out until the capture
      path is designed.
- [ ] **Band thickness** — deferred. The reference range is 16–48 dp
      (EnumC1257 BAND), but its size/hole/band relationship is unresolved in the
      decompiled renderer. Our hole % already sets the band width
      (radius × (1 − hole)), so a second slider would duplicate it.
- [ ] **Icon style** (Filled/Outlined) stays out: the bundled
      `MaterialIconsRound-Regular.otf` has one filled face; there is no
      outlined cut to switch to.
- [ ] Match theme-card typography exactly (Sensu hides the mode line on locked
      cards; free cards keep it).
- [ ] Compare title/subtitle/section-label sizes side by side and adjust if the
      reference is smaller.

Everything still to ship, in priority order, lives in `docs/BACKLOG.md`.
A detailed brief for the next agent is in `HANDOFF.md`.

## Remaining roadmap (in order)

1. **Step 5 — Shizuku advanced access** (shipped and device-verified 2026-12-15,
   CI green at `171fcb4`): grayscale, colour inversion, extra dim and animation
   speed via Shizuku; honest "Shizuku isn't running" / Allow / granted states in
   Settings → Advanced access. The AIDL stub fix is `efe3315` / `171fcb4`.
   Writes take ~2 s each (fresh user service); rapid taps can be ignored.
2. **Step 6 — Tier-B actions** (shipped and device-verified 2026-12-15, CI green
   at `1deb2b6`): Internet panel, Bluetooth settings, location, scroll down/up,
   previous app, clear recents, auto-rotate, screen timeout, keyboard switch,
   assistant, and Keep awake through Shizuku (`stay_on_while_plugged_in` 7/0).
   Alarms and the 5-minute timer dispatch SHOW_ALARMS / SET_TIMER to the system
   resolver; on the test phone it picks `com.vicolo.chrono`, which stays on a
   black splash even when launched directly, so its UI could not be observed
   (no alarm or notification was left behind). App info and force stop already
   existed. Backlog detail: `docs/BACKLOG.md` Step 5/6.
3. **Step 7 — Handle extras**: `Thread` shape, corner handles, “Hidden · still
   works”. Corner handles need a second strip + exclusion rect.
4. **Step 8 — finish depth**: Blur, Frost, Band, Icon style, remaining motion
   styles (see Look checklist).
5. **Step 9 — Reliability**: uptime/battery/recovery readout, keep-alive
   foreground service + watchdog, scheduled auto-backup to Downloads
   (daily/weekly/monthly) via WorkManager.
6. **Step 10 — About**: privacy per permission, bug report intent, changelog,
   first locale pass.

## Reference / REA follow-ups

- [ ] Map Sensu’s `ThemeStage` draw paths for Blur/Frost/Band so those controls
      can be real.
- [ ] Find the eight motion-style implementations in the decompiled tree and
      decide which are worth porting.
- [ ] Confirm the exact theme order and lock rules in Sensu’s theme list.
- [ ] Keep `docs/sensu-rea-gaps.md` and `docs/sensu-decompiled.md` current.

## Known traps

1. Never resize an overlay window while a finger is down → `ACTION_CANCEL`.
2. A translucent window keeps its last frame if `onDraw` returns early; clear
   with `PorterDuff.CLEAR`.
3. The back gesture is an input monitor; only `systemGestureExclusionRects`
   stops it (200 dp cap, centred).
4. After an APK reinstall the accessibility service can sit in “Binding
   services”; force-stop/relaunch and re-toggle the service.
   On the test Samsung, a reinstall, `am force-stop` or any user-requested
   force stop also removes Seeker from `enabled_accessibility_services`
   (Android does this for force-stopped packages). Append the component back to
   the existing list; never replace the other services. Observed 2026-12-15:
   dev.seeker.debug was force-stopped twice by another process (exit-info
   "USER REQUESTED / FORCE STOP", from pid 29816) about 13 s after the device
   pass finished, which disabled its accessibility service again.
5. Samsung’s Force stop dialog can take >2 s to appear; poll for OK.
6. A left fan must build paths at the window edge and then mirror.
7. The Look preview is not the launcher. Do not wire its touch to actions.
8. Another app taking the foreground is expected on this test device; wait, do
   not fight it.
