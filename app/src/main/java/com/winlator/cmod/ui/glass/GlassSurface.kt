package com.winlator.cmod.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.intellij.lang.annotations.Language

@Language("AGSL")
private const val REFRACTION_SHADER = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float strength;
uniform float edge;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 p = coord - halfSize;
    float d = sdRoundRect(p, halfSize, radius);
    float2 uv = coord;
    if (d < 0.0) {
        float distToEdge = -d;
        float k = 1.0 - smoothstep(0.0, edge, distToEdge);
        float2 dir = normalize(p + float2(0.0001, 0.0001));
        float falloff = k * k;
        uv = coord - dir * falloff * strength;
    }
    return content.eval(clamp(uv, float2(0.5), size - 0.5));
}
"""

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassTokens.cornerRadius),
    enabled: Boolean = GlassPrefs.enabled(),
    simple: Boolean = GlassPrefs.simple(),
    strong: Boolean = false,
    tint: Color = Color.White,
    /** When false the plate is transparent over what is behind it instead of drawing its own scene. */
    backdrop: Boolean = true,
    /** Overrides the plate fill (0..1); used to give small controls and settings cards one shade. */
    fillAlphaOverride: Float? = null,
    /** In-game matte fill override, for controls that need their own density (idle rail, cards). */
    inGameFillAlpha: Float? = null,
    /** The darker bottom of the inner gradient; off for round plates where it reads as a crescent. */
    innerShadow: Boolean = true,
    /** Cards: one even plate with the rim only, no vertical highlight/inner-shadow gradient. */
    flat: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val scene = LocalGlassScene.current
    val density = LocalDensity.current
    val reduced = GlassMotion.autoReduced
    val effectiveSimple = simple || reduced
    var posInRoot by remember { mutableStateOf(Offset.Zero) }
    var sizePx by remember { mutableStateOf(Size.Zero) }
    val blurPx: Float = with(density) {
        (if (effectiveSimple) GlassTokens.blurRadiusSimple else GlassTokens.blurRadius).toPx()
    }
    val cornerPx: Float = with(density) { GlassTokens.cornerRadius.toPx() }
    val edgePx: Float = GlassTokens.refractionEdge * density.density
    // The backdrop is drawn at scene size and shifted to this plate's place, so the shifted
    // copy always covers the whole plate (a plate-sized copy left a dark gap at the right edge).
    val rootSize = scene?.rootSize
    val backdropSizeMod = if (rootSize != null && rootSize.width > 0 && rootSize.height > 0)
        // A hair larger than the scene so px↔dp rounding can never leave a seam at an edge.
        with(density) { Modifier.requiredSize(rootSize.width.toDp() + 1.dp, rootSize.height.toDp() + 1.dp) }
    else Modifier.fillMaxSize()

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) GlassTokens.pressScale else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "glassPress"
    )
    // The sheen only spreads over the small glass controls; cards stay an even static plate.
    val sheen by animateFloatAsState(
        targetValue = if (pressed && onClick != null && enabled && !flat) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "glassSheen"
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
    } else Modifier

    val fillAlpha = fillAlphaOverride ?: when {
        !enabled -> 0.92f
        strong -> GlassTokens.fillAlphaStrong
        effectiveSimple -> GlassTokens.fillAlphaSimple
        else -> GlassTokens.fillAlpha
    }

    if (LocalInGameOverlay.current && enabled) {
        val matteAlpha = inGameFillAlpha ?: when {
            strong -> GlassTokens.inGameMatteStrongFillAlpha
            flat && fillAlphaOverride == null -> GlassTokens.inGameMatteCardFillAlpha
            else -> GlassTokens.inGameMatteControlFillAlpha
        }
        InGameMatteSurface(
            modifier = modifier.then(clickMod),
            shape = shape,
            fillAlpha = matteAlpha,
            content = content
        )
        return
    }

    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .onGloballyPositioned {
                val root = scene?.rootOffset ?: Offset.Zero
                posInRoot = it.positionInRoot() - root
                sizePx = Size(it.size.width.toFloat(), it.size.height.toFloat())
            }
            .clip(shape)
            .then(clickMod)
    ) {
        if (enabled && backdrop && !flat && !reduced && scene != null &&
            sizePx.width > 0f && sizePx.height > 0f
        ) {
            val backdropModifier = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !effectiveSimple -> {
                    val shader = remember { RuntimeShader(REFRACTION_SHADER) }
                    Modifier.graphicsLayer {
                        shader.setFloatUniform("size", sizePx.width, sizePx.height)
                        shader.setFloatUniform("radius", cornerPx)
                        shader.setFloatUniform("strength", GlassTokens.refractionStrength)
                        shader.setFloatUniform("edge", edgePx)
                        val blur = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                        val refraction = RenderEffect.createRuntimeShaderEffect(shader, "content")
                        renderEffect = RenderEffect.createChainEffect(refraction, blur).asComposeRenderEffect()
                        clip = true
                        this.shape = shape
                    }
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    Modifier.graphicsLayer {
                        renderEffect = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
                        clip = true
                        this.shape = shape
                    }
                }
                else -> Modifier
            }

            Box(Modifier.matchParentSize().clip(shape)) {
                Box(Modifier.matchParentSize().then(backdropModifier)) {
                    Box(
                        backdropSizeMod.graphicsLayer {
                            translationX = -posInRoot.x
                            translationY = -posInRoot.y
                        }
                    ) {
                        GlassBackground(
                            modifier = Modifier.fillMaxSize(),
                            cover = scene.cover,
                            accent = scene.accent
                        )
                    }
                }
            }
        }

        Box(
            Modifier
                .matchParentSize()
                .background(if (!enabled) MaterialTheme.colorScheme.surface.copy(alpha = fillAlpha) else tint.copy(alpha = fillAlpha))
        )

        if (enabled && !flat) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = GlassTokens.highlightAlpha),
                                Color.Transparent,
                                if (innerShadow) Color.Black.copy(alpha = GlassTokens.innerShadowAlpha * 0.30f)
                                else Color.Transparent
                            )
                        )
                    )
            )
            if (sheen > 0.001f) {
                Canvas(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = sheen }
                ) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.20f),
                                Color.White.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.28f),
                            radius = maxOf(size.width, size.height) * 0.80f
                        )
                    )
                }
            }
        }

        if (enabled) {
            val rimWidth = with(density) { 1.1.dp.toPx() }
            Canvas(Modifier.matchParentSize()) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = GlassTokens.rimAlphaTop),
                            Color.White.copy(alpha = GlassTokens.rimAlphaSide),
                            Color.Transparent
                        )
                    ),
                    size = Size(size.width, rimWidth)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = GlassTokens.rimAlphaTop * 0.86f),
                            Color.White.copy(alpha = GlassTokens.rimAlphaSide * 0.72f),
                            Color.Transparent
                        )
                    ),
                    size = Size(rimWidth, size.height)
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = GlassTokens.rimAlphaBottom * 0.9f),
                            Color.Black.copy(alpha = GlassTokens.rimAlphaBottom * 1.3f)
                        )
                    ),
                    topLeft = Offset(0f, size.height - rimWidth),
                    size = Size(size.width, rimWidth)
                )
            }
        }

        val borderTop = if (flat) GlassTokens.cardBorderTopAlpha else 0.68f
        val borderSide = if (flat) GlassTokens.cardBorderSideAlpha else 0.24f
        val borderBottom = if (flat) GlassTokens.cardBorderBottomAlpha else GlassTokens.borderAlphaBottom
        Box(
            Modifier
                .matchParentSize()
                .border(
                    BorderStroke(
                        GlassTokens.borderWidth,
                        Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = if (enabled) borderTop else 0.12f),
                            0.45f to Color.White.copy(alpha = if (enabled) borderSide else 0.06f),
                            1.0f to Color.White.copy(alpha = if (enabled) borderBottom else 0.04f)
                        )
                    ),
                    shape
                )
        )

        content()
    }
}
