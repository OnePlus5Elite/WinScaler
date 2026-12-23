package com.winlator.cmod.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassTokens {
    const val PREF_LIQUID_GLASS = "winlator_liquid_glass"
    const val PREF_LIVE_BACKDROP_BLUR = "winlator_live_backdrop_blur"

    /** Live backdrop blur stays off until the tiled/mirrored edge artefacts are ruled out. */
    const val liveBackdropBlur: Boolean = false

    val blurRadius: Dp = 24.dp
    val blurRadiusReduced: Dp = 18.dp

    val fillAlpha: Float = 0.96f
    val fillAlphaStrong: Float = 0.98f
    val fillAlphaReduced: Float = 0.96f

    /** GameHub 7.0.1 card (`kjv.b` -> `tmv.g` #1C1C1E), whatever is behind it. */
    const val cardFillAlpha: Float = 1.0f
    val cardTint: Color = Color(0xFF1C1C1E)

    /** Flat settings cards: GameHub surface1 (#141416, `n0f.q.b`). */
    val flatCardTint: Color = Color(0xFF141416)
    const val flatCardFillAlpha: Float = 1.0f

    /** Small icon plates: GameHub surface3 (#2C2C2E, `n0f.q.d`). */
    const val plateFillAlpha: Float = 1.0f
    val plateTint: Color = Color(0xFF2C2C2E)

    /** Cards: 1 dp `#1CFFFFFF` border (`tmv.k` subtleBorder), no glossy specular rim. */
    val cardBorder: Color = Color(0x1CFFFFFF)
    const val cardBorderTopAlpha: Float = 1.0f
    const val cardBorderSideAlpha: Float = 1.0f
    const val cardBorderBottomAlpha: Float = 1.0f
    const val cardRimAlpha: Float = 1.0f

    val borderWidth: Dp = 1.dp
    val borderAlphaTop: Float = 1.0f
    val borderAlphaBottom: Float = 1.0f

    const val refractionEnabled: Boolean = false
    val highlightAlpha: Float = 0.04f
    val innerShadowAlpha: Float = 0.0f

    /** Refraction (web reference: blur 5, surfaceScale 7, displacement scale 30, saturate 1.4). */
    val refractionBlurRadius: Dp = 5.dp
    val refractionStrength: Float = 15f
    val refractionEdge: Float = 12f
    val refractionSaturation: Float = 1.4f
    /** Readability overlay on top of refracted wall. */
    val refractionOverlayAlpha: Float = 0.16f
    val refractionOverlayTopAlpha: Float = 0.06f
    /** Inner specular rim (web ref: inset 1.5px #fff9, 1px #fff5, 0.5px #fff2). */
    val refractionSpecularTopAlpha: Float = 0.28f
    val refractionSpecularLeftAlpha: Float = 0.18f
    val refractionSpecularBottomAlpha: Float = 0.10f
    val refractionSpecularEdgeAlpha: Float = 0.10f
    /** Soft text shadow for readability on glass (blur ~6dp, black ~50%). */
    val glassTextShadowBlur: Dp = 6.dp
    val glassTextShadowAlpha: Float = 0.50f

    /** Bright, cool glass rim: sharper highlights and a deeper lower edge. */
    val rimAlphaTop: Float = 0.94f
    val rimAlphaSide: Float = 0.58f
    val rimAlphaBottom: Float = 0.28f

    /** GameHub 7.0.1 exact radii: 24 dp dialogs/sheets, 18 dp cards (`kjv.b`, `n1w.a`),
     *  16 dp switch/inner plates (`tw10.z`), 28 dp pill buttons (`jx2`, `vi1`). */
    val cornerRadius: Dp = 24.dp
    val cardRadius: Dp = 18.dp
    val smallRadius: Dp = 16.dp
    val chipRadius: Dp = 28.dp

    val pressScale: Float = 0.985f

    val shadowElevation: Dp = 10.dp

    val tintA: Color = Color(0xFFD2FF30)
    val tintB: Color = Color(0xFFFFFFFF)
    val tintC: Color = Color(0xFFA1A1A6)

    val tintAlpha: Float = 0.18f

    /** The dark base under the ambient blobs, shared by the Compose and XML backdrops. */
    val ambientBase: Color = Color(0xFF0B0C0E)

    /**
     * Reference backdrop: a deep vertical gradient, almost black at the top, saturated navy
     * blue at the bottom. Painted under the ambient blobs on every screen.
     */
    val backdropTop: Color = Color(0xFF0B0C0E)
    val backdropMid: Color = Color(0xFF101114)
    val backdropBottom: Color = Color(0xFF1F1F1F)

    /** Low brightness: the scene must stay a backdrop, not a light source. */
    const val ambientAlpha: Float = 0.10f

    /** Multiplier for all ambient periods; 0.39 makes the drift twice as fast as 0.78. */
    const val ambientSpeedScale: Float = 0.39f

    /** If the animated UI drops below this rate, the background stops and glass loses its shader. */
    const val ambientMinFps: Float = 50f
    const val ambientSlowWindows: Int = 2
    const val ambientFpsWindowNanos: Long = 2_000_000_000L

    /**
     * Wall spots (WinScaler-web #wall proportions/colors): blue #1BA1E4, cyan #55D0FF,
     * violet #8A5CF6, green #33D9A4. Base periods 14–23s, scaled by [ambientSpeedScale];
     * each drifts on a Lissajous curve and breathes. Amplitudes are screen fractions.
     */
    val ambientBlobs: List<AmbientBlob> = listOf(
        AmbientBlob(Color(0xFFD2FF30), Color(0xFF8FE310), 0.18f, 0.22f, 0.72f, 0.10f, 0.07f, 14_000, 0.0f),
        AmbientBlob(Color(0xFF8FE310), Color(0xFFD2FF30), 0.84f, 0.30f, 0.62f, 0.08f, 0.08f, 19_000, 1.3f),
        AmbientBlob(Color(0xFF3A3A3A), Color(0xFF555555), 0.55f, 0.80f, 0.70f, 0.11f, 0.06f, 23_000, 2.1f),
        AmbientBlob(Color(0xFFD2FF30), Color(0xFFE6E6E6), 0.12f, 0.86f, 0.56f, 0.09f, 0.07f, 17_000, 3.4f),
        AmbientBlob(Color(0xFF1F1F1F), Color(0xFF333333), 0.92f, 0.78f, 0.52f, 0.06f, 0.05f, 21_000, 4.7f)
    )

    /** Bottom pill: GameHub `floatingChrome` = surface2 #1C1C1E at 84% (`dgv.a`). */
    val navFillTop: Int = 0xD91C1C1E.toInt()
    val navFillBottom: Int = 0xD91C1C1E.toInt()
    const val navFillTopAlpha: Int = 217
    const val navFillBottomAlpha: Int = 217

    /** Floating nav pill with the live backdrop: GameHub surface2 at 84% + `floatingBorder` #1AFFFFFF. */
    val navGlassTint: Int = 0xFF1C1C1E.toInt()
    const val navGlassFillTopAlpha: Int = 217
    const val navGlassFillBottomAlpha: Int = 217
    const val navGlassFallbackAlpha: Int = 217
    val navBlurRadius: Dp = 22.dp
    const val navRimAlpha: Int = 26

    /** GameHub landscape nav capsule (`p4h.a`): 34 dp tall, 160 dp min width, 7 dp inset in 48 dp slot. */
    val navItemHighlightWidth: Dp = 160.dp
    val navItemHighlightHeight: Dp = 34.dp
    const val navItemSelectedFillTopAlpha: Float = 0.30f
    const val navItemSelectedFillAccentAlpha: Float = 0.22f
    const val navItemSelectedFillBottomAlpha: Float = 0.06f
    const val navItemSelectedBorderAlpha: Float = 0.34f
    const val navItemIdleFillTopAlpha: Float = 0.05f
    const val navItemIdleBorderAlpha: Float = 0.08f
    const val navItemIdleTintAlpha: Float = 0.78f

    /** Legacy (Liquid Glass off) portrait capsule, kept as it was before the glass polish. */
    const val navLegacyFillWhiteAlpha: Int = 58
    const val navLegacyFillTintAlpha: Int = 54
    const val navLegacyFillEndAlpha: Int = 18

    /** iPhone-style active capsule: the selected item is a live refractive lens. */
    const val navLensShaderEnabled: Boolean = true
    const val navLensScale: Float = 1.07f
    const val navLensScaleMoving: Float = 1.28f
    const val navLensPressScale: Float = 1.22f
    /** Shared press motion for the portrait capsule and the landscape rail. */
    const val navPressScale: Float = navLensPressScale
    const val navSpringDampingRatio: Float = 0.65f
    const val navSpringStiffness: Float = 350f
    const val navLensSquashMax: Float = 0.18f
    const val navLensStretchMax: Float = 0.60f
    const val navLensStretchSpeedFactor: Float = 0.0009f
    const val navLensDispersionPx: Float = 1.2f
    const val navLensDispersionMovingPx: Float = 3.2f
    const val navLensFeatherPx: Float = 7f
    const val navLensFeatherMovingPx: Float = 10f
    const val navLensDurationMs: Long = 360L
    const val navLensOvershootTension: Float = 1.0f
    const val navLensSelectScale: Float = 1.20f
    const val navLensSelectHoldMs: Long = 260L
    const val navLensEdgeOverflowDp: Float = 10f
    const val navLensFillWhiteAlpha: Int = 24
    const val navLensFillTintAlpha: Int = 18
    const val navLensSheenAlpha: Int = 64
    const val navLensInnerShadowAlpha: Int = 58
    const val navLensChromaticAlpha: Int = 78
    const val navLensRimAlpha: Int = 164
    const val navLensHighlightAlpha: Int = 138

    val scrim: Color = Color(0x99000000)
    val danger: Color = Color(0xFFF5A524)

    /**
     * In game the menu is over a running GPU: no frame capture, sampling, blur, shader or
     * refraction. The panel is a static matte plate: a dark fill, one cached 128 x 128 grain tile,
     * a soft vertical shade, a thin gradient rim and a top-left highlight. The glass controls on
     * top stay static too; only their normal press feedback remains.
     */
    const val inGameSimplified: Boolean = true
    val inGameMatteTint: Color = Color(0xFF0B0C0E)
    const val inGameMatteFillAlpha: Float = 0.52f
    const val inGameMatteCardFillAlpha: Float = 0.60f
    const val inGameMatteControlFillAlpha: Float = 0.56f
    const val inGameMatteStrongFillAlpha: Float = 0.65f
    const val inGameScrimAlpha: Float = 0.06f
    const val inGameHudFillAlpha: Float = 0.55f
    const val inGameMatteGrainTilePx: Int = 128
    const val inGameMatteGrainAlpha: Float = 0.055f
    const val inGameMatteGradientTopAlpha: Float = 0.06f
    const val inGameMatteGradientBottomAlpha: Float = 0.12f
    const val inGameMatteHighlightAlpha: Float = 0.08f
    const val inGameMatteBorderTopAlpha: Float = 0.30f
    const val inGameMatteBorderSideAlpha: Float = 0.14f
    const val inGameMatteBorderBottomAlpha: Float = 0.05f

    /** Off switches on the in-game glass: a lighter thumb and a thin light rim, not a dark blob. */
    val switchTrackUnchecked: Color = Color.White.copy(alpha = 0.10f)
    val switchBorderUnchecked: Color = Color.White.copy(alpha = 0.45f)
    val switchThumbUnchecked: Color = Color.White.copy(alpha = 0.85f)

    /**
     * Fade under the floating portrait header: solid behind the 58dp bar, then a 24dp soft tail.
     * Content scrolls into it and disappears before it can read through the title.
     */
    val headerScrimHeight: Dp = 82.dp
    const val headerScrimSolidEnd: Float = 0.70f
    val headerScrimTop: Color = Color(0x990B0C0E)
    val headerScrimMid: Color = Color(0x550B0C0E)
    val headerScrimBottom: Color = Color(0x000B0C0E)

    /** Portrait bottom fade: transparent at the top, dense behind the floating nav pill. */
    val bottomScrimHeight: Dp = 132.dp
    const val bottomScrimMidStop: Float = 0.55f
    val bottomScrimTop: Color = Color(0x000B0C0E)
    val bottomScrimMid: Color = Color(0xE60B0C0E)
    val bottomScrimBottom: Color = Color(0xFF0B0C0E)
}

/** One drifting layer of the ambient backdrop. [periodMs] is its base period in milliseconds. */
data class AmbientBlob(
    val colorA: Color,
    val colorB: Color,
    val centerX: Float,
    val centerY: Float,
    val radius: Float,
    val driftX: Float,
    val driftY: Float,
    val periodMs: Int,
    val phase: Float
)

/** The period used on screen after applying [GlassTokens.ambientSpeedScale]. */
val AmbientBlob.motionPeriodMs: Int
    get() = (periodMs * GlassTokens.ambientSpeedScale).toInt()
