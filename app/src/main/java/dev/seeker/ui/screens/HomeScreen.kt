package dev.seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seeker.core.Setup
import dev.seeker.core.data.HandleConfigStore
import dev.seeker.core.data.LookConfigStore
import dev.seeker.core.data.PieConfigStore
import dev.seeker.core.model.HandleConfig
import dev.seeker.core.model.HandleSide
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.entries
import dev.seeker.core.model.label
import dev.seeker.core.model.toFanSlice
import dev.seeker.ui.components.IconBubble
import dev.seeker.ui.components.PieStage
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker

@Composable
fun HomeScreen(
    onNavigate: (Int) -> Unit,
    onPractice: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = Seeker.colors

    var accessibility by remember { mutableStateOf(Setup.accessibilityEnabled(context)) }
    var writeSettings by remember { mutableStateOf(Setup.canWriteSettings(context)) }
    var battery by remember { mutableStateOf(Setup.batteryUnrestricted(context)) }
    var notificationAccess by remember { mutableStateOf(Setup.notificationAccess(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibility = Setup.accessibilityEnabled(context)
                writeSettings = Setup.canWriteSettings(context)
                battery = Setup.batteryUnrestricted(context)
                notificationAccess = Setup.notificationAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pieStore = remember(context) { PieConfigStore(context) }
    val handleStore = remember(context) { HandleConfigStore(context) }
    val lookStore = remember(context) { LookConfigStore(context) }

    val pie by pieStore.config.collectAsStateWithLifecycle(
        initialValue = PieConfigStore.defaultConfig(),
    )
    val handle by handleStore.config.collectAsStateWithLifecycle(initialValue = HandleConfig())
    val look by lookStore.config.collectAsStateWithLifecycle(initialValue = LookConfig())

    val entries = remember(pie) { pie.entries() }

    ScreenScaffold(
        title = "Seeker",
        subtitle = "Your controls, under your thumb",
    ) {
        StatusCard(
            enabled = accessibility,
            onClick = { if (!accessibility) Setup.openAccessibility(context) },
        )

        val missing = buildList {
            if (!accessibility) add(
                SetupItem(
                    title = "Accessibility",
                    subtitle = "Draws the handle and runs your slices",
                    icon = Icons.Filled.Accessibility,
                    required = true,
                    onClick = { Setup.openAccessibility(context) },
                ),
            )
            if (!writeSettings) add(
                SetupItem(
                    title = "Modify system settings",
                    subtitle = "Unlocks the brightness slices",
                    icon = Icons.Filled.Tune,
                    required = false,
                    onClick = { Setup.openWriteSettings(context) },
                ),
            )
            if (!battery) add(
                SetupItem(
                    title = "Unrestricted battery",
                    subtitle = "Keeps the handle alive in the background",
                    icon = Icons.Filled.BatteryFull,
                    required = false,
                    onClick = { Setup.openBatterySettings(context) },
                ),
            )
            if (!notificationAccess) add(
                SetupItem(
                    title = "Notification access",
                    subtitle = "Unlocks the Now-playing ring and clearing notifications",
                    icon = Icons.Filled.Notifications,
                    required = false,
                    onClick = { Setup.openNotificationAccess(context) },
                ),
            )
        }

        if (missing.isNotEmpty()) {
            Spacer(Modifier.height(Dimens.m))
            SetupCard(
                items = missing,
                critical = !accessibility,
            )
        }

        Spacer(Modifier.height(Dimens.l))

        val screenHeight = LocalConfiguration.current.screenHeightDp.dp
        val stageHeight = (screenHeight * 0.22f).coerceIn(130.dp, 220.dp)

        val stage: @Composable () -> Unit = {
            PieStage(
                slices = entries.map { it.toFanSlice() },
                look = look,
                height = stageHeight,
                hoverIndex = entries.size / 2,
            ) {
                Button(
                    onClick = onPractice,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(Dimens.l)
                        .height(52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentSoft,
                        contentColor = colors.onAccentSoft,
                    ),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Practice", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        val tiles: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.m)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.m)) {
                    FeatureTile(
                        title = "Slices",
                        subtitle = "${entries.size} in the pie",
                        icon = Icons.Filled.PieChart,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(1) },
                    )
                    FeatureTile(
                        title = "Handle",
                        subtitle = if (handle.side == HandleSide.LEFT) "Left edge" else "Right edge",
                        icon = Icons.Filled.Gesture,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(3) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.m)) {
                    FeatureTile(
                        title = "Look",
                        subtitle = look.theme.label(),
                        icon = Icons.Filled.Palette,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(2) },
                    )
                    FeatureTile(
                        title = "Practice",
                        subtitle = "Try it safely",
                        icon = Icons.Filled.PlayArrow,
                        modifier = Modifier.weight(1f),
                        onClick = onPractice,
                    )
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth > 600.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.m),
                ) {
                    Box(Modifier.weight(1.2f)) { stage() }
                    Box(Modifier.weight(1f)) { tiles() }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    stage()
                    Spacer(Modifier.height(Dimens.l))
                    tiles()
                }
            }
        }
    }
}

private data class SetupItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val required: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun StatusCard(enabled: Boolean, onClick: () -> Unit) {
    val colors = Seeker.colors
    SeekerCard(color = colors.surfaceAccent, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (enabled) "Seeker is on" else "Seeker is off",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.text,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (enabled) {
                        "Swipe in from the edge of the screen"
                    } else {
                        "Tap to grant accessibility access"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text.copy(alpha = 0.72f),
                )
            }
            Spacer(Modifier.width(Dimens.m))
            Switch(
                checked = enabled,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    uncheckedThumbColor = colors.text,
                    uncheckedTrackColor = colors.surfaceHigh,
                    uncheckedBorderColor = colors.outline,
                    checkedThumbColor = colors.surfaceAccent,
                    checkedTrackColor = colors.accent,
                ),
            )
        }
    }
}

@Composable
private fun SetupCard(items: List<SetupItem>, critical: Boolean) {
    val colors = Seeker.colors
    var expanded by rememberSaveable { mutableStateOf(false) }
    val showRows = critical || expanded

    SeekerCard(padding = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !critical) { expanded = !expanded }
                .padding(horizontal = Dimens.l, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Finish setup",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (critical) {
                        "Accessibility is required"
                    } else {
                        "${items.size} optional · tap to see"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }
            if (!critical) {
                Text(
                    text = if (expanded) "Hide" else "Show",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                )
            }
        }

        if (showRows) {
            items.forEachIndexed { index, item ->
                Box(
                    Modifier
                        .padding(start = 66.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.outline),
                )
                SetupRow(item)
            }
        }
    }
}

@Composable
private fun SetupRow(item: SetupItem) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = item.onClick)
            .padding(horizontal = Dimens.l, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(Radii.chip.let { androidx.compose.foundation.shape.RoundedCornerShape(it) })
                .background(
                    if (item.required) colors.accent.copy(alpha = 0.16f)
                    else colors.surfaceHigh,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = if (item.required) colors.accent else colors.textMuted,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.text)
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.surfaceHigh)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = "Set up",
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
            )
        }
    }
}

@Composable
private fun FeatureTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = Seeker.colors
    SeekerCard(modifier = modifier, padding = 12.dp, onClick = onClick) {
        IconBubble(icon = icon, size = 32.dp, iconSize = 17.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
