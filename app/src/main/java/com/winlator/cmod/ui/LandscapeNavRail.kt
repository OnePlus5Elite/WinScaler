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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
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

private val RailItemHeight = 58.dp
private val RailItemGap = 6.dp
private val RailCapsuleTopInItem = 2.dp
private val RailCapsuleShape = RoundedCornerShape(50)
/**
 * Landscape: the bottom bar's tabs as a vertical bar on the right edge of the screen (same icons,
 * names and accent), drawn by MainActivity beside the screens so it stays put on a tab switch.
 * The selected capsule uses the portrait bar's motion: one capsule slides between tabs with the
 * same overshoot and press scale instead of every tab drawing its own static plate.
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
        val shape = RoundedCornerShape(28.dp)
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
        val itemStridePx = with(density) { (RailItemHeight + RailItemGap).toPx() }
        val capsuleTopPx = with(density) { RailCapsuleTopInItem.toPx() }
        val targetTop = selectedIndex * itemStridePx + capsuleTopPx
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
        val context = LocalContext.current
        val animScale = remember { android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }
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
                    verticalArrangement = Arrangement.spacedBy(RailItemGap),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Box(
                            Modifier.align(Alignment.TopCenter)
                                .offset { IntOffset(0, capsuleTop.value.roundToInt()) }
                                .width(GlassTokens.navItemHighlightWidth)
                                .height(GlassTokens.navItemHighlightHeight)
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
                                    1.dp,
                                    Color.White.copy(alpha = capsuleBorderAlpha),
                                    RailCapsuleShape
                                )
                        )
                        Column(
                            Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(RailItemGap),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            for (tab in tabs) {
                                val on = selectedId == tab.id
                                val color = if (on) accent
                                    else if (glass || onArtwork) Color.White.copy(alpha = GlassTokens.navItemIdleTintAlpha)
                                    else colors.onSurfaceVariant
                                RailTab(
                                    tab = tab,
                                    color = color,
                                    selected = on,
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

private class RailTabItem(val id: Int, @DrawableRes val icon: Int, val label: Int)

@Composable
private fun RailTab(
    tab: RailTabItem,
    color: Color,
    selected: Boolean,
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
        Modifier.height(RailItemHeight)
            .fillMaxWidth()
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.width(GlassTokens.navItemHighlightWidth)
                .height(GlassTokens.navItemHighlightHeight),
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
