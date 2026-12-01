package com.viluong.trolyai.voice

import com.viluong.trolyai.model.NotificationFilterSettings
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale

object VietnameseTextNormalizer {

    fun removeDiacritics(input: String): String {
        val replaced = input
            .replace('đ', 'd')
            .replace('Đ', 'D')
        val normalized = Normalizer.normalize(replaced, Normalizer.Form.NFD)
        return normalized
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale("vi", "VN"))
            .trim()
    }

    fun normalizeForSpeech(
        rawText: String,
        filterSettings: NotificationFilterSettings
    ): String {
        return normalize(
            rawText = rawText,
            convertMoney = filterSettings.readMoneyInWords,
            readPhoneDigits = filterSettings.readPhoneDigitByDigit,
            replaceLinks = filterSettings.replaceUrlWithPhrase,
            convertEmojis = filterSettings.readEmojiAsText,
            readOtpDigits = filterSettings.readOtpDigitByDigit,
            distinguishDayNight = true
        )
    }

    fun normalize(
        rawText: String,
        convertMoney: Boolean = true,
        readPhoneDigits: Boolean = true,
        replaceLinks: Boolean = true,
        convertEmojis: Boolean = true,
        readOtpDigits: Boolean = true,
        distinguishDayNight: Boolean = true
    ): String {
        var text = rawText

        if (replaceLinks) {
            text = text.replace(Regex("https?://\\S+"), "có kèm đường link")
        }

        text = text.replace(Regex("\\bck\\b", RegexOption.IGNORE_CASE), "chuyển khoản")
        text = text.replace(Regex("\\bstk\\b", RegexOption.IGNORE_CASE), "số tài khoản")
        text = text.replace(Regex("\\botp\\b", RegexOption.IGNORE_CASE), "mã ô tê phê")

        if (readOtpDigits) {
            text = text.replace(Regex("\\b\\d{4,8}\\b")) { match ->
                match.value.map { digitToVietnamese(it) }.joinToString(" ")
            }
        }

        if (readPhoneDigits) {
            text = text.replace(Regex("\\b0\\d{9,10}\\b")) { match ->
                match.value.map { digitToVietnamese(it) }.joinToString(" ")
            }
        }

        if (convertMoney) {
            text = text.replace(
                Regex("(\\d{1,3}(?:[.,]\\d{3})+\\s*(?:đ|vnđ)?|\\b\\d{4,}\\s*(?:đ|vnđ))", RegexOption.IGNORE_CASE)
            ) { match ->
                val cleanNumber = match.value
                    .replace(Regex("(đ|vnđ)", RegexOption.IGNORE_CASE), "")
                    .replace(".", "")
                    .replace(",", "")
                    .trim()
                    .toLongOrNull()
                if (cleanNumber != null) "${numberToVietnameseWords(cleanNumber)} đồng" else match.value
            }
        }

        if (convertEmojis) {
            text = text
                .replace("😊", "mặt cười")
                .replace("❤️", "trái tim")
                .replace("😍", "thích thú")
                .replace("☔", "mưa")
        }

        if (distinguishDayNight) {
            val hour = Calendar.getInstance(Locale("vi", "VN")).get(Calendar.HOUR_OF_DAY)
            val periodLabel = when (hour) {
                in 5..10 -> "buổi sáng"
                in 11..13 -> "buổi trưa"
                in 14..17 -> "buổi chiều"
                in 18..21 -> "buổi tối"
                else -> "buổi đêm"
            }
            text = text.replace(Regex("\\bbây giờ là\\s*(\\d{1,2})\\s*(?:g|giờ)\\b", RegexOption.IGNORE_CASE)) { m ->
                val h = m.groupValues[1]
                "bây giờ là $h giờ $periodLabel"
            }
        }

        return text.trim()
    }

    fun buildTwoHourWeatherAlert(leadHours: Int = 2, targetHour: Int = 12, condition: String = "mưa"): String {
        return "Trong $leadHours tiếng nữa, lúc $targetHour giờ sẽ có $condition, bạn ra đường nhớ mang theo áo mưa hoặc hạn chế đi ra đường nhé."
    }

    private fun digitToVietnamese(ch: Char): String = when (ch) {
        '0' -> "không"
        '1' -> "một"
        '2' -> "hai"
        '3' -> "ba"
        '4' -> "bốn"
        '5' -> "năm"
        '6' -> "sáu"
        '7' -> "bảy"
        '8' -> "tám"
        '9' -> "chín"
        else -> ch.toString()
    }

    fun numberToVietnameseWords(value: Long): String {
        if (value == 0L) return "không"
        if (value >= 1_000_000L && value % 1_000_000L == 0L) {
            return "${numberToVietnameseWords(value / 1_000_000L)} triệu"
        }
        if (value >= 1_000L && value % 1_000L == 0L) {
            return "${numberToVietnameseWords(value / 1_000L)} nghìn"
        }
        return value.toString().map { digitToVietnamese(it) }.joinToString(" ")
    }
}
