package com.winlator.cmod.ui.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import java.util.Random

val LocalInGameOverlay = staticCompositionLocalOf { false }

/**
 * A matte in-game panel: one static fill, one cached grain tile, a soft vertical shade, a thin
 * gradient rim and a top-left highlight. No frame capture, blur, shader or per-frame allocation is
 * involved; only the tiny 128 x 128 grain bitmap is generated once.
 */
@Composable
fun InGameMatteSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassTokens.cornerRadius),
    tint: Color = GlassTokens.inGameMatteTint,
    fillAlpha: Float = GlassTokens.inGameMatteFillAlpha,
    content: @Composable BoxScope.() -> Unit
) {
    val grain = remember {
        ShaderBrush(
            BitmapShader(
                createGrainTile(GlassTokens.inGameMatteGrainTilePx),
                Shader.TileMode.REPEAT,
                Shader.TileMode.REPEAT
            )
        )
    }
    Box(
        modifier
            .clip(shape)
            .drawWithCache {
                val shade = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = GlassTokens.inGameMatteGradientTopAlpha),
                        Color.Transparent,
                        Color.Black.copy(alpha = GlassTokens.inGameMatteGradientBottomAlpha)
                    )
                )
                val highlight = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = GlassTokens.inGameMatteHighlightAlpha),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.32f
                )
                val rimWidth = 1.dp.toPx()
                val topRim = Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = GlassTokens.inGameMatteBorderTopAlpha),
                        Color.White.copy(alpha = GlassTokens.inGameMatteBorderSideAlpha),
                        Color.Transparent
                    )
                )
                val sideRim = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = GlassTokens.inGameMatteBorderTopAlpha * 0.82f),
                        Color.White.copy(alpha = GlassTokens.inGameMatteBorderSideAlpha * 0.65f),
                        Color.Transparent
                    )
                )
                onDrawBehind {
                    drawRect(tint.copy(alpha = fillAlpha))
                    drawRect(brush = grain, alpha = GlassTokens.inGameMatteGrainAlpha)
                    drawRect(brush = shade)
                    drawRect(brush = highlight)
                    drawRect(brush = topRim, size = Size(size.width, rimWidth))
                    drawRect(brush = sideRim, size = Size(rimWidth, size.height))
                }
            }
            .border(
                BorderStroke(
                    GlassTokens.borderWidth,
                    Brush.linearGradient(
                        0.0f to Color.White.copy(alpha = GlassTokens.inGameMatteBorderTopAlpha),
                        0.45f to Color.White.copy(alpha = GlassTokens.inGameMatteBorderSideAlpha),
                        1.0f to Color.White.copy(alpha = GlassTokens.inGameMatteBorderBottomAlpha)
                    )
                ),
                shape
            ),
        content = content
    )
}

private fun createGrainTile(size: Int): Bitmap {
    val side = size.coerceAtLeast(8)
    val random = Random(0x51A7E)
    val pixels = IntArray(side * side)
    for (i in pixels.indices) {
        val alpha = random.nextInt(256)
        pixels[i] = (alpha shl 24) or 0x00FFFFFF
    }
    return Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, side, 0, 0, side, side)
    }
}
