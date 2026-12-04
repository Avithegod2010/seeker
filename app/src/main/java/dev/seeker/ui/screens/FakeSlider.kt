package dev.seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.seeker.ui.theme.Seeker

/**
 * Non-interactive slider used by screens that are not wired yet. Replaced by
 * [dev.seeker.ui.components.SeekerSlider] as each screen lands.
 */
@Composable
internal fun FakeSlider(fraction: Float) {
    val colors = Seeker.colors
    val amount = fraction.coerceIn(0f, 1f)
    val thumb = 14.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(colors.surfaceHigh),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(amount)
                .height(6.dp)
                .clip(CircleShape)
                .background(colors.accent),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (maxWidth - thumb) * amount)
                .size(thumb)
                .clip(CircleShape)
                .background(colors.accent),
        )
    }
}
