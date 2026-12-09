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
 * Softens the screen content only under the floating bars and draws the moving lens of the bottom
 * navigation. The shader samples stay clamped inside the viewport, so edges never mirror. API < 33
 * has no RuntimeShader: the plates keep their own rim and highlight, and the lens still slides.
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
    private var lensLocalX = 0f
    private var lensLocalY = 0f
    private var lensRadius = 0f
    private var lensActive = false
    private var lensSet = false
    private var reducedApplied = false

    init {
        container.addOnLayoutChangeListener(layoutListener)
    }

    fun refresh() {
        apply()
    }

    /**
     * Coordinates are local to [bottomBar]; the blur container may sit at a different window
     * offset, so the offset is resolved here rather than in the view.
     */
    fun setLens(x: Float, y: Float, radius: Float, active: Boolean) {
        if (GlassMotion.autoReduced) {
            if (!reducedApplied) {
                reducedApplied = true
                container.setRenderEffect(null)
            }
            return
        }
        if (reducedApplied) {
            reducedApplied = false
            apply()
        }
        lensLocalX = x
        lensLocalY = y
        lensRadius = radius
        lensActive = active
        if (!lensSet) {
            lensSet = true
            apply()
        } else {
            updateLensUniforms()
        }
    }

    fun clearLens() {
        lensActive = false
        updateLensUniforms()
    }

    fun detach() {
        container.removeOnLayoutChangeListener(layoutListener)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) container.setRenderEffect(null)
    }

    private fun apply() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || shader == null) return
        if (!GlassPrefs.isEnabled(context) || GlassMotion.autoReduced) {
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
        var topEdge = -1f
        // The landscape rail is a floating capsule: tinting/blurring a full-height column behind it
        // left a hard-edged strip, so the live backdrop only handles the two full-width bars.
        if (!landscape && bottomBar.visibility == View.VISIBLE) {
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

        if (bottomEdge < 0f && topEdge < 0f) {
            container.setRenderEffect(null)
            return
        }

        try {
            shader.setFloatUniform("size", width.toFloat(), height.toFloat())
            shader.setFloatUniform("blur", GlassTokens.navBlurRadius.value * density)
            shader.setFloatUniform("feather", 24f * density)
            shader.setFloatUniform("bottomEdge", bottomEdge)
            shader.setFloatUniform("topEdge", topEdge)
            shader.setFloatUniform("lensScale", GlassTokens.navLensScale)
            shader.setFloatUniform("lensDispersion", GlassTokens.navLensDispersionPx * density)
            updateLensUniforms()
            container.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "content"))
        } catch (t: Throwable) {
            container.setRenderEffect(null)
        }
    }

    private fun updateLensUniforms() {
        val current = shader ?: return
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val barLocation = IntArray(2)
        val containerLocation = IntArray(2)
        bottomBar.getLocationInWindow(barLocation)
        container.getLocationInWindow(containerLocation)
        val active = lensActive &&
            bottomBar.visibility == View.VISIBLE &&
            !landscape &&
            !GlassPrefs.isSimple(context) &&
            !GlassMotion.autoReduced
        val cx = barLocation[0] - containerLocation[0] + lensLocalX
        val cy = barLocation[1] - containerLocation[1] + lensLocalY
        try {
            current.setFloatUniform("lensCenter", cx.toFloat(), cy.toFloat())
            current.setFloatUniform("lensRadius", lensRadius)
            current.setFloatUniform("lensStrength", if (active && lensRadius > 0f) 1f else 0f)
            container.invalidate()
        } catch (t: Throwable) {
            // The effect is rebuilt on the next refresh if a uniform is rejected.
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
uniform float topEdge;
uniform float2 lensCenter;
uniform float lensRadius;
uniform float lensStrength;
uniform float lensScale;
uniform float lensDispersion;

float mask(float2 coord) {
    float m = 0.0;
    if (bottomEdge >= 0.0) {
        m = max(m, smoothstep(bottomEdge, bottomEdge + feather, coord.y));
    }
    if (topEdge >= 0.0) {
        m = max(m, 1.0 - smoothstep(topEdge - feather, topEdge, coord.y));
    }
    return m;
}

half4 main(float2 coord) {
    float inside = mask(coord);
    float4 base = float4(content.eval(coord));
    if (inside <= 0.001 && lensStrength <= 0.001) return half4(base);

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
    float4 outColor = mix(base, sum / total, inside);

    if (lensStrength > 0.001 && lensRadius > 0.5) {
        float2 d = coord - lensCenter;
        float r = length(d);
        float k = 1.0 - smoothstep(lensRadius * 0.72, lensRadius, r);
        if (k > 0.001) {
            float2 dir = d / max(r, 0.001);
            float2 uv = lensCenter + d / lensScale;
            float bend = pow(k, 3.0) * lensStrength * lensRadius * 0.16;
            uv -= dir * bend;
            uv = clamp(uv, float2(0.5), size - 0.5);
            float4 lens = float4(content.eval(uv));
            float2 dispersion = dir * lensDispersion * k;
            lens.r = content.eval(clamp(uv + dispersion, float2(0.5), size - 0.5)).r;
            lens.b = content.eval(clamp(uv - dispersion, float2(0.5), size - 0.5)).b;
            lens = mix(lens, outColor, k * 0.35);
            outColor = mix(outColor, lens, clamp(k * 1.05, 0.0, 1.0) * lensStrength);
            float rim = smoothstep(lensRadius * 0.72, lensRadius, r) *
                (1.0 - smoothstep(lensRadius, lensRadius + 2.5, r));
            outColor.rgb += float3(0.16, 0.20, 0.24) * rim * lensStrength;
        }
    }
    return half4(outColor);
}
"""
    }
}
