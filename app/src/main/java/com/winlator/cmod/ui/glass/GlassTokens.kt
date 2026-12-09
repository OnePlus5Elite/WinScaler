package com.winlator.cmod.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassTokens {
    const val PREF_LIQUID_GLASS = "winlator_liquid_glass"
    const val PREF_GLASS_SIMPLE = "winlator_glass_simple"
    const val PREF_LIVE_BACKDROP_BLUR = "winlator_live_backdrop_blur"

    /** Live backdrop blur stays off until the tiled/mirrored edge artefacts are ruled out. */
    const val liveBackdropBlur: Boolean = false

    val blurRadius: Dp = 24.dp
    val blurRadiusSimple: Dp = 18.dp

    val fillAlpha: Float = 0.11f
    val fillAlphaStrong: Float = 0.16f
    val fillAlphaSimple: Float = 0.14f

    /** Settings cards: one darker glass shade for every card, whatever is behind it. */
    const val cardFillAlpha: Float = 0.34f
    val cardTint: Color = Color(0xFF0A0B10)

    /** Flat tab cards: the OptiScaler plate shade, one even fill and no vertical gradient. */
    val flatCardTint: Color = Color.White
    const val flatCardFillAlpha: Float = 0.12f

    /** Small icon plates and card actions: one light glass shade, no per-position scene copy. */
    const val plateFillAlpha: Float = 0.16f

    val borderWidth: Dp = 1.dp
    val borderAlphaTop: Float = 0.55f
    val borderAlphaBottom: Float = 0.10f

    val highlightAlpha: Float = 0.28f
    val innerShadowAlpha: Float = 0.20f

    val refractionStrength: Float = 34f
    val refractionEdge: Float = 28f

    /** The bright rim on the top and left edges of a plate and its darker bottom edge. */
    val rimAlphaTop: Float = 0.82f
    val rimAlphaSide: Float = 0.46f
    val rimAlphaBottom: Float = 0.36f

    val cornerRadius: Dp = 28.dp
    val cardRadius: Dp = 24.dp
    val smallRadius: Dp = 16.dp
    val chipRadius: Dp = 12.dp

    val pressScale: Float = 0.96f

    val shadowElevation: Dp = 10.dp

    val tintA: Color = Color(0xFF4D7CFF)
    val tintB: Color = Color(0xFF8A5CFF)
    val tintC: Color = Color(0xFF2ED3C6)

    val tintAlpha: Float = 0.18f

    /** Bottom pill: opaque enough that a list scrolling under it can't be read through. */
    val navFillTop: Int = 0xFF0F1118.toInt()
    val navFillBottom: Int = 0xFF080A10.toInt()
    const val navFillTopAlpha: Int = 242
    const val navFillBottomAlpha: Int = 244

    val scrim: Color = Color(0x33000000)
    val danger: Color = Color(0xFFFF6B6B)

    /**
     * In game the menu is over a running GPU: no live shaders and no per-frame blur. The panel
     * gets one static frame of the game, scaled to a quarter and blurred once when the drawer
     * opens; the plates on top stay tinted glass. When that frame can't be taken, the panel is a
     * plain tinted fill with the same rim and highlight, still without any blur.
     */
    const val inGameSimplified: Boolean = true
    const val inGameSnapshotDivisor: Int = 4
    /** Strong enough that the white text keeps AA contrast even over a bright scene. */
    val inGameSnapshotScrimTop: Color = Color(0xB30B0D12)
    val inGameSnapshotScrimMid: Color = Color(0xCC0B0D12)
    val inGameSnapshotScrimBottom: Color = Color(0xE80B0D12)
    val inGameFallbackTint: Color = Color(0xFF0B0D12)
    const val inGameFallbackFillAlpha: Float = 0.72f

    /** Off switches on the in-game glass: a lighter thumb and a thin light rim, not a dark blob. */
    val switchTrackUnchecked: Color = Color.White.copy(alpha = 0.10f)
    val switchBorderUnchecked: Color = Color.White.copy(alpha = 0.45f)
    val switchThumbUnchecked: Color = Color.White.copy(alpha = 0.85f)

    /** Fade under the floating portrait header: scrolled content dissolves instead of hitting the title. */
    val headerScrimHeight: Dp = 96.dp
    val headerScrimTop: Color = Color(0xE60B0D12)
    val headerScrimMid: Color = Color(0xB80B0D12)
    val headerScrimBottom: Color = Color(0x000B0D12)
}
