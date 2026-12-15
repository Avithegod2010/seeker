package dev.seeker.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seeker.core.BackupManager
import dev.seeker.core.Privileged
import dev.seeker.core.Setup
import dev.seeker.core.data.SettingsStore
import dev.seeker.core.model.AppSettings
import dev.seeker.core.model.HapticStrength
import dev.seeker.core.model.ThemeMode
import dev.seeker.ui.components.IconBubble
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.components.SeekerSlider
import dev.seeker.ui.components.SectionLabel
import dev.seeker.ui.sheets.AppPauseSheet
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { SettingsStore(context) }
    val settings by store.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val colors = Seeker.colors

    var backupStatus by remember { mutableStateOf<String?>(null) }
    var pauseSheet by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                backupStatus = if (BackupManager.export(context, uri)) {
                    "Backed up"
                } else {
                    "Couldn't write that file"
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                backupStatus = if (BackupManager.import(context, uri)) {
                    "Restored"
                } else {
                    "That file didn't look like a Seeker backup"
                }
            }
        }
    }

    fun update(next: AppSettings) {
        scope.launch { store.save(next) }
    }

    val version = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "—"
    }

    ScreenScaffold(
        title = "Settings",
        subtitle = "Where it works, theme, feel and backup",
    ) {
        SeekerCard(padding = 0.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { update(settings.copy(enabled = !settings.enabled)) }
                    .padding(horizontal = Dimens.l, vertical = Dimens.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.m),
            ) {
                IconBubble(icon = Icons.Filled.Settings, size = 40.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (settings.enabled) "Seeker is running" else "Seeker is paused",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.text,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Same switch as the Quick Settings tile",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = { update(settings.copy(enabled = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.surfaceAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textMuted,
                        uncheckedTrackColor = colors.surfaceHigh,
                        uncheckedBorderColor = colors.outline,
                    ),
                )
            }

            HorizontalDivider(color = colors.outline, modifier = Modifier.padding(start = 66.dp))

            InfoRow(
                title = "Quick Settings tile",
                subtitle = "Add Seeker to your quick settings to pause it from anywhere",
                icon = Icons.Filled.GridView,
            )

            HorizontalDivider(color = colors.outline, modifier = Modifier.padding(start = 66.dp))

            InfoRow(
                title = "Permissions",
                subtitle = "Accessibility, modify system settings and battery",
                icon = Icons.Filled.Check,
                onClick = { Setup.openAccessibility(context) },
            )
        }

        SectionLabel("App theme")

        SeekerCard {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.s)) {
                ThemeMode.entries.forEach { mode ->
                    ChoiceChip(
                        label = mode.label(),
                        selected = settings.themeMode == mode,
                        onClick = { update(settings.copy(themeMode = mode)) },
                    )
                }
            }

            Spacer(Modifier.height(Dimens.m))

            ToggleRow(
                title = "Dynamic colour",
                subtitle = "Takes the accent from your wallpaper",
                checked = settings.dynamicColor,
                onToggle = { update(settings.copy(dynamicColor = it)) },
            )
        }

        SectionLabel("Where Seeker works")

        SeekerCard(padding = 0.dp) {
            InfoRow(
                title = "Pause in these apps",
                subtitle = if (settings.pausedPackages.isEmpty()) {
                    "The handle shows everywhere"
                } else {
                    "${settings.pausedPackages.size} chosen · the handle hides there"
                },
                icon = Icons.Filled.GridView,
                onClick = { pauseSheet = true },
            )
            Box(
                Modifier
                    .padding(horizontal = Dimens.l, vertical = Dimens.m)
                    .fillMaxWidth(),
            ) {
                Text(
                    text = "Pick the apps where a handle gets in the way — games, video, " +
                        "anything full screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted.copy(alpha = 0.75f),
                )
            }
        }

        SectionLabel("Feel")

        SeekerCard {
            ToggleRow(
                title = "Vibration",
                subtitle = "Tap on open, a double tap on fire, a triple tap on a new page",
                checked = settings.vibration,
                onToggle = { update(settings.copy(vibration = it)) },
            )
            Spacer(Modifier.height(Dimens.m))
            Text(
                text = "Strength",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
            Spacer(Modifier.height(Dimens.s))
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.s)) {
                HapticStrength.entries.forEach { strength ->
                    ChoiceChip(
                        label = strength.label(),
                        selected = settings.haptic == strength,
                        onClick = { update(settings.copy(haptic = strength)) },
                    )
                }
            }

            Spacer(Modifier.height(Dimens.l))

            SeekerSlider(
                title = "Hold delay",
                valueText = "${settings.holdDelayMs} ms",
                value = settings.holdDelayMs.toFloat(),
                range = AppSettings.HOLD_RANGE.start.toFloat()..AppSettings.HOLD_RANGE.endInclusive.toFloat(),
                onValueChange = { update(settings.copy(holdDelayMs = it.toInt())) },
            )

            Text(
                text = "How long a slice must be held before it fires on its own.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted.copy(alpha = 0.75f),
            )
        }

        SectionLabel("Advanced access")

        SeekerCard {
            AdvancedAccessCard()
        }

        SectionLabel("Backup")

        SeekerCard {
            Text(
                text = "Saves a file wherever you choose. Nothing leaves the device.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
            Spacer(Modifier.height(Dimens.m))
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.s)) {
                PillButton("Back up now") {
                    exportLauncher.launch("seeker-backup.json")
                }
                PillButton("Restore") {
                    importLauncher.launch(arrayOf("application/json", "text/plain"))
                }
            }
            backupStatus?.let {
                Spacer(Modifier.height(Dimens.s))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.accent,
                )
            }
        }

        SectionLabel("Seeker")

        SeekerCard(padding = 0.dp) {
            InfoRow(
                title = "About",
                subtitle = "Version $version · MIT licence",
                icon = Icons.Filled.Info,
            )
            HorizontalDivider(color = colors.outline, modifier = Modifier.padding(start = 66.dp))
            InfoRow(
                title = "No network, no analytics",
                subtitle = "Seeker never asks for internet access",
                icon = Icons.Filled.Tune,
            )
            HorizontalDivider(color = colors.outline, modifier = Modifier.padding(start = 66.dp))
            InfoRow(
                title = "Screen reading",
                subtitle = "Only when you tap a Current-app button",
                icon = Icons.Filled.Info,
            )
        }
    }

    if (pauseSheet) {
        AppPauseSheet(
            selected = settings.pausedPackages,
            onChange = { next -> update(settings.copy(pausedPackages = next)) },
            onDismiss = { pauseSheet = false },
        )
    }
}

private const val SHIZUKU_REQUEST = 4201

/**
 * Shizuku-backed secure settings. The card shows exactly what the phone reports:
 * not running, running but not allowed, or granted with the four real controls.
 */
@Composable
private fun AdvancedAccessCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = Seeker.colors

    var state by remember { mutableStateOf(Privileged.state()) }
    var toggles by remember {
        mutableStateOf(Privileged.Toggle.entries.associateWith { Privileged.isOn(context, it) })
    }
    var speed by remember { mutableStateOf(Privileged.animationSpeed(context)) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        state = Privileged.state()
        toggles = Privileged.Toggle.entries.associateWith { Privileged.isOn(context, it) }
        speed = Privileged.animationSpeed(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }

    DisposableEffect(Unit) {
        val dispose = Privileged.registerPermissionListener { code, _ ->
            if (code == SHIZUKU_REQUEST) refresh()
        }
        onDispose { dispose() }
    }

    Column(Modifier.fillMaxWidth()) {
        when (state) {
            Privileged.State.NOT_RUNNING -> {
                Text(
                    text = "Shizuku isn't running",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Grayscale, extra dim, colour inversion and animation speed need " +
                        "Shizuku. Start it from your computer (ADB) or root, then come back to " +
                        "this page. Nothing is changed until then.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
                Spacer(Modifier.height(Dimens.m))
                PillButton("Get Shizuku") {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
            }

            Privileged.State.NEEDS_PERMISSION -> {
                Text(
                    text = "Shizuku is running",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Allow Seeker once so it can change these secure settings for you. " +
                        "You can revoke it in Shizuku at any time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
                Spacer(Modifier.height(Dimens.m))
                PillButton("Allow in Shizuku") {
                    if (!Privileged.requestPermission(SHIZUKU_REQUEST)) {
                        message = "Shizuku didn't answer. Open Shizuku and try again."
                    }
                }
            }

            Privileged.State.GRANTED -> {
                Privileged.Toggle.entries.forEach { toggle ->
                    ToggleRow(
                        title = toggle.label,
                        subtitle = toggle.hint,
                        checked = toggles[toggle] == true,
                        onToggle = { on ->
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    Privileged.setToggle(context, toggle, on)
                                }
                                refresh()
                                message = if (ok) null else "Couldn't change ${toggle.label}"
                            }
                        },
                    )
                    Spacer(Modifier.height(Dimens.s))
                }

                Text(
                    text = "Animation speed",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
                Spacer(Modifier.height(Dimens.s))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.s),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Privileged.Speed.entries.forEach { option ->
                        ChoiceChip(
                            label = option.label,
                            selected = speed == option,
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        Privileged.setAnimationSpeed(option)
                                    }
                                    refresh()
                                    message = if (ok) null else "Couldn't change the animation speed"
                                }
                            },
                        )
                    }
                }
            }
        }

        message?.let {
            Spacer(Modifier.height(Dimens.s))
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.accent,
            )
        }
    }
}

@Composable
private fun InfoRow(    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: (() -> Unit)? = null,
) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Dimens.l, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        IconBubble(icon = icon, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = Seeker.colors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) colors.accentDeep else colors.surfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.text else colors.textMuted,
        )
    }
}

@Composable
private fun PillButton(label: String, onClick: () -> Unit) {
    val colors = Seeker.colors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.surfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = colors.accent)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }
        Spacer(Modifier.size(Dimens.m))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.surfaceAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textMuted,
                uncheckedTrackColor = colors.surfaceHigh,
                uncheckedBorderColor = colors.outline,
            ),
        )
    }
}

private fun ThemeMode.label(): String = when (this) {    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
    ThemeMode.SYSTEM -> "System"
}

private fun HapticStrength.label(): String = when (this) {
    HapticStrength.LIGHT -> "Light"
    HapticStrength.MEDIUM -> "Medium"
    HapticStrength.STRONG -> "Strong"
}
