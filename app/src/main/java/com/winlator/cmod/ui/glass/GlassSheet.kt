package com.winlator.cmod.ui.glass

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.winlator.cmod.ui.components.MotionSheet
import com.winlator.cmod.ui.components.MotionSheetScope

/**
 * The app's bottom sheet shell. [MotionSheet] already paints a glass plate for the default
 * container colour; this wrapper keeps callers on one name and one set of defaults.
 */
@Composable
fun GlassSheet(
    onDismissRequest: () -> Unit,
    dragHandle: (@Composable () -> Unit)? = { BottomSheetDefaults.DragHandle() },
    header: (@Composable () -> Unit)? = null,
    showCloseButtonInBottomSheet: Boolean = false,
    dismissEnabled: Boolean = true,
    fillWindowWidth: Boolean = false,
    showCloseButtonInSideSheet: Boolean = true,
    swipeDismissAtTop: (() -> Boolean)? = null,
    endInset: Dp = 0.dp,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    content: @Composable ColumnScope.(MotionSheetScope) -> Unit
) {
    MotionSheet(
        onDismissRequest = onDismissRequest,
        containerColor = containerColor,
        dragHandle = dragHandle,
        header = header,
        showCloseButtonInBottomSheet = showCloseButtonInBottomSheet,
        dismissEnabled = dismissEnabled,
        fillWindowWidth = fillWindowWidth,
        showCloseButtonInSideSheet = showCloseButtonInSideSheet,
        swipeDismissAtTop = swipeDismissAtTop,
        endInset = endInset,
        content = content
    )
}
