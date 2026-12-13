# Seeker — shipping backlog

Permanent list of what is left to ship, in priority order. Last updated
2026-12-14. Check items off here as they land; keep the reasons with the items so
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
- [ ] **Repo hardening (free on public repos):** Dependabot alerts, CodeQL, and
  branch protection on `main` (require the build check). Optional but cheap.

## P1 — public release

- [ ] **First signed release.** Add a signing profile on the builder, bump
  `versionCode`/`versionName`, tag `v0.2.0`, publish a GitHub Release with the
  APK and a changelog. The release key must be yours; never generate or commit a
  production key.
- [ ] **README for strangers.** Short pitch, 3–4 screenshots or a short GIF
  (Look, the overlay mid-gesture, rings), install steps, the accessibility
  permission explained plainly, and the clean-room/MIT note.
- [ ] **Community files.** `CONTRIBUTING.md`, `SECURITY.md`, issue templates
  (bug with device/Android version, feature request), and repo topics
  (`android`, `accessibility`, `kotlin`, `jetpack-compose`, `overlay`).
- [ ] **Turn off the unused wiki** in repo settings.

## P2 — product roadmap

### Step 6 — Tier-B actions
Every action capability-gated with an honest "needs X" state.
- [ ] Wi-Fi, Bluetooth, mobile data, location toggles.
- [ ] Set alarm, start timer, stopwatch.
- [ ] Page up / page down, previous app.
- [ ] App info, force stop, clear recents.
- [ ] Rotate, screen timeout, keep awake, keyboard switch, assistant.
- Acceptance: each action shows why it is unavailable instead of failing
  silently; no action appears unless it can run.

### Step 5 — Shizuku advanced access
- [ ] Grayscale, extra dim, animation speed via secure settings.
- [ ] Honest "Shizuku not installed / not running" state with a setup link.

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

- [ ] Unit tests for `PieGeometry` (hit testing, arcs), `BackupManager`
  (encode/decode round-trip, old versions) and ring resolution. Pure Kotlin, no
  device needed.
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
