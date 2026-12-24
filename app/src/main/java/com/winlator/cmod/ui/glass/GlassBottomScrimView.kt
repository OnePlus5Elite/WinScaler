package com.winlator.cmod.ui.glass

import android.content.Context
import android.util.AttributeSet
import android.view.View

/** No-op placeholder kept for the XML layout: the fixed bottom bar has no scrim or fade. */
class GlassBottomScrimView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        visibility = GONE
    }
}
