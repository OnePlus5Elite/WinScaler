package com.winlator.cmod.ui.runtime

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.winlator.cmod.OnboardingActivity
import com.winlator.cmod.ui.AppWindowMode
import com.winlator.cmod.ui.applyAppFullscreen
import com.winlator.cmod.ui.theme.WinZTheme

/**
 * The gentle dead end for "no Wine/Proton installed": a glass card that points to the
 * Components screen instead of a toast that leaves the user with nothing to do.
 */
class MissingRuntimeActivity : ComponentActivity() {
    companion object {
        @JvmStatic
        fun show(context: Context) {
            val intent = Intent(context, MissingRuntimeActivity::class.java)
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyAppFullscreen(this)
        setContent {
            WinZTheme {
                MissingRuntimeScreen(
                    onOpenComponents = {
                        startActivity(
                            Intent(this, OnboardingActivity::class.java)
                                .putExtra(OnboardingActivity.EXTRA_COMPONENT_MANAGER, true)
                        )
                        finish()
                    },
                    onDismiss = { finish() }
                )
            }
        }
        AppWindowMode.installContentInsets(findViewById(android.R.id.content))
    }
}
