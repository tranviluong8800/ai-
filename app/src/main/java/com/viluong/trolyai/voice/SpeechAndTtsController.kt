package com.viluong.trolyai.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

class SpeechAndTtsController(
    private val context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalUtterance: (String) -> Unit,
    private val onListeningStateChanged: (Boolean) -> Unit,
    private val onSpeakingStateChanged: (Boolean) -> Unit,
    private val onErrorMessage: (String) -> Unit
) {

    companion object {
        const val FINAL_SILENCE_MS = 2200L
        const val POTENTIAL_SILENCE_MS = 1600L
        const val RELISTEN_GUARD_MS = 2000L
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeakText: String? = null
    private var pendingSpeakDuckMusic: Boolean = true
    private var pendingSpeakVolumePercent: Int = 70
    private var pendingSpeakOnDone: (() -> Unit)? = null

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var lastMicStartTimestamp = 0L
    private var lastBotSpeechEndTimestamp = 0L
    private var lastRecognizedText = ""
    private var currentOnDoneCallback: (() -> Unit)? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private val finalizeRunnable = Runnable {
        if (lastRecognizedText.isNotBlank()) {
            val textToSend = lastRecognizedText.trim()
            lastRecognizedText = ""
            stopListening()
            onFinalUtterance(textToSend)
        }
    }

    private val potentialPauseRunnable = Runnable {
        if (lastRecognizedText.isNotBlank()) {
            onPartialResult(lastRecognizedText.trim())
        }
    }

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val viLocale = Locale("vi", "VN")
                val res = tts?.setLanguage(viLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.getDefault()
                }
                ttsReady = true
                setupUtteranceListener()
                pendingSpeakText?.let { queued ->
                    val duck = pendingSpeakDuckMusic
                    val vol = pendingSpeakVolumePercent
                    val done = pendingSpeakOnDone
                    pendingSpeakText = null
                    pendingSpeakOnDone = null
                    speak(queued, duck, vol, done)
                }
            }
        }
    }

    private fun setupUtteranceListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    onSpeakingStateChanged(true)
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    lastBotSpeechEndTimestamp = System.currentTimeMillis()
                    releaseAudioFocus()
                    onSpeakingStateChanged(false)
                    val callback = currentOnDoneCallback
                    currentOnDoneCallback = null
                    callback?.invoke()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    lastBotSpeechEndTimestamp = System.currentTimeMillis()
                    releaseAudioFocus()
                    onSpeakingStateChanged(false)
                    val callback = currentOnDoneCallback
                    currentOnDoneCallback = null
                    callback?.invoke()
                }
            }
        })
    }

    fun speak(
        text: String,
        duckMusic: Boolean = true,
        volumePercent: Int = 70,
        onDone: (() -> Unit)? = null
    ) {
        if (text.isBlank()) {
            onDone?.invoke()
            return
        }
        stopListening()
        if (!ttsReady) {
            pendingSpeakText = text
            pendingSpeakDuckMusic = duckMusic
            pendingSpeakVolumePercent = volumePercent
            pendingSpeakOnDone = onDone
            return
        }
        currentOnDoneCallback = onDone
        if (duckMusic) {
            requestDuckFocus()
        }
        val params = Bundle().apply {
            val volFloat = (volumePercent.coerceIn(0, 100) / 100f)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volFloat)
        }
        val utteranceId = "utt_${UUID.randomUUID()}"
        val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result == TextToSpeech.ERROR) {
            releaseAudioFocus()
            onSpeakingStateChanged(false)
            currentOnDoneCallback = null
            onDone?.invoke()
        }
    }

    fun startListening(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && (now - lastMicStartTimestamp < RELISTEN_GUARD_MS || now - lastBotSpeechEndTimestamp < RELISTEN_GUARD_MS)) {
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onErrorMessage("Thiết bị chưa hỗ trợ nhận diện giọng nói.")
            return
        }
        mainHandler.post {
            cancelTimers()
            lastRecognizedText = ""
            destroyRecognizerQuietly()
            lastMicStartTimestamp = System.currentTimeMillis()

            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    onListeningStateChanged(true)
                }

                override fun onBeginningOfSpeech() {
                    cancelTimers()
                }

                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    schedulePauseTimers()
                }

                override fun onError(error: Int) {
                    isListening = false
                    onListeningStateChanged(false)
                    if (lastRecognizedText.isNotBlank()) {
                        val text = lastRecognizedText.trim()
                        lastRecognizedText = ""
                        onFinalUtterance(text)
                    } else if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_CLIENT) {
                        onErrorMessage("Lỗi micro (mã $error)")
                    }
                }

                override fun onResults(results: Bundle?) {
                    cancelTimers()
                    isListening = false
                    onListeningStateChanged(false)
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty().ifBlank { lastRecognizedText.trim() }
                    lastRecognizedText = ""
                    if (best.isNotBlank()) {
                        onFinalUtterance(best)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull()?.trim().orEmpty()
                    if (partial.isNotBlank()) {
                        lastRecognizedText = partial
                        onPartialResult(partial)
                        schedulePauseTimers()
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, FINAL_SILENCE_MS)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, POTENTIAL_SILENCE_MS)
            }

            speechRecognizer = recognizer
            try {
                recognizer.startListening(intent)
            } catch (e: Exception) {
                isListening = false
                onListeningStateChanged(false)
                onErrorMessage("Không mở được micro: ${e.message}")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            cancelTimers()
            isListening = false
            onListeningStateChanged(false)
            destroyRecognizerQuietly()
        }
    }

    private fun schedulePauseTimers() {
        mainHandler.removeCallbacks(potentialPauseRunnable)
        mainHandler.removeCallbacks(finalizeRunnable)
        mainHandler.postDelayed(potentialPauseRunnable, POTENTIAL_SILENCE_MS)
        mainHandler.postDelayed(finalizeRunnable, FINAL_SILENCE_MS)
    }

    private fun cancelTimers() {
        mainHandler.removeCallbacks(potentialPauseRunnable)
        mainHandler.removeCallbacks(finalizeRunnable)
    }

    private fun destroyRecognizerQuietly() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
        }
    }

    private fun requestDuckFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .build()
            audioFocusRequest = req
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

    private fun releaseAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }

    fun shutdown() {
        stopListening()
        releaseAudioFocus()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
