package com.viluong.trolyai.ui.screens

import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.viluong.trolyai.InstalledAppItem
import com.viluong.trolyai.model.AppTab
import com.viluong.trolyai.model.AssistantSettingsState
import com.viluong.trolyai.model.ChatTurn
import com.viluong.trolyai.model.NotificationFilterSettings
import com.viluong.trolyai.model.ReadNotificationItem
import com.viluong.trolyai.model.VioletShade
import com.viluong.trolyai.ui.LiquidGlassCard
import com.viluong.trolyai.ui.VioletThemePalette
import com.viluong.trolyai.voice.VoiceOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainAssistantApp(
    availableVoices: List<VoiceOption>,
    installedApps: List<InstalledAppItem>,
    isListening: Boolean,
    spokenResult: String,
    assistantReply: String,
    onConsumedSpokenResult: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSelectVoice: (String) -> Unit,
    onChangeTone: (Float, Float) -> Unit,
    onSpeakText: (String) -> Unit,
    onToggleService: (Boolean) -> Unit,
    onSaveWakeConfig: (String, String) -> Unit,
    onVolumeChanged: (Int) -> Unit
) {
    val context = LocalContext.current

    var selectedTab by remember { mutableStateOf(AppTab.ASSISTANT) }
    var settings by remember { mutableStateOf(AssistantSettingsState()) }
    var commandInput by remember { mutableStateOf("") }
    var assistantNameInput by remember { mutableStateOf("Trợ lý") }
    var wakePhraseInput by remember { mutableStateOf("hey trợ lý") }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var speechPitch by remember { mutableFloatStateOf(1.0f) }
    var selectedVoiceId by remember {
        mutableStateOf(availableVoices.firstOrNull()?.id ?: "default_system")
    }
    var appSearchQuery by remember { mutableStateOf("") }

    val chatHistory = remember {
        mutableStateListOf(
            ChatTurn(
                id = 1L,
                sender = "Trợ lý AI",
                text = "Xin chào! Tôi đã sẵn sàng lắng nghe, đọc thông báo, mở ứng dụng, gọi điện, nhắn tin, phát nhạc và tìm mua sắm ngay trên ứng dụng.",
                timestamp = currentTimeLabel(),
                actionSummary = "Sẵn sàng"
            )
        )
    }

    val readNotifications = remember { mutableStateListOf<ReadNotificationItem>() }
    var lastProcessedSpoken by remember { mutableStateOf("") }
    var lastProcessedReply by remember { mutableStateOf("") }

    LaunchedEffect(availableVoices) {
        if (availableVoices.isNotEmpty() && availableVoices.none { it.id == selectedVoiceId }) {
            selectedVoiceId = availableVoices.first().id
            onSelectVoice(selectedVoiceId)
        }
    }

    LaunchedEffect(spokenResult) {
        if (spokenResult.isNotBlank() && spokenResult != lastProcessedSpoken) {
            lastProcessedSpoken = spokenResult
            chatHistory.add(
                ChatTurn(
                    id = System.nanoTime(),
                    sender = "Bạn (Giọng nói)",
                    text = spokenResult,
                    timestamp = currentTimeLabel(),
                    actionSummary = "Nhận diện giọng nói"
                )
            )
            onConsumedSpokenResult()
        }
    }

    LaunchedEffect(assistantReply) {
        if (assistantReply.isNotBlank() && assistantReply != lastProcessedReply) {
            lastProcessedReply = assistantReply
            chatHistory.add(
                ChatTurn(
                    id = System.nanoTime(),
                    sender = assistantNameInput.ifBlank { "Trợ lý AI" },
                    text = assistantReply,
                    timestamp = currentTimeLabel(),
                    actionSummary = "Phản hồi & thực thi"
                )
            )
        }
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            settings.violetShade.primaryColor,
            settings.violetShade.secondaryColor,
            Color(0xFF1E1035)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            HeaderStatusBar(
                assistantName = assistantNameInput.ifBlank { "Trợ lý" },
                wakePhrase = wakePhraseInput.ifBlank { "hey trợ lý" },
                enabled = settings.assistantEnabled,
                shade = settings.violetShade,
                glass3D = settings.glass3DEffect
            )

            Spacer(modifier = Modifier.height(10.dp))

            TabSelectorRow(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    AppTab.ASSISTANT -> AssistantMainTab(
                        settings = settings,
                        isListening = isListening,
                        commandInput = commandInput,
                        onCommandInputChange = { commandInput = it },
                        latestReply = assistantReply.ifBlank {
                            chatHistory.lastOrNull { it.sender != "Bạn (Giọng nói)" && it.sender != "Bạn" }?.text.orEmpty()
                        },
                        chatHistory = chatHistory,
                        onStartListening = onStartListening,
                        onStopListening = onStopListening,
                        onSendCommand = { textToSend ->
                            val clean = textToSend.trim()
                            if (clean.isNotEmpty()) {
                                chatHistory.add(
                                    ChatTurn(
                                        id = System.nanoTime(),
                                        sender = "Bạn",
                                        text = clean,
                                        timestamp = currentTimeLabel(),
                                        actionSummary = "Lệnh văn bản"
                                    )
                                )
                                commandInput = ""
                                onSpeakText(clean)
                            }
                        },
                        onQuickAction = { sampleCmd ->
                            chatHistory.add(
                                ChatTurn(
                                    id = System.nanoTime(),
                                    sender = "Bạn",
                                    text = sampleCmd,
                                    timestamp = currentTimeLabel(),
                                    actionSummary = "Thao tác nhanh"
                                )
                            )
                            onSpeakText(sampleCmd)
                        }
                    )

                    AppTab.NOTIFICATIONS -> NotificationsTab(
                        settings = settings,
                        items = readNotifications,
                        onUpdateFilter = { updated ->
                            settings = settings.copy(filterSettings = updated)
                        },
                        onTestReadNotification = {
                            val sampleRaw = "CK +2.500.000đ, STK 0901234567, mã OTP 482910 😊 https://example.com"
                            val item = ReadNotificationItem(
                                id = System.currentTimeMillis(),
                                packageName = "com.zing.zalo",
                                appLabel = "Zalo",
                                rawText = sampleRaw,
                                normalizedText = "Chuyển khoản hai triệu đồng, số tài khoản không chín không một hai ba bốn năm sáu bảy, mã ô tê phê bốn tám hai chín một không mặt cười có kèm đường link",
                                timestamp = currentTimeLabel()
                            )
                            readNotifications.add(0, item)
                            onSpeakText("Thông báo mẫu từ Zalo: chuyển khoản hai triệu năm trăm nghìn đồng.")
                        },
                        onClearNotifications = { readNotifications.clear() }
                    )

                    AppTab.HISTORY -> HistoryAndAppsTab(
                        settings = settings,
                        chatHistory = chatHistory,
                        installedApps = installedApps,
                        appSearchQuery = appSearchQuery,
                        onAppSearchQueryChange = { appSearchQuery = it },
                        onClearHistory = { chatHistory.clear() },
                        onLaunchApp = { app ->
                            val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                            if (intent != null) {
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }
                        }
                    )

                    AppTab.SETTINGS -> SettingsTab(
                        settings = settings,
                        availableVoices = availableVoices,
                        selectedVoiceId = selectedVoiceId,
                        speechRate = speechRate,
                        speechPitch = speechPitch,
                        assistantNameInput = assistantNameInput,
                        wakePhraseInput = wakePhraseInput,
                        onAssistantNameChange = { assistantNameInput = it },
                        onWakePhraseChange = { wakePhraseInput = it },
                        onSaveWakeConfig = {
                            val cleanName = assistantNameInput.trim().ifBlank { "Trợ lý" }
                            val cleanPhrase = wakePhraseInput.trim().ifBlank { "hey trợ lý" }
                            assistantNameInput = cleanName
                            wakePhraseInput = cleanPhrase
                            settings = settings.copy(
                                assistantEnabled = true,
                                continuousWakeWord = true,
                                lockScreenActivation = true
                            )
                            onSaveWakeConfig(cleanName, cleanPhrase)
                        },
                        onToggleAssistantEnabled = { enabled ->
                            settings = settings.copy(
                                assistantEnabled = enabled,
                                continuousWakeWord = enabled,
                                lockScreenActivation = enabled
                            )
                            onToggleService(enabled)
                        },
                        onChangeShade = { shade ->
                            settings = settings.copy(violetShade = shade)
                        },
                        onToggleGlass3D = { enabled ->
                            settings = settings.copy(glass3DEffect = enabled)
                        },
                        onToggleWaveMic = { enabled ->
                            settings = settings.copy(waveMicAnimation = enabled)
                        },
                        onToggleContinuousWake = { enabled ->
                            settings = settings.copy(continuousWakeWord = enabled)
                        },
                        onToggleLockScreen = { enabled ->
                            settings = settings.copy(lockScreenActivation = enabled)
                        },
                        onToggleBackgroundMedia = { enabled ->
                            settings = settings.copy(runInBackgroundMedia = enabled)
                        },
                        onToggleAutoDuck = { enabled ->
                            settings = settings.copy(autoDuckMusic = enabled)
                        },
                        onVolumeChange = { vol ->
                            val rounded = vol.toInt().coerceIn(0, 100)
                            settings = settings.copy(assistantVolumePercent = rounded)
                            onVolumeChanged(rounded)
                        },
                        onWeatherRepeatChange = { mins ->
                            settings = settings.copy(weatherRepeatMinutes = mins)
                        },
                        onSelectVoice = { id ->
                            selectedVoiceId = id
                            onSelectVoice(id)
                        },
                        onSpeechRateChange = { rate ->
                            speechRate = rate.coerceIn(0.6f, 1.6f)
                            onChangeTone(speechRate, speechPitch)
                        },
                        onSpeechPitchChange = { pitch ->
                            speechPitch = pitch.coerceIn(0.7f, 1.4f)
                            onChangeTone(speechRate, speechPitch)
                        },
                        onTestVoice = {
                            onSpeakText("Xin chào, đây là giọng đọc ${assistantNameInput.ifBlank { "Trợ lý" }} với tốc độ và cao độ hiện tại.")
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderStatusBar(
    assistantName: String,
    wakePhrase: String,
    enabled: Boolean,
    shade: VioletShade,
    glass3D: Boolean
) {
    LiquidGlassCard(shade = shade, glass3D = glass3D) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.dp, VioletThemePalette.glassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmartToy,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "$assistantName AI • Liquid Glass",
                        color = VioletThemePalette.whiteText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (enabled) "Đang bật • Từ khóa: \"$wakePhrase\"" else "Đang tạm dừng dịch vụ",
                        color = VioletThemePalette.softWhiteText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (enabled) Color(0xFF22C55E).copy(alpha = 0.28f)
                        else Color(0xFFEF4444).copy(alpha = 0.28f)
                    )
                    .border(
                        1.dp,
                        if (enabled) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (enabled) "HOẠT ĐỘNG" else "TẮT",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TabSelectorRow(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppTab.entries.forEach { tab ->
            val active = tab == selectedTab
            val icon = when (tab) {
                AppTab.ASSISTANT -> Icons.Rounded.Chat
                AppTab.NOTIFICATIONS -> Icons.Rounded.NotificationsActive
                AppTab.HISTORY -> Icons.Rounded.History
                AppTab.SETTINGS -> Icons.Rounded.Settings
            }
            FilterChip(
                selected = active,
                onClick = { onSelectTab(tab) },
                label = {
                    Text(
                        text = tab.title,
                        color = Color.White,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White.copy(alpha = 0.12f),
                    selectedContainerColor = Color(0xFF7C3AED).copy(alpha = 0.85f)
                ),
                border = BorderStroke(
                    1.dp,
                    if (active) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f)
                )
            )
        }
    }
}

@Composable
private fun AssistantMainTab(
    settings: AssistantSettingsState,
    isListening: Boolean,
    commandInput: String,
    onCommandInputChange: (String) -> Unit,
    latestReply: String,
    chatHistory: List<ChatTurn>,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSendCommand: (String) -> Unit,
    onQuickAction: (String) -> Unit
) {
    val pulseScale = if (isListening && settings.waveMicAnimation) {
        val transition = rememberInfiniteTransition(label = "mic_pulse")
        val scale by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mic_scale"
        )
        scale
    } else {
        1.0f
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF8B5CF6),
                                        Color(0xFF2563EB)
                                    )
                                )
                            )
                            .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            .clickable {
                                if (isListening) onStopListening() else onStartListening()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "Micro",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isListening) "Đang lắng nghe... Bấm để dừng" else "Chạm micro để ra lệnh giọng nói",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    if (latestReply.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = latestReply,
                            color = VioletThemePalette.softWhiteText,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nhập lệnh nhanh",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = commandInput,
                            onValueChange = onCommandInputChange,
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text(
                                    "Vd: mở nhạc, tìm dầu gội Lifebuoy, gọi...",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 13.sp
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                                cursorColor = Color.White
                            ),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onSendCommand(commandInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = "Gửi", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickChipButton("Phát nhạc", Icons.Rounded.MusicNote) {
                            onQuickAction("Phát bài hát yêu thích")
                        }
                        QuickChipButton("Tìm mua sắm", Icons.Rounded.ShoppingBag) {
                            onQuickAction("Tìm dầu gội Lifebuoy")
                        }
                        QuickChipButton("Gọi điện", Icons.Rounded.Call) {
                            onQuickAction("Gọi điện")
                        }
                        QuickChipButton("Thời tiết", Icons.Rounded.GraphicEq) {
                            onQuickAction("Dự báo thời tiết")
                        }
                    }
                }
            }
        }

        items(chatHistory.reversed(), key = { it.id }) { turn ->
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = turn.sender,
                            color = Color(0xFF93C5FD),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = turn.timestamp,
                            color = VioletThemePalette.softWhiteText,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = turn.text,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    turn.actionSummary?.let { summary ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• $summary",
                            color = VioletThemePalette.softWhiteText,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickChipButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 12.sp)
    }
}

@Composable
private fun NotificationsTab(
    settings: AssistantSettingsState,
    items: List<ReadNotificationItem>,
    onUpdateFilter: (NotificationFilterSettings) -> Unit,
    onTestReadNotification: () -> Unit,
    onClearNotifications: () -> Unit
) {
    val filter = settings.filterSettings

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Bộ lọc đọc thông báo tiếng Việt thông minh",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FilterSwitchRow("Ngắt nghỉ theo dấu câu", filter.pauseOnPunctuation) {
                        onUpdateFilter(filter.copy(pauseOnPunctuation = it))
                    }
                    FilterSwitchRow("Đọc số tiền thành chữ", filter.readMoneyInWords) {
                        onUpdateFilter(filter.copy(readMoneyInWords = it))
                    }
                    FilterSwitchRow("Đọc số điện thoại từng số", filter.readPhoneDigitByDigit) {
                        onUpdateFilter(filter.copy(readPhoneDigitByDigit = it))
                    }
                    FilterSwitchRow("Thay đường link bằng cụm từ mô tả", filter.replaceUrlWithPhrase) {
                        onUpdateFilter(filter.copy(replaceUrlWithPhrase = it))
                    }
                    FilterSwitchRow("Đọc biểu tượng cảm xúc thành chữ", filter.readEmojiAsText) {
                        onUpdateFilter(filter.copy(readEmojiAsText = it))
                    }
                    FilterSwitchRow("Đọc mã OTP từng chữ số", filter.readOtpDigitByDigit) {
                        onUpdateFilter(filter.copy(readOtpDigitByDigit = it))
                    }
                    FilterSwitchRow("Tóm tắt tin nhắn dài", filter.summarizeLongMessages) {
                        onUpdateFilter(filter.copy(summarizeLongMessages = it))
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onTestReadNotification,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                        ) {
                            Text("Đọc thử thông báo", color = Color.White, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onClearNotifications,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Text("Xóa danh sách", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        items(items, key = { it.id }) { notif ->
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${notif.appLabel} (${notif.packageName})",
                            color = Color(0xFF93C5FD),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = notif.timestamp,
                            color = VioletThemePalette.softWhiteText,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = notif.rawText, color = Color.White, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Chuẩn hóa đọc: ${notif.normalizedText}",
                        color = VioletThemePalette.softWhiteText,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF7C3AED)
            )
        )
    }
}

@Composable
private fun HistoryAndAppsTab(
    settings: AssistantSettingsState,
    chatHistory: List<ChatTurn>,
    installedApps: List<InstalledAppItem>,
    appSearchQuery: String,
    onAppSearchQueryChange: (String) -> Unit,
    onClearHistory: () -> Unit,
    onLaunchApp: (InstalledAppItem) -> Unit
) {
    val filteredApps = remember(installedApps, appSearchQuery) {
        if (appSearchQuery.isBlank()) {
            installedApps
        } else {
            installedApps.filter {
                it.label.contains(appSearchQuery, ignoreCase = true) ||
                    it.packageName.contains(appSearchQuery, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lịch sử hội thoại (${chatHistory.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        OutlinedButton(
                            onClick = onClearHistory,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Text("Xóa lịch sử", color = Color.White, fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    chatHistory.takeLast(5).reversed().forEach { item ->
                        Text(
                            text = "[${item.timestamp}] ${item.sender}: ${item.text}",
                            color = VioletThemePalette.softWhiteText,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ứng dụng trên máy (${filteredApps.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = appSearchQuery,
                        onValueChange = onAppSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text("Tìm tên hoặc package ứng dụng...", color = Color.White.copy(alpha = 0.6f))
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
                        ),
                        singleLine = true
                    )
                }
            }
        }

        items(filteredApps, key = { it.packageName }) { app ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLaunchApp(app) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.14f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    app.icon?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.packageName,
                            color = VioletThemePalette.softWhiteText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    settings: AssistantSettingsState,
    availableVoices: List<VoiceOption>,
    selectedVoiceId: String,
    speechRate: Float,
    speechPitch: Float,
    assistantNameInput: String,
    wakePhraseInput: String,
    onAssistantNameChange: (String) -> Unit,
    onWakePhraseChange: (String) -> Unit,
    onSaveWakeConfig: () -> Unit,
    onToggleAssistantEnabled: (Boolean) -> Unit,
    onChangeShade: (VioletShade) -> Unit,
    onToggleGlass3D: (Boolean) -> Unit,
    onToggleWaveMic: (Boolean) -> Unit,
    onToggleContinuousWake: (Boolean) -> Unit,
    onToggleLockScreen: (Boolean) -> Unit,
    onToggleBackgroundMedia: (Boolean) -> Unit,
    onToggleAutoDuck: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onWeatherRepeatChange: (Int) -> Unit,
    onSelectVoice: (String) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onTestVoice: () -> Unit
) {
    var repeatMinutes by remember { mutableIntStateOf(settings.weatherRepeatMinutes) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Trạng thái & Từ khóa đánh thức",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FilterSwitchRow("Bật dịch vụ Trợ lý AI", settings.assistantEnabled, onToggleAssistantEnabled)
                    FilterSwitchRow("Nghe từ khóa đánh thức liên tục", settings.continuousWakeWord, onToggleContinuousWake)
                    FilterSwitchRow("Đánh thức ngay cả khi khóa màn hình", settings.lockScreenActivation, onToggleLockScreen)
                    FilterSwitchRow("Chạy nền khi nghe nhạc / chơi game", settings.runInBackgroundMedia, onToggleBackgroundMedia)
                    FilterSwitchRow("Tự hạ âm lượng nhạc khi trợ lý nói", settings.autoDuckMusic, onToggleAutoDuck)

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = assistantNameInput,
                        onValueChange = onAssistantNameChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Tên trợ lý", color = Color.White.copy(alpha = 0.8f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
                        ),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = wakePhraseInput,
                        onValueChange = onWakePhraseChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Câu đánh thức (vd: hey trợ lý)", color = Color.White.copy(alpha = 0.8f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
                        ),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onSaveWakeConfig,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                    ) {
                        Text("Lưu cấu hình đánh thức", color = Color.White)
                    }
                }
            }
        }

        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Giao diện Liquid Glass & Sắc độ tím-lam",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VioletShade.entries.forEach { shade ->
                            val selected = shade == settings.violetShade
                            FilterChip(
                                selected = selected,
                                onClick = { onChangeShade(shade) },
                                label = { Text(shade.title, color = Color.White, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.12f),
                                    selectedContainerColor = Color(0xFF2563EB)
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FilterSwitchRow("Hiệu ứng kính nổi 3D", settings.glass3DEffect, onToggleGlass3D)
                    FilterSwitchRow("Hiệu ứng sóng micro khi nghe", settings.waveMicAnimation, onToggleWaveMic)
                }
            }
        }

        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Giọng đọc, Tốc độ, Cao độ & Âm lượng",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    availableVoices.forEach { voice ->
                        val isSelected = voice.id == selectedVoiceId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) Color(0xFF7C3AED).copy(alpha = 0.5f)
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .clickable { onSelectVoice(voice.id) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = (if (isSelected) "✓ " else "") + voice.displayName,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Âm lượng trợ lý: ${settings.assistantVolumePercent}%",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Slider(
                        value = settings.assistantVolumePercent.toFloat(),
                        onValueChange = onVolumeChange,
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF38BDF8)
                        )
                    )

                    Text(
                        text = "Tốc độ đọc: ${String.format(Locale.US, "%.1fx", speechRate)}",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Slider(
                        value = speechRate,
                        onValueChange = onSpeechRateChange,
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFFA78BFA)
                        )
                    )

                    Text(
                        text = "Cao độ giọng: ${String.format(Locale.US, "%.1fx", speechPitch)}",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Slider(
                        value = speechPitch,
                        onValueChange = onSpeechPitchChange,
                        valueRange = 0.7f..1.4f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF38BDF8)
                        )
                    )

                    Text(
                        text = "Tần suất nhắc thời tiết: mỗi $repeatMinutes phút",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Slider(
                        value = repeatMinutes.toFloat(),
                        onValueChange = {
                            val v = it.toInt().coerceIn(10, 120)
                            repeatMinutes = v
                            onWeatherRepeatChange(v)
                        },
                        valueRange = 10f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF22C55E)
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onTestVoice,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text("Nghe thử giọng đọc", color = Color.White)
                    }
                }
            }
        }
    }
}

private fun currentTimeLabel(): String {
    return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
}
