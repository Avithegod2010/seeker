# Seeker

Edge controls for Android: swipe in from the side of the screen and a fan of slices opens under your thumb.

Seeker is a clean-room reimplementation of the interaction model behind edge-pie launchers. It is built from scratch in Kotlin and Jetpack Compose, ships no ads, no accounts, no analytics and no network code, and is released under the MIT licence.

## Status

Early. The plan is twelve parts; this repository is being built in public, one part at a time.

| Part | Scope | State |
| --- | --- | --- |
| 1 | Foundation, design system, app shell | in progress |
| 2 | Overlay spine: accessibility service, handle, gestures | planned |
| 3 | Pie engine: geometry, hit-testing, motion | planned |
| 4 | Action framework and core actions | planned |
| 5 | Slice picker | planned |
| 6 | Slices screen | planned |
| 7 | Handle screen | planned |
| 8 | Look: themes | planned |
| 9 | Home and first run | planned |
| 10 | Settings, reliability, backup | planned |
| 11 | Practice and polish | planned |
| 12 | Release hardening | planned |

## Requirements

- JDK 17
- Android SDK 36 (compile), device or emulator on Android 12L (API 32) or newer
- Gradle 8.14.3, or use the wrapper

## Build

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Licence

MIT. See [LICENSE](LICENSE).
