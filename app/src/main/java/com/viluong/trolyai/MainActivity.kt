package com.viluong.trolyai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.viluong.trolyai.service.AssistantForegroundService
import com.viluong.trolyai.ui.screens.MainAssistantApp
import com.viluong.trolyai.ui.theme.LiquidGlassTheme
import com.viluong.trolyai.voice.SpeechInputRecognizer
import com.viluong.trolyai.voice.VoiceAssistantEngine
import com.viluong.trolyai.voice.VoiceOption
import com.viluong.trolyai.weather.WeatherAlertWorker

class MainActivity : ComponentActivity() {

    private lateinit var assistantEngine: VoiceAssistantEngine
    private lateinit var speechRecognizer: SpeechInputRecognizer

    private val voiceList = mutableStateListOf<VoiceOption>()
    private var isListeningState by mutableStateOf(false)
    private var spokenTextState by mutableStateOf("")

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] == true || hasRecordAudioPermission()
        if (micGranted) {
            beginMicCapture()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        assistantEngine = VoiceAssistantEngine(this) { ready ->
            if (ready) {
                voiceList.clear()
                voiceList.addAll(assistantEngine.getAvailableVietnameseVoices())
            }
        }

        speechRecognizer = SpeechInputRecognizer(
            context = this,
            onResult = { recognized ->
                isListeningState = false
                spokenTextState = recognized
            },
            onError = { _ ->
                isListeningState = false
            }
        )

        startAssistantService(true)
        WeatherAlertWorker.scheduleHourlyCheck(this)
        requestNecessaryPermissionsIfNeeded()

        setContent {
            LiquidGlassTheme {
                MainAssistantApp(
                    availableVoices = voiceList,
                    isListening = isListeningState,
                    spokenResult = spokenTextState,
                    onConsumedSpokenResult = { spokenTextState = "" },
                    onStartListening = { startVoiceInputWithPermission() },
                    onStopListening = { stopVoiceInput() },
                    onSelectVoice = { id -> assistantEngine.setVoiceById(id) },
                    onChangeTone = { rate, pitch -> assistantEngine.setTone(rate, pitch) },
                    onSpeakText = { text -> assistantEngine.speak(text) },
                    onToggleService = { enabled -> startAssistantService(enabled) }
                )
            }
        }
    }

    private fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestNecessaryPermissionsIfNeeded() {
        val needed = mutableListOf<String>()
        if (!hasRecordAudioPermission()) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                needed.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun startVoiceInputWithPermission() {
        if (hasRecordAudioPermission()) {
            beginMicCapture()
        } else {
            permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
        }
    }

    private fun beginMicCapture() {
        isListeningState = true
        speechRecognizer.startListening()
    }

    private fun stopVoiceInput() {
        isListeningState = false
        speechRecognizer.stopListening()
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
        speechRecognizer.release()
        assistantEngine.release()
        super.onDestroy()
    }
}
