package com.viluong.trolyai

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateListOf
import androidx.core.content.ContextCompat
import com.viluong.trolyai.service.AssistantForegroundService
import com.viluong.trolyai.ui.screens.MainAssistantApp
import com.viluong.trolyai.ui.theme.LiquidGlassTheme
import com.viluong.trolyai.voice.VoiceAssistantEngine
import com.viluong.trolyai.voice.VoiceOption
import com.viluong.trolyai.weather.WeatherAlertWorker

class MainActivity : ComponentActivity() {

    private lateinit var assistantEngine: VoiceAssistantEngine
    private val voiceList = mutableStateListOf<VoiceOption>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        assistantEngine = VoiceAssistantEngine(this) { ready ->
            if (ready) {
                voiceList.clear()
                voiceList.addAll(assistantEngine.getAvailableVietnameseVoices())
            }
        }

        startAssistantService(true)
        WeatherAlertWorker.scheduleHourlyCheck(this)

        setContent {
            LiquidGlassTheme {
                MainAssistantApp(
                    availableVoices = voiceList,
                    onSelectVoice = { id -> assistantEngine.setVoiceById(id) },
                    onChangeTone = { rate, pitch -> assistantEngine.setTone(rate, pitch) },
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
