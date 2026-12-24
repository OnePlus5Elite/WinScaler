package com.winlator.cmod.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

/** Fixed GameHub black canvas: no ambient blobs, gradients, cover blur or animated backdrop. */
@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") cover: ImageBitmap? = null,
    @Suppress("UNUSED_PARAMETER") accent: Color = GlassTokens.tintA
) {
    Box(modifier.fillMaxSize().background(Color(0xFF000000)))
}
