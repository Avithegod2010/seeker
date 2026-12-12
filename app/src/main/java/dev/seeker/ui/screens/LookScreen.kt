package dev.seeker.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seeker.core.data.LookConfigStore
import dev.seeker.core.model.FanSlice
import dev.seeker.core.model.HubContent
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.PieMotion
import dev.seeker.core.model.PieTheme
import dev.seeker.core.model.PieTint
import dev.seeker.core.model.SoundStyle
import dev.seeker.core.model.applyTheme
import dev.seeker.core.model.glyph
import dev.seeker.core.model.label
import dev.seeker.core.model.mode
import dev.seeker.core.model.paletteFor
import dev.seeker.core.model.preset
import dev.seeker.core.model.resetTheme
import dev.seeker.core.model.subtitle
import dev.seeker.core.model.toStyle
import dev.seeker.overlay.FanView
import dev.seeker.overlay.SoundPlayer
import dev.seeker.ui.components.IconGlyph
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.components.SeekerSlider
import dev.seeker.ui.components.SectionLabel
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Motion
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Icons used by the theme thumbnail and the hero strip. */
private val PreviewSlices = listOf(
    FanSlice("Home", "home"),
    FanSlice("Recents", "filter_none"),
    FanSlice("Back", "arrow_back"),
    FanSlice("Notifications", "notifications"),
    FanSlice("Tools", "tune"),
)

@Composable
fun LookScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { LookConfigStore(context) }
    val look by store.config.collectAsStateWithLifecycle(initialValue = LookConfig())
    val soundPlayer = remember(context) { SoundPlayer(context) }
    val colors = Seeker.colors
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }

    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer.release() }
    }

    fun update(next: LookConfig) {
        scope.launch { store.save(next) }
    }

    fun isOpen(key: String): Boolean = expanded == key
    fun toggle(key: String) {
        expanded = if (expanded == key) null else key
    }

    // A style is silent while sound is off, so the switch above stays honest.
    fun previewSound(style: SoundStyle) {
        if (look.sound) soundPlayer.play(style)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        val screenHeight = LocalConfiguration.current.screenHeightDp.dp
        val previewHeight = (screenHeight * 0.30f).coerceIn(200.dp, 300.dp)

        if (wide) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1.2f)
                        .padding(horizontal = Dimens.gutter),
                ) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Look",
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.text,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Pick a theme, then fine-tune it",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                    Spacer(Modifier.height(22.dp))
                    LookPreview(look, modifier = Modifier.weight(1f))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Dimens.gutter),
                ) {
                    Spacer(Modifier.height(14.dp))
                    ThemeSection(look, ::update)
                    Spacer(Modifier.height(Dimens.l))
                    SectionLabel("Customize ${look.theme.label()}", accent = true)
                    CustomizeSection(look, ::update, ::isOpen, ::toggle)
                    Spacer(Modifier.height(Dimens.l))
                    SectionLabel("In every theme", accent = true)
                    GlobalSection(look, ::update, ::isOpen, ::toggle, ::previewSound)
                    Spacer(Modifier.height(20.dp))
                }
            }
        } else {
            ScreenScaffold(
                title = "Look",
                subtitle = "Pick a theme, then fine-tune it",
            ) {
                LookPreview(look, height = previewHeight)

                Spacer(Modifier.height(Dimens.xl))

                ThemeSection(look, ::update)

                Spacer(Modifier.height(Dimens.l))

                SectionLabel("Customize ${look.theme.label()}", accent = true)

                CustomizeSection(look, ::update, ::isOpen, ::toggle)

                SectionLabel("In every theme", accent = true)

                GlobalSection(look, ::update, ::isOpen, ::toggle, ::previewSound)
            }
        }
    }
}

@Composable
private fun ThemeSection(look: LookConfig, update: (LookConfig) -> Unit) {
    SectionLabel("Theme", accent = true)
    val cardWidth = if (LocalConfiguration.current.screenWidthDp > 600) 150.dp else 168.dp
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
        contentPadding = PaddingValues(end = Dimens.l),
    ) {
        items(PieTheme.entries, key = { it.name }) { theme ->
            ThemeCard(
                theme = theme,
                look = look,
                selected = look.theme == theme,
                modifier = Modifier.width(cardWidth),
                onClick = { update(look.applyTheme(theme)) },
            )
        }
    }
}

@Composable
private fun CustomizeSection(
    look: LookConfig,
    update: (LookConfig) -> Unit,
    isOpen: (String) -> Boolean,
    toggle: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.s)) {
        Stagger(0) {
            ControlCard {
                ControlRow(
                    icon = "palette",
                    title = "Color",
                    summary = "${look.tint.label()} · ${look.theme.mode()}",
                    expanded = isOpen("color"),
                    onToggle = { toggle("color") },
                ) {
                    ColorChooser(look, update)
                }
            }
        }

        Stagger(1) {
            ControlCard {
                ControlRow(
                    icon = "tune",
                    title = "Shape",
                    summary = "${look.holePercent}% hole · ${look.cornerDp} dp corners",
                    expanded = isOpen("shape"),
                    onToggle = { toggle("shape") },
                ) {
                    SeekerSlider(
                        title = "Center hole",
                        valueText = "${look.holePercent}%",
                        value = look.holePercent.toFloat(),
                        range = LookConfig.HOLE_RANGE.start.toFloat()..LookConfig.HOLE_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(holePercent = it.toInt())) },
                    )
                    SeekerSlider(
                        title = "Corner roundness",
                        valueText = "${look.cornerDp} dp",
                        value = look.cornerDp.toFloat(),
                        range = LookConfig.CORNER_RANGE.start.toFloat()..LookConfig.CORNER_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(cornerDp = it.toInt())) },
                    )
                    SeekerSlider(
                        title = "Slice gap",
                        valueText = "${look.sliceGapDp} dp",
                        value = look.sliceGapDp.toFloat(),
                        range = LookConfig.GAP_RANGE.start.toFloat()..LookConfig.GAP_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(sliceGapDp = it.toInt())) },
                    )
                    SeekerSlider(
                        title = "Outline width",
                        valueText = "${look.outlineDp} dp",
                        value = look.outlineDp.toFloat(),
                        range = LookConfig.OUTLINE_RANGE.start.toFloat()..LookConfig.OUTLINE_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(outlineDp = it.toInt())) },
                    )
                }
            }
        }

        Stagger(2) {
            ControlCard {
                ControlRow(
                    icon = "layers",
                    title = "Surface",
                    summary = "Shadow ${look.shadowPercent}% · ${if (look.bevel) "bevel" else "flat"} · dim ${look.dimPercent}%" +
                        (if (look.theme == PieTheme.GLASS) " · frost ${look.frostPercent}%" else ""),
                    expanded = isOpen("surface"),
                    onToggle = { toggle("surface") },
                ) {
                    SeekerSlider(
                        title = "Shadow strength",
                        valueText = "${look.shadowPercent}%",
                        value = look.shadowPercent.toFloat(),
                        range = LookConfig.SHADOW_RANGE.start.toFloat()..LookConfig.SHADOW_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(shadowPercent = it.toInt())) },
                    )
                    SeekerSlider(
                        title = "Shadow softness",
                        valueText = "${look.shadowSoftness}%",
                        value = look.shadowSoftness.toFloat(),
                        range = LookConfig.SOFTNESS_RANGE.start.toFloat()..LookConfig.SOFTNESS_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(shadowSoftness = it.toInt())) },
                    )
                    SeekerSlider(
                        title = "Depth",
                        valueText = "${look.depthPercent}%",
                        value = look.depthPercent.toFloat(),
                        range = LookConfig.DEPTH_RANGE.start.toFloat()..LookConfig.DEPTH_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(depthPercent = it.toInt())) },
                    )
                    MiniSwitchRow(
                        title = "Bevel",
                        subtitle = "A light edge across each slice",
                        checked = look.bevel,
                        onToggle = { update(look.copy(bevel = it)) },
                    )
                    // Glass surfaces are the only ones a frost value can change.
                    if (look.theme == PieTheme.GLASS) {
                        SeekerSlider(
                            title = "Frost",
                            valueText = "${look.frostPercent}%",
                            value = look.frostPercent.toFloat(),
                            range = LookConfig.FROST_RANGE.start.toFloat()..LookConfig.FROST_RANGE.endInclusive.toFloat(),
                            onValueChange = { update(look.copy(frostPercent = it.toInt())) },
                        )
                    }
                    SeekerSlider(
                        title = "Dim behind the pie",
                        valueText = "${look.dimPercent}%",
                        value = look.dimPercent.toFloat(),
                        range = LookConfig.DIM_RANGE.start.toFloat()..LookConfig.DIM_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(dimPercent = it.toInt())) },
                    )
                }
            }
        }

        Stagger(3) {
            ControlCard {
                ControlRow(
                    icon = "apps",
                    title = "Icons",
                    summary = "${look.iconDp} dp",
                    expanded = isOpen("icons"),
                    onToggle = { toggle("icons") },
                ) {
                    SeekerSlider(
                        title = "Icon size",
                        valueText = "${look.iconDp} dp",
                        value = look.iconDp.toFloat(),
                        range = LookConfig.ICON_RANGE.start.toFloat()..LookConfig.ICON_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(iconDp = it.toInt())) },
                    )
                }
            }
        }

        Stagger(4) {
            ControlCard {
                ControlRow(
                    icon = "graphic_eq",
                    title = "Motion",
                    summary = "${look.motionPreset.label()} · ${look.motionPercent}%",
                    expanded = isOpen("motion"),
                    onToggle = { toggle("motion") },
                ) {
                    MotionChoices(look, update)
                    Spacer(Modifier.height(Dimens.m))
                    SeekerSlider(
                        title = "Speed",
                        valueText = "${look.motionPercent}%",
                        value = look.motionPercent.toFloat(),
                        range = LookConfig.MOTION_RANGE.start.toFloat()..LookConfig.MOTION_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(motionPercent = it.toInt())) },
                    )
                }
            }
        }

        Stagger(5) {
            ControlCard {
                ResetRow(look) { update(look.resetTheme()) }
            }
        }
    }
}

@Composable
private fun MotionChoices(look: LookConfig, update: (LookConfig) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.s)) {
        PieMotion.entries.forEach { motion ->
            SelectRow(
                icon = motion.glyph(),
                title = motion.label(),
                subtitle = motion.subtitle(),
                selected = look.motionPreset == motion,
                onClick = { update(look.copy(motionPreset = motion)) },
            )
        }
    }
}

@Composable
private fun SoundChoices(
    look: LookConfig,
    update: (LookConfig) -> Unit,
    preview: (SoundStyle) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.s)) {
        SoundStyle.entries.forEach { style ->
            SelectRow(
                icon = style.glyph(),
                title = style.label(),
                subtitle = style.subtitle(),
                selected = look.soundStyle == style,
                onClick = {
                    update(look.copy(soundStyle = style))
                    preview(style)
                },
            )
        }
    }
}

/**
 * A full-width option: icon bubble, title, subtitle and a check when chosen.
 * Selected rows use the dark accent fill, never a bright surface.
 */
@Composable
private fun SelectRow(
    icon: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = Seeker.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 950f),
        label = "selectRowScale",
    )
    val fill by animateColorAsState(
        targetValue = if (selected) colors.accentDeep else colors.surfaceHigh,
        animationSpec = tween(Motion.quick),
        label = "selectRowFill",
    )
    val shape = RoundedCornerShape(Radii.control)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fill)
            .border(
                width = 1.dp,
                color = if (selected) colors.accent.copy(alpha = 0.55f) else colors.outline,
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = Dimens.m, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = if (selected) 0.24f else 0.11f)),
            contentAlignment = Alignment.Center,
        ) {
            IconGlyph(
                name = icon,
                size = 18.dp,
                tint = if (selected) colors.accentSoft else colors.accent,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) colors.text.copy(alpha = 0.78f) else colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                IconGlyph("check", size = 14.dp, tint = colors.surfaceAccent)
            }
        }
    }
}

@Composable
private fun ControlCard(content: @Composable ColumnScope.() -> Unit) {
    SeekerCard(padding = 0.dp, content = content)
}

@Composable
private fun GlobalSection(
    look: LookConfig,
    update: (LookConfig) -> Unit,
    isOpen: (String) -> Boolean,
    toggle: (String) -> Unit,
    previewSound: (SoundStyle) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.s)) {
        Stagger(0) {
            ControlCard {
                ControlRow(
                    icon = "fullscreen",
                    title = "Pie size",
                    summary = "${look.radiusDp} dp across",
                    expanded = isOpen("size"),
                    onToggle = { toggle("size") },
                ) {
                    SeekerSlider(
                        title = "Pie size",
                        valueText = "${look.radiusDp} dp",
                        value = look.radiusDp.toFloat(),
                        range = LookConfig.RADIUS_RANGE.start.toFloat()..LookConfig.RADIUS_RANGE.endInclusive.toFloat(),
                        onValueChange = { update(look.copy(radiusDp = it.toInt())) },
                    )
                }
            }
        }

        Stagger(1) {
            ControlCard {
                SwitchRow(
                    icon = "fullscreen",
                    title = "Fill the edge",
                    subtitle = "Slices spread along the whole edge, however many. The outer ring follows them.",
                    checked = look.fillEdge,
                    onToggle = { update(look.copy(fillEdge = it)) },
                )
            }
        }

        Stagger(2) {
            ControlCard {
                ControlRow(
                    icon = "schedule",
                    title = "Center of the pie",
                    summary = look.centre.label(),
                    expanded = isOpen("centre"),
                    onToggle = { toggle("centre") },
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.s),
                        verticalArrangement = Arrangement.spacedBy(Dimens.s),
                    ) {
                        HubContent.entries.forEach { content ->
                            ChoiceChip(
                                label = content.label(),
                                selected = look.centre == content,
                                onClick = { update(look.copy(centre = content)) },
                            )
                        }
                    }
                }
            }
        }

        Stagger(3) {
            ControlCard {
                ControlRow(
                    icon = "volume_up",
                    title = "Sound",
                    summary = if (look.sound) {
                        "On · ${look.soundStyle.label()}"
                    } else {
                        "Off"
                    },
                    expanded = isOpen("sound"),
                    onToggle = { toggle("sound") },
                ) {
                    MiniSwitchRow(
                        title = "Sound",
                        subtitle = "A soft cue as the fan opens, changes layer and fires.",
                        checked = look.sound,
                        onToggle = { update(look.copy(sound = it)) },
                    )
                    Spacer(Modifier.height(Dimens.s))
                    Text(
                        text = "Sound styles",
                        style = MaterialTheme.typography.labelLarge,
                        color = Seeker.colors.textMuted,
                    )
                    Spacer(Modifier.height(Dimens.xs))
                    SoundChoices(look, update, previewSound)
                    Spacer(Modifier.height(Dimens.s))
                    Text(
                        text = if (look.sound) {
                            "Tap a style to hear it."
                        } else {
                            "Turn Sound on to hear a style."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Seeker.colors.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun LookPreview(
    look: LookConfig,
    height: androidx.compose.ui.unit.Dp? = null,
    modifier: Modifier = Modifier,
) {
    val colors = Seeker.colors
    val density = LocalDensity.current
    val preset = look.theme.preset()
    val shape = RoundedCornerShape(Radii.hero)

    // Changing the theme or the motion style replays the entrance, so the choice
    // is visible here before it reaches the overlay.
    val animationKey = "${look.theme.name}:${look.motionPreset.name}"
    val lastKey = remember { mutableStateOf(animationKey) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .then(if (height != null) Modifier.height(height) else Modifier.fillMaxHeight())
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(preset.previewStart), Color(preset.previewEnd)),
                ),
            )
            .border(1.dp, colors.outline, shape),
    ) {
        val radiusPx = with(density) { minOf(maxWidth.toPx() * 0.52f, maxHeight.toPx() * 0.46f) }
        val style = look.toStyle(radiusPx, density.density)
        val insetPx = radiusPx * style.holeRatio * 0.97f + with(density) { 14.dp.toPx() }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                FanView(ctx, style, insetPx, centeredStage = true, clearWhenClosed = false).apply {
                    slices = PreviewSlices
                    labelText = "Home"
                    open = true
                    setHover(0)
                }
            },
            update = { view ->
                view.style = look.toStyle(radiusPx, density.density)
                view.slices = PreviewSlices
                view.open = true
                if (lastKey.value != animationKey) {
                    lastKey.value = animationKey
                    view.replay()
                }
            },
        )
    }
}

@Composable
private fun ThemeCard(
    theme: PieTheme,
    look: LookConfig,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = Seeker.colors
    val density = LocalDensity.current
    val preset = theme.preset()
    val shape = RoundedCornerShape(Radii.card)
    val cardLook = (if (selected) look else look.applyTheme(theme)).copy(
        theme = theme,
        centre = HubContent.CLOCK,
    )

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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
                .background(
                    Brush.linearGradient(
                        listOf(Color(preset.previewStart), Color(preset.previewEnd)),
                    ),
                ),
        ) {
            val radiusPx = with(density) { maxHeight.toPx() * 0.46f }
            val style = cardLook.toStyle(radiusPx, density.density)
                .copy(iconPx = 17f * density.density)
            val insetPx = radiusPx * style.holeRatio * 0.97f + with(density) { 8.dp.toPx() }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    FanView(
                        ctx,
                        style,
                        insetPx,
                        hubTextScale = 0.72f,
                        hubBias = 0.52f,
                        clearWhenClosed = false,
                    ).apply {
                        slices = PreviewSlices
                        labelText = "Home"
                        open = true
                        setHover(0)
                    }
                },
                update = { view ->
                    view.style = style
                    view.slices = PreviewSlices
                    view.open = true
                },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.m, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                val palette = paletteFor(theme, preset.defaultTint)
                listOf(palette.selected, palette.slice, palette.hub).forEach { color ->
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(color))
                            .border(1.dp, colors.outline, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlRow(
    icon: String,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val colors = Seeker.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.986f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 900f),
        label = "controlRowScale",
    )

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    onClick = onToggle,
                )
                .padding(horizontal = Dimens.l, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.m),
        ) {
            RowIcon(icon)
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconGlyph(
                name = if (expanded) "expand_less" else "expand_more",
                size = 19.dp,
                tint = colors.textMuted,
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(animationSpec = tween(Motion.standard)),
            exit = shrinkVertically() + fadeOut(animationSpec = tween(Motion.quick)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 72.dp, end = Dimens.l, bottom = Dimens.m),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SwitchRow(
    icon: String,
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
            .padding(horizontal = Dimens.l, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        RowIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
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

@Composable
private fun MiniSwitchRow(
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
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.text)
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

@Composable
private fun ResetRow(look: LookConfig, onReset: () -> Unit) {
    val colors = Seeker.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.986f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 900f),
        label = "resetRowScale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onReset,
            )
            .padding(horizontal = Dimens.l, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        RowIcon("refresh")
        Column(Modifier.weight(1f)) {
            Text(
                text = "Reset ${look.theme.label()}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Undo every change to this theme",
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
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Text("Reset", style = MaterialTheme.typography.labelLarge, color = colors.text)
        }
    }
}

/** The big accent bubble every group header carries. */
@Composable
private fun RowIcon(name: String) {
    val colors = Seeker.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.accent.copy(alpha = 0.13f))
            .border(1.dp, colors.accent.copy(alpha = 0.18f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        IconGlyph(name, size = 21.dp, tint = colors.accent)
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp),
        thickness = 1.dp,
        color = Seeker.colors.outline,
    )
}

/**
 * Fades and lifts a card into place, one after another. Runs once per visit, so
 * the screen arrives rather than appearing.
 */
@Composable
private fun Stagger(index: Int, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(40L + index * 45L)
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(260),
        label = "staggerAlpha",
    )
    val rise by animateDpAsState(
        targetValue = if (visible) 0.dp else 16.dp,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "staggerRise",
    )
    Box(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha
            translationY = rise.toPx()
        },
    ) {
        content()
    }
}

@Composable
private fun ColorChooser(look: LookConfig, update: (LookConfig) -> Unit) {
    val colors = Seeker.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.s),
        verticalArrangement = Arrangement.spacedBy(Dimens.s),
    ) {
        PieTint.entries.forEach { tint ->
            val palette = paletteFor(look.theme, tint, look.customAccent)
            val selected = look.tint == tint
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) colors.accentDeep else colors.surfaceHigh)
                    .then(
                        if (selected) Modifier.border(1.dp, colors.accent, CircleShape) else Modifier,
                    )
                    .clickable {
                        update(
                            if (tint == PieTint.CUSTOM && look.customAccent == null) {
                                look.copy(
                                    tint = tint,
                                    customAccent = paletteFor(look.theme, look.tint, look.customAccent).selected,
                                )
                            } else {
                                look.copy(tint = tint)
                            },
                        )
                    }
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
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
    }

    if (look.tint != PieTint.CUSTOM) return
    val accent = look.customAccent ?: return
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(accent, it) }

    Spacer(Modifier.height(Dimens.m))

    SeekerSlider(
        title = "Hue",
        valueText = "${hsv[0].roundToInt()}°",
        value = hsv[0],
        range = 0f..360f,
        onValueChange = { hue ->
            update(
                look.copy(
                    customAccent = android.graphics.Color.HSVToColor(
                        floatArrayOf(hue, hsv[1].coerceAtLeast(0.18f), hsv[2]),
                    ),
                ),
            )
        },
    )
    SeekerSlider(
        title = "Vividness",
        valueText = "${(hsv[1] * 100).roundToInt()}%",
        value = hsv[1] * 100f,
        range = 0f..100f,
        onValueChange = { vivid ->
            update(
                look.copy(
                    customAccent = android.graphics.Color.HSVToColor(
                        floatArrayOf(hsv[0], (vivid / 100f).coerceAtLeast(0.05f), hsv[2]),
                    ),
                ),
            )
        },
    )

    Spacer(Modifier.height(Dimens.s))

    var hexText by rememberSaveable(accent) { mutableStateOf(hexOf(accent)) }
    androidx.compose.foundation.text.BasicTextField(
        value = hexText,
        onValueChange = { typed ->
            hexText = typed
            val parsed = typed.removePrefix("#").toIntOrNull(16)
            if (typed.removePrefix("#").length == 6 && parsed != null) {
                update(look.copy(customAccent = (0xFF000000.toInt() or parsed)))
            }
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.text),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radii.chip))
            .background(colors.surfaceHigh)
            .padding(horizontal = Dimens.m, vertical = 10.dp),
    )
    Text(
        text = "Hex colour, #RRGGBB",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
    )
}

private fun hexOf(color: Int): String =
    "#" + String.format(java.util.Locale.US, "%06X", color and 0xFFFFFF)

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = Seeker.colors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) colors.accentDeep else colors.surfaceHigh)
            .then(if (selected) Modifier.border(1.dp, colors.accent, CircleShape) else Modifier)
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
