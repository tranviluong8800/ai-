package com.viluong.trolyai

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.SearchManager
import android.content.ActivityNotFoundException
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
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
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
    private var wakePhraseState by mutableStateOf("hey trợ lý")
    private var assistantNameState by mutableStateOf("Trợ lý")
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
    private var isProcessingPrompt = false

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

        loadSavedPreferences()
        configureLockScreenWake()
        requestIgnoreBatteryOptimizationIfNeeded()

        initFallbackTts()
        initVoiceEngine()
        loadInstalledApps()

        try {
            speechRecognizer = SpeechInputRecognizer(
                context = this,
                onResult = { recognized: String ->
                    isListeningState = false
                    handleUserPrompt(recognized, fromVoice = true)
                },
                onError = { _: String ->
                    isListeningState = false
                }
            )
        } catch (_: Exception) {
        }

        if (serviceEnabledState && wakeWordEnabledState) {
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
                        installedApps = installedAppList,
                        isListening = isListeningState,
                        spokenResult = spokenTextState,
                        assistantReply = assistantReplyText,
                        onConsumedSpokenResult = { spokenTextState = "" },
                        onStartListening = { startVoiceInputWithPermission() },
                        onStopListening = { stopVoiceInput() },
                        onSelectVoice = { voiceId: String ->
                            selectedVoiceId = voiceId
                            applyVoiceSettings()
                        },
                        onChangeTone = { rate: Float, pitch: Float ->
                            currentSpeechRate = rate
                            currentSpeechPitch = pitch
                            applyVoiceSettings()
                        },
                        onSpeakText = { text: String ->
                            handleUserPrompt(text, fromVoice = false)
                        },
                        onToggleService = { enabled: Boolean ->
                            toggleAssistantEnabled(enabled)
                        },
                        onSaveWakeConfig = { name: String, phrase: String ->
                            assistantNameState = name
                            wakePhraseState = phrase
                            serviceEnabledState = true
                            wakeWordEnabledState = true
                            syncWakeConfigToService(name, phrase, true)
                        },
                        onVolumeChanged = { vol: Int ->
                            assistantVolumePercentState = vol.coerceIn(0, 100)
                            syncSavedVolumeToPrefs()
                        }
                    )

                    if (showShoppingPanel && activeShoppingUrl.isNotBlank()) {
                        ShoppingWebOverlayDialog(
                            query = activeShoppingQuery,
                            currentUrl = activeShoppingUrl,
                            suggestions = shoppingSuggestions.toList(),
                            onUrlChanged = { updatedUrl: String ->
                                activeShoppingUrl = updatedUrl
                            },
                            onSelectSuggestion = { item: ShoppingSuggestion ->
                                activeShoppingUrl = item.url
                            },
                            onOpenExternal = { url: String ->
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
        loadSavedPreferences()
        configureLockScreenWake()
        handleWakeIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        loadSavedPreferences()
        syncSavedVolumeToPrefs()
        if (installedAppList.size < 2) {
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
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                intent.data = Uri.parse("package:$packageName")
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
            wakePhraseState = prefs.getString("wake_phrase", "hey trợ lý")?.trim().orEmpty().ifBlank { "hey trợ lý" }
            assistantNameState = prefs.getString("assistant_name", "Trợ lý")?.trim().orEmpty().ifBlank { "Trợ lý" }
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
                val rawVal = prefs.all[key]
                val raw = when (rawVal) {
                    is Int -> rawVal
                    is Float -> if (rawVal <= 1.0f) (rawVal * 100f).toInt() else rawVal.toInt()
                    is Double -> if (rawVal <= 1.0) (rawVal * 100.0).toInt() else rawVal.toInt()
                    is Long -> rawVal.toInt()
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
            prefs.edit()
                .putInt("assistant_volume_percent", assistantVolumePercentState.coerceIn(0, 100))
                .putInt("assistant_volume", assistantVolumePercentState.coerceIn(0, 100))
                .putFloat("assistant_volume_float", assistantVolumePercentState.coerceIn(0, 100) / 100f)
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun handleWakeIntent(intent: Intent?) {
        val action = intent?.action.orEmpty()
        val extraCommand = sanitizeRecognizedText(intent?.getStringExtra("wake_command").orEmpty())
        val startListening = intent?.getBooleanExtra("start_listening", false) == true
        if (action.contains("WAKE", ignoreCase = true) || extraCommand.isNotBlank() || startListening) {
            if (extraCommand.isNotBlank() && !isPureWakeWord(extraCommand)) {
                handleUserPrompt(extraCommand, fromVoice = true)
            } else if (hasRecordAudioPermission()) {
                beginMicCapture()
            }
        }
    }

    fun toggleAssistantEnabled(enabled: Boolean) {
        serviceEnabledState = enabled
        wakeWordEnabledState = enabled
        lockScreenWakeEnabledState = enabled
        triggerLightListenVibration()
        try {
            getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                .edit()
                .putBoolean("service_enabled", enabled)
                .putBoolean("wake_word_enabled", enabled)
                .putBoolean("lock_screen_wake_enabled", enabled)
                .apply()
        } catch (_: Exception) {
        }
        startAssistantService(enabled)
        if (!enabled) {
            stopVoiceInput()
        }
    }

    private fun startAssistantService(enabled: Boolean) {
        val intent = Intent(this, AssistantForegroundService::class.java)
        intent.action = if (enabled) {
            AssistantForegroundService.ACTION_START_WAKE_LISTENER
        } else {
            AssistantForegroundService.ACTION_STOP_WAKE_LISTENER
        }
        intent.putExtra("wake_phrase", wakePhraseState)
        intent.putExtra("assistant_name", assistantNameState)
        intent.putExtra("wake_word_enabled", enabled)
        intent.putExtra("lock_screen_wake_enabled", enabled)
        try {
            if (enabled) {
                ContextCompat.startForegroundService(this, intent)
            } else {
                stopService(Intent(this, AssistantForegroundService::class.java))
            }
        } catch (_: Exception) {
        }
    }

    private fun syncWakeConfigToService(name: String, phrase: String, enabled: Boolean) {
        val intent = Intent(this, AssistantForegroundService::class.java)
        intent.action = AssistantForegroundService.ACTION_UPDATE_WAKE_PHRASE
        intent.putExtra("assistant_name", name)
        intent.putExtra("wake_phrase", phrase)
        intent.putExtra("wake_word_enabled", enabled)
        try {
            ContextCompat.startForegroundService(this, intent)
        } catch (_: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun loadInstalledApps() {
        try {
            val pm = packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN, null)
            launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER)

            val resolvedActivities = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
            val allApps = pm.getInstalledApplications(PackageManager.MATCH_ALL)

            val map = linkedMapOf<String, InstalledAppItem>()
            for (info in resolvedActivities) {
                val pkg = info.activityInfo?.packageName.orEmpty()
                if (pkg.isBlank()) continue
                val appInfo = info.activityInfo.applicationInfo
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                val isSys = if (appInfo != null) {
                    (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                } else {
                    false
                }
                val icon = drawableToBitmap(info.loadIcon(pm))
                map[pkg] = InstalledAppItem(pkg, label, isSys, icon)
            }

            for (app in allApps) {
                val pkg = app.packageName.orEmpty()
                if (pkg.isBlank() || map.containsKey(pkg)) continue
                val label = app.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                val isSys = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val icon = drawableToBitmap(app.loadIcon(pm))
                map[pkg] = InstalledAppItem(pkg, label, isSys, icon)
            }

            val sorted = map.values.sortedWith(
                compareBy<InstalledAppItem> { it.isSystemApp }
                    .thenBy { it.label.lowercase(Locale.getDefault()) }
            )
            installedAppList.clear()
            installedAppList.addAll(sorted)
        } catch (_: Exception) {
        }
    }

    private fun drawableToBitmap(drawable: Drawable?): Bitmap? {
        if (drawable == null) return null
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        return try {
            val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
            val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        } catch (_: Exception) {
            null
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

    private fun sanitizeRecognizedText(raw: String): String {
        var cleaned = raw.trim()
        while (cleaned.startsWith("Nghe rõ:", ignoreCase = true) || cleaned.startsWith("Nghe rõ", ignoreCase = true)) {
            cleaned = cleaned
                .replaceFirst("(?i)^nghe\\s+rõ\\s*:?\\s*".toRegex(), "")
                .trim()
        }
        return cleaned
    }

    private fun normalizeVietnamese(input: String): String {
        val temp = Normalizer.normalize(input.lowercase(Locale.getDefault()), Normalizer.Form.NFD)
        return temp.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .replace("đ", "d")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    private fun isPureWakeWord(clean: String): Boolean {
        val n = normalizeVietnamese(clean)
        val custom = normalizeVietnamese(wakePhraseState)
        val nameNorm = normalizeVietnamese(assistantNameState)
        return n == "ok tro ly" ||
            n == "hey tro ly" ||
            n == "nay tro ly" ||
            (custom.isNotBlank() && n == custom) ||
            (nameNorm.isNotBlank() && n == nameNorm)
    }

    private fun handleUserPrompt(rawInput: String, fromVoice: Boolean) {
        val prompt = sanitizeRecognizedText(rawInput)
        if (prompt.isEmpty() || isProcessingPrompt) return
        isProcessingPrompt = true

        try {
            spokenTextState = prompt
            loadSavedPreferences()

            val norm = normalizeVietnamese(prompt)
            val customNorm = normalizeVietnamese(wakePhraseState)

            val cleanedCommand = when {
                norm.startsWith("ok tro ly") ->
                    prompt.replaceFirst("(?i)^ok\\s+trợ\\s+lý[,:\\s-]*".toRegex(), "").trim()
                norm.startsWith("hey tro ly") ->
                    prompt.replaceFirst("(?i)^hey\\s+trợ\\s+lý[,:\\s-]*".toRegex(), "").trim()
                customNorm.isNotBlank() && norm.startsWith(customNorm) ->
                    prompt.substring(wakePhraseState.length.coerceAtMost(prompt.length))
                        .replace("^[,:\\s-]+".toRegex(), "")
                        .trim()
                else -> prompt
            }

            if (isPureWakeWord(prompt) && cleanedCommand.isBlank()) {
                val reply = "$assistantNameState đang nghe đây, anh cần tôi làm gì?"
                assistantReplyText = reply
                speakSafely(reply)
                return
            }

            val effectivePrompt = if (cleanedCommand.isNotBlank()) cleanedCommand else prompt
            val effectiveNorm = normalizeVietnamese(effectivePrompt)

            if (isMusicPlayCommand(effectiveNorm)) {
                val songQuery = extractMusicQuery(effectivePrompt)
                playMusicAuto(songQuery)
                return
            }

            if (isShoppingSearchCommand(effectiveNorm)) {
                val productQuery = extractProductQuery(effectivePrompt)
                showShoppingResultsInApp(productQuery)
                return
            }

            if (isCallCommand(effectiveNorm)) {
                val phoneOrName = extractCallTarget(effectivePrompt)
                placeCall(phoneOrName)
                return
            }

            if (isSmsOrReplyCommand(effectiveNorm)) {
                val targetAndMessage = extractSmsTargetAndBody(effectivePrompt)
                sendSmsOrReply(targetAndMessage.first, targetAndMessage.second)
                return
            }

            if (isOpenAppCommand(effectiveNorm)) {
                val appName = extractAppTarget(effectivePrompt)
                openInstalledAppByName(appName)
                return
            }

            val helpfulReply = buildSmartAssistantReply(effectivePrompt, effectiveNorm)
            assistantReplyText = helpfulReply
            speakSafely(helpfulReply)
        } finally {
            isProcessingPrompt = false
        }
    }

    private fun buildSmartAssistantReply(prompt: String, norm: String): String {
        return when {
            norm.contains("giup gi") || norm.contains("lam duoc gi") || norm.contains("chuc nang") ->
                "Tôi có thể đọc thông báo ứng dụng, trả lời câu hỏi, mở ứng dụng, gọi điện, nhắn tin, tự phát nhạc trực tuyến và mở trình duyệt gợi ý mua sắm ngay trên app."
            norm.contains("thoi tiet") || norm.contains("mua") ->
                "Trong 2 tiếng tới có thể có mưa rải rác, ra đường anh nhớ mang áo mưa hoặc theo dõi dự báo trực tiếp."
            norm.contains("thong bao") ->
                "Tôi có thể đọc các thông báo mới từ những ứng dụng anh đã chọn trong mục Đọc thông báo."
            norm.contains("gio") || norm.contains("may gio") -> {
                val now = SimpleDateFormat("HH:mm", Locale("vi", "VN")).format(Date())
                "Bây giờ là $now."
            }
            else ->
                "Đã ghi nhận yêu cầu \"$prompt\". Anh có thể ra lệnh mở app, gọi điện, nhắn tin, phát nhạc hoặc tìm mua sản phẩm để tôi thực hiện trực tiếp."
        }
    }

    private fun isMusicPlayCommand(norm: String): Boolean {
        return norm.startsWith("mo bai hat") ||
            norm.startsWith("phat bai hat") ||
            norm.startsWith("mo nhac") ||
            norm.startsWith("phat nhac") ||
            norm.startsWith("nghe bai") ||
            norm.startsWith("hat bai") ||
            norm.contains("cua tuan hung") ||
            norm.contains("bai hat ")
    }

    private fun extractMusicQuery(original: String): String {
        return sanitizeRecognizedText(original)
            .replace("(?i)^(mở|phát|nghe|hát)\\s+(bài\\s+hát|nhạc|bài)?\\s*".toRegex(), "")
            .trim()
            .ifBlank { original }
    }

    private fun playMusicAuto(songQuery: String) {
        val cleanSong = sanitizeRecognizedText(songQuery)
        val reply = "Đang mở và phát bài \"$cleanSong\" trên ứng dụng nghe nhạc trực tuyến."
        assistantReplyText = reply
        speakSafely(reply)

        val encoded = URLEncoder.encode(cleanSong, "UTF-8")
        val musicPackages = listOf(
            "com.zing.mp3",
            "com.google.android.apps.youtube.music",
            "com.google.android.youtube",
            "com.spotify.music",
            "com.nhaccuatui.android"
        )

        for (pkg in musicPackages) {
            val match = installedAppList.firstOrNull { it.packageName.equals(pkg, ignoreCase = true) }
            if (match != null) {
                try {
                    val mediaIntent = Intent(actionPlayFromSearch)
                    mediaIntent.setPackage(pkg)
                    mediaIntent.putExtra(SearchManager.QUERY, cleanSong)
                    mediaIntent.putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                    mediaIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (mediaIntent.resolveActivity(packageManager) != null) {
                        startActivity(mediaIntent)
                        return
                    }
                    val launch = packageManager.getLaunchIntentForPackage(pkg)
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(launch)
                        return
                    }
                } catch (_: Exception) {
                }
            }
        }

        try {
            val genericSearch = Intent(actionPlayFromSearch)
            genericSearch.putExtra(SearchManager.QUERY, cleanSong)
            genericSearch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (genericSearch.resolveActivity(packageManager) != null) {
                startActivity(genericSearch)
                return
            }
        } catch (_: Exception) {
        }

        openExternalBrowser("https://m.youtube.com/results?search_query=$encoded")
    }

    private fun isShoppingSearchCommand(norm: String): Boolean {
        return norm.startsWith("tim ") ||
            norm.startsWith("tim giup") ||
            norm.startsWith("tim dum") ||
            norm.startsWith("mua ") ||
            norm.contains("dau goi") ||
            norm.contains("sua tam") ||
            norm.contains("lifebuoy") ||
            norm.contains("life bay") ||
            norm.contains("link ban") ||
            norm.contains("gia bao nhieu")
    }

    private fun extractProductQuery(original: String): String {
        val cleaned = sanitizeRecognizedText(original)
            .replace("(?i)^(tìm\\s+giùm\\s+tôi|tìm\\s+giúp\\s+tôi|tìm\\s+dùm\\s+tôi|tìm\\s+cho\\s+tôi|tìm|mua|xem\\s+giá)\\s*".toRegex(), "")
            .replace("(?i)^(link\\s+bán|chỗ\\s+bán|nơi\\s+bán)\\s*".toRegex(), "")
            .replace("(?i)\\blife\\s+bay\\b".toRegex(), "Lifebuoy")
            .trim()
        return cleaned.ifBlank { "dầu gội Lifebuoy" }
    }

    private fun showShoppingResultsInApp(productQuery: String) {
        val cleanQuery = sanitizeRecognizedText(productQuery).ifBlank { "dầu gội Lifebuoy" }
        val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
        shoppingSuggestions.clear()
        shoppingSuggestions.addAll(
            listOf(
                ShoppingSuggestion(
                    title = "Shopee",
                    subtitle = "Tìm & mua \"$cleanQuery\" • shopee.vn",
                    url = "https://shopee.vn/search?keyword=$encoded"
                ),
                ShoppingSuggestion(
                    title = "Google Mua sắm",
                    subtitle = "So sánh giá & link \"$cleanQuery\"",
                    url = "https://www.google.com/search?tbm=shop&q=$encoded"
                ),
                ShoppingSuggestion(
                    title = "TikTok Shop",
                    subtitle = "Gian hàng & sản phẩm \"$cleanQuery\"",
                    url = "https://www.tiktok.com/search?q=$encoded"
                ),
                ShoppingSuggestion(
                    title = "Lazada",
                    subtitle = "Mua \"$cleanQuery\" trên Lazada.vn",
                    url = "https://www.lazada.vn/catalog/?q=$encoded"
                )
            )
        )
        activeShoppingQuery = cleanQuery
        activeShoppingUrl = shoppingSuggestions.first().url
        showShoppingPanel = true

        val reply = "Đã mở trình duyệt trong app cho gợi ý sản phẩm $cleanQuery."
        assistantReplyText = reply
        speakSafely(reply)
    }

    private fun isCallCommand(norm: String): Boolean {
        return norm.startsWith("goi dien") || norm.startsWith("goi cho ") || norm.startsWith("call ")
    }

    private fun extractCallTarget(original: String): String {
        return sanitizeRecognizedText(original)
            .replace("(?i)^(gọi\\s+điện\\s+cho|gọi\\s+điện|gọi\\s+cho|gọi|call)\\s*".toRegex(), "")
            .trim()
    }

    private fun placeCall(target: String) {
        val digitsOnly = target.filter { it.isDigit() || it == '+' }
        val uri = if (digitsOnly.length >= 3) {
            Uri.parse("tel:$digitsOnly")
        } else {
            Uri.parse("tel:")
        }
        val reply = if (digitsOnly.length >= 3) {
            "Đang gọi tới $digitsOnly."
        } else {
            "Đang mở trình gọi điện cho $target."
        }
        assistantReplyText = reply
        speakSafely(reply)

        try {
            val callIntent = Intent(Intent.ACTION_DIAL, uri)
            callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(callIntent)
        } catch (_: Exception) {
        }
    }

    private fun isSmsOrReplyCommand(norm: String): Boolean {
        return norm.startsWith("nhan tin") ||
            norm.startsWith("gui tin nhan") ||
            norm.startsWith("tra loi tin nhan") ||
            norm.startsWith("sms ")
    }

    private fun extractSmsTargetAndBody(original: String): Pair<String, String> {
        val cleaned = sanitizeRecognizedText(original)
            .replace("(?i)^(nhắn\\s+tin\\s+cho|gửi\\s+tin\\s+nhắn\\s+cho|nhắn\\s+tin|gửi\\s+tin\\s+nhắn|trả\\s+lời\\s+tin\\s+nhắn|sms)\\s*".toRegex(), "")
            .trim()
        val parts = cleaned.split("\\s+nội\\s+dung\\s+|\\s+rằng\\s+|:".toRegex(), limit = 2)
        val target = parts.getOrNull(0)?.trim().orEmpty()
        val body = parts.getOrNull(1)?.trim().orEmpty()
        return target to body
    }

    private fun sendSmsOrReply(target: String, body: String) {
        val digits = target.filter { it.isDigit() || it == '+' }
        val smsUri = Uri.parse("smsto:$digits")
        val reply = if (body.isNotBlank()) {
            "Đã chuẩn bị tin nhắn trả lời: $body"
        } else {
            "Đang mở trình nhắn tin để trả lời."
        }
        assistantReplyText = reply
        speakSafely(reply)

        try {
            val intent = Intent(Intent.ACTION_SENDTO, smsUri)
            if (body.isNotBlank()) {
                intent.putExtra("sms_body", body)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun isOpenAppCommand(norm: String): Boolean {
        return norm.startsWith("mo ung dung") || norm.startsWith("mo app") || norm.startsWith("mo ")
    }

    private fun extractAppTarget(original: String): String {
        return sanitizeRecognizedText(original)
            .replace("(?i)^(mở\\s+ứng\\s+dụng|mở\\s+app|mở)\\s*".toRegex(), "")
            .trim()
    }

    private fun openInstalledAppByName(appName: String) {
        if (installedAppList.isEmpty()) {
            loadInstalledApps()
        }
        val targetNorm = normalizeVietnamese(appName)
        val found = installedAppList.firstOrNull { normalizeVietnamese(it.label) == targetNorm }
            ?: installedAppList.firstOrNull { normalizeVietnamese(it.label).contains(targetNorm) }

        if (found != null) {
            val reply = "Đang mở ${found.label}."
            assistantReplyText = reply
            speakSafely(reply)
            try {
                val launch = packageManager.getLaunchIntentForPackage(found.packageName)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launch)
                    return
                }
            } catch (_: Exception) {
            }
        }

        val fallbackReply = "Không tìm thấy ứng dụng \"$appName\" trên máy."
        assistantReplyText = fallbackReply
        speakSafely(fallbackReply)
    }

    private fun openExternalBrowser(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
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
        val clean = sanitizeRecognizedText(text)
        if (clean.isEmpty()) return
        ensureAudioAudible()

        var spoken = false
        try {
            assistantEngine?.speak(clean, assistantVolumePercentState)
            spoken = true
        } catch (_: Exception) {
            try {
                assistantEngine?.speak(clean)
                spoken = true
            } catch (_: Exception) {
            }
        }

        try {
            if (isFallbackTtsReady && fallbackTts != null) {
                applyVoiceSettings()
                val params = Bundle()
                params.putFloat(
                    TextToSpeech.Engine.KEY_PARAM_VOLUME,
                    (assistantVolumePercentState / 100f).coerceIn(0.05f, 1.0f)
                )
                fallbackTts?.speak(
                    clean,
                    TextToSpeech.QUEUE_FLUSH,
                    params,
                    "viluong_tts_${System.currentTimeMillis()}"
                )
                spoken = true
            }
        } catch (_: Exception) {
        }

        if (!spoken) {
            try {
                val intent = Intent(this, AssistantForegroundService::class.java)
                intent.action = AssistantForegroundService.ACTION_SPEAK
                intent.putExtra(AssistantForegroundService.EXTRA_TEXT, clean)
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
        if (isListeningState) return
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

    override fun onDestroy() {
        syncSavedVolumeToPrefs()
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

private fun extractBrowserFallbackUrl(intentUri: String): String? {
    val idx = intentUri.indexOf("browser_fallback_url=")
    if (idx < 0) return null
    val rawAfter = intentUri.substring(idx + "browser_fallback_url=".length)
    val encoded = rawAfter.substringBefore(";").trim()
    if (encoded.isBlank()) return null
    return try {
        URLDecoder.decode(encoded, "UTF-8")
    } catch (_: Exception) {
        encoded
    }
}

private fun tryOpenNativeAppForUrl(context: Context, url: String): Boolean {
    if (url.isBlank()) return false
    return try {
        if (url.startsWith("intent://", ignoreCase = true)) {
            val parsed = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
            parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(parsed)
            return true
        }

        val uri = Uri.parse(url)
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
        val host = uri.host?.lowercase(Locale.US).orEmpty()

        // Nếu là custom scheme (ví dụ shopee://...) thì mở trực tiếp nếu có app hỗ trợ
        if (scheme.isNotBlank() && scheme != "http" && scheme != "https") {
            val appIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (appIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(appIntent)
                return true
            }
            return false
        }

        // Nếu là link web của sàn (như Shopee) thì thử mở thẳng vào app sàn nếu đã cài
        val isMarketplaceLink = host.contains("shopee.vn") || host.contains("shopee.com")
        if (isMarketplaceLink) {
            val pm = context.packageManager
            val candidatePackages = listOf("com.shopee.vn", "com.shopee.id", "com.shopee.my")
            for (pkg in candidatePackages) {
                val launch = pm.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    val viewIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                        setPackage(pkg)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (viewIntent.resolveActivity(pm) != null) {
                        context.startActivity(viewIntent)
                        return true
                    }
                }
            }
        }
        false
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ShoppingWebOverlayDialog(
    query: String,
    currentUrl: String,
    suggestions: List<ShoppingSuggestion>,
    onUrlChanged: (String) -> Unit,
    onSelectSuggestion: (ShoppingSuggestion) -> Unit,
    onOpenExternal: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val glassBg = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFFFFFF).copy(alpha = 0.96f),
            Color(0xFFF1F5F9).copy(alpha = 0.95f)
        )
    )
    val glassCard = Color(0xFFFFFFFF).copy(alpha = 0.86f)
    val glassBorder = BorderStroke(1.dp, Color(0xFFCBD5E1).copy(alpha = 0.85f))

    LaunchedEffect(currentUrl) {
        if (currentUrl.isNotBlank() && (currentUrl.startsWith("http://") || currentUrl.startsWith("https://"))) {
            if (webViewRef?.url != currentUrl) {
                webViewRef?.loadUrl(currentUrl)
            }
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFF8FAFC),
            border = glassBorder
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(glassBg)
                    .padding(12.dp)
            ) {
                // Thanh tiêu đề trình duyệt riêng trắng Liquid Glass
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = glassCard,
                    border = glassBorder
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Trình duyệt • $query",
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentUrl,
                                color = Color(0xFF475569),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onClose,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A))
                        ) {
                            Text("Đóng", color = Color.White, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Thanh thẻ gợi ý nhanh
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.forEach { item ->
                        val selected = item.url == currentUrl
                        Surface(
                            modifier = Modifier
                                .width(185.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectSuggestion(item) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) Color(0xFFE0E7FF).copy(alpha = 0.92f) else glassCard,
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color(0xFF4F46E5) else Color(0xFFCBD5E1)
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = item.title,
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    color = Color(0xFF334155),
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Mở trình duyệt ngoài →",
                                    color = Color(0xFF2563EB),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.clickable { onOpenExternal(item.url) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Khung trình duyệt WebView nhúng trực tiếp trong app
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = glassBorder
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                                setBackgroundColor(android.graphics.Color.WHITE)
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val reqUrl = request?.url?.toString().orEmpty()
                                        if (reqUrl.isBlank()) return true

                                        // 1) Nếu là deep-link / intent / link sản phẩm có app đích trên máy -> mở app đó
                                        if (tryOpenNativeAppForUrl(context, reqUrl)) {
                                            return true
                                        }

                                        // 2) Nếu là intent:// và chưa có app -> lấy browser_fallback_url mở web bình thường
                                        if (reqUrl.startsWith("intent://", ignoreCase = true)) {
                                            val fallback = extractBrowserFallbackUrl(reqUrl)
                                            if (!fallback.isNullOrBlank()) {
                                                onUrlChanged(fallback)
                                                view?.loadUrl(fallback)
                                            }
                                            return true
                                        }

                                        // 3) Link http/https bình thường -> duyệt tiếp ngay trong WebView của app
                                        if (reqUrl.startsWith("http://") || reqUrl.startsWith("https://")) {
                                            onUrlChanged(reqUrl)
                                            return false
                                        }

                                        return true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        if (!url.isNullOrBlank()) {
                                            onUrlChanged(url)
                                        }
                                    }
                                }
                                webChromeClient = WebChromeClient()
                                loadUrl(currentUrl)
                                webViewRef = this
                            }
                        },
                        update = { wv ->
                            if (wv.url != currentUrl &&
                                currentUrl.isNotBlank() &&
                                (currentUrl.startsWith("http://") || currentUrl.startsWith("https://"))
                            ) {
                                wv.loadUrl(currentUrl)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (webViewRef?.canGoBack() == true) {
                                webViewRef?.goBack()
                            } else {
                                onClose()
                            }
                        },
                        border = glassBorder,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Quay lại", color = Color(0xFF0F172A))
                    }
                    OutlinedButton(
                        onClick = { webViewRef?.reload() },
                        border = glassBorder,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Tải lại", color = Color(0xFF0F172A))
                    }
                    OutlinedButton(
                        onClick = { onOpenExternal(currentUrl) },
                        border = glassBorder,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Trình duyệt", color = Color(0xFF1D4ED8))
                    }
                }
            }
        }
    }
}
