package com.viluong.trolyai.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

class SpeechInputRecognizer(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit = {}
) {
    private var recognizer: SpeechRecognizer? = null
    private var isListening = false

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            return null
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = Unit

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) = Unit

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        isListening = false
                    }

                    override fun onError(error: Int) {
                        isListening = false
                        val message = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Lỗi ghi âm micro"
                            SpeechRecognizer.ERROR_CLIENT -> "Lỗi trình nhận diện phía máy"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Thiếu quyền ghi âm"
                            SpeechRecognizer.ERROR_NETWORK -> "Lỗi kết nối mạng nhận diện giọng nói"
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Hết thời gian chờ kết nối mạng"
                            SpeechRecognizer.ERROR_NO_MATCH -> "Không nhận diện được lời nói"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Bộ nhận diện đang bận"
                            SpeechRecognizer.ERROR_SERVER -> "Lỗi máy chủ nhận diện giọng nói"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Không nghe thấy giọng nói"
                            else -> "Lỗi nhận diện giọng nói ($error)"
                        }
                        onError(message)
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val bestMatch = matches?.firstOrNull()?.trim().orEmpty()
                        if (bestMatch.isNotEmpty()) {
                            onResult(bestMatch)
                        } else {
                            onError("Không có kết quả giọng nói")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) = Unit

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }
        }
        return recognizer
    }

    fun startListening() {
        val sr = ensureRecognizer()
        if (sr == null) {
            onError("Thiết bị không hỗ trợ SpeechRecognizer")
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, Locale("vi", "VN").toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        try {
            stopListening()
            isListening = true
            sr.startListening(intent)
        } catch (e: Exception) {
            isListening = false
            onError(e.message ?: "Không thể khởi động micro")
        }
    }

    fun stopListening() {
        try {
            if (isListening) {
                recognizer?.stopListening()
            }
            recognizer?.cancel()
        } catch (_: Exception) {
        } finally {
            isListening = false
        }
    }

    fun release() {
        stopListening()
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            recognizer = null
        }
    }
}
