package dev.seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seeker.core.action.Action
import dev.seeker.core.action.ActionRegistry
import dev.seeker.core.data.LookConfigStore
import dev.seeker.core.data.PieConfigStore
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.toStyle
import dev.seeker.overlay.FanView
import dev.seeker.ui.components.IconGlyph
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.sheets.SlicePickerSheet
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker
import kotlinx.coroutines.launch

private val RowHeight = 74.dp

@Composable
fun SlicesScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { PieConfigStore(context) }
    val lookStore = remember(context) { LookConfigStore(context) }
    val look by lookStore.config.collectAsStateWithLifecycle(initialValue = LookConfig())
    val storedIds by store.sliceIds.collectAsStateWithLifecycle(initialValue = PieConfigStore.DEFAULT)

    var localIds by remember { mutableStateOf(storedIds) }
    var draggingIndex by remember { mutableIntStateOf(-1) }

    // Follow the store, except while a drag is in flight so the row cannot jump.
    LaunchedEffect(storedIds) {
        if (draggingIndex < 0) localIds = storedIds
    }

    val actions = remember(localIds) { localIds.mapNotNull { ActionRegistry.find(it) } }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val colors = Seeker.colors

    ScreenScaffold(
        title = "Slices",
        subtitle = "Up to 7, top to bottom",
    ) {
        val screenHeight = LocalConfiguration.current.screenHeightDp.dp
        val stageHeight = (screenHeight * 0.26f).coerceIn(150.dp, 250.dp)
        PieStage(actions = actions, look = look, height = stageHeight)

        Spacer(Modifier.height(Dimens.xl))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "In the pie, top to bottom",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(Dimens.s))
            Text(
                text = "${actions.size} of ${PieConfigStore.MAX_SLICES}",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
                maxLines = 1,
            )
        }

        Spacer(Modifier.height(Dimens.s))

        if (actions.isEmpty()) {
            SeekerCard {
                Text(
                    text = "No slices yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Add one and it shows up on the next swipe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }
        } else {
            SeekerCard(padding = 0.dp) {
                ReorderableSliceList(
                    ids = localIds,
                    onDraggingChanged = { draggingIndex = it },
                    onReorder = { next ->
                        localIds = next
                        scope.launch { store.setSlices(next) }
                    },
                )
            }
        }

        Spacer(Modifier.height(Dimens.m))

        AddSliceRow { pickerOpen = true }

        Spacer(Modifier.height(Dimens.xs))

        Text(
            text = "Hold a row to move it.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = Dimens.xs),
        )
    }

    if (pickerOpen) {
        SlicePickerSheet(
            slices = localIds,
            onChange = { next -> scope.launch { store.setSlices(next) } },
            onDismiss = { pickerOpen = false },
        )
    }
}

/**
 * The real renderer, inset slightly so the hub is not clipped by the card.
 */
@Composable
private fun PieStage(actions: List<Action>, look: LookConfig, height: androidx.compose.ui.unit.Dp = 268.dp) {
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
            factory = { ctx ->
                FanView(ctx, style, insetPx).apply {
                    open = true
                    setHover(actions.size / 2)
                }
            },
            update = { view ->
                view.slices = actions
                view.style = look.toStyle(radiusPx, density.density)
                view.open = true
            },
        )
    }
}

@Composable
private fun ReorderableSliceList(
    ids: List<String>,
    onDraggingChanged: (Int) -> Unit,
    onReorder: (List<String>) -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val rowHeightPx = with(density) { RowHeight.toPx() }

    var local by remember { mutableStateOf(ids) }
    var dragging by remember { mutableIntStateOf(-1) }
    var offset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(ids) {
        if (dragging < 0) local = ids
    }

    Column {
        local.forEachIndexed { index, id ->
            val action = ActionRegistry.find(id) ?: return@forEachIndexed
            val isDragging = index == dragging

            Column(
                modifier = Modifier
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer { translationY = if (isDragging) offset else 0f }
                    .background(
                        if (isDragging) Seeker.colors.surfaceHigh else Color.Transparent,
                    )
                    .pointerInput(local) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                dragging = index
                                offset = 0f
                                onDraggingChanged(index)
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
                SliceRow(action = action, dragging = isDragging)
                if (index != local.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 68.dp),
                        thickness = 1.dp,
                        color = Seeker.colors.outline,
                    )
                }
            }
        }
    }
}

@Composable
private fun SliceRow(action: Action, dragging: Boolean) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .padding(horizontal = Dimens.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(Radii.chip))
                .background(colors.accent.copy(alpha = if (dragging) 0.24f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            IconGlyph(action.icon, size = 20.dp, tint = colors.accent)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = action.label,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = action.hint,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Filled.DragHandle,
            contentDescription = "Drag to reorder",
            tint = colors.textMuted.copy(alpha = if (dragging) 1f else 0.7f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun AddSliceRow(onClick: () -> Unit) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radii.card))
            .border(1.dp, colors.accent.copy(alpha = 0.28f), RoundedCornerShape(Radii.card))
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Add slice",
            style = MaterialTheme.typography.titleMedium,
            color = colors.accent,
        )
    }
}
