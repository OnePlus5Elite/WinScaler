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
    private val capsuleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val capsuleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var lensCenterX = Float.NaN
    private var lensCenterY = Float.NaN
    private var lensTargetX = Float.NaN
    private var lensVelocityX = 0f
    private var lensAnimRunning = false
    private var lastFrameNanos = 0L
    private var dragCenter = Float.NaN
    private var dragging = false
    private var trackingTouch = false
    private var downX = 0f
    private var downY = 0f
    private var velocityTracker: VelocityTracker? = null
    private var stretch = 0f
    private var pressScale = 1f
    private var pressTarget = 1f
    private var selectBoost = 0f
    private var lastSelectedId = 0
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    /** Local capsule rect of the lens, consumed by [com.winlator.cmod.ui.glass.NavigationBlur]. */
    fun interface LensListener {
        fun onLens(x: Float, y: Float, halfWidth: Float, halfHeight: Float, active: Boolean,
                   scale: Float, dispersionPx: Float, featherPx: Float)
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
        lensListener?.onLens(0f, 0f, 0f, 0f, false, GlassTokens.navLensScale, GlassTokens.navLensDispersionPx, GlassTokens.navLensFeatherPx)
        preferences.unregisterOnSharedPreferenceChangeListener(themeListener)
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(windowVisibility: Int) {
        super.onWindowVisibilityChanged(windowVisibility)
        if (windowVisibility == View.VISIBLE) {
            post { restoreForCurrentOrientation() }
        } else {
            lensListener?.onLens(0f, 0f, 0f, 0f, false, GlassTokens.navLensScale, GlassTokens.navLensDispersionPx, GlassTokens.navLensFeatherPx)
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
            pressTarget = GlassTokens.navPressScale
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
                lensCenterX = dragCenter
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
                lensCenterX = dragCenter
                velocityTracker?.computeCurrentVelocity(1000)
                val velocity = velocityTracker?.xVelocity ?: 0f
                stretch = (abs(velocity) * GlassTokens.navLensStretchSpeedFactor).coerceIn(0f, GlassTokens.navLensStretchMax)
                lensVelocityX = velocity
                val hovered = nearestTab(dragCenter)
                if (hovered != null && hovered.first != selectedItemId) {
                    selectedItemId = hovered.first
                }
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
            lensTargetX = target.second
        } else {
            lensTargetX = lensTargetX.takeIf { !it.isNaN() } ?: center
        }
        lensCenterX = center
        dragCenter = Float.NaN
        if (fromGesture) stretch = 0f
        startSpringIfNeeded()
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

    private fun animationsDisabled(): Boolean {
        val scale = android.provider.Settings.Global.getFloat(
            context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        )
        return scale <= 0f
    }

    private fun refreshPalette() {
        val rawPrimary = WinlatorLegacyTheme.primary(context)
        val glass = GlassPrefs.isEnabled(context)
        if (!glass) lensListener?.onLens(0f, 0f, 0f, 0f, false, GlassTokens.navLensScale, GlassTokens.navLensDispersionPx, GlassTokens.navLensFeatherPx)
        val primary = if (glass && ColorUtils.calculateLuminance(rawPrimary) < 0.35)
            0xFFFFFFFF.toInt() else rawPrimary
        val density = resources.displayMetrics.density
        val checked = intArrayOf(android.R.attr.state_checked)
        val inactiveColor = if (glass) {
            ColorUtils.setAlphaComponent(
                0xFFFFFFFF.toInt(), (255 * GlassTokens.navItemIdleTintAlpha).toInt()
            )
        } else WinlatorLegacyTheme.onSurfaceVariant(context)
        val itemColors = ColorStateList(
            arrayOf(checked, intArrayOf()),
            intArrayOf(primary, inactiveColor)
        )
        itemIconTintList = itemColors
        itemTextColor = if (glass) itemColors else ColorStateList.valueOf(inactiveColor)
        itemBackground = null
        itemRippleColor = null
        panelBackground.cornerRadius = NavigationOutlineRadius.value * density
        val background = WinlatorLegacyTheme.background(context)
        val light = !glass && ColorUtils.calculateLuminance(background) > 0.55
        // The panel is a floating glass plate; the drawn capsule is the only selected indicator.
        // On API < 33 or when motion is reduced the fallback plate stays readable.
        val glassLive = glass && Build.VERSION.SDK_INT >= 33 &&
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
        capsuleFillPaint.color = ColorUtils.setAlphaComponent(primary, 38)
        capsuleStrokePaint.color = ColorUtils.setAlphaComponent(
            if (light) 0xFF111111.toInt() else 0xFFFFFFFF.toInt(), 70
        )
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
        applySelectedContentScale()
        val item = findViewById<View>(selectedItemId) ?: return
        if (item.visibility != View.VISIBLE || item.width == 0) return
        if (!itemIconRect(item, iconBounds)) return
        val targetHalfWidth = minOf(
            GlassTokens.navItemHighlightWidth.value * density,
            item.width - 8f * density
        ) / 2f
        if (targetHalfWidth <= 0f) return
        val targetX = iconBounds.exactCenterX()
        val targetY = iconBounds.exactCenterY()
        if (lensCenterX.isNaN()) {
            lensCenterX = targetX
            lensCenterY = targetY
            lensTargetX = targetX
            lensVelocityX = 0f
        }
        if (!dragging) {
            lensTargetX = targetX
            startSpringIfNeeded()
        }
        if (lastSelectedId != selectedItemId) {
            if (lastSelectedId != 0 && GlassPrefs.isEnabled(context)) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            lastSelectedId = selectedItemId
            selectBoost = 1f
            postInvalidateOnAnimation()
        }

        stepLensAnimation()

        val x = if (dragging && !dragCenter.isNaN()) dragCenter else lensCenterX
        val y = if (lensCenterY.isNaN()) targetY else lensCenterY
        lensCenterY = targetY

        val motion = abs(lensVelocityX) * GlassTokens.navLensStretchSpeedFactor
        val moving = dragging || lensAnimRunning || motion > 0.01f
        val targetStretch = if (dragging) {
            (abs(lensVelocityX) * GlassTokens.navLensStretchSpeedFactor).coerceIn(0f, GlassTokens.navLensStretchMax)
        } else {
            motion.coerceIn(0f, GlassTokens.navLensStretchMax)
        }
        val stretchLerp = if (animationsDisabled()) 1f else 0.22f
        stretch += (targetStretch - stretch) * stretchLerp
        if (!moving && abs(stretch) < 0.002f) stretch = 0f

        val pressLerp = if (animationsDisabled()) 1f else 0.25f
        if (abs(pressScale - pressTarget) > 0.002f) {
            pressScale += (pressTarget - pressScale) * pressLerp
            postInvalidateOnAnimation()
        } else {
            pressScale = pressTarget
        }
        val selectLerp = if (animationsDisabled()) 1f else 0.12f
        selectBoost += (0f - selectBoost) * selectLerp
        if (selectBoost < 0.01f) selectBoost = 0f else postInvalidateOnAnimation()

        val boost = 1f + selectBoost * (GlassTokens.navLensSelectScale - 1f)
        val scale = pressScale * boost
        val overflow = GlassTokens.navLensEdgeOverflowDp * density * ((scale - 1f).coerceAtLeast(0f) / 0.25f).coerceIn(0f, 1f)
        val halfWidth = targetHalfWidth * scale * (1f + stretch)
        val halfHeight = (GlassTokens.navItemHighlightHeight.value * density * 0.5f + overflow) * scale * (1f - stretch * 0.35f)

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
        val liveLens = glass && !GlassMotion.autoReduced && Build.VERSION.SDK_INT >= 33
        val lensScale = GlassTokens.navLensScale + (GlassTokens.navLensScaleMoving - GlassTokens.navLensScale) *
            ((stretch / GlassTokens.navLensStretchMax).coerceIn(0f, 1f) * 0.8f + selectBoost * 0.6f).coerceIn(0f, 1f)
        val dispersion = GlassTokens.navLensDispersionPx + (GlassTokens.navLensDispersionMovingPx - GlassTokens.navLensDispersionPx) *
            ((stretch / GlassTokens.navLensStretchMax).coerceIn(0f, 1f) * 0.8f + selectBoost * 0.5f).coerceIn(0f, 1f)
        val feather = GlassTokens.navLensFeatherPx + (GlassTokens.navLensFeatherMovingPx - GlassTokens.navLensFeatherPx) *
            ((stretch / GlassTokens.navLensStretchMax).coerceIn(0f, 1f)).coerceIn(0f, 1f)
        lensListener?.onLens(x, y, halfWidth, halfHeight, liveLens, lensScale, dispersion, feather)

        capsuleFillPaint.shader = LinearGradient(
            left, top, right, bottom,
            intArrayOf(
                ColorUtils.setAlphaComponent(
                    0xFFFFFFFF.toInt(),
                    if (glass) (255 * GlassTokens.navItemSelectedFillTopAlpha).toInt()
                    else GlassTokens.navLegacyFillWhiteAlpha
                ),
                ColorUtils.setAlphaComponent(
                    primary,
                    if (glass) (255 * GlassTokens.navItemSelectedFillAccentAlpha).toInt()
                    else GlassTokens.navLegacyFillTintAlpha
                ),
                ColorUtils.setAlphaComponent(
                    if (glass) 0xFFFFFFFF.toInt() else primary,
                    if (glass) (255 * GlassTokens.navItemSelectedFillBottomAlpha).toInt()
                    else GlassTokens.navLegacyFillEndAlpha
                )
            ), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(left, top, right, bottom, halfHeight, halfHeight, capsuleFillPaint)
        capsuleStrokePaint.strokeWidth = Math.max(1f, 1.1f * density)
        if (glass) {
            capsuleStrokePaint.shader = null
            val borderBoost = ((stretch / GlassTokens.navLensStretchMax).coerceIn(0f, 1f) * 40).toInt()
            capsuleStrokePaint.color = ColorUtils.setAlphaComponent(
                0xFFFFFFFF.toInt(), ((255 * GlassTokens.navItemSelectedBorderAlpha).toInt() + borderBoost).coerceAtMost(220)
            )
        } else {
            capsuleStrokePaint.shader = LinearGradient(
                left, top, right, bottom,
                intArrayOf(
                    ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), GlassTokens.navLensRimAlpha),
                    ColorUtils.setAlphaComponent(lightRim, 34)
                ), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(left, top, right, bottom, halfHeight, halfHeight, capsuleStrokePaint)

        if (dragging || lensAnimRunning || abs(pressScale - pressTarget) > 0.002f || stretch > 0.002f || selectBoost > 0.01f) {
            postInvalidateOnAnimation()
        }
    }

    private fun startSpringIfNeeded() {
        if (dragging) return
        if (lensCenterX.isNaN() || lensTargetX.isNaN()) return
        if (animationsDisabled()) {
            lensCenterX = lensTargetX
            lensVelocityX = 0f
            lensAnimRunning = false
            return
        }
        val dx = lensTargetX - lensCenterX
        if (abs(dx) < 0.5f && abs(lensVelocityX) < 5f) return
        if (!lensAnimRunning) {
            lensAnimRunning = true
            lastFrameNanos = 0L
            postInvalidateOnAnimation()
        }
    }

    private fun stepLensAnimation() {
        if (dragging) {
            lensAnimRunning = false
            lastFrameNanos = 0L
            return
        }
        if (!lensAnimRunning) return
        val now = System.nanoTime()
        if (lastFrameNanos == 0L) {
            lastFrameNanos = now
            postInvalidateOnAnimation()
            return
        }
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
        lastFrameNanos = now
        val stiffness = GlassTokens.navSpringStiffness
        val damping = 2f * GlassTokens.navSpringDampingRatio * kotlin.math.sqrt(stiffness)
        val dx = lensTargetX - lensCenterX
        val accel = dx * stiffness - lensVelocityX * damping
        lensVelocityX += accel * dt
        lensCenterX += lensVelocityX * dt
        if (abs(lensTargetX - lensCenterX) < 0.5f && abs(lensVelocityX) < 8f) {
            lensCenterX = lensTargetX
            lensVelocityX = 0f
            lensAnimRunning = false
        } else {
            postInvalidateOnAnimation()
        }
    }

    private fun applySelectedContentScale() {
        val moving = dragging || lensAnimRunning || abs(stretch) > 0.01f || selectBoost > 0.01f || abs(pressScale - 1f) > 0.01f
        for (i in 0 until menu.size()) {
            val menuItem = menu.getItem(i)
            val itemView = findViewById<View>(menuItem.itemId) ?: continue
            val icon = itemView.findViewById<View>(com.google.android.material.R.id.navigation_bar_item_icon_view) ?: continue
            val selected = menuItem.itemId == selectedItemId
            val target = if (selected && moving) 1.12f else 1f
            if (icon.scaleX != target) {
                icon.scaleX = target
                icon.scaleY = target
            }
        }
    }

    private fun itemIconRect(item: View, out: Rect): Boolean {
        val icon = item.findViewById<View>(com.google.android.material.R.id.navigation_bar_item_icon_view)
        val target = if (icon != null && icon.visibility == View.VISIBLE && icon.width > 0 && icon.height > 0) icon else item
        target.getDrawingRect(out)
        offsetDescendantRectToMyCoords(target, out)
        return out.width() > 0 && out.height() > 0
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
