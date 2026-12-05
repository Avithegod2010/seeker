package dev.seeker.ui.sheets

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.seeker.core.action.Action
import dev.seeker.core.action.ActionCategory
import dev.seeker.core.action.ActionRegistry
import dev.seeker.core.data.PieConfigStore
import dev.seeker.core.model.PieConfig
import dev.seeker.core.model.RingDef
import dev.seeker.core.model.RingKind
import dev.seeker.core.model.SliceContent
import dev.seeker.ui.components.IconGlyph
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker

/**
 * Searchable catalogue of actions and rings. Slices already in the pie are
 * listed first and can be removed; everything else can be added until the pie
 * is full. A ring can be added more than once because the ring itself is stored
 * on its own.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlicePickerSheet(
    config: PieConfig,
    onChange: (PieConfig) -> Unit,
    onNewRing: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Seeker.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }
    val full = config.slices.size >= PieConfigStore.MAX_SLICES

    val inPieRingIds = config.slices.mapNotNull { (it as? SliceContent.Ring)?.id }.toSet()

    val ringsToAdd = config.rings.values
        .filter { it.id !in inPieRingIds }
        .filter { it.matches(query) }
        .sortedWith(compareByDescending<RingDef> { it.builtIn }.thenBy { it.label })

    val actionsToAdd = ActionRegistry.all
        .filter { action ->
            config.slices.none { it is SliceContent.Single && it.actionId == action.id }
        }
        .filter { it.matches(query) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.textMuted.copy(alpha = 0.4f)),
                )
            }
        },
    ) {
        Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Add a slice",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (full) {
                            "All ${PieConfigStore.MAX_SLICES} slices are in the pie"
                        } else {
                            "${config.slices.size} of ${PieConfigStore.MAX_SLICES} in the pie"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Close, "Close", tint = colors.textMuted, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(Dimens.l))

            SearchField(
                query = query,
                onQueryChange = { query = it },
                modifier = Modifier.padding(horizontal = Dimens.xl),
            )

            Spacer(Modifier.height(Dimens.m))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = Dimens.xxl),
            ) {
                val inPie = config.slices.mapIndexedNotNull { index, content ->
                    when (content) {
                        is SliceContent.Single -> ActionRegistry.find(content.actionId)?.let {
                            PieSlot(index, it.label, it.hint, it.icon, content)
                        }
                        is SliceContent.Ring -> config.rings[content.id]?.let {
                            PieSlot(
                                index = index,
                                label = it.label,
                                hint = ringHint(it),
                                icon = it.icon,
                                content = content,
                            )
                        }
                    }
                }.filter { it.matches(query) }

                if (inPie.isNotEmpty()) {
                    item { SheetLabel(if (query.isBlank()) "In your pie" else "Matching slices") }
                    items(inPie, key = { "in-${it.index}" }) { slot ->
                        PickerRow(
                            label = slot.label,
                            hint = slot.hint,
                            icon = slot.icon,
                            isRing = slot.content is SliceContent.Ring,
                            trailing = {
                                CircleAction(
                                    glyph = "close",
                                    tint = colors.danger,
                                    enabled = true,
                                    onClick = {
                                        onChange(
                                            config.copy(
                                                slices = config.slices.filterIndexed { i, _ -> i != slot.index },
                                            ),
                                        )
                                    },
                                )
                            },
                        )
                    }
                }

                if (query.isBlank()) {
                    item { SheetLabel("Rings") }

                    item(key = "new-ring") {
                        PickerRow(
                            label = "New ring",
                            hint = "Group up to ${PieConfigStore.MAX_CHILDREN} slices",
                            icon = "add",
                            isRing = true,
                            trailing = {
                                CircleAction(
                                    glyph = "add",
                                    tint = colors.accent,
                                    enabled = !full,
                                    onClick = { if (!full) onNewRing() },
                                )
                            },
                        )
                    }
                }

                if (ringsToAdd.isNotEmpty()) {
                    if (query.isNotBlank()) item { SheetLabel("Rings") }
                    items(ringsToAdd, key = { "r-${it.id}" }) { ring ->
                        PickerRow(
                            label = ring.label,
                            hint = ringHint(ring),
                            icon = ring.icon,
                            isRing = true,
                            trailing = {
                                CircleAction(
                                    glyph = "add",
                                    tint = colors.accent,
                                    enabled = !full,
                                    onClick = {
                                        if (!full) {
                                            onChange(
                                                config.copy(
                                                    slices = config.slices + SliceContent.Ring(ring.id),
                                                ),
                                            )
                                        }
                                    },
                                )
                            },
                        )
                    }
                }

                if (query.isBlank()) {
                    ActionCategory.entries.forEach { category ->
                        val entries = actionsToAdd.filter { it.category == category }
                        if (entries.isEmpty()) return@forEach
                        item(key = "h-${category.name}") { SheetLabel(category.label()) }
                        items(entries, key = { "a-${it.id}" }) { action ->
                            ActionAddRow(
                                action = action,
                                enabled = !full,
                                onAdd = {
                                    if (!full) {
                                        onChange(
                                            config.copy(
                                                slices = config.slices + SliceContent.Single(action.id),
                                            ),
                                        )
                                    }
                                },
                            )
                        }
                    }
                } else if (actionsToAdd.isNotEmpty()) {
                    item { SheetLabel("Actions") }
                    items(actionsToAdd, key = { "s-${it.id}" }) { action ->
                        ActionAddRow(
                            action = action,
                            enabled = !full,
                            onAdd = {
                                if (!full) {
                                    onChange(
                                        config.copy(
                                            slices = config.slices + SliceContent.Single(action.id),
                                        ),
                                    )
                                }
                            },
                        )
                    }
                }

                if (inPie.isEmpty() && ringsToAdd.isEmpty() && actionsToAdd.isEmpty()) {
                    item {
                        Text(
                            text = "Nothing matches \"$query\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            modifier = Modifier.padding(Dimens.xl),
                        )
                    }
                }
            }
        }
    }
}

private data class PieSlot(
    val index: Int,
    val label: String,
    val hint: String,
    val icon: String,
    val content: SliceContent,
) {
    fun matches(query: String): Boolean = queryMatches(query, label, hint)
}

@Composable
private fun ActionAddRow(action: Action, enabled: Boolean, onAdd: () -> Unit) {
    val colors = Seeker.colors
    PickerRow(
        label = action.label,
        hint = action.hint,
        icon = action.icon,
        isRing = false,
        trailing = {
            CircleAction(
                glyph = "add",
                tint = colors.accent,
                enabled = enabled,
                onClick = { if (enabled) onAdd() },
            )
        },
    )
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Seeker.colors
    val shape = CircleShape

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceHigh)
            .border(1.dp, colors.outline, shape)
            .padding(horizontal = Dimens.l, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.s),
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(19.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Search actions and rings",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Clear",
                tint = colors.textMuted,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onQueryChange("") },
            )
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = Seeker.colors.textMuted,
        modifier = Modifier.padding(start = Dimens.xl, end = Dimens.xl, top = Dimens.l, bottom = Dimens.s),
    )
}

@Composable
private fun PickerRow(
    label: String,
    hint: String,
    icon: String,
    isRing: Boolean,
    trailing: @Composable () -> Unit,
) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .clickable(enabled = false) {}
            .padding(horizontal = Dimens.xl, vertical = Dimens.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(Radii.chip))
                .background(if (isRing) colors.accent.copy(alpha = 0.14f) else colors.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            IconGlyph(icon, size = 21.dp, tint = colors.accent)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}

@Composable
private fun CircleAction(
    glyph: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = Seeker.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.surfaceHigh else colors.surfaceHigh.copy(alpha = 0.5f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        IconGlyph(
            name = glyph,
            size = 18.dp,
            tint = if (enabled) tint else colors.textMuted.copy(alpha = 0.5f),
        )
    }
}

private fun ringHint(ring: RingDef): String = when (ring.kind) {
    RingKind.APPS -> "Apps ring · ${ring.children.size} of ${PieConfigStore.MAX_CHILDREN}"
    RingKind.ACTIONS -> "Ring · ${ring.children.size} of ${PieConfigStore.MAX_CHILDREN} buttons"
    RingKind.NOW_PLAYING -> "Now playing · media controls"
    RingKind.CURRENT_APP -> "Current app · app controls"
}

private fun Action.matches(query: String): Boolean =
    queryMatches(query, label, hint)

private fun RingDef.matches(query: String): Boolean =
    queryMatches(query, label, ringHint(this))

private fun queryMatches(query: String, vararg fields: String): Boolean {
    val value = query.trim()
    if (value.isEmpty()) return true
    return fields.any { it.contains(value, ignoreCase = true) }
}

private fun ActionCategory.label(): String = when (this) {
    ActionCategory.NAVIGATION -> "Navigation"
    ActionCategory.DEVICE -> "Device"
    ActionCategory.MEDIA -> "Media"
    ActionCategory.APPS -> "Apps"
}
