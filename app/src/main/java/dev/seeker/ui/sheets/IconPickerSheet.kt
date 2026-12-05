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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.seeker.overlay.AppIcons
import dev.seeker.ui.components.IconGlyph
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker

/** Searchable grid of the glyphs actually present in the bundled font. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPickerSheet(
    title: String,
    current: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Seeker.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }

    val options = AppIcons.catalog.filter { option ->
        val q = query.trim().lowercase()
        q.isEmpty() || option.label.lowercase().contains(q) || option.name.contains(q)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(38.dp, 4.dp).clip(CircleShape)
                        .background(colors.textMuted.copy(alpha = 0.4f)),
                )
            }
        },
    ) {
        Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Icon for $title",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${options.size} glyphs from the bundled font",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Close, "Close", tint = colors.textMuted, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(Dimens.l))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.xl)
                    .height(46.dp)
                    .clip(RoundedCornerShape(Radii.chip))
                    .background(colors.surfaceHigh)
                    .border(1.dp, colors.outline, RoundedCornerShape(Radii.chip))
                    .padding(horizontal = Dimens.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Dimens.s))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text),
                    modifier = Modifier.weight(1f),
                    decorationBox = { innerTextField ->
                        if (query.isEmpty()) {
                            Text(
                                "Search icons",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textMuted,
                            )
                        }
                        innerTextField()
                    },
                )
            }

            Spacer(Modifier.height(Dimens.m))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.xl)
                    .clip(RoundedCornerShape(Radii.card))
                    .background(if (current == null) colors.accent.copy(alpha = 0.18f) else colors.surfaceHigh)
                    .clickable { onPick(null) }
                    .padding(vertical = Dimens.m, horizontal = Dimens.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    IconGlyph("refresh", size = 17.dp, tint = colors.accent)
                }
                Spacer(Modifier.width(Dimens.m))
                Text(
                    text = "Use the default icon",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (current == null) colors.accent else colors.text,
                )
            }

            Spacer(Modifier.height(Dimens.m))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.xl),
                horizontalArrangement = Arrangement.spacedBy(Dimens.s),
                verticalArrangement = Arrangement.spacedBy(Dimens.s),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = Dimens.xxl),
            ) {
                items(options, key = { it.name }) { option ->
                    val selected = option.name == current
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radii.card))
                            .background(if (selected) colors.accent.copy(alpha = 0.18f) else colors.surfaceHigh)
                            .border(
                                1.dp,
                                if (selected) colors.accent else colors.outline,
                                RoundedCornerShape(Radii.card),
                            )
                            .clickable { onPick(option.name) }
                            .padding(vertical = Dimens.m, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        IconGlyph(
                            option.name,
                            size = 26.dp,
                            tint = if (selected) colors.accent else colors.text,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
