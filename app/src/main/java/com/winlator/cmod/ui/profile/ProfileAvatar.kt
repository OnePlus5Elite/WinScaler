package com.winlator.cmod.ui.profile

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ProfileAvatar(
    profile: UserProfile?,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    contentDescription: String? = null
) {
    val customPath = profile?.customAvatarPath
    val bitmap = remember(customPath) {
        customPath?.let { BitmapFactory.decodeFile(it) }
    }
    Box(modifier.size(size).clip(shape), contentAlignment = Alignment.Center) {
        when {
            bitmap != null -> Image(
                bitmap.asImageBitmap(),
                contentDescription,
                Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            profile != null -> BuiltinAvatarArt(
                BuiltinAvatars.byId(profile.builtinAvatarId),
                Modifier.fillMaxSize()
            )

            else -> Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription,
                    Modifier.fillMaxSize(0.54f),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BuiltinAvatarArt(avatar: BuiltinAvatar, modifier: Modifier) {
    Canvas(modifier) {
        drawRect(
            Brush.linearGradient(
                colors = avatar.background,
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = size.minDimension * 0.40f,
            center = center,
            style = Stroke(width = size.minDimension * 0.04f)
        )
        drawAvatarGlyph(avatar.glyph, avatar.ink)
    }
}

private fun DrawScope.drawAvatarGlyph(glyph: AvatarGlyph, ink: Color) {
    val short = size.minDimension
    when (glyph) {
        AvatarGlyph.CIRCLE -> drawCircle(ink, radius = short * 0.25f, center = center)

        AvatarGlyph.TRIANGLE -> drawPath(
            polygonPath(3, 0.29f, -PI.toFloat() / 2f),
            ink
        )

        AvatarGlyph.DIAMOND -> drawPath(polygonPath(4, 0.29f), ink)

        AvatarGlyph.STAR -> drawPath(starPath(5, 0.31f, 0.135f), ink)

        AvatarGlyph.HEXAGON -> drawPath(polygonPath(6, 0.29f, PI.toFloat() / 6f), ink)

        AvatarGlyph.RING -> drawCircle(
            ink,
            radius = short * 0.25f,
            center = center,
            style = Stroke(width = short * 0.085f)
        )

        AvatarGlyph.WAVE -> {
            val path = Path().apply {
                moveTo(size.width * 0.22f, size.height * 0.57f)
                cubicTo(
                    size.width * 0.34f, size.height * 0.32f,
                    size.width * 0.44f, size.height * 0.32f,
                    size.width * 0.52f, size.height * 0.48f
                )
                cubicTo(
                    size.width * 0.60f, size.height * 0.64f,
                    size.width * 0.70f, size.height * 0.64f,
                    size.width * 0.79f, size.height * 0.40f
                )
            }
            drawPath(path, ink, style = Stroke(width = short * 0.085f, cap = StrokeCap.Round))
        }

        AvatarGlyph.CROSS -> {
            val bar = short * 0.16f
            val length = short * 0.54f
            drawRoundRect(
                ink,
                topLeft = Offset(center.x - length / 2f, center.y - bar / 2f),
                size = Size(length, bar),
                cornerRadius = CornerRadius(bar / 2f)
            )
            drawRoundRect(
                ink,
                topLeft = Offset(center.x - bar / 2f, center.y - length / 2f),
                size = Size(bar, length),
                cornerRadius = CornerRadius(bar / 2f)
            )
        }

        AvatarGlyph.BOLT -> {
            val path = Path().apply {
                moveTo(size.width * 0.55f, size.height * 0.20f)
                lineTo(size.width * 0.33f, size.height * 0.54f)
                lineTo(size.width * 0.49f, size.height * 0.54f)
                lineTo(size.width * 0.43f, size.height * 0.81f)
                lineTo(size.width * 0.69f, size.height * 0.45f)
                lineTo(size.width * 0.52f, size.height * 0.45f)
                close()
            }
            drawPath(path, ink)
        }

        AvatarGlyph.ORBIT -> {
            drawCircle(
                ink,
                radius = short * 0.23f,
                center = center,
                style = Stroke(width = short * 0.07f)
            )
            drawCircle(ink, radius = short * 0.07f, center = Offset(center.x + short * 0.23f, center.y))
            drawCircle(
                ink.copy(alpha = 0.72f),
                radius = short * 0.055f,
                center = Offset(center.x - short * 0.17f, center.y + short * 0.17f)
            )
        }
    }
}

private fun DrawScope.polygonPath(sides: Int, radiusFraction: Float, rotation: Float = 0f): Path {
    val path = Path()
    val radius = size.minDimension * radiusFraction
    repeat(sides) { index ->
        val angle = rotation + index * 2f * PI.toFloat() / sides
        val x = center.x + radius * cos(angle)
        val y = center.y + radius * sin(angle)
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.starPath(points: Int, outer: Float, inner: Float): Path {
    val path = Path()
    val outerRadius = size.minDimension * outer
    val innerRadius = size.minDimension * inner
    repeat(points * 2) { index ->
        val radius = if (index % 2 == 0) outerRadius else innerRadius
        val angle = -PI.toFloat() / 2f + index * PI.toFloat() / points
        val x = center.x + radius * cos(angle)
        val y = center.y + radius * sin(angle)
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
