package dev.seeker.core.action

/**
 * The slices a fresh install starts with. Replaced by the stored configuration
 * once the Slices screen lands.
 */
object DefaultPie {
    val slices: List<Action> = listOf(
        ActionRegistry.require("quick_settings"),
        ActionRegistry.require("home"),
        ActionRegistry.require("back"),
        ActionRegistry.require("recents"),
        ActionRegistry.require("notifications"),
    )
}
