package com.viluong.trolyai.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

data class VoiceOption(
    val id: String,
    val displayName: String,
    val voice: Voice?
)

class SpeechInputRecognizer(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Thiết bị không hỗ trợ nhận diện giọng nói")
            return
        }
        release()
        val sr = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit

                override fun onError(error: Int) {
                    onError("Lỗi micro: $error")
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        onResult(text)
                    } else {
                        onError("Không nghe rõ")
                    }
                }
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        recognizer = sr
        sr.startListening(intent)
    }

    fun stopListening() {
        recognizer?.stopListening()
    }

    fun release() {
        recognizer?.destroy()
        recognizer = null
    }
}

class VoiceAssistantEngine(
    private val context: Context,
    private val onReady: (Boolean) -> Unit = {}
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var isReady = false
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null

    private var selectedVoiceId: String = ""
    private var speechRate: Float = 1.0f
    private var speechPitch: Float = 1.0f

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("vi", "VN"))
            isReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
            val voices = getAvailableVietnameseVoices()
            if (voices.isNotEmpty() && selectedVoiceId.isEmpty()) {
                setVoiceById(voices.first().id)
            }
        }
        onReady(isReady)
    }

    fun getAvailableVietnameseVoices(): List<VoiceOption> {
        val engine = tts ?: return emptyList()
        val viVoices = engine.voices
            ?.filter { it.locale.language.equals("vi", ignoreCase = true) }
            ?.sortedBy { it.name }
            .orEmpty()

        if (viVoices.isEmpty()) {
            return listOf(VoiceOption("default_vi", "Giọng tiếng Việt mặc định", null))
        }

        return viVoices.mapIndexed { index, v ->
            val quality = if (v.quality >= Voice.QUALITY_HIGH) "Chất lượng cao" else "Tiêu chuẩn"
            val network = if (v.isNetworkConnectionRequired) "Online" else "Offline"
            VoiceOption(
                id = v.name,
                displayName = "Giọng Việt ${index + 1} ($quality • $network)",
                voice = v
            )
        }
    }

    fun setVoiceById(voiceId: String) {
        selectedVoiceId = voiceId
        val target = tts?.voices?.firstOrNull { it.name == voiceId }
        if (target != null) {
            tts?.voice = target
        }
    }

    fun setTone(rate: Float, pitch: Float) {
        speechRate = rate.coerceIn(0.6f, 1.6f)
        speechPitch = pitch.coerceIn(0.7f, 1.4f)
        tts?.setSpeechRate(speechRate)
        tts?.setPitch(speechPitch)
    }

    fun speak(
        text: String,
        assistantVolumePercent: Int = 70,
        duckMedia: Boolean = true,
        normalizeBeforeSpeak: Boolean = true
    ) {
        if (!isReady) return
        val finalText = if (normalizeBeforeSpeak) VietnameseTextNormalizer.normalize(text) else text

        if (duckMedia) {
            requestDuckFocus()
        }

        val maxRing = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION)
        val targetVol = ((assistantVolumePercent / 100f) * maxRing).toInt().coerceIn(0, maxRing)
        audioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, targetVol, 0)

        tts?.setSpeechRate(speechRate)
        tts?.setPitch(speechPitch)
        tts?.speak(finalText, TextToSpeech.QUEUE_FLUSH, null, "UTTERANCE_${System.currentTimeMillis()}")
    }

    private fun requestDuckFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(true)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    fun release() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        }
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
