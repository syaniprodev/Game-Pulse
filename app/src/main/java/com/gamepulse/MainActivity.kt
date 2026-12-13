package com.gamepulse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.gamepulse.ui.GamePulseApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GamePulseApp()
        }
    }

    companion object {
        /** Optional Game.name extra used by reminder notifications to open the matching tab. */
        const val EXTRA_GAME = "com.gamepulse.extra.GAME"
    }
}
