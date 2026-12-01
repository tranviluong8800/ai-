package com.viluong.trolyai.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.viluong.trolyai.InstalledAppItem
import com.viluong.trolyai.voice.VoiceOption
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class AssistantHistoryEntry(
    val time: String,
    val prompt: String,
    val reply: String
)

data class VioletThemePalette(
    val id: String,
    val title: String,
    val hexRange: String,
    val topColor: Color,
    val bottomColor: Color,
    val cardColor: Color
)

@Composable
fun MainAssistantApp(
    availableVoices: List<VoiceOption>,
    installedApps: List<InstalledAppItem> = emptyList(),
    isListening: Boolean,
    spokenResult: String,
    assistantReply: String = "",
    onConsumedSpokenResult: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSelectVoice: (String) -> Unit,
    onChangeTone: (Float, Float) -> Unit,
    onSpeakText: (String) -> Unit,
    onToggleService: (Boolean) -> Unit,
    onSaveWakeConfig: (String, String) -> Unit = { _, _ -> },
    onVolumeChanged: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("viluong_assistant_prefs", Context.MODE_PRIVATE) }

    val palettes = remember {
        listOf(
            VioletThemePalette(
                id = "vivid",
                title = "Tím Lam Rực Rỡ",
                hexRange = "#6D28D9 -> #2563EB",
                topColor = Color(0xFF6D28D9),
                bottomColor = Color(0xFF2563EB),
                cardColor = Color(0xFF8C6CE6).copy(alpha = 0.62f)
            ),
            VioletThemePalette(
                id = "sunset",
                title = "Tím Đậm Hoàng Hôn",
                hexRange = "#4C1D95 -> #1D4ED8",
                topColor = Color(0xFF4C1D95),
                bottomColor = Color(0xFF1D4ED8),
                cardColor = Color(0xFF6D53C8).copy(alpha = 0.65f)
            ),
            VioletThemePalette(
                id = "night",
                title = "Nền Tím Đêm Sâu",
                hexRange = "#2E1065 -> #1E3A8A",
                topColor = Color(0xFF2E1065),
                bottomColor = Color(0xFF1E3A8A),
                cardColor = Color(0xFF4B379E).copy(alpha = 0.68f)
            )
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var serviceEnabled by remember { mutableStateOf(prefs.getBoolean("service_enabled", true)) }
    var lockScreenWakeEnabled by remember { mutableStateOf(prefs.getBoolean("lock_screen_wake_enabled", true)) }
    var assistantName by remember {
        mutableStateOf(prefs.getString("assistant_name", "Trợ lý")?.ifBlank { "Trợ lý" } ?: "Trợ lý")
    }
    var wakePhrase by remember {
        mutableStateOf(prefs.getString("wake_phrase", "hey trợ lý")?.ifBlank { "hey trợ lý" } ?: "hey trợ lý")
    }
    var wakeSaveMessage by remember { mutableStateOf("") }

    var selectedThemeId by remember { mutableStateOf(prefs.getString("theme_id", "vivid") ?: "vivid") }
    var glass3dEnabled by remember { mutableStateOf(prefs.getBoolean("glass_3d_enabled", true)) }
    var waveAnimEnabled by remember { mutableStateOf(prefs.getBoolean("wave_anim_enabled", true)) }
    var assistantVolume by remember {
        mutableIntStateOf(prefs.getInt("assistant_volume_percent", 70).coerceIn(0, 100))
    }
    var autoDuckMusic by remember { mutableStateOf(prefs.getBoolean("auto_duck_music", true)) }
    var speechRate by remember { mutableFloatStateOf(prefs.getFloat("speech_rate", 1.0f).coerceIn(0.6f, 1.6f)) }
    var speechPitch by remember { mutableFloatStateOf(prefs.getFloat("speech_pitch", 1.0f).coerceIn(0.6f, 1.6f)) }
    var selectedVoiceId by remember { mutableStateOf(prefs.getString("selected_voice_id", "") ?: "") }

    var inputQuery by remember { mutableStateOf("") }
    var lastReply by remember {
        mutableStateOf(
            assistantReply.ifBlank {
                "Trong 2 tiếng nữa, lúc 12 giờ sẽ có mưa, bạn ra đường nhớ mang theo áo mưa hoặc hạn chế đi ra đường nhé."
            }
        )
    }

    val selectedAppPackages = remember {
        mutableStateListOf<String>().apply {
            addAll(readSavedNotifyPackages(prefs))
        }
    }
    val historyItems = remember {
        mutableStateListOf<AssistantHistoryEntry>()
    }

    LaunchedEffect(assistantReply) {
        if (assistantReply.isNotBlank()) {
            lastReply = assistantReply
        }
    }

    LaunchedEffect(spokenResult) {
        if (spokenResult.isNotBlank()) {
            inputQuery = spokenResult
            val timeStr = SimpleDateFormat("HH:mm", Locale("vi", "VN")).format(Date())
            if (historyItems.firstOrNull()?.prompt != spokenResult) {
                historyItems.add(0, AssistantHistoryEntry(timeStr, spokenResult, lastReply))
            }
            onConsumedSpokenResult()
        }
    }

    val activePalette = palettes.firstOrNull { it.id == selectedThemeId } ?: palettes.first()
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(activePalette.topColor, activePalette.bottomColor)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (selectedTab) {
                    0 -> AssistantHomeTab(
                        cardColor = activePalette.cardColor,
                        glass3dEnabled = glass3dEnabled,
                        waveAnimEnabled = waveAnimEnabled,
                        assistantName = assistantName,
                        wakePhrase = wakePhrase,
                        serviceEnabled = serviceEnabled,
                        lockScreenWakeEnabled = lockScreenWakeEnabled,
                        isListening = isListening,
                        inputQuery = inputQuery,
                        lastReply = lastReply,
                        onInputChange = { inputQuery = it },
                        onToggleService = { next ->
                            serviceEnabled = next
                            lockScreenWakeEnabled = next
                            prefs.edit()
                                .putBoolean("service_enabled", next)
                                .putBoolean("wake_word_enabled", next)
                                .putBoolean("lock_screen_wake_enabled", next)
                                .apply()
                            onToggleService(next)
                        },
                        onMicClick = {
                            if (isListening) onStopListening() else onStartListening()
                        },
                        onAskClick = {
                            val q = inputQuery.trim()
                            if (q.isNotEmpty()) {
                                val timeStr = SimpleDateFormat("HH:mm", Locale("vi", "VN")).format(Date())
                                historyItems.add(0, AssistantHistoryEntry(timeStr, q, lastReply))
                                onSpeakText(q)
                            }
                        },
                        onQuickWeather = {
                            val q = "Thời tiết 2 tiếng tới thế nào?"
                            inputQuery = q
                            onSpeakText(q)
                        },
                        onQuickNotifications = {
                            val q = "Đọc thông báo quan trọng"
                            inputQuery = q
                            onSpeakText(q)
                        },
                        onReplayReply = {
                            if (lastReply.isNotBlank()) {
                                onSpeakText(lastReply)
                            }
                        }
                    )

                    1 -> NotificationReaderTab(
                        cardColor = activePalette.cardColor,
                        installedApps = installedApps,
                        selectedPackages = selectedAppPackages,
                        onSaveSelectedApps = { updatedList ->
                            selectedAppPackages.clear()
                            selectedAppPackages.addAll(updatedList)
                            persistNotifyPackages(prefs, updatedList)
                        },
                        onOpenNotificationAccess = {
                            try {
                                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        }
                    )

                    2 -> HistoryTab(
                        cardColor = activePalette.cardColor,
                        items = historyItems,
                        onSpeakItem = { onSpeakText(it.reply) }
                    )

                    else -> SettingsTab(
                        cardColor = activePalette.cardColor,
                        palettes = palettes,
                        selectedThemeId = selectedThemeId,
                        availableVoices = availableVoices,
                        selectedVoiceId = selectedVoiceId,
                        speechRate = speechRate,
                        speechPitch = speechPitch,
                        glass3dEnabled = glass3dEnabled,
                        waveAnimEnabled = waveAnimEnabled,
                        assistantVolume = assistantVolume,
                        autoDuckMusic = autoDuckMusic,
                        assistantName = assistantName,
                        wakePhrase = wakePhrase,
                        wakeSaveMessage = wakeSaveMessage,
                        onSelectTheme = { id ->
                            selectedThemeId = id
                            prefs.edit().putString("theme_id", id).apply()
                        },
                        onSelectVoice = { vId ->
                            selectedVoiceId = vId
                            prefs.edit().putString("selected_voice_id", vId).apply()
                            onSelectVoice(vId)
                        },
                        onChangeRate = { r ->
                            speechRate = r
                            prefs.edit().putFloat("speech_rate", r).apply()
                            onChangeTone(speechRate, speechPitch)
                        },
                        onChangePitch = { p ->
                            speechPitch = p
                            prefs.edit().putFloat("speech_pitch", p).apply()
                            onChangeTone(speechRate, speechPitch)
                        },
                        onPreviewVoice = {
                            onSpeakText("Xin chào, đây là giọng đọc của $assistantName.")
                        },
                        onToggleGlass3d = { enabled ->
                            glass3dEnabled = enabled
                            prefs.edit().putBoolean("glass_3d_enabled", enabled).apply()
                        },
                        onToggleWaveAnim = { enabled ->
                            waveAnimEnabled = enabled
                            prefs.edit().putBoolean("wave_anim_enabled", enabled).apply()
                        },
                        onVolumeChange = { newVol ->
                            val clamped = newVol.coerceIn(0, 100)
                            assistantVolume = clamped
                            prefs.edit()
                                .putInt("assistant_volume_percent", clamped)
                                .putInt("assistant_volume", clamped)
                                .putFloat("assistant_volume_float", clamped / 100f)
                                .apply()
                            onVolumeChanged(clamped)
                        },
                        onToggleDuckMusic = { enabled ->
                            autoDuckMusic = enabled
                            prefs.edit().putBoolean("auto_duck_music", enabled).apply()
                        },
                        onAssistantNameChange = { assistantName = it },
                        onWakePhraseChange = { wakePhrase = it },
                        onSaveWakeAndName = { newName, newPhrase ->
                            val cleanName = newName.trim().ifBlank { "Trợ lý" }
                            val cleanPhrase = newPhrase.trim().ifBlank { "hey trợ lý" }
                            assistantName = cleanName
                            wakePhrase = cleanPhrase
                            prefs.edit()
                                .putString("assistant_name", cleanName)
                                .putString("wake_phrase", cleanPhrase)
                                .putBoolean("service_enabled", true)
                                .putBoolean("wake_word_enabled", true)
                                .apply()
                            serviceEnabled = true
                            lockScreenWakeEnabled = true
                            wakeSaveMessage = "Đã lưu từ đánh thức \"$cleanPhrase\""
                            onSaveWakeConfig(cleanName, cleanPhrase)
                        }
                    )
                }
            }

            BottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        }
    }
}

private fun readSavedNotifyPackages(prefs: android.content.SharedPreferences): List<String> {
    val setVal = prefs.getStringSet("selected_notify_apps", null)
    if (setVal != null && setVal.isNotEmpty()) {
        return setVal.toList()
    }
    val csvVal = prefs.getString("selected_notify_apps_csv", "").orEmpty()
    if (csvVal.isNotBlank()) {
        return csvVal.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    return emptyList()
}

private fun persistNotifyPackages(prefs: android.content.SharedPreferences, packages: List<String>) {
    val cleanList = packages.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    prefs.edit()
        .putStringSet("selected_notify_apps", cleanList.toSet())
        .putString("selected_notify_apps_csv", cleanList.joinToString(","))
        .apply()
}

@Suppress("DEPRECATION")
private fun scanAllDeviceApps(context: Context): List<InstalledAppItem> {
    return try {
        val pm = context.packageManager
        val map = linkedMapOf<String, InstalledAppItem>()

        val launcherIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val launcherList = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        for (info in launcherList) {
            val pkg = info.activityInfo?.packageName.orEmpty()
            if (pkg.isBlank()) continue
            val appInfo = info.activityInfo.applicationInfo
            val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
            val isSys = if (appInfo != null) {
                (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            } else {
                false
            }
            map[pkg] = InstalledAppItem(
                packageName = pkg,
                label = label,
                isSystemApp = isSys,
                icon = null
            )
        }

        val allInstalled = pm.getInstalledApplications(PackageManager.MATCH_ALL)
        for (app in allInstalled) {
            val pkg = app.packageName.orEmpty()
            if (pkg.isBlank() || map.containsKey(pkg)) continue
            val label = app.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
            val isSys = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            map[pkg] = InstalledAppItem(
                packageName = pkg,
                label = label,
                isSystemApp = isSys,
                icon = null
            )
        }

        map.values.sortedWith(
            compareBy<InstalledAppItem> { it.isSystemApp }
                .thenBy { it.label.lowercase(Locale.getDefault()) }
        )
    } catch (_: Exception) {
        emptyList()
    }
}

private fun normalizeSearchText(text: String): String {
    val nfd = Normalizer.normalize(text.lowercase(Locale.getDefault()), Normalizer.Form.NFD)
    return nfd.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        .replace("đ", "d")
        .replace("\\s+".toRegex(), " ")
        .trim()
}

@Composable
private fun AssistantHomeTab(
    cardColor: Color,
    glass3dEnabled: Boolean,
    waveAnimEnabled: Boolean,
    assistantName: String,
    wakePhrase: String,
    serviceEnabled: Boolean,
    lockScreenWakeEnabled: Boolean,
    isListening: Boolean,
    inputQuery: String,
    lastReply: String,
    onInputChange: (String) -> Unit,
    onToggleService: (Boolean) -> Unit,
    onMicClick: () -> Unit,
    onAskClick: () -> Unit,
    onQuickWeather: () -> Unit,
    onQuickNotifications: () -> Unit,
    onReplayReply: () -> Unit
) {
    val scrollState = rememberScrollState()
    val glassBorder = if (glass3dEnabled) {
        BorderStroke(1.2.dp, Color.White.copy(alpha = 0.36f))
    } else {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = cardColor,
            border = glassBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = assistantName,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val statusDesc = if (serviceEnabled) {
                        val lockText = if (lockScreenWakeEnabled) {
                            "Đánh thức trợ lý trên màn hình khóa đang hoạt động"
                        } else {
                            "Đang hoạt động"
                        }
                        "Đánh thức: \"$wakePhrase\" • $lockText"
                    } else {
                        "Đánh thức: \"$wakePhrase\" • Đang tắt"
                    }
                    Text(
                        text = statusDesc,
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    modifier = Modifier.clickable { onToggleService(!serviceEnabled) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (serviceEnabled) Color.White else Color.White.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = if (serviceEnabled) "Tắt" else "• BẬT",
                        color = if (serviceEnabled) Color(0xFF4C1D95) else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp),
            contentAlignment = Alignment.Center
        ) {
            MicOrbWith3dMusicNotes(
                isListening = isListening,
                waveAnimEnabled = waveAnimEnabled,
                glass3dEnabled = glass3dEnabled,
                onClick = onMicClick
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onQuickWeather),
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                border = glassBorder
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Thời tiết 2 tiếng tới thế nào?",
                        color = Color.White,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onQuickNotifications),
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                border = glassBorder
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Đọc thông báo quan trọng",
                        color = Color.White,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = inputQuery,
                onValueChange = onInputChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = {
                    Text(
                        text = if (isListening) "Đang nghe lệnh..." else "Nói hoặc nhập câu hỏi...",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 14.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color.White,
                    focusedContainerColor = cardColor,
                    unfocusedContainerColor = cardColor,
                    focusedBorderColor = Color.White.copy(alpha = 0.55f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.28f)
                ),
                shape = RoundedCornerShape(16.dp)
            )

            Surface(
                modifier = Modifier
                    .height(54.dp)
                    .clickable(onClick = onAskClick),
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                border = glassBorder
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Hỏi",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            border = glassBorder
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Phản hồi gần nhất",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Nghe lại",
                        color = Color(0xFFBAE6FD),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onReplayReply)
                    )
                }

                Text(
                    text = lastReply,
                    color = Color.White,
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                )
            }
        }
    }
}

@Composable
private fun MicOrbWith3dMusicNotes(
    isListening: Boolean,
    waveAnimEnabled: Boolean,
    glass3dEnabled: Boolean,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "mic_anim")

    val orbitProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "note_orbit"
    )

    val pulseScale by infinite.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val noteConfigs = remember {
        listOf(
            Triple(0.00f, Color(0xFF67E8F9), 22.dp),
            Triple(0.20f, Color(0xFFF472B6), 24.dp),
            Triple(0.40f, Color(0xFFFDE047), 20.dp),
            Triple(0.60f, Color(0xFFC4B5FD), 23.dp),
            Triple(0.80f, Color(0xFF6EE7B7), 21.dp)
        )
    }

    Box(
        modifier = Modifier.size(230.dp),
        contentAlignment = Alignment.Center
    ) {
        if (waveAnimEnabled) {
            Canvas(modifier = Modifier.size(205.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.41f
                val activeBoost = if (isListening) 1.0f else 0.45f
                val phase = orbitProgress * 2f * PI.toFloat()

                val ring1 = Path()
                val ring2 = Path()
                val steps = 72
                for (i in 0..steps) {
                    val theta = (i.toFloat() / steps.toFloat()) * 2f * PI.toFloat()
                    val wave1 = sin(theta * 3f + phase) * 7f * activeBoost
                    val wave2 = cos(theta * 4f - phase * 1.2f) * 6f * activeBoost
                    val r1 = baseRadius + wave1
                    val r2 = baseRadius + 8f + wave2
                    val p1 = Offset(center.x + r1 * cos(theta), center.y + r1 * sin(theta))
                    val p2 = Offset(center.x + r2 * cos(theta), center.y + r2 * sin(theta))
                    if (i == 0) {
                        ring1.moveTo(p1.x, p1.y)
                        ring2.moveTo(p2.x, p2.y)
                    } else {
                        ring1.lineTo(p1.x, p1.y)
                        ring2.lineTo(p2.x, p2.y)
                    }
                }
                ring1.close()
                ring2.close()

                drawPath(
                    path = ring1,
                    color = Color(0xFF38BDF8).copy(alpha = if (isListening) 0.85f else 0.45f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = ring2,
                    color = Color(0xFFF472B6).copy(alpha = if (isListening) 0.85f else 0.45f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        if (isListening) {
            val radiusPx = 92f
            noteConfigs.forEach { (offsetPhase, tint, noteSize) ->
                val angle = (orbitProgress + offsetPhase) * 2f * PI.toFloat()
                val dx = radiusPx * cos(angle)
                val dy = radiusPx * sin(angle) * 0.82f
                val depthFactor = (sin(angle) + 1f) * 0.5f
                val scale3d = 0.82f + depthFactor * 0.36f
                val alpha3d = 0.62f + depthFactor * 0.38f
                val tiltX = cos(angle) * 18f
                val tiltY = sin(angle) * 14f

                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = dx
                            translationY = dy
                            scaleX = scale3d
                            scaleY = scale3d
                            alpha = alpha3d
                            rotationX = tiltX
                            rotationY = tiltY
                        }
                        .size(noteSize + 6.dp)
                        .shadow(elevation = if (glass3dEnabled) 10.dp else 4.dp, shape = CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.38f),
                                    tint.copy(alpha = 0.45f)
                                )
                            ),
                            shape = CircleShape
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(noteSize - 4.dp)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .size(144.dp)
                .scale(if (isListening) pulseScale else 1f)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.22f),
            border = BorderStroke(
                width = if (glass3dEnabled) 1.5.dp else 1.dp,
                color = Color.White.copy(alpha = if (isListening) 0.72f else 0.42f)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isListening) 0.36f else 0.22f),
                                Color(0xFF7C3AED).copy(alpha = 0.25f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Micro Trợ lý AI",
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

@Composable
private fun NotificationReaderTab(
    cardColor: Color,
    installedApps: List<InstalledAppItem>,
    selectedPackages: List<String>,
    onSaveSelectedApps: (List<String>) -> Unit,
    onOpenNotificationAccess: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("viluong_assistant_prefs", Context.MODE_PRIVATE) }

    val allApps = remember(installedApps) {
        if (installedApps.size >= 2) installedApps else scanAllDeviceApps(context)
    }

    var showAppPickerDialog by remember { mutableStateOf(false) }
    var weatherAlertEnabled by remember { mutableStateOf(prefs.getBoolean("weather_alert_2h", true)) }
    val selectedHours = remember {
        mutableStateListOf<Int>().apply {
            val savedHours = prefs.getStringSet("notify_read_hours", null)
            if (savedHours != null) {
                addAll(savedHours.mapNotNull { it.toIntOrNull() }.sorted())
            } else {
                addAll(listOf(7, 12, 18))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cảnh báo thời tiết trước 2 tiếng",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Ví dụ 10 giờ báo trước 12 giờ sắp có mưa hoặc bão để bạn ra đường chuẩn bị.",
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = weatherAlertEnabled,
                    onCheckedChange = { enabled ->
                        weatherAlertEnabled = enabled
                        prefs.edit().putBoolean("weather_alert_2h", enabled).apply()
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF4C1D95),
                        checkedTrackColor = Color.White
                    )
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "App được phép đọc thông báo",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Đã chọn ${selectedPackages.size} ứng dụng (${allApps.size} app trên máy)",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp
                        )
                    }
                    Button(
                        onClick = { showAppPickerDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                    ) {
                        Text(
                            text = "Chọn app (${selectedPackages.size})",
                            color = Color(0xFF4C1D95),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenNotificationAccess,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Cấp quyền truy cập thông báo hệ thống",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Chọn giờ đọc (06 giờ – 23 giờ)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Ô sáng là giờ đang bật đọc tự động. Chạm từng giờ hoặc bỏ tích để tắt.",
                    color = Color.White.copy(alpha = 0.84f),
                    fontSize = 13.sp
                )

                val hours = (6..23).toList()
                hours.chunked(3).forEach { rowHours ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowHours.forEach { hour ->
                            val isOn = selectedHours.contains(hour)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (isOn) selectedHours.remove(hour)
                                        else {
                                            selectedHours.add(hour)
                                            selectedHours.sort()
                                        }
                                        prefs.edit()
                                            .putStringSet("notify_read_hours", selectedHours.map { it.toString() }.toSet())
                                            .apply()
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isOn) Color.White else Color.White.copy(alpha = 0.14f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%02dh", hour),
                                        color = if (isOn) Color(0xFF4C1D95) else Color.White.copy(alpha = 0.78f),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAppPickerDialog) {
        SelectAppsDialog(
            allApps = allApps,
            initialSelectedPackages = selectedPackages,
            onDismiss = { showAppPickerDialog = false },
            onConfirm = { picked ->
                onSaveSelectedApps(picked)
                showAppPickerDialog = false
            }
        )
    }
}

@Composable
private fun SelectAppsDialog(
    allApps: List<InstalledAppItem>,
    initialSelectedPackages: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val context = LocalContext.current
    val resolvedApps = remember(allApps) {
        if (allApps.size >= 2) allApps else scanAllDeviceApps(context)
    }

    var searchText by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(true) }
    val draftSelected = remember(initialSelectedPackages) {
        mutableStateListOf<String>().apply {
            addAll(initialSelectedPackages.distinct())
        }
    }

    val filteredApps = remember(resolvedApps, searchText, showSystemApps) {
        val q = normalizeSearchText(searchText)
        resolvedApps.filter { app ->
            val matchesSystem = showSystemApps || !app.isSystemApp
            val matchesQuery = if (q.isBlank()) {
                true
            } else {
                normalizeSearchText(app.label).contains(q) ||
                    normalizeSearchText(app.packageName).contains(q)
            }
            matchesSystem && matchesQuery
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF3E2D8C),
            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chọn app (${draftSelected.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp
                        )
                        Text(
                            text = "Hiển thị ${filteredApps.size} / ${resolvedApps.size} ứng dụng",
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 12.sp
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                        ) {
                            Text("Hủy", color = Color.White)
                        }
                        Button(
                            onClick = { onConfirm(draftSelected.toList()) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                        ) {
                            Text(
                                text = "Xong",
                                color = Color(0xFF4C1D95),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    },
                    placeholder = {
                        Text(
                            text = "Tìm ứng dụng đã cài hoặc hệ thống...",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 14.sp
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White,
                        focusedContainerColor = Color.White.copy(alpha = 0.12f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.10f),
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { showSystemApps = !showSystemApps }
                    ) {
                        Checkbox(
                            checked = showSystemApps,
                            onCheckedChange = { showSystemApps = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Color.White,
                                checkmarkColor = Color(0xFF4C1D95),
                                uncheckedColor = Color.White.copy(alpha = 0.75f)
                            )
                        )
                        Text(
                            text = "Gồm app hệ thống",
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    }

                    if (draftSelected.isNotEmpty()) {
                        Text(
                            text = "Bỏ chọn tất cả",
                            color = Color(0xFF93C5FD),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { draftSelected.clear() }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isChecked = draftSelected.contains(app.packageName)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isChecked) draftSelected.remove(app.packageName)
                                    else draftSelected.add(app.packageName)
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isChecked) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.dp,
                                if (isChecked) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val bmp = app.icon
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (app.isSystemApp) {
                                            "Ứng dụng hệ thống • ${app.packageName}"
                                        } else {
                                            "Ứng dụng đã cài đặt • ${app.packageName}"
                                        },
                                        color = Color.White.copy(alpha = 0.74f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            if (!draftSelected.contains(app.packageName)) {
                                                draftSelected.add(app.packageName)
                                            }
                                        } else {
                                            draftSelected.remove(app.packageName)
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = Color.White,
                                        checkmarkColor = Color(0xFF4C1D95),
                                        uncheckedColor = Color.White.copy(alpha = 0.78f)
                                    )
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
private fun HistoryTab(
    cardColor: Color,
    items: List<AssistantHistoryEntry>,
    onSpeakItem: (AssistantHistoryEntry) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Lịch sử tương tác",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        if (items.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cardColor,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Text(
                    text = "Chưa có lịch sử lệnh hoặc câu hỏi nào.",
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(16.dp),
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items) { entry ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSpeakItem(entry) },
                        shape = RoundedCornerShape(18.dp),
                        color = cardColor,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${entry.time} • ${entry.prompt}",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = entry.reply,
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    cardColor: Color,
    palettes: List<VioletThemePalette>,
    selectedThemeId: String,
    availableVoices: List<VoiceOption>,
    selectedVoiceId: String,
    speechRate: Float,
    speechPitch: Float,
    glass3dEnabled: Boolean,
    waveAnimEnabled: Boolean,
    assistantVolume: Int,
    autoDuckMusic: Boolean,
    assistantName: String,
    wakePhrase: String,
    wakeSaveMessage: String,
    onSelectTheme: (String) -> Unit,
    onSelectVoice: (String) -> Unit,
    onChangeRate: (Float) -> Unit,
    onChangePitch: (Float) -> Unit,
    onPreviewVoice: () -> Unit,
    onToggleGlass3d: (Boolean) -> Unit,
    onToggleWaveAnim: (Boolean) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleDuckMusic: (Boolean) -> Unit,
    onAssistantNameChange: (String) -> Unit,
    onWakePhraseChange: (String) -> Unit,
    onSaveWakeAndName: (String, String) -> Unit
) {
    val scroll = rememberScrollState()
    val border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            border = border
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Định danh & Từ đánh thức",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Text(
                    text = "Đặt tên riêng cho Trợ lý",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp
                )
                OutlinedTextField(
                    value = assistantName,
                    onValueChange = onAssistantNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
                Text(
                    text = "Từ đánh thức tự động",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp
                )
                OutlinedTextField(
                    value = wakePhrase,
                    onValueChange = onWakePhraseChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text("hey trợ lý", color = Color.White.copy(alpha = 0.65f))
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = wakeSaveMessage.ifBlank {
                            "Hệ thống nhận diện cả 2 cụm từ: \"Hey trợ lý\" và \"Này Trợ lý\" không cần bấm nút."
                        },
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { onSaveWakeAndName(assistantName, wakePhrase) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                    ) {
                        Text(
                            text = "Lưu lại",
                            color = Color(0xFF4C1D95),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            border = border
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Giọng đọc & Tông giọng",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                availableVoices.forEach { option ->
                    val isSelected = option.id == selectedVoiceId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectVoice(option.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = if (isSelected) 0.7f else 0.18f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option.displayName,
                                color = Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                            }
                        }
                    }
                }

                Text(
                    text = "Tốc độ đọc: ${String.format(Locale.US, "%.1fx", speechRate)}",
                    color = Color.White,
                    fontSize = 13.sp
                )
                Slider(
                    value = speechRate,
                    onValueChange = onChangeRate,
                    valueRange = 0.6f..1.6f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    )
                )

                Text(
                    text = "Cao độ giọng: ${String.format(Locale.US, "%.1fx", speechPitch)}",
                    color = Color.White,
                    fontSize = 13.sp
                )
                Slider(
                    value = speechPitch,
                    onValueChange = onChangePitch,
                    valueRange = 0.6f..1.6f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    )
                )

                Button(
                    onClick = onPreviewVoice,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                ) {
                    Text(
                        text = "Nghe thử giọng đang chọn",
                        color = Color(0xFF4C1D95),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            border = border
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Độ đậm nhạt Tím Lam",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                palettes.forEach { p ->
                    val active = p.id == selectedThemeId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTheme(p.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) Color.White else Color.White.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(p.topColor)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = p.title,
                                    color = if (active) Color(0xFF1E1B4B) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = p.hexRange,
                                    color = if (active) Color(0xFF312E81) else Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            border = border
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Hiệu ứng thị giác 3D",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hiệu ứng kính 3D trong suốt nổi khối",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Bật lớp kính mờ khúc xạ ánh sáng và viền nổi khối trên toàn bộ icon và thẻ giao diện.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = glass3dEnabled,
                        onCheckedChange = onToggleGlass3d,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF4C1D95),
                            checkedTrackColor = Color.White
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hoạt ảnh dải sóng nhạc & Mic nhảy theo giọng nói",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Hiển thị dải sóng âm thanh gợn sóng và hiệu ứng vòng lan tỏa khi trợ lý nghe hoặc nói.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = waveAnimEnabled,
                        onCheckedChange = onToggleWaveAnim,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF4C1D95),
                            checkedTrackColor = Color.White
                        )
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            border = border
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Âm lượng riêng của Trợ lý AI: $assistantVolume%",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Slider(
                    value = assistantVolume.toFloat(),
                    onValueChange = { onVolumeChange(it.toInt()) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tự động giảm nhạc khi trợ lý nói",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoDuckMusic,
                        onCheckedChange = onToggleDuckMusic,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF4C1D95),
                            checkedTrackColor = Color.White
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val tabs = listOf(
        Triple("Trợ lý AI", Icons.Rounded.Mic, Icons.Outlined.Mic),
        Triple("Đọc thông báo", Icons.Outlined.NotificationsNone, Icons.Outlined.NotificationsNone),
        Triple("Lịch sử", Icons.Outlined.History, Icons.Outlined.History),
        Triple("Cài đặt", Icons.Outlined.Settings, Icons.Outlined.Settings)
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF3E3670).copy(alpha = 0.92f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, item ->
                val active = idx == selectedTab
                val icon: ImageVector = if (active) item.second else item.third
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (active) Color.White.copy(alpha = 0.20f) else Color.Transparent)
                        .clickable { onSelectTab(idx) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = item.first,
                        tint = if (active) Color.White else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = item.first,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
