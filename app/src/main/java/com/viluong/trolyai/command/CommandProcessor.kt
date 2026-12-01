package com.viluong.trolyai.command

import android.Manifest
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.viluong.trolyai.model.BrowserTargetState
import com.viluong.trolyai.util.VietnameseTextNormalizer

sealed class CommandExecutionResult {
    data class SpokenReply(val replyText: String, val tag: String = "Hội thoại") : CommandExecutionResult()
    data class OpenBrowserShopping(
        val target: BrowserTargetState,
        val replyText: String
    ) : CommandExecutionResult()
    data class ActionCompleted(
        val replyText: String,
        val tag: String,
        val openAppPackage: String? = null,
        val externalIntent: Intent? = null
    ) : CommandExecutionResult()
}

object CommandProcessor {

    private val knownAppAliases = mapOf(
        "zalo" to "com.zing.zalo",
        "messenger" to "com.facebook.orca",
        "mes" to "com.facebook.orca",
        "facebook" to "com.facebook.katana",
        "fb" to "com.facebook.katana",
        "youtube" to "com.google.android.youtube",
        "yt" to "com.google.android.youtube",
        "shopee" to "com.shopee.vn",
        "tiktok" to "com.ss.android.ugc.trill",
        "tik tok" to "com.ss.android.ugc.trill",
        "chrome" to "com.android.chrome",
        "google" to "com.google.android.googlequicksearchbox",
        "maps" to "com.google.android.apps.maps",
        "ban do" to "com.google.android.apps.maps",
        "dien thoai" to "com.android.dialer",
        "goi dien" to "com.android.dialer",
        "tin nhan" to "com.google.android.apps.messaging",
        "sms" to "com.google.android.apps.messaging",
        "cai dat" to "com.android.settings",
        "settings" to "com.android.settings"
    )

    private val wakeWords = listOf(
        "ok tro ly",
        "o ke tro ly",
        "okay tro ly",
        "hey tro ly",
        "tro ly oi"
    )

    fun isPureWakeWord(raw: String): Boolean {
        val clean = VietnameseTextNormalizer.removeDiacritics(raw)
            .replace(Regex("""[.,!?]+"""), "")
            .trim()
        return clean in wakeWords
    }

    fun stripWakeWordPrefix(raw: String): String {
        val clean = VietnameseTextNormalizer.removeDiacritics(raw).trim()
        for (w in wakeWords) {
            if (clean == w) return ""
            if (clean.startsWith("$w ")) {
                val after = raw.trim().drop(w.length).trim()
                return after.trimStart(',', '.', ':', ' ')
            }
        }
        return raw.trim()
    }

    fun processCommand(context: Context, rawInput: String): CommandExecutionResult {
        val trimmed = rawInput.trim()
        if (isPureWakeWord(trimmed)) {
            return CommandExecutionResult.SpokenReply("Có tôi đây", tag = "Đánh thức")
        }

        val commandText = stripWakeWordPrefix(trimmed).ifBlank { trimmed }
        val normalized = VietnameseTextNormalizer.removeDiacritics(commandText)

        // 1. Trò chuyện rủ đi nhậu vui vẻ, hài hước
        if (normalized.contains("di nhau") || normalized.contains("muon nhau") || normalized.contains("lam vai lon") || normalized.contains("lai rai")) {
            return CommandExecutionResult.SpokenReply(
                replyText = "Kèo này nghe mặn mà quá anh ơi! Bữa nay anh tính chốt quán nào, có cần em đặt bàn trước hay gọi thêm mấy em đào xinh tươi ngọt nước cho xôm tụ không? Nhậu thì nhậu chứ nhớ giữ sức khỏe và đừng tự chạy xe về nha anh!",
                tag = "Hội thoại hài hước"
            )
        }

        // 2. Lệnh mua sắm: "nơi bán ..."
        if (normalized.contains("noi ban")) {
            val idx = normalized.indexOf("noi ban")
            val keyword = commandText.drop(idx + "nơi bán".length)
                .replace(Regex("""^(cua|cho|voi|la|o dau)?\s*""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { "dép da đẹp" }
            return CommandExecutionResult.OpenBrowserShopping(
                target = BrowserTargetState(
                    queryOrUrl = keyword,
                    title = "Nơi bán: $keyword"
                ),
                replyText = "Đang tìm nơi bán $keyword cho anh đây."
            )
        }

        // 3. Gọi điện theo tên trong danh bạ hoặc số
        if (normalized.startsWith("goi ") || normalized.startsWith("goi dien ") || normalized.startsWith("call ")) {
            val targetName = commandText
                .replace(Regex("""^(gọi điện thoại cho|gọi điện cho|gọi cho|gọi|call)\s+""", RegexOption.IGNORE_CASE), "")
                .trim()
            return handleCallCommand(context, targetName)
        }

        // 4. Mở Zalo & nhắn tin
        if (normalized.contains("zalo") && (normalized.contains("nhan tin") || normalized.contains("gui tin") || normalized.contains("nt "))) {
            val afterRecipient = commandText
                .replace(Regex(""".*?(nhắn tin cho|gửi tin cho|nhắn cho|nt cho)\s+""", RegexOption.IGNORE_CASE), "")
                .trim()
            val zaloPkg = findInstalledPackage(context, "zalo") ?: "com.zing.zalo"
            val launchIntent = context.packageManager.getLaunchIntentForPackage(zaloPkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return CommandExecutionResult.ActionCompleted(
                replyText = if (afterRecipient.isNotBlank()) {
                    "Đang mở Zalo để nhắn tin cho $afterRecipient."
                } else {
                    "Đang mở Zalo cho anh."
                },
                tag = "Zalo",
                openAppPackage = zaloPkg,
                externalIntent = launchIntent
            )
        }

        // 5. Mở bài hát trên YouTube
        if (
            normalized.startsWith("mo bai ") ||
            normalized.startsWith("phat bai ") ||
            normalized.startsWith("nghe bai ") ||
            normalized.startsWith("mo nhac ") ||
            normalized.startsWith("phat nhac ") ||
            (normalized.contains("youtube") && (normalized.contains("bai ") || normalized.contains("cua ")))
        ) {
            val songQuery = commandText
                .replace(
                    Regex("""^(mở bài hát|mở bài|phát bài hát|phát bài|nghe bài|mở nhạc|phát nhạc|bật bài|mở trên youtube bài|trên youtube mở bài)\s+""", RegexOption.IGNORE_CASE),
                    ""
                )
                .replace(Regex("""\s+trên youtube$""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { commandText }

            val playIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Media.ENTRY_NAME)
                putExtra(SearchManager.QUERY, songQuery)
                putExtra(MediaStore.EXTRA_MEDIA_TITLE, songQuery)
                setPackage("com.google.android.youtube")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val resolved = if (playIntent.resolveActivity(context.packageManager) != null) {
                playIntent
            } else {
                Intent(Intent.ACTION_SEARCH).apply {
                    setPackage("com.google.android.youtube")
                    putExtra(SearchManager.QUERY, songQuery)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            return CommandExecutionResult.ActionCompleted(
                replyText = "Đang mở phát bài $songQuery trên YouTube.",
                tag = "YouTube",
                openAppPackage = "com.google.android.youtube",
                externalIntent = resolved
            )
        }

        // 6. Mở mọi ứng dụng đã cài trên thiết bị
        if (
            normalized.startsWith("mo ") ||
            normalized.startsWith("bat ") ||
            normalized.startsWith("vao ") ||
            normalized.startsWith("khoi dong ") ||
            normalized.startsWith("open ")
        ) {
            val appQuery = commandText
                .replace(
                    Regex("""^(mở ứng dụng|mở app|mở chương trình|mở|bật ứng dụng|bật app|bật|vào ứng dụng|vào app|vào|khởi động|open)\s+""", RegexOption.IGNORE_CASE),
                    ""
                )
                .trim()
            val pkg = findInstalledPackage(context, appQuery)
            if (pkg != null) {
                val label = getAppLabel(context, pkg) ?: appQuery
                val intent = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                return CommandExecutionResult.ActionCompleted(
                    replyText = "Đang mở $label cho anh.",
                    tag = "Mở ứng dụng",
                    openAppPackage = pkg,
                    externalIntent = intent
                )
            } else {
                return CommandExecutionResult.SpokenReply(
                    replyText = "Em chưa tìm thấy ứng dụng $appQuery trên máy của anh.",
                    tag = "Mở ứng dụng"
                )
            }
        }

        // 7. Trò chuyện mặc định thông minh, ngắn gọn, có chất riêng
        val defaultReply = when {
            normalized.contains("chao") || normalized.contains("hello") || normalized.contains("hi ") ->
                "Chào anh Lương! Em đang sẵn sàng, cần gọi điện, mở app, tìm nơi bán đồ hay bàn kèo nhậu cứ bảo em."
            normalized.contains("thoi tiet") || normalized.contains("mua") || normalized.contains("nang") ->
                "Anh đã bật cảnh báo thời tiết trước 2 tiếng rồi, nhớ kiểm tra dự báo khu vực Bình Tân và đường đi làm nha anh."
            else ->
                "Em nghe rõ rồi: \"$commandText\". Hiện tại em đã sẵn sàng thực hiện gọi tên danh bạ, mở Zalo/YouTube/mọi ứng dụng, tìm nơi bán sản phẩm và trò chuyện cùng anh."
        }
        return CommandExecutionResult.SpokenReply(defaultReply, tag = "Trợ lý AI")
    }

    private fun handleCallCommand(context: Context, target: String): CommandExecutionResult {
        val digits = target.filter { it.isDigit() || it == '+' }
        val phoneNumber = if (digits.length >= 6) {
            digits
        } else {
            findContactPhoneByName(context, target)
        }

        if (phoneNumber.isNullOrBlank()) {
            return CommandExecutionResult.SpokenReply(
                replyText = "Không tìm thấy số điện thoại của \"$target\" trong danh bạ.",
                tag = "Gọi điện"
            )
        }

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val intent = if (hasCallPermission) {
            Intent(Intent.ACTION_CALL, Uri.parse("tel:$phoneNumber")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        return CommandExecutionResult.ActionCompleted(
            replyText = "Đang gọi cho $target ($phoneNumber).",
            tag = "Gọi điện",
            externalIntent = intent
        )
    }

    fun findContactPhoneByName(context: Context, rawName: String): String? {
        val hasContactsPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasContactsPermission || rawName.isBlank()) return null

        val cleanQuery = VietnameseTextNormalizer.removeDiacritics(rawName)
            .replace(Regex("""\b(anh|chi|em|chu|bac|co|di|cau|ong|ba|mr|ms)\b"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { VietnameseTextNormalizer.removeDiacritics(rawName) }

        val resolver = context.contentResolver
        val cursor = resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            null
        ) ?: return null

        cursor.use {
            var partialMatch: String? = null
            while (it.moveToNext()) {
                val name = it.getString(0).orEmpty()
                val number = it.getString(1).orEmpty().filter { ch -> ch.isDigit() || ch == '+' }
                if (number.isBlank()) continue
                val normName = VietnameseTextNormalizer.removeDiacritics(name)
                if (normName == cleanQuery || normName == VietnameseTextNormalizer.removeDiacritics(rawName)) {
                    return number
                }
                if (partialMatch == null && (normName.contains(cleanQuery) || cleanQuery.contains(normName))) {
                    partialMatch = number
                }
            }
            return partialMatch
        }
    }

    fun findInstalledPackage(context: Context, rawAppName: String): String? {
        val normInput = VietnameseTextNormalizer.removeDiacritics(rawAppName)
            .replace(Regex("""\b(ung dung|app|chuong trinh|phan mem)\b"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (normInput.isBlank()) return null

        knownAppAliases[normInput]?.let { aliasPkg ->
            if (context.packageManager.getLaunchIntentForPackage(aliasPkg) != null) {
                return aliasPkg
            }
        }

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = context.packageManager.queryIntentActivities(launcherIntent, 0)
        var containsCandidate: String? = null

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            val label = ri.loadLabel(context.packageManager)?.toString().orEmpty()
            val normLabel = VietnameseTextNormalizer.removeDiacritics(label)
            val normPkg = VietnameseTextNormalizer.removeDiacritics(pkg)

            if (normLabel == normInput || normPkg.endsWith(".$normInput")) {
                return pkg
            }
            if (containsCandidate == null && (normLabel.contains(normInput) || normInput.contains(normLabel))) {
                containsCandidate = pkg
            }
        }
        return containsCandidate
    }

    fun getAppLabel(context: Context, packageName: String): String? {
        return try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info)?.toString()
        } catch (_: Exception) {
            null
        }
    }
}
