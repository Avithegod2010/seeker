@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package dev.seeker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker

/** Standard scrollable screen frame: big title, quiet subtitle, then content. */
@Composable
fun ScreenScaffold(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Seeker.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.gutter),
    ) {
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.displayLarge,
            color = colors.text,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
        )
        Spacer(Modifier.height(22.dp))
        content()
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun SeekerCard(
    modifier: Modifier = Modifier,
    color: Color = Seeker.colors.surface,
    shape: Shape = RoundedCornerShape(Radii.card),
    padding: Dp = Dimens.cardPadding,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color, shape)
            .border(1.dp, Seeker.colors.outline, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (accent) Seeker.colors.accent else Seeker.colors.textMuted,
        modifier = modifier.padding(vertical = Dimens.s, horizontal = Dimens.xs),
    )
}

@Composable
fun IconBubble(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tint: Color = Seeker.colors.accent,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(tint.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = Seeker.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.rowMinHeight)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Dimens.l, vertical = Dimens.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        IconBubble(icon)
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

/**
 * Placeholder pie used until the real renderer lands in part 3.
 * Drawn inset from the right edge so the whole fan reads at small sizes.
 */
@Composable
fun PiePreview(
    sliceCount: Int,
    modifier: Modifier = Modifier,
) {
    val colors = Seeker.colors
    Canvas(modifier) {
        val radius = size.height * 0.44f
        val hub = radius * 0.34f
        val cx = size.width - hub - 8.dp.toPx()
        val cy = size.height * 0.5f
        val inner = radius * 0.44f

        val outerRect = Rect(cx - radius, cy - radius, cx + radius, cy + radius)
        val innerRect = Rect(cx - inner, cy - inner, cx + inner, cy + inner)

        val count = sliceCount.coerceIn(1, 7)
        val start = 62f
        val total = 236f
        val sweep = total / count
        val gap = 3.4f

        for (i in 0 until count) {
            val from = start + i * sweep + gap / 2f
            val to = start + (i + 1) * sweep - gap / 2f
            val path = Path().apply {
                arcTo(outerRect, from, to - from, false)
                arcTo(innerRect, to, -(to - from), false)
                close()
            }
            drawPath(
                path = path,
                color = if (i == count / 2) colors.accent else colors.surfaceAccent,
            )
        }

        // Hub
        drawCircle(color = Color(0xFF11101A), radius = hub, center = Offset(cx, cy))
        drawCircle(
            color = colors.accent.copy(alpha = 0.30f),
            radius = hub,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx()),
        )
        drawCircle(
            color = colors.text.copy(alpha = 0.30f),
            radius = 2.5.dp.toPx(),
            center = Offset(cx, cy),
        )
    }
}
