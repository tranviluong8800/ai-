package com.viluong.trolyai

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import com.viluong.trolyai.service.AssistantForegroundService
import com.viluong.trolyai.ui.screens.MainAssistantApp
import com.viluong.trolyai.ui.theme.LiquidGlassTheme
import com.viluong.trolyai.voice.VoiceAssistantEngine

class MainActivity : ComponentActivity() {

    private lateinit var assistantEngine: VoiceAssistantEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        assistantEngine = VoiceAssistantEngine(this)
        startAssistantService(true)

        setContent {
            LiquidGlassTheme {
                MainAssistantApp(
                    onSpeakText = { text -> assistantEngine.speak(text) },
                    onToggleService = { enabled -> startAssistantService(enabled) }
                )
            }
        }
    }

    private fun startAssistantService(enabled: Boolean) {
        val intent = Intent(this, AssistantForegroundService::class.java)
        if (enabled) {
            ContextCompat.startForegroundService(this, intent)
        } else {
            stopService(intent)
        }
    }

    override fun onDestroy() {
        assistantEngine.release()
        super.onDestroy()
    }
}
