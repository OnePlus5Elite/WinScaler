package com.winlator.cmod.ui.greeting

import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.winlator.cmod.R
import com.winlator.cmod.ui.glass.AmbientBlob
import com.winlator.cmod.ui.glass.GlassBackground
import com.winlator.cmod.ui.uiStr
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.min

private val HandwritingFamily = FontFamily(Font(R.font.caveat, weight = FontWeight.Normal))

/** Brand palette for the greeting: WinScaler blue, red and green over the dark glass base. */
private val GreetingPalette = listOf(
    AmbientBlob(Color(0xFF1D4ED8), Color(0xFF3B82F6), 0.16f, 0.22f, 0.82f, 0.10f, 0.07f, 14_000, 0.0f),
    AmbientBlob(Color(0xFFDC2626), Color(0xFFF25555), 0.86f, 0.30f, 0.72f, 0.08f, 0.08f, 18_000, 1.3f),
    AmbientBlob(Color(0xFF16A34A), Color(0xFF34D399), 0.52f, 0.84f, 0.78f, 0.11f, 0.06f, 22_000, 2.1f),
    AmbientBlob(Color(0xFF2563EB), Color(0xFF60A5FA), 0.10f, 0.88f, 0.62f, 0.09f, 0.07f, 17_000, 3.4f),
    AmbientBlob(Color(0xFF059669), Color(0xFF10B981), 0.94f, 0.76f, 0.58f, 0.06f, 0.05f, 21_000, 4.7f)
)

private const val DRAW_MS = 1_800
private const val HOLD_MS = 900L
private const val FADE_IN_MS = 220
private const val FADE_OUT_MS = 420
private const val REDUCED_HOLD_MS = 1_900L
private const val REDUCED_FADE_MS = 320
private const val PROBE_SP = 200f
private const val MAX_WIDTH_FRACTION = 0.82f

/**
 * One-shot handwritten "hello" in the language of the device, cycling through a few languages
 * until the user taps or swipes up. Uses a soft left-to-right mask instead of per-glyph paths so
 * any script stays cheap; scripts missing from the handwritten font use the system face.
 */
@Composable
fun GreetingScreen(onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val words = remember { GreetingLanguages.orderedForSystem(context) }
    val wordCount = words.size
    var index by remember { mutableIntStateOf(0) }
    var drawProgress by remember { mutableFloatStateOf(0f) }
    var visibleAlpha by remember { mutableFloatStateOf(1f) }
    val resumed = rememberAppResumed()
    var finished by remember { mutableStateOf(false) }
    val currentOnContinue by rememberUpdatedState(onContinue)
    val density = LocalDensity.current
    val continueOnce = {
        if (!finished) {
            finished = true
            currentOnContinue()
        }
    }

    LaunchedEffect(resumed, wordCount) {
        if (!resumed || wordCount == 0) return@LaunchedEffect
        val handwritten = ValueAnimator.areAnimatorsEnabled()
        while (isActive && !finished) {
            visibleAlpha = 0f
            drawProgress = 0f
            if (handwritten) {
                fadeTo({ visibleAlpha = it }, 0f, 1f, FADE_IN_MS)
                val start = withFrameNanos { it }
                while (true) {
                    val elapsed = withFrameNanos { it } - start
                    val t = (elapsed / (DRAW_MS * 1_000_000f)).coerceIn(0f, 1f)
                    drawProgress = FastOutSlowInEasing.transform(t)
                    if (t >= 1f) break
                }
                delay(HOLD_MS)
                fadeTo({ visibleAlpha = it }, 1f, 0f, FADE_OUT_MS)
            } else {
                drawProgress = 1f
                fadeTo({ visibleAlpha = it }, 0f, 1f, REDUCED_FADE_MS)
                delay(REDUCED_HOLD_MS)
                fadeTo({ visibleAlpha = it }, 1f, 0f, REDUCED_FADE_MS)
            }
            index = (index + 1) % wordCount
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                val swipeThreshold = 28.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalDy = 0f
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        totalDy += change.position.y - change.previousPosition.y
                        if (change.positionChanged()) change.consume()
                        if (!change.pressed) break
                    }
                    if (totalDy < swipeThreshold) continueOnce()
                }
            }
    ) {
        GlassBackground(
            modifier = Modifier.fillMaxSize(),
            accent = Color(0xFFE11D48),
            palette = GreetingPalette,
            blobAlpha = 0.30f
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.10f),
                    0.55f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.30f)
                )
            )
        )
        GreetingWord(words[index], drawProgress, visibleAlpha)
        Text(
            text = uiStr(R.string.l_greeting_tap_to_continue),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp),
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GreetingWord(word: GreetingWord, progress: Float, alpha: Float) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val layoutDirection = if (word.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val handwriting = word.handwriting
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val layout = remember(word, maxWidthPx) {
            val family = if (handwriting) HandwritingFamily else FontFamily.Default
            val probeStyle = TextStyle(
                fontSize = PROBE_SP.sp,
                fontFamily = family,
                fontWeight = FontWeight.Normal
            )
            val probe = measurer.measure(
                text = word.text,
                style = probeStyle,
                maxLines = 1,
                softWrap = false,
                layoutDirection = layoutDirection
            )
            val fit = if (probe.size.width > 0) {
                min(1f, maxWidthPx * MAX_WIDTH_FRACTION / probe.size.width)
            } else 1f
            val finalSize = (PROBE_SP * fit).coerceAtLeast(28f).sp
            measurer.measure(
                text = word.text,
                style = probeStyle.copy(fontSize = finalSize),
                maxLines = 1,
                softWrap = false,
                layoutDirection = layoutDirection
            )
        }
        Canvas(
            Modifier
                .size(
                    with(density) { layout.size.width.toDp() },
                    with(density) { layout.size.height.toDp() }
                )
        ) {
            drawText(
                textLayoutResult = layout,
                brush = revealBrush(progress, size.width, word.rtl),
                topLeft = Offset.Zero,
                alpha = alpha
            )
        }
    }
}

/** A solid fill with a soft leading edge, so the word looks written from one side. */
private fun revealBrush(progress: Float, width: Float, rtl: Boolean): Brush {
    val ink = Color(0xFFF8FBFF)
    val p = progress.coerceIn(0f, 1f)
    val start = if (rtl) Offset(width, 0f) else Offset.Zero
    val end = if (rtl) Offset.Zero else Offset(width, 0f)
    if (p >= 0.999f) {
        return Brush.linearGradient(listOf(ink, ink), start = start, end = end)
    }
    val feather = 0.14f
    val stops = arrayOf(
        0f to ink,
        (p - feather).coerceAtLeast(0f) to ink,
        p to ink.copy(alpha = 0f),
        1f to ink.copy(alpha = 0f)
    )
    return Brush.linearGradient(*stops, start = start, end = end)
}

private suspend fun fadeTo(setAlpha: (Float) -> Unit, from: Float, to: Float, durationMs: Int) {
    val start = withFrameNanos { it }
    while (true) {
        val now = withFrameNanos { it }
        val t = ((now - start) / (durationMs * 1_000_000f)).coerceIn(0f, 1f)
        setAlpha(from + (to - from) * FastOutSlowInEasing.transform(t))
        if (t >= 1f) break
    }
}

@Composable
private fun rememberAppResumed(): Boolean {
    val owner = LocalLifecycleOwner.current
    var resumed by remember(owner) {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return resumed
}
