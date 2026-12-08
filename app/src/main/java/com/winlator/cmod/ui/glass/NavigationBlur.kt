package com.winlator.cmod.ui.glass

import android.content.Context
import android.content.res.Configuration
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.view.View
import com.winlator.cmod.R
import org.intellij.lang.annotations.Language

/**
 * Blurs the screen content only under the floating bottom bar (portrait), the navigation rail
 * (landscape) and the floating top bar (portrait), so the glass plates over them show the screen
 * itself softened instead of a flat fill. Uses a RuntimeShader over the fragment container; on
 * API < 33 there is no such effect and the plates keep their own opaque fill.
 */
class NavigationBlur(
    private val context: Context,
    private val container: View,
    private val bottomBar: View,
    private val rail: View,
    private val topBar: View?
) {
    private val density = context.resources.displayMetrics.density
    private val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            RuntimeShader(SHADER)
        } catch (t: Throwable) {
            null
        }
    } else null
    private val layoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> apply() }

    init {
        container.addOnLayoutChangeListener(layoutListener)
    }

    fun refresh() {
        apply()
    }

    fun detach() {
        container.removeOnLayoutChangeListener(layoutListener)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) container.setRenderEffect(null)
    }

    private fun apply() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || shader == null) return
        if (!GlassPrefs.isEnabled(context) || !GlassPrefs.isLiveBackdrop(context)) {
            container.setRenderEffect(null)
            return
        }
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val width = container.width
        val height = container.height
        if (width <= 0 || height <= 0) {
            container.setRenderEffect(null)
            return
        }

        var bottomEdge = -1f
        var rightEdge = -1f
        var topEdge = -1f
        if (landscape) {
            if (rail.visibility == View.VISIBLE) {
                // Full blur under the whole rail column, then a soft fade into the screen content
                // (the old hard cut left a light strip beside the capsule).
                val railWidth = context.resources.getDimensionPixelSize(R.dimen.landscape_navigation_width)
                rightEdge = (width - railWidth - 24f * density).coerceAtLeast(0f)
            }
        } else if (bottomBar.visibility == View.VISIBLE) {
            val barHeight = context.resources.getDimensionPixelSize(R.dimen.bottom_navigation_height)
            val margin = context.resources.getDimensionPixelSize(R.dimen.bottom_navigation_bottom_margin)
            val gap = context.resources.getDimensionPixelSize(R.dimen.bottom_navigation_content_gap)
            val band = minOf(barHeight + margin + gap + (14f * density), height.toFloat())
            bottomEdge = height - band
        }

        if (!landscape && topBar != null && topBar.visibility == View.VISIBLE
                && topBar.parent === container.parent?.parent) {
            val barHeight = if (topBar.height > 0) topBar.height.toFloat()
                else 58f * density
            topEdge = minOf(barHeight, height.toFloat())
        }

        if (bottomEdge < 0f && rightEdge < 0f && topEdge < 0f) {
            container.setRenderEffect(null)
            return
        }

        try {
            shader.setFloatUniform("size", width.toFloat(), height.toFloat())
            shader.setFloatUniform("blur", 20f * density)
            shader.setFloatUniform("feather", 24f * density)
            shader.setFloatUniform("bottomEdge", bottomEdge)
            shader.setFloatUniform("rightEdge", rightEdge)
            shader.setFloatUniform("topEdge", topEdge)
            container.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "content"))
        } catch (t: Throwable) {
            container.setRenderEffect(null)
        }
    }

    private companion object {
        @Language("AGSL")
        const val SHADER = """
uniform shader content;
uniform float2 size;
uniform float blur;
uniform float feather;
uniform float bottomEdge;
uniform float rightEdge;
uniform float topEdge;

float mask(float2 coord) {
    float m = 0.0;
    if (bottomEdge >= 0.0) {
        m = max(m, smoothstep(bottomEdge, bottomEdge + feather, coord.y));
    }
    if (rightEdge >= 0.0) {
        m = max(m, smoothstep(rightEdge, rightEdge + feather, coord.x));
    }
    if (topEdge >= 0.0) {
        m = max(m, 1.0 - smoothstep(topEdge - feather, topEdge, coord.y));
    }
    return m;
}

half4 main(float2 coord) {
    float inside = mask(coord);
    float4 base = float4(content.eval(coord));
    if (inside <= 0.001) return half4(base);

    float sigma = blur * 0.62;
    float step = blur * 0.44;
    float4 sum = float4(0.0);
    float total = 0.0;
    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            float2 offset = float2(float(x), float(y)) * step;
            float weight = exp(-dot(offset, offset) / (2.0 * sigma * sigma));
            float2 sampleCoord = clamp(coord + offset, float2(0.5), size - 0.5);
            sum += float4(content.eval(sampleCoord));
            total += weight;
        }
    }
    return half4(mix(float4(base), sum / total, inside));
}
"""
    }
}
