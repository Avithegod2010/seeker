# Rings — design for step 1

A ring is a slice that opens a second fan instead of running an action. Steps 2
(Apps / Actions / Now-playing / Current-app) and 3 (hub content) depend on this.

## Model

```kotlin
sealed interface SliceContent {
    data class Single(val actionId: String) : SliceContent
    data class Ring(val id: String) : SliceContent   // a reference, not a copy
}

data class RingDef(
    val id: String, val label: String, val icon: String,
    val children: List<String>, val kind: RingKind, val builtIn: Boolean,
)

data class PieConfig(
    val slices: List<SliceContent>,
    val rings: Map<String, RingDef>,   // id -> ring, so one ring can be reused
)
```

The brief showed `Ring` as a slice payload carrying its own children and also a
`rings` map. That gives two sources of truth for the same child list, so the
implementation keeps the map authoritative and the slice holds only the id.
`RingDef.kind` (ACTIONS / APPS / NOW_PLAYING / CURRENT_APP) decides how children
are resolved: action ids, package names, or the platform's fixed controls.

Store: `slices` keeps its ordered token list; rings are a second preference key
holding JSON, because nesting is not flat. A single slice is still the bare
action id, so an existing install keeps its pie. Cap: 7 top-level slices, 5
children per ring, 1 level deep (a ring cannot contain a ring).

## Opening

Reuse the existing gesture and window. No new window, no resize.

- On press, the top-level fan opens as today.
- When the hovered slice is a ring, draw a **second fan** in the same `FanView`,
  with `radius * 0.62`, centred on the same hub, its children spread over the
  same 236° arc. The parent fan dims to 35% alpha; the ring's own slice stays
  highlighted as the anchor.
- Release inside a child runs that child's action and closes everything.
- Slide back until the distance falls inside `innerRadius` for ~350 ms, or lift
  on the hub: return to the parent fan with the ring still hovered.
- `selectIndex` gains a depth: `0` = top level, `1` = inside a ring. The hub area
  is only "back" at depth 1.

## Rendering

`FanView` gets `ringDepth: Int` and `ringSlices: List<Action>`. Draw order:
parent slices, then ring slices, then hub. Hit-testing checks the ring set first
when `ringDepth == 1`, so the narrower radius wins.

Keep one `PieStyle`; the child fan uses `radius` and `sweep` scaled by constants
declared next to `fanStart`, not inline numbers.

## Editor

Slices screen: a ring row shows "Ring · N buttons" and opens a child list where
items can be added, removed and reordered with the existing drag logic. Creating
a ring: picker sheet gains a "New ring" entry at the top of the catalogue.

## Verification for step 1

1. Create a ring with three children, put it in the pie.
2. Swipe in, hold on the ring: the child fan appears, parent dims.
3. Release on a child: that action runs, everything closes.
4. Swipe in, hold on the ring, slide back to the hub: parent fan returns.
5. Lift on the hub at depth 0: nothing runs (the behaviour fixed in part 8).
6. Reorder children, restart: order persists.

## Risks

- Two fans overdraw the non-touchable window; keep the dim as one full-canvas
  overlay rect rather than per-slice alpha to avoid 12 alpha passes per frame.
- Hit-test radius overlap at the boundary: give the child fan priority and make
  the parent's inner radius the boundary, not the child's outer radius.
- The hold-to-fire timer must be suppressed while a ring is open, or holding a
  ring would fire its first child instead of opening the group.

## Implemented — decisions the brief did not settle

- **Dim is a layer, not a black rect.** In a translucent overlay window a
  full-canvas black rect darkens the app behind the fan. `saveLayerAlpha` around
  the parent fan gives the same 35% parent and keeps the app untouched; it is
  still one compositing pass rather than twelve alpha passes.
- **The ring opens on hover, not after the hold delay.** This follows the
  "when the hovered slice is a ring" wording and keeps the gesture immediate.
  The hold timer is then suppressed at depth 1, so holding inside a ring never
  fires an accidental child.
- **The hub dwell is the return gesture.** 350 ms in the hub returns to the
  parent with the ring still highlighted. Lifting in the hub at depth 1 runs
  nothing and closes everything: with this window model the finger is gone, so
  the fan cannot stay open in a "back" state. Lifting at depth 0 still runs
  nothing, as before.
- **Child boundary is the parent's inner radius.** Child hits are
  `holeRatio × radius` to `0.62 × radius`, with the child set checked first.
  A flick beyond the whole fan still resolves by angle.
- **App children draw bitmaps.** Action and ring slices use the icon font; an
  Apps-ring child draws the launcher icon, cached per package.
- **Rings are typed.** Built-ins carry `kind = APPS / NOW_PLAYING / CURRENT_APP`
  so resolution stays honest: app package, media controller, or app controls.
  Built-ins live in code and are merged under any edited stored copy.
- **The editor's Edit control is an icon in the row.** A full-row `clickable`
  consumed the long-press that starts reordering. The pencil leaves the row
  draggable and gives the hint room at font scale 1.3.

## Verified on the device

Samsung test phone, 1080×2340, font scale 1.0 and 1.3:

1. Created a 3-child ring (Home, Back, Recents) through the picker and editor.
2. Holding on it drew the child fan at 62% and dimmed the parent.
3. Releasing on Recents opened the recents screen and closed the fan.
4. Moving into the hub for 350 ms brought the parent back, ring still lit.
5. Lifting in the hub at depth 0 left the launcher untouched.
6. Dragging Recents to the top, force-stopping the app and reopening showed the
   new order persisted.
