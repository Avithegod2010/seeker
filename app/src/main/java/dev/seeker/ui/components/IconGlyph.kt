package dev.seeker.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.seeker.overlay.AppIcons
import dev.seeker.ui.theme.Seeker

private var cachedFamily: FontFamily? = null

/** The same Material Icons font the overlay draws with, so UI and pie never drift. */
@Composable
fun rememberIconFont(): FontFamily {
    val context = LocalContext.current
    return remember(context) {
        cachedFamily ?: FontFamily(
            Font("MaterialIconsRound-Regular.otf", context.assets),
        ).also { cachedFamily = it }
    }
}

@Composable
fun IconGlyph(
    name: String,
    size: Dp = 24.dp,
    tint: Color = Seeker.colors.text,
) {
    val glyph = AppIcons.glyph(name) ?: return
    val family = rememberIconFont()

    Box(
        modifier = Modifier
            .size(size)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            color = tint,
            fontSize = (size.value).sp,
            lineHeight = (size.value).sp,
            fontFamily = family,
            textAlign = TextAlign.Center,
        )
    }
}
