package com.viluong.trolyai.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

data class VoiceOption(
    val id: String,
    val displayName: String,
    val voice: Voice? = null
)

class VoiceAssistantEngine(
    private val context: Context,
    private val onVoicesReady: (() -> Unit)? = null
) {
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var speechRate = 1.0f
    private var speechPitch = 1.0f
    private var selectedVoiceId = ""

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isReady = true
                    val viStatus = tts?.setLanguage(Locale("vi", "VN"))
                    if (viStatus == TextToSpeech.LANG_MISSING_DATA || viStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.language = Locale.getDefault()
                    }
                    applySettings()
                    onVoicesReady?.invoke()
                }
            }
        } catch (_: Exception) {
            isReady = false
        }
    }

    fun getAvailableVietnameseVoices(): List<VoiceOption> {
        val currentTts = tts ?: return emptyList()
        return try {
            val allVoices = currentTts.voices?.toList().orEmpty()
            val viVoices = allVoices.filter { v ->
                v.locale.language.equals("vi", ignoreCase = true)
            }
            val pool = if (viVoices.isNotEmpty()) viVoices else allVoices.filter { !it.isNetworkConnectionRequired }
            pool
                .sortedByDescending { if (it.locale.language.equals("vi", ignoreCase = true)) 1 else 0 }
                .take(12)
                .mapIndexed { index, v ->
                    val langLabel = if (v.locale.language.equals("vi", ignoreCase = true)) {
                        "Tiếng Việt"
                    } else {
                        v.locale.displayLanguage.ifBlank { "Hệ thống" }
                    }
                    VoiceOption(
                        id = v.name,
                        displayName = "$langLabel • Giọng ${index + 1}",
                        voice = v
                    )
                }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun setVoiceById(voiceId: String) {
        selectedVoiceId = voiceId
        applySettings()
    }

    fun setTone(rate: Float, pitch: Float) {
        speechRate = rate.coerceIn(0.5f, 2.0f)
        speechPitch = pitch.coerceIn(0.5f, 2.0f)
        applySettings()
    }

    private fun applySettings() {
        val currentTts = tts ?: return
        try {
            currentTts.setSpeechRate(speechRate)
            currentTts.setPitch(speechPitch)
            if (selectedVoiceId.isNotBlank() && selectedVoiceId != "default_system") {
                val chosen = currentTts.voices?.firstOrNull { it.name == selectedVoiceId }
                if (chosen != null) {
                    currentTts.voice = chosen
                }
            }
        } catch (_: Exception) {
        }
    }

    fun speak(text: String, volumePercent: Int = 70) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val currentTts = tts ?: return
        if (!isReady) return

        try {
            applySettings()
            val params = Bundle().apply {
                putFloat(
                    TextToSpeech.Engine.KEY_PARAM_VOLUME,
                    (volumePercent.coerceIn(0, 100) / 100f).coerceIn(0.05f, 1.0f)
                )
            }
            currentTts.speak(
                clean,
                TextToSpeech.QUEUE_FLUSH,
                params,
                "viluong_engine_${System.currentTimeMillis()}"
            )
        } catch (_: Exception) {
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            isReady = false
        }
    }
}
