package com.viluong.trolyai.ui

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.viluong.trolyai.model.AssistantSettingsState
import com.viluong.trolyai.model.ChatTurn
import com.viluong.trolyai.model.NotificationFilterSettings
import com.viluong.trolyai.model.ReadNotificationItem
import com.viluong.trolyai.model.VioletShade

@Composable
fun LiquidGlassCard(
    settings: AssistantSettingsState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val baseColor = settings.violetShade.cardColor
    val borderColor = if (settings.glass3DEffect) {
        Color.White.copy(alpha = 0.28f)
    } else {
        settings.violetShade.secondaryColor.copy(alpha = 0.35f)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(width = 1.dp, color = borderColor, shape = shape),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = baseColor),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (settings.glass3DEffect) 8.dp else 2.dp
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (settings.glass3DEffect) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.14f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
fun AssistantTabScreen(
    settings: AssistantSettingsState,
    chatHistory: List<ChatTurn>,
    isListening: Boolean,
    partialVoiceText: String,
    lastStatusText: String,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onSendCommand: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onToggleForegroundService: (Boolean) -> Unit,
    onToggleBubbleService: (Boolean) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val primary = settings.violetShade.primaryColor
    val secondary = settings.violetShade.secondaryColor

    val quickCommands = listOf(
        "Mấy giờ rồi",
        "Hôm nay ngày mấy",
        "Mở Zalo",
        "Mở YouTube",
        "Bật chế độ nền",
        "Bật bong bóng nổi"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassCard(settings = settings) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TRỢ LÝ AI • VĨ LƯƠNG",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = lastStatusText,
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = if (isListening) {
                                        listOf(Color(0xFFEF4444), Color(0xFFF97316))
                                    } else {
                                        listOf(primary, secondary)
                                    }
                                )
                            )
                            .clickable {
                                if (isListening) onStopVoice() else onStartVoice()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = "Giọng nói",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                if (isListening || partialVoiceText.isNotBlank()) {
                    Text(
                        text = if (partialVoiceText.isNotBlank()) "Đang nghe: \"$partialVoiceText\"" else "Đang lắng nghe giọng nói...",
                        color = Color(0xFFBAE6FD),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickCommands.forEach { cmd ->
                        FilterChip(
                            selected = false,
                            onClick = { onSendCommand(cmd) },
                            label = {
                                Text(
                                    text = cmd,
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.10f)
                            )
                        )
                    }
                }
            }
        }

        LiquidGlassCard(settings = settings) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dịch vụ chạy nền & Bong bóng",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (chatHistory.isNotEmpty()) {
                        Text(
                            text = "Xóa hội thoại",
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp,
                            modifier = Modifier.clickable { onClearChat() }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleForegroundService(true) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Bật nền", color = Color.White, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onToggleForegroundService(false) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Tắt nền", color = Color.White, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onToggleBubbleService(true) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Bật bong bóng", color = Color.White, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onToggleBubbleService(false) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Tắt bong bóng", color = Color.White, fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenNotificationAccess,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Quyền thông báo", color = Color(0xFF93C5FD), fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenOverlayPermission,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Quyền vẽ đè", color = Color(0xFF93C5FD), fontSize = 12.sp)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(chatHistory, key = { it.id }) { turn ->
                val isUser = turn.role.equals("user", ignoreCase = true)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isUser) primary.copy(alpha = 0.45f)
                                else Color.White.copy(alpha = 0.12f)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isUser) "Bạn" else "Trợ Lý AI",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = turn.timestamp,
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 10.sp
                                )
                                if (!isUser) {
                                    Icon(
                                        imageVector = Icons.Rounded.VolumeUp,
                                        contentDescription = "Đọc lại",
                                        tint = Color(0xFF93C5FD),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onSpeakText(turn.text) }
                                    )
                                }
                            }
                        }
                        Text(
                            text = turn.text,
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = "Nhập lệnh cho Trợ Lý AI...",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 13.sp
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            Button(
                onClick = {
                    val trimmed = inputText.trim()
                    if (trimmed.isNotEmpty()) {
                        onSendCommand(trimmed)
                        inputText = ""
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = primary),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Send,
                    contentDescription = "Gửi lệnh",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
fun NotificationsTabScreen(
    settings: AssistantSettingsState,
    notifications: List<ReadNotificationItem>,
    onSpeakNotification: (ReadNotificationItem) -> Unit,
    onClearNotifications: () -> Unit,
    onOpenNotificationAccess: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassCard(settings = settings) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = Color(0xFF93C5FD)
                    )
                    Column {
                        Text(
                            text = "Thông báo đã ghi nhận (${notifications.size})",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tự động chuẩn hóa tiền tệ, số điện thoại, OTP & link",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenNotificationAccess,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Cấp quyền", color = Color.White, fontSize = 12.sp)
                    }
                    if (notifications.isNotEmpty()) {
                        IconButton(onClick = onClearNotifications) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Xóa thông báo",
                                tint = Color(0xFFFCA5A5)
                            )
                        }
                    }
                }
            }
        }

        if (notifications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Chưa có thông báo nào được ghi nhận.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(notifications, key = { it.id }) { item ->
                    LiquidGlassCard(settings = settings) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.appLabel} • ${item.timestamp}",
                                    color = Color(0xFF93C5FD),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = "Đọc thông báo",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { onSpeakNotification(item) }
                                )
                            }
                            Text(
                                text = item.rawText,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            if (item.normalizedText.isNotBlank() && item.normalizedText != item.rawText) {
                                Text(
                                    text = "Đọc chuẩn: ${item.normalizedText}",
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryTabScreen(
    settings: AssistantSettingsState,
    chatHistory: List<ChatTurn>,
    onSpeakText: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassCard(settings = settings) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lịch sử tương tác (${chatHistory.size})",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                if (chatHistory.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearHistory,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Xóa tất cả", color = Color(0xFFFCA5A5), fontSize = 12.sp)
                    }
                }
            }
        }

        if (chatHistory.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Chưa có lịch sử lệnh hoặc hội thoại.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chatHistory, key = { it.id }) { turn ->
                    LiquidGlassCard(settings = settings) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${if (turn.role == "user") "Người dùng" else "Trợ Lý AI"} • ${turn.timestamp}",
                                    color = Color(0xFF93C5FD),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = turn.text,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = "Đọc",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(20.dp)
                                    .clickable { onSpeakText(turn.text) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsTabScreen(
    settings: AssistantSettingsState,
    onUpdateSettings: ((AssistantSettingsState) -> AssistantSettingsState) -> Unit,
    onUpdateFilterSettings: ((NotificationFilterSettings) -> NotificationFilterSettings) -> Unit
) {
    val primary = settings.violetShade.primaryColor

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassCard(settings = settings) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Giao diện & Hiệu ứng Liquid Glass",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Tông màu chủ đạo",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VioletShade.entries.forEach { shade ->
                        val selected = settings.violetShade == shade
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdateSettings { current -> current.copy(violetShade = shade) }
                            },
                            label = {
                                Text(
                                    text = shade.title,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary.copy(alpha = 0.55f),
                                selectedLabelColor = Color.White,
                                labelColor = Color.White.copy(alpha = 0.85f)
                            )
                        )
                    }
                }

                SettingSwitchRow(
                    title = "Hiệu ứng kính 3D (Liquid Glass)",
                    subtitle = "Tăng độ bóng viền và chiều sâu thẻ giao diện",
                    checked = settings.glass3DEffect,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(glass3DEffect = checked) }
                    }
                )

                SettingSwitchRow(
                    title = "Hiệu ứng sóng mic",
                    subtitle = "Hiển thị trạng thái động khi thu giọng nói",
                    checked = settings.waveMicAnimation,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(waveMicAnimation = checked) }
                    }
                )
            }
        }

        LiquidGlassCard(settings = settings) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Trợ lý giọng nói & Dịch vụ",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                SettingSwitchRow(
                    title = "Bật Trợ Lý AI",
                    subtitle = "Cho phép phản hồi lệnh và xử lý thông báo",
                    checked = settings.assistantEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(assistantEnabled = checked) }
                    }
                )

                SettingSwitchRow(
                    title = "Nghe liên tục / Từ khóa đánh thức",
                    subtitle = "Sẵn sàng nhận lệnh nhanh khi bật dịch vụ",
                    checked = settings.continuousWakeword,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(continuousWakeword = checked) }
                    }
                )

                SettingSwitchRow(
                    title = "Cho phép kích hoạt trên màn hình khóa",
                    subtitle = "Hỗ trợ mở nhanh khi thiết bị đang khóa",
                    checked = settings.lockScreenActivation,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(lockScreenActivation = checked) }
                    }
                )

                SettingSwitchRow(
                    title = "Tự động giảm âm lượng nhạc khi đọc",
                    subtitle = "Ưu tiên giọng đọc của Trợ Lý AI",
                    checked = settings.autoDuckMusic,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(autoDuckMusic = checked) }
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Âm lượng giọng đọc: ${settings.assistantVolumePercent}%",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = settings.assistantVolumePercent.toFloat(),
                        onValueChange = { value ->
                            onUpdateSettings { it.copy(assistantVolumePercent = value.toInt()) }
                        },
                        valueRange = 10f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = primary,
                            activeTrackColor = primary
                        )
                    )
                }
            }
        }

        LiquidGlassCard(settings = settings) {
            val filter = settings.filterSettings
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Bộ lọc chuẩn hóa khi đọc thông báo",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                SettingSwitchRow(
                    title = "Đọc số tiền thành chữ",
                    subtitle = "Ví dụ: 500.000đ → năm trăm nghìn đồng",
                    checked = filter.readMoneyInWords,
                    onCheckedChange = { checked ->
                        onUpdateFilterSettings { it.copy(readMoneyInWords = checked) }
                    }
                )

                SettingSwitchRow(
                    title = "Đọc từng số điện thoại",
                    subtitle = "Đọc tách từng chữ số để dễ nghe",
                    checked = filter.readPhoneDigitByDigit,
                    onCheckedChange = { checked ->
                        onUpdateFilterSettings { it.copy(readPhoneDigitByDigit = checked) }
                    }
                )

                SettingSwitchRow(
                    title = "Đọc từng số mã OTP",
                    subtitle = "Đọc rõ từng chữ số mã xác thực",
                    checked = filter.readOtpDigitByDigit,
                    onCheckedChange = { checked ->
                        onUpdateFilterSettings { it.copy(readOtpDigitByDigit = checked) }
                    }
                )

                SettingSwitchRow(
                    title = "Thay đường link bằng lời nhắc",
                    subtitle = "Đọc \"có kèm đường link\" thay vì đọc URL dài",
                    checked = filter.replaceUrlWithPhrase,
                    onCheckedChange = { checked ->
                        onUpdateFilterSettings { it.copy(replaceUrlWithPhrase = checked) }
                    }
                )

                SettingSwitchRow(
                    title = "Đọc biểu tượng cảm xúc thành chữ",
                    subtitle = "Chuyển emoji phổ biến thành từ tiếng Việt",
                    checked = filter.readEmojiAsText,
                    onCheckedChange = { checked ->
                        onUpdateFilterSettings { it.copy(readEmojiAsText = checked) }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
        }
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
