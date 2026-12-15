package dev.seeker.core

import android.content.Context
import androidx.annotation.Keep

/**
 * Runs inside the Shizuku server process (shell or root), which is why it can
 * change secure settings the app itself may not touch.
 *
 * Shizuku instantiates the class named in [Shizuku.UserServiceArgs] directly,
 * so it must extend the AIDL Stub rather than being an Android Service and must
 * not be declared in the manifest. It accepts one shell command from
 * [Privileged] only; the app never passes user text through it.
 */
class PrivilegedService : IPrivilegedService.Stub {

    /** Constructor is required by Shizuku. */
    @Keep
    constructor() : super()

    /** Shizuku API v13 can construct with a package Context; we do not need it. */
    @Keep
    @Suppress("UNUSED_PARAMETER")
    constructor(context: Context) : super()

    override fun run(command: String?): Boolean {
        if (command.isNullOrBlank()) return false
        return runCatching {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            process.inputStream.use { it.readBytes() }
            process.waitFor() == 0
        }.getOrDefault(false)
    }
}
