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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.ui.glass.GlassPrefs
import com.winlator.cmod.ui.glass.GlassSurface
import com.winlator.cmod.ui.glass.GlassTokens
import com.winlator.cmod.ui.theme.WinZOverlayTheme
import com.winlator.cmod.ui.theme.accentOutlineColor
import kotlin.math.roundToInt

// The landscape bar is the portrait bottom bar turned 90°: its height (64 dp) becomes the
// thickness here, its 12 dp bottom margin becomes the right/top/bottom floating margin, and its
// 28 dp corner radius stays the same. R.dimen.landscape_navigation_width is thickness + margin.
private val RailThickness = 64.dp
private val RailFloatMargin = 12.dp
private val RailVerticalPadding = 8.dp
private val RailLabelHeight = 14.dp
private val RailCapsuleShape = RoundedCornerShape(50)

/**
 * Landscape: the portrait bottom bar rotated a quarter turn and pinned to the right edge.
 * Same capsule (thickness, corner radius, fill, rim and inner padding), same four tabs, same
 * moving glass highlight — only the layout axis changes. MainActivity draws it beside the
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
            add(RailTabItem(R.id.main_menu_optiscaler, R.drawable.ic_optiscaler, R.string.l_os_title))
            add(RailTabItem(R.id.main_menu_shortcuts, R.drawable.ui_nav_home, R.string.library))
            add(RailTabItem(R.id.main_menu_containers, R.drawable.ui_nav_grid, R.string.containers))
            add(RailTabItem(R.id.main_menu_settings, R.drawable.ui_nav_settings, R.string.settings))
            if (bench.value) add(RailTabItem(R.id.main_menu_bench, R.drawable.ui_nav_speed, R.string.l_nav_benchmark))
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
        val capsuleTopAlpha = if (glass || onArtwork) GlassTokens.navItemSelectedFillTopAlpha
            else GlassTokens.navLegacyFillWhiteAlpha / 255f
        val capsuleAccentAlpha = if (glass || onArtwork) GlassTokens.navItemSelectedFillAccentAlpha
            else GlassTokens.navLegacyFillTintAlpha / 255f
        val capsuleBottomAlpha = if (glass || onArtwork) GlassTokens.navItemSelectedFillBottomAlpha
            else GlassTokens.navLegacyFillEndAlpha / 255f
        val capsuleBorderAlpha = if (glass || onArtwork) GlassTokens.navItemSelectedBorderAlpha
            else GlassTokens.navLensRimAlpha / 255f
        val density = LocalDensity.current
        val context = LocalContext.current
        val animScale = remember { android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }

        Box(
            Modifier.fillMaxSize().padding(end = RailFloatMargin, top = RailFloatMargin, bottom = RailFloatMargin),
            contentAlignment = Alignment.CenterEnd
        ) {
            BoxWithConstraints(Modifier.fillMaxHeight().width(RailThickness)) {
                // One evenly divided slot per tab: the rotated equivalent of equal tab widths
                // across the portrait bar. No fixed gap that could stretch the rail.
                val itemHeight = (maxHeight - RailVerticalPadding * 2) / tabs.size.coerceAtLeast(1)
                // Portrait's 56 x 32 highlight becomes 32 x 56 after the quarter turn; the long
                // edge shrinks only on very short screens so it still fits inside its slot.
                val capsuleHeight = minOf(GlassTokens.navItemHighlightWidth, (itemHeight - RailLabelHeight - 2.dp).coerceAtLeast(RailLabelHeight))
                val capsuleWidth = GlassTokens.navItemHighlightHeight
                val capsuleInset = (itemHeight - capsuleHeight - 2.dp - RailLabelHeight) / 2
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

                val panelFill: Modifier = when {
                    glass -> Modifier.background(
                        Brush.verticalGradient(
                            listOf(
                                Color(GlassTokens.navGlassTint).copy(alpha = GlassTokens.navGlassFillTopAlpha / 255f),
                                Color(GlassTokens.navGlassTint).copy(alpha = GlassTokens.navGlassFillBottomAlpha / 255f)
                            )
                        )
                    )
                    onArtwork -> Modifier.background(Color.Black.copy(alpha = .50f))
                    else -> {
                        val light = colors.background.luminance() > .55f
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(
                                    if (light) Color.White.copy(alpha = 176 / 255f)
                                    else colors.background.copy(alpha = 198 / 255f),
                                    if (light) Color.White.copy(alpha = 132 / 255f)
                                    else colors.background.copy(alpha = 226 / 255f)
                                )
                            )
                        )
                    }
                }
                val tabsContent: @Composable () -> Unit = {
                    Column(
                        Modifier.fillMaxWidth().fillMaxHeight()
                            .then(if (glass) Modifier else Modifier.border(NavigationOutlineWidth, outline, shape).clip(shape))
                            .then(panelFill)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = RailVerticalPadding),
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
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = capsuleTopAlpha),
                                                accent.copy(alpha = capsuleAccentAlpha),
                                                Color.White.copy(alpha = capsuleBottomAlpha)
                                            )
                                        ),
                                        RailCapsuleShape
                                    )
                                    .border(
                                        NavigationOutlineWidth,
                                        Color.White.copy(alpha = capsuleBorderAlpha),
                                        RailCapsuleShape
                                    )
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
                                        capsuleWidth = capsuleWidth,
                                        capsuleHeight = capsuleHeight,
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
                if (glass) {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shape,
                        enabled = true,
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
}

private class RailTabItem(val id: Int, @DrawableRes val icon: Int, val label: Int)

@Composable
private fun RailTab(
    tab: RailTabItem,
    color: Color,
    selected: Boolean,
    itemHeight: Dp,
    capsuleWidth: Dp,
    capsuleHeight: Dp,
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
        Box(
            Modifier.width(capsuleWidth).height(capsuleHeight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(tab.icon),
                null,
                Modifier.size(23.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                tint = color
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            uiStr(tab.label),
            color = color,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
