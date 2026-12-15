# Contributing to Seeker

Thanks for wanting to help. Seeker is small on purpose, so the rules below are
short and strict.

## Ground rules

- **Clean-room.** Seeker is an independent implementation of the edge-pie
  interaction idea. Never copy code, assets, strings, layouts or audio from
  Sensu or any other closed app. Behaviour can be studied; files cannot.
- **No network.** Seeker ships with no `INTERNET` permission, no ads, no
  analytics and no accounts. Do not add one.
- **No secrets or personal data** in commits, issues, pull requests or
  screenshots. Use your GitHub noreply address for commits. Crop the status bar
  or redact notifications before posting a screenshot.
- **Ask before large changes.** New controls must do something real: no dead
  sliders, no fake paywalls, no invented statistics.

## Getting set up

- JDK 17, Android SDK 36, device or emulator on Android 12L (API 32) or newer.
- Build a debug APK:

  ```bash
  ./gradlew :app:assembleDebug --console=plain
  ```

  The CI workflow (`.github/workflows/build.yml`) runs the same build plus
  `lintDebug` on every push and pull request.
- Install: `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

## Code conventions

- Kotlin + Jetpack Compose. Follow the surrounding style; no new dependency
  unless it clearly pays for itself.
- The overlay renderer (`FanView`) is the single source of truth for the pie.
  Previews must keep using it so they cannot drift from the product.
- Respect "Remove animations" in system settings, and keep the UI dark by
  default.
- Keep gesture handling in `EdgeOverlay` / `HandleStrip` free of allocations
  and window resizes during a touch.

## Tests

CI compiles, runs the unit tests and lints. Unit tests for pure logic such as
`PieGeometry` and `LookConfig` live under `app/src/test` and run with
`./gradlew :app:testDebugUnitTest`.

## Pull requests

- One focused change per pull request; describe what changed and how you
  tested it (device, Android version, font scale).
- Update `docs/BACKLOG.md` or `AGENT.md` when an item ships or is deliberately
  deferred, with the reason.
