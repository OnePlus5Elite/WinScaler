package com.winlator.cmod.ui.glass

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp

@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    cover: ImageBitmap? = null,
    accent: Color = GlassTokens.tintB
) {
    Box(modifier.fillMaxSize().background(Color.Black)) {
        if (cover != null) {
            Image(
                bitmap = cover,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().blur(28.dp),
                contentScale = ContentScale.Crop,
                alpha = 0.55f
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        } else {
            Canvas(Modifier.fillMaxSize()) {
                drawAmbientBlobs(accent)
            }
        }
    }
}

private fun DrawScope.drawAmbientBlobs(accent: Color) {
    val w = size.width
    val h = size.height
    drawRect(Color.Black)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GlassTokens.tintA.copy(alpha = GlassTokens.tintAlpha), Color.Transparent),
            center = Offset(w * 0.18f, h * 0.20f),
            radius = w * 0.75f
        ),
        radius = w * 0.75f,
        center = Offset(w * 0.18f, h * 0.20f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = GlassTokens.tintAlpha * 0.9f), Color.Transparent),
            center = Offset(w * 0.85f, h * 0.35f),
            radius = w * 0.65f
        ),
        radius = w * 0.65f,
        center = Offset(w * 0.85f, h * 0.35f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GlassTokens.tintC.copy(alpha = GlassTokens.tintAlpha * 0.75f), Color.Transparent),
            center = Offset(w * 0.55f, h * 0.82f),
            radius = w * 0.70f
        ),
        radius = w * 0.70f,
        center = Offset(w * 0.55f, h * 0.82f)
    )
}
