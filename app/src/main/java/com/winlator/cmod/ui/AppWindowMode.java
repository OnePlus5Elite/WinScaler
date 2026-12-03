package com.winlator.cmod.ui;

import android.content.Context;
import android.view.Window;
import android.view.WindowManager;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.preference.PreferenceManager;

/** Controls the Android system bars for the emulator interface. */
public final class AppWindowMode {
    public static final String FULLSCREEN = "app_fullscreen";

    private AppWindowMode() {}

    public static boolean isFullscreen(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context).getBoolean(FULLSCREEN, true);
    }

    public static void apply(Context context, Window window) {
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window, window.getDecorView());
        if (isFullscreen(context)) {
            controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            controller.show(WindowInsetsCompat.Type.systemBars());
        }
    }
}
