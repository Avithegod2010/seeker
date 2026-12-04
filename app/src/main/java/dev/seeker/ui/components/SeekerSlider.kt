package dev.seeker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.seeker.ui.theme.Seeker
import kotlin.math.roundToInt

/**
 * Slider with a value readout on the right. Drag anywhere on the track, tap to
 * jump: one gesture loop handles both so there is no dead zone.
 */
@Composable
fun SeekerSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    snapToWholeNumbers: Boolean = true,
) {
    val colors = Seeker.colors
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - range.start) / span).coerceIn(0f, 1f)

    fun emit(x: Float, width: Float) {
        if (width <= 0f) return
        val raw = range.start + (x / width).coerceIn(0f, 1f) * span
        onValueChange(if (snapToWholeNumbers) raw.roundToInt().toFloat() else raw)
    }

    Box(modifier.fillMaxWidth()) {
        androidx.compose.foundation.layout.Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(6.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(range.start, range.endInclusive) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            emit(down.position.x, size.width.toFloat())
                            down.consume()
                            var event = awaitPointerEvent()
                            while (event.changes.any { it.pressed }) {
                                event.changes.forEach { change ->
                                    if (change.pressed) {
                                        emit(change.position.x, size.width.toFloat())
                                        change.consume()
                                    }
                                }
                                event = awaitPointerEvent()
                            }
                        }
                    },
            ) {
                val trackHeight = 6.dp.toPx()
                val thumbRadius = 9.dp.toPx()
                val centreY = size.height / 2f
                val startX = thumbRadius
                val endX = size.width - thumbRadius
                val usable = (endX - startX).coerceAtLeast(1f)
                val thumbX = startX + usable * fraction

                drawRoundRect(
                    color = colors.surfaceHigh,
                    topLeft = Offset(startX, centreY - trackHeight / 2f),
                    size = Size(usable, trackHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackHeight / 2f),
                )
                drawRoundRect(
                    color = colors.accent,
                    topLeft = Offset(startX, centreY - trackHeight / 2f),
                    size = Size((thumbX - startX).coerceAtLeast(0f), trackHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackHeight / 2f),
                )
                drawCircle(color = colors.accent, radius = thumbRadius, center = Offset(thumbX, centreY))
                drawCircle(
                    color = colors.bg,
                    radius = thumbRadius - 3.dp.toPx(),
                    center = Offset(thumbX, centreY),
                )
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
