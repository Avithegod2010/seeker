# Handoff — make Look fuller, livelier and closer to Sensu

Read this with `AGENT.md`. This file is the task brief for the next agent.

## Status (latest pass)

Landed: the six motion styles with real `FanView` entrance animations and a
replaying preview, the six synthesised sound styles (`SoundPlayer.kt`, no
bundled audio, no lock), the motion Speed control wired to the real duration,
the card polish (44 dp bubbles, accent fill + check, press scale, staggered
entrance), and a landscape frame that no longer cuts the rail or the preview.

Verified on the phone: portrait and landscape at font 1.0 and 1.3, the preview
replay (frames captured mid-animation), the audio track playing to the speaker,
persistence of theme/motion/speed/sound style across a restart, and the real
overlay fan opening from the handle (edge-anchored, rounded slices, captured
fully open). Only a distinct mid-entrance overlay frame is missing: adb
screencap latency outlasts the entrance. Remaining work is the rest of
`AGENT.md`'s checklist (Blur, Frost, Band, Icon style, exact theme-card
typography).

## Goal

Make Seeker's Look screen feel as full and alive as Sensu's, and add the
customisation that is still missing — especially **motion styles**, **sound
styles**, the **opening animation**, and the overall card/selection polish.

The reference is installed on the test phone (`com.piyush.pie`). Do not
repackage it or copy its assets. Use it only for visual reference.

## What Sensu's current Look has that ours does not

From the latest screenshots:

### Motion styles (inside Motion)
A list of full-width cards, each with a round icon, title, subtitle and a check
on the selected one:

| Style | Subtitle | Icon idea |
| --- | --- | --- |
| Fan | Opens as one | sunburst / fan |
| Ripple | Middle first | concentric ripple |
| Cascade | Slice by slice | three dots |
| Flip | Turns face up | flipping card |
| Gather | Settles in | arrows inward |
| Sweep | Sweeps round | circular sweep |

Selected card uses the accent fill; the rest are dark cards with accent icon
bubbles.

### Sound styles (inside Sound)
Header: “Sounds” with “A soft sound as you open, cross, hold and pick”, plus a
lock on Sensu. Styles are full-width cards with icon + name:

Tile · Pebble · Glass · Keys · Noir · Wood

Pebble is selected in the reference. Sensu locks this behind Pro. **Seeker has
no paywall**, so do not fake a lock. Either implement real sounds or say honestly
that sound styles are not available.

### Overall liveliness / design
- Every group is its own rounded card with a large icon bubble.
- Rows have generous height, strong hierarchy (title + muted subtitle).
- Selected rows are filled with the accent and show a check.
- The preview re-animates when a style changes, so the choice is visible.
- Opening animation is part of the identity, not a single fade/scale.

## Current Seeker state (already built)

- Look structure is close to Sensu: centred visual-only preview, Home pill,
  horizontal Theme rail, accent section labels, one card per group, Reset card,
  “In every theme” cards.
- Preview is **visual only** — it must never open or run slices.
- Themes: Expressive, Glass, Retro, Monolith, Noir, Dot, Midnight, Ember.
- Motion now has six card rows — `FAN`, `RIPPLE`, `CASCADE`, `FLIP`, `GATHER`,
  `SWEEP` — each with its own real entrance animation in `FanView`, plus a
  working Speed control. The retired stored value `SLIDE` reads as `GATHER`.
- Sound is a master switch plus six synthesised styles (Tile, Pebble, Glass,
  Keys, Noir, Wood) in `SoundPlayer.kt`.
- Real controls already added: slice gap, outline width, shadow softness,
  depth, custom accent (hue/vividness/hex).
- Commits through `ae28ee7`; build is green.

## Files to work in

| File | Why |
| --- | --- |
| `app/src/main/java/dev/seeker/core/model/LookConfig.kt` | `PieMotion`, `PieTheme`, `PieStyle`, ranges, labels, presets |
| `app/src/main/java/dev/seeker/core/data/LookConfigStore.kt` | persist motion/sound style |
| `app/src/main/java/dev/seeker/core/BackupManager.kt` | include new fields |
| `app/src/main/java/dev/seeker/overlay/FanView.kt` | per-style opening animations, preview stage |
| `app/src/main/java/dev/seeker/overlay/EdgeOverlay.kt` | real fan uses the same motion style |
| `app/src/main/java/dev/seeker/ui/screens/LookScreen.kt` | motion/sound card lists, selection, live retrigger |
| new `app/src/main/java/dev/seeker/overlay/SoundPlayer.kt` | real click styles, if implemented |
| `AGENT.md` / this file | keep the plan current |

## Implementation order

1. **Motion model + UI cards**
   - Expand `PieMotion` to FAN, RIPPLE, CASCADE, FLIP, GATHER, SWEEP.
   - Keep reading old `SLIDE` values without crashing (map to SWEEP or keep as
     legacy).
   - Add `label()` and `subtitle()` and a glyph name for each.
   - Replace the Motion chips with the card list from the table, with a check on
     the selected row and the accent fill.
2. **Real opening animations in `FanView`**
   - FAN: current all-at-once scale/sweep.
   - RIPPLE: slices appear from the middle outward with a per-slice delay.
   - CASCADE: slice-by-slice stagger.
   - FLIP: each slice flips face-up (scaleY/rotationX feel).
   - GATHER: slices start spread wide and settle into place.
   - SWEEP: rotate the arc into place (current SWEEP).
   - The Look preview should re-run the animation when the style changes.
3. **Sound styles (only if real audio is possible)**
   - `SoundStyle` enum + persistence + backup.
   - Implement six short, distinct generated ticks/soft clicks (ToneGenerator or
     a tiny synthesized PCM buffer) — no copied Sensu audio.
   - UI: “Sounds” header + six cards with check. Do not show a lock.
   - If real distinct sounds are not possible, leave the current single sound
     toggle and record the limitation; do not add dead rows.
4. **Polish**
   - Row press/selection animation, accent check, staggered entrance.
   - Re-trigger the preview animation on theme/motion changes.
   - Keep the preview non-interactive.
5. **Build and commit**
   - Build with the command in `AGENT.md`; do not use `gradlew`.
   - Gitleaks before push.
   - Device verification later (phone was busy): portrait, landscape, font 1.3,
     preview animation, real overlay fan animation, persistence after restart.

## Rules

- Do not repackage or copy Sensu; reference only.
- The Look preview is visual only.
- No fake paywall, no dead sliders, no invented stats.
- Keep the app dark and quiet; do not brighten the whole UI.
- If another app takes the foreground on the phone, let it be.
- Update `AGENT.md` when something is done or deferred.

## Definition of done

- Motion list matches the reference structure and all six styles animate for
  real in the preview and the overlay.
- Sound styles either work with real audio or are honestly omitted.
- The Look screen feels as full/lively as the reference without fake content.
- Build green, gitleaks clean, committed and pushed.
