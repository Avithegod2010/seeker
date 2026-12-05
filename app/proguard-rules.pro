# Seeker is a plain Kotlin/Compose app with no reflection-based surface.
# R8 keeps the accessibility and tile services because the system instantiates
# them by name, so they are referenced from the manifest.

-keep class dev.seeker.overlay.SeekerAccessibilityService { *; }
-keep class dev.seeker.service.PieTileService { *; }

# Material Icons are drawn from an asset font; nothing to keep.
