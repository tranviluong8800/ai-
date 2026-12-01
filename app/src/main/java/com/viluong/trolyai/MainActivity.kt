package com.viluong.trolyai

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.viluong.trolyai.service.AssistantForegroundService
import com.viluong.trolyai.ui.screens.MainAssistantApp
import com.viluong.trolyai.ui.theme.LiquidGlassTheme
import com.viluong.trolyai.voice.SpeechInputRecognizer
import com.viluong.trolyai.voice.VoiceAssistantEngine
import com.viluong.trolyai.voice.VoiceOption
import com.viluong.trolyai.weather.WeatherAlertWorker
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val icon: Bitmap?
)

data class ShoppingSuggestion(
    val title: String,
    val subtitle: String,
    val url: String
)

class MainActivity : ComponentActivity() {

    private val prefsName = "viluong_assistant_prefs"
    private val actionStartWake = "com.viluong.trolyai.action.START_WAKE"
    private val actionStopWake = "com.viluong.trolyai.action.STOP_WAKE"
    private val actionPlayFromSearch = "android.media.action.MEDIA_PLAY_FROM_SEARCH"

    private var assistantEngine: VoiceAssistantEngine? = null
    private var fallbackTts: TextToSpeech? = null
    private var isFallbackTtsReady = false
    private var speechRecognizer: SpeechInputRecognizer? = null

    private var isListeningState by mutableStateOf(false)
    private var spokenTextState by mutableStateOf("")
    private var assistantReplyText by mutableStateOf("")
    private var serviceEnabledState by mutableStateOf(true)
    private var wakeWordEnabledState by mutableStateOf(true)
    private var lockScreenWakeEnabledState by mutableStateOf(true)
    private var assistantVolumePercentState by mutableIntStateOf(70)

    private val availableVoiceList = mutableStateListOf<VoiceOption>()
    private val installedAppList = mutableStateListOf<InstalledAppItem>()
    private var selectedVoiceId by mutableStateOf("")
    private var currentSpeechRate by mutableStateOf(1.0f)
    private var currentSpeechPitch by mutableStateOf(1.0f)

    private var activeShoppingQuery by mutableStateOf("")
    private var activeShoppingUrl by mutableStateOf("")
    private val shoppingSuggestions = mutableStateListOf<ShoppingSuggestion>()
    private var showShoppingPanel by mutableStateOf(false)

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

        configureLockScreenWake()
        loadSavedPreferences()
        requestIgnoreBatteryOptimizationIfNeeded()

        initFallbackTts()
        initVoiceEngine()
        loadInstalledApps()

        try {
            speechRecognizer = SpeechInputRecognizer(
                context = this,
                onResult = { recognized ->
                    isListeningState = false
                    handleUserPrompt(recognized, fromVoice = true)
                },
                onError = { _ ->
                    isListeningState = false
                }
            )
        } catch (_: Exception) {
        }

        if (serviceEnabledState) {
            startAssistantService(true)
        }

        try {
            WeatherAlertWorker.scheduleHourlyCheck(this)
        } catch (_: Exception) {
        }

        requestNecessaryPermissionsIfNeeded()
        handleWakeIntent(intent)

        setContent {
            LiquidGlassTheme {
                Box(modifier = Modifier.fillMaxSize()) {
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
                        onSpeakText = { text ->
                            handleUserPrompt(text, fromVoice = false)
                        },
                        onToggleService = { enabled ->
                            toggleAssistantEnabled(enabled)
                        }
                    )

                    if (showShoppingPanel && activeShoppingUrl.isNotBlank()) {
                        ShoppingWebOverlayDialog(
                            query = activeShoppingQuery,
                            currentUrl = activeShoppingUrl,
                            suggestions = shoppingSuggestions,
                            onSelectSuggestion = { item ->
                                activeShoppingUrl = item.url
                            },
                            onOpenExternal = { url ->
                                openExternalBrowser(url)
                            },
                            onClose = {
                                showShoppingPanel = false
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureLockScreenWake()
        handleWakeIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        loadSavedPreferences()
        syncSavedVolumeToPrefs()
        if (installedAppList.isEmpty()) {
            loadInstalledApps()
        }
    }

    override fun onPause() {
        syncSavedVolumeToPrefs()
        super.onPause()
    }

    private fun configureLockScreenWake() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(lockScreenWakeEnabledState)
                setTurnScreenOn(lockScreenWakeEnabledState)
            }
            @Suppress("DEPRECATION")
            val flags = WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            if (lockScreenWakeEnabledState) {
                window?.addFlags(flags)
            } else {
                window?.clearFlags(flags)
            }

            if (lockScreenWakeEnabledState && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                km?.requestDismissKeyguard(this, null)
            }
        } catch (_: Exception) {
        }
    }

    private fun requestIgnoreBatteryOptimizationIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                @SuppressLint("BatteryLife")
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            }
        } catch (_: Exception) {
        }
    }

    private fun loadSavedPreferences() {
        try {
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            serviceEnabledState = prefs.getBoolean("service_enabled", true)
            wakeWordEnabledState = prefs.getBoolean("wake_word_enabled", true)
            lockScreenWakeEnabledState = prefs.getBoolean("lock_screen_wake_enabled", true)
            assistantVolumePercentState = readPersistedVolumePercent(prefs)
        } catch (_: Exception) {
        }
    }

    private fun readPersistedVolumePercent(prefs: android.content.SharedPreferences): Int {
        val keys = listOf(
            "assistant_volume_percent",
            "assistant_volume",
            "tts_volume_percent",
            "voice_volume_percent",
            "volume_percent"
        )
        for (key in keys) {
            if (prefs.contains(key)) {
                val all = prefs.all[key]
                val raw = when (all) {
                    is Int -> all
                    is Float -> if (all <= 1.0f) (all * 100f).toInt() else all.toInt()
                    is Double -> if (all <= 1.0) (all * 100.0).toInt() else all.toInt()
                    is Long -> all.toInt()
                    else -> 70
                }
                return raw.coerceIn(0, 100)
            }
        }
        return 70
    }

    private fun syncSavedVolumeToPrefs() {
        try {
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val current = readPersistedVolumePercent(prefs)
            if (current != assistantVolumePercentState) {
                assistantVolumePercentState = current
            }
            prefs.edit()
                .putInt("assistant_volume_percent", assistantVolumePercentState)
                .putInt("assistant_volume", assistantVolumePercentState)
                .putFloat("assistant_volume_float", assistantVolumePercentState / 100f)
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun handleWakeIntent(intent: Intent?) {
        val action = intent?.action.
        
