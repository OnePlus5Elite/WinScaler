package com.winlator.cmod.ui

import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.ui.glass.GlassTokens
import com.winlator.cmod.ui.theme.WinZOverlayTheme

// GameHub-style landscape sidebar: full-height plate on the left with an accent strip, icon and
// caption for every section. MainActivity reserves its width beside the content.
private val RailIconSize = 24.dp
private val RailPlateShape = RoundedCornerShape(0.dp)

/**
 * Landscape: full-left sidebar with sections as icon + label plates. The active plate uses the
 * #D2FF30 accent, matching the portrait bottom bar. MainActivity offsets the screens so every
 * fragment stays clear of the sidebar in both glass and legacy themes.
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
            add(RailTabItem(R.id.main_menu_optiscaler, R.drawable.ic_optiscaler, R.string.l_os_title))
            add(RailTabItem(R.id.main_menu_shortcuts, R.drawable.ui_nav_home, R.string.library))
            add(RailTabItem(R.id.main_menu_containers, R.drawable.ui_nav_grid, R.string.containers))
            add(RailTabItem(R.id.main_menu_settings, R.drawable.ui_nav_settings, R.string.settings))
            if (bench.value) add(RailTabItem(R.id.main_menu_bench, R.drawable.ui_nav_speed, R.string.l_nav_benchmark))
        }
        val colors = MaterialTheme.colorScheme
        val selectedId = selected.intValue
        val accent = colors.primary
        val view = LocalView.current

        Column(
            Modifier.fillMaxSize().background(Color(GlassTokens.navGlassTint)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // GameHub's narrow accent strip marks the active section from top to bottom.
            Box(Modifier.fillMaxWidth().height(4.dp).background(accent))
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (tab in tabs) {
                    RailTab(
                        modifier = Modifier.weight(1f),
                        tab = tab,
                        color = if (selectedId == tab.id) accent else colors.onSurfaceVariant,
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
            Spacer(Modifier.height(8.dp))
        }
    }
}

private class RailTabItem(
    val id: Int,
    @DrawableRes val icon: Int,
    val label: Int
)

@Composable
private fun RailTab(
    modifier: Modifier = Modifier,
    tab: RailTabItem,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 6.dp).clip(RailPlateShape)
            .background(if (selected) Color(0xFF1F1F1F) else Color.Transparent)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painterResource(tab.icon),
            null,
            Modifier.size(RailIconSize).graphicsLayer {
                if (selected) {
                    scaleX = 1.1f
                    scaleY = 1.1f
                }
            },
            tint = color
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(tab.label),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
