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
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min
import org.intellij.lang.annotations.Language

@Language("AGSL")
private const val REFRACTION_SHADER = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float strength;
uniform float edge;
uniform float saturation;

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
        // Edge profile: max at boundary, fades to center over `edge` (like blurred alpha lighting).
        float k = 1.0 - smoothstep(0.0, edge, distToEdge);
        // SDF normal (gradient) gives displacement direction (X/Y like R/G channels).
        float2 grad = sign(p) * max(abs(p) - (halfSize - radius), float2(0.0));
        float gl = length(grad);
        float2 dir = gl > 0.001 ? (grad / gl) : normalize(p + float2(0.0001, 0.0001));
        float falloff = k * k;
        // Displace inward toward center, capped to keep sampling inside the element.
        uv = coord - dir * falloff * strength;
        uv = clamp(uv, float2(1.0), size - 1.0);
    }
    half4 c = content.eval(clamp(uv, float2(0.5), size - 0.5));
    // Saturation boost (web reference: 1.4).
    float luma = dot(c.rgb, half3(0.2126, 0.7152, 0.0722));
    c.rgb = clamp(mix(half3(luma), c.rgb, saturation), 0.0, 1.0);
    return c;
}
"""

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassTokens.cornerRadius),
    enabled: Boolean = GlassPrefs.enabled(),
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
    val effectiveSimple = reduced
    // Position read without recomposition on scroll: updated in layout callback, read in draw phase.
    val posHolder = remember { floatArrayOf(0f, 0f) }
    var sizePx by remember { mutableStateOf(Size.Zero) }
    val blurPx: Float = with(density) {
        (if (effectiveSimple) GlassTokens.blurRadiusReduced else GlassTokens.refractionBlurRadius).toPx()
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
        effectiveSimple -> GlassTokens.fillAlphaReduced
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
            .onGloballyPositioned { coords: LayoutCoordinates ->
                val root = scene?.rootOffset ?: Offset.Zero
                val p = coords.positionInRoot() - root
                posHolder[0] = p.x
                posHolder[1] = p.y
                val nw = coords.size.width.toFloat()
                val nh = coords.size.height.toFloat()
                if (sizePx.width != nw || sizePx.height != nh) sizePx = Size(nw, nh)
            }
            .clip(shape)
            .then(clickMod)
    ) {
        if (enabled && backdrop && !flat && !reduced && scene != null &&
            sizePx.width > 0f && sizePx.height > 0f
        ) {
            val wallLayer = scene.wallLayer
            val backdropModifier = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !effectiveSimple -> {
                    val shader = remember { RuntimeShader(REFRACTION_SHADER) }
                    Modifier.graphicsLayer {
                        val r = min(cornerPx, min(sizePx.width, sizePx.height) / 2f)
                        shader.setFloatUniform("size", sizePx.width, sizePx.height)
                        shader.setFloatUniform("radius", r)
                        shader.setFloatUniform("strength", GlassTokens.refractionStrength)
                        shader.setFloatUniform("edge", edgePx)
                        shader.setFloatUniform("saturation", GlassTokens.refractionSaturation)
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
                    if (wallLayer != null && rootSize != null && rootSize.width > 0 && rootSize.height > 0) {
                        // Sample the shared wall layer (drawn once per frame) at this element's position.
                        Box(
                            Modifier
                                .fillMaxSize()
                                .drawWithContent {
                                    val px = posHolder[0]
                                    val py = posHolder[1]
                                    drawContext.canvas.save()
                                    drawContext.canvas.translate(-px, -py)
                                    drawLayer(wallLayer)
                                    drawContext.canvas.restore()
                                }
                        )
                    } else {
                        // Fallback: draw wall segment directly.
                        Box(
                            backdropSizeMod.graphicsLayer {
                                translationX = -posHolder[0]
                                translationY = -posHolder[1]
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
        }

        Box(
            Modifier
                .matchParentSize()
                .background(if (!enabled) MaterialTheme.colorScheme.surface.copy(alpha = fillAlpha) else tint.copy(alpha = fillAlpha))
        )
        // Dark readability underlay (web ref: linear-gradient rgba(8,14,18,.14) + subtle white top).
        if (enabled) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.06f),
                                Color(0xFF080E12).copy(alpha = GlassTokens.refractionOverlayAlpha)
                            )
                        )
                    )
            )
        }

        if (enabled) {
            // Liquid-glass inner light: top-left highlight and bottom-right shade, like the JS ref.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (flat) GlassTokens.highlightAlpha * 0.45f else GlassTokens.highlightAlpha),
                                Color.Transparent,
                                if (innerShadow && !flat) Color.Black.copy(alpha = GlassTokens.innerShadowAlpha * 0.30f)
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
                // Inner specular edges (liquid glass refraction hint)
                val inset = rimWidth * 1.5f
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(inset, inset),
                    end = Offset(size.width * 0.55f, inset),
                    strokeWidth = rimWidth
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(inset, inset),
                    end = Offset(inset, size.height * 0.45f),
                    strokeWidth = rimWidth
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.10f),
                    start = Offset(size.width - inset, size.height * 0.55f),
                    end = Offset(size.width - inset, size.height - inset),
                    strokeWidth = rimWidth
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.10f),
                    start = Offset(size.width * 0.40f, size.height - inset),
                    end = Offset(size.width - inset, size.height - inset),
                    strokeWidth = rimWidth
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

        if (enabled && !flat) {
            val shadow = Shadow(
                color = Color.Black.copy(alpha = GlassTokens.glassTextShadowAlpha),
                blurRadius = with(LocalDensity.current) { GlassTokens.glassTextShadowBlur.toPx() }
            )
            CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(shadow = shadow)) {
                content()
            }
        } else {
            content()
        }
    }
}
