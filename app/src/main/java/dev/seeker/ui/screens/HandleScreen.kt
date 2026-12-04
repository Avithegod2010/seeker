package dev.seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seeker.core.data.HandleConfigStore
import dev.seeker.core.model.HandleColor
import dev.seeker.core.model.HandleConfig
import dev.seeker.core.model.HandleShape
import dev.seeker.core.model.HandleSide
import dev.seeker.overlay.HandlePainter
import dev.seeker.ui.components.IconBubble
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.components.SeekerSlider
import dev.seeker.ui.components.SectionLabel
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker
import kotlinx.coroutines.launch

@Composable
fun HandleScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { HandleConfigStore(context) }
    val config by store.config.collectAsStateWithLifecycle(initialValue = HandleConfig())
    val colors = Seeker.colors

    fun update(next: HandleConfig) {
        scope.launch { store.save(next) }
    }

    ScreenScaffold(
        title = "Handle",
        subtitle = "Changes show up on this phone's edge right away",
    ) {
        SectionLabel("Where to swipe from")

        SeekerCard(padding = 0.dp) {
            SideRow(
                title = "Left edge",
                subtitle = "Swipe in from the left side",
                selected = config.side == HandleSide.LEFT,
                onClick = { update(config.copy(side = HandleSide.LEFT)) },
            )
            HorizontalDivider(color = colors.outline, modifier = Modifier.padding(start = 66.dp))
            SideRow(
                title = "Right edge",
                subtitle = "Swipes in from the right side",
                selected = config.side == HandleSide.RIGHT,
                onClick = { update(config.copy(side = HandleSide.RIGHT)) },
            )
        }

        SectionLabel("Size and position")

        SeekerCard {
            Column {
                Text(
                    text = if (config.side == HandleSide.LEFT) "Left handle" else "Right handle",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${config.lengthDp} dp long · ${config.thicknessDp} dp thick",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }

            Spacer(Modifier.height(Dimens.l))

            SeekerSlider(
                title = "Length",
                valueText = "${config.lengthDp} dp",
                value = config.lengthDp.toFloat(),
                range = HandleConfig.LENGTH_RANGE.start.toFloat()..HandleConfig.LENGTH_RANGE.endInclusive.toFloat(),
                onValueChange = { update(config.copy(lengthDp = it.toInt())) },
            )
            SeekerSlider(
                title = "Thickness",
                valueText = "${config.thicknessDp} dp",
                value = config.thicknessDp.toFloat(),
                range = HandleConfig.THICKNESS_RANGE.start.toFloat()..HandleConfig.THICKNESS_RANGE.endInclusive.toFloat(),
                onValueChange = { update(config.copy(thicknessDp = it.toInt())) },
            )
            SeekerSlider(
                title = "Height on screen",
                valueText = "${config.heightPercent}%",
                value = config.heightPercent.toFloat(),
                range = HandleConfig.HEIGHT_RANGE.start.toFloat()..HandleConfig.HEIGHT_RANGE.endInclusive.toFloat(),
                onValueChange = { update(config.copy(heightPercent = it.toInt())) },
            )
        }

        SectionLabel("Look")

        SeekerCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Shape",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Dimens.s))
                Text(
                    text = config.shape.label(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(Dimens.m))

            ShapeGrid(selected = config.shape, side = config.side) { shape ->
                update(config.copy(shape = shape))
            }

            Spacer(Modifier.height(Dimens.l))

            Text("Color", style = MaterialTheme.typography.titleMedium, color = colors.text)
            Spacer(Modifier.height(Dimens.s))
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.s)) {
                HandleColor.entries.forEach { option ->
                    ColorChip(
                        option = option,
                        selected = config.color == option,
                        onClick = { update(config.copy(color = option)) },
                    )
                }
            }

            Spacer(Modifier.height(Dimens.l))

            SeekerSlider(
                title = "Visibility",
                valueText = "${config.visibilityPercent}%",
                value = config.visibilityPercent.toFloat(),
                range = HandleConfig.VISIBILITY_RANGE.start.toFloat()..HandleConfig.VISIBILITY_RANGE.endInclusive.toFloat(),
                onValueChange = { update(config.copy(visibilityPercent = it.toInt())) },
            )
        }

        Spacer(Modifier.height(Dimens.l))

        Text(
            text = "The pill is the touch target; the visible part can be as faint as you like.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted.copy(alpha = 0.75f),
            modifier = Modifier.padding(horizontal = Dimens.xs),
        )
    }
}

@Composable
private fun SideRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.l, vertical = Dimens.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        IconBubble(icon = Icons.Filled.Gesture, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        }
        Switch(
            checked = selected,
            onCheckedChange = { onClick() },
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

@Composable
private fun ShapeGrid(
    selected: HandleShape,
    side: HandleSide,
    onSelect: (HandleShape) -> Unit,
) {
    val colors = Seeker.colors
    val density = LocalDensity.current.density

    Column(verticalArrangement = Arrangement.spacedBy(Dimens.s)) {
        HandleShape.entries.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.s)) {
                row.forEach { shape ->
                    val isSelected = shape == selected
                    val shapeShape = RoundedCornerShape(Radii.chip)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 86.dp)
                            .clip(shapeShape)
                            .background(colors.surfaceHigh)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) colors.accent else colors.outline,
                                shape = shapeShape,
                            )
                            .clickable { onSelect(shape) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        androidx.compose.foundation.Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            val preview = HandleConfig(
                                side = side,
                                lengthDp = 46,
                                thicknessDp = 5,
                                shape = shape,
                                color = HandleColor.ACCENT,
                                visibilityPercent = 100,
                            )
                            HandlePainter.draw(
                                canvas = drawContext.canvas.nativeCanvas,
                                viewWidth = size.width.toInt(),
                                viewHeight = size.height.toInt(),
                                config = preview,
                                density = density,
                            )
                        }
                        Text(
                            text = shape.label(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) colors.text else colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorChip(
    option: HandleColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = Seeker.colors
    val shape = CircleShape
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) colors.accentDeep else colors.surfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(Color(HandlePainter.colorOf(option))),
        )
        Text(
            text = option.label(),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.text else colors.textMuted,
        )
    }
}

private fun HandleShape.label(): String = when (this) {
    HandleShape.PILL -> "Pill"
    HandleShape.THREE -> "Three"
    HandleShape.BEADS -> "Beads"
    HandleShape.GLOW -> "Glow"
    HandleShape.DROP -> "Drop"
    HandleShape.MOON -> "Moon"
    HandleShape.TAB -> "Tab"
    HandleShape.AURORA -> "Aurora"
}

private fun HandleColor.label(): String = when (this) {
    HandleColor.ACCENT -> "Accent"
    HandleColor.CONTRAST -> "Contrast"
    HandleColor.MUTED -> "Muted"
}
