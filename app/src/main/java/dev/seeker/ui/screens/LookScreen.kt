package dev.seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seeker.core.data.LookConfigStore
import dev.seeker.core.model.HubContent
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.PieTheme
import dev.seeker.core.model.PieTint
import dev.seeker.core.model.paletteFor
import dev.seeker.core.model.toStyle
import dev.seeker.overlay.FanView
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.components.SeekerSlider
import dev.seeker.ui.components.SectionLabel
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookScreen() {    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { LookConfigStore(context) }
    val look by store.config.collectAsStateWithLifecycle(initialValue = LookConfig())
    val colors = Seeker.colors

    fun update(next: LookConfig) {
        scope.launch { store.save(next) }
    }

    ScreenScaffold(
        title = "Look",
        subtitle = "Pick a theme, then fine-tune it",
    ) {
        val screenHeight = LocalConfiguration.current.screenHeightDp.dp
        PreviewStage(look, (screenHeight * 0.26f).coerceIn(140.dp, 240.dp))

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("Theme")

        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.m)) {
            ThemeCard(
                title = "Expressive",
                look = look.copy(theme = PieTheme.EXPRESSIVE),
                selected = look.theme == PieTheme.EXPRESSIVE,
                modifier = Modifier.weight(1f),
                onClick = { update(look.copy(theme = PieTheme.EXPRESSIVE)) },
            )
            ThemeCard(
                title = "Glass",
                look = look.copy(theme = PieTheme.GLASS),
                selected = look.theme == PieTheme.GLASS,
                modifier = Modifier.weight(1f),
                onClick = { update(look.copy(theme = PieTheme.GLASS)) },
            )
        }

        SectionLabel("Customize ${look.theme.label()}")

        SeekerCard {
            Text("Color", style = MaterialTheme.typography.titleMedium, color = colors.text)
            Spacer(Modifier.height(Dimens.s))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.s),
                verticalArrangement = Arrangement.spacedBy(Dimens.s),
            ) {
                PieTint.entries.forEach { tint ->
                    TintChip(
                        tint = tint,
                        selected = look.tint == tint,
                        onClick = { update(look.copy(tint = tint)) },
                    )
                }
            }

            Spacer(Modifier.height(Dimens.l))

            SeekerSlider(
                title = "Shape",
                valueText = "${look.holePercent}% hole · ${look.cornerDp} dp",
                value = look.holePercent.toFloat(),
                range = LookConfig.HOLE_RANGE.start.toFloat()..LookConfig.HOLE_RANGE.endInclusive.toFloat(),
                onValueChange = { update(look.copy(holePercent = it.toInt())) },
            )

            SeekerSlider(
                title = "Corners",
                valueText = "${look.cornerDp} dp",
                value = look.cornerDp.toFloat(),
                range = LookConfig.CORNER_RANGE.start.toFloat()..LookConfig.CORNER_RANGE.endInclusive.toFloat(),
                onValueChange = { update(look.copy(cornerDp = it.toInt())) },
            )

            SeekerSlider(
                title = "Icons",
                valueText = "${look.iconDp} dp",
                value = look.iconDp.toFloat(),
                range = LookConfig.ICON_RANGE.start.toFloat()..LookConfig.ICON_RANGE.endInclusive.toFloat(),
                onValueChange = { update(look.copy(iconDp = it.toInt())) },
            )

            SeekerSlider(
                title = "Motion",
                valueText = "${look.motionPercent}%",
                value = look.motionPercent.toFloat(),
                range = LookConfig.MOTION_RANGE.start.toFloat()..LookConfig.MOTION_RANGE.endInclusive.toFloat(),
                onValueChange = { update(look.copy(motionPercent = it.toInt())) },
            )

            Spacer(Modifier.height(Dimens.s))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radii.chip))
                    .clickable { update(look.copy(tint = PieTint.LILAC, holePercent = 41, cornerDp = 20, iconDp = 30, motionPercent = 100)) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Reset ${look.theme.label()}", style = MaterialTheme.typography.titleMedium, color = colors.text)
                    Text(
                        "Undo every change to this theme",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceHigh)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text("Reset", style = MaterialTheme.typography.labelLarge, color = colors.text)
                }
            }
        }

        SectionLabel("In every theme")

        SeekerCard {
            SeekerSlider(
                title = "Pie size",
                valueText = "${look.radiusDp} dp",
                value = look.radiusDp.toFloat(),
                range = LookConfig.RADIUS_RANGE.start.toFloat()..LookConfig.RADIUS_RANGE.endInclusive.toFloat(),
                onValueChange = { update(look.copy(radiusDp = it.toInt())) },
            )

            ToggleRow(
                title = "Fill the edge",
                subtitle = "Slices spread along the whole edge, however many.",
                checked = look.fillEdge,
                onToggle = { update(look.copy(fillEdge = it)) },
            )

            Spacer(Modifier.height(Dimens.s))

            Text("Center of the pie", style = MaterialTheme.typography.titleMedium, color = colors.text)
            Spacer(Modifier.height(Dimens.s))
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.s)) {
                HubContent.entries.forEach { content ->
                    ChoiceChip(
                        label = content.label(),
                        selected = look.centre == content,
                        onClick = { update(look.copy(centre = content)) },
                    )
                }
            }

            Spacer(Modifier.height(Dimens.m))

            ToggleRow(
                title = "Sound",
                subtitle = "A click when a slice fires.",
                checked = look.sound,
                onToggle = { update(look.copy(sound = it)) },
            )
        }
    }
}

@Composable
private fun PreviewStage(look: LookConfig, height: androidx.compose.ui.unit.Dp) {
    val colors = Seeker.colors
    val density = LocalDensity.current
    val shape = RoundedCornerShape(Radii.hero)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(Color(0xFF08070C))
            .border(1.dp, colors.outline, shape),
    ) {
        val radiusPx = with(density) { minOf(maxWidth.toPx() * 0.52f, maxHeight.toPx() * 0.46f) }
        val style = look.toStyle(radiusPx, density.density)
        val insetPx = radiusPx * style.holeRatio * 0.97f + with(density) { 10.dp.toPx() }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx -> FanView(ctx, style, insetPx).apply { open = true; setHover(1) } },
            update = { view ->
                view.style = look.toStyle(radiusPx, density.density)
                view.open = true
            },
        )
    }
}

@Composable
private fun ThemeCard(
    title: String,
    look: LookConfig,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = Seeker.colors
    val density = LocalDensity.current
    val shape = RoundedCornerShape(Radii.card)

    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) colors.accent else colors.outline,
                shape = shape,
            )
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF17131F), Color(0xFF2A2138)),
                    ),
                ),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    FanView(ctx, look.toStyle(62.dp.value * density.density, density.density), 6f * density.density)
                        .apply {
                            open = true
                            setHover(2)
                        }
                },
                update = { view ->
                    view.style = look.toStyle(62.dp.value * density.density, density.density)
                },
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(Dimens.m),
        )
    }
}

@Composable
private fun TintChip(tint: PieTint, selected: Boolean, onClick: () -> Unit) {    val colors = Seeker.colors
    val palette = paletteFor(tint)
    val shape = CircleShape

    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) colors.accentDeep else colors.surfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(13.dp)
                .clip(CircleShape)
                .background(Color(palette.selected)),
        )
        Text(
            text = tint.label(),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.text else colors.textMuted,
        )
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
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        }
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

private fun PieTheme.label(): String = when (this) {
    PieTheme.EXPRESSIVE -> "Expressive"
    PieTheme.GLASS -> "Glass"
}

private fun PieTint.label(): String = when (this) {
    PieTint.LILAC -> "Lilac"
    PieTint.MONO -> "Mono"
    PieTint.OCEAN -> "Ocean"
    PieTint.SUNSET -> "Sunset"
}

private fun HubContent.label(): String = when (this) {
    HubContent.CLOCK -> "Clock"
    HubContent.DATE -> "Date"
    HubContent.NONE -> "Nothing"
}
