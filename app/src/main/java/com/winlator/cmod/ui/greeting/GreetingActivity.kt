package com.winlator.cmod.ui.greeting

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.winlator.cmod.ui.applyAppFullscreen
import com.winlator.cmod.ui.theme.WinZTheme

/** Standalone greeting used for the one-time upgrade path and for the About replay. */
class GreetingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GreetingPrefs.markShown(this)
        applyAppFullscreen(this)
        setContent {
            WinZTheme {
                GreetingScreen(
                    onContinue = { finishGreeting() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun finishGreeting() {
        finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    override fun onStart() {
        super.onStart()
        showing = true
    }

    override fun onDestroy() {
        showing = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var showing = false

        @JvmStatic
        fun isShowing(): Boolean = showing

        @JvmStatic
        fun show(context: Context) {
            val intent = Intent(context, GreetingActivity::class.java)
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}
