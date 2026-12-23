package com.winlator.cmod.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.preference.PreferenceManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.winlator.cmod.ContainersFragment
import com.winlator.cmod.FileManagerFragment
import com.winlator.cmod.InputControlsFragment
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.SettingsFragment
import com.winlator.cmod.ShortcutsFragment
import com.winlator.cmod.bench.BenchFragment
import com.winlator.cmod.store.StoresFragment
import com.winlator.cmod.ui.theme.WinlatorLegacyTheme

internal val NavigationOutlineWidth = 1.dp
internal val NavigationOutlineRadius = 26.dp

@Composable
internal fun bottomNavigationContentInset(): Dp {
    val inset = WinZBottomNavigationView.contentInsetPx(LocalContext.current, LocalConfiguration.current.orientation)
    return with(LocalDensity.current) { inset.toDp() }
}

/**
 * Landscape navigation is a solid left sidebar. MainActivity offsets the whole main area by
 * its width, so screens no longer need their own end padding to keep clear of a floating rail.
 */
@Composable
internal fun landscapeRailInset(): Dp = 0.dp

/**
 * GameHub 7.0.1 portrait bottom bar: a floating dark graphite pill with an icon above a short
 * caption, the filled accent icon and accent label for the active tab, a soft accent highlight
 * plate behind the active icon and a short accent underline below it.
 */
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
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val underlinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val iconBounds = Rect()
    private var accent = 0xFFD2FF30.toInt()
    private var lastSelectedId = 0
    private val touchSlop = android.view.ViewConfiguration.get(context).scaledTouchSlop
    private var trackingTouch = false
    private var dragging = false
    private var downX = 0f
    private var downY = 0f
    private var dragCenter = Float.NaN
    private var velocityTracker: VelocityTracker? = null

    init {
        backgroundTintList = null
        background = panelBackground
        itemRippleColor = null
        itemBackground = null
        labelVisibilityMode = BottomNavigationView.LABEL_VISIBILITY_LABELED
        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            view.setPadding(0, 0, 0, 0)
            insets
        }
        setPadding(0, 0, 0, 0)
        refreshPalette()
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
        if (windowVisibility == View.VISIBLE) post { restoreForCurrentOrientation() }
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

    override fun setSelectedItemId(itemId: Int) {
        super.setSelectedItemId(itemId)
        updateItemIcons()
        invalidate()
    }

    /** Horizontal swipe between tabs: existing WinScaler gesture, kept on the GameHub bar. */
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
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
                    if (kotlin.math.abs(dx) > touchSlop && kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                        dragging = true
                        dragCenter = ev.x.coerceIn(firstTabCenter(), lastTabCenter())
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
                val hovered = nearestTab(dragCenter)
                if (hovered != null && hovered != selectedItemId) selectedItemId = hovered
                postInvalidateOnAnimation()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val target = nearestTab(if (dragCenter.isNaN()) firstTabCenter() else dragCenter)
                if (target != null && target != selectedItemId) selectedItemId = target
                dragging = false
                trackingTouch = false
                dragCenter = Float.NaN
                velocityTracker?.recycle()
                velocityTracker = null
                postInvalidateOnAnimation()
                return true
            }
        }
        return true
    }

    private fun firstTabCenter(): Float = tabCenters().firstOrNull()?.second ?: (width * 0.125f)
    private fun lastTabCenter(): Float = tabCenters().lastOrNull()?.second ?: (width * 0.875f)

    private fun nearestTab(x: Float): Int? =
        tabCenters().minByOrNull { kotlin.math.abs(it.second - x) }?.first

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

    private fun refreshPalette() {
        accent = WinlatorLegacyTheme.primary(context)
        val checked = intArrayOf(android.R.attr.state_checked)
        itemIconTintList = null
        itemTextColor = ColorStateList(
            arrayOf(checked, intArrayOf()),
            intArrayOf(accent, 0xFFA1A1A6.toInt())
        )
        itemBackground = null
        itemRippleColor = null

        val density = resources.displayMetrics.density
        panelBackground.cornerRadius = NavigationOutlineRadius.value * density
        panelBackground.colors = intArrayOf(0xFF1F1F1F.toInt(), 0xFF141416.toInt())
        panelBackground.orientation = GradientDrawable.Orientation.TOP_BOTTOM
        panelBackground.setStroke(
            Math.max(1, (NavigationOutlineWidth.value * density).toInt()),
            0xFF2C2C2E.toInt()
        )
        highlightPaint.color = ColorUtils.setAlphaComponent(accent, 34)
        underlinePaint.color = accent
        outlinePaint.color = 0xFF2C2C2E.toInt()
        outlinePaint.strokeWidth = NavigationOutlineWidth.value * density
        updateItemIcons()
        invalidate()
    }

    /** Exact GameHub filled icon for the active tab, outlined muted icon for the others. */
    private fun updateItemIcons() {
        for (i in 0 until menu.size()) {
            val item = menu.getItem(i)
            val pair = iconFor(item.itemId) ?: continue
            val resId = if (item.itemId == selectedItemId) pair.second else pair.first
            item.icon = ContextCompat.getDrawable(context, resId)
        }
    }

    private fun iconFor(id: Int): Pair<Int, Int>? = when (id) {
        R.id.bottom_nav_optiscaler -> R.drawable.gh_nav_optiscaler_idle to R.drawable.gh_nav_optiscaler_active
        R.id.bottom_nav_library -> R.drawable.gh_nav_home_idle to R.drawable.gh_nav_home_active
        R.id.bottom_nav_containers -> R.drawable.gh_nav_library_idle to R.drawable.gh_nav_library_active
        R.id.bottom_nav_settings -> R.drawable.gh_nav_settings_idle to R.drawable.gh_nav_settings_active
        R.id.bottom_nav_bench -> R.drawable.gh_nav_bench_idle to R.drawable.gh_nav_bench_active
        else -> null
    }

    override fun dispatchDraw(canvas: Canvas) {
        drawActiveHighlight(canvas, resources.displayMetrics.density)
        super.dispatchDraw(canvas)
        val inset = outlinePaint.strokeWidth / 2f
        val radius = NavigationOutlineRadius.value * resources.displayMetrics.density - inset
        canvas.drawRoundRect(inset, inset, width - inset, height - inset, radius, radius, outlinePaint)
    }

    private fun drawActiveHighlight(canvas: Canvas, density: Float) {
        val item = findViewById<View>(selectedItemId) ?: return
        if (item.visibility != View.VISIBLE || item.width == 0) return
        if (lastSelectedId != 0 && lastSelectedId != selectedItemId) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        lastSelectedId = selectedItemId

        val icon = item.findViewById<View>(com.google.android.material.R.id.navigation_bar_item_icon_view)
        val target = if (icon != null && icon.visibility == View.VISIBLE && icon.width > 0) icon else item
        target.getDrawingRect(iconBounds)
        offsetDescendantRectToMyCoords(target, iconBounds)
        if (iconBounds.width() <= 0) return

        val pad = 7f * density
        val left = iconBounds.left - pad
        val top = iconBounds.top - 5f * density
        val right = iconBounds.right + pad
        val bottom = iconBounds.bottom + 5f * density
        val plateRadius = 12f * density
        canvas.drawRoundRect(left, top, right, bottom, plateRadius, plateRadius, highlightPaint)

        // GameHub's short accent line marks the active destination at the foot of the bar.
        val centerX = (item.left + item.right) / 2f
        val halfBar = 11f * density
        val barHeight = 3f * density
        val barBottom = height - 8f * density
        canvas.drawRoundRect(
            centerX - halfBar, barBottom - barHeight, centerX + halfBar, barBottom,
            barHeight / 2f, barHeight / 2f, underlinePaint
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
            current is BenchFragment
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
