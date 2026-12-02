package com.winlator.cmod.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View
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
import com.winlator.cmod.ui.theme.WinlatorLegacyTheme

class WinZBottomNavigationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = com.google.android.material.R.attr.bottomNavigationStyle
) : BottomNavigationView(context, attrs, defStyleAttr) {

    private val outlinedItems = intArrayOf(
        R.id.bottom_nav_stores,
        R.id.bottom_nav_library,
        R.id.bottom_nav_containers,
        R.id.bottom_nav_settings
    )
    private val preferences = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
    private val themeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        postInvalidateOnAnimation()
    }
    private val itemBounds = Rect()
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    init {
        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            view.setPadding(0, 0, 0, 0)
            insets
        }
        setPadding(0, 0, 0, 0)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        preferences.registerOnSharedPreferenceChangeListener(themeListener)
        invalidate()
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
        invalidate()
        post {
            if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
                restoreForCurrentOrientation()
            }
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val density = resources.displayMetrics.density
        val inset = 3f * density
        val radius = 16f * density
        outlinePaint.color = WinlatorLegacyTheme.primary(context)
        outlinePaint.strokeWidth = 1.5f * density
        for (id in outlinedItems) {
            val item = findViewById<View>(id) ?: continue
            if (item.visibility != View.VISIBLE || item.width == 0 || item.height == 0) continue
            item.getDrawingRect(itemBounds)
            offsetDescendantRectToMyCoords(item, itemBounds)
            canvas.drawRoundRect(
                itemBounds.left + inset, itemBounds.top + inset,
                itemBounds.right - inset, itemBounds.bottom - inset,
                radius, radius, outlinePaint
            )
        }
    }

    private fun restoreForCurrentOrientation() {
        if (resources.configuration.orientation != Configuration.ORIENTATION_PORTRAIT) return
        val activity = context.findMainActivity() ?: return
        val current = activity.supportFragmentManager.findFragmentById(R.id.FLFragmentContainer)
        val topLevel = current is ShortcutsFragment ||
            current is ContainersFragment ||
            current is InputControlsFragment ||
            current is SettingsFragment ||
            current is FileManagerFragment ||
            current is com.winlator.cmod.bench.BenchFragment
        if (topLevel && visibility != View.VISIBLE) visibility = View.VISIBLE
    }
}

private tailrec fun Context.findMainActivity(): MainActivity? = when (this) {
    is MainActivity -> this
    is ContextWrapper -> baseContext.findMainActivity()
    else -> null
}
