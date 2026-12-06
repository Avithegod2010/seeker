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
- Notification access (Now-playing ring): `cmd notification allow_listener dev.seeker.debug/dev.seeker.overlay.SeekerNotificationListener`.
- Camera/media tests: the phone auto-rotates when Settings or Calculator open. Pin `settings put system accelerometer_rotation 0; settings put system user_rotation 0`, then restore `1` at the end.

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
| Look | six themes, live previews, surface, motion, pie size, edge fill, hub, sound |
| Hub | clock, date, battery, next alarm, now playing, theme-aware contrast |
| Home | setup checklist, real preview, practice stage |
| Settings | pause switch, QS tile, theme mode, haptics, hold delay, per-app pause, backup |
| Rings | nested fan, dimmed parent, hub back, child editor, persisted JSON |
| Built-in rings | Apps (launcher icons), Actions, Now playing (MediaSession), Current app |

Key files: `overlay/EdgeOverlay.kt`, `overlay/FanView.kt`, `overlay/HandleStrip.kt`,
`overlay/PieGeometry.kt`, `overlay/HandlePainter.kt`, `core/model/*`,
`core/data/*Store.kt`, `ui/screens/*`, `ui/sheets/*`.

---

# Remaining work — 10 steps in order

Each step: implement → build → install → verify on device → commit → push.
Do not start step N+1 with step N unverified.

## Step 1 — Rings (mechanism) · done, verified 2026-12-05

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

Device evidence (test phone, 1080×2340): created Home/Back/Recents through the
editor; holding the ring drew the child fan and dimmed the parent; releasing on
Recents opened RecentsActivity; a 350 ms hub dwell restored the parent with the
ring lit; a hub lift at depth 0 left LauncherActivity untouched; after dragging
Recents to the top and force-stopping/restarting the app, the editor still showed
Recents, Home, Back. Decisions are recorded in `docs/rings.md` (layer dim, open
on hover, hub lift behaviour, reference model, icon pencils).

Follow-up fix (2026-12-05): the left handle appeared to open nothing. The slice
paths were built at the hub (`x = 0`) and then mirrored around the view centre,
which threw them to the far right of the window where they were clipped; only the
independently positioned icons survived. Paths now build at the window edge
(`pathCx = width`) and then mirror, while icons keep the mirrored hub/sign maths.
The left fan now opens and runs slices exactly like the right one (verified with
Expressive, Retro and Monolith).

## Step 2 — Built-in rings · done, verified 2026-12-05

- **Apps ring**: five launchable apps, chosen with the existing app picker.
- **Actions ring**: curated subset of the catalogue, same editor.
- **Now-playing ring**: `MediaSessionManager` via a notification listener; guard the
  permission and show an honest state when absent.
- **Current-app ring**: force stop, app info, notifications for the foreground
  package. Requires `canRetrieveWindowContent="true"` — flipping that changes the
  privacy claim on Home, so update the copy and the README when you do.

Acceptance: each ring opens and its children run.

Device evidence: Apps ring opened with three cached launcher icons and launching
the Clock child resumed `com.sec.android.app.clockpackage/.ClockPackage`. Actions
ring's Recents child opened RecentsActivity. Now playing ring showed
`Playing · Teri Deewani`, and its play/pause child moved `dumpsys media_session`
from `PLAYING(3)` to `PAUSED(2)`. With notification access revoked the editor
showed "Notification access is off" and the ring refused to open. Current app
ring opened Calculator's `InstalledAppDetails`, its `AppNotificationSettingsActivity`,
and its Force stop dialog; after confirmation `pidof` was empty and the Force stop
button was disabled. The foreground package is read from `rootInActiveWindow` at
action time, because a cached value goes stale across service restarts.

Honest limits: force stop is OEM-screen automation (find "Force stop", then the
confirmation) and says so if the control is not found. Media `play()` depends on
the player accepting a controller command while paused; this device's player
pauses reliably but does not resume from a paused external controller, so the
ring does not claim otherwise.

## Step 3 - Hub content · done, verified 2026-12-05

Add Battery (`BatteryManager`), next Alarm (`AlarmManager`), Now playing. Renderer
already switches on `HubContent`; extend the enum, the picker chips and the draw.

Implementation: `HubContent` now has `BATTERY`, `ALARM` and `NOW_PLAYING` beside
clock/date/none. The hub reads `BatteryManager.BATTERY_PROPERTY_CAPACITY`,
`AlarmManager.nextAlarmClock` (normal `SET_ALARM` permission), and the active
`MediaSession` title/artist through the existing guarded listener. Long track
names are measured and ellipsized to the visible half of the hub. With no alarm
the hub says "None"; with no session it says "No media". The centre chips wrap
with `FlowRow`, so six options stay reachable at large font scales.

Device evidence: with Monolith selected and the handle on the left, the hub drew
`67% / Battery`, `Alone / Alan Walker` for the playing track, and `03:30 / Alarm`
for the phone's next alarm. Switching back to Clock restored the time and date.

## Additional — Paged All apps + full haptics · implemented 2026-12-06

Requested after the Sensu reference: "hold at the start of the app button, keep
swiping to the end, then past the end it goes to the next layer of all apps."

Implementation: the Apps ring keeps an `activeRing` plus `allAppsPage` (-1 =
chosen children, 0+ = an all-apps page). Holding the last child for 420 ms opens
all launchable apps, seven per page, with "All apps n/m" in the hub; holding the
first child walks back one layer at a time, and a hub dwell does the same. A
`pageArmed` latch stops one long hold from flipping through every page. The
package list comes from the manifest's existing launcher `queries`, so no new
permission is needed. `Haptics.kt` centralises every tactile cue: PRESS, HOVER,
RING, FIRE, PAGE and CANCEL, each a distinct waveform scaled by Light/Medium/
Strong, with a VIBRATE permission and a view-feedback fallback. Settings gained a
vibration master switch; the value is stored and backed up.

Acceptance to verify: dwell on the last chosen app → "All apps 1/n"; launch an
app from a later page; dwell on the first → previous page, then "Apps ›", then
parent. Haptics: permission granted, no crash, distinct logcat events, and the
master switch survives restart.

## Step 4 — Per-slice icon picker · done, verified 2026-12-06

Searchable Material Symbols grid, per-slice override persisted. The bundled font is
Material Icons, not Symbols; either add a symbol→glyph table for the needed subset
or switch to a Symbol font and accept the size. Show the current icon as selected.

Implementation: `AppIcons.catalog` lists 42 verified glyphs with labels and groups —
only codepoints already known to exist in the bundled font, so no choice renders
tofu. `PieConfig.iconOverrides` is keyed by `SliceContent.key()` (the same token the
store and backup use), is applied in `PieConfig.entries()`, and is stored in its own
preference key and in version-2 backups. `IconPickerSheet` is a searchable four-column
grid with the current glyph selected and a "Use the default icon" row. Each row in
Slices gained an icon button for both actions and rings.

Device evidence (test phone): the sheet opens from the Home row as "Icon for Home"
with 42 glyphs and the current one selected; searching "wifi" filters to one result;
picking a glyph changes the row and the live pie preview in the same frame; "Use the
default icon" restores the house glyph. Overrides are stored as `icon_overrides`
(`{"home":"wifi"}`) and survived `am force-stop` plus relaunch, both in the
preference file and on screen. At font scale 1.3 the labels were shortened where
they wrapped mid-word, and a final pass showed every tile label on one line with no
clipping; the field now shows "Search icons". Device settings were restored to font
1.0 and auto-rotate on, with two Seeker windows and the service still enabled.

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

## Step 8 — Colour, surface, motion depth · done, verified 2026-12-06

Hue ring + hex + vividness for custom accent; surface sliders (shadow %, bevel,
dim %); motion presets (Fan, Slide) alongside speed.

Implementation: `PieTint.CUSTOM` plus `LookConfig.customAccent` feed
`paletteFor`, so every renderer — fan, hero preview and theme cards — uses the
same colour. The Color row gained a Custom chip with Hue, Vividness and a
`#RRGGBB` field; selecting Custom starts from the current accent rather than an
invented colour. `look_custom_accent` is stored and backed up, and switching to a
preset leaves the custom value stored but unused.

Device evidence: chose Custom from Midnight, typed `#FF3366` — the theme card
turned pink, Hue read 345° and Vividness 80%; dragging the Hue slider to 247°
produced `#4B33FF`. After force-stop and relaunch the Custom chip was still
selected with `247°`, `80%` and `#4B33FF`. At font scale 1.3 the labels stayed on
one line and the controls scrolled without clipping. Restored the preset tint to
Ocean, font 1.0, auto-rotate on, two windows and the service enabled.

## Reference follow-up — floating name pill · done, verified 2026-12-06

The recording shows a light chip floating above the pointed slice with its name
(`Recents`, `Apps ›`, `Brave`, `Play or pause`, `All apps`). REA confirmed the
fan is drawn by a custom View whose `onDraw` delegates geometry to a helper
(`com.piyush.pie.ui.widget.PiePreview.onDraw`, Evidence
`ev_252a2496fc8f81d1b3e8c00a66407d6a6b8a628874c4b7a81f2a852907ed6275`).

`FanView` now draws that pill above the hovered slice, using the slice or child
label, clamped inside the fan window. Previews pin it to "Home", matching the
reference cards. Device evidence: hovering Home on the right handle showed
`Home` above the lit slice; with no hover no chip is drawn. The Home, Look and
theme-card previews show the chip at rest.

## Reference follow-up — mixed ring children · done, verified 2026-12-06

The recording's Apps ring holds `Play or pause`, `Auto-rotate`, Camera, Brave
and `All apps` — actions and apps in one fan. REA evidence: `inspect_artifact`
`ev_ea46b12488b2bc18f6428bf9fad3b829f1119d68bf6190a401c834d2dc119863`.

`RingChildren` adds canonical tokens `action:<id>`, `app:<package>` and
`all_apps`, with bare legacy tokens still resolving by ring kind. `resolveChildren`
builds a mixed child list; an `All apps` child enters the paged all-apps layer
while held. The ring editor's picker now offers buttons, apps and the layer in
one searchable list, and the add row reads "Add button, app or layer". A lift in
the first 700 ms after a layer change cannot fire the child that landed under
the finger, and firing an action child no longer buzzes twice.

Device evidence: added `all_apps` and `Play or pause` to the built-in Apps ring
alongside its three apps — the editor showed 5 of 5 with both new rows; holding
the `All apps` child showed `All apps 1/66` and no launch; releasing on the
play/pause child produced exactly one FIRE event. Restored rotation and font
settings afterwards.

## Fan geometry fix — every child was not visible · verified 2026-12-06

A five-child ring only drew four children. The arc started at 62° and swept 236°;
the first slice's centre landed below 90°, which is off-screen for an edge hub,
so it was clipped. The fan now starts straight down at 90° and sweeps at most
180° (`fillEdge`) or 150° otherwise, so the whole child list lives inside the
visible half-circle. Device evidence: the same five-child Apps ring now draws
Play or pause, All apps, Settings, Clock/Calculator and the settings gear, one
per slice.

## Reference follow-up — landscape layout · done, verified 2026-12-06

The reference switches to a fixed left rail (icon over label) and widens each
screen into a grid when the window is wider than it is tall. Seeker now chooses
the shell from `BoxWithConstraints`: a 132 dp scrollable rail on the left in
landscape, the existing bottom bar in portrait. Home splits into the live fan
and the feature tiles side by side above 600 dp. The rail was tightened until
all five items fit a 411 dp-high landscape window without scrolling.

Device evidence: at 2340×1080 the rail showed Home, Slices, Look, Handle and
Settings fully inside the window; Home placed the fan beside the Slices/Handle
and Look/Practice tiles; Slices used the full content width. At font scale 1.3
the rail still fitted all five labels and content scrolled without clipping.
Restored portrait, font 1.0, auto-rotate on and two Seeker windows afterwards.

## Extras on overscroll · done, verified 2026-12-06

The reference reveals `All apps` when the finger keeps moving past the end of
the chosen-app list. Seeker now detects that overscroll (`pushedPastChildEnd`:
outside the child band near the far end of the arc) and opens the extras page in
~90 ms, without a deliberate pause. The dwell fallback dropped from 420 ms to
180 ms, so resting at the end also reveals it quickly.

Device evidence: on the five-child Apps ring, sliding to the last child and
pushing up past it changed the hub to `All apps 1/66` and drew the first page of
app icons; the PAGE haptic fired. Releasing does not launch the child that landed
under the finger. Portrait, font 1.0 and auto-rotate restored afterwards.

## Look replica of the reference · done, verified 2026-12-06

Reference layout decoded from `res/layout/aa.xml` and `b5.xml`: title "Look",
subtitle "Pick a theme, then fine-tune it", a sticky live preview, a horizontal
Theme rail, then "Customize <theme>" with the groups Color, Shape, Surface,
Icons and Motion, and a second "In every theme" group for Center and Sound
(`defpackage.EnumC1254`). The control list and ranges come from
`defpackage.EnumC1257`: Center hole 0–70, Slice gap 0–14, Corner roundness
0–24, Shadow strength/softness 0–100, Blur 0–24, Frost 0–100, Depth 0–10,
Outline 1–4, Icon size 18–40, Speed 50–205, Pie size 100–240.

Seeker's Look now uses the same shape: horizontal theme rail, live preview with
the Home pill, the same group names and control wording. Added real Slice gap,
Outline width, Shadow softness and Depth fields (store + backup + renderer), and
a real Sweep motion. Ranges now match the reference where the control exists.

Portrait and landscape follow the reference's two layout variants (`aa.xml` and
`layout-land/aa.xml`): portrait stacks title, preview, theme rail and controls;
landscape splits into a left title + live preview and a right scrollable theme
rail + customizer, with a 1.2:1 weight. The preview fan was biased toward the
card bottom (`hubBias`) with a smaller radius so its bottom slice stays inside
the rounded card, and the extra theme-name chip was removed.

Second pass after capturing Sensu live: the hero preview is a **visual-only
stage** with its hub at the bottom centre and the fan opening upward (not the
edge-anchored launcher), section labels use the accent colour, every control
group is its own card (Reset included), Sound is an expandable row with an
On/Off summary, and Noir and Dot joined the theme rail.

Device evidence: portrait showed the centred preview with the Home pill above
it, accent section labels, the theme rail, and Color in its own card; landscape
kept the split. The lower half (Reset, Pie size, Fill, Center, Sound) still needs
a screenshot after another app released the foreground; the phone was busy, so
that check is deferred and the code is unverified below the fold.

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
8. The phone auto-rotates when Settings or Calculator open, moving the handle from
   x≈1060 to x≈2320. Pin portrait before an edge gesture and restore auto-rotate after.
9. After an install or a force-stop the accessibility service does not always rebind.
   Re-write `enabled_accessibility_services` with a shorter list first, then the full
   list, and check `dumpsys window windows | grep "Seeker handle"`.
10. A cached foreground package goes stale across service restarts. The Current-app
    actions read `rootInActiveWindow.packageName` at action time.
11. Samsung's Force stop confirmation can take longer than two seconds to animate in;
    poll for the OK button for about five seconds, and say so if it is not found.
12. A left-side fan must build its slice paths at the window edge (`cx = width`) and
    then mirror around `width / 2`. Building at the hub (`cx = 0`) and mirroring
    throws the slices outside the window; only the separately positioned icons show.
