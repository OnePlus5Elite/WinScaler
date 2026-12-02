package com.winlator.cmod.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.util.AttributeSet
import android.view.View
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
import kotlin.math.roundToInt

internal val NavigationOutlineWidth = 1.dp
private val NavigationOutlineRadius = 14.dp

@Composable
internal fun bottomNavigationContentInset(): Dp {
    val inset = WinZBottomNavigationView.contentInsetPx(LocalContext.current, LocalConfiguration.current.orientation)
    return with(LocalDensity.current) { inset.toDp() }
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
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    init {
        backgroundTintList = null
        background = panelBackground
        clipToOutline = true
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
        val primary = WinlatorLegacyTheme.primary(context)
        val density = resources.displayMetrics.density
        val checked = intArrayOf(android.R.attr.state_checked)
        val tint = ColorStateList(
            arrayOf(checked, intArrayOf()),
            intArrayOf(primary, WinlatorLegacyTheme.onSurfaceVariant(context))
        )
        panelBackground.cornerRadius = NavigationOutlineRadius.value * density
        panelBackground.setColor(WinlatorLegacyTheme.background(context))
        val itemInset = (4f * density).roundToInt()
        val itemRadius = panelBackground.cornerRadius - itemInset
        fun itemShape(color: Int) = GradientDrawable().apply {
            cornerRadius = itemRadius
            setColor(color)
        }
        val itemStates = StateListDrawable().apply {
            addState(checked, itemShape(WinlatorLegacyTheme.surfaceVariant(context)))
            addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        }
        val itemRipple = RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(primary, 36)),
            itemStates,
            itemShape(Color.WHITE)
        )
        // Inset the visuals while keeping the full tab available for taps.
        itemBackground = LayerDrawable(arrayOf(itemRipple)).apply {
            setLayerInset(0, itemInset, itemInset, itemInset, itemInset)
        }
        itemIconTintList = tint
        itemTextColor = tint
        outlinePaint.color = accentOutlineColor(WinlatorLegacyTheme.outlineVariant(context), primary)
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val density = resources.displayMetrics.density
        outlinePaint.strokeWidth = NavigationOutlineWidth.value * density
        val inset = outlinePaint.strokeWidth / 2f
        val radius = NavigationOutlineRadius.value * density - inset
        canvas.drawRoundRect(inset, inset, width - inset, height - inset, radius, radius, outlinePaint)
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
