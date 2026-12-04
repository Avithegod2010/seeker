package dev.seeker.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class InstalledApp(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

/**
 * Launchable apps. The manifest `queries` declaration is what makes these
 * visible without asking for any permission.
 */
fun loadInstalledApps(context: Context): List<InstalledApp> {
    val manager = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    return manager.queryIntentActivities(intent, 0)
        .mapNotNull { it.activityInfo?.applicationInfo }
        .distinctBy { it.packageName }
        .filter { it.packageName != context.packageName }
        .map { info ->
            InstalledApp(
                packageName = info.packageName,
                label = info.loadLabel(manager).toString(),
                icon = runCatching {
                    info.loadIcon(manager).toBitmap(96, 96).asImageBitmap()
                }.getOrNull(),
            )
        }
        .sortedBy { it.label.lowercase() }
}
