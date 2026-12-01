package com.viluong.trolyai.model

import androidx.compose.ui.graphics.Color

enum class AppTab(val title: String) {
    ASSISTANT("Trợ lý"),
    NOTIFICATIONS("Thông báo"),
    HISTORY("Lịch sử"),
    SETTINGS("Cài đặt")
}

enum class VioletShade(
    val id: String,
    val title: String,
    val hexRange: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val surfaceHex: Long
) {
    BRIGHT(
        id = "bright",
        title = "Tím Lam Rực Rỡ",
        hexRange = "#6D28D9 -> #2563EB",
        primaryHex = 0xFF6D28D9,
        secondaryHex = 0xFF2563EB,
        surfaceHex = 0xFF5B38C6
    ),
    TWILIGHT(
        id = "twilight",
        title = "Tím Đậm Hoàng Hôn",
        hexRange = "#4C1D95 -> #1D4ED8",
        primaryHex = 0xFF4C1D95,
        secondaryHex = 0xFF1D4ED8,
        surfaceHex = 0xFF43289E
    ),
    DEEP_NIGHT(
        id = "deep_night",
        title = "Nền Tím Đêm Sâu",
        hexRange = "#2E1065 -> #1E3A8A",
        primaryHex = 0xFF2E1065,
        secondaryHex = 0xFF1E3A8A,
        surfaceHex = 0xFF2B1A6E
    );

    val primaryColor: Color get() = Color(primaryHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val cardColor: Color get() = Color(surfaceHex).copy(alpha = 0.78f)
}

data class NotificationFilterSettings(
    val pauseOnPunctuation: Boolean = true,
    val readMoneyInWords: Boolean = true,
    val readPhoneDigitByDigit: Boolean = true,
    val replaceUrlWithPhrase: Boolean = true,
    val readEmojiAsText: Boolean = true,
    val readOtpDigitByDigit: Boolean = true,
    val summarizeLongMessages: Boolean = true
)

data class AssistantSettingsState(
    val violetShade: VioletShade = VioletShade.BRIGHT,
    val glass3DEffect: Boolean = true,
    val waveMicAnimation: Boolean = true,
    val assistantVolumePercent: Int = 70,
    val autoDuckMusic: Boolean = true,
    val weatherRepeatMinutes: Int = 30,
    val assistantEnabled: Boolean = true,
    val continuousWakeWord: Boolean = true,
    val lockScreenActivation: Boolean = true,
    val runInBackgroundMedia: Boolean = true,
    val filterSettings: NotificationFilterSettings = NotificationFilterSettings()
)

data class ChatTurn(
    val id: Long,
    val sender: String,
    val text: String,
    val timestamp: String,
    val actionSummary: String? = null
)

data class ReadNotificationItem(
    val id: Long,
    val packageName: String,
    val appLabel: String,
    val rawText: String,
    val normalizedText: String,
    val timestamp: String
)

data class BrowserTargetState(
    val queryOrUrl: String,
    val title: String = "Kết quả mua sắm"
)
