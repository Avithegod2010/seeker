package dev.seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.seeker.ui.components.PiePreview
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.components.SectionLabel
import dev.seeker.ui.components.SettingRow
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker

@Composable
fun LookScreen() {
    val colors = Seeker.colors

    ScreenScaffold(
        title = "Look",
        subtitle = "Pick a theme, then fine-tune it",
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(Radii.hero))
                .background(Color(0xFF08070C))
                .border(1.dp, colors.outline, RoundedCornerShape(Radii.hero)),
        ) {
            PiePreview(sliceCount = 5, modifier = Modifier.fillMaxSize())

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = Dimens.m)
                    .clip(RoundedCornerShape(50))
                    .background(colors.accentSoft)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "Home",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onAccentSoft,
                )
            }
        }

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("Theme")

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.xs),
            horizontalArrangement = Arrangement.spacedBy(Dimens.m),
        ) {
            ThemeCard(title = "Expressive", selected = true, modifier = Modifier.weight(1f))
            ThemeCard(title = "Glass", selected = false, modifier = Modifier.weight(1f))
        }

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("Customize Expressive")

        SeekerCard(padding = 0.dp) {
            SettingRow(
                icon = Icons.Filled.Palette,
                title = "Color",
                subtitle = "Lilac · Dark",
                trailing = { Chevron() },
            )
            HorizontalDivider(color = colors.outline)
            SettingRow(
                icon = Icons.Filled.AutoAwesome,
                title = "Shape",
                subtitle = "41% hole · 20 dp corners",
                trailing = { Chevron() },
            )
            HorizontalDivider(color = colors.outline)
            SettingRow(
                icon = Icons.Filled.Tune,
                title = "Surface",
                subtitle = "Shadow 69% · bevel · dim 35%",
                trailing = { Chevron() },
            )
            HorizontalDivider(color = colors.outline)
            SettingRow(
                icon = Icons.Filled.Gesture,
                title = "Icons",
                subtitle = "30 dp",
                trailing = { Chevron() },
            )
            HorizontalDivider(color = colors.outline)
            SettingRow(
                icon = Icons.Filled.Refresh,
                title = "Motion",
                subtitle = "100% · Fan",
                trailing = { Chevron() },
            )
            HorizontalDivider(color = colors.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.l, vertical = Dimens.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Reset Expressive",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.text,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Undo every change to this theme",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                Spacer(Modifier.width(Dimens.m))
                OutlinedButton(
                    onClick = {},
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.text),
                ) {
                    Text(text = "Reset", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("In every theme")

        SeekerCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pie size",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "169 dp",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }
            Box(Modifier.padding(horizontal = Dimens.l)) {
                FakeSlider(0.62f)
            }

            HorizontalDivider(color = colors.outline)

            SettingRow(
                icon = Icons.Filled.Tune,
                title = "Fill the edge",
                subtitle = "Slices spread along the whole edge, however many. The outer ring follows them.",
                trailing = { StaticSwitch(checked = true) },
            )
            HorizontalDivider(color = colors.outline)
            SettingRow(
                icon = Icons.Filled.RadioButtonChecked,
                title = "Center of the pie",
                subtitle = "Clock",
                trailing = { Chevron() },
            )
            HorizontalDivider(color = colors.outline)
            SettingRow(
                icon = Icons.Filled.VolumeUp,
                title = "Sound",
                subtitle = "Off",
                trailing = { Chevron() },
            )
        }
    }
}

@Composable
private fun ThemeCard(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = Seeker.colors
    val shape = RoundedCornerShape(Radii.card)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surface, shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) colors.accent else colors.outline,
                shape = shape,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .background(Color(0xFF08070C)),
        ) {
            PiePreview(sliceCount = 4, modifier = Modifier.fillMaxSize())
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Dimens.s)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = colors.onAccentSoft,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.text,
            modifier = Modifier.padding(Dimens.m),
        )
    }
}

/** Static, non-interactive slider used by the placeholder screens. */
@Composable
internal fun FakeSlider(fraction: Float) {
    val colors = Seeker.colors
    val amount = fraction.coerceIn(0f, 1f)
    val trackShape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(6.dp)
                .clip(trackShape)
                .background(colors.surfaceHigh),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(amount)
                .height(6.dp)
                .clip(trackShape)
                .background(colors.accent),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(amount),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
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
