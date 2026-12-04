package dev.seeker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.seeker.core.action.Action
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.toStyle
import dev.seeker.overlay.FanView
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker

/**
 * The real renderer inside a card. Used by Home, Slices and Look, so every
 * preview in the app is the overlay's own [FanView] rather than a lookalike.
 */
@Composable
fun PieStage(
    actions: List<Action>,
    look: LookConfig,
    modifier: Modifier = Modifier,
    height: Dp = 240.dp,
    insetFraction: Float = 0.46f,
    hoverIndex: Int? = null,
    radiusFraction: Float = 0.52f,
    surface: Color = Color(0xFF08070C),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val colors = Seeker.colors
    val density = LocalDensity.current
    val shape = RoundedCornerShape(Radii.hero)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(surface)
            .border(1.dp, colors.outline, shape),
    ) {
        val radiusPx = with(density) {
            minOf(maxWidth.toPx() * radiusFraction, maxHeight.toPx() * 0.46f)
        }
        val style = look.toStyle(radiusPx, density.density)
        // Keep the whole hub inside the card: inset by its own radius, not a guess.
        val insetPx = radiusPx * style.holeRatio * 0.97f + with(density) { 10.dp.toPx() }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                FanView(ctx, style, insetPx).apply {
                    this.slices = actions
                    open = true
                    if (hoverIndex != null) setHover(hoverIndex)
                }
            },
            update = { view ->
                view.slices = actions
                view.style = look.toStyle(radiusPx, density.density)
                view.open = true
                if (hoverIndex != null) view.setHover(hoverIndex)
            },
        )

        content()
    }
}
