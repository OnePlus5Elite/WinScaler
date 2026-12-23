package com.winlator.cmod.ui

import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.ui.theme.WinZOverlayTheme

// GameHub 7.0.1 landscape sidebar: full-height graphite column on the left, accent strip on the
// active section plate, icon above a short caption. MainActivity reserves its width beside content.
private val RailIconSize = 24.dp
private val RailPlateShape = RoundedCornerShape(16.dp)

/**
 * Landscape: full-left sidebar with sections as icon + label plates. The active plate uses the
 * #D2FF30 accent strip and icon, matching the portrait bottom bar.
 */
object LandscapeNavRail {
    /** The selected tab (a main_menu_* id), set by MainActivity with the bottom bar's. */
    private val selected = mutableIntStateOf(0)
    private val bench = mutableStateOf(false)

    @JvmStatic fun select(menuItemId: Int) { selected.intValue = menuItemId }
    @JvmStatic fun setBenchVisible(visible: Boolean) { bench.value = visible }
    @JvmStatic fun setOnArtwork(@Suppress("UNUSED_PARAMETER") onArtwork: Boolean) = Unit

    @JvmStatic
    fun install(activity: MainActivity, view: ComposeView?) {
        view ?: return
        view.setContent { WinZOverlayTheme { Rail(activity) } }
    }

    @Composable
    private fun Rail(activity: MainActivity) {
        val tabs = buildList {
            add(RailTabItem(
                R.id.main_menu_optiscaler,
                R.drawable.gh_nav_optiscaler_idle,
                R.drawable.gh_nav_optiscaler_active,
                R.string.l_os_title
            ))
            add(RailTabItem(
                R.id.main_menu_shortcuts,
                R.drawable.gh_nav_home_idle,
                R.drawable.gh_nav_home_active,
                R.string.library
            ))
            add(RailTabItem(
                R.id.main_menu_containers,
                R.drawable.gh_nav_library_idle,
                R.drawable.gh_nav_library_active,
                R.string.containers
            ))
            add(RailTabItem(
                R.id.main_menu_settings,
                R.drawable.gh_nav_settings_idle,
                R.drawable.gh_nav_settings_active,
                R.string.settings
            ))
            if (bench.value) add(RailTabItem(
                R.id.main_menu_bench,
                R.drawable.gh_nav_bench_idle,
                R.drawable.gh_nav_bench_active,
                R.string.l_nav_benchmark
            ))
        }
        val accent = MaterialTheme.colorScheme.primary
        val selectedId = selected.intValue
        val view = LocalView.current

        Row(Modifier.fillMaxSize().background(Color(0xFF161618))) {
            Box(Modifier.fillMaxHeight().width(1.dp).background(Color(0x1FFFFFFF)))
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier.fillMaxWidth().weight(1f).padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (tab in tabs) {
                        RailTab(
                            modifier = Modifier.weight(1f),
                            tab = tab,
                            accent = accent,
                            selected = selectedId == tab.id,
                            onClick = {
                                if (selectedId != tab.id) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    activity.navigateToMainDestination(tab.id)
                                }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private class RailTabItem(
    val id: Int,
    @DrawableRes val idleIcon: Int,
    @DrawableRes val activeIcon: Int,
    val label: Int
)

@Composable
private fun RailTab(
    modifier: Modifier = Modifier,
    tab: RailTabItem,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier.fillMaxWidth().clip(RailPlateShape)
            .background(if (selected) Color(0xFF1C1C1E) else Color.Transparent)
            .clickable(onClick = onClick)
    ) {
        if (selected) {
            Box(
                Modifier.align(Alignment.CenterStart).fillMaxHeight().width(4.dp)
                    .background(accent)
            )
        }
        Column(
            Modifier.fillMaxSize().padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painterResource(if (selected) tab.activeIcon else tab.idleIcon),
                null,
                Modifier.size(RailIconSize),
                tint = Color.Unspecified
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(tab.label),
                color = if (selected) Color(0xFFFFFFFF) else Color(0xFFBCBCBC),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
