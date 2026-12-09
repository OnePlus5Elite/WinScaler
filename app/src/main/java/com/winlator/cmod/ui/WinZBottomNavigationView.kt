package com.winlator.cmod.ui

import android.animation.ValueAnimator
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.winlator.cmod.ui.glass.GlassPrefs
import com.winlator.cmod.ui.glass.GlassTokens
import com.winlator.cmod.ContainersFragment
import com.winlator.cmod.FileManagerFragment
import com.winlator.cmod.InputControlsFragment
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.SettingsFragment
import com.winlator.cmod.ShortcutsFragment
import com.winlator.cmod.store.StoresFragment
import com.winlator.cmod.ui.theme.WinlatorLegacyTheme
import com.winlator.cmod.ui.theme.accentOutlineColor

internal val NavigationOutlineWidth = 1.dp
internal val NavigationIconHighlightWidth = 56.dp
internal val NavigationIconHighlightHeight = 32.dp
internal const val NavigationIconHighlightAlpha = 0.14f
private val NavigationOutlineRadius = 28.dp

@Composable
internal fun bottomNavigationContentInset(): Dp {
    val inset = WinZBottomNavigationView.contentInsetPx(LocalContext.current, LocalConfiguration.current.orientation)
    return with(LocalDensity.current) { inset.toDp() }
}

/**
 * Landscape with Liquid Glass: the navigation rail floats over the screen, so every screen keeps
 * its content clear of the capsule. The legacy (non-glass) layout already narrows the main area.
 */
@Composable
internal fun landscapeRailInset(): Dp {
    val configuration = LocalConfiguration.current
    if (configuration.orientation != Configuration.ORIENTATION_LANDSCAPE) return 0.dp
    if (!GlassPrefs.enabled()) return 0.dp
    val px = LocalContext.current.resources.getDimensionPixelSize(R.dimen.landscape_navigation_width)
    return with(LocalDensity.current) { px.toDp() } + 8.dp
}

class WinZBottomNavigationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = com.google.android.material.R.attr.bottomNavigationStyle
) : BottomNavigationView(context, attrs, defStyleAttr) {

    private val preferences = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
    private val themeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        post { if (isAttachedToWindow) refreshPalette() }
    }
    private val panelBackground = GradientDrawable()
    private val iconBounds = Rect()
    private val iconHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val capsuleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val capsuleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val capsuleHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var morphFromCenter = Float.NaN
    private var morphToCenter = Float.NaN
    private var morphProgress = 1f
    private var morphAnimator: ValueAnimator? = null

    init {
        backgroundTintList = null
        background = panelBackground
        clipToOutline = true
        itemRippleColor = null
        itemBackground = null
        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            view.setPadding(0, 0, 0, 0)
            insets
        }
        setPadding(0, 0, 0, 0)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        preferences.registerOnSharedPreferenceChangeListener(themeListener)
        refreshPalette()
        setPadding(0, 0, 0, 0)
        ViewCompat.requestApplyInsets(this)
        post { restoreForCurrentOrientation() }
    }

    override fun onDetachedFromWindow() {
        preferences.unregisterOnSharedPreferenceChangeListener(themeListener)
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(windowVisibility: Int) {
        super.onWindowVisibilityChanged(windowVisibility)
        if (windowVisibility == View.VISIBLE) {
            post { restoreForCurrentOrientation() }
        }
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus) {
            invalidate()
            post { restoreForCurrentOrientation() }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshPalette()
        post {
            if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
                restoreForCurrentOrientation()
            }
        }
    }

    private fun refreshPalette() {
        val rawPrimary = WinlatorLegacyTheme.primary(context)
        val glass = GlassPrefs.isEnabled(context)
        val primary = if (glass && ColorUtils.calculateLuminance(rawPrimary) < 0.35)
            0xFFFFFFFF.toInt() else rawPrimary
        val density = resources.displayMetrics.density
        val checked = intArrayOf(android.R.attr.state_checked)
        val inactiveColor = if (glass) 0xCCFFFFFF.toInt() else WinlatorLegacyTheme.onSurfaceVariant(context)
        itemIconTintList = ColorStateList(
            arrayOf(checked, intArrayOf()),
            intArrayOf(primary, inactiveColor)
        )
        itemTextColor = ColorStateList.valueOf(inactiveColor)
        panelBackground.cornerRadius = NavigationOutlineRadius.value * density
        val background = WinlatorLegacyTheme.background(context)
        val light = !glass && ColorUtils.calculateLuminance(background) > 0.55
        // The panel floats over the lists: opaque enough that the text scrolling under it can't be
        // read through, while the rim and the capsule keep the frosted-glass look.
        // Live blur is opt-in (it can mirror edge content on some GPUs); the stable fallback is a
        // tinted glass plate over the static scene.
        val glassBlur = glass && GlassPrefs.isLiveBackdrop(context) && Build.VERSION.SDK_INT >= 33
        val topFill = when {
            glassBlur -> ColorUtils.setAlphaComponent(0xFF0B0D12.toInt(), 200)
            glass -> ColorUtils.setAlphaComponent(GlassTokens.navFillTop, GlassTokens.navFillTopAlpha)
            light -> ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), 176)
            else -> ColorUtils.setAlphaComponent(background, 198)
        }
        val bottomFill = when {
            glassBlur -> ColorUtils.setAlphaComponent(0xFF07080C.toInt(), 214)
            glass -> ColorUtils.setAlphaComponent(GlassTokens.navFillBottom, GlassTokens.navFillBottomAlpha)
            light -> ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), 132)
            else -> ColorUtils.setAlphaComponent(background, 226)
        }
        panelBackground.colors = intArrayOf(topFill, bottomFill)
        panelBackground.setStroke(
            Math.max(1, (NavigationOutlineWidth.value * density).toInt()),
            ColorUtils.setAlphaComponent(if (light) 0xFF111111.toInt() else 0xFFFFFFFF.toInt(), 46)
        )
        iconHighlightPaint.color = ColorUtils.setAlphaComponent(
            primary, (255 * NavigationIconHighlightAlpha).toInt()
        )
        capsuleFillPaint.color = ColorUtils.setAlphaComponent(primary, 38)
        capsuleStrokePaint.color = ColorUtils.setAlphaComponent(
            if (light) 0xFF111111.toInt() else 0xFFFFFFFF.toInt(), 70
        )
        capsuleHighlightPaint.color = ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), 150)
        outlinePaint.color = if (glass) ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), 46)
            else accentOutlineColor(WinlatorLegacyTheme.outlineVariant(context), primary)
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        val density = resources.displayMetrics.density
        drawSelectedIconHighlight(canvas, density)
        super.dispatchDraw(canvas)
        outlinePaint.strokeWidth = NavigationOutlineWidth.value * density
        val inset = outlinePaint.strokeWidth / 2f
        val radius = NavigationOutlineRadius.value * density - inset
        canvas.drawRoundRect(inset, inset, width - inset, height - inset, radius, radius, outlinePaint)
    }

    private fun drawSelectedIconHighlight(canvas: Canvas, density: Float) {
        val item = findViewById<View>(selectedItemId) ?: return
        val icon = item.findViewById<View>(com.google.android.material.R.id.navigation_bar_item_icon_view) ?: return
        if (item.visibility != View.VISIBLE || icon.width == 0) return
        icon.getDrawingRect(iconBounds)
        offsetDescendantRectToMyCoords(icon, iconBounds)
        val targetHalfWidth = minOf(NavigationIconHighlightWidth.value * density, item.width - 8f * density) / 2f
        if (targetHalfWidth <= 0f) return
        val targetX = iconBounds.exactCenterX()
        if (morphToCenter.isNaN() || kotlin.math.abs(morphToCenter - targetX) > 0.5f) {
            morphFromCenter = if (morphToCenter.isNaN()) targetX else morphToCenter
            morphToCenter = targetX
            morphAnimator?.cancel()
            morphProgress = 0f
            morphAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 380L
                interpolator = OvershootInterpolator(1.15f)
                addUpdateListener {
                    morphProgress = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
        val t = morphProgress.coerceIn(0f, 1.12f)
        val x = morphFromCenter + (morphToCenter - morphFromCenter) * t
        val spring = 0.74f + 0.26f * t
        val halfWidth = targetHalfWidth * spring
        val halfHeight = NavigationIconHighlightHeight.value * density * 0.5f * spring
        val y = iconBounds.exactCenterY()
        val left = x - halfWidth
        val top = y - halfHeight
        val right = x + halfWidth
        val bottom = y + halfHeight
        val rawPrimary = WinlatorLegacyTheme.primary(context)
        val glass = GlassPrefs.isEnabled(context)
        val primary = if (glass && ColorUtils.calculateLuminance(rawPrimary) < 0.35)
            0xFFFFFFFF.toInt() else rawPrimary
        val light = !glass && ColorUtils.calculateLuminance(WinlatorLegacyTheme.background(context)) > 0.55
        val lightRim = if (light) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()

        capsuleFillPaint.shader = LinearGradient(
            left, top, right, bottom,
            intArrayOf(
                ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), 58),
                ColorUtils.setAlphaComponent(primary, 54),
                ColorUtils.setAlphaComponent(primary, 18)
            ), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(left, top, right, bottom, halfHeight, halfHeight, capsuleFillPaint)
        capsuleStrokePaint.strokeWidth = Math.max(1f, 1.1f * density)
        capsuleStrokePaint.shader = LinearGradient(
            left, top, right, bottom,
            intArrayOf(
                ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), 172),
                ColorUtils.setAlphaComponent(lightRim, 34)
            ), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(left, top, right, bottom, halfHeight, halfHeight, capsuleStrokePaint)
        capsuleHighlightPaint.strokeWidth = Math.max(1f, 1.15f * density)
        canvas.drawLine(
            left + halfHeight * 0.55f, top + capsuleHighlightPaint.strokeWidth * 0.55f,
            right - halfHeight * 0.55f, top + capsuleHighlightPaint.strokeWidth * 0.55f,
            capsuleHighlightPaint
        )
    }

    private fun restoreForCurrentOrientation() {
        if (resources.configuration.orientation != Configuration.ORIENTATION_PORTRAIT) return
        val activity = context.findMainActivity() ?: return
        val fragments = activity.supportFragmentManager
        if (fragments.findFragmentById(R.id.FLOverlayContainer) != null) return
        val current = fragments.findFragmentById(R.id.FLFragmentContainer)
        val topLevel = current is ShortcutsFragment ||
            current is ContainersFragment ||
            current is InputControlsFragment ||
            current is SettingsFragment ||
            current is StoresFragment ||
            current is FileManagerFragment ||
            current is com.winlator.cmod.bench.BenchFragment
        if (topLevel && visibility != View.VISIBLE) visibility = View.VISIBLE
    }

    companion object {
        /** Space at the end of a scrollable page, so its last item can move above the panel. */
        @JvmStatic
        fun contentInsetPx(context: Context, orientation: Int): Int {
            if (orientation == Configuration.ORIENTATION_LANDSCAPE || context.findMainActivity() == null) return 0
            return with(context.resources) {
                getDimensionPixelSize(R.dimen.bottom_navigation_height) +
                    getDimensionPixelSize(R.dimen.bottom_navigation_bottom_margin) +
                    getDimensionPixelSize(R.dimen.bottom_navigation_content_gap)
            }
        }
    }
}

private tailrec fun Context.findMainActivity(): MainActivity? = when (this) {
    is MainActivity -> this
    is ContextWrapper -> baseContext.findMainActivity()
    else -> null
}
