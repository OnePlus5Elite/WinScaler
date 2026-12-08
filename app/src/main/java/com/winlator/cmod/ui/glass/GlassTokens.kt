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

    val scrim: Color = Color(0x33000000)
    val danger: Color = Color(0xFFFF6B6B)

    /** Fade under the floating portrait header: scrolled content dissolves instead of hitting the title. */
    val headerScrimHeight: Dp = 96.dp
    val headerScrimTop: Color = Color(0xE60B0D12)
    val headerScrimMid: Color = Color(0xB80B0D12)
    val headerScrimBottom: Color = Color(0x000B0D12)
}
