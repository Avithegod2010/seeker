package dev.seeker.ui.practice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seeker.core.data.HandleConfigStore
import dev.seeker.core.data.LookConfigStore
import dev.seeker.core.data.PieConfigStore
import dev.seeker.core.model.LookConfig
import dev.seeker.core.model.entries
import dev.seeker.core.model.toFanSlice
import dev.seeker.core.model.toStyle
import dev.seeker.overlay.FanView
import dev.seeker.ui.theme.Seeker
import dev.seeker.ui.theme.SeekerTheme
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.collectAsState

class PracticeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            SeekerTheme {
                PracticeScreen(onExit = { finish() })
            }
        }
    }
}

/**
 * A quiet stage for trying the pie: the real renderer, real hit-testing, but
 * nothing executes. The caption names what you are pointing at.
 */
@Composable
private fun PracticeScreen(onExit: () -> Unit) {
    val context = LocalContext.current
    val colors = Seeker.colors
    val density = LocalDensity.current

    val lookStore = remember(context) { LookConfigStore(context) }
    val handleStore = remember(context) { HandleConfigStore(context) }
    val pieStore = remember(context) { PieConfigStore(context) }

    val look by lookStore.config.collectAsStateWithLifecycle(initialValue = LookConfig())
    val handle by handleStore.config.collectAsStateWithLifecycle(initialValue = dev.seeker.core.model.HandleConfig())
    val pie by pieStore.config.collectAsStateWithLifecycle(
        initialValue = PieConfigStore.defaultConfig(),
    )
    val entries = remember(pie) { pie.entries() }
    val slices = remember(entries) { entries.map { it.toFanSlice() } }

    var hovered by remember { mutableIntStateOf(-1) }
    var picked by remember { mutableIntStateOf(-1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050409)),
    ) {
        Starfield()

        val dm = context.resources.displayMetrics
        val widthPx = minOf(dm.widthPixels * 0.60f, dm.heightPixels * 0.40f)
        val style = remember(look) { look.toStyle(widthPx, density.density) }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                FanView(ctx, style).apply {
                    this.slices = slices
                    side = handle.side
                    practice = true
                    open = true
                    onHoverSlice = { hovered = it }
                    onPickSlice = { index ->
                        picked = index
                        hovered = index
                    }
                }
            },
            update = { view ->
                view.slices = slices
                view.side = handle.side
                view.style = look.toStyle(widthPx, density.density)
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accentSoft)
                        .clickable(onClick = onExit)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = null,
                        tint = colors.onAccentSoft,
                        modifier = Modifier.width(16.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Back",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onAccentSoft,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            val label = entries.getOrNull(hovered)?.label
                ?: entries.getOrNull(picked)?.label
                ?: "Swipe in and hold"

            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = entries.getOrNull(hovered)?.hint
                    ?: "Drag to a slice. Nothing runs here.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun Starfield() {
    Canvas(Modifier.fillMaxSize()) {
        val dots = listOf(
            0.12f to 0.09f, 0.31f to 0.16f, 0.55f to 0.07f, 0.78f to 0.13f,
            0.9f to 0.22f, 0.18f to 0.27f, 0.44f to 0.31f, 0.63f to 0.24f,
            0.86f to 0.35f, 0.08f to 0.44f, 0.37f to 0.52f, 0.71f to 0.48f,
            0.24f to 0.61f, 0.52f to 0.68f, 0.81f to 0.72f, 0.14f to 0.79f,
            0.42f to 0.86f, 0.68f to 0.9f, 0.91f to 0.84f, 0.58f to 0.95f,
        )
        dots.forEachIndexed { index, (x, y) ->
            val radius = if (index % 5 == 0) 2.2f else 1.3f
            drawCircle(
                color = Color.White.copy(alpha = if (index % 5 == 0) 0.35f else 0.18f),
                radius = radius,
                center = Offset(size.width * x, size.height * y),
            )
        }
    }
}
