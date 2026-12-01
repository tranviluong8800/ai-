package com.viluong.trolyai.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.viluong.trolyai.model.AssistantSettingsState
import com.viluong.trolyai.model.ChatTurn
import com.viluong.trolyai.model.NotificationFilterSettings
import com.viluong.trolyai.model.ReadNotificationItem
import com.viluong.trolyai.model.VioletShade
import com.viluong.trolyai.util.VietnameseTextNormalizer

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
    val context = LocalContext.current
    var typedCommand by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.assistantEnabled) "Trợ Lý AI đang bật" else "Trợ Lý AI đang tắt",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                isSpeaking -> "Đang trả lời bằng giọng nói..."
                                isListening -> "Đang lắng nghe (dứt câu 2200ms)..."
                                else -> "Nói \"Ok trợ lý\" hoặc bấm micro để ra lệnh"
                            },
                            color = VioletThemePalette.softWhiteText,
                            fontSize = 13.sp
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    ) {
                        Text("Quyền thông báo", color = Color.White, fontSize = 12.sp)
                    }
                }

                if (settings.waveMicAnimation && (isListening || isSpeaking)) {
                    Spacer(modifier = Modifier.height(12.dp))
                    WaveBarsIndicator(active = isListening || isSpeaking)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(
                                if (isListening) Color(0xFF10B981) else Color.White.copy(alpha = 0.24f)
                            )
                            .border(2.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                            .clickable { onMicClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Bật/tắt micro",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                if (partialSpeech.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Đang nghe: $partialSpeech",
                        color = Color(0xFFE0E7FF),
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = typedCommand,
                        onValueChange = { typedCommand = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text("VD: gọi anh sơn, mở zalo, nơi bán dép da đẹp...", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.45f)
                        ),
                        singleLine = true
                    )
                    IconButton(
                        onClick = {
                            if (typedCommand.isNotBlank()) {
                                onSendTextCommand(typedCommand)
                                typedCommand = ""
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = "Gửi lệnh", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRequestPermissions, modifier = Modifier.weight(1f)) {
                        Text("Cấp quyền máy", color = Color.White, fontSize = 12.sp)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Quyền bong bóng", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Text(
                    text = "Phản hồi gần nhất",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = latestReply.ifBlank { "Sẵn sàng nhận lệnh từ anh." },
                    color = VioletThemePalette.softWhiteText,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun WaveBarsIndicator(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "wave_bars")
    val heights = (0..6).map { idx ->
        val h by transition.animateFloat(
            initialValue = 8f,
            targetValue = if (active) (18f + (idx % 3) * 10f) else 8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 320 + idx * 70),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar_$idx"
        )
        h
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .width(6.dp)
                    .height(h.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.9f))
            )
        }
    }
}

@Composable
fun NotificationsTabScreen(
    settings: AssistantSettingsState,
    notifications: List<ReadNotificationItem>,
    onFilterChange: (NotificationFilterSettings) -> Unit,
    onSpeakSample: (String) -> Unit,
    onClearNotifications: () -> Unit
) {
    val context = LocalContext.current
    val filters = settings.filterSettings
    var sampleInput by remember {
        mutableStateOf("Bạn nhận được 5.000.000đ. Mã OTP 123456. Gọi 0795678923 😊❤️ https://bank.vn/xac-thuc")
    }
    val normalizedPreview = remember(sampleInput, filters) {
        VietnameseTextNormalizer.normalizeForSpeech(sampleInput, filters)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bộ Lọc Chuẩn Hóa Đọc Tiếng Việt",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tự động chuẩn hóa dấu câu, tiền VNĐ, số điện thoại, link URL, emoji và mã OTP trước khi đọc.",
                            color = VioletThemePalette.softWhiteText,
                            fontSize = 13.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Mở cài đặt Truy cập thông báo của hệ thống", color = Color.White)
                }

                Spacer(modifier = Modifier.height(12.dp))

                FilterToggleRow("Ngừng nhịp dấu câu (., ! ? :)", filters.pauseOnPunctuation) {
                    onFilterChange(filters.copy(pauseOnPunctuation = it))
                }
                FilterToggleRow("Đọc số tiền (5.000.000đ -> 5 triệu đồng)", filters.readMoneyInWords) {
                    onFilterChange(filters.copy(readMoneyInWords = it))
                }
                FilterToggleRow("Đọc từng số điện thoại (0795...)", filters.readPhoneDigitByDigit) {
                    onFilterChange(filters.copy(readPhoneDigitByDigit = it))
                }
                FilterToggleRow("Thay link https:// bằng 'có kèm đường link'", filters.replaceUrlWithPhrase) {
                    onFilterChange(filters.copy(replaceUrlWithPhrase = it))
                }
                FilterToggleRow("Đọc icon 😊 ❤️ 😡 thành chữ", filters.readEmojiAsText) {
                    onFilterChange(filters.copy(readEmojiAsText = it))
                }
                FilterToggleRow("Đọc từng số mã OTP (123456)", filters.readOtpDigitByDigit) {
                    onFilterChange(filters.copy(readOtpDigitByDigit = it))
                }
                FilterToggleRow("Tóm tắt tin nhắn dài trước khi đọc", filters.summarizeLongMessages) {
                    onFilterChange(filters.copy(summarizeLongMessages = it))
                }
            }
        }

        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Text(
                    text = "Thử nghiệm bộ lọc trực tiếp",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = sampleInput,
                    onValueChange = { sampleInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.45f)
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Văn bản trợ lý sẽ đọc: $normalizedPreview",
                    color = Color(0xFFFEF08A),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onSpeakSample(normalizedPreview) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Đọc thử ngay", color = Color.White)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Thông báo đã ghi nhận (${notifications.size})",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                if (notifications.isNotEmpty()) {
                    IconButton(onClick = onClearNotifications) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa", tint = Color.White)
                    }
                }
            }
        }

        items(notifications, key = { it.id }) { item ->
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Text("${item.appLabel} • ${item.timestamp}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Gốc: ${item.rawText}", color = VioletThemePalette.softWhiteText, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Đọc: ${item.normalizedText}", color = Color(0xFFBBF7D0), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun FilterToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF10B981))
        )
    }
}

@Composable
fun HistoryTabScreen(
    settings: AssistantSettingsState,
    history: List<ChatTurn>,
    onClearHistory: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lịch sử hội thoại & lệnh (${history.size})",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                if (history.isNotEmpty()) {
                    OutlinedButton(onClick = onClearHistory) {
                        Text("Xóa lịch sử", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item {
                LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                    Text(
                        text = "Chưa có lượt trò chuyện hoặc lệnh nào được lưu.",
                        color = VioletThemePalette.softWhiteText,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            items(history, key = { it.id }) { turn ->
                LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = turn.sender, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(text = turn.timestamp, color = VioletThemePalette.softWhiteText, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = turn.text, color = Color.White, fontSize = 14.sp)
                    if (!turn.actionSummary.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Nhóm: ${turn.actionSummary}", color = Color(0xFFBAE6FD), fontSize = 12.sp)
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
    val repeatOptions = listOf(
        0 to "Không lặp",
        15 to "15 phút",
        30 to "30 phút",
        60 to "1 tiếng"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Text(
                    text = "Độ đậm nhạt Tím Lam",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                VioletShade.entries.forEach { shadeOption ->
                    val selected = settings.violetShade == shadeOption
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(violetShade = shadeOption) } }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(shadeOption.primaryColor)
                                .border(1.5.dp, Color.White, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(shadeOption.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(shadeOption.hexRange, color = VioletThemePalette.softWhiteText, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Text(
                    text = "Hiệu ứng thị giác 3D",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingSwitchRow(
                    title = "Hiệu ứng kính 3D trong suốt nổi khối",
                    subtitle = "Bật lớp kính mờ khúc xạ ánh sáng và viền nổi khối trên toàn bộ icon và thẻ giao diện.",
                    checked = settings.glass3DEffect,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(glass3DEffect = v) } }
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingSwitchRow(
                    title = "Hoạt ảnh dải sóng nhạc & Mic nhảy theo giọng nói",
                    subtitle = "Hiển thị dải sóng âm thanh gợn sóng và hiệu ứng vòng lan tỏa khi trợ lý nghe hoặc nói.",
                    checked = settings.waveMicAnimation,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(waveMicAnimation = v) } }
                )
            }
        }

        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Text(
                    text = "Âm lượng riêng của Trợ lý AI: ${settings.assistantVolumePercent}%",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = settings.assistantVolumePercent.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(assistantVolumePercent = v.toInt()) } },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                SettingSwitchRow(
                    title = "Tự động giảm nhạc khi trợ lý nói",
                    subtitle = "Tạm hạ âm lượng nhạc nền khi trợ lý phát giọng nói.",
                    checked = settings.autoDuckMusic,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoDuckMusic = v) } }
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Lặp cảnh báo thời tiết trước 2 tiếng",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeatOptions.forEach { (mins, label) ->
                        val isSelected = settings.weatherRepeatMinutes == mins
                        FilterChip(
                            selected = isSelected,
                            onClick = { onUpdateSettings { it.copy(weatherRepeatMinutes = mins) } },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color.White,
                                selectedLabelColor = Color(0xFF31105F),
                                containerColor = Color.White.copy(alpha = 0.14f),
                                labelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        item {
            LiquidGlassCard(shade = settings.violetShade, glass3D = settings.glass3DEffect) {
                Text(
                    text = "Điều khiển hệ thống & chạy nền",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                SettingSwitchRow(
                    title = "Bật Trợ Lý AI (Đồng bộ Quick Settings Tile)",
                    subtitle = "Khi tắt, micro và đọc thông báo sẽ ngưng hoàn toàn để tiết kiệm pin. Đồng bộ 100% với ô 'Trợ lý AI' trong Cài đặt nhanh.",
                    checked = settings.assistantEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(assistantEnabled = v) } }
                )
                Spacer(modifier = Modifier.height(10.dp))

                SettingSwitchRow(
                    title = "Lắng nghe từ đánh thức liên tục",
                    subtitle = "Tự động bật mic khi bạn nói từ đánh thức mà không cần chạm màn hình.",
                    checked = settings.continuousWakeWord,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(continuousWakeWord = v) } }
                )
                Spacer(modifier = Modifier.height(10.dp))

                SettingSwitchRow(
                    title = "Kích hoạt khi màn hình TẮT & KHÓA",
                    subtitle = "Cho phép gọi trợ lý và hiển thị giao diện trả lời ngay trên màn hình khóa Android.",
                    checked = settings.lockScreenActivation,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(lockScreenActivation = v) } }
                )
                Spacer(modifier = Modifier.height(10.dp))

                SettingSwitchRow(
                    title = "Chạy nền khi chơi game / xem YouTube",
                    subtitle = "Giữ dịch vụ trợ lý chạy ngầm ổn định qua Foreground Service, không bị gián đoạn.",
                    checked = settings.runInBackgroundMedia,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(runInBackgroundMedia = v) } }
                )
            }
        }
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
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(text = title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = VioletThemePalette.softWhiteText, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF2563EB)
            )
        )
    }
}
