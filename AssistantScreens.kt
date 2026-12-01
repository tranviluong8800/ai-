package com.viluong.trolyai.ui

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.viluong.trolyai.model.AssistantSettingsState
import com.viluong.trolyai.model.BrowserTargetState
import com.viluong.trolyong.model.ChatTurn
import com.viluong.trolyong.model.NotificationFilterMode
import com.viluong.trolyong.model.ReadNotificationItem
import com.viluong.trolyong.model.VioletShade
import kotlin.math.roundToInt

private val GlassCardColor = Color.White.copy(alpha = 0.14f)
private val GlassBorderSoft = Color.White.copy(alpha = 0.24f)

@Composable
private fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = GlassCardColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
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
    var textInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TRỢ LÝ AI • VĨ LƯƠNG",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (settings.assistantEnabled) "Đang hoạt động • Liquid Glass" else "Đang tạm tắt",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = onRequestPermissions,
                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderSoft)
                ) {
                    Text(text = "Cấp quyền", color = Color.White, fontSize = 12.sp)
                }
            }
        }

        item {
            LiquidGlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = when {
                            isListening -> "Đang nghe giọng nói..."
                            isSpeaking -> "Đang phản hồi..."
                            else -> "Chạm micro hoặc nhập lệnh"
                        },
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isListening -> Color(0xFFFF5A79)
                                    isSpeaking -> Color(0xFF38BDF8)
                                    else -> Color.White.copy(alpha = 0.24f)
                                }
                            )
                            .clickable { onMicClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Micro",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    if (partialSpeech.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "\"$partialSpeech\"",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        item {
            LiquidGlassCard {
                Column {
                    Text(
                        text = "Phản hồi gần nhất",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = latestReply,
                        color = Color.White,
                        fontSize = 15.sp,
                        lineHeight = 21.sp
                    )
                }
            }
        }

        item {
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                text = "Nhập lệnh cho trợ lý...",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(alpha = 0.65f),
                            unfocusedBorderColor = GlassBorderSoft,
                            cursorColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val cmd = textInput.trim()
                            if (cmd.isNotEmpty()) {
                                onSendTextCommand(cmd)
                                textInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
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
    }
}

@Composable
fun NotificationsTabScreen(
    settings: AssistantSettingsState,
    notifications: List<ReadNotificationItem>,
    onFilterChange: (NotificationFilterMode) -> Unit,
    onSpeakSample: (String) -> Unit,
    onClearNotifications: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Thông báo đã đọc (${notifications.size})",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClearNotifications) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Xóa thông báo",
                        tint = Color.White
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotificationFilterMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.filterSettings == mode,
                        onClick = { onFilterChange(mode) },
                        label = {
                            Text(
                                text = mode.name,
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }

        if (notifications.isEmpty()) {
            item {
                LiquidGlassCard {
                    Text(
                        text = "Chưa có thông báo nào được ghi nhận.",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            items(notifications) { item ->
                LiquidGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.appName} • ${item.title}",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.content,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp
                            )
                        }
                        IconButton(
                            onClick = { onSpeakSample("${item.title}: ${item.content}") }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = "Đọc lại",
                                tint = Color.White
                            )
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
    history: List<ChatTurn>,
    onClearHistory: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lịch sử hội thoại (${history.size})",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClearHistory) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Xóa lịch sử",
                        tint = Color.White
                    )
                }
            }
        }

        if (history.isEmpty()) {
            item {
                LiquidGlassCard {
                    Text(
                        text = "Chưa có lịch sử tương tác.",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            items(history) { turn ->
                LiquidGlassCard {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = turn.speaker,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = turn.tag,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = turn.message,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 14.sp
                        )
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
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Cài đặt hệ thống",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            SettingSwitchCard(
                title = "Bật Trợ Lý AI",
                subtitle = "Cho phép nhận lệnh giọng nói và văn bản",
                checked = settings.assistantEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(assistantEnabled = v) } }
            )
        }

        item {
            SettingSwitchCard(
                title = "Chạy nền đa phương tiện",
                subtitle = "Duy trì dịch vụ nền ổn định",
                checked = settings.runInBackgroundMedia,
                onCheckedChange = { v -> onUpdateSettings { it.copy(runInBackgroundMedia = v) } }
            )
        }

        item {
            SettingSwitchCard(
                title = "Kích hoạt trên màn hình khóa",
                subtitle = "Hiển thị và đánh thức khi khóa màn hình",
                checked = settings.lockScreenActivation,
                onCheckedChange = { v -> onUpdateSettings { it.copy(lockScreenActivation = v) } }
            )
        }

        item {
            SettingSwitchCard(
                title = "Tự giảm nhạc khi nói",
                subtitle = "Hạ âm lượng nhạc nền khi trợ lý phản hồi",
                checked = settings.autoDuckMusic,
                onCheckedChange = { v -> onUpdateSettings { it.copy(autoDuckMusic = v) } }
            )
        }

        item {
            SettingSwitchCard(
                title = "Nghe tiếp sau từ đánh thức",
                subtitle = "Tiếp tục lắng nghe sau khi gọi tên trợ lý",
                checked = settings.continuousWakeWord,
                onCheckedChange = { v -> onUpdateSettings { it.copy(continuousWakeWord = v) } }
            )
        }

        item {
            LiquidGlassCard {
                Column {
                    Text(
                        text = "Âm lượng trợ lý: ${settings.assistantVolumePercent.roundToInt()}%",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(50f, 75f, 100f).forEach { vol ->
                            OutlinedButton(
                                onClick = { onUpdateSettings { it.copy(assistantVolumePercent = vol) } },
                                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderSoft)
                            ) {
                                Text(text = "${vol.toInt()}%", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassCard {
                Column {
                    Text(
                        text = "Tông màu Liquid Glass",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VioletShade.entries.forEach { shade ->
                            val selected = settings.violetShade == shade
                            Button(
                                onClick = { onUpdateSettings { it.copy(violetShade = shade) } },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f)
                                )
                            ) {
                                Text(text = shade.name, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    LiquidGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF7C3AED).copy(alpha = 0.85f),
                    uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                    uncheckedTrackColor = Color.White.copy(alpha = 0.25f)
                )
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WhiteLiquidGlassShoppingBrowser(
    target: BrowserTargetState,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF8FAFC)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = target.title.ifBlank { "Trình duyệt mua sắm" },
                        color = Color(0xFF0F172A),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = target.url,
                        color = Color(0xFF64748B),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Đóng",
                        tint = Color(0xFF0F172A)
                    )
                }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        webChromeClient = WebChromeClient()
                        loadUrl(target.url)
                    }
                },
                update = { webView ->
                    if (webView.url != target.url) {
                        webView.loadUrl(target.url)
                    }
                }
            )
        }
    }
}
