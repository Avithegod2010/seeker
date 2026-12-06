package dev.seeker.ui.shell

import android.content.Intent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seeker.core.data.SettingsStore
import dev.seeker.core.model.AppSettings
import dev.seeker.core.model.ThemeMode
import dev.seeker.ui.practice.PracticeActivity
import dev.seeker.ui.screens.HandleScreen
import dev.seeker.ui.screens.HomeScreen
import dev.seeker.ui.screens.LookScreen
import dev.seeker.ui.screens.SettingsScreen
import dev.seeker.ui.screens.SlicesScreen
import dev.seeker.ui.theme.Dimens
import dev.seeker.ui.theme.Motion
import dev.seeker.ui.theme.Seeker
import dev.seeker.ui.theme.SeekerTheme

private data class Tab(val label: String, val icon: ImageVector)

private val Tabs = listOf(
    Tab("Home", Icons.Filled.Home),
    Tab("Slices", Icons.Filled.PieChart),
    Tab("Look", Icons.Filled.Palette),
    Tab("Handle", Icons.Filled.Gesture),
    Tab("Settings", Icons.Filled.Settings),
)

@Composable
fun SeekerRoot() {
    val context = LocalContext.current
    val settings by remember(context) { SettingsStore(context).settings }
        .collectAsStateWithLifecycle(initialValue = AppSettings())

    val darkTheme = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    SeekerTheme(darkTheme = darkTheme, dynamicColor = settings.dynamicColor) {
        var selected by rememberSaveable { mutableIntStateOf(0) }
        val colors = Seeker.colors
        val startPractice: () -> Unit = {
            context.startActivity(Intent(context, PracticeActivity::class.java))
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg),
        ) {
            val landscape = maxWidth > maxHeight
            val content: @Composable () -> Unit = {
                Crossfade(
                    targetState = selected,
                    animationSpec = tween(Motion.quick),
                    label = "tab",
                ) { index ->
                    when (index) {
                        0 -> HomeScreen(
                            onNavigate = { selected = it },
                            onPractice = startPractice,
                        )
                        1 -> SlicesScreen()
                        2 -> LookScreen()
                        3 -> HandleScreen()
                        else -> SettingsScreen()
                    }
                }
            }

            if (landscape) {
                // One inset frame for the whole landscape layout: the rail is a
                // floating panel and the content stops short of the screen edge,
                // so neither is sliced flat by the display or the gesture bar.
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SeekerNavRail(
                        selected = selected,
                        onSelect = { selected = it },
                        modifier = Modifier.fillMaxHeight(),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        content()
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .statusBarsPadding(),
                    ) {
                        content()
                    }
                    SeekerBottomBar(
                        selected = selected,
                        onSelect = { selected = it },
                        onPractice = startPractice,
                        modifier = Modifier.navigationBarsPadding(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SeekerBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    onPractice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Seeker.colors
    val barShape = RoundedCornerShape(30.dp)

    // Large system fonts would clip the selected label, so the bar drops labels
    // instead of overflowing.
    val compact = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.gutter, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .background(colors.surfaceHigh, barShape)
                .border(1.dp, colors.outline, barShape)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tabs.forEachIndexed { index, tab ->
                NavItem(
                    tab = tab,
                    selected = index == selected,
                    showLabel = !compact,
                    onClick = { onSelect(index) },
                    modifier = if (index == selected && !compact) Modifier.weight(1f) else Modifier,
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(colors.accent)
                .clickable { onPractice() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Practice",
                tint = colors.onAccentSoft,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** Landscape navigation: a left rail with icons and labels, no bottom bar. */
@Composable
private fun SeekerNavRail(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Seeker.colors
    Column(
        modifier = modifier
            .width(132.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(28.dp))
            .background(colors.surfaceHigh)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Tabs.forEachIndexed { index, tab ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .then(if (index == selected) Modifier.background(colors.accentDeep) else Modifier)
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (index == selected) colors.text else colors.textMuted,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (index == selected) colors.text else colors.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    tab: Tab,
    selected: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Seeker.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .then(if (selected) Modifier.background(colors.accentDeep) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = if (selected) 10.dp else 8.dp, vertical = 10.dp)
            .animateContentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = if (selected) colors.text else colors.textMuted,
            modifier = Modifier.size(19.dp),
        )
        if (selected && showLabel) {
            Spacer(Modifier.width(5.dp))
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = colors.text,
                maxLines = 1,
            )
        }
    }
}
