package com.winlator.cmod.ui

import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.ui.glass.GlassPrefs
import com.winlator.cmod.ui.glass.GlassTokens
import com.winlator.cmod.ui.theme.WinZOverlayTheme
import com.winlator.cmod.ui.theme.accentOutlineColor
import kotlin.math.roundToInt

// Short capsule pinned to the bottom-right corner: the 64 dp portrait bar thickness, the shared
// 28 dp corner radius and the same 12 dp floating margin from the edges. Four compact slots keep
// the icon area tight instead of stretching the rail down the whole screen.
private val RailThickness = 64.dp
private val RailFloatMargin = 12.dp
private val RailSlotHeight = 48.dp
private val RailIconSize = 23.dp
private val RailCapsuleShape = RoundedCornerShape(50)

/**
 * Landscape: a short floating rail pinned to the bottom-right corner. It keeps the portrait
 * bar's thickness, corner radius and 12 dp gap from the edge, but packs the same four tabs
 * into compact slots instead of stretching down the screen. MainActivity draws it beside the
 * screens so it stays put on a tab switch.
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

    @Composable
    private fun Rail(activity: MainActivity) {
        val tabs = buildList {
            add(RailTabItem(R.id.main_menu_optiscaler, R.drawable.ic_optiscaler))
            add(RailTabItem(R.id.main_menu_shortcuts, R.drawable.ui_nav_home))
            add(RailTabItem(R.id.main_menu_containers, R.drawable.ui_nav_grid))
            add(RailTabItem(R.id.main_menu_settings, R.drawable.ui_nav_settings))
            if (bench.value) add(RailTabItem(R.id.main_menu_bench, R.drawable.ui_nav_speed))
        }
        val colors = MaterialTheme.colorScheme
        val onArtwork = artworkBehindRail.value
        val glass = GlassPrefs.enabled()
        val outline = if (onArtwork) Color.White.copy(alpha = .30f)
            else Color(accentOutlineColor(colors.outlineVariant.toArgb(), colors.primary.toArgb()))
        val shape = RoundedCornerShape(NavigationOutlineRadius)
        val selectedId = selected.intValue
        val view = LocalView.current
        val selectedIndex = tabs.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
        val glassActive = if (colors.primary.luminance() < .35f) Color.White else colors.primary
        val accent = if (glass) glassActive else if (onArtwork) Color.White else colors.primary
        // A translucent dark tint keeps the selected plate readable without white hotspots.
        val capsuleTint = Color(GlassTokens.navGlassTint)
        val density = LocalDensity.current
        val context = LocalContext.current
        val animScale = remember { android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }

        Box(
            Modifier.fillMaxSize().padding(end = RailFloatMargin, bottom = RailFloatMargin),
            contentAlignment = Alignment.BottomEnd
        ) {
            BoxWithConstraints(Modifier.width(RailThickness)) {
                // Four tight slots: the panel is only as tall as the icons need, and the outer
                // Box already leaves the same 12 dp gap at the bottom as the portrait bar.
                val itemHeight = minOf(RailSlotHeight, maxHeight / tabs.size.coerceAtLeast(1))
                val panelHeight = itemHeight * tabs.size
                // Vertical oval: 32 dp across the rail and up to 56 dp along it, centred on the
                // icon. It shrinks with a short slot so the capsule never spills out of the bar.
                val capsuleWidth = GlassTokens.navItemHighlightHeight
                val capsuleHeight = minOf(GlassTokens.navItemHighlightWidth, itemHeight - 8.dp)
                val capsuleInset = (itemHeight - capsuleHeight) / 2
                val itemStridePx = with(density) { itemHeight.toPx() }
                val capsuleInsetPx = with(density) { capsuleInset.toPx() }
                val targetTop = selectedIndex * itemStridePx + capsuleInsetPx
                val capsuleTop = remember { Animatable(targetTop) }
                var positioned by remember { mutableStateOf(false) }
                var pressedTabId by remember { mutableIntStateOf(0) }
                val press by animateFloatAsState(
                    targetValue = if (pressedTabId != 0) GlassTokens.navPressScale else 1f,
                    animationSpec = spring(
                        dampingRatio = GlassTokens.navSpringDampingRatio,
                        stiffness = GlassTokens.navSpringStiffness
                    ),
                    label = "railPress"
                )
                val stretch by animateFloatAsState(
                    targetValue = if (capsuleTop.isRunning) 0.22f else 0f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
                    label = "railStretch"
                )
                val selectBoost by animateFloatAsState(
                    targetValue = if (capsuleTop.isRunning) 0.18f else 0f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 320f),
                    label = "railBoost"
                )

                LaunchedEffect(targetTop) {
                    if (!positioned || animScale <= 0f) {
                        capsuleTop.snapTo(targetTop)
                        positioned = true
                    } else {
                        capsuleTop.animateTo(
                            targetValue = targetTop,
                            animationSpec = spring(
                                dampingRatio = GlassTokens.navSpringDampingRatio,
                                stiffness = GlassTokens.navSpringStiffness
                            )
                        )
                    }
                }

                // One even translucent plate in every theme: no white top highlight, no
                // specular layers, so the capsule has no white spots or see-through holes.
                val panelFill = Modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            capsuleTint.copy(alpha = GlassTokens.navGlassFillTopAlpha / 255f),
                            capsuleTint.copy(alpha = GlassTokens.navGlassFillBottomAlpha / 255f)
                        )
                    )
                )
                val tabsContent: @Composable () -> Unit = {
                    Column(
                        Modifier.width(RailThickness).height(panelHeight)
                            .border(NavigationOutlineWidth, outline, shape)
                            .clip(shape)
                            .then(panelFill)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.fillMaxWidth()) {
                            Box(
                                Modifier.align(Alignment.TopCenter)
                                    .offset { IntOffset(0, capsuleTop.value.roundToInt()) }
                                    .width(capsuleWidth)
                                    .height(capsuleHeight)
                                    .graphicsLayer {
                                        val s = press + selectBoost
                                        scaleX = s * (1f - stretch * 0.18f)
                                        scaleY = s * (1f + stretch)
                                    }
                                    .background(capsuleTint.copy(alpha = .62f), RailCapsuleShape)
                            )
                            Column(Modifier.fillMaxWidth()) {
                                for (tab in tabs) {
                                    val on = selectedId == tab.id
                                    val color = if (on) accent
                                        else if (glass || onArtwork) Color.White.copy(alpha = GlassTokens.navItemIdleTintAlpha)
                                        else colors.onSurfaceVariant
                                    RailTab(
                                        tab = tab,
                                        color = color,
                                        selected = on,
                                        itemHeight = itemHeight,
                                        onClick = {
                                            if (!on) {
                                                if (glass) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                }
                                                activity.navigateToMainDestination(tab.id)
                                            }
                                        },
                                        onPressed = { id, pressed ->
                                            if (pressed) pressedTabId = id
                                            else if (pressedTabId == id) pressedTabId = 0
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                tabsContent()
            }
        }
    }
}

private class RailTabItem(val id: Int, @DrawableRes val icon: Int)

@Composable
private fun RailTab(
    tab: RailTabItem,
    color: Color,
    selected: Boolean,
    itemHeight: Dp,
    onClick: () -> Unit,
    onPressed: (Int, Boolean) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    LaunchedEffect(pressed) { onPressed(tab.id, pressed) }
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 320f),
        label = "railIcon"
    )
    Column(
        Modifier.height(itemHeight)
            .fillMaxWidth()
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(RailIconSize), contentAlignment = Alignment.Center) {
            Icon(
                painterResource(tab.icon),
                null,
                Modifier.size(RailIconSize).graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                tint = color
            )
        }
    }
}
