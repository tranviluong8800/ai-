package com.viluong.trolyai.data

import android.content.Context
import android.content.SharedPreferences
import com.viluong.trolyai.model.AssistantSettingsState
import com.viluong.trolyai.model.ChatTurn
import com.viluong.trolyai.model.NotificationFilterSettings
import com.viluong.trolyai.model.ReadNotificationItem
import com.viluong.trolyai.model.VioletShade
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AssistantPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("viluong_trolyai_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AssistantSettingsState> = _settings.asStateFlow()

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<ChatTurn>> = _history.asStateFlow()

    private val _notifications = MutableStateFlow(loadNotifications())
    val notifications: StateFlow<List<ReadNotificationItem>> = _notifications.asStateFlow()

    private fun loadSettings(): AssistantSettingsState {
        val shadeId = prefs.getString("violet_shade", VioletShade.BRIGHT.id) ?: VioletShade.BRIGHT.id
        val shade = VioletShade.entries.firstOrNull { it.id == shadeId } ?: VioletShade.BRIGHT
        return AssistantSettingsState(
            violetShade = shade,
            glass3DEffect = prefs.getBoolean("glass_3d_effect", true),
            waveMicAnimation = prefs.getBoolean("wave_mic_animation", true),
            assistantVolumePercent = prefs.getInt("assistant_volume_percent", 70).coerceIn(0, 100),
            autoDuckMusic = prefs.getBoolean("auto_duck_music", true),
            weatherRepeatMinutes = prefs.getInt("weather_repeat_minutes", 30),
            assistantEnabled = prefs.getBoolean("assistant_enabled", true),
            continuousWakeWord = prefs.getBoolean("continuous_wake_word", true),
            lockScreenActivation = prefs.getBoolean("lock_screen_activation", true),
            runInBackgroundMedia = prefs.getBoolean("run_in_background_media", true),
            filterSettings = NotificationFilterSettings(
                pauseOnPunctuation = prefs.getBoolean("f_pause_punct", true),
                readMoneyInWords = prefs.getBoolean("f_money_words", true),
                readPhoneDigitByDigit = prefs.getBoolean("f_phone_digits", true),
                replaceUrlWithPhrase = prefs.getBoolean("f_url_phrase", true),
                readEmojiAsText = prefs.getBoolean("f_emoji_text", true),
                readOtpDigitByDigit = prefs.getBoolean("f_otp_digits", true),
                summarizeLongMessages = prefs.getBoolean("f_summarize_long", true)
            )
        )
    }

    fun updateSettings(transform: (AssistantSettingsState) -> AssistantSettingsState) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.edit().apply {
            putString("violet_shade", updated.violetShade.id)
            putBoolean("glass_3d_effect", updated.glass3DEffect)
            putBoolean("wave_mic_animation", updated.waveMicAnimation)
            putInt("assistant_volume_percent", updated.assistantVolumePercent)
            putBoolean("auto_duck_music", updated.autoDuckMusic)
            putInt("weather_repeat_minutes", updated.weatherRepeatMinutes)
            putBoolean("assistant_enabled", updated.assistantEnabled)
            putBoolean("continuous_wake_word", updated.continuousWakeWord)
            putBoolean("lock_screen_activation", updated.lockScreenActivation)
            putBoolean("run_in_background_media", updated.runInBackgroundMedia)

            putBoolean("f_pause_punct", updated.filterSettings.pauseOnPunctuation)
            putBoolean("f_money_words", updated.filterSettings.readMoneyInWords)
            putBoolean("f_phone_digits", updated.filterSettings.readPhoneDigitByDigit)
            putBoolean("f_url_phrase", updated.filterSettings.replaceUrlWithPhrase)
            putBoolean("f_emoji_text", updated.filterSettings.readEmojiAsText)
            putBoolean("f_otp_digits", updated.filterSettings.readOtpDigitByDigit)
            putBoolean("f_summarize_long", updated.filterSettings.summarizeLongMessages)
            apply()
        }
    }

    fun setAssistantEnabled(enabled: Boolean) {
        updateSettings { it.copy(assistantEnabled = enabled) }
    }

    fun addHistoryTurn(sender: String, text: String, actionSummary: String? = null) {
        if (text.isBlank()) return
        val now = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val item = ChatTurn(
            id = System.currentTimeMillis(),
            sender = sender,
            text = text.trim(),
            timestamp = now,
            actionSummary = actionSummary
        )
        val next = (listOf(item) + _history.value).take(100)
        _history.value = next
        val arr = JSONArray()
        next.forEach { turn ->
            arr.put(
                JSONObject().apply {
                    put("id", turn.id)
                    put("sender", turn.sender)
                    put("text", turn.text)
                    put("timestamp", turn.timestamp)
                    put("actionSummary", turn.actionSummary ?: JSONObject.NULL)
                }
            )
        }
        prefs.edit().putString("chat_history_json", arr.toString()).apply()
    }

    fun clearHistory() {
        _history.value = emptyList()
        prefs.edit().remove("chat_history_json").apply()
    }

    private fun loadHistory(): List<ChatTurn> {
        val raw = prefs.getString("chat_history_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        ChatTurn(
                            id = obj.optLong("id", System.currentTimeMillis() + i),
                            sender = obj.optString("sender", "Trợ lý"),
                            text = obj.optString("text", ""),
                            timestamp = obj.optString("timestamp", ""),
                            actionSummary = obj.optString("actionSummary").takeIf {
                                it.isNotBlank() && it != "null"
                            }
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addReadNotification(item: ReadNotificationItem) {
        val next = (listOf(item) + _notifications.value).take(80)
        _notifications.value = next
        val arr = JSONArray()
        next.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("packageName", n.packageName)
                    put("appLabel", n.appLabel)
                    put("rawText", n.rawText)
                    put("normalizedText", n.normalizedText)
                    put("timestamp", n.timestamp)
                }
            )
        }
        prefs.edit().putString("read_notifications_json", arr.toString()).apply()
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
        prefs.edit().remove("read_notifications_json").apply()
    }

    private fun loadNotifications(): List<ReadNotificationItem> {
        val raw = prefs.getString("read_notifications_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        ReadNotificationItem(
                            id = obj.optLong("id", System.currentTimeMillis() + i),
                            packageName = obj.optString("packageName", ""),
                            appLabel = obj.optString("appLabel", "Ứng dụng"),
                            rawText = obj.optString("rawText", ""),
                            normalizedText = obj.optString("normalizedText", ""),
                            timestamp = obj.optString("timestamp", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
