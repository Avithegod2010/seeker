package dev.seeker.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import dev.seeker.core.Privileged
import dev.seeker.core.action.Action
import dev.seeker.core.action.ActionDispatcher
import dev.seeker.core.action.ActionRegistry
import dev.seeker.core.data.PieConfigStore
import dev.seeker.core.model.FanSlice
import dev.seeker.core.model.HandleConfig
import dev.seeker.core.model.HandleSide
import dev.seeker.core.model.HapticStrength
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.PieConfig
import dev.seeker.core.model.PieEntry
import dev.seeker.core.model.PieStyle
import dev.seeker.core.model.RingChildren
import dev.seeker.core.model.RingDef
import dev.seeker.core.model.RingKind
import dev.seeker.core.model.entries
import dev.seeker.core.model.toFanSlice
import dev.seeker.core.model.toStyle

/**
 * Two windows, on purpose.
 *
 * The handle is the only touchable surface and never changes size while a finger
 * is down, so the gesture that starts on it is never interrupted. The fan lives in
 * a second, non-touchable window that is always present and simply stops drawing
 * when closed, which means it can cover half the screen without swallowing a tap
 * meant for the app underneath.
 *
 * Rings are handled entirely inside this gesture and this fan window: hovering a
 * ring opens its children in the same view at a smaller radius. Nothing resizes.
 */
class EdgeOverlay(private val service: AccessibilityService) : HandleStrip.Listener {

    private val windowManager: WindowManager =
        service.getSystemService(WindowManager::class.java)

    private val displayManager: DisplayManager =
        service.getSystemService(DisplayManager::class.java)

    private val handler = Handler(Looper.getMainLooper())

    private val density: Float = service.resources.displayMetrics.density
    private fun dp(value: Float): Int = (value * density).toInt()

    private var handleConfig = HandleConfig()
    private var look = LookConfig()

    private var strip: HandleStrip? = null
    private var fan: FanView? = null
    private var stripParams: WindowManager.LayoutParams? = null
    private var fanParams: WindowManager.LayoutParams? = null
    private var attached = false
    private var listening = false

    /** Geometry the windows were built for; display events also fire for unrelated
     *  changes (screen on/off, refresh rate), so rebuild only on a real change. */
    private var builtWidth = 0
    private var builtHeight = 0

    private var config: PieConfig = PieConfigStore.defaultConfig()
    private var slices: List<PieEntry> = config.entries()

    /** Hold on one slice for this long and it fires without lifting. */
    private var holdDelayMs = 500L

    /** Dwell in the hub before a ring steps back to its parent. */
    private val hubDelayMs = 350L

    private var hovered = -1
    private var engaged = false
    private var paused = false
    private var pausedPackages: Set<String> = emptySet()
    private var foreground: String? = null
    private var hapticStrength = HapticStrength.MEDIUM
    private val haptics = Haptics(service)
    private val sound = SoundPlayer(service)

    /* Ring gesture state. */
    private var depth = 0
    private var ringAnchor = -1
    private var ringChildren: List<RingChild> = emptyList()
    private var overHub = false
    private var blockedAt = -1

    /* The Apps ring can continue past its chosen children into all installed apps.
     * -1 means the chosen children are on screen; 0+ is an all-apps page. */
    private var activeRing: RingDef? = null
    private var allAppsPackages: List<String> = emptyList()
    private var allAppsPage = -1
    private var pageDirection = 0
    /** A page change needs a fresh approach to an end before it can fire again. */
    private var pageArmed = true
    /** A lift immediately after a layer change must not fire the child that landed under the finger. */
    private var pageChangedAt = 0L

    /** Holding at either end of the Apps list advances or steps back a layer. */
    private val pageTask = Runnable {
        if (!engaged || depth != 1 || activeRing == null) return@Runnable
        when (pageDirection) {
            1 -> advancePage()
            -1 -> retreatPage()
        }
        pageDirection = 0
        pageArmed = false
    }

    private val appLabels = HashMap<String, String?>()

    private val dispatcher by lazy { ActionDispatcher(service) }

    private val holdTask = Runnable {
        if (engaged && depth == 0 && hovered >= 0) {
            val action = slices.getOrNull(hovered)?.action ?: return@Runnable
            closeGesture()
            runAction(action)
        }
    }

    private val hubTask = Runnable {
        if (engaged && depth == 1) {
            overHub = false
            // One step at a time: an all-apps page goes back to the chosen apps,
            // and the chosen apps go back to the parent fan.
            if (allAppsPage >= 0) retreatPage() else returnToParent()
        }
    }

    /* -----------------------------------------------------------------------------------------
     * Configuration
     * --------------------------------------------------------------------------------------- */

    fun setConfig(value: PieConfig) {
        config = value
        slices = value.entries()
        fan?.slices = slices.map { it.toFanSlice() }
    }

    /** Quick Settings tile and the Settings screen both drive this. */
    fun setPaused(value: Boolean) {
        if (paused == value) return
        paused = value
        applyVisibility()
    }

    /** Hides the handle in the apps the user chose. */
    fun setPausedPackages(packages: Set<String>) {
        if (pausedPackages == packages) return
        pausedPackages = packages
        applyVisibility()
    }

    fun onForegroundChanged(packageName: String) {
        if (foreground == packageName) return
        foreground = packageName
        dispatcher.foregroundPackage = packageName
        applyVisibility()
    }

    private fun applyVisibility() {
        val hide = paused || (foreground != null && foreground in pausedPackages)
        if (hide && attached) detach()
        if (!hide && !attached) attach()
    }

    fun setHoldDelay(milliseconds: Int) {
        holdDelayMs = milliseconds.toLong().coerceIn(150L, 2000L)
    }

    fun setHaptic(strength: HapticStrength) {
        hapticStrength = strength
        strip?.haptic = strength
        haptics.strength = strength
    }

    /** Master switch for all tactile feedback. */
    fun setVibration(enabled: Boolean) {
        haptics.enabled = enabled
        if (!enabled) haptics.release()
    }

    fun setHandle(value: HandleConfig) {
        val previous = handleConfig
        handleConfig = value

        strip?.config = value
        fan?.side = value.side

        if (attached && (
                previous.side != value.side ||
                    previous.touchWidthDp != value.touchWidthDp ||
                    previous.lengthDp != value.lengthDp ||
                    previous.heightPercent != value.heightPercent
                )
        ) {
            applyGeometry()
        }
    }

    private fun applyGeometry() {
        val stripView = strip ?: return
        val stripLayout = stripParams ?: return
        val fanView = fan
        val fanLayout = fanParams

        stripLayout.width = dp(handleConfig.touchWidthDp.toFloat())
        stripLayout.height = dp(handleConfig.lengthDp.toFloat())
        stripLayout.gravity = gravity()
        stripLayout.y = centreOffset()

        runCatching { windowManager.updateViewLayout(stripView, stripLayout) }

        if (fanView != null && fanLayout != null) {
            fanLayout.gravity = gravity()
            fanLayout.y = centreOffset()
            runCatching { windowManager.updateViewLayout(fanView, fanLayout) }
        }
    }

    fun setLook(value: LookConfig) {
        val previousRadius = fanRadius()
        look = value
        fan?.style = style()

        if (attached && fanRadius() != previousRadius) {
            val fanView = fan ?: return
            val fanLayout = fanParams ?: return
            fanLayout.width = fanRadius() + dp(28f)
            fanLayout.height = fanRadius() * 2 + dp(44f)
            runCatching { windowManager.updateViewLayout(fanView, fanLayout) }
        }
    }

    private fun style(): PieStyle = look.toStyle(fanRadius().toFloat(), density)

    private fun gravity(): Int =
        (if (handleConfig.side == HandleSide.LEFT) Gravity.START else Gravity.END) or
            Gravity.CENTER_VERTICAL

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) scheduleRebuild()
        }
    }

    private val rebuildTask = Runnable {
        val metrics = displayMetrics()
        val changed = metrics.widthPixels != builtWidth || metrics.heightPixels != builtHeight
        if (attached && changed) {
            detach()
            attach()
        }
    }

    fun scheduleRebuild() {
        handler.removeCallbacks(rebuildTask)
        handler.postDelayed(rebuildTask, 350L)
    }

    /* -----------------------------------------------------------------------------------------
     * Window lifecycle
     * --------------------------------------------------------------------------------------- */

    fun attach() {
        if (attached) return

        val stripView = HandleStrip(service, this).apply {
            config = handleConfig
            haptic = hapticStrength
        }
        haptics.bind(stripView)
        val stripLayout = baseParams(
            dp(handleConfig.touchWidthDp.toFloat()),
            dp(handleConfig.lengthDp.toFloat()),
        ).apply { title = "Seeker handle" }

        if (!runCatching { windowManager.addView(stripView, stripLayout) }.isSuccess) return

        val fanView = FanView(service, style()).apply {
            slices = this@EdgeOverlay.slices.map { it.toFanSlice() }
            side = handleConfig.side
        }
        val fanLayout = baseParams(
            fanRadius() + dp(28f),
            fanRadius() * 2 + dp(44f),
        ).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            title = "Seeker fan"
        }
        runCatching { windowManager.addView(fanView, fanLayout) }

        strip = stripView
        fan = fanView
        stripParams = stripLayout
        fanParams = fanLayout
        attached = true

        val metrics = displayMetrics()
        builtWidth = metrics.widthPixels
        builtHeight = metrics.heightPixels

        if (!listening) {
            displayManager.registerDisplayListener(displayListener, handler)
            listening = true
        }
    }

    fun detach() {
        handler.removeCallbacks(rebuildTask)
        handler.removeCallbacks(holdTask)
        handler.removeCallbacks(hubTask)
        handler.removeCallbacks(pageTask)
        haptics.release()
        sound.release()
        if (listening) {
            runCatching { displayManager.unregisterDisplayListener(displayListener) }
            listening = false
        }

        strip?.let {
            runCatching { windowManager.removeView(it) }
            it.release()
        }
        fan?.let { runCatching { windowManager.removeView(it) } }

        strip = null
        fan = null
        stripParams = null
        fanParams = null
        attached = false
        engaged = false
        hovered = -1
        resetRing()
    }

    private fun baseParams(width: Int, height: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = gravity()
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            y = centreOffset()
        }

    /* -----------------------------------------------------------------------------------------
     * Geometry
     * --------------------------------------------------------------------------------------- */

    private fun displayMetrics(): DisplayMetrics {
        val metrics = DisplayMetrics()
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        if (display != null) {
            @Suppress("DEPRECATION")
            display.getRealMetrics(metrics)
        } else {
            metrics.setTo(service.resources.displayMetrics)
        }
        return metrics
    }

    private fun screenHeight(): Int = displayMetrics().heightPixels
    private fun screenWidth(): Int = displayMetrics().widthPixels

    /** Handle centre at the configured share of the screen height. */
    private fun centreOffset(): Int =
        ((handleConfig.heightPercent - 50) / 100f * screenHeight()).toInt()

    private fun centreY(): Float = screenHeight() / 2f + centreOffset()

    private fun deltaX(screenX: Float): Float =
        if (handleConfig.side == HandleSide.LEFT) -screenX else screenX - screenWidth()

    /** Pie radius, clamped so the fan still fits a landscape screen. */
    private fun fanRadius(): Int =
        minOf(dp(look.radiusDp.toFloat()), (screenHeight() - dp(64f)) / 2)

    /* -----------------------------------------------------------------------------------------
     * Gesture routing
     * --------------------------------------------------------------------------------------- */

    override fun onPressStart(screenX: Float, screenY: Float) {
        engaged = true
        handler.removeCallbacks(holdTask)
        handler.removeCallbacks(hubTask)
        handler.removeCallbacks(pageTask)
        haptics.perform(HapticEvent.PRESS)
        playClick()
        resetRing()
        fan?.clearHover()
        strip?.setEngaged(true)
        setFanVisible(true)
        updateHover(screenX, screenY)
    }

    override fun onPressMove(screenX: Float, screenY: Float) {
        if (engaged) updateHover(screenX, screenY)
    }

    override fun onPressEnd(screenX: Float, screenY: Float, cancelled: Boolean) {
        if (!engaged) return

        val wasDepth = depth
        val children = ringChildren
        val view = fan
        val index = if (cancelled || view == null) {
            -1
        } else {
            view.selectIndex(deltaX(screenX), screenY - centreY())
        }

        engaged = false
        handler.removeCallbacks(holdTask)
        handler.removeCallbacks(hubTask)
        handler.removeCallbacks(pageTask)
        pageDirection = 0
        if (cancelled) haptics.perform(HapticEvent.CANCEL)
        hovered = -1
        setFanVisible(false)
        resetRing()
        strip?.setEngaged(false)

        if (wasDepth == 1) {
            // Releasing in the hub (or anywhere off a child) runs nothing; the
            // 350 ms dwell is how the parent comes back while the finger is down.
            // All apps is a layer, so its child is entered while holding, not run.
            if (index >= 0 && SystemClock.uptimeMillis() - pageChangedAt > 700L) {
                children.getOrNull(index)?.let { child ->
                    if (!child.allApps) runChild(child)
                }
            }
            return
        }

        if (index >= 0) {
            slices.getOrNull(index)?.action?.let(::runAction)
        }
    }

    private fun closeGesture() {
        engaged = false
        handler.removeCallbacks(holdTask)
        handler.removeCallbacks(hubTask)
        handler.removeCallbacks(pageTask)
        pageDirection = 0
        hovered = -1
        setFanVisible(false)
        resetRing()
        strip?.setEngaged(false)
    }

    private fun resetRing() {
        depth = 0
        ringAnchor = -1
        ringChildren = emptyList()
        overHub = false
        blockedAt = -1
        activeRing = null
        allAppsPage = -1
        pageDirection = 0
        pageArmed = true
        pageChangedAt = 0L
        handler.removeCallbacks(pageTask)
        fan?.apply {
            ringDepth = 0
            ringSlices = emptyList()
            ringAnchor = -1
            layerLabel = ""
        }
    }

    private fun returnToParent() {
        depth = 0
        ringChildren = emptyList()
        blockedAt = -1
        activeRing = null
        allAppsPage = -1
        pageDirection = 0
        pageArmed = true
        pageChangedAt = 0L
        handler.removeCallbacks(pageTask)
        fan?.apply {
            ringDepth = 0
            ringSlices = emptyList()
            layerLabel = ""
            setHover(ringAnchor)
        }
        hovered = ringAnchor
    }

    private fun updateHover(screenX: Float, screenY: Float) {
        val view = fan ?: return
        val dx = deltaX(screenX)
        val dy = screenY - centreY()

        if (depth == 1) {
            val hub = view.inHub(dx, dy)
            if (hub != overHub) {
                overHub = hub
                handler.removeCallbacks(hubTask)
                if (hub) handler.postDelayed(hubTask, hubDelayMs)
            }

            // Hold-to-fire is deliberately off inside a ring: holding there must
            // not fire a child you did not aim at.
            handler.removeCallbacks(holdTask)

            val index = view.hitTest(dx, dy)
            if (index != hovered) {
                hovered = index
                view.setHover(index)
                if (index >= 0) haptics.perform(HapticEvent.HOVER)
            }

            // Sliding past the end of the child band reveals the extras layer
            // immediately, the way the reference's app list overscrolls.
            if (pageArmed && activeRing != null && view.pushedPastChildEnd(dx, dy)) {
                pageDirection = 1
                handler.removeCallbacks(pageTask)
                handler.postDelayed(pageTask, 90L)
                pageArmed = false
                return
            }

            // Bear down at either end of the Apps list to change layer. The last
            // child advances into all installed apps; a further hold advances a
            // page. Holding the first one walks back. Hold-to-fire stays off here.
            val last = ringChildren.size - 1
            val first = view.firstVisibleIndex(ringChildren.size)
            val direction = when {
                activeRing == null || last < 1 -> 0
                index >= 0 && ringChildren.getOrNull(index)?.allApps == true -> 1
                index == last -> 1
                index >= 0 && index <= first -> -1
                else -> 0
            }
            if (direction == 0) pageArmed = true
            if (direction != pageDirection) {
                pageDirection = direction
                handler.removeCallbacks(pageTask)
                if (direction != 0 && pageArmed) {
                    handler.postDelayed(pageTask, PAGE_DWELL_MS)
                }
            }
            return
        }

        val index = view.hitTest(dx, dy)
        val hub = view.inHub(dx, dy)

        // Just back from a ring: keep its slice lit while the finger is in the hub.
        val shown = if (index < 0 && hub && ringAnchor >= 0) ringAnchor else index
        if (shown != hovered) {
            hovered = shown
            view.setHover(shown)
            if (shown >= 0) haptics.perform(HapticEvent.HOVER)
        }

        handler.removeCallbacks(holdTask)
        val entry = slices.getOrNull(index)
        if (engaged && entry?.action != null) {
            handler.postDelayed(holdTask, holdDelayMs)
        }

        if (index < 0) {
            if (!hub) blockedAt = -1
            return
        }

        if (entry?.ring != null) {
            if (index != blockedAt && !openRing(index, entry.ring)) {
                blockedAt = index
            }
        } else {
            blockedAt = -1
            ringAnchor = -1
        }
    }

    /**
     * Opens a ring's children. Returns false when the group cannot honestly open
     * (empty, no media session, no foreground app), so the caller can avoid
     * re-toasting on every move.
     */
    private fun openRing(index: Int, ring: RingDef): Boolean {
        val reason = ringBlockedReason(ring)
        if (reason != null) {
            toast(reason)
            return false
        }

        val children = resolveChildren(ring)
        if (children.isEmpty()) {
            toast(
                if (ring.kind == RingKind.APPS) {
                    "No launchable apps in this ring"
                } else {
                    "This ring is empty"
                },
            )
            return false
        }

        val view = fan ?: return false
        depth = 1
        ringAnchor = index
        ringChildren = children
        activeRing = ring
        allAppsPage = -1
        pageDirection = 0
        pageArmed = true
        pageChangedAt = 0L
        handler.removeCallbacks(pageTask)
        hovered = -1
        overHub = false
        handler.removeCallbacks(holdTask)

        view.ringSlices = children.map { it.fanSlice() }
        view.ringAnchor = index
        view.ringDepth = 1
        view.layerLabel = if (ring.kind == RingKind.APPS) "Apps ›" else ring.label
        view.clearHover()
        haptics.perform(HapticEvent.RING)
        playClick()
        return true
    }

    private fun ringBlockedReason(ring: RingDef): String? = when (ring.kind) {
        RingKind.APPS ->
            if (ring.children.isEmpty()) "Add apps to this ring in Slices" else null

        RingKind.ACTIONS ->
            if (ring.children.isEmpty()) "This ring is empty" else null

        RingKind.NOW_PLAYING ->
            ActionRegistry.find("media_play_pause")?.let(dispatcher::reasonFor)

        RingKind.CURRENT_APP ->
            if (dispatcher.currentPackage() == null) "No app in front yet" else null
    }

    private fun resolveChildren(ring: RingDef): List<RingChild> = ring.children.mapNotNull { token ->
        when {
            token == RingChildren.ALL_APPS ->
                RingChild(label = "All apps", icon = "apps", allApps = true)

            RingChildren.isApp(token) -> {
                val packageName = RingChildren.id(token)
                val label = appLabel(packageName) ?: return@mapNotNull null
                RingChild(label = label, icon = "apps", packageName = packageName)
            }

            RingChildren.isAction(token) ->
                ActionRegistry.find(RingChildren.id(token))?.let { action ->
                    RingChild(label = action.label, icon = action.icon, action = action)
                }

            ring.kind == RingKind.APPS -> {
                val label = appLabel(token) ?: return@mapNotNull null
                RingChild(label = label, icon = "apps", packageName = token)
            }

            else -> ActionRegistry.find(token)?.let { action ->
                RingChild(label = action.label, icon = action.icon, action = action)
            }
        }
    }

    private fun appLabel(packageName: String): String? {
        if (appLabels.containsKey(packageName)) return appLabels[packageName]
        val label = runCatching {
            val manager = service.packageManager
            val info = manager.getApplicationInfo(packageName, 0)
            manager.getApplicationLabel(info).toString()
        }.getOrNull()
        appLabels[packageName] = label
        return label
    }

    /* -----------------------------------------------------------------------------------------
     * All apps: a continuation of the Apps ring, one page per fan.
     * --------------------------------------------------------------------------------------- */

    private fun ensureAllApps() {
        if (allAppsPackages.isNotEmpty()) return
        allAppsPackages = runCatching {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            service.packageManager.queryIntentActivities(intent, 0)
                .mapNotNull { it.activityInfo?.applicationInfo?.packageName }
                .distinct()
                .filter { it != service.packageName }
                .sortedBy { appLabel(it) ?: it }
        }.getOrDefault(emptyList())
    }

    private fun pageCount(): Int =
        (allAppsPackages.size + PieConfigStore.MAX_SLICES - 1) / PieConfigStore.MAX_SLICES

    private fun advancePage() {
        ensureAllApps()
        if (allAppsPackages.isEmpty()) {
            toast("No launchable apps found")
            return
        }
        val next = if (allAppsPage < 0) 0 else allAppsPage + 1
        if (next >= pageCount()) {
            toast("That's the last page")
            return
        }
        showAllAppsPage(next)
    }

    /** One step back: a page goes to the previous page, page one goes to the
     *  chosen apps, and the chosen apps go back to the parent fan. */
    private fun retreatPage() {
        if (allAppsPage > 0) {
            showAllAppsPage(allAppsPage - 1)
            return
        }

        val ring = activeRing
        if (ring == null) {
            returnToParent()
            return
        }
        allAppsPage = -1
        ringChildren = resolveChildren(ring)
        fan?.apply {
            ringSlices = ringChildren.map { it.fanSlice() }
            ringAnchor = this@EdgeOverlay.ringAnchor
            layerLabel = "Apps ›"
            clearHover()
        }
        hovered = -1
        pageChangedAt = SystemClock.uptimeMillis()
        haptics.perform(HapticEvent.PAGE)
    }

    private fun showAllAppsPage(page: Int) {
        allAppsPage = page
        val from = page * PieConfigStore.MAX_SLICES
        val packages = allAppsPackages.subList(
            from,
            minOf(from + PieConfigStore.MAX_SLICES, allAppsPackages.size),
        )
        ringChildren = packages.mapNotNull { packageName ->
            appLabel(packageName)?.let {
                RingChild(label = it, icon = "apps", packageName = packageName)
            }
        }
        fan?.apply {
            ringSlices = ringChildren.map { it.fanSlice() }
            ringAnchor = this@EdgeOverlay.ringAnchor
            layerLabel = "All apps ${page + 1}/${pageCount()}"
            clearHover()
        }
        hovered = -1
        pageChangedAt = SystemClock.uptimeMillis()
        haptics.perform(HapticEvent.PAGE)
    }

    private fun runAction(action: Action) {
        playClick()
        haptics.perform(HapticEvent.FIRE)

        if (!dispatcher.canRun(action)) {
            toast(
                dispatcher.reasonFor(action)
                    ?: "${action.label} needs a permission Seeker does not have yet",
            )
            return
        }

        if (action.id == "keep_awake") {
            val next = !Privileged.isKeepAwakeOn(service)
            Privileged.setKeepAwake(service, next) { ok ->
                if (!ok) {
                    Log.w(TAG, "action failed: keep_awake")
                    toast("Couldn't change Keep awake")
                } else {
                    toast(if (next) "Keep awake on" else "Keep awake off")
                }
            }
            return
        }

        if (!dispatcher.perform(action)) {
            Log.w(TAG, "action failed: ${action.id}")
            toast(dispatcher.reasonFor(action) ?: "Couldn't run ${action.label}")
        }
    }

    private fun runChild(child: RingChild) {
        if (child.packageName != null) {
            playClick()
            haptics.perform(HapticEvent.FIRE)
            if (!dispatcher.openPackage(child.packageName)) {
                toast("Couldn't open ${child.label}")
            }
            return
        }

        child.action?.let(::runAction)
    }

    private fun playClick() {
        if (!look.sound) return
        sound.play(look.soundStyle)
    }

    private fun toast(message: String) {
        Toast.makeText(service, message, Toast.LENGTH_SHORT).show()
    }

    private fun setFanVisible(visible: Boolean) {
        fan?.open = visible
    }

    private data class RingChild(
        val label: String,
        val icon: String,
        val action: Action? = null,
        val packageName: String? = null,
        val allApps: Boolean = false,
    ) {
        fun fanSlice(): FanSlice = FanSlice(
            label = label,
            icon = icon,
            appPackage = packageName,
        )
    }

    private companion object {
        const val TAG = "Seeker"
        const val PAGE_DWELL_MS = 180L
    }
}
