package dev.seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.seeker.ui.components.IconBubble
import dev.seeker.ui.components.PiePreview
import dev.seeker.ui.components.ScreenScaffold
import dev.seeker.ui.components.SeekerCard
import dev.seeker.ui.components.SectionLabel
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Radii
import dev.seeker.ui.theme.Seeker

@Composable
fun SlicesScreen() {
    val colors = Seeker.colors

    ScreenScaffold(
        title = "Slices",
        subtitle = "Up to 7, top to bottom",
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(268.dp)
                .clip(RoundedCornerShape(Radii.hero))
                .background(Color(0xFF08070C))
                .border(1.dp, colors.outline, RoundedCornerShape(Radii.hero)),
        ) {
            PiePreview(sliceCount = 5, modifier = Modifier.fillMaxSize())

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Dimens.l)
                    .clip(RoundedCornerShape(50))
                    .background(colors.accentSoft)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "Quick Settings",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onAccentSoft,
                )
            }
        }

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
                text = "0 of 7",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
            )
        }

        Spacer(Modifier.height(Dimens.s))

        AddSliceRow()

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("Suggested")

        SeekerCard(padding = 0.dp) {
            SliceRow(Icons.Filled.Settings, "Quick Settings", "Navigation", first = true)
            SliceRow(Icons.Filled.Home, "Home", "Navigation")
            SliceRow(Icons.Filled.ArrowBack, "Back", "Navigation", last = true)
        }

        Spacer(Modifier.height(Dimens.xl))

        SectionLabel("Around the pie")

        SeekerCard(padding = 0.dp) {
            NavigateRow("Outer ring", "Off", first = true)
            NavigateRow("Sliders", "Brightness and Media volume", last = true)
        }
    }
}

@Composable
private fun AddSliceRow() {
    val colors = Seeker.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radii.card))
            .border(1.dp, colors.accent.copy(alpha = 0.28f), RoundedCornerShape(Radii.card))
            .clickable { }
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

@Composable
private fun SliceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    first: Boolean = false,
    last: Boolean = false,
) {
    val colors = Seeker.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.l, vertical = Dimens.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.m),
        ) {
            IconBubble(icon = icon, size = 40.dp, iconSize = 19.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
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
                modifier = Modifier.padding(start = 74.dp),
                thickness = 1.dp,
                color = colors.outline,
            )
        }
    }
}

@Composable
private fun NavigateRow(
    title: String,
    subtitle: String,
    first: Boolean = false,
    last: Boolean = false,
) {
    val colors = Seeker.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { }
                .padding(horizontal = Dimens.l, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
            }
            Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(22.dp),
            )
        }
        if (!last) {
            HorizontalDivider(
                modifier = Modifier.padding(start = Dimens.l),
                thickness = 1.dp,
                color = colors.outline,
            )
        }
    }
}
