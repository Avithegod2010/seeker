package dev.seeker.core.model

import dev.seeker.core.action.Action
import dev.seeker.core.action.ActionRegistry

/**
 * What one slice does.
 *
 * A [Single] runs one catalogue action. A [Ring] is a reference to a group
 * stored in [PieConfig.rings], so the same group can appear twice without
 * copying its children.
 */
sealed interface SliceContent {
    data class Single(val actionId: String) : SliceContent
    data class Ring(val id: String) : SliceContent

    /** Stable storage key, shared by the store, backup and icon overrides. */
    fun key(): String = when (this) {
        is Single -> actionId
        is Ring -> "ring:$id"
    }
}

enum class RingKind {
    /** Any action from the catalogue. */
    ACTIONS,

    /** Launchable packages, chosen with the app picker. */
    APPS,

    /** Transport controls for the active media session. */
    NOW_PLAYING,

    /** App info, notifications and force stop for the foreground package. */
    CURRENT_APP,
}

/** A group of up to five slices. Stored separately from the pie, in rings.json. */
data class RingDef(
    val id: String,
    val label: String,
    val icon: String,
    val children: List<String> = emptyList(),
    val kind: RingKind = RingKind.ACTIONS,
    val builtIn: Boolean = false,
)

/** The hard cap from the design: five buttons per ring, one level deep. */
const val MAX_RING_CHILDREN = 5

/**
 * A ring child can be an action, an app or the All apps layer. The old bare
 * tokens (action id for Actions rings, package for Apps rings) still resolve,
 * so existing rings keep working after this change.
 */
object RingChildren {
    const val ALL_APPS = "all_apps"
    private const val APP = "app:"
    private const val ACTION = "action:"

    fun app(packageName: String): String = APP + packageName
    fun action(actionId: String): String = ACTION + actionId
    fun isApp(token: String): Boolean = token.startsWith(APP)
    fun isAction(token: String): Boolean = token.startsWith(ACTION)
    fun id(token: String): String = token.substringAfter(':')

    /** Normalises a child to its canonical token for duplicate checks. */
    fun canonical(token: String, kind: RingKind): String = when {
        token == ALL_APPS -> ALL_APPS
        isApp(token) || isAction(token) -> token
        kind == RingKind.APPS -> app(token)
        else -> action(token)
    }
}

/** One-line description used by the pie list and the picker, kept in one place. */
fun RingDef.describe(): String = when (kind) {
    RingKind.APPS -> "Apps ring · ${children.size} of $MAX_RING_CHILDREN"
    RingKind.NOW_PLAYING -> "Now playing · ${children.size} controls"
    RingKind.CURRENT_APP -> "Current app · ${children.size} controls"
    RingKind.ACTIONS -> buttons()
}

/** Tighter wording for the pie list, where the edit action shares the row. */
fun RingDef.rowHint(): String = when (kind) {
    RingKind.APPS -> "Apps ring · ${children.size} of $MAX_RING_CHILDREN"
    else -> buttons()
}

private fun RingDef.buttons(): String = when (children.size) {
    0 -> "Ring · empty"
    1 -> "Ring · 1 button"
    else -> "Ring · ${children.size} buttons"
}

data class PieConfig(
    val slices: List<SliceContent> = emptyList(),
    val rings: Map<String, RingDef> = emptyMap(),
    /** Keyed by [SliceContent.key]; an empty value means use the action's icon. */
    val iconOverrides: Map<String, String> = emptyMap(),
) {
    fun ringFor(slice: SliceContent): RingDef? =
        (slice as? SliceContent.Ring)?.let { rings[it.id] }
}

/** One slice, resolved against the catalogue for display. */
data class PieEntry(
    val content: SliceContent,
    val label: String,
    val hint: String,
    val icon: String,
    val action: Action? = null,
    val ring: RingDef? = null,
)

private fun SliceContent.iconOverride(overrides: Map<String, String>): String? =
    overrides[key()]?.takeIf { it.isNotBlank() }

fun PieConfig.entries(): List<PieEntry> = slices.mapNotNull { slice ->
    when (slice) {
        is SliceContent.Single -> ActionRegistry.find(slice.actionId)?.let { action ->
            PieEntry(
                content = slice,
                label = action.label,
                hint = action.hint,
                icon = slice.iconOverride(iconOverrides) ?: action.icon,
                action = action,
            )
        }

        is SliceContent.Ring -> rings[slice.id]?.let { ring ->
            PieEntry(
                content = slice,
                label = ring.label,
                hint = when (ring.children.size) {
                    0 -> "Ring · empty"
                    1 -> "Ring · 1 button"
                    else -> "Ring · ${ring.children.size} buttons"
                },
                icon = slice.iconOverride(iconOverrides) ?: ring.icon,
                ring = ring,
            )
        }
    }
}

/**
 * One icon in the fan. Glyphs come from the bundled Material Icons font; app
 * slices carry a package name instead and are drawn from the launcher icon.
 */
data class FanSlice(
    val label: String,
    val icon: String,
    val isRing: Boolean = false,
    val appPackage: String? = null,
)

fun Action.toFanSlice(): FanSlice = FanSlice(label = label, icon = icon)

fun PieEntry.toFanSlice(): FanSlice = FanSlice(
    label = label,
    icon = icon,
    isRing = ring != null,
)

/**
 * The rings every install has. They live in code rather than the store so a
 * fresh install (or a restored backup from before rings) still sees them. When
 * the user edits one, the stored copy overrides the default.
 */
object BuiltInRings {

    const val APPS = "builtin_apps"
    const val ACTIONS = "builtin_actions"
    const val NOW_PLAYING = "builtin_now_playing"
    const val CURRENT_APP = "builtin_current_app"

    val all: List<RingDef> = listOf(
        RingDef(
            id = APPS,
            label = "Apps",
            icon = "apps",
            kind = RingKind.APPS,
            builtIn = true,
        ),
        RingDef(
            id = ACTIONS,
            label = "Actions",
            icon = "tune",
            children = listOf("quick_settings", "home", "back", "recents", "notifications"),
            kind = RingKind.ACTIONS,
            builtIn = true,
        ),
        RingDef(
            id = NOW_PLAYING,
            label = "Now playing",
            icon = "graphic_eq",
            children = listOf("media_play_pause", "media_next", "media_previous"),
            kind = RingKind.NOW_PLAYING,
            builtIn = true,
        ),
        RingDef(
            id = CURRENT_APP,
            label = "Current app",
            icon = "dashboard",
            children = listOf("app_force_stop", "app_info", "app_notifications"),
            kind = RingKind.CURRENT_APP,
            builtIn = true,
        ),
    )

    val byId: Map<String, RingDef> = all.associateBy { it.id }

    fun find(id: String): RingDef? = byId[id]
}
