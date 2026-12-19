package com.winlator.cmod.ui.glass

import android.content.Context
import android.content.res.Configuration
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.view.View
import org.intellij.lang.annotations.Language
import kotlin.math.abs

/**
 * Refracts the backdrop only inside the floating portrait selection capsule. The capsule rect is
 * the same rect the navigation draws, so the lens and the selection indicator can never drift
 * apart. The shader samples are clamped to that rect: no full-width bands and no edge repeats.
 * API < 33 and the simplified mode keep the plain tinted capsule from [WinZBottomNavigationView].
 */
class NavigationBlur(
    private val context: Context,
    private val container: View,
    private val bottomBar: View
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
    private var lensHalfWidth = 0f
    private var lensHalfHeight = 0f
    private var lensScale = GlassTokens.navLensScale
    private var lensDispersionPx = GlassTokens.navLensDispersionPx
    private var lensFeatherPx = GlassTokens.navLensFeatherPx
    private var lensActive = false
    private var effectApplied = false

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
    fun setLens(x: Float, y: Float, halfWidth: Float, halfHeight: Float, active: Boolean) {
        setLens(x, y, halfWidth, halfHeight, active, GlassTokens.navLensScale, GlassTokens.navLensDispersionPx, GlassTokens.navLensFeatherPx)
    }

    fun setLens(
        x: Float,
        y: Float,
        halfWidth: Float,
        halfHeight: Float,
        active: Boolean,
        scale: Float,
        dispersionPx: Float,
        featherPx: Float
    ) {
        val changed = active != lensActive ||
            abs(x - lensLocalX) > 0.05f ||
            abs(y - lensLocalY) > 0.05f ||
            abs(halfWidth - lensHalfWidth) > 0.05f ||
            abs(halfHeight - lensHalfHeight) > 0.05f ||
            abs(scale - lensScale) > 0.003f ||
            abs(dispersionPx - lensDispersionPx) > 0.02f ||
            abs(featherPx - lensFeatherPx) > 0.02f
        if (!changed) return
        lensLocalX = x
        lensLocalY = y
        lensHalfWidth = halfWidth
        lensHalfHeight = halfHeight
        lensScale = scale
        lensDispersionPx = dispersionPx
        lensFeatherPx = featherPx
        lensActive = active
        if (!active || GlassMotion.autoReduced) clearEffect() else apply()
    }

    fun clearLens() {
        if (!lensActive) return
        lensActive = false
        clearEffect()
    }

    fun detach() {
        container.removeOnLayoutChangeListener(layoutListener)
        clearEffect()
    }

    private fun clearEffect() {
        if (effectApplied) {
            container.setRenderEffect(null)
            effectApplied = false
        }
    }

    private fun apply() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || shader == null) {
            clearEffect()
            return
        }
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (!GlassTokens.navLensShaderEnabled) {
            clearEffect()
            return
        }
        if (!lensActive || lensHalfWidth <= 0f || lensHalfHeight <= 0f || landscape ||
            bottomBar.visibility != View.VISIBLE ||
            !GlassPrefs.isEnabled(context) || GlassMotion.autoReduced) {
            clearEffect()
            return
        }
        val width = container.width
        val height = container.height
        if (width <= 0 || height <= 0) {
            clearEffect()
            return
        }

        val barLocation = IntArray(2)
        val containerLocation = IntArray(2)
        bottomBar.getLocationOnScreen(barLocation)
        container.getLocationOnScreen(containerLocation)
        val cx = barLocation[0] - containerLocation[0] + lensLocalX
        val cy = barLocation[1] - containerLocation[1] + lensLocalY
        try {
            shader.setFloatUniform("size", width.toFloat(), height.toFloat())
            shader.setFloatUniform("lensCenter", cx, cy)
            shader.setFloatUniform("lensHalf", lensHalfWidth, lensHalfHeight)
            shader.setFloatUniform("lensScale", lensScale)
            shader.setFloatUniform("lensDispersion", lensDispersionPx * density)
            shader.setFloatUniform("lensFeather", lensFeatherPx * density)
            if (!effectApplied) {
                container.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "content"))
                effectApplied = true
            }
            container.invalidate()
        } catch (t: Throwable) {
            clearEffect()
        }
    }

    private companion object {
        @Language("AGSL")
        const val SHADER = """
uniform shader content;
uniform float2 size;
uniform float2 lensCenter;
uniform float2 lensHalf;
uniform float lensScale;
uniform float lensDispersion;
uniform float lensFeather;

float sdCapsule(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - halfSize + radius;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
}

half4 main(float2 coord) {
    float4 base = float4(content.eval(clamp(coord, float2(0.5), size - 0.5)));
    float radius = min(lensHalf.x, lensHalf.y);
    float d = sdCapsule(coord - lensCenter, lensHalf, radius);
    float mask = 1.0 - smoothstep(-lensFeather, lensFeather, d);
    if (mask <= 0.001) return half4(base);

    float2 local = coord - lensCenter;
    float2 edge = max(lensHalf - abs(local), float2(0.0));
    float edgeDistance = min(edge.x, edge.y);
    float edgeFactor = 1.0 - smoothstep(4.0, lensFeather + 4.0, edgeDistance);
    // The middle stays almost neutral; the iPhone-like bend appears mainly in the rim.
    float rimFactor = edgeFactor * edgeFactor;
    float2 sourceHalf = max(lensHalf - float2(lensFeather), float2(0.0));
    float2 uv = clamp(lensCenter + local / mix(1.0, lensScale, rimFactor),
        lensCenter - sourceHalf, lensCenter + sourceHalf);
    float4 lens = float4(content.eval(uv));
    float2 dir = normalize(local + float2(0.0001));
    float2 dispersion = dir * lensDispersion * rimFactor2 * mask;
    lens.r = content.eval(clamp(uv + dispersion,
        lensCenter - sourceHalf, lensCenter + sourceHalf)).r;
    lens.b = content.eval(clamp(uv - dispersion,
        lensCenter - sourceHalf, lensCenter + sourceHalf)).b;

    float4 outColor = mix(base, lens, mask);
    float rim = smoothstep(-lensFeather * 2.0, 0.0, d) *
        (1.0 - smoothstep(0.0, lensFeather, d));
    outColor.rgb += float3(0.12, 0.16, 0.22) * rim * (0.35 + 0.55 * motion);
    return half4(outColor);
}
"""
    }
}
