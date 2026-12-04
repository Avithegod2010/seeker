# Reference notes

Evidence gathered from a locally installed copy of the app Seeker is modelled on
(`com.piyush.pie`, version 0.1.3 / versionCode 5, 4.7 MB), using `aapt2` on the pulled APK.
No code, assets or text from that package are used in this repository; these notes record
observable behaviour and platform choices so the reimplementation can match them.

## Package facts

| Field | Value |
| --- | --- |
| compileSdk | 37 |
| targetSdk | 36 |
| minSdk | 32 |
| UI toolkit | classic Views + XML (single 2.7 MB dex, no Compose classes) |
| Overlay mechanism | drawn by the accessibility service (`TYPE_ACCESSIBILITY_OVERLAY`); no `SYSTEM_ALERT_WINDOW` permission |
| Foreground service | `specialUse`, subtype `edge_gesture_overlay` |
| Icons | Material Symbols, name→glyph table in assets plus variable TTFs |
| Config storage | no DataStore dependency; preferences/database of its own |
| Optional integrations | Shizuku, notification listener, calendar, Do Not Disturb access |

## Components observed

- `ui.MainActivity`, `ui.practice.PracticeActivity`
- `overlay.PieAccessibilityService`
- `tile.PieTileService` (quick settings tile)
- `controls.NotificationClearer` (notification listener)
- `backup.AutoBackupJob`
- `reliability.KeepAliveService`, `reliability.WatchdogJob`, `reliability.SystemEventsReceiver`

## What this means for Seeker

1. One permission draws and acts: the accessibility service hosts the overlay window and
   performs global actions, and it also knows the foreground package. No usage-stats or
   overlay permission is needed.
2. The pie must be a custom `View`. Compose stays on the activity side.
3. A keep-alive service plus watchdog is how the reference survives OEM battery management.
   Seeker copies the pattern, not the implementation.

## Action catalogue (labels observed)

Back, Home, Recents, Quick Settings, Notifications, Lock screen, Screenshot, Split screen,
Flashlight, Adaptive brightness, Extra dim, Grayscale, Color inversion, Dark theme,
Wi-Fi, Bluetooth, Mobile data, Location, Airplane mode, Do Not Disturb, Battery Saver,
Media output, Play or pause, Next track, Previous track, Volume up, Volume down,
Volume panel, Mute, Sound mode, Close app, Force stop, App info, Clear notifications,
Clear recent apps, Rotate left, Rotate right, Open a URL, Web search, Page up, Page down,
Scroll to top, Scroll to bottom, Switch keyboard, Timer, Alarms, Power menu, Restart,
Search, Menu key, Previous app, Demo mode.

Seeker implements a Tier A subset in part 4 and shows the rest as clearly labelled.

## Ring types observed

- Apps — a chosen group of up to five launchers
- Actions — a custom group of slices
- Calendar — remaining events for the day
- Current app — force stop, app info, notifications for the foreground package
- Now playing — active media session

Seeker implements Apps, Actions and custom rings in v1.

## Centre hub options observed

Clock, Date, Battery, Now playing, Alerts, Nothing.

## Handle shapes observed

Pill, Three, Glow, Beads, Drop, Moon, Tab, Aurora, Thread. Corner handles and a
"hidden, still works" mode also exist.
