package com.winlator.cmod.ui.glass;

import android.app.Activity;
import android.content.Context;

/** Small bridge for plain Android views; fixed GameHub style has no glass toggle. */
public final class GlassSupport {
    private GlassSupport() {}

    public static boolean enabled(Context context) {
        return false;
    }

    /** No-op: glass dialog chrome removed. */
    public static void applyDialogChrome(Activity activity) {
    }

    /** Keep the caller's normal popup background. */
    public static int spinnerPopup(Context context, int fallback) {
        return fallback;
    }

    public static int spinnerPopup(Context context, boolean darkMode,
                                   int fallbackDark, int fallbackLight) {
        return darkMode ? fallbackDark : fallbackLight;
    }
}
