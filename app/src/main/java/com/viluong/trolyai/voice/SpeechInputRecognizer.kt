package com.viluong.trolyai.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

class SpeechInputRecognizer(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onPartialResult: ((String) -> Unit)? = null
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    @Volatile
    private var isListening = false

    @Volatile
    private var isReleased = false

    @Volatile
    private var hasDeliveredResult = false

    private var latestPartialText = ""

    private val completeSilenceMs = 2200L
    private val possiblyCompleteSilenceMs = 1600L
    private val minimumSpeechLengthMs = 1200L

    private val fallbackCommitRunnable = Runnable {
        if (!isReleased && isListening && !hasDeliveredResult && latestPartialText.isNotBlank()) {
            val textToSend = latestPartialText.trim()
            latestPartialText = ""
            hasDeliveredResult = true
            stopListeningInternal(notifyError = false)
            onResult(textToSend)
        }
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (isReleased) return null
        if (recognizer == null && SpeechRecognizer.isRecognitionAvailable(context)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(createListener())
            }
        }
        return recognizer
    }

    fun startListening() {
        mainHandler.removeCallbacksAndMessages(null)
        if (isReleased) return

        hasDeliveredResult = false
        latestPartialText = ""

        val rec = ensureRecognizer()
        if (rec == null) {
            isListening = false
            onError("Thiết bị không hỗ trợ nhận diện giọng nói")
            return
        }

        try {
            rec.cancel()
        } catch (_: Exception) {
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)

            // Chờ ngưng hẳn ~2.2 giây sau khi nói mới chốt câu, tránh cắt ngang khi nghỉ nhịp
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, completeSilenceMs)
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                possiblyCompleteSilenceMs
            )
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, minimumSpeechLengthMs)
        }

        isListening = true
        try {
            rec.startListening(intent)
        } catch (e: Exception) {
            isListening = false
            onError(e.message ?: "Không thể bật micro")
        }
    }

    fun stopListening() {
        mainHandler.removeCallbacksAndMessages(null)
        val pendingText = latestPartialText.trim()
        latestPartialText = ""
        stopListeningInternal(notifyError = false)
        if (!hasDeliveredResult && pendingText.isNotBlank()) {
            hasDeliveredResult = true
            onResult(pendingText)
        }
    }

    private fun stopListeningInternal(notifyError: Boolean) {
        isListening = false
        mainHandler.removeCallbacks(fallbackCommitRunnable)
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        if (notifyError && !isReleased) {
            onError("Đã dừng nghe")
        }
    }

    fun release() {
        isReleased = true
        isListening = false
        mainHandler.removeCallbacksAndMessages(null)
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            recognizer = null
        }
    }

    private fun createListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
            }

            override fun onBeginningOfSpeech() {
                mainHandler.removeCallbacks(fallbackCommitRunnable)
            }

            override fun onRmsChanged(rmsdB: Float) = Unit

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                // Nếu đã có text tạm và engine chưa kịp gọi onResults, chờ thêm 1.6s để chốt trọn câu
                mainHandler.removeCallbacks(fallbackCommitRunnable)
                if (!hasDeliveredResult && latestPartialText.isNotBlank()) {
                    mainHandler.postDelayed(fallbackCommitRunnable, possiblyCompleteSilenceMs)
                }
            }

            override fun onError(error: Int) {
                mainHandler.removeCallbacks(fallbackCommitRunnable)
                val wasListening = isListening
                isListening = false

                // Nếu đã kịp thu được câu nói tạm trước khi engine báo lỗi im lặng/no-match thì chốt luôn câu đó
                val fallbackText = latestPartialText.trim()
                latestPartialText = ""
                if (!hasDeliveredResult && fallbackText.isNotBlank() &&
                    (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                ) {
                    hasDeliveredResult = true
                    onResult(fallbackText)
                    return
                }

                // Không tự động bật mic lại theo vòng lặp 2 giây
                if (!isReleased && wasListening && !hasDeliveredResult) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Lỗi âm thanh micro"
                        SpeechRecognizer.ERROR_CLIENT -> "Đã hủy phiên nghe"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Chưa cấp quyền micro"
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Lỗi kết nối mạng"
                        SpeechRecognizer.ERROR_NO_MATCH -> "Chưa nghe rõ câu nói"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Bộ nhận diện đang bận"
                        SpeechRecognizer.ERROR_SERVER -> "Lỗi máy chủ nhận diện"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Hết thời gian chờ nói"
                        else -> "Lỗi nhận diện ($error)"
                    }
                    onError(message)
                }
            }

            override fun onResults(results: Bundle?) {
                mainHandler.removeCallbacks(fallbackCommitRunnable)
                isListening = false
                if (hasDeliveredResult || isReleased) return

                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val bestText = matches?.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                    .ifBlank { latestPartialText.trim() }

                latestPartialText = ""
                if (bestText.isNotBlank()) {
                    hasDeliveredResult = true
                    onResult(bestText.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                    })
                } else {
                    onError("Không nhận được nội dung nói")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (isReleased || hasDeliveredResult) return
                val partialMatches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partialText = partialMatches?.lastOrNull { it.isNotBlank() }?.trim().orEmpty()
                if (partialText.isNotBlank()) {
                    latestPartialText = partialText
                    onPartialResult?.invoke(partialText)
                    mainHandler.removeCallbacks(fallbackCommitRunnable)
                    mainHandler.postDelayed(fallbackCommitRunnable, completeSilenceMs)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
    }
}
