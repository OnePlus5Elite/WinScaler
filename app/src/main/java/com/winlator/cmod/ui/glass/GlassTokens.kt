package com.winlator.cmod.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Fixed GameHub 7.0.1 appearance tokens: solid graphite/black surfaces, no blur, refraction,
 * 
 */
object GlassTokens {
    /** GameHub 7.0.1 card (`kjv.b` -> `tmv.g` #1C1C1E). */
    const val cardFillAlpha: Float = 1.0f
    val cardTint: Color = Color(0xFF1C1C1E)

    /** Flat settings cards: GameHub surface1 (#141416, `n0f.q.b`). */
    val flatCardTint: Color = Color(0xFF141416)
    const val flatCardFillAlpha: Float = 1.0f

    /** Small icon plates: GameHub surface3 (#2C2C2E, `n0f.q.d`). */
    const val plateFillAlpha: Float = 1.0f
    val plateTint: Color = Color(0xFF2C2C2E)

    /** GameHub 7.0.1 radii: 24 dp dialogs/sheets, 18 dp cards, 16 dp inner plates, 28 dp pills. */
    val cornerRadius: Dp = 24.dp
    val cardRadius: Dp = 18.dp
    val smallRadius: Dp = 16.dp
    val chipRadius: Dp = 28.dp

    const val pressScale: Float = 0.985f
    val borderWidth: Dp = 1.dp

    /** GameHub subtleBorder (`tmv.k`): #1CFFFFFF, divider: #1FFFFFFF. */
    val cardBorder: Color = Color(0x1CFFFFFF)
    val divider: Color = Color(0x1FFFFFFF)

    val tintA: Color = Color(0xFFD2FF30)
    val tintB: Color = Color(0xFFFFFFFF)
    val tintC: Color = Color(0xFFA1A1A6)
    val danger: Color = Color(0xFFF5A524)
    val scrim: Color = Color(0x99000000)

    /** In-game panels are solid graphite plates too; HUD opacity stays adjustable over the game. */
    const val inGameSimplified: Boolean = true
    val inGameMatteTint: Color = Color(0xFF1C1C1E)
    const val inGameMatteFillAlpha: Float = 1.0f
    const val inGameMatteCardFillAlpha: Float = 1.0f
    const val inGameMatteControlFillAlpha: Float = 1.0f
    const val inGameMatteStrongFillAlpha: Float = 1.0f
    const val inGameScrimAlpha: Float = 0.06f
    const val inGameHudFillAlpha: Float = 0.55f

    /** Switch colours on the in-game panel. */
    val switchTrackUnchecked: Color = Color.White.copy(alpha = 0.10f)
    val switchBorderUnchecked: Color = Color.White.copy(alpha = 0.45f)
    val switchThumbUnchecked: Color = Color.White.copy(alpha = 0.85f)

    val headerScrimHeight: Dp = 82.dp
    val bottomScrimHeight: Dp = 132.dp
}
