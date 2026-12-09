package com.winlator.cmod.ui.glass;

import android.app.Activity;
import android.content.Context;

import com.winlator.cmod.R;

/** Small bridge for the plain Android views that Compose glass does not reach. */
public final class GlassSupport {
    private GlassSupport() {}

    public static boolean enabled(Context context) {
        return GlassPrefs.isEnabled(context);
    }

    /**
     * Applied from the application lifecycle so every activity resolves alert dialogs, popup
     * menus and dropdowns to the glass look while Liquid Glass is on. Doing nothing keeps the
     * previous theme untouched when the preference is off.
     */
    public static void applyDialogChrome(Activity activity) {
        if (enabled(activity)) activity.getTheme().applyStyle(R.style.GlassDialogHost, true);
    }

    /** Spinner dropdown background: glass when enabled, otherwise the caller's old drawable. */
    public static int spinnerPopup(Context context, int fallback) {
        return enabled(context) ? R.drawable.ui_glass_popup : fallback;
    }

    public static int spinnerPopup(Context context, boolean darkMode,
                                   int fallbackDark, int fallbackLight) {
        return spinnerPopup(context, darkMode ? fallbackDark : fallbackLight);
    }
}
