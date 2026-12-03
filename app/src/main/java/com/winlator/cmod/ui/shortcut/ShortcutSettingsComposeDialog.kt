package com.winlator.cmod.ui.shortcut

import androidx.activity.ComponentDialog
import androidx.fragment.app.Fragment
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.components.showEdgeToEdge

object ShortcutSettingsComposeDialog {
    @JvmStatic
    fun show(fragment: Fragment, shortcut: Shortcut) {
        val dialog = ComponentDialog(fragment.requireContext())
        // The game can save settings such as the FPS limit after the library loads the shortcut.
        val fresh = runCatching { Shortcut(shortcut.container, shortcut.file) }.getOrDefault(shortcut)
        dialog.showEdgeToEdge { ShortcutEditorV2(fragment, fresh, dialog::dismiss) }
    }
}
