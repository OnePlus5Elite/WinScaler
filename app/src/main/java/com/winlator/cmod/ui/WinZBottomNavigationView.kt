package com.winlator.cmod.ui

import android.animation.ValueAnimator
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.OvershootInterpolator
import kotlin.math.abs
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
import com.winlator.cmod.ui.glass.GlassMotion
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
    private val capsuleSheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val capsuleInnerShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val capsuleChromaticPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var morphFromCenter = Float.NaN
    private var morphToCenter = Float.NaN
    private var morphProgress = 1f
    private var morphAnimator: ValueAnimator? = null
    private var dragCenter = Float.NaN
    private var dragging = false
    private var trackingTouch = false
    private var downX = 0f
    private var downY = 0f
    private var velocityTracker: VelocityTracker? = null
    private var squash = 0f
    private var pressScale = 1f
    private var pressTarget = 1f
    private var lastSelectedId = 0
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    /** Local capsule rect of the lens, consumed by [com.winlator.cmod.ui.glass.NavigationBlur]. */
    fun interface LensListener {
        fun onLens(x: Float, y: Float, halfWidth: Float, halfHeight: Float, active: Boolean)
    }

    var lensListener: LensListener? = null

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
        lensListener?.onLens(0f, 0f, 0f, 0f, false)
        preferences.unregisterOnSharedPreferenceChangeListener(themeListener)
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(windowVisibility: Int) {
        super.onWindowVisibilityChanged(windowVisibility)
        if (windowVisibility == View.VISIBLE) {
            post { restoreForCurrentOrientation() }
        } else {
            lensListener?.onLens(0f, 0f, 0f, 0f, false)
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

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!GlassPrefs.isEnabled(context)) return super.dispatchTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            pressTarget = GlassTokens.navLensPressScale
            postInvalidateOnAnimation()
        } else if (ev.actionMasked == MotionEvent.ACTION_UP ||
            ev.actionMasked == MotionEvent.ACTION_CANCEL ||
            ev.actionMasked == MotionEvent.ACTION_POINTER_UP) {
            pressTarget = 1f
            postInvalidateOnAnimation()
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!GlassPrefs.isEnabled(context)) return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                trackingTouch = true
                dragging = false
                downX = ev.x
                downY = ev.y
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain().apply { addMovement(ev) }
            }
            MotionEvent.ACTION_MOVE -> {
                if (trackingTouch && !dragging) {
                    velocityTracker?.addMovement(ev)
                    val dx = ev.x - downX
                    val dy = ev.y - downY
                    if (abs(dx) > touchSlop && abs(dx) > abs(dy)) {
                        dragging = true
                        dragCenter = ev.x.coerceIn(firstTabCenter(), lastTabCenter())
                        morphAnimator?.cancel()
                        morphProgress = 1f
                        parent?.requestDisallowInterceptTouchEvent(true)
                        postInvalidateOnAnimation()
                        return true
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                trackingTouch = false
                velocityTracker?.recycle()
                velocityTracker = null
            }
        }
        return false
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (!dragging) return super.onTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(ev)
                dragCenter = ev.x.coerceIn(firstTabCenter(), lastTabCenter())
                velocityTracker?.computeCurrentVelocity(1000)
                val velocity = velocityTracker?.xVelocity ?: 0f
                squash = (abs(velocity) / 12000f).coerceIn(0f, GlassTokens.navLensSquashMax)
                postInvalidateOnAnimation()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                finishDrag(ev.actionMasked == MotionEvent.ACTION_UP)
                return true
            }
        }
        return true
    }

    private fun finishDrag(fromGesture: Boolean) {
        val center = if (dragCenter.isNaN()) firstTabCenter() else dragCenter
        val target = nearestTab(center)
        dragging = false
        trackingTouch = false
        pressTarget = 1f
        velocityTracker?.recycle()
        velocityTracker = null
        if (target != null) {
            if (target.first != selectedItemId) {
                selectedItemId = target.first
            }
            startMorph(center, target.second)
        } else {
            startMorph(center, morphToCenter.takeIf { !it.isNaN() } ?: center)
        }
        dragCenter = Float.NaN
        if (fromGesture) squash = 0f
        postInvalidateOnAnimation()
    }

    private fun firstTabCenter(): Float = tabCenters().firstOrNull()?.second ?: (width * 0.125f)
    private fun lastTabCenter(): Float = tabCenters().lastOrNull()?.second ?: (width * 0.875f)

    private fun nearestTab(x: Float): Pair<Int, Float>? =
        tabCenters().minByOrNull { abs(it.second - x) }

    private fun tabCenters(): List<Pair<Int, Float>> {
        val centers = ArrayList<Pair<Int, Float>>(5)
        val bounds = Rect()
        for (i in 0 until menu.size()) {
            val item = menu.getItem(i)
            if (!item.isVisible) continue
            val itemView = findViewById<View>(item.itemId) ?: continue
            if (itemView.visibility != View.VISIBLE || itemView.width == 0) continue
            itemView.getDrawingRect(bounds)
            offsetDescendantRectToMyCoords(itemView, bounds)
            centers += item.itemId to bounds.exactCenterX()
        }
        return centers
    }

    private fun startMorph(from: Float, to: Float) {
        morphFromCenter = from
        morphToCenter = to
        morphProgress = 0f
        morphAnimator?.cancel()
        morphAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = GlassTokens.navLensDurationMs
            interpolator = OvershootInterpolator(GlassTokens.navLensOvershootTension)
            addUpdateListener {
                morphProgress = it.animatedValue as Float
                postInvalidateOnAnimation()
            }
            start()
        }
    }

    private fun refreshPalette() {
        val rawPrimary = WinlatorLegacyTheme.primary(context)
        val glass = GlassPrefs.isEnabled(context)
        if (!glass) lensListener?.onLens(0f, 0f, 0f, 0f, false)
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
        // The panel is a floating 8–12% glass plate; the blur under it comes from NavigationBlur.
        // On API < 33 there is no RuntimeShader, so the fallback plate stays readable.
        val glassLive = glass && Build.VERSION.SDK_INT >= 33 && !GlassPrefs.isSimple(context) &&
            !GlassMotion.autoReduced
        val topFill = when {
            glassLive -> ColorUtils.setAlphaComponent(GlassTokens.navGlassTint, GlassTokens.navGlassFillTopAlpha)
            glass -> ColorUtils.setAlphaComponent(GlassTokens.navGlassTint, GlassTokens.navGlassFallbackAlpha)
            light -> ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), 176)
            else -> ColorUtils.setAlphaComponent(background, 198)
        }
        val bottomFill = when {
            glassLive -> ColorUtils.setAlphaComponent(GlassTokens.navGlassTint, GlassTokens.navGlassFillBottomAlpha)
            glass -> ColorUtils.setAlphaComponent(GlassTokens.navGlassTint, GlassTokens.navGlassFallbackAlpha)
            light -> ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), 132)
            else -> ColorUtils.setAlphaComponent(background, 226)
        }
        panelBackground.colors = intArrayOf(topFill, bottomFill)
        panelBackground.setStroke(
            Math.max(1, (NavigationOutlineWidth.value * density).toInt()),
            ColorUtils.setAlphaComponent(if (light) 0xFF111111.toInt() else 0xFFFFFFFF.toInt(),
                if (glass) GlassTokens.navRimAlpha else 46)
        )
        iconHighlightPaint.color = ColorUtils.setAlphaComponent(
            primary, (255 * NavigationIconHighlightAlpha).toInt()
        )
        capsuleFillPaint.color = ColorUtils.setAlphaComponent(primary, 38)
        capsuleStrokePaint.color = ColorUtils.setAlphaComponent(
            if (light) 0xFF111111.toInt() else 0xFFFFFFFF.toInt(), 70
        )
        capsuleHighlightPaint.color = ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), GlassTokens.navLensHighlightAlpha)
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
        if (item.visibility != View.VISIBLE || item.width == 0) return
        item.getDrawingRect(iconBounds)
        offsetDescendantRectToMyCoords(item, iconBounds)
        val targetHalfWidth = minOf(NavigationIconHighlightWidth.value * density, item.width - 8f * density) / 2f
        if (targetHalfWidth <= 0f) return
        val targetX = iconBounds.exactCenterX()
        if (!dragging && (morphToCenter.isNaN() || abs(morphToCenter - targetX) > 0.5f)) {
            startMorph(if (morphToCenter.isNaN()) targetX else morphToCenter, targetX)
        }
        if (lastSelectedId != selectedItemId) {
            if (lastSelectedId != 0 && GlassPrefs.isEnabled(context)) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            lastSelectedId = selectedItemId
        }
        val t = morphProgress.coerceIn(0f, 1.12f)
        val x = if (dragging && !dragCenter.isNaN()) dragCenter
            else morphFromCenter + (morphToCenter - morphFromCenter) * t
        if (abs(pressScale - pressTarget) > 0.002f) {
            pressScale += (pressTarget - pressScale) * 0.22f
            postInvalidateOnAnimation()
        } else {
            pressScale = pressTarget
        }
        if (!dragging && abs(squash) > 0.002f) {
            squash *= 0.82f
            postInvalidateOnAnimation()
        } else if (!dragging) {
            squash = 0f
        }
        val spring = 0.74f + 0.26f * t
        val halfWidth = targetHalfWidth * spring * (1f + squash) * pressScale
        val halfHeight = NavigationIconHighlightHeight.value * density * 0.5f * spring *
            (1f - squash * 0.5f) * pressScale
        val y = iconBounds.exactCenterY()
        val left = x - halfWidth
        val top = y - halfHeight
        val right = x + halfWidth
        val bottom = y + halfHeight
        val rawPrimary = WinlatorLegacyTheme.primary(context)
        val glass = GlassPrefs.isEnabled(context)
        val simple = glass && GlassPrefs.isSimple(context)
        val primary = if (glass && ColorUtils.calculateLuminance(rawPrimary) < 0.35)
            0xFFFFFFFF.toInt() else rawPrimary
        val light = !glass && ColorUtils.calculateLuminance(WinlatorLegacyTheme.background(context)) > 0.55
        val lightRim = if (light) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
        lensListener?.onLens(
            x, y, halfWidth, halfHeight,
            glass && !simple && !GlassMotion.autoReduced && Build.VERSION.SDK_INT >= 33
        )

        capsuleFillPaint.shader = LinearGradient(
            left, top, right, bottom,
            intArrayOf(
                ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(),
                    if (glass) GlassTokens.navLensFillWhiteAlpha else 58),
                ColorUtils.setAlphaComponent(primary,
                    if (glass) GlassTokens.navLensFillTintAlpha else 54),
                ColorUtils.setAlphaComponent(primary, if (glass) 6 else 18)
            ), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(left, top, right, bottom, halfHeight, halfHeight, capsuleFillPaint)
        if (glass) {
            capsuleSheenPaint.shader = RadialGradient(
                x, top + halfHeight * 0.34f, maxOf(halfHeight * 2.1f, 1f),
                intArrayOf(
                    ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), GlassTokens.navLensSheenAlpha),
                    ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), GlassTokens.navLensSheenAlpha / 4),
                    Color.TRANSPARENT
                ), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(left, top, right, bottom, halfHeight, halfHeight, capsuleSheenPaint)
            capsuleInnerShadowPaint.strokeWidth = Math.max(1f, 1.4f * density)
            capsuleInnerShadowPaint.shader = LinearGradient(
                left, bottom, left, top,
                intArrayOf(
                    ColorUtils.setAlphaComponent(0xFF000000.toInt(), GlassTokens.navLensInnerShadowAlpha),
                    Color.TRANSPARENT
                ), floatArrayOf(0f, 0.72f), Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(left, top, right, bottom, halfHeight, halfHeight, capsuleInnerShadowPaint)
            capsuleChromaticPaint.strokeWidth = Math.max(1f, 1.2f * density)
            capsuleChromaticPaint.shader = LinearGradient(
                left, top, right, bottom,
                intArrayOf(
                    ColorUtils.setAlphaComponent(0xFF74E7FF.toInt(), GlassTokens.navLensChromaticAlpha),
                    Color.TRANSPARENT,
                    ColorUtils.setAlphaComponent(0xFFFF78D0.toInt(), GlassTokens.navLensChromaticAlpha)
                ), floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(left, top, right, bottom, halfHeight, halfHeight, capsuleChromaticPaint)
        }
        capsuleStrokePaint.strokeWidth = Math.max(1f, 1.1f * density)
        capsuleStrokePaint.shader = LinearGradient(
            left, top, right, bottom,
            intArrayOf(
                ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), GlassTokens.navLensRimAlpha),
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
