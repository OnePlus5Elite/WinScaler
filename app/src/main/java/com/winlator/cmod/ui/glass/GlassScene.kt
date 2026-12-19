package com.winlator.cmod.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize

class GlassSceneState(
    val cover: ImageBitmap? = null,
    val accent: Color = GlassTokens.tintB
) {
    var rootOffset: Offset by mutableStateOf(Offset.Zero)
    var rootSize: IntSize by mutableStateOf(IntSize.Zero)
    // Shared "wall" layer recorded once per draw and reused by glass surfaces.
    var wallLayer: androidx.compose.ui.graphics.layer.GraphicsLayer? by mutableStateOf(null)
    var wallRecorded: Boolean = false
}

val LocalGlassScene = staticCompositionLocalOf<GlassSceneState?> { null }

@Composable
fun GlassScene(
    modifier: Modifier = Modifier,
    cover: ImageBitmap? = null,
    accent: Color = GlassTokens.tintB,
    content: @Composable BoxScope.() -> Unit
) {
    val state = remember(cover, accent) { GlassSceneState(cover = cover, accent = accent) }
    val wallLayer = rememberGraphicsLayer()
    state.wallLayer = wallLayer
    val motionAllowed = rememberAmbientMotionAllowed()
    val animatedWall = cover == null && motionAllowed
    // Invalidate static snapshot when wall inputs change.
    androidx.compose.runtime.LaunchedEffect(cover, accent, animatedWall, state.rootSize) { state.wallRecorded = false }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned {
                state.rootOffset = it.positionInRoot()
                state.rootSize = it.size
            }
    ) {
        // Draw the wall into a shared layer. Record every frame only while animated; static wall records once.
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (animatedWall || !state.wallRecorded) {
                        wallLayer.record { this@drawWithContent.drawContent() }
                        state.wallRecorded = true
                    }
                    drawLayer(wallLayer)
                }
        ) {
            GlassBackground(Modifier.fillMaxSize(), cover = cover, accent = accent)
        }
        val base = MaterialTheme.colorScheme
        val glassColors = base.copy(
            background = Color(0xFF06070A), onBackground = Color(0xFFF5F5F7),
            surface = Color(0xFF101116), onSurface = Color(0xFFF5F5F7),
            surfaceVariant = Color(0xFF1C1D23), onSurfaceVariant = Color(0xFFA8A9B1),
            outline = Color(0xFF41434D), outlineVariant = Color(0xFF2A2B32),
            surfaceContainerLowest = Color(0xFF08090C), surfaceContainerLow = Color(0xFF0C0E13),
            surfaceContainer = Color(0xFF111318), surfaceContainerHigh = Color(0xFF171A20),
            surfaceContainerHighest = Color(0xFF1D2027),
            inverseSurface = Color(0xFFE6E7EA), inverseOnSurface = Color(0xFF1A1B1F)
        )
        MaterialTheme(colorScheme = glassColors, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
            CompositionLocalProvider(
                LocalContentColor provides glassColors.onBackground,
                LocalGlassScene provides state
            ) {
                content()
            }
        }
    }
}
