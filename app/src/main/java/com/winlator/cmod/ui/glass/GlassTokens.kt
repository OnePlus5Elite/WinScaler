package com.winlator.cmod.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassTokens {
    const val PREF_LIQUID_GLASS = "winlator_liquid_glass"
    const val PREF_GLASS_SIMPLE = "winlator_glass_simple"

    val blurRadius: Dp = 24.dp
    val blurRadiusSimple: Dp = 18.dp

    val fillAlpha: Float = 0.11f
    val fillAlphaStrong: Float = 0.16f
    val fillAlphaSimple: Float = 0.14f

    val borderWidth: Dp = 1.dp
    val borderAlphaTop: Float = 0.55f
    val borderAlphaBottom: Float = 0.10f

    val highlightAlpha: Float = 0.22f
    val innerShadowAlpha: Float = 0.18f

    val refractionStrength: Float = 18f
    val refractionEdge: Float = 28f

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
}
