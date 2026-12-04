package dev.seeker.core.action

/** What an action needs before it can run. */
enum class Capability {
    /** Works from the accessibility service alone. */
    ACCESSIBILITY,

    /** Needs the user to grant "Modify system settings". */
    WRITE_SETTINGS,

    /** Needs a notification listener. */
    NOTIFICATION_LISTENER,

    /** Needs privileged secure-settings access. */
    PRIVILEGED,
}

enum class ActionCategory {
    NAVIGATION,
    DEVICE,
    MEDIA,
    APPS,
}

data class Action(
    val id: String,
    val label: String,
    val hint: String,
    val icon: String,
    val category: ActionCategory,
    val capability: Capability = Capability.ACCESSIBILITY,
)
