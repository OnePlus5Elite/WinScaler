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
 * Blurs the screen content only under the floating bottom bar (portrait) or the navigation rail
 * (landscape), so the glass plates over it show the screen itself softened instead of a flat fill.
 * Uses a RuntimeShader over the fragment container; on API < 33 there is no such effect and the
 * plates keep their own opaque fill.
 */
class NavigationBlur(
    private val context: Context,
    private val container: View,
    private val bottomBar: View,
    private val rail: View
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
        if (!GlassPrefs.isEnabled(context)) {
            container.setRenderEffect(null)
            return
        }
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val active = if (landscape) rail.visibility == View.VISIBLE else bottomBar.visibility == View.VISIBLE
        val width = container.width
        val height = container.height
        if (!active || width <= 0 || height <= 0) {
            container.setRenderEffect(null)
            return
        }

        val radius = 30f * density
        val centerX: Float
        val centerY: Float
        val halfW: Float
        val halfH: Float
        if (landscape) {
            val railWidth = context.resources.getDimensionPixelSize(R.dimen.landscape_navigation_width) + (10f * density)
            val band = minOf(railWidth, width.toFloat())
            centerX = width - band / 2f
            centerY = height / 2f
            halfW = band / 2f
            halfH = height / 2f
        } else {
            val barHeight = context.resources.getDimensionPixelSize(R.dimen.bottom_navigation_height)
            val margin = context.resources.getDimensionPixelSize(R.dimen.bottom_navigation_bottom_margin)
            val gap = context.resources.getDimensionPixelSize(R.dimen.bottom_navigation_content_gap)
            val band = minOf(barHeight + margin + gap + (14f * density), height.toFloat())
            centerX = width / 2f
            centerY = height - band / 2f
            halfW = width / 2f
            halfH = band / 2f
        }

        try {
            shader.setFloatUniform("size", width.toFloat(), height.toFloat())
            shader.setFloatUniform("center", centerX, centerY)
            shader.setFloatUniform("halfRect", halfW, halfH)
            shader.setFloatUniform("radius", radius)
            shader.setFloatUniform("blur", 20f * density)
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
uniform float2 center;
uniform float2 halfRect;
uniform float radius;
uniform float blur;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 coord) {
    float d = sdRoundRect(coord - center, halfRect, radius);
    float inside = 1.0 - smoothstep(-2.0, 2.0, d);
    if (inside <= 0.001) return content.eval(coord);
    float4 sum = float4(0.0);
    for (int i = 0; i < 12; i++) {
        float fi = float(i);
        float a = fi * 2.39996323;
        float r = sqrt((fi + 0.5) / 12.0) * blur;
        sum += float4(content.eval(coord + float2(cos(a), sin(a)) * r));
    }
    float4 base = float4(content.eval(coord));
    return half4(mix(base, sum / 12.0, inside));
}
"""
    }
}
