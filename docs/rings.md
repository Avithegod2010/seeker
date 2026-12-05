# Rings — design for step 1

A ring is a slice that opens a second fan instead of running an action. Steps 2
(Apps / Actions / Now-playing / Current-app) and 3 (hub content) depend on this.

## Model

```kotlin
sealed interface SliceContent {
    data class Single(val actionId: String) : SliceContent
    data class Ring(val id: String, val label: String, val icon: String, val children: List<String>) : SliceContent
}

data class PieConfig(
    val slices: List<SliceContent>,
    val rings: Map<String, Ring>,   // id -> ring, so one ring can be reused
)
```

Store: `slices` keeps its current ordered list; rings are a second preference key
holding JSON, because nesting is not flat. Cap: 7 top-level slices, 5 children per
ring, 1 level deep (a ring cannot contain a ring).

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
