package dev.seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.unit.Dp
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
fun HandleScreen() {
    val colors = Seeker.colors

    ScreenScaffold(
        title = "Handle",
        subtitle = "Changes show up on this phone's edge right away",
    ) {
        SectionLabel("Where to swipe from")

        SeekerCard(padding = 0.dp) {
            SettingRow(
                icon = Icons.Filled.Gesture,
                title = "Left edge",
                subtitle = "Swipe in from the left side",
                trailing = { StaticSwitch(checked = false) },
            )
            HorizontalDivider(color = colors.outline)
            SettingRow(
                icon = Icons.Filled.Gesture,
                title = "Right edge",
                subtitle = "Swipes in from the right side",
                trailing = { StaticSwitch(checked = true) },
            )
        }

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("Size and position")

        SeekerCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Right handle",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "220 dp long · 4 dp thick",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }

            Spacer(Modifier.height(Dimens.m))
            SliderBlock(label = "Length", value = "220 dp", fraction = 0.55f)
            Spacer(Modifier.height(Dimens.m))
            SliderBlock(label = "Thickness", value = "4 dp", fraction = 0.12f)
            Spacer(Modifier.height(Dimens.m))
            SliderBlock(label = "Height on screen", value = "59%", fraction = 0.59f)
        }

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("Look")

        SeekerCard {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Shape",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Pill",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }

            Spacer(Modifier.height(Dimens.m))

            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.s)) {
                ShapeChip("Pill", true, 34.dp, 8.dp, Modifier.weight(1f))
                ShapeChip("Three", false, 26.dp, 8.dp, Modifier.weight(1f))
                ShapeChip("Glow", false, 30.dp, 12.dp, Modifier.weight(1f))
                ShapeChip("Beads", false, 20.dp, 10.dp, Modifier.weight(1f))
            }
            Spacer(Modifier.height(Dimens.s))
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.s)) {
                ShapeChip("Drop", false, 14.dp, 14.dp, Modifier.weight(1f))
                ShapeChip("Moon", false, 22.dp, 12.dp, Modifier.weight(1f))
                ShapeChip("Tab", false, 30.dp, 6.dp, Modifier.weight(1f))
                ShapeChip("Aurora", false, 28.dp, 16.dp, Modifier.weight(1f))
            }

            Spacer(Modifier.height(Dimens.l))

            Text(
                text = "Color",
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
            )
            Spacer(Modifier.height(Dimens.s))
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ColorChip(text = "Theme")
                ColorChip(text = "Accent", selected = true)
                ColorChip(text = "Contrast")
                ColorChip(text = "Your color", withLock = true)
            }

            Spacer(Modifier.height(Dimens.l))

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Visibility",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "7%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }
            FakeSlider(0.07f)
        }

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("Keyboard")

        SeekerCard(padding = 0.dp) {
            SettingRow(
                icon = Icons.Filled.Keyboard,
                title = "Stay above the keyboard",
                subtitle = "Moves up while you type",
                trailing = { StaticSwitch(checked = true) },
            )
        }
    }
}

@Composable
private fun SliderBlock(label: String, value: String, fraction: Float) {
    val colors = Seeker.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.text,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = colors.textMuted,
        )
    }
    FakeSlider(fraction)
}

@Composable
private fun ShapeChip(
    name: String,
    selected: Boolean,
    markWidth: Dp,
    markHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = Seeker.colors
    val shape = RoundedCornerShape(Radii.chip)
    Column(
        modifier = modifier
            .aspectRatio(0.78f)
            .clip(shape)
            .background(colors.surfaceHigh, shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) colors.accent else colors.outline,
                shape = shape,
            )
            .padding(Dimens.s),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(markWidth)
                .height(markHeight)
                .clip(RoundedCornerShape(50))
                .background(if (selected) colors.accent else colors.textMuted.copy(alpha = 0.6f)),
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.text else colors.textMuted,
        )
    }
}

@Composable
private fun ColorChip(
    text: String,
    selected: Boolean = false,
    withLock: Boolean = false,
) {
    val colors = Seeker.colors
    val foreground = if (selected) colors.onAccentSoft else colors.textMuted
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) colors.accent else colors.surfaceHigh)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (withLock) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(12.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = foreground,
            maxLines = 1,
        )
    }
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
