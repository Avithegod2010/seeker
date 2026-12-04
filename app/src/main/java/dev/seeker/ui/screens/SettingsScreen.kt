package dev.seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.components.SectionLabel
import dev.seeker.ui.components.SettingRow
import dev.seeker.ui.screens.FakeSlider
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker

@Composable
fun SettingsScreen() {
    val colors = Seeker.colors

    ScreenScaffold(
        title = "Settings",
        subtitle = "Where it works, theme, feel and backup",
    ) {
        SeekerCard(padding = 0.dp) {
            SettingRow(
                icon = Icons.Filled.Shield,
                title = "Reliability",
                subtitle = "Uptime, battery and recovery",
                trailing = { Chevron() },
            )
            HorizontalDivider(color = colors.outline)
            SettingRow(
                icon = Icons.Filled.Settings,
                title = "Where Seeker works",
                subtitle = "Pauses for games and video",
                trailing = { Chevron() },
            )
            HorizontalDivider(color = colors.outline)
            SettingRow(
                icon = Icons.Filled.Check,
                title = "Seeker tile",
                subtitle = "Added · tap to pause",
                trailing = { Chevron() },
            )
        }

        Text(
            text = "While paused, handles disappear and nothing opens the pie. Swipes from the edge go to the app instead.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = Dimens.l, vertical = Dimens.m),
        )

        Spacer(Modifier.height(Dimens.m))

        SectionLabel("App theme")

        SeekerCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.s),
            ) {
                Segment(text = "Light", selected = false, modifier = Modifier.weight(1f))
                Segment(text = "Dark", selected = false, modifier = Modifier.weight(1f))
                Segment(text = "System", selected = true, modifier = Modifier.weight(1f))
            }

            HorizontalDivider(color = colors.outline)

            SettingRow(
                icon = Icons.Filled.AutoAwesome,
                title = "Dynamic theme",
                subtitle = "Takes colors from device wallpaper",
                trailing = { StaticSwitch(checked = false) },
            )

            HorizontalDivider(color = colors.outline)

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "App theme",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Lilac",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.m),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = Dimens.m),
            ) {
                ColorCircle(color = Color(0xFFC9B6F7), selected = true)
                ColorCircle(color = Color(0xFFA8C7FA))
                ColorCircle(color = Color(0xFFB7E4C7))
                ColorCircle(color = Color(0xFFF6C99B))
            }
        }

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("Feel")

        SeekerCard {
            SettingRow(
                icon = Icons.Filled.Gesture,
                title = "Haptic feedback",
                subtitle = "A light tick as you cross each slice",
                trailing = { StaticSwitch(checked = true) },
            )

            HorizontalDivider(color = colors.outline)

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Strength",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.weight(1f))
                Segment(text = "Light", selected = false)
                Spacer(Modifier.width(Dimens.s))
                Segment(text = "Medium", selected = true)
                Spacer(Modifier.width(Dimens.s))
                Segment(text = "Strong", selected = false)
            }

            HorizontalDivider(color = colors.outline)

            SettingRow(
                icon = Icons.Filled.Gesture,
                title = "Flick to select",
                subtitle = "Picks by direction, so overshooting still lands",
                trailing = { StaticSwitch(checked = true) },
            )

            HorizontalDivider(color = colors.outline)

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Hold delay",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "400 ms",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }
            FakeSlider(0.4f)
        }

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("Seeker")

        SeekerCard(padding = 0.dp) {
            SettingRow(
                icon = Icons.Filled.Backup,
                title = "Backup & restore",
                subtitle = "Daily, to your Downloads folder",
                trailing = { Chevron() },
            )
            HorizontalDivider(color = colors.outline)
            SettingRow(
                icon = Icons.Filled.Info,
                title = "About",
                subtitle = "Who makes it, privacy and permissions",
                trailing = { Chevron() },
            )
        }
    }
}

@Composable
private fun Segment(text: String, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = Seeker.colors
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.accentDeep else colors.surfaceHigh, shape)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.text else colors.textMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun ColorCircle(color: Color, selected: Boolean = false) {
    val colors = Seeker.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (selected) Modifier.border(2.dp, colors.accent, CircleShape) else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = colors.onAccentSoft,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun Chevron() {
    Icon(
        imageVector = Icons.Filled.ChevronRight,
        contentDescription = null,
        tint = Seeker.colors.textMuted,
        modifier = Modifier.size(20.dp),
    )
}

@Composable
private fun StaticSwitch(checked: Boolean) {
    val colors = Seeker.colors
    Switch(
        checked = checked,
        onCheckedChange = null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.surfaceAccent,
            checkedTrackColor = colors.accent,
            uncheckedThumbColor = colors.text,
            uncheckedTrackColor = colors.surfaceHigh,
            uncheckedBorderColor = colors.outline,
        ),
    )
}
