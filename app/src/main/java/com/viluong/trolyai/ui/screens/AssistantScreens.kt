package com.viluong.trolyai.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.viluong.trolyai.ai.GeminiBrainClient
import com.viluong.trolyai.ui.theme.liquidGlassCard
import com.viluong.trolyai.voice.VietnameseTextNormalizer
import com.viluong.trolyong.voice.VoiceOption
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean
)

private enum class PurpleBlueThemePreset(
    val title: String,
    val hexRange: String,
    val startColor: Color,
    val endColor: Color
) {
    VIVID("Tím Lam Rực Rỡ", "#6D28D9 -> #2563EB", Color(0xFF6D28D9), Color(0xFF2563EB)),
    SUNSET("Tím Đậm Hoàng Hôn", "#4C1D95 -> #1D4ED8", Color(0xFF4C1D95), Color(0xFF1D4ED8)),
    DEEP_NIGHT("Nền Tím Đêm Sâu", "#2E1065 -> #1E3A8A", Color(0xFF2E1065), Color(0xFF1E3A8A))
}

@Composable
fun MainAssistantApp(
    availableVoices: List<VoiceOption> = emptyList(),
    isListening: Boolean = false,
    spokenResult: String = "",
    onConsumedSpokenResult: () -> Unit = {},
    onStartListening: () -> Unit = {},
    onStopListening: () -> Unit = {},
    onSelectVoice: (String) -> Unit = {},
    onChangeTone: (Float, Float) -> Unit = { _, _ -> },
    onSpeakText: (String) -> Unit,
    onToggleService: (Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var apiKey by remember { mutableStateOf("") }
    var assistantName by remember { mutableStateOf("Trợ lý") }
    var wakeWord by remember { mutableStateOf("Hey trợ lý") }
    var lockScreenWakeEnabled by remember { mutableStateOf(true) }

    var selectedPreset by remember { mutableStateOf(PurpleBlueThemePreset.VIVID) }
    var glass3dEnabled by remember { mutableStateOf(true) }
    var wave3dEnabled by remember { mutableStateOf(true) }

    val bgBrush = remember(selectedPreset) {
        Brush.verticalGradient(
            colors = listOf(
                selectedPreset.startColor,
                selectedPreset.endColor.copy(alpha = 0.88f),
                Color(0xFF1E1B4B)
            )
        )
    }

    val tabs = listOf(
        "Trợ lý AI" to Icons.Default.Mic,
        "Đọc thông báo" to Icons.Default.Notifications,
        "Lịch sử" to Icons.Default.ChatBubbleOutline,
        "Cài đặt" to Icons.Default.Settings
    )

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x591E1B4B))
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, (label, icon) ->
                    val active = selectedTab == index
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) Color(0x38FFFFFF) else Color.Transparent)
                            .clickable { selectedTab = index }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (active) Color.White else Color(0xCCDDD6FE),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = if (active) Color.White else Color(0xCCDDD6FE),
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(innerPadding)
                .padding(14.dp)
        ) {
            when (selectedTab) {
                0 -> AiAssistantTab(
                    assistantName = assistantName,
                    wakeWord = wakeWord,
                    lockScreenWakeEnabled = lockScreenWakeEnabled,
                    apiKey = apiKey,
                    isListening = isListening,
                    spokenResult = spokenResult,
                    wave3dEnabled = wave3dEnabled,
                    glass3dEnabled = glass3dEnabled,
                    onConsumedSpokenResult = onConsumedSpokenResult,
                    onStartListening = onStartListening,
                    onStopListening = onStopListening,
                    onSpeakText = onSpeakText
                )
                1 -> NotificationReaderTab(
                    glass3dEnabled = glass3dEnabled,
                    onSpeakText = onSpeakText
                )
                2 -> HistoryTab(glass3dEnabled = glass3dEnabled)
                else -> SettingsTab(
                    availableVoices = availableVoices,
                    assistantName = assistantName,
                    onAssistantNameChange = { assistantName = it },
                    wakeWord = wakeWord,
                    onWakeWordChange = { wakeWord = it },
                    lockScreenWakeEnabled = lockScreenWakeEnabled,
                    onLockScreenWakeChange = { lockScreenWakeEnabled = it },
                    apiKey = apiKey,
                    onApiKeyChange = { apiKey = it },
                    selectedPreset = selectedPreset,
                    onSelectPreset = { selectedPreset = it },
                    glass3dEnabled = glass3dEnabled,
                    onGlass3dChange = { glass3dEnabled = it },
                    wave3dEnabled = wave3dEnabled,
                    onWave3dChange = { wave3dEnabled = it },
                    onSelectVoice = onSelectVoice,
                    onChangeTone = onChangeTone,
                    onSpeakText = onSpeakText,
                    onToggleService = onToggleService
                )
            }
        }
    }
}

@Composable
private fun RippleWave3D(
    isListening: Boolean,
    assistantActive: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ripple3d")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseProgress"
    )

    val activeBoost = when {
        isListening -> 1.1f
        assistantActive -> 0.65f
        else -> 0.25f
    }

    Canvas(
        modifier = modifier
            .size(240.dp)
            .graphicsLayer {
                rotationX = if (isListening) 26f else if (assistantActive) 18f else 10f
                rotationY = if (isListening || assistantActive) sin(wavePhase * 0.5f) * 14f else 0f
                cameraDistance = 12f * density
            }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension * 0.28f
        val maxRingRadius = size.minDimension * 0.48f

        for (i in 0..2) {
            val progress = (pulseProgress + i * 0.33f) % 1f
            val radius = baseRadius + (maxRingRadius - baseRadius) * progress
            val alpha = ((1f - progress) * (0.55f * activeBoost)).coerceIn(0f, 1f)
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = alpha),
                radius = radius,
                center = center,
                style = Stroke(width = if (isListening) 3.5.dp.toPx() else 2.2.dp.toPx())
            )
        }

        val wavePoints = 72
        val wavePath = Path()
        for (step in 0..wavePoints) {
            val theta = (step.toFloat() / wavePoints) * (2f * PI).toFloat()
            val amp = (if (isListening) 12.dp.toPx() else 6.dp.toPx()) * activeBoost
            val ripple = sin(theta * 6f + wavePhase) * amp + cos(theta * 3f - wavePhase) * (amp * 0.45f)
            val r = baseRadius + 10.dp.toPx() + ripple
            val x = center.x + r * cos(theta)
            val y = center.y + r * sin(theta) * 0.88f
            if (step == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }
        wavePath.close()

        drawPath(
            path = wavePath,
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFF38BDF8),
                    Color(0xFFC084FC),
                    Color(0xFFF472B6),
                    Color(0xFF38BDF8)
                ),
                center = center
            ),
            style = Stroke(width = if (isListening) 4.dp.toPx() else 2.6.dp.toPx())
        )
    }
}

@Composable
private fun MicIcon3D(
    isListening: Boolean,
    assistantActive: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic3d")
    val animAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 1100 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "micAnim"
    )

    val tiltY = if (isListening || assistantActive) sin(animAngle) * (if (isListening) 22f else 12f) else 0f
    val tiltX = if (isListening || assistantActive) cos(animAngle) * (if (isListening) 14f else 7f) else 0f
    val scale = if (isListening) 1f + sin(animAngle * 2f) * 0.08f else if (assistantActive) 1f + sin(animAngle) * 0.04f else 1f

    Icon(
        imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
        contentDescription = "Bật hoặc dừng mic",
        tint = Color.White,
        modifier = Modifier
            .size(58.dp)
            .graphicsLayer {
                rotationY = tiltY
                rotationX = tiltX
                scaleX = scale
                scaleY = scale
                cameraDistance = 10f * density
            }
    )
}

@Composable
private fun AiAssistantTab(
    assistantName: String,
    wakeWord: String,
    lockScreenWakeEnabled: Boolean,
    apiKey: String,
    isListening: Boolean,
    spokenResult: String,
    wave3dEnabled: Boolean,
    glass3dEnabled: Boolean,
    onConsumedSpokenResult: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSpeakText: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var questionText by remember { mutableStateOf("") }
    var isAsking by remember { mutableStateOf(false) }
    var lastReply by remember {
        mutableStateOf(VietnameseTextNormalizer.buildTwoHourWeatherAlert(2, 12, "mưa"))
    }

    val smartSuggestions = remember(assistantName) {
        listOf(
            "Thời tiết 2 tiếng tới thế nào?",
            "Đọc thông báo quan trọng hôm nay",
            "$assistantName ơi, nhắc lịch chiều nay",
            "Kiểm tra biến động số dư gần nhất"
        )
    }

    LaunchedEffect(spokenResult) {
        if (spokenResult.isNotBlank()) {
            val heard = spokenResult.trim()
            questionText = heard
            onConsumedSpokenResult()
            if (apiKey.isNotBlank()) {
                isAsking = true
                val ans = GeminiBrainClient.ask(apiKey, heard)
                lastReply = ans
                isAsking = false
                onSpeakText(ans)
            } else {
                val fallback = "Nghe rõ: \"$heard\". Vào Cài đặt nhập mã API Gemini để AI trả lời tự động."
                lastReply = fallback
                onSpeakText("Nghe rõ: $heard")
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassCard()
                .then(if (glass3dEnabled) Modifier.border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)) else Modifier)
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(assistantName.ifBlank { "Trợ lý AI" }, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Đánh thức: \"$wakeWord\" • Khóa màn hình: ${if (lockScreenWakeEnabled) "Bật" else "Tắt"}",
                    color = Color(0xFFE9D5FF),
                    fontSize = 11.sp
                )
            }
            Surface(
                color = if (isListening) Color(0xFF22C55E) else Color.White,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = if (isListening) "• ĐANG NGHE" else "• BẬT",
                    color = if (isListening) Color.White else Color(0xFF31105F),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(240.dp),
                contentAlignment = Alignment.Center
            ) {
                if (wave3dEnabled) {
                    RippleWave3D(
                        isListening = isListening,
                        assistantActive = true
                    )
                }
                Box(
                    modifier = Modifier
                        .size(138.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (isListening) {
                                    listOf(Color(0xDD38BDF8), Color(0x887C3AED))
                                } else {
                                    listOf(Color(0xBBFFFFFF), Color(0x55A78BFA))
                                }
                            )
                        )
                        .then(if (glass3dEnabled) Modifier.border(1.5.dp, Color(0x99FFFFFF), CircleShape) else Modifier)
                        .clickable {
                            if (isListening) {
                                onStopListening()
                            } else {
                                onStartListening()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    MicIcon3D(
                        isListening = isListening,
                        assistantActive = true
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                smartSuggestions.forEach { suggestion ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x33FFFFFF))
                            .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(16.dp))
                            .clickable {
                                questionText = suggestion
                                if (apiKey.isNotBlank()) {
                                    isAsking = true
                                    scope.launch {
                                        val ans = GeminiBrainClient.ask(apiKey, suggestion)
                                        lastReply = ans
                                        isAsking = false
                                        onSpeakText(ans)
                                    }
                                } else {
                                    val normalized = VietnameseTextNormalizer.normalize(suggestion)
                                    lastReply = normalized
                                    onSpeakText(normalized)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "✦ $suggestion",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    placeholder = { Text("Nói hoặc nhập câu hỏi...", color = Color(0xCCDDD6FE)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    enabled = !isAsking && questionText.isNotBlank(),
                    onClick = {
                        val q = questionText.trim()
                        questionText = ""
                        isAsking = true
                        scope.launch {
                            val ans = GeminiBrainClient.ask(apiKey, q)
                            lastReply = ans
                            isAsking = false
                            onSpeakText(ans)
                        }
                    }
                ) {
                    Text(if (isAsking) "..." else "Hỏi")
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassCard()
                .then(if (glass3dEnabled) Modifier.border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)) else Modifier)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Phản hồi gần nhất", color = Color(0xFFE9D5FF), fontSize = 13.sp)
                Text(
                    text = "Nghe lại",
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onSpeakText(lastReply) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(lastReply, color = Color.White, fontSize = 15.sp)
        }
    }
}

@Composable
private fun NotificationReaderTab(
    glass3dEnabled: Boolean,
    onSpeakText: (String) -> Unit
) {
    val context = LocalContext.current
    val allApps = remember {
        try {
            val pm = context.packageManager
            val packages = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
            packages.mapNotNull { pkgInfo ->
                val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
                val label = try {
                    pm.getApplicationLabel(appInfo).toString().trim()
                } catch (_: Exception) {
                    pkgInfo.packageName
                }
                if (label.isEmpty()) return@mapNotNull null
                val isSys = (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                InstalledAppItem(
                    packageName = pkgInfo.packageName,
                    label = label,
                    isSystem = isSys
                )
            }.sortedBy { it.label.lowercase() }
        } catch (_: Exception) {
            listOf(
                InstalledAppItem("com.zing.zalo", "Zalo", false),
                InstalledAppItem("com.facebook.orca", "Messenger", false),
                InstalledAppItem("com.facebook.katana", "Facebook", false)
            )
        }
    }

    val selectedPackages = remember {
        mutableStateListOf<String>().apply {
            allApps.filter { !it.isSystem }.take(4).forEach { add(it.packageName) }
        }
    }
    var showAppPickerBubble by remember { mutableStateOf(false) }
    var appSearchQuery by remember { mutableStateOf("") }

    val selectedHours = remember {
        mutableStateListOf<Boolean>().apply {
            for (h in 0..23) add(h in 7..21)
        }
    }

    var normPausePunctuation by remember { mutableStateOf(true) }
    var normCurrency by remember { mutableStateOf(true) }
    var normPhoneNumber by remember { mutableStateOf(true) }
    var normLinkUrl by remember { mutableStateOf(true) }
    var normEmojiToText by remember { mutableStateOf(true) }
    var normOtpDigits by remember { mutableStateOf(true) }
    var normSummarizeLong by remember { mutableStateOf(true) }

    val sampleRaw = "Nhận ck 5000000 lúc bây giờ là 22g"
    val normalizedSample = remember(
        normPausePunctuation, normCurrency, normPhoneNumber,
        normLinkUrl, normEmojiToText, normOtpDigits, normSummarizeLong
    ) {
        buildSmartNormalizedSample(
            raw = sampleRaw,
            currency = normCurrency,
            linkUrl = normLinkUrl,
            emojiToText = normEmojiToText,
            summarizeLong = normSummarizeLong
        )
    }

    if (showAppPickerBubble) {
        val filteredApps = remember(allApps, appSearchQuery) {
            if (appSearchQuery.isBlank()) allApps
            else allApps.filter {
                it.label.contains(appSearchQuery, ignoreCase = true) ||
                    it.packageName.contains(appSearchQuery, ignoreCase = true)
            }
        }
        Dialog(onDismissRequest = { showAppPickerBubble = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xF02E1065))
                    .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(24.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chọn app (${selectedPackages.size})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Text(
                        text = "Xong",
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x26FFFFFF))
                            .clickable { showAppPickerBubble = false }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = appSearchQuery,
                    onValueChange = { appSearchQuery = it },
                    placeholder = { Text("Tìm ứng dụng đã cài hoặc hệ thống...", color = Color(0xBBDDD6FE), fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { appItem ->
                        val isChecked = selectedPackages.contains(appItem.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isChecked) Color(0x26FFFFFF) else Color.Transparent)
                                .clickable {
                                    if (isChecked) selectedPackages.remove(appItem.packageName)
                                    else selectedPackages.add(appItem.packageName)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(appItem.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (appItem.isSystem) "Ứng dụng hệ thống" else "Ứng dụng đã cài đặt",
                                    color = Color(0xFFC4B5FD),
                                    fontSize = 11.sp
                                )
                            }
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (!selectedPackages.contains(appItem.packageName)) selectedPackages.add(appItem.packageName)
                                    } else {
                                        selectedPackages.remove(appItem.packageName)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard()
                    .then(if (glass3dEnabled) Modifier.border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)) else Modifier)
                    .padding(14.dp)
            ) {
                Text("Cảnh báo thời tiết trước 2 tiếng", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Ví dụ 10 giờ báo trước 12 giờ sắp có mưa hoặc bão để bạn mang áo mưa hoặc hạn chế ra đường.",
                    color = Color(0xFFE9D5FF),
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onSpeakText(VietnameseTextNormalizer.buildTwoHourWeatherAlert(2, 12, "mưa")) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF))
                ) {
                    Text("Nghe thử báo trước 2 giờ", color = Color.White)
                }
            }
        }

        item {
            val chosenApps = allApps.filter { selectedPackages.contains(it.packageName) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard()
                    .then(if (glass3dEnabled) Modifier.border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)) else Modifier)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAppPickerBubble = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("App được phép đọc thông báo", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            text = "Bấm để mở bong bóng chọn (${allApps.size} app cài đặt & hệ thống)",
                            color = Color(0xFFDDD6FE),
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = "Chọn (${chosenApps.size})",
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (chosenApps.isEmpty()) {
                    Text(
                        text = "Chưa chọn app nào. Bấm vào đây để mở bong bóng tích chọn.",
                        color = Color(0xFFC4B5FD),
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { showAppPickerBubble = true }
                    )
                } else {
                    chosenApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• ${app.label}",
                                color = Color.White,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Bỏ",
                                color = Color(0xFFFCA5A5),
                                fontSize = 12.sp,
                                modifier = Modifier.clickable { selectedPackages.remove(app.packageName) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard()
                    .then(if (glass3dEnabled) Modifier.border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)) else Modifier)
                    .padding(14.dp)
            ) {
                Text("Chọn Giờ Đọc (00 giờ — 23 giờ)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Ô sáng là giờ được phép đọc, ô mờ là tắt đọc. Ví dụ tích 11h, bỏ tích 12h nghỉ trưa.",
                    color = Color(0xFFE9D5FF),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { for (i in 0..23) selectedHours[i] = true }) {
                        Text("Chọn tất cả", color = Color.White, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { for (i in 0..23) selectedHours[i] = false }) {
                        Text("Bỏ chọn tất cả", color = Color.White, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                for (row in 0..5) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (col in 0..3) {
                            val hour = row * 4 + col
                            val enabled = selectedHours[hour]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (enabled) Color.White else Color(0x26FFFFFF))
                                    .clickable { selectedHours[hour] = !enabled }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = String.format("%02dh", hour),
                                    color = if (enabled) Color(0xFF31105F) else Color(0x99FFFFFF),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard()
                    .then(if (glass3dEnabled) Modifier.border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)) else Modifier)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Bộ Lọc Chuẩn Hóa Đọc Tiếng Việt", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "Tự động chuẩn hóa dấu câu, tiền VNĐ, số điện thoại, link URL, emoji và mã OTP trước khi đọc.",
                    color = Color(0xFFE9D5FF),
                    fontSize = 12.sp
                )

                val filterRows = listOf(
                    Triple("Ngưng nhịp dấu câu (. , ! ? :)", normPausePunctuation) { v: Boolean -> normPausePunctuation = v },
                    Triple("Đọc số tiền (5.000.000đ -> 5 triệu đồng)", normCurrency) { v: Boolean -> normCurrency = v },
                    Triple("Đọc từng số điện thoại (0795...)", normPhoneNumber) { v: Boolean -> normPhoneNumber = v },
                    Triple("Thay link https:// bằng 'có kèm đường link'", normLinkUrl) { v: Boolean -> normLinkUrl = v },
                    Triple("Đọc icon 😊 ❤️ 😡 thành chữ", normEmojiToText) { v: Boolean -> normEmojiToText = v },
                    Triple("Đọc từng số mã OTP (123456)", normOtpDigits) { v: Boolean -> normOtpDigits = v },
                    Triple("Tóm tắt tin nhắn dài trước khi đọc", normSummarizeLong) { v: Boolean -> normSummarizeLong = v }
                )

                filterRows.forEach { (title, checked, onToggle) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x22FFFFFF))
                            .clickable { onToggle(!checked) }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Checkbox(checked = checked, onCheckedChange = onToggle)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("Gốc: $sampleRaw", color = Color(0xFFDDD6FE), fontSize = 13.sp)
                Text("Đọc thành: $normalizedSample", color = Color(0xFF86EFAC), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Button(
                    onClick = { onSpeakText(normalizedSample) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF))
                ) {
                    Text("Nghe thử đọc thông báo thông minh", color = Color.White)
                }
            }
        }
    }
}

private fun buildSmartNormalizedSample(
    raw: String,
    currency: Boolean,
    linkUrl: Boolean,
    emojiToText: Boolean,
    summarizeLong: Boolean
): String {
    var out = raw
    if (currency) {
        out = out.replace(Regex("\\b5000000\\b"), "5 triệu đồng")
    }
    out = out.replace(Regex("lúc bây giờ là\\s*22g"), "lúc 22 giờ tối")
    if (linkUrl) {
        out = out.replace(Regex("https?://\\S+"), "có kèm đường link")
    }
    if (emojiToText) {
        out = out.replace("😊", " mặt cười ").replace("❤️", " trái tim ").replace("😡", " mặt giận ")
    }
    val baseNorm = VietnameseTextNormalizer.normalize(out)
    return if (summarizeLong && baseNorm.length > 140) {
        baseNorm.take(140).trim() + "..."
    } else {
        baseNorm.trim()
    }
}

@Composable
private fun HistoryTab(glass3dEnabled: Boolean) {
    val logs = listOf(
        "Cảnh báo 12:00 sắp có mưa (báo lúc 10:00)",
        "Thông báo ngân hàng: nhận chuyển khoản 5 triệu đồng",
        "Đọc giờ buổi tối: 22 giờ"
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Lịch sử", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        items(logs) { itemText ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard()
                    .then(if (glass3dEnabled) Modifier.border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)) else Modifier)
                    .padding(14.dp)
            ) {
                Text(itemText, color = Color.White, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SettingsTab(
    availableVoices: List<VoiceOption>,
    assistantName: String,
    onAssistantNameChange: (String) -> Unit,
    wakeWord: String,
    onWakeWordChange: (String) -> Unit,
    lockScreenWakeEnabled: Boolean,
    onLockScreenWakeChange: (Boolean) -> Unit,
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    selectedPreset: PurpleBlueThemePreset,
    onSelectPreset: (PurpleBlueThemePreset) -> Unit,
    glass3dEnabled: Boolean,
    onGlass3dChange: (Boolean) -> Unit,
    wave3dEnabled: Boolean,
    onWave3dChange: (Boolean) -> Unit,
    onSelectVoice: (String) -> Unit,
    onChangeTone: (Float, Float) -> Unit,
    onSpeakText: (String) -> Unit,
    onToggleService: (Boolean) -> Unit
) {
    var assistantVolume by remember { mutableFloatStateOf(70f) }
    var duckMedia by remember { mutableStateOf(true) }
    var serviceEnabled by remember { mutableStateOf(true) }

    var selectedVoiceId by remember(availableVoices) {
        mutableStateOf(availableVoices.firstOrNull()?.id.orEmpty())
    }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var speechPitch by remember { mutableFloatStateOf(1.0f) }

    val cardModifier = Modifier
        .fillMaxWidth()
        .liquidGlassCard()
        .then(if (glass3dEnabled) Modifier.border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)) else Modifier)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Cài đặt", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        item {
            Column(modifier = cardModifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bật dịch vụ Trợ lý AI", color = Color.White, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = serviceEnabled,
                        onCheckedChange = {
                            serviceEnabled = it
                            onToggleService(it)
                        }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Đánh thức bằng giọng nói ở màn hình khóa", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = lockScreenWakeEnabled, onCheckedChange = onLockScreenWakeChange)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = onApiKeyChange,
                    label = { Text("Mã API Gemini AI", color = Color(0xFFE9D5FF)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Column(modifier = cardModifier.padding(14.dp)) {
                Text("Định danh & Từ đánh thức", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Đặt tên riêng cho Trợ lý", color = Color(0xFFE9D5FF), fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = assistantName,
                    onValueChange = onAssistantNameChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Từ đánh thức tự động", color = Color(0xFFE9D5FF), fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = wakeWord,
                    onValueChange = onWakeWordChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Hệ thống nhận diện cả 2 cụm từ: \"Hey trợ lý\" và \"Này Trợ lý\" không cần bấm nút.",
                    color = Color(0xFFDDD6FE),
                    fontSize = 12.sp
                )
            }
        }

        item {
            Column(modifier = cardModifier.padding(14.dp)) {
                Text("Chọn Giọng Đọc Tiếng Việt (${availableVoices.size} giọng)", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                availableVoices.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedVoiceId = option.id
                                onSelectVoice(option.id)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedVoiceId == option.id,
                            onClick = {
                                selectedVoiceId = option.id
                                onSelectVoice(option.id)
                            }
                        )
                        Text(option.displayName, color = Color.White, fontSize = 14.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Tốc độ đọc: ${String.format("%.1fx", speechRate)}", color = Color.White, fontSize = 13.sp)
                Slider(
                    value = speechRate,
                    onValueChange = {
                        speechRate = it
                        onChangeTone(speechRate, speechPitch)
                    },
                    valueRange = 0.7f..1.5f
                )

                Text("Cao độ giọng (Trầm / Thanh): ${String.format("%.1f", speechPitch)}", color = Color.White, fontSize = 13.sp)
                Slider(
                    value = speechPitch,
                    onValueChange = {
                        speechPitch = it
                        onChangeTone(speechRate, speechPitch)
                    },
                    valueRange = 0.7f..1.3f
                )

                Button(
                    onClick = { onSpeakText("Xin chào, tôi là trợ lý AI thông minh của bạn. Hôm nay trời có thể mưa lúc 12 giờ.") },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF))
                ) {
                    Text("Nghe thử giọng đang chọn", color = Color.White)
                }
            }
        }

        item {
            Column(
                modifier = cardModifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Độ đậm nhạt Tím Lam", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                PurpleBlueThemePreset.entries.forEach { preset ->
                    val isSelected = selectedPreset == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) Color.White else Color(0x26FFFFFF))
                            .clickable { onSelectPreset(preset) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(preset.startColor, preset.endColor)))
                        )
                        Column {
                            Text(
                                text = preset.title,
                                color = if (isSelected) Color(0xFF1E1B4B) else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = preset.hexRange,
                                color = if (isSelected) Color(0xFF4338CA) else Color(0xFFE9D5FF),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = cardModifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Hiệu ứng thị giác 3D", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Hiệu ứng kính 3D trong suốt nổi khối", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            "Bật lớp kính mờ khúc xạ ánh sáng và viền nổi khối trên toàn bộ icon và thẻ giao diện.",
                            color = Color(0xFFE9D5FF),
                            fontSize = 12.sp
                        )
                    }
                    Switch(checked = glass3dEnabled, onCheckedChange = onGlass3dChange)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Hoạt ảnh dải sóng nhạc & Mic nhảy theo giọng nói", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            "Hiển thị dải sóng âm thanh gợn sóng và hiệu ứng vòng lan tỏa khi trợ lý nghe hoặc nói.",
                            color = Color(0xFFE9D5FF),
                            fontSize = 12.sp
                        )
                    }
                    Switch(checked = wave3dEnabled, onCheckedChange = onWave3dChange)
                }
            }
        }

        item {
            Column(modifier = cardModifier.padding(14.dp)) {
                Text("Âm lượng riêng của Trợ lý AI: ${assistantVolume.toInt()}%", color = Color.White, fontWeight = FontWeight.Bold)
                Slider(
                    value = assistantVolume,
                    onValueChange = { assistantVolume = it },
                    valueRange = 0f..100f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tự động giảm nhạc khi trợ lý nói", color = Color.White)
                    Switch(checked = duckMedia, onCheckedChange = { duckMedia = it })
                }
            }
        }
    }
}
