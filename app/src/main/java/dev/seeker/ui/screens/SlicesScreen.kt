package dev.seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seeker.core.action.Action
import dev.seeker.core.action.ActionRegistry
import dev.seeker.core.data.PieConfigStore
import dev.seeker.overlay.FanView
import dev.seeker.ui.components.IconGlyph
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.sheets.SlicePickerSheet
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker
import kotlinx.coroutines.launch
import kotlin.math.min

@Composable
fun SlicesScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { PieConfigStore(context) }
    val ids by store.sliceIds.collectAsStateWithLifecycle(initialValue = PieConfigStore.DEFAULT)
    val actions = remember(ids) { ids.mapNotNull { ActionRegistry.find(it) } }

    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val colors = Seeker.colors

    ScreenScaffold(
        title = "Slices",
        subtitle = "Up to 7, top to bottom",
    ) {
        PieStage(actions)

        Spacer(Modifier.height(Dimens.xl))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "In the pie, top to bottom",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${actions.size} of ${PieConfigStore.MAX_SLICES}",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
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
            Spacer(Modifier.height(Dimens.m))
        } else {
            SeekerCard(padding = 0.dp) {
                actions.forEachIndexed { index, action ->
                    SliceRow(action = action, last = index == actions.lastIndex)
                }
            }
            Spacer(Modifier.height(Dimens.m))
        }

        AddSliceRow { pickerOpen = true }
    }

    if (pickerOpen) {
        SlicePickerSheet(
            slices = ids,
            onChange = { next -> scope.launch { store.setSlices(next) } },
            onDismiss = { pickerOpen = false },
        )
    }
}

/**
 * The real renderer, not a drawing of it: the preview is the same [FanView] the
 * overlay shows, so what is on this screen is exactly what a swipe produces.
 */
@Composable
private fun PieStage(actions: List<Action>) {
    val colors = Seeker.colors
    val density = LocalDensity.current
    val shape = RoundedCornerShape(Radii.hero)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(268.dp)
            .clip(shape)
            .background(Color(0xFF08070C))
            .border(1.dp, colors.outline, shape),
    ) {
        val radiusPx = with(density) {
            min(maxWidth.toPx() * 0.52f, maxHeight.toPx() * 0.46f)
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                FanView(ctx, radiusPx).apply {
                    open = true
                    setHover(actions.size / 2)
                }
            },
            update = { view ->
                view.slices = actions
                view.open = true
            },
        )
    }
}

@Composable
private fun SliceRow(action: Action, last: Boolean) {
    val colors = Seeker.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.l, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.m),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(Radii.chip))
                    .background(colors.accent.copy(alpha = 0.14f)),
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
                contentDescription = "Reorder",
                tint = colors.textMuted.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        }
        if (!last) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 68.dp),
                thickness = 1.dp,
                color = colors.outline,
            )
        }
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
