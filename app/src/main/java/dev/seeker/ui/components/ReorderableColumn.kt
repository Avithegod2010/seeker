package dev.seeker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import dev.seeker.ui.theme.Seeker

/**
 * Long-press drag reordering, used by both the pie list and a ring's child
 * list so the gesture is identical in both places.
 */
@Composable
fun <T> ReorderableColumn(
    items: List<T>,
    rowHeight: Dp,
    modifier: Modifier = Modifier,
    onReorder: (List<T>) -> Unit,
    onDraggingChanged: (Int) -> Unit = {},
    row: @Composable (index: Int, item: T, dragging: Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val rowHeightPx = with(density) { rowHeight.toPx() }

    var local by remember { mutableStateOf(items) }
    var dragging by remember { mutableIntStateOf(-1) }
    var offset by remember { mutableFloatStateOf(0f) }

    // Follow the store, except while a drag is in flight so the row cannot jump.
    LaunchedEffect(items) {
        if (dragging < 0) local = items
    }

    Column(modifier) {
        local.forEachIndexed { index, item ->
            val isDragging = index == dragging
            // The gesture handler outlives list changes, so read the live index.
            val liveIndex by rememberUpdatedState(index)

            Column(
                modifier = Modifier
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer { translationY = if (isDragging) offset else 0f }
                    .background(if (isDragging) Seeker.colors.surfaceHigh else Color.Transparent)
                    .pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                dragging = liveIndex
                                offset = 0f
                                onDraggingChanged(liveIndex)
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                offset += amount.y

                                val from = dragging
                                if (from < 0) return@detectDragGesturesAfterLongPress

                                if (offset > rowHeightPx / 2f && from < local.lastIndex) {
                                    local = local.toMutableList().apply { add(from + 1, removeAt(from)) }
                                    dragging = from + 1
                                    offset -= rowHeightPx
                                    onDraggingChanged(dragging)
                                } else if (offset < -rowHeightPx / 2f && from > 0) {
                                    local = local.toMutableList().apply { add(from - 1, removeAt(from)) }
                                    dragging = from - 1
                                    offset += rowHeightPx
                                    onDraggingChanged(dragging)
                                }
                            },
                            onDragEnd = {
                                dragging = -1
                                offset = 0f
                                onDraggingChanged(-1)
                                onReorder(local)
                            },
                            onDragCancel = {
                                dragging = -1
                                offset = 0f
                                onDraggingChanged(-1)
                                onReorder(local)
                            },
                        )
                    },
            ) {
                row(index, item, isDragging)
            }
        }
    }
}
