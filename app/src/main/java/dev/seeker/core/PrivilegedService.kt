package dev.seeker.core

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Runs inside the Shizuku server process (shell or root), which is why it can
 * change secure settings the app itself may not touch. It accepts one shell
 * command from [Privileged] only; the app never passes user text through it.
 */
class PrivilegedService : Service() {

    private val binder = object : IPrivilegedService.Stub() {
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

    override fun onBind(intent: Intent?): IBinder = binder
}
