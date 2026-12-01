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
    isListening: Boolean,
    isSpeaking: Boolean,
    partialSpeech: String,
    latestReply: String,
    onMicClick: () -> Unit,
    onSendTextCommand: (String) -> Unit,
    onRequestPermissions: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val primary = settings.violetShade.primaryColor
    val secondary = settings.violetShade.secondaryColor

    val quickCommands = listOf(
        "Mấy giờ rồi",
        "Hôm nay ngày mấy",
        "Mở Zalo",
        "Mở YouTube",
        "Đi nhậu",
        "Nơi bán dép da đẹp"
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
                            text = if (isSpeaking) "Đang đọc phản hồi..." else latestReply,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            maxLines = 3,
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
                            .clickable { onMicClick() },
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

                if (isListening || partialSpeech.isNotBlank()) {
                    Text(
                        text = if (partialSpeech.isNotBlank()) "Đang nghe: \"$partialSpeech\"" else "Đang lắng nghe giọng nói...",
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
                            onClick = { onSendTextCommand(cmd) },
                            label = {
                                Text(
                                    text = cmd,
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.12f)
                            )
                        )
                    }
                }

                OutlinedButton(
                    onClick = onRequestPermissions,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Cấp quyền Micro, Danh bạ, Gọi điện & Vẽ đè",
                        color = Color(0xFF93C5FD),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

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
                        onSendTextCommand(trimmed)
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
    onUpdateFilter: ((NotificationFilterSettings) -> NotificationFilterSettings) -> Unit,
    onSpeakSample: (String) -> Unit,
    onClearNotifications: () -> Unit
) {
    val filter = settings.filterSettings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassCard(settings = settings) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        Text(
                            text = "Thông báo & Bộ lọc đọc (${notifications.size})",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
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

                SettingSwitchRow(
                    title = "Đọc số tiền thành chữ",
                    subtitle = "Ví dụ: 500.000đ → năm trăm nghìn đồng",
                    checked = filter.readMoneyInWords,
                    onCheckedChange = { checked ->
                        onUpdateFilter { it.copy(readMoneyInWords = checked) }
                    }
                )
                SettingSwitchRow(
                    title = "Đọc từng số điện thoại",
                    subtitle = "Đọc tách từng chữ số để dễ nghe",
                    checked = filter.readPhoneDigitByDigit,
                    onCheckedChange = { checked ->
                        onUpdateFilter { it.copy(readPhoneDigitByDigit = checked) }
                    }
                )
                SettingSwitchRow(
                    title = "Đọc từng số mã OTP",
                    subtitle = "Đọc rõ từng chữ số mã xác thực",
                    checked = filter.readOtpDigitByDigit,
                    onCheckedChange = { checked ->
                        onUpdateFilter { it.copy(readOtpDigitByDigit = checked) }
                    }
                )
                SettingSwitchRow(
                    title = "Thay đường link bằng lời nhắc",
                    subtitle = "Đọc \"có kèm đường link\" thay vì đọc URL dài",
                    checked = filter.replaceUrlWithPhrase,
                    onCheckedChange = { checked ->
                        onUpdateFilter { it.copy(replaceUrlWithPhrase = checked) }
                    }
                )
                SettingSwitchRow(
                    title = "Đọc biểu tượng cảm xúc thành chữ",
                    subtitle = "Chuyển emoji phổ biến thành từ tiếng Việt",
                    checked = filter.readEmojiAsText,
                    onCheckedChange = { checked ->
                        onUpdateFilter { it.copy(readEmojiAsText = checked) }
                    }
                )
            }
        }

        if (notifications.isEmpty()) {
            LiquidGlassCard(settings = settings) {
                Text(
                    text = "Chưa có thông báo nào được ghi nhận.",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 14.sp
                )
            }
        } else {
            notifications.forEach { item ->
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
                                    .clickable {
                                        onSpeakSample(item.normalizedText.ifBlank { item.rawText })
                                    }
                            )
                        }
                        Text(
                            text = item.rawText,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryTabScreen(
    settings: AssistantSettingsState,
    history: List<ChatTurn>,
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
                    text = "Lịch sử tương tác (${history.size})",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                if (history.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearHistory,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Xóa tất cả", color = Color(0xFFFCA5A5), fontSize = 12.sp)
                    }
                }
            }
        }

        if (history.isEmpty()) {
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
                items(history, key = { it.id }) { turn ->
                    LiquidGlassCard(settings = settings) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${turn.sender} • ${turn.timestamp}",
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
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsTabScreen(
    settings: AssistantSettingsState,
    onUpdateSettings: ((AssistantSettingsState) -> AssistantSettingsState) -> Unit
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
                    title = "Chạy nền đa phương tiện",
                    subtitle = "Duy trì dịch vụ nền ổn định",
                    checked = settings.runInBackgroundMedia,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(runInBackgroundMedia = checked) }
                    }
                )

                SettingSwitchRow(
                    title = "Cho phép kích hoạt trên màn hình khóa",
                    subtitle = "Hỗ trợ bong bóng nổi và mở nhanh",
                    checked = settings.lockScreenActivation,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(lockScreenActivation = checked) }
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
