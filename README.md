# Seeker

Edge controls for Android: swipe in from the side of the screen and a fan of slices opens under your thumb.

Seeker is a clean-room reimplementation of the edge-pie interaction model, built from scratch in Kotlin and Jetpack Compose. No ads, no accounts, no analytics, no network permission. MIT licensed.

![Seeker on a phone](docs/screenshot-home.png)

## What it does

**The pie.** Up to seven slices fanned from a point on the screen edge, with a 41% hub and rounded corners. The pointed slice grows, the previous one recedes, and a light tick marks each crossing. Lifting on a slice runs it; a flick that overshoots the rim still lands; lifting on the clock runs nothing.

**Rings.** A slice can open a second fan instead of running an action. Apps, Actions, Now playing and Current app are built in, and you can build your own group. The child fan opens inside the parent at 62% of its radius, the parent dims to 35%, the hub becomes a back control, and resting in the hub for a moment brings the parent back. Five children per ring, one level deep.

**All apps.** A ring can mix actions, apps and an All apps layer. Slide to the end of the list and push past it — or rest on it for a moment — and the fan becomes a paged view of every launchable app, seven per page. Hold at the first app to walk back a page, then to the chosen apps, then to the parent. A light chip above the pointed slice names what a lift would run; the hub names the layer.

**Haptics.** Press, slice crossing, ring open, action fire, page change and cancel each have their own vibration rhythm, scaled by Light / Medium / Strength and switchable off. Devices without a vibrator fall back to the system's view feedback rather than pretending.

**30 actions.** Home, back, recents, quick settings, notification shade, split screen, lock, screenshot, power menu, torch, brightness, adaptive brightness, volume up/down/mute/panel, play-pause, next, previous, app drawer, open URL, web search, clear notifications, media-session play/pause, next and previous, and force stop, app info and notification settings for the app in front. Each declares what it needs, so anything unavailable says so instead of failing silently.

**Your icons.** Search a grid of glyphs from the bundled font and give any slice or ring its own icon; "Use the default icon" puts it back. Overrides survive restarts and travel in backups.

**Hold to fire.** Rest a slice for the configured delay and it runs without lifting.

**Eight handle shapes.** Pill, three, beads, glow, drop, moon, tab and aurora, plus length, thickness, height, colour and visibility. Left edge is fully supported, with the fan mirrored and the text unmirrored.

**Eight themes.** Expressive, Glass, Retro, Monolith, Noir, Dot, Midnight and Ember. Each one carries its own palette, geometry, surface and motion, and the Look screen previews every theme with the real renderer. Shadow, bevel, dim, icon size, accent, Fan/Slide/Sweep motion, pie size, edge fill and click-on-fire are yours to adjust — including your own accent by hue, vividness or hex. Dynamic colour takes the app accent from the wallpaper.

**A hub that earns its space.** Clock, date, battery percentage, next alarm or the current track and artist, all drawn in the centre of the pie with contrast chosen by the theme.

**Where it steps aside.** Choose apps where a handle is in the way and it hides while they are in front.

**Landscape.** On a wide screen the bar becomes a left rail with icons and labels, and Home splits into the live fan beside the feature tiles — the same shape as the reference's tablet layout.

**Practice.** A quiet stage that runs the real renderer and real hit-testing, but executes nothing.

**Backup.** Slices, rings, handle, look and settings as one JSON file through the system picker.

## Design

One permission draws and acts: the accessibility service hosts the overlay, performs global actions and knows the foreground app. Notification access is optional and used only for the Now-playing ring and clearing notifications. Screen content is read only when you press a Current-app button, so Seeker can find and press the app's own Force stop control — never stored, never sent anywhere. One 400 KB icon font instead of dozens of vectors. Every preview in the app — Home, Slices, Look, the theme cards — is the overlay's own renderer, so the preview cannot drift from the product.

## Status

The ten original parts are complete, and the follow-up roadmap's first three steps — rings, their built-in groups, and the richer hub — are done, along with paged all-apps continuation and a full haptic event set.

| Part | Scope | State |
| --- | --- | --- |
| 1 | Foundation, design system, app shell | done |
| 2 | Overlay spine: accessibility service, handle, gestures | done |
| 3 | Pie engine: geometry, hit-testing, motion | done |
| 4 | Action framework and core actions | done |
| 5 | Slice picker | done |
| 6 | Slices screen | done |
| 7 | Handle screen | done |
| 8 | Look: themes | done |
| 9 | Home and first run | done |
| 10 | Settings, reliability, backup | done |
| 11 | Rings: nested fan, groups, editor | done |
| 12 | Built-in rings: Apps, Actions, Now playing, Current app | done |
| 13 | Look: six themes, surface/motion controls, hub content | done |
| 14 | Paged all-apps continuation and haptic event set | done |

## Requirements

- JDK 17
- Android SDK 36 (compile), device on Android 12L (API 32) or newer
- Gradle 8.14.3, or use the wrapper

## Build

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Release builds are signed only when a keystore is supplied, so nothing secret lives in the repository:

```bash
export SEEKER_KEYSTORE=/absolute/path/seeker-release.jks
export SEEKER_KEYSTORE_PASSWORD=...
export SEEKER_KEY_ALIAS=seeker
./gradlew :app:assembleRelease
```

## Licence

MIT. See [LICENSE](LICENSE).
