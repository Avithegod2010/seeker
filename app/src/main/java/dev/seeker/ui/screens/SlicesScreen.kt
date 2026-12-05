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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seeker.core.action.Action
import dev.seeker.core.action.ActionRegistry
import dev.seeker.core.data.LookConfigStore
import dev.seeker.core.data.PieConfigStore
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.PieConfig
import dev.seeker.core.model.RingDef
import dev.seeker.core.model.SliceContent
import dev.seeker.core.model.entries
import dev.seeker.core.model.rowHint
import dev.seeker.core.model.toFanSlice
import dev.seeker.ui.components.IconGlyph
import dev.seeker.ui.components.PieStage
import dev.seeker.ui.components.ReorderableColumn
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.sheets.IconPickerSheet
import dev.seeker.ui.sheets.RingEditorSheet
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
    val stored by store.config.collectAsStateWithLifecycle(
        initialValue = PieConfigStore.defaultConfig(),
    )

    var local by remember { mutableStateOf(stored) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var editingRingId by rememberSaveable { mutableStateOf<String?>(null) }
    var iconTarget by rememberSaveable { mutableStateOf<String?>(null) }

    // Follow the store, except while a drag is in flight so the row cannot jump.
    LaunchedEffect(stored) {
        if (draggingIndex < 0) local = stored
    }

    val entries = remember(local) { local.entries() }
    val colors = Seeker.colors

    fun persist(next: PieConfig) {
        local = next
        scope.launch { store.save(next) }
    }

    fun pickIcon(key: String, icon: String?) {
        val next = local.iconOverrides.toMutableMap().apply {
            if (icon.isNullOrBlank()) remove(key) else put(key, icon)
        }
        persist(local.copy(iconOverrides = next))
        iconTarget = null
    }

    fun createRing() {
        val id = PieConfigStore.newRingId()
        val ring = RingDef(id = id, label = "Ring", icon = "layers")
        val next = local.copy(
            slices = (local.slices + SliceContent.Ring(id)).take(PieConfigStore.MAX_SLICES),
            rings = local.rings + (id to ring),
        )
        persist(next)
        pickerOpen = false
        editingRingId = id
    }

    ScreenScaffold(
        title = "Slices",
        subtitle = "Up to 7, top to bottom",
    ) {
        val screenHeight = LocalConfiguration.current.screenHeightDp.dp
        val stageHeight = (screenHeight * 0.26f).coerceIn(150.dp, 250.dp)
        PieStage(
            slices = entries.map { it.toFanSlice() },
            look = look,
            height = stageHeight,
        )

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
                text = "${local.slices.size} of ${PieConfigStore.MAX_SLICES}",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
                maxLines = 1,
            )
        }

        Spacer(Modifier.height(Dimens.s))

        if (local.slices.isEmpty()) {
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
                ReorderableColumn(
                    items = local.slices,
                    rowHeight = RowHeight,
                    onDraggingChanged = { draggingIndex = it },
                    onReorder = { next ->
                        persist(local.copy(slices = next))
                    },
                ) { index, content, dragging ->
                    when (content) {
                        is SliceContent.Single -> {
                            val action = ActionRegistry.find(content.actionId)
                            if (action != null) {
                                SliceRow(
                                    action = action,
                                    icon = local.iconOverrides[content.key()] ?: action.icon,
                                    dragging = dragging,
                                    onPickIcon = { iconTarget = content.key() },
                                )
                            }
                        }

                        is SliceContent.Ring -> {
                            val ring = local.rings[content.id]
                            if (ring != null) {
                                RingRow(
                                    ring = ring,
                                    icon = local.iconOverrides[content.key()] ?: ring.icon,
                                    dragging = dragging,
                                    onEdit = { editingRingId = ring.id },
                                    onPickIcon = { iconTarget = content.key() },
                                )
                            }
                        }
                    }

                    if (index != local.slices.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 68.dp),
                            thickness = 1.dp,
                            color = Seeker.colors.outline,
                        )
                    }
                }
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
            config = local,
            onChange = ::persist,
            onNewRing = ::createRing,
            onDismiss = { pickerOpen = false },
        )
    }

    val editingRing = editingRingId?.let { local.rings[it] }
    if (editingRing != null) {
        RingEditorSheet(
            ring = editingRing,
            onChange = { updated ->
                local = local.copy(rings = local.rings + (updated.id to updated))
                scope.launch { store.setRing(updated) }
            },
            onDismiss = { editingRingId = null },
        )
    }

    val target = iconTarget
    if (target != null) {
        IconPickerSheet(
            title = entries.firstOrNull { it.content.key() == target }?.label ?: "slice",
            current = local.iconOverrides[target],
            onPick = { icon -> pickIcon(target, icon) },
            onDismiss = { iconTarget = null },
        )
    }
}

@Composable
private fun SliceRow(
    action: Action,
    icon: String,
    dragging: Boolean,
    onPickIcon: () -> Unit,
) {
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
            IconGlyph(icon, size = 20.dp, tint = colors.accent)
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
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.16f))
                .clickable(onClick = onPickIcon),
            contentAlignment = Alignment.Center,
        ) {
            IconGlyph("edit", size = 17.dp, tint = colors.accent)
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
private fun RingRow(
    ring: RingDef,
    icon: String,
    dragging: Boolean,
    onEdit: () -> Unit,
    onPickIcon: () -> Unit,
) {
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
            IconGlyph(icon, size = 20.dp, tint = colors.accent)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = ring.label,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = ring.rowHint(),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.16f))
                .clickable(onClick = onPickIcon),
            contentAlignment = Alignment.Center,
        ) {
            IconGlyph("palette", size = 17.dp, tint = colors.accent)
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.16f))
                .clickable(onClick = onEdit),
            contentAlignment = Alignment.Center,
        ) {
            IconGlyph("edit", size = 17.dp, tint = colors.accent)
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
