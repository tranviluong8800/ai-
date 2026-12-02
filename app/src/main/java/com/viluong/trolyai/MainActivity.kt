package com.viluong.trolyai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.view.HapticFeedbackConstants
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
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var assistantEngine: VoiceAssistantEngine? = null
    private var fallbackTts: TextToSpeech? = null
    private var isFallbackTtsReady = false
    private var speechRecognizer: SpeechInputRecognizer? = null

    private var isListeningState by mutableStateOf(false)
    private var spokenTextState by mutableStateOf("")
    private val availableVoiceList = mutableStateListOf<VoiceOption>()
    private var selectedVoiceId by mutableStateOf("")
    private var currentSpeechRate by mutableStateOf(1.0f)
    private var currentSpeechPitch by mutableStateOf(1.0f)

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

        initFallbackTts()
        initVoiceEngine()

        try {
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
        } catch (_: Exception) {
        }

        val prefs = getSharedPreferences("viluong_assistant_prefs", Context.MODE_PRIVATE)
        val serviceEnabled = prefs.getBoolean("service_enabled", true)
        startAssistantService(serviceEnabled)

        try {
            WeatherAlertWorker.scheduleHourlyCheck(this)
        } catch (_: Exception) {
        }

        requestNecessaryPermissionsIfNeeded()

        setContent {
            LiquidGlassTheme {
                MainAssistantApp(
                    availableVoices = availableVoiceList,
                    isListening = isListeningState,
                    spokenResult = spokenTextState,
                    onConsumedSpokenResult = { spokenTextState = "" },
                    onStartListening = { startVoiceInputWithPermission() },
                    onStopListening = { stopVoiceInput() },
                    onSelectVoice = { voiceId ->
                        selectedVoiceId = voiceId
                        applyVoiceSettings()
                    },
                    onChangeTone = { rate, pitch ->
                        currentSpeechRate = rate
                        currentSpeechPitch = pitch
                        applyVoiceSettings()
                    },
                    onSpeakText = { text -> speakSafely(text) },
                    onToggleService = { enabled -> startAssistantService(enabled) }
                )
            }
        }
    }

    private fun initFallbackTts() {
        try {
            fallbackTts = TextToSpeech(this) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isFallbackTtsReady = true
                    val viRes = fallbackTts?.setLanguage(Locale("vi", "VN"))
                    if (viRes == TextToSpeech.LANG_MISSING_DATA || viRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                        fallbackTts?.language = Locale.getDefault()
                    }
                    loadSystemVoices()
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun initVoiceEngine() {
        try {
            assistantEngine = VoiceAssistantEngine(this) {
                loadSystemVoices()
            }
        } catch (_: Exception) {
        }
    }

    private fun loadSystemVoices() {
        try {
            val voices = fallbackTts?.voices.orEmpty()
            val mapped = voices
                .filter { !it.isNetworkConnectionRequired }
                .sortedByDescending { if (it.locale.language.equals("vi", ignoreCase = true)) 1 else 0 }
                .take(12)
                .mapIndexed { index, v ->
                    val langTag = if (v.locale.language.equals("vi", ignoreCase = true)) "Tiếng Việt" else v.locale.displayLanguage
                    VoiceOption(
                        id = v.name,
                        displayName = "$langTag • Giọng ${index + 1}"
                    )
                }
            val engineVoices = assistantEngine?.getAvailableVietnameseVoices().orEmpty()
            val mapped = if (engineVoices.isNotEmpty()) {
                engineVoices
            } else {
                val voices = fallbackTts?.voices?.toList().orEmpty()
                voices
                    .filter { !it.isNetworkConnectionRequired }
                    .sortedByDescending { if (it.locale.language.equals("vi", ignoreCase = true)) 1 else 0 }
                    .take(12)
                    .mapIndexed { index, v ->
                        val langTag = if (v.locale.language.equals("vi", ignoreCase = true)) {
                            "Tiếng Việt"
                        } else {
                            v.locale.displayLanguage
                        }
                        VoiceOption(
                            id = v.name,
                            displayName = "$langTag • Giọng ${index + 1}",
                            voice = v
                        )
                    }
            }

            availableVoiceList.clear()
            if (mapped.isNotEmpty()) {
                availableVoiceList.addAll(mapped)
                if (selectedVoiceId.isBlank()) {
                    selectedVoiceId = mapped.first().id
                }
            } else {
                availableVoiceList.add(VoiceOption(id = "default_system", displayName = "Tiếng Việt • Giọng mặc định hệ thống"))
                availableVoiceList.add(
                    VoiceOption(
                        id = "default_system",
                        displayName = "Tiếng Việt • Giọng mặc định hệ thống",
                        voice = null
                    )
                )
                if (selectedVoiceId.isBlank()) {
                    selectedVoiceId = "default_system"
                }
            }
            applyVoiceSettings()
        } catch (_: Exception) {
            if (availableVoiceList.isEmpty()) {
                availableVoiceList.add(VoiceOption(id = "default_system", displayName = "Tiếng Việt • Giọng mặc định hệ thống"))
                availableVoiceList.add(
                    VoiceOption(
                        id = "default_system",
                        displayName = "Tiếng Việt • Giọng mặc định hệ thống",
                        voice = null
                    )
                )
            }
        }
    }

    private fun applyVoiceSettings() {
        try {
            assistantEngine?.setTone(currentSpeechRate, currentSpeechPitch)
            if (selectedVoiceId.isNotBlank() && selectedVoiceId != "default_system") {
                assistantEngine?.setVoiceById(selectedVoiceId)
            }
        } catch (_: Exception) {
        }
        try {
            fallbackTts?.setSpeechRate(currentSpeechRate)
            fallbackTts?.setPitch(currentSpeechPitch)
            if (selectedVoiceId.isNotBlank() && selectedVoiceId != "default_system") {
                val chosen = fallbackTts?.voices?.firstOrNull { it.name == selectedVoiceId }
                if (chosen != null) {
                    fallbackTts?.voice = chosen
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun ensureAudioAudible() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val currentVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (currentVol == 0 && maxVol > 0) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, (maxVol * 0.6f).toInt().coerceAtLeast(1), 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun triggerLightListenVibration() {
        try {
            window?.decorView?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(28L, 90)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(28L, 90))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(28L)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun speakSafely(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        ensureAudioAudible()

        var spoken = false
        try {
            assistantEngine?.speak(clean)
            spoken = true
        } catch (_: Exception) {
        }

        try {
            if (isFallbackTtsReady && fallbackTts != null) {
                applyVoiceSettings()
                fallbackTts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "viluong_tts_${System.currentTimeMillis()}")
                spoken = true
            }
        } catch (_: Exception) {
        }

        if (!spoken) {
            try {
                val intent = Intent(this, AssistantForegroundService::class.java).apply {
                    action = AssistantForegroundService.ACTION_SPEAK
                    putExtra(AssistantForegroundService.EXTRA_TEXT, clean)
                }
                ContextCompat.startForegroundService(this, intent)
            } catch (_: Exception) {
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
            try {
                permissionLauncher.launch(needed.toTypedArray())
            } catch (_: Exception) {
            }
        }
    }

    private fun startVoiceInputWithPermission() {
        if (hasRecordAudioPermission()) {
            beginMicCapture()
        } else {
            try {
                permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
            } catch (_: Exception) {
            }
        }
    }

    private fun beginMicCapture() {
        try {
            triggerLightListenVibration()
            isListeningState = true
            speechRecognizer?.startListening()
        } catch (_: Exception) {
            isListeningState = false
        }
    }

    private fun stopVoiceInput() {
        try {
            isListeningState = false
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    private fun startAssistantService(enabled: Boolean) {
        try {
            getSharedPreferences("viluong_assistant_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("service_enabled", enabled)
                .apply()
        } catch (_: Exception) {
        }
        val intent = Intent(this, AssistantForegroundService::class.java)
        try {
            if (enabled) {
                ContextCompat.startForegroundService(this, intent)
            } else {
                stopService(intent)
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        try {
            speechRecognizer?.release()
        } catch (_: Exception) {
        }
        try {
            assistantEngine?.release()
        } catch (_: Exception) {
        }
        try {
            fallbackTts?.stop()
            fallbackTts?.shutdown()
        } catch (_: Exception) {
        }
        super.onDestroy()
    }
}
0 commit comments
Comments
0
 (0)
 
