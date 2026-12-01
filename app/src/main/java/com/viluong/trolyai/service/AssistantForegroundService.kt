package com.viluong.trolyai.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.viluong.trolyai.voice.VoiceAssistantEngine

class AssistantForegroundService : Service() {

    private var ttsEngine: VoiceAssistantEngine? = null
    private var ttsReady = false
    private var pendingSpeakText: String? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        try {
            startForeground(NOTIFICATION_ID, buildNotification("Trợ lý AI đang hoạt động"))
        } catch (_: Exception) {
        }

        try {
            ttsEngine = VoiceAssistantEngine(this) { ready ->
                ttsReady = ready
                if (ready && !pendingSpeakText.isNullOrBlank()) {
                    val textToSpeak = pendingSpeakText.orEmpty()
                    pendingSpeakText = null
                    ttsEngine?.speak(textToSpeak)
                }
            }
        } catch (_: Exception) {
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        try {
            startForeground(NOTIFICATION_ID, buildNotification("Trợ lý AI đang hoạt động"))
        } catch (_: Exception) {
        }

        if (intent?.action == ACTION_SPEAK) {
            val text = intent.getStringExtra(EXTRA_TEXT).orEmpty().trim()
            if (text.isNotEmpty()) {
                if (ttsReady) {
                    ttsEngine?.speak(text)
                } else {
                    pendingSpeakText = text
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        try {
            ttsEngine?.release()
        } catch (_: Exception) {
        }
        ttsEngine = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Dịch vụ Trợ lý AI",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(contentText: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Trợ lý AI thông minh")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "tro_ly_ai_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_SPEAK = "com.viluong.trolyai.ACTION_SPEAK"
        const val EXTRA_TEXT = "extra_text"
    }
}
