package com.winlator.cmod.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.ComposeView
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.ui.glass.GlassPrefs
import com.winlator.cmod.ui.glass.GlassTokens
import com.winlator.cmod.ui.glass.GlassSurface
import com.winlator.cmod.ui.theme.WinZOverlayTheme
import com.winlator.cmod.ui.theme.accentOutlineColor

/**
 * Landscape: the bottom bar's tabs as a vertical bar on the right edge of the screen (same icons,
 * names and accent), drawn by MainActivity beside the screens so it stays put on a tab switch.
 */
object LandscapeNavRail {
    /** The selected tab (a main_menu_* id), set by MainActivity with the bottom bar's. */
    private val selected = mutableIntStateOf(0)
    private val bench = mutableStateOf(false)
    private val artworkBehindRail = mutableStateOf(false)

    @JvmStatic fun select(menuItemId: Int) { selected.intValue = menuItemId }
    @JvmStatic fun setBenchVisible(visible: Boolean) { bench.value = visible }
    @JvmStatic fun setOnArtwork(onArtwork: Boolean) { artworkBehindRail.value = onArtwork }

    @JvmStatic
    fun install(activity: MainActivity, view: ComposeView?) {
        view ?: return
        view.setContent { WinZOverlayTheme { Rail(activity) } }
    }

    private class Tab(val id: Int, @DrawableRes val icon: Int, val label: Int)

    @Composable
    private fun Rail(activity: MainActivity) {
        val tabs = buildList {
            add(Tab(R.id.main_menu_optiscaler, R.drawable.ic_optiscaler, R.string.l_os_title))
            add(Tab(R.id.main_menu_shortcuts, R.drawable.ui_nav_home, R.string.library))
            add(Tab(R.id.main_menu_containers, R.drawable.ui_nav_grid, R.string.containers))
            add(Tab(R.id.main_menu_settings, R.drawable.ui_nav_settings, R.string.settings))
            if (bench.value) add(Tab(R.id.main_menu_bench, R.drawable.ui_nav_speed, R.string.l_nav_benchmark))
        }
        val colors = MaterialTheme.colorScheme
        val onArtwork = artworkBehindRail.value
        val glass = GlassPrefs.enabled()
        val outline = if (onArtwork) Color.White.copy(alpha = .30f)
            else Color(accentOutlineColor(colors.outlineVariant.toArgb(), colors.primary.toArgb()))
        val shape = RoundedCornerShape(28.dp)
        Box(
            Modifier.fillMaxHeight().width(dimensionResource(R.dimen.landscape_navigation_width))
                .background(if (glass || onArtwork) Color.Transparent else colors.background)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val tabsContent: @Composable () -> Unit = {
                Column(
                    Modifier.fillMaxWidth()
                        .then(if (glass) Modifier else Modifier.border(NavigationOutlineWidth, outline, shape).clip(shape))
                        .then(
                            when {
                                // Frosted, not a flat black column: opaque enough to keep the labels
                                // over it readable while the screen keeps running underneath.
                                glass -> Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF14161D).copy(alpha = .30f), Color(0xFF05060A).copy(alpha = .22f))
                                    )
                                )
                                onArtwork -> Modifier.background(Color.Black.copy(alpha = .50f))
                                else -> Modifier
                            }
                        )
                        .verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (tab in tabs) {
                        val on = selected.intValue == tab.id
                        val glassActive = if (colors.primary.luminance() < .35f) Color.White else colors.primary
                        val accent = if (glass) glassActive else if (onArtwork) Color.White else colors.primary
                        val color = if (on) accent
                            else if (glass || onArtwork) Color.White.copy(alpha = GlassTokens.navItemIdleTintAlpha)
                            else colors.onSurfaceVariant
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val morph by animateFloatAsState(
                            targetValue = if (on) 1f else .84f,
                            animationSpec = spring(dampingRatio = .65f, stiffness = Spring.StiffnessMediumLow),
                            label = "railCapsule"
                        )
                        val press by animateFloatAsState(
                            targetValue = if (pressed) GlassTokens.navLensPressScale else 1f,
                            animationSpec = spring(dampingRatio = .6f, stiffness = Spring.StiffnessMediumLow),
                            label = "railPress"
                        )
                        Column(
                            Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(interactionSource = interaction, indication = null) {
                                    if (!on) activity.navigateToMainDestination(tab.id)
                                }
                                .padding(horizontal = 2.dp)
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier.width(GlassTokens.navItemHighlightWidth)
                                    .height(GlassTokens.navItemHighlightHeight)
                                    .graphicsLayer { scaleX = morph * press; scaleY = morph * press }
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (on) GlassTokens.navItemSelectedFillTopAlpha
                                                        else GlassTokens.navItemIdleFillTopAlpha),
                                                accent.copy(alpha = if (on) GlassTokens.navItemSelectedFillAccentAlpha else 0f),
                                                Color.White.copy(alpha = if (on) GlassTokens.navItemSelectedFillBottomAlpha else 0f)
                                            )
                                        ),
                                        RoundedCornerShape(50)
                                    )
                                    .border(
                                        BorderStroke(
                                            1.dp,
                                            Color.White.copy(alpha = if (on) GlassTokens.navItemSelectedBorderAlpha
                                                    else GlassTokens.navItemIdleBorderAlpha)
                                        ),
                                        RoundedCornerShape(50)
                                    ),
                                contentAlignment = Alignment.Center
                            ) { Icon(painterResource(tab.icon), null, Modifier.size(23.dp), tint = color) }
                            Spacer(Modifier.height(3.dp))
                            Text(uiStr(tab.label), color = color, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (glass) {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    enabled = true,
                    simple = GlassPrefs.simple(),
                    strong = true,
                    tint = Color.Black,
                    backdrop = false,
                    fillAlphaOverride = .20f
                ) { tabsContent() }
            } else {
                tabsContent()
            }
        }
    }
}
