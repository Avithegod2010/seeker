# Seeker — build brief for the next agent

Everything needed to continue without re-deriving anything. Read this, then
`docs/rings.md`, then the code.

## The product

An edge-pie launcher for Android. Swipe in from the screen edge, a fan of slices
opens under the thumb, lift on one to run it. Clean-room build, inspired by an app
called Sensu (`com.piyush.pie`) that we inspected but never copied.

Non-negotiables: no network permission, no analytics, no accounts, MIT, private repo.

## Stack and why

- Kotlin 2.1.20, Compose BOM 2025.06.01, AGP 8.10.1, Gradle 8.14.3, JDK 17.
- `minSdk 32`, `targetSdk 36`, `compileSdk 36`, package `dev.seeker` (debug adds `.debug`).
- Screens: Compose. Pie: custom `View` + `Canvas` (`overlay/FanView.kt`).
- Overlay: accessibility service, `TYPE_ACCESSIBILITY_OVERLAY`. **No** `SYSTEM_ALERT_WINDOW`.
- Two windows, on purpose:
  - `Seeker handle` — the only touchable surface, never resizes during a gesture.
  - `Seeker fan` — always present, `FLAG_NOT_TOUCHABLE`, just stops drawing when closed.
  Resizing a window mid-gesture used to fire `ACTION_CANCEL`; do not reintroduce it.

## Environment (this machine)

- Build: `$env:JAVA_HOME="$JAVA_HOME"; & "./gradlew" :app:assembleDebug --console=plain`
- Do **not** use `gradlew` (would download a 140 MB distribution).
- Device: Samsung test phone, Android 17 / API 37, 1080×2340 @480dpi, serial
  `the test phone`.
- Always pin the serial; another device also appears on adb.
- Screenshots need the display id: `adb -s $s shell screencap -d 0 /sdcard/x.png`.
- Touch injection only works when the whole gesture runs in one shell session:
  `adb shell "input motionevent DOWN x y; sleep 0.2; input motionevent MOVE x y; sleep 0.2; input motionevent UP x y"`.
  Separate `adb shell input motionevent` calls drop the stream.
- Enable the service without the UI:
  `settings put secure enabled_accessibility_services "<existing>:dev.seeker.debug/dev.seeker.overlay.SeekerAccessibilityService"`
  Re-writing the same value does not restart it; toggle through a shorter list first.
- State checks: `dumpsys window windows | grep "Seeker handle"`, `dumpsys activity activities | grep topResumed`.
- Gesture-exclusion cap is 200 dp per edge; the strip submits exactly 200 dp.

## House rules

- **Verified or not claimed.** Every part ends with a device check; screenshots and
  `dumpsys` counts are evidence.
- Never fake a feature. If a platform API can't do it, say so in the UI and here.
- Commit at every green checkpoint, push immediately. Conventional commits.
- No personal data in commits, ever: author is
  `Avithegod2010 <258314859+Avithegod2010@users.noreply.github.com>` only. Run
  `gitleaks detect --source . --log-opts="--all"` before pushing.
- Model routing for subagents: mechanical → `opencode/hy4-flash-free`; bulk →
  `opencode-go/hy4-flash`; critical/verification → `deepseek/deepseek-flash`,
  and do the device verification in the main agent.
- Layout standard: nothing may overflow or be cut mid-element; rows weight their
  label and clamp with ellipsis; labels drop from the nav above 1.15 font scale.

## Built and verified (parts 1–10)

| Area | State |
| --- | --- |
| Design system | tokens, dark + light, dynamic wallpaper accent |
| Overlay | accessibility service, handle + fan windows, exclusion, rotation, pause |
| Pie | rounded annular slices, hover growth, open/close motion, hub clock/date/none |
| Actions | 24 catalogued, capability-gated, icons from a 400 KB Material Icons font |
| Picker | searchable, categories, add/remove, 7 cap |
| Slices screen | drag reorder, persisted, real-renderer preview |
| Handle screen | 8 shapes, side, length/thickness/height, colour, visibility, left mirror |
| Look | Expressive + Glass, tint, hole, corners, icons, motion, pie size, edge fill, sound |
| Home | setup checklist, real preview, practice stage |
| Settings | pause switch, QS tile, theme mode, haptics, hold delay, per-app pause, backup |

Key files: `overlay/EdgeOverlay.kt`, `overlay/FanView.kt`, `overlay/HandleStrip.kt`,
`overlay/PieGeometry.kt`, `overlay/HandlePainter.kt`, `core/model/*`,
`core/data/*Store.kt`, `ui/screens/*`, `ui/sheets/*`.

---

# Remaining work — 10 steps in order

Each step: implement → build → install → verify on device → commit → push.
Do not start step N+1 with step N unverified.

## Step 1 — Rings (mechanism) · spec in `docs/rings.md`

A ring is a slice that opens a child fan instead of running an action.

- `SliceContent` sealed interface: `Single(actionId)` / `Ring(id)`, rings stored
  separately as JSON (nesting is not flat). Caps: 7 slices, 5 children, 1 level.
- Child fan drawn in the **same** view at `radius * 0.62`, parent dimmed to 35%
  with **one** overlay rect, hub becomes "back" only at depth 1.
- `selectIndex` gains a depth; child hits win while open; sliding into the hub for
  ~350 ms, or lifting there, returns to the parent.
- **Suppress hold-to-fire at depth 1**, or holding a ring fires its first child.
- Editor: ring row shows "Ring · N buttons", opens a child list using the existing
  drag reorder; "New ring" entry at the top of the picker.

Acceptance: create a 3-child ring; hold it → child fan (parent dimmed); release on
a child → runs and closes; slide back to hub → parent returns; lift on hub at depth
0 → nothing runs; reorder persists across restart.

## Step 2 — Built-in rings

- **Apps ring**: five launchable apps, chosen with the existing app picker.
- **Actions ring**: curated subset of the catalogue, same editor.
- **Now-playing ring**: `MediaSessionManager` via a notification listener; guard the
  permission and show an honest state when absent.
- **Current-app ring**: force stop, app info, notifications for the foreground
  package. Requires `canRetrieveWindowContent="true"` — flipping that changes the
  privacy claim on Home, so update the copy and the README when you do.

Acceptance: each ring opens and its children run.

## Step 3 — Hub content

Add Battery (`BatteryManager`), next Alarm (`AlarmManager`), Now playing. Renderer
already switches on `HubContent`; extend the enum, the picker chips and the draw.

## Step 4 — Per-slice icon picker

Searchable Material Symbols grid, per-slice override persisted. The bundled font is
Material Icons, not Symbols; either add a symbol→glyph table for the needed subset
or switch to a Symbol font and accept the size. Show the current icon as selected.

## Step 5 — Advanced access via Shizuku

Shizuku bridge for secure settings: grayscale, extra-dim, colour inversion,
animation speed. Setup screen with an honest "Shizuku not installed" state. Optional
per device; never block other steps on it.

## Step 6 — Tier-B actions

Wi-Fi/Bluetooth/data/location, alarms, timer, page up/down, previous app, app info,
force stop, clear recents, rotate, screen timeout, keep awake, keyboard switch,
assistant. Each declares a capability; the picker shows gated ones as unavailable
rather than silently failing.

## Step 7 — Handle extras

`Thread` shape, corner handles, "Hidden · still works". Corner handles need a
second strip and a second exclusion rect; hidden mode keeps the touch strip at 0 %
opacity.

## Step 8 — Colour, surface, motion depth

Hue ring + hex + vividness for custom accent; surface sliders (shadow %, bevel,
dim %); motion presets (Fan, Slide) alongside speed.

## Step 9 — Reliability and scheduled backup

Uptime/battery/recovery readout, keep-alive foreground service + watchdog,
scheduled auto-backup to Downloads (daily/weekly/monthly) via WorkManager.

## Step 10 — About, what's-new, translations

Privacy per permission, bug report intent, changelog screen, first locale pass.

---

## Known traps (learned the hard way)

1. Window resize mid-gesture → `ACTION_CANCEL`. Never resize while a finger is down.
2. A translucent window keeps its last frame if `onDraw` returns early — clear with
   `PorterDuff.CLEAR`, don't skip.
3. The back gesture is an input monitor; only `systemGestureExclusionRects` stops it,
   capped at 200 dp and centred.
4. `DisplayManager.onDisplayChanged` fires for unrelated display events; rebuild only
   when width/height actually changed.
5. Galaxy: the system edge panel and other overlay apps can steal the strip. Test
   with them off; `com.nudge.edge` holds a full-screen touchable window.
6. Preview hub inset must be `radius × holeRatio × 0.97 + 10 dp`, never a fixed dp.
7. Attribute an action to the user's real touch only — synthetic injection can
   produce `ACTION_OUTSIDE` at odd coordinates; verify with `dumpsys`, not screenshots
   alone.
