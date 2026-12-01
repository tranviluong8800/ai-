package com.viluong.trolyai.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.viluong.trolyai.MainActivity
import java.text.Normalizer
import java.util.Locale

class AssistantForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "viluong_assistant_service_channel"
        const val NOTIFICATION_ID = 1086
        const val ACTION_START_WAKE_LISTENER = "com.viluong.trolyai.action.START_WAKE_LISTENER"
        const val ACTION_STOP_WAKE_LISTENER = "com.viluong.trolyai.action.STOP_WAKE_LISTENER"
        const val ACTION_UPDATE_WAKE_PHRASE = "com.viluong.trolyai.action.UPDATE_WAKE_PHRASE"
        const val ACTION_SPEAK = "com.viluong.trolyai.action.SPEAK"
        const val EXTRA_TEXT = "extra_text"
    }

    private val prefsName = "viluong_assistant_prefs"
    private val mainHandler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private var isServiceActive = true
    private var isWakeWordActive = true
    private var wakePhrase = "hey trợ lý"
    private var assistantName = "Trợ lý"
    private var isListeningWake = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        acquireWakeLock()
        loadPrefs()
        initTts()
        startForegroundSafe("Đánh thức \"$wakePhrase\" đang hoạt động")
        if (isServiceActive && isWakeWordActive) {
            scheduleWakeListen(350L)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        loadPrefs()

        when (intent?.action) {
            ACTION_STOP_WAKE_LISTENER -> {
                isWakeWordActive = false
                isServiceActive = false
                stopWakeRecognizer()
                startForegroundSafe("Trợ lý nền đang tạm tắt")
            }
            ACTION_UPDATE_WAKE_PHRASE -> {
                wakePhrase = intent.getStringExtra("wake_phrase")?.trim().orEmpty().ifBlank { wakePhrase }
                assistantName = intent.getStringExtra("assistant_name")?.trim().orEmpty().ifBlank { assistantName }
                isWakeWordActive = intent.getBooleanExtra("wake_word_enabled", true)
                isServiceActive = true
                startForegroundSafe("Đánh thức \"$wakePhrase\" đang hoạt động")
                if (isWakeWordActive) {
                    scheduleWakeListen(250L)
                } else {
                    stopWakeRecognizer()
                }
            }
            ACTION_SPEAK -> {
                val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
                if (text.isNotBlank()) {
                    speakText(text)
                }
                startForegroundSafe("Đánh thức \"$wakePhrase\" đang hoạt động")
            }
            else -> {
                isServiceActive = true
                isWakeWordActive = intent?.getBooleanExtra("wake_word_enabled", isWakeWordActive) ?: true
                wakePhrase = intent?.getStringExtra("wake_phrase")?.trim().orEmpty().ifBlank { wakePhrase }
                startForegroundSafe("Đánh thức \"$wakePhrase\" đang hoạt động")
                if (isWakeWordActive) {
                    scheduleWakeListen(350L)
                }
            }
        }

        return START_STICKY
    }

    private fun loadPrefs() {
        try {
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            isServiceActive = prefs.getBoolean("service_enabled", true)
            isWakeWordActive = prefs.getBoolean("wake_word_enabled", true)
            wakePhrase = prefs.getString("wake_phrase", "hey trợ lý")?.trim().orEmpty().ifBlank { "hey trợ lý" }
            assistantName = prefs.getString("assistant_name", "Trợ lý")?.trim().orEmpty().ifBlank { "Trợ lý" }
        } catch (_: Exception) {
        }
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "viluong:AssistantWakeLock")?.apply {
                setReferenceCounted(false)
                acquire(6 * 60 * 60 * 1000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Trợ Lý AI Chạy Ngầm",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Giữ Trợ Lý AI hoạt động nền và trên màn hình khóa"
                }
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.createNotificationChannel(channel)
            } catch (_: Exception) {
            }
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            action = "com.viluong.trolyai.action.WAKE_FROM_SERVICE"
            putExtra("start_listening", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pi = PendingIntent.getActivity(this, 2026, openIntent, flags)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Trợ Lý AI • $assistantName")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .build()
    }

    private fun startForegroundSafe(statusText: String) {
        try {
            startForeground(NOTIFICATION_ID, buildNotification(statusText))
        } catch (_: Exception) {
        }
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(this) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isTtsReady = true
                    val res = tts?.setLanguage(Locale("vi", "VN"))
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.language = Locale.getDefault()
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun speakText(text: String) {
        if (!isTtsReady || text.isBlank()) return
        try {
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val volPct = prefs.getInt("assistant_volume_percent", 70).coerceIn(0, 100)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, (volPct / 100f).coerceIn(0.05f, 1.0f))
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "svc_tts_${System.currentTimeMillis()}")
        } catch (_: Exception) {
        }
    }

    private fun normalize(text: String): String {
        val nfd = Normalizer.normalize(text.lowercase(Locale.getDefault()), Normalizer.Form.NFD)
        return nfd.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .replace("đ", "d")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    private fun matchesWakeWord(heard: String): Boolean {
        val h = normalize(heard)
        if (h.isBlank()) return false
        val custom = normalize(wakePhrase)
        val nameNorm = normalize(assistantName)
        return (custom.isNotBlank() && h.contains(custom)) ||
            h.contains("hey tro ly") ||
            h.contains("ok tro ly") ||
            h.contains("nay tro ly") ||
            (nameNorm.isNotBlank() && h.contains(nameNorm))
    }

    private fun scheduleWakeListen(delayMs: Long) {
        mainHandler.removeCallbacksAndMessages(null)
        if (!isServiceActive || !isWakeWordActive) return
        mainHandler.postDelayed({
            startWakeRecognizerOnce()
        }, delayMs)
    }

    private fun startWakeRecognizerOnce() {
        if (!isServiceActive || !isWakeWordActive) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return

        try {
            stopWakeRecognizer()
            val sr = SpeechRecognizer.createSpeechRecognizer(this)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListeningWake = true
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListeningWake = false
                }

                override fun onError(error: Int) {
                    isListeningWake = false
                    if (isServiceActive && isWakeWordActive) {
                        scheduleWakeListen(1400L)
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListeningWake = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val best = matches.firstOrNull().orEmpty()
                    if (matchesWakeWord(best)) {
                        triggerActivityWake(best)
                    }
                    if (isServiceActive && isWakeWordActive) {
                        scheduleWakeListen(1100L)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val partial = matches.firstOrNull().orEmpty()
                    if (matchesWakeWord(partial)) {
                        isListeningWake = false
                        stopWakeRecognizer()
                        triggerActivityWake(partial)
                        if (isServiceActive && isWakeWordActive) {
                            scheduleWakeListen(1800L)
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            sr.startListening(intent)
            speechRecognizer = sr
        } catch (_: Exception) {
            isListeningWake = false
            scheduleWakeListen(2000L)
        }
    }

    private fun triggerActivityWake(heardText: String) {
        try {
            val wakeIntent = Intent(this, MainActivity::class.java).apply {
                action = "com.viluong.trolyai.action.WAKE_TRIGGERED"
                putExtra("wake_command", heardText)
                putExtra("start_listening", true)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
            }
            startActivity(wakeIntent)
        } catch (_: Exception) {
        }
    }

    private fun stopWakeRecognizer() {
        isListeningWake = false
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (isServiceActive) {
            val restart = Intent(applicationContext, AssistantForegroundService::class.java).apply {
                action = ACTION_START_WAKE_LISTENER
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(restart)
                } else {
                    startService(restart)
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        stopWakeRecognizer()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
