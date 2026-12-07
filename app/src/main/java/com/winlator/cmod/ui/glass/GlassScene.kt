package com.winlator.cmod.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

class GlassSceneState(
    val cover: ImageBitmap? = null,
    val accent: Color = GlassTokens.tintA
) {
    var rootOffset: Offset by mutableStateOf(Offset.Zero)
}

val LocalGlassScene = staticCompositionLocalOf<GlassSceneState?> { null }

@Composable
fun GlassScene(
    modifier: Modifier = Modifier,
    cover: ImageBitmap? = null,
    accent: Color = GlassTokens.tintA,
    content: @Composable BoxScope.() -> Unit
) {
    val state = remember(cover, accent) { GlassSceneState(cover = cover, accent = accent) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { state.rootOffset = it.positionInRoot() }
    ) {
        GlassBackground(Modifier.fillMaxSize(), cover = cover, accent = accent)
        CompositionLocalProvider(LocalGlassScene provides state) {
            content()
        }
    }
}
