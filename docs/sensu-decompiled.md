# Sensu — decompiled evidence

Target: `com.piyush.pie` 0.1.3 (code 5), APK pulled from the test phone
(the APK is not published; SHA-256
`19AA70DA2CE66A80445ED2F8586431BACDCF61B74BCF7665B87CAA1FF2E5AA59`).
REA 7.0.0 + jadx-headless-mcp 0.8.0. The APK was never executed. These are
observations from the shipped artifact, not source code and not copied into
Seeker.

## The fan view draws the pie in one delegate

`com.piyush.pie.ui.widget.PiePreview.onDraw` (Evidence
`ev_252a2496fc8f81d1b3e8c00a66407d6a6b8a628874c4b7a81f2a852907ed6275`) shows a
custom `View` that delegates the whole fan to one helper:

```java
@Override
public final void onDraw(Canvas canvas) {
    if (this.f1989a) return;
    boolean z = this.f1974a == c.LEFT;
    float f = getResources().getDisplayMetrics().density * this.f1980a;
    EnumC1021 enumC1021 = this.f1964a.f9203a;
    float width = z ? 0.0f : getWidth();
    float fCenterY = this.f1981a.centerY() * this.f1980a;
    C1022 c1022 = this.f1965a;
    this.f1963a.m740a(
        canvas, enumC1021, width, fCenterY,
        c1022.f9217a * f, c1022.f9218a * f,
        z, this.f1964a.f9205a / 100.0f, 1.0f
    );
}
```

Observations:

- The hub sits on the window edge (`width = 0` for left, `getWidth()` for right)
  and the fan is drawn inward — the same two-window, edge-anchored model Seeker
  uses.
- The helper takes theme, hub x/y, inner and outer radius, side, hole ratio and
  alpha, so geometry and paint are shared by every preview.
- `onLayout` scales a child frame (`ChoreographerFrameCallbackC0244`) by
  `f1980a`, which is how the preview keeps its own scale separate from the
  overlay.

## Haptics

`trace_android_references` for `android.view.View.performHapticFeedback(int)`
found six direct invokes (five in obfuscated `defpackage` classes, one in
`com.piyush.pie.ui.settings.color.HueRingView`). There are **no direct
`android.os.Vibrator.vibrate` calls**, so Sensu uses system view feedback only.
Seeker's `Haptics.kt` keeps distinct waveforms and is intentionally richer.

## A decompiled swipe helper (context, not a feature to copy)

`defpackage.C0832.m3584a(Canvas, View, float, boolean)` reveals a row reveal
with a haptic at the threshold:

```java
public final void m3584a(Canvas canvas, View view, float f, boolean z) {
    view.setTranslationX(f);
    float width = view.getWidth() * 0.4f;
    if (z) {
        boolean z2 = (-f) >= width;
        if (z2 != this.f8519a) {
            this.f8519a = z2;
            if (z2) {
                this.f8521a.start();
                this.f8513a.performHapticFeedback(16);
            }
        }
    }
    if (f >= 0.0f) return;
    float progress = clamp((-f) / width, 0.0f, 1.0f);
    RectF rect = this.f8518a;
    rect.set(Math.max(view.getRight() + f, view.getLeft()),
             view.getTranslationY() + view.getTop(),
             view.getRight(), view.getHeight() + view.getTranslationY());
    canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, paint);
    // ...drawable clipped to the rounded rect, scaled 0.6..1.0 with progress
}
```

This confirms the reference's visual language: rounded, clipped rows with a
progress-scaled icon and a threshold haptic. Seeker does not copy this widget.

## What Seeker adopted (behaviour only)

- Edge-anchored hub and an inward fan, shared by overlay and previews.
- A floating light chip above the pointed slice naming it.
- Rings that mix actions, apps and an `All apps` layer.
- A left rail and wider content in landscape.

No Sensu code, assets, strings or resources were copied.
