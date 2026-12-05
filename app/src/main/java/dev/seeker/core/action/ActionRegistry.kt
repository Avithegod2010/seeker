package dev.seeker.core.action

/**
 * The catalogue. Tier A entries run today; entries marked [Capability.WRITE_SETTINGS]
 * or [Capability.NOTIFICATION_LISTENER] are listed so the picker can show them with
 * an honest state instead of pretending they work.
 */
object ActionRegistry {

    val all: List<Action> = listOf(
        Action(
            id = "quick_settings",
            label = "Quick Settings",
            hint = "Opens your quick toggles",
            icon = "tune",
            category = ActionCategory.NAVIGATION,
        ),
        Action(
            id = "notifications",
            label = "Notifications",
            hint = "Pulls down your notifications",
            icon = "notifications",
            category = ActionCategory.NAVIGATION,
        ),
        Action(
            id = "home",
            label = "Home",
            hint = "Goes to your home screen",
            icon = "home",
            category = ActionCategory.NAVIGATION,
        ),
        Action(
            id = "back",
            label = "Back",
            hint = "Goes back one screen",
            icon = "arrow_back",
            category = ActionCategory.NAVIGATION,
        ),
        Action(
            id = "recents",
            label = "Recents",
            hint = "Shows your recently used apps",
            icon = "filter_none",
            category = ActionCategory.NAVIGATION,
        ),
        Action(
            id = "split_screen",
            label = "Split screen",
            hint = "Shows two apps side by side",
            icon = "splitscreen",
            category = ActionCategory.NAVIGATION,
        ),
        Action(
            id = "lock_screen",
            label = "Lock screen",
            hint = "Turns the screen off",
            icon = "lock",
            category = ActionCategory.DEVICE,
        ),
        Action(
            id = "screenshot",
            label = "Screenshot",
            hint = "Captures what's on screen",
            icon = "screenshot",
            category = ActionCategory.DEVICE,
        ),
        Action(
            id = "power_menu",
            label = "Power menu",
            hint = "Restart, power off and more",
            icon = "power_settings_new",
            category = ActionCategory.DEVICE,
        ),
        Action(
            id = "flashlight",
            label = "Flashlight",
            hint = "Turns the light on or off",
            icon = "flashlight_on",
            category = ActionCategory.DEVICE,
        ),
        Action(
            id = "brightness_up",
            label = "Brighter",
            hint = "Raises screen brightness",
            icon = "brightness_high",
            category = ActionCategory.DEVICE,
            capability = Capability.WRITE_SETTINGS,
        ),
        Action(
            id = "brightness_down",
            label = "Dimmer",
            hint = "Lowers screen brightness",
            icon = "brightness_low",
            category = ActionCategory.DEVICE,
            capability = Capability.WRITE_SETTINGS,
        ),
        Action(
            id = "adaptive_brightness",
            label = "Adaptive brightness",
            hint = "Turns adaptive brightness on or off",
            icon = "brightness_auto",
            category = ActionCategory.DEVICE,
            capability = Capability.WRITE_SETTINGS,
        ),
        Action(
            id = "volume_up",
            label = "Volume up",
            hint = "Turns the volume up",
            icon = "volume_up",
            category = ActionCategory.MEDIA,
        ),
        Action(
            id = "volume_down",
            label = "Volume down",
            hint = "Turns the volume down",
            icon = "volume_down",
            category = ActionCategory.MEDIA,
        ),
        Action(
            id = "mute",
            label = "Mute",
            hint = "Mutes media sound",
            icon = "volume_off",
            category = ActionCategory.MEDIA,
        ),
        Action(
            id = "volume_panel",
            label = "Volume panel",
            hint = "Every volume slider at once",
            icon = "graphic_eq",
            category = ActionCategory.MEDIA,
        ),
        Action(
            id = "play_pause",
            label = "Play or pause",
            hint = "Pauses or resumes playback",
            icon = "play_arrow",
            category = ActionCategory.MEDIA,
        ),
        Action(
            id = "next_track",
            label = "Next track",
            hint = "Skips to the next song",
            icon = "skip_next",
            category = ActionCategory.MEDIA,
        ),
        Action(
            id = "previous_track",
            label = "Previous track",
            hint = "Skips to the previous song",
            icon = "skip_previous",
            category = ActionCategory.MEDIA,
        ),
        Action(
            id = "media_play_pause",
            label = "Media play/pause",
            hint = "Controls the active media session",
            icon = "play_arrow",
            category = ActionCategory.MEDIA,
            capability = Capability.NOTIFICATION_LISTENER,
        ),
        Action(
            id = "media_next",
            label = "Media next",
            hint = "Next track in the active session",
            icon = "skip_next",
            category = ActionCategory.MEDIA,
            capability = Capability.NOTIFICATION_LISTENER,
        ),
        Action(
            id = "media_previous",
            label = "Media previous",
            hint = "Previous track in the active session",
            icon = "skip_previous",
            category = ActionCategory.MEDIA,
            capability = Capability.NOTIFICATION_LISTENER,
        ),
        Action(
            id = "apps",
            label = "Apps",
            hint = "Opens your app drawer",
            icon = "apps",
            category = ActionCategory.APPS,
        ),
        Action(
            id = "open_url",
            label = "Open a URL",
            hint = "Opens a website you choose",
            icon = "link",
            category = ActionCategory.APPS,
        ),
        Action(
            id = "web_search",
            label = "Web search",
            hint = "Searches the web",
            icon = "search",
            category = ActionCategory.APPS,
        ),
        Action(
            id = "clear_notifications",
            label = "Clear notifications",
            hint = "Dismisses every notification",
            icon = "notifications_off",
            category = ActionCategory.DEVICE,
            capability = Capability.NOTIFICATION_LISTENER,
        ),
        Action(
            id = "app_force_stop",
            label = "Force stop",
            hint = "Stops the app in front, after you confirm",
            icon = "close",
            category = ActionCategory.APPS,
        ),
        Action(
            id = "app_info",
            label = "App info",
            hint = "Settings for the app in front",
            icon = "info",
            category = ActionCategory.APPS,
        ),
        Action(
            id = "app_notifications",
            label = "App notifications",
            hint = "Notification settings for the app in front",
            icon = "notifications",
            category = ActionCategory.APPS,
        ),
    )

    private val byId = all.associateBy { it.id }

    fun find(id: String): Action? = byId[id]

    fun require(id: String): Action = requireNotNull(byId[id]) { "Unknown action: $id" }
}
