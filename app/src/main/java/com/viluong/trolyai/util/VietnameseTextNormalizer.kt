package com.viluong.trolyai.util

import com.viluong.trolyai.model.NotificationFilterSettings
import java.text.Normalizer
import java.util.regex.Matcher
import java.util.regex.Pattern

object VietnameseTextNormalizer {

    private val digitWords = mapOf(
        '0' to "không",
        '1' to "một",
        '2' to "hai",
        '3' to "ba",
        '4' to "bốn",
        '5' to "năm",
        '6' to "sáu",
        '7' to "bảy",
        '8' to "tám",
        '9' to "chín"
    )

    private val emojiMap = mapOf(
        "😊" to "mỉm cười",
        "😄" to "cười tươi",
        "😁" to "cười rạng rỡ",
        "😂" to "cười ra nước mắt",
        "🤣" to "cười lăn lộn",
        "❤️" to "trái tim đỏ",
        "❤" to "trái tim",
        "💕" to "đôi tim",
        "🔥" to "ngọn lửa",
        "👍" to "thích",
        "🙏" to "cảm ơn",
        "😍" to "thả tim",
        "😘" to "gửi nụ hôn",
        "😢" to "buồn",
        "😭" to "khóc",
        "😡" to "giận dữ",
        "🎉" to "chúc mừng",
        "💰" to "tiền",
        "💸" to "tiền bay",
        "📱" to "điện thoại",
        "✅" to "đã xong",
        "⚠️" to "cảnh báo"
    )

    fun normalizeForSpeech(raw: String, filters: NotificationFilterSettings): String {
        if (raw.isBlank()) return ""
        var text = raw.trim()

        if (filters.replaceUrlWithPhrase) {
            text = text.replace(
                Regex("""https?://\S+|www\.\S+""", RegexOption.IGNORE_CASE),
                " có kèm đường link "
            )
        }

        if (filters.readEmojiAsText) {
            emojiMap.forEach { (emoji, label) ->
                text = text.replace(emoji, " $label ")
            }
            text = stripRemainingEmojis(text)
        }

        if (filters.readMoneyInWords) {
            text = replaceMoneyExpressions(text)
        }

        if (filters.readOtpDigitByDigit) {
            text = replaceOtpCodes(text)
        }

        if (filters.readPhoneDigitByDigit) {
            text = replacePhoneNumbers(text)
        }

        if (filters.summarizeLongMessages && text.length > 150) {
            val sentences = text.split(Regex("""(?<=[.!?…])\s+""")).filter { it.isNotBlank() }
            text = if (sentences.size >= 2) {
                "Tóm tắt: ${sentences.take(2).joinToString(". ")}"
            } else {
                "Tóm tắt: ${text.take(140)}..."
            }
        }

        if (filters.pauseOnPunctuation) {
            text = text.replace(Regex("""\s*([.,!?:;])\s*""")) { match ->
                " ${match.groupValues[1]} "
            }
        }

        return text.replace(Regex("""\s+"""), " ").trim()
    }

    private fun replaceMoneyExpressions(input: String): String {
        val pattern = Pattern.compile(
            """(\d{1,3}(?:[.,]\d{3})+|\d+(?:[.,]\d+)?)\s*(?:vnđ|vnd|đồng|đ)\b""",
            Pattern.CASE_INSENSITIVE
        )
        val matcher = pattern.matcher(input)
        val sb = StringBuffer()
        while (matcher.find()) {
            val rawNum = matcher.group(1) ?: continue
            val cleanLong = rawNum.replace(".", "").replace(",", "").toLongOrNull()
            val spoken = if (cleanLong != null) {
                formatVietnameseMoney(cleanLong)
            } else {
                "$rawNum đồng"
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(spoken))
        }
        matcher.appendTail(sb)
        return sb.toString()
    }

    private fun formatVietnameseMoney(amount: Long): String {
        return when {
            amount >= 1_000_000_000L -> {
                val ty = amount / 1_000_000_000L
                val trieu = (amount % 1_000_000_000L) / 1_000_000L
                if (trieu > 0) "$ty tỷ $trieu triệu đồng" else "$ty tỷ đồng"
            }
            amount >= 1_000_000L -> {
                val trieu = amount / 1_000_000L
                val nghin = (amount % 1_000_000L) / 1_000L
                if (nghin > 0) "$trieu triệu $nghin nghìn đồng" else "$trieu triệu đồng"
            }
            amount >= 1_000L -> {
                val nghin = amount / 1_000L
                val le = amount % 1_000L
                if (le > 0) "$nghin nghìn $le đồng" else "$nghin nghìn đồng"
            }
            else -> "$amount đồng"
        }
    }

    private fun replaceOtpCodes(input: String): String {
        val pattern = Pattern.compile(
            """(?:mã\s*(?:otp|xác\s*thực|pin)?\s*(?:là|:)?\s*)(\d{4,8})\b""",
            Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE
        )
        val matcher = pattern.matcher(input)
        val sb = StringBuffer()
        while (matcher.find()) {
            val code = matcher.group(1) ?: continue
            val spokenDigits = code.map { digitWords[it] ?: it.toString() }.joinToString(" ")
            matcher.appendReplacement(sb, Matcher.quoteReplacement("mã $spokenDigits"))
        }
        matcher.appendTail(sb)
        return sb.toString()
    }

    private fun replacePhoneNumbers(input: String): String {
        val pattern = Pattern.compile("""(?<!\d)(?:\+?84|0)(?:[.\s-]?\d){8,10}(?!\d)""")
        val matcher = pattern.matcher(input)
        val sb = StringBuffer()
        while (matcher.find()) {
            val digitsOnly = matcher.group().filter { it.isDigit() }
            if (digitsOnly.length in 9..11) {
                val spoken = digitsOnly.map { digitWords[it] ?: it.toString() }.joinToString(" ")
                matcher.appendReplacement(sb, Matcher.quoteReplacement(spoken))
            }
        }
        matcher.appendTail(sb)
        return sb.toString()
    }

    private fun stripRemainingEmojis(input: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < input.length) {
            val cp = input.codePointAt(i)
            val charCount = Character.charCount(cp)
            val isEmoji = cp in 0x1F300..0x1FAFF ||
                cp in 0x2600..0x27BF ||
                cp == 0xFE0F ||
                cp == 0x200D
            if (!isEmoji) {
                sb.appendCodePoint(cp)
            }
            i += charCount
        }
        return sb.toString()
    }

    fun removeDiacritics(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        return normalized
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase()
            .trim()
    }
}
