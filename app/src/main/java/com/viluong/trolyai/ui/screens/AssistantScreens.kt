package com.viluong.trolyai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.viluong.trolyai.ai.GeminiBrainClient
import com.viluong.trolyai.ui.theme.LiquidBgBrush
import com.viluong.trolyai.ui.theme.liquidGlassCard
import com.viluong.trolyai.voice.VietnameseTextNormalizer
import com.viluong.trolyong.voice.VoiceOption
import kotlinx.coroutines.launch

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
                    .background(Color(0x4D1E1B4B))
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
                            .background(if (active) Color(0x33FFFFFF) else Color.Transparent)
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
                .background(LiquidBgBrush)
                .padding(innerPadding)
                .padding(14.dp)
        ) {
            when (selectedTab) {
                0 -> AiAssistantTab(
                    apiKey = apiKey,
                    isListening = isListening,
                    spokenResult = spokenResult,
                    onConsumedSpokenResult = onConsumedSpokenResult,
                    onStartListening = onStartListening,
                    onStopListening = onStopListening,
                    onSpeakText = onSpeakText
                )
                1 -> NotificationReaderTab(onSpeakText = onSpeakText)
                2 -> HistoryTab()
                else -> SettingsTab(
                    availableVoices = availableVoices,
                    apiKey = apiKey,
                    onApiKeyChange = { apiKey = it },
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
private fun AiAssistantTab(
    apiKey: String,
    isListening: Boolean,
    spokenResult: String,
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
                lastReply = "Bạn nói: \"$heard\" (nhập mã API Gemini trong Cài đặt để AI trả lời tự động)"
                onSpeakText(heard)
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
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Trợ lý AI", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
                modifier = Modifier
                    .size(150.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x99FFFFFF), Color(0x33A78BFA))
                        )
                    )
                    .clickable {
                        if (isListening) {
                            onStopListening()
                        } else {
                            onStartListening()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Bật hoặc dừng mic",
                    tint = Color.White,
                    modifier = Modifier.size(60.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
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
private fun NotificationReaderTab(onSpeakText: (String) -> Unit) {
    val apps = remember {
        mutableStateListOf(
            Pair("Zalo • Nhắn tin", true),
            Pair("Messenger • Nhắn tin", true),
            Pair("Facebook • Mạng xã hội", true),
            Pair("Ngân hàng • Biến động số dư", true)
        )
    }
    val selectedHours = remember {
        mutableStateListOf<Boolean>().apply {
            for (h in 0..23) add(h in 7..21)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth().liquidGlassCard().padding(14.dp)) {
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
            Column(modifier = Modifier.fillMaxWidth().liquidGlassCard().padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("App được phép đọc thông báo", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Chọn hết",
                            color = Color(0xFF38BDF8),
                            modifier = Modifier.clickable {
                                for (i in apps.indices) apps[i] = apps[i].copy(second = true)
                            }
                        )
                        Text(
                            "Bỏ hết",
                            color = Color(0xFFFCA5A5),
                            modifier = Modifier.clickable {
                                for (i in apps.indices) apps[i] = apps[i].copy(second = false)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                apps.forEachIndexed { idx, (name, checked) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { apps[idx] = name to !checked },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(name, color = Color.White)
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { apps[idx] = name to it }
                        )
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().liquidGlassCard().padding(14.dp)) {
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
            val sampleRaw = "Nhận ck 5000000 lúc bây giờ là 22g"
            val normalizedSample = VietnameseTextNormalizer.normalize(sampleRaw)
            Column(modifier = Modifier.fillMaxWidth().liquidGlassCard().padding(14.dp)) {
                Text("Bộ Lọc Chuẩn Hóa Đọc Tiếng Việt", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Gốc: $sampleRaw", color = Color(0xFFDDD6FE), fontSize = 13.sp)
                Text("Đọc thành: $normalizedSample", color = Color(0xFF86EFAC), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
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

@Composable
private fun HistoryTab() {
    val logs = listOf(
        "Cảnh báo 12:00 sắp có mưa (báo lúc 10:00)",
        "Thông báo ngân hàng: nhận chuyển khoản năm triệu đồng",
        "Đọc giờ buổi đêm: 22 giờ"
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
                modifier = Modifier.fillMaxWidth().liquidGlassCard().padding(14.dp)
            ) {
                Text(itemText, color = Color.White, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SettingsTab(
    availableVoices: List<VoiceOption>,
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    onSelectVoice: (String) -> Unit,
    onChangeTone: (Float, Float) -> Unit,
    onSpeakText: (String) -> Unit,
    onToggleService: (Boolean) -> Unit
) {
    var assistantVolume by remember { mutableFloatStateOf(70f) }
    var duckMedia by remember { mutableStateOf(true) }
    var wakeWord by remember { mutableStateOf("Hey trợ lý") }
    var serviceEnabled by remember { mutableStateOf(true) }

    var selectedVoiceId by remember(availableVoices) {
        mutableStateOf(availableVoices.firstOrNull()?.id.orEmpty())
    }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var speechPitch by remember { mutableFloatStateOf(1.0f) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Cài đặt", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().liquidGlassCard().padding(14.dp)) {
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
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = wakeWord,
                    onValueChange = { wakeWord = it },
                    label = { Text("Lệnh đánh thức", color = Color(0xFFE9D5FF)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
            Column(modifier = Modifier.fillMaxWidth().liquidGlassCard().padding(14.dp)) {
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
            Column(modifier = Modifier.fillMaxWidth().liquidGlassCard().padding(14.dp)) {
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
