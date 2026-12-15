# Seeker — shipping backlog

Permanent list of what is left to ship, in priority order. Last updated
2026-12-15. Check items off here as they land; keep the reasons with the items so
a later decision can be re-opened deliberately rather than by accident.

Sizes: **S** ≈ an afternoon, **M** ≈ a day or two, **L** ≈ needs a design pass.

## P0 — accounts and hygiene

- [ ] **Scope the builder token.** `SOURCE_REPO_TOKEN` on
  `Avithegod2010/APK-Builder` currently holds a broad `gh` OAuth token
  (`repo` = read/write on every private repo). Replace it with a fine-grained
  PAT: **Contents: read-only**, limited to the private repos the builder clones
  (or "All repositories" if new projects must work without edits), 90-day
  expiry. The builder only needs to read source; it never pushes. Blocked on
  GitHub's sudo confirmation when creating the token.
- [x] **Keep checkout credentials out of the public repo.** `persist-credentials:
  false` added to `.github/workflows/build.yml` (2026-12-14).
- [ ] **Decide the fate of `seeker-archive`** (private). It still contains the
  pre-scrub commits with the device serial. Delete it once satisfied
  (`gh auth refresh -s delete_repo`), or keep it as a private backup. A local
  bundle of the old history is kept outside the repo and is not published.
- [ ] **Artifact storage.** The private builder's runs fail at upload with
  "Artifact storage quota has been hit" (500 MB account limit). Either prune old
  artifacts (retention is 1–7 days) or accept the workaround below. Note:
  artifacts in **public** repos are free, which is why the seeker CI uploads.
- [x] **Repo hardening:** Dependabot alerts and security updates were already
  on; CodeQL default setup configured, secret scanning + push protection on,
  private vulnerability reporting on (2026-12-15).
- [ ] **Branch protection on `main`** (require the CI build check). Left off
  for now because this project pushes directly to `main`; turn on if PR-only
  flow is adopted.

## P1 — public release

- [ ] **First signed release.** Add a signing profile on the builder, bump
  `versionCode`/`versionName`, tag `v0.2.0`, publish a GitHub Release with the
  APK and a changelog. The release key must be yours; never generate or commit a
  production key.
- [x] **README for strangers.** Look / Glass-with-Frost / Motion screenshots
  added under `docs/screenshots/`, motion and sound sections, status table and
  contributing links (2026-12-15). An overlay screenshot can be added when the
  phone is free.
- [x] **Community files.** `CONTRIBUTING.md`, `SECURITY.md`, bug and feature
  issue forms, PR template and repo topics (2026-12-15).
- [x] **Wiki disabled** (2026-12-15).

## P2 — product roadmap

### Step 6 — Tier-B actions
Every action capability-gated with an honest "needs X" state.
- [x] Internet panel (Wi-Fi and mobile data), Bluetooth settings, location settings.
- [x] Alarms, 5-minute timer.
- [x] Scroll down / scroll up, previous app, clear recents.
- [x] Auto-rotate, screen timeout cycle (need "Modify system settings").
- [x] Keyboard switch, assistant.
- [x] Keep awake wired through Shizuku (`1deb2b6`, 2026-12-15): the
      PRIVILEGED capability reports the real Shizuku state and the pie toggles
      `stay_on_while_plugged_in` (7 / 0). Verified on the phone: 0 -> 7 -> 0.
- [x] On-device pass (2026-12-15, debug CI at `1deb2b6`): internet panel opened
      (SystemUIDialog "Tap a network to connect"); Bluetooth opened Settings
      BluetoothSettingsActivity; location opened LocationSettingsActivity;
      auto-rotate showed the honest "needs Modify system settings" toast while
      WRITE_SETTINGS was not granted, then toggled 0 -> 1 -> 0 (portrait ->
      landscape -> portrait) with the app-op allowed temporarily; screen timeout
      cycled 30 s -> 60 s -> 120 s with its toast and was restored; scroll
      down/up scrolled Settings home down and back (performAccessibilityAction
      logged); previous app quick-switched Settings -> Seeker; keyboard opened
      "Choose input method"; assistant opened the "Complete action using"
      chooser; clear recents emptied the recents list. Alarms and timer
      dispatched their platform intents (SHOW_ALARMS / SET_TIMER with 300 s and
      skip UI) to the system resolver, which picked `com.vicolo.chrono`; that
      app stays on a black splash screen even when launched directly, so no
      alarm UI or timer could be observed, and no alarm or notification was
      left behind. Device settings and app data restored afterwards.

### Step 5 — Shizuku advanced access
- [x] Shizuku API/provider wired in. Settings → Advanced access reports the real
      state: "Shizuku isn't running" (with a Get Shizuku link), "Shizuku is
      running" + Allow, or the controls once granted.
- [x] Grayscale, colour inversion, extra dim, and animation speed (Normal /
      0.5× / 0.25× / Off) written through the Shizuku server; the switches read
      the real system values so they never lie.
- [x] On-device pass (2026-12-15): fixed the user service to extend the AIDL
      stub directly with a bind timeout (`efe3315`, `171fcb4`); pre-grant UI
      showed "Shizuku is running" + Allow, and after Allow the controls read real
      values. Grayscale, colour inversion, extra dim and all three animation
      scales changed through Shizuku (0 -> 1 -> 0; 1.0 -> 0.5 -> 0.25 -> 1.0)
      and were restored. Each write starts a fresh user service (~2 s, can be
      delayed if Samsung freezes the Shizuku manager), so rapid taps ~1.8 s
      apart can be ignored; ~4 s spacing worked every time. No busy-disable
      state exists in AdvancedAccessCard yet.

### Step 9 — reliability
- [ ] Foreground keep-alive service + watchdog that rebinds the accessibility
  service after OEM kills.
- [ ] Scheduled auto-backup to Downloads (daily/weekly/monthly) via WorkManager.
- Acceptance: survives a 24 h soak on the test phone; uptime/battery readout.

### Step 7 — handle extras
- [ ] `Thread` handle shape.
- [ ] Corner handles (second strip + exclusion rect; 200 dp cap).
- [ ] "Hidden · still works" mode.

### Step 10 — About and trust
- [ ] Privacy page: what each permission is used for, no network.
- [ ] Bug-report intent, changelog screen, first locale pass.

## P2 — differentiation ideas

- [ ] Per-event sounds and haptics (open / hover / fire) instead of one style.
- [ ] Saved profiles: named looks and layouts, switchable, included in backups.
- [ ] Custom slice images (image picker) beside the icon glyphs.
- [ ] Quick Settings tile for a specific ring.
- [ ] Automation intents for Tasker/shortcuts; documented URL scheme.
- [ ] Search ring and per-app auto-rings (the current-app ring already proves the
  context plumbing).
- [ ] Foldable/tablet layout pass; landscape is already done.

## P3 — Look depth (deferred, with reasons)

- [ ] **Blur.** The reference records its own content into a quarter-size
  RenderNode and blurs that; it is a backdrop blur. An accessibility overlay
  cannot read the app behind it without `AccessibilityService.takeScreenshot`
  (async, can fail on secure windows) or cross-window blur, which is unproven
  for `TYPE_ACCESSIBILITY_OVERLAY`. Do not add a slider until the capture path
  is designed and measured.
- [ ] **Band thickness.** Reference range 16–48 dp, but the size/hole/band
  relationship is unresolved. Our hole % already sets band width
  (radius × (1 − hole)); a second slider would duplicate it until the geometry
  model is confirmed.
- [ ] **Icon style (Filled/Outlined).** The bundled
  `MaterialIconsRound-Regular.otf` has one filled face; there is no outlined
  cut to switch to.

## P2 — engineering quality

- [x] Unit tests for `PieGeometry` hit testing and `LookConfig` (legacy motion
  mapping, labels, theme reset), running in CI (2026-12-15).
- [ ] Unit tests for `BackupManager` (encode/decode round-trip, old versions)
  and ring resolution; those need Robolectric or a pure-JSON helper.
- [ ] CI gate: unit tests + ktlint + lint on every push; keep the APK artifact.
- [ ] Screenshot pipeline for the README and for visual diffs.
- [ ] **Cache gradients in `FanView`.** It builds `LinearGradient` /
  `RadialGradient` per slice per frame; on a 120 Hz panel that is avoidable
  allocation. Key them by size/colour.
- [ ] Measure gesture latency (press to fully open) on the test phone.

## Known verification debt

- [ ] The overlay's **mid-entrance frame** was never captured: `adb` screencap
  latency (1–4 s on this link) outlasts the 210–360 ms entrance. The entrance
  code is shared with the preview, which was captured frame by frame.
- [ ] The six **sound styles** were verified through the audio pipeline (22 050
  Hz mono track routed to the speaker) but not listened to by ear.
- [ ] Frost and the theme-card change are device-verified (2026-12-14) from the
  public CI APK re-signed with the local debug key; the next release APK should
  be checked on a clean install too.

## Build notes

- Android builds: cloud only (`cloud-apk`, skill `cloud-apk-build`). No local
  Gradle.
- If the private builder cannot upload artifacts, the public repo's CI artifact
  can stand in: `gh run download -n seeker-debug`, then re-sign with
  `~/.android/debug.keystore` via `apksigner` so it updates over the installed
  debug build without wiping data.
