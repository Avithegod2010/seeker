package dev.seeker.ui.sheets

import android.media.MediaMetadata
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.seeker.core.Setup
import dev.seeker.core.action.Action
import dev.seeker.core.action.ActionRegistry
import dev.seeker.core.data.PieConfigStore
import dev.seeker.core.model.RingChildren
import dev.seeker.core.model.RingDef
import dev.seeker.core.model.RingKind
import dev.seeker.overlay.MediaSessions
import dev.seeker.ui.components.IconGlyph
import dev.seeker.ui.components.InstalledApp
import dev.seeker.ui.components.ReorderableColumn
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.components.loadInstalledApps
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker

private val ChildRowHeight = 64.dp

/**
 * Edits one ring: its children, their order, and (for user rings) its name.
 * Built-in rings keep their name and icon; their children can still be edited
 * where that makes sense. Now-playing and Current-app are fixed because their
 * children are the platform's own controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RingEditorSheet(
    ring: RingDef,
    onChange: (RingDef) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = Seeker.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var draft by remember(ring.id) { mutableStateOf(ring) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var dragging by remember { mutableIntStateOf(-1) }
    val editorScroll = rememberScrollState()

    val apps = remember(context) { loadInstalledApps(context) }
    val appById = remember(apps) { apps.associateBy { it.packageName } }

    val editable = draft.kind == RingKind.ACTIONS || draft.kind == RingKind.APPS
    val full = draft.children.size >= PieConfigStore.MAX_CHILDREN

    var notificationAccess by remember { mutableStateOf(Setup.notificationAccess(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationAccess = Setup.notificationAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var nowPlaying by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(notificationAccess, draft.kind) {
        nowPlaying = if (notificationAccess && draft.kind == RingKind.NOW_PLAYING) {
            val controller = MediaSessions(context).active()
            controller?.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        } else {
            null
        }
    }

    fun commit(next: RingDef) {
        draft = next
        onChange(next)
    }

    val close: () -> Unit = {
        val label = draft.label.ifBlank { "Ring" }
        if (label != ring.label) onChange(draft.copy(label = label))
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = close,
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
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .imePadding()
                .navigationBarsPadding(),
        ) {
            if (picking) {
                RingChildPicker(
                    ring = draft,
                    apps = apps,
                    query = query,
                    onQueryChange = { query = it },
                    onAdd = { child ->
                        commit(draft.copy(children = (draft.children + child).take(PieConfigStore.MAX_CHILDREN)))
                        picking = false
                        query = ""
                    },
                    onBack = {
                        picking = false
                        query = ""
                    },
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(editorScroll),
                ) {
                    EditorHeader(
                        ring = draft,
                        label = draft.label,
                        onLabelChange = { if (it.length <= 24) draft = draft.copy(label = it) },
                        notificationAccess = notificationAccess,
                        onClose = close,
                    )

                    Spacer(Modifier.height(Dimens.s))

                    when (draft.kind) {
                        RingKind.NOW_PLAYING -> StatusCard(
                            title = when {
                                !notificationAccess -> "Notification access is off"
                                nowPlaying != null -> "Playing · $nowPlaying"
                                else -> "No media playing right now"
                            },
                            body = if (!notificationAccess) {
                                "Tap to grant it. Seeker needs it to see the active media session."
                            } else {
                                "The ring opens when a session exists, and its buttons control playback."
                            },
                            onClick = if (!notificationAccess) {
                                { Setup.openNotificationAccess(context) }
                            } else {
                                null
                            },
                        )

                        RingKind.CURRENT_APP -> StatusCard(
                            title = "Acts on the app in front",
                            body = "Force stop opens that app's info screen and presses the button for you. App info and notifications open their settings pages.",
                            onClick = null,
                        )

                        else -> Unit
                    }

                    Spacer(Modifier.height(Dimens.m))

                    Text(
                        text = "Buttons, top to bottom",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = Dimens.xl),
                    )

                    Spacer(Modifier.height(Dimens.s))

                    SeekerCard(padding = 0.dp, modifier = Modifier.padding(horizontal = Dimens.xl)) {
                        if (draft.children.isEmpty()) {
                            Text(
                                text = if (draft.kind == RingKind.APPS) {
                                    "No apps yet. Add up to five."
                                } else {
                                    "No buttons yet. Add up to five."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                                modifier = Modifier.padding(Dimens.l),
                            )
                        } else {
                            ReorderableColumn(
                                items = draft.children,
                                rowHeight = ChildRowHeight,
                                onDraggingChanged = { dragging = it },
                                onReorder = { commit(draft.copy(children = it)) },
                            ) { index, child, isDragging ->
                                val canonical = RingChildren.canonical(child, draft.kind)
                                val allApps = canonical == RingChildren.ALL_APPS
                                val app = if (RingChildren.isApp(canonical)) {
                                    appById[RingChildren.id(canonical)]
                                } else {
                                    null
                                }
                                val action = if (RingChildren.isAction(canonical)) {
                                    ActionRegistry.find(RingChildren.id(canonical))
                                } else {
                                    null
                                }

                                ChildRow(
                                    label = if (allApps) {
                                        "All apps"
                                    } else {
                                        action?.label ?: app?.label ?: child
                                    },
                                    hint = if (allApps) {
                                        "Opens your app drawer"
                                    } else {
                                        action?.hint
                                    },
                                    icon = action?.icon ?: "apps",
                                    app = app,
                                    dragging = isDragging,
                                    removable = editable,
                                    onRemove = if (editable) {
                                        {
                                            commit(draft.copy(children = draft.children - child))
                                        }
                                    } else {
                                        null
                                    },
                                )

                                if (index != draft.children.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 60.dp),
                                        thickness = 1.dp,
                                        color = colors.outline,
                                    )
                                }
                            }
                        }
                    }

                    if (editable) {
                        Spacer(Modifier.height(Dimens.m))
                        AddChildRow(
                            text = "Add button, app or layer",
                            enabled = !full,
                            onClick = {
                                picking = true
                                query = ""
                            },
                        )
                        if (full) {
                            Text(
                                text = "Five is the maximum for one ring.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted.copy(alpha = 0.75f),
                                modifier = Modifier.padding(horizontal = Dimens.xl, vertical = Dimens.s),
                            )
                        }
                    }

                    Spacer(Modifier.height(Dimens.xl))
                }
            }
        }
    }
}

@Composable
private fun EditorHeader(
    ring: RingDef,
    label: String,
    onLabelChange: (String) -> Unit,
    notificationAccess: Boolean,
    onClose: () -> Unit,
) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(Radii.chip))
                .background(colors.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            IconGlyph(ring.icon, size = 22.dp, tint = colors.accent)
        }

        Column(Modifier.weight(1f)) {
            if (ring.builtIn) {
                Text(
                    text = ring.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                if (label.isEmpty()) {
                    Text(
                        text = "Ring",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textMuted,
                    )
                }
                BasicTextField(
                    value = label,
                    onValueChange = onLabelChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(color = colors.text),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitleFor(ring, notificationAccess),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Close, "Close", tint = colors.textMuted, modifier = Modifier.size(20.dp))
        }
    }
}

private fun subtitleFor(ring: RingDef, notificationAccess: Boolean): String = when (ring.kind) {
    RingKind.APPS -> "Apps ring · ${ring.children.size} of ${PieConfigStore.MAX_CHILDREN}"
    RingKind.ACTIONS -> "Ring · ${ring.children.size} of ${PieConfigStore.MAX_CHILDREN} buttons"
    RingKind.NOW_PLAYING ->
        if (notificationAccess) "Now playing · fixed media controls" else "Now playing · needs notification access"
    RingKind.CURRENT_APP -> "Current app · fixed app controls"
}

@Composable
private fun StatusCard(title: String, body: String, onClick: (() -> Unit)?) {
    val colors = Seeker.colors
    SeekerCard(
        modifier = Modifier.padding(horizontal = Dimens.xl),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }
            if (onClick != null) {
                Spacer(Modifier.width(Dimens.s))
                Text(
                    text = "Grant",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                )
            }
        }
    }
}

@Composable
private fun ChildRow(
    label: String,
    hint: String?,
    icon: String,
    app: InstalledApp?,
    dragging: Boolean,
    removable: Boolean,
    onRemove: (() -> Unit)?,
) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ChildRowHeight)
            .padding(horizontal = Dimens.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(Radii.chip))
                .background(colors.accent.copy(alpha = if (dragging) 0.24f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            if (app?.icon != null) {
                Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(26.dp))
            } else {
                IconGlyph(icon, size = 19.dp, tint = colors.accent)
            }
        }

        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!hint.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (!removable) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Fixed",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                )
            }
        }

        if (onRemove != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceHigh)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                IconGlyph("close", size = 16.dp, tint = colors.danger)
            }
        } else {
            Spacer(Modifier.width(16.dp))
        }
    }
}

@Composable
private fun AddChildRow(text: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.xl)
            .clip(RoundedCornerShape(Radii.card))
            .border(1.dp, colors.accent.copy(alpha = if (enabled) 0.28f else 0.12f), RoundedCornerShape(Radii.card))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 15.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconGlyph("add", size = 17.dp, tint = colors.accent.copy(alpha = if (enabled) 1f else 0.4f))
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = colors.accent.copy(alpha = if (enabled) 1f else 0.4f),
        )
    }
}

@Composable
private fun ColumnScope.RingChildPicker(
    ring: RingDef,
    apps: List<InstalledApp>,
    query: String,
    onQueryChange: (String) -> Unit,
    onAdd: (String) -> Unit,
    onBack: () -> Unit,
) {
    val colors = Seeker.colors
    val chosen = ring.children.toSet()

    val candidates: List<PickerCandidate> = remember(ring.kind, apps, chosen, query) {
        val used = ring.children.map { RingChildren.canonical(it, ring.kind) }.toSet()
        val buttons = ActionRegistry.all
            .filter { RingChildren.action(it.id) !in used }
            .filter { matches(query, it.label, it.hint) }
            .map {
                PickerCandidate(
                    id = RingChildren.action(it.id),
                    label = it.label,
                    hint = it.hint,
                    icon = it.icon,
                    action = it,
                )
            }
        val installed = apps
            .filter { RingChildren.app(it.packageName) !in used }
            .filter { matches(query, it.label, it.packageName) }
            .map {
                PickerCandidate(
                    id = RingChildren.app(it.packageName),
                    label = it.label,
                    hint = null,
                    icon = "apps",
                    app = it,
                )
            }
        val layer = if (RingChildren.ALL_APPS !in used && matches(query, "All apps", "app drawer")) {
            listOf(
                PickerCandidate(
                    id = RingChildren.ALL_APPS,
                    label = "All apps",
                    hint = "Opens your app drawer",
                    icon = "apps",
                ),
            )
        } else {
            emptyList()
        }
        buttons + layer + installed
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.s),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            IconGlyph("arrow_back", size = 19.dp, tint = colors.textMuted)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = "Add to ${ring.label}",
                style = MaterialTheme.typography.titleLarge,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${ring.children.size} of ${PieConfigStore.MAX_CHILDREN} used",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }
    }

    Spacer(Modifier.height(Dimens.l))

    SearchField(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = "Search buttons, apps or layers",
        modifier = Modifier.padding(horizontal = Dimens.xl),
    )

    Spacer(Modifier.height(Dimens.m))

    LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = Dimens.xxl),
    ) {
        items(candidates, key = { it.id }) { candidate ->
            CandidateRow(candidate) { onAdd(candidate.id) }
        }
        if (candidates.isEmpty()) {
            item {
                Text(
                    text = if (query.isBlank()) {
                        "Everything that fits is already here"
                    } else {
                        "Nothing matches \"$query\""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    modifier = Modifier.padding(Dimens.xl),
                )
            }
        }
    }
}

private data class PickerCandidate(
    val id: String,
    val label: String,
    val hint: String?,
    val icon: String,
    val app: InstalledApp? = null,
    val action: Action? = null,
)

@Composable
private fun CandidateRow(candidate: PickerCandidate, onClick: () -> Unit) {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.xl, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.m),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(Radii.chip))
                .background(colors.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (candidate.app?.icon != null) {
                Image(bitmap = candidate.app.icon, contentDescription = null, modifier = Modifier.size(28.dp))
            } else {
                IconGlyph(candidate.icon, size = 20.dp, tint = colors.accent)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = candidate.label,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            candidate.hint?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(colors.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            IconGlyph("add", size = 17.dp, tint = colors.accent)
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = Seeker.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surfaceHigh)
            .border(1.dp, colors.outline, CircleShape)
            .padding(horizontal = Dimens.l, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.s),
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(19.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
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

private fun matches(query: String, vararg fields: String?): Boolean {
    val value = query.trim()
    if (value.isEmpty()) return true
    return fields.any { it?.contains(value, ignoreCase = true) == true }
}
