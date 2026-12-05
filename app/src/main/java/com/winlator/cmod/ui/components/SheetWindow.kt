package com.winlator.cmod.ui.components

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import com.winlator.cmod.ui.AppWindowMode
import com.winlator.cmod.ui.theme.WinZOverlayTheme
import com.winlator.cmod.ui.theme.WinZTheme
import com.winlator.cmod.ui.theme.WinlatorThemeManager
import com.winlator.cmod.ui.theme.WinlatorThemeType
import com.winlator.cmod.ui.theme.winlatorColorScheme

internal fun ComponentDialog.showEdgeToEdge(transparentBackground: Boolean = false, content: @Composable () -> Unit) {
    val dialogWindow = checkNotNull(window)
    val theme = WinlatorThemeManager.currentTheme(context)
    val background = if (transparentBackground) Color.TRANSPARENT else winlatorColorScheme(theme).background.toArgb()
    dialogWindow.setBackgroundDrawable(ColorDrawable(background))
    if (transparentBackground) dialogWindow.setWindowAnimations(0)
    dialogWindow.decorView.setPadding(0, 0, 0, 0)
    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
    dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    AppWindowMode.applyEdgeToEdge(dialogWindow)
    WindowCompat.getInsetsController(dialogWindow, dialogWindow.decorView).apply {
        isAppearanceLightStatusBars = theme == WinlatorThemeType.WHITE
        isAppearanceLightNavigationBars = theme == WinlatorThemeType.WHITE
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        dialogWindow.attributes = dialogWindow.attributes.apply { fitInsetsTypes = 0 }
    }

    val root = FrameLayout(context)
    root.addView(
        ComposeView(context).apply {
            setContent { if (transparentBackground) WinZOverlayTheme(content) else WinZTheme(content) }
        },
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    )
    // The Compose panel uses the animated IME inset itself.
    AppWindowMode.installContentInsets(root, true, false)
    setContentView(root)
    dialogWindow.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    dialogWindow.decorView.viewTreeObserver.addOnWindowFocusChangeListener { hasFocus ->
        if (hasFocus) {
            AppWindowMode.apply(context, dialogWindow)
            ViewCompat.requestApplyInsets(root)
        }
    }
    show()
}

/**
 * Sheets and full-screen dialogs open in their own window, which by default shows the
 * status / navigation bars while the app runs fullscreen. The bars appearing made the
 * screen behind jump. Call this inside the sheet / dialog content to keep it fullscreen.
 */
@Composable
fun KeepDialogFullscreen(fullWindow: Boolean = false) {
    val view = LocalView.current
    DisposableEffect(view, fullWindow) {
        var v: Any? = view
        var window: android.view.Window? = null
        while (v != null && window == null) {
            window = (v as? DialogWindowProvider)?.window
            v = (v as? View)?.parent
        }
        window?.let { w ->
            if (!fullWindow && !AppWindowMode.isFullscreen(view.context)) {
                WindowCompat.setDecorFitsSystemWindows(w, true)
                AppWindowMode.apply(view.context, w)
                return@let
            }
            AppWindowMode.applyEdgeToEdge(w)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                w.attributes = w.attributes.apply { fitInsetsTypes = 0 }
            }
            w.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
        }
        onDispose { }
    }
}
