package com.winlator.cmod.ui.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** Tracks full-screen dialogs so fixed surfaces never animate behind them. */
object GlassMotion {
    var dialogsOpen by mutableIntStateOf(0)
        private set

    fun pushDialog() {
        dialogsOpen++
    }

    fun popDialog() {
        if (dialogsOpen > 0) dialogsOpen--
    }
}
