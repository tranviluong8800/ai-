package com.viluong.trolyai

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.viluong.trolyai.command.CommandExecutionResult
import com.viluong.trolyai.command.CommandProcessor
import com.viluong.trolyai.model.AppTab
import com.viluong.trolyai.model.AssistantSettingsState
import com.viluong.trolyai.model.BrowserTargetState
import com.viluong.trolyai.model.ChatTurn
import com.viluong.trolyai.model.ReadNotificationItem
import com.viluong.trolyai.model.VioletShade
import com.viluong.trolyai.service.AssistantForegroundService
import com.viluong.trolyai.service.AssistantQuickTileService
import com.viluong.trolyai.service.FloatingBubbleService
import com.viluong.trolyai.ui.AssistantTabScreen
import com.viluong.trolyai.ui.HistoryTabScreen
import com.viluong.trolyai.ui.NotificationsTabScreen
import com.viluong.trolyai.ui.SettingsTabScreen
import com.viluong.trolyai.ui.WhiteLiquidGlassShoppingBrowser
import com.viluong.trolyai.voice.SpeechAndTtsController

class MainActivity : ComponentActivity() {

    private var speechController: SpeechAndTtsController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as AssistantApplication
        val prefs = app.preferences
        applyLockScreenFlags(prefs.settings.value.lockScreenActivation)

        setContent {
            val context = LocalContext.current
            val settings by prefs.settings.collectAsState()
            val history by prefs.history.collectAsState()
            val notifications by prefs.notifications.collectAsState()

            var currentTab by remember { mutableStateOf(AppTab.ASSISTANT) }
            var isListening by remember { mutableStateOf(false) }
            var isSpeaking by remember { mutableStateOf(false) }
            var partialSpeech by remember { mutableStateOf("") }
            var latestReply by remember { mutableStateOf("Chào anh Lương! Em đã sẵn sàng.") }
            var shoppingBrowser by remember { mutableStateOf<BrowserTargetState?>(null) }

            val executeUserInput: (String) -> Unit = remember(settings) {
                { rawText ->
                    val cleaned = rawText.trim()
                    if (cleaned.isNotBlank() && settings.assistantEnabled) {
                        partialSpeech = ""
                        prefs.addHistoryTurn("Anh Lương", cleaned, "Giọng nói / Lệnh")

                        when (val res = CommandProcessor.processCommand(context, cleaned)) {
                            is CommandExecutionResult.SpokenReply -> {
                                latestReply = res.replyText
                                prefs.addHistoryTurn("Trợ lý", res.replyText, res.tag)
                                speechController?.speak(
                                    text = res.replyText,
                                    duckMusic = settings.autoDuckMusic,
                                    volumePercent = settings.assistantVolumePercent
                                ) {
                                    if (settings.continuousWakeWord && CommandProcessor.isPureWakeWord(cleaned)) {
                                        speechController?.startListening(force = true)
                                    }
                                }
                            }
                            is CommandExecutionResult.OpenBrowserShopping -> {
                                latestReply = res.replyText
                                prefs.addHistoryTurn("Trợ lý", res.replyText, "Mua sắm")
                                shoppingBrowser = res.target
                                speechController?.speak(
                                    text = res.replyText,
                                    duckMusic = settings.autoDuckMusic,
                                    volumePercent = settings.assistantVolumePercent
                                )
                            }
                            is CommandExecutionResult.ActionCompleted -> {
                                latestReply = res.replyText
                                prefs.addHistoryTurn("Trợ lý", res.replyText, res.tag)
                                speechController?.speak(
                                    text = res.replyText,
                                    duckMusic = settings.autoDuckMusic,
                                    volumePercent = settings.assistantVolumePercent
                                ) {
                                    res.externalIntent?.let { intent ->
                                        try {
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LaunchedEffect(Unit) {
                val ctrl = SpeechAndTtsController(
                    context = context,
                    onPartialResult = { partial -> partialSpeech = partial },
                    onFinalUtterance = { utterance -> executeUserInput(utterance) },
                    onListeningStateChanged = { listening -> isListening = listening },
                    onSpeakingStateChanged = { speaking -> isSpeaking = speaking },
                    onErrorMessage = { err -> latestReply = err }
                )
                speechController = ctrl
            }

            LaunchedEffect(settings.assistantEnabled, settings.runInBackgroundMedia, settings.lockScreenActivation) {
                applyLockScreenFlags(settings.lockScreenActivation)
                AssistantQuickTileService.requestSync(context)
                if (!settings.assistantEnabled) {
                    speechController?.stopListening()
                    AssistantForegroundService.stop(context)
                    FloatingBubbleService.hide(context)
                } else if (settings.runInBackgroundMedia) {
                    AssistantForegroundService.start(context)
                } else {
                    AssistantForegroundService.stop(context)
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { _ -> }

            val requestAllRuntimePermissions: () -> Unit = {
                val perms = buildList {
                    add(Manifest.permission.RECORD_AUDIO)
                    add(Manifest.permission.READ_CONTACTS)
                    add(Manifest.permission.CALL_PHONE)
                    add(Manifest.permission.SEND_SMS)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }.toTypedArray()
                permissionLauncher.launch(perms)
            }

            Box(modifier = Modifier.fillMaxSize()) {
                MainScaffold(
                    settings = settings,
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    partialSpeech = partialSpeech,
                    latestReply = latestReply,
                    history = history,
                    notifications = notifications,
                    onMicClick = {
                        if (!settings.assistantEnabled) {
                            latestReply = "Trợ Lý AI đang tắt. Hãy bật lại trong Cài đặt hoặc Quick Settings."
                        } else if (isListening) {
                            speechController?.stopListening()
                        } else {
                            requestAllRuntimePermissions()
                            speechController?.startListening(force = true)
                        }
                    },
                    onSendTextCommand = { cmd -> executeUserInput(cmd) },
                    onRequestPermissions = requestAllRuntimePermissions,
                    onUpdateSettings = { updater -> prefs.updateSettings(updater) },
                    onClearHistory = { prefs.clearHistory() },
                    onClearNotifications = { prefs.clearNotifications() },
                    onSpeakSample = { spoken ->
                        speechController?.speak(
                            text = spoken,
                            duckMusic = settings.autoDuckMusic,
                            volumePercent = settings.assistantVolumePercent
                        )
                    }
                )

                shoppingBrowser?.let { target ->
                    WhiteLiquidGlassShoppingBrowser(
                        target = target,
                        onDismiss = { shoppingBrowser = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("wake_from_bubble", false)) {
            speechController?.speak("Có tôi đây", onDone = {
                speechController?.startListening(force = true)
            })
        }
    }

    private fun applyLockScreenFlags(allowLockScreen: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(allowLockScreen)
            setTurnScreenOn(allowLockScreen)
        } else {
            @Suppress("DEPRECATION")
            if (allowLockScreen) {
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            } else {
                window.clearFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            }
        }
    }

    override fun onDestroy() {
        speechController?.shutdown()
        speechController = null
        super.onDestroy()
    }
}

@Composable
private fun MainScaffold(
    settings: AssistantSettingsState,
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    isListening: Boolean,
    isSpeaking: Boolean,
    partialSpeech: String,
    latestReply: String,
    history: List<ChatTurn>,
    notifications: List<ReadNotificationItem>,
    onMicClick: () -> Unit,
    onSendTextCommand: (String) -> Unit,
    onRequestPermissions: () -> Unit,
    onUpdateSettings: ((AssistantSettingsState) -> AssistantSettingsState) -> Unit,
    onClearHistory: () -> Unit,
    onClearNotifications: () -> Unit,
    onSpeakSample: (String) -> Unit
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            settings.violetShade.primaryColor,
            settings.violetShade.secondaryColor
        )
    )

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            BottomNavBar(
                currentTab = currentTab,
                onSelectTab = onSelectTab,
                shade = settings.violetShade
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.ASSISTANT -> AssistantTabScreen(
                    settings = settings,
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    partialSpeech = partialSpeech,
                    latestReply = latestReply,
                    onMicClick = onMicClick,
                    onSendTextCommand = onSendTextCommand,
                    onRequestPermissions = onRequestPermissions
                )
                AppTab.NOTIFICATIONS -> NotificationsTabScreen(
                    settings = settings,
                    notifications = notifications,
                    onFilterChange = { filter -> onUpdateSettings { it.copy(filterSettings = filter) } },
                    onSpeakSample = onSpeakSample,
                    onClearNotifications = onClearNotifications
                )
                AppTab.HISTORY -> HistoryTabScreen(
                    settings = settings,
                    history = history,
                    onClearHistory = onClearHistory
                )
                AppTab.SETTINGS -> SettingsTabScreen(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )
            }
        }
    }
}

@Composable
private fun BottomNavBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    shade: VioletShade
) {
    Surface(
        color = shade.primaryColor.copy(alpha = 0.92f),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabItem(
                label = "Trợ lý AI",
                icon = Icons.Rounded.Mic,
                selected = currentTab == AppTab.ASSISTANT,
                onClick = { onSelectTab(AppTab.ASSISTANT) }
            )
            BottomTabItem(
                label = "Thông báo",
                icon = Icons.Rounded.Notifications,
                selected = currentTab == AppTab.NOTIFICATIONS,
                onClick = { onSelectTab(AppTab.NOTIFICATIONS) }
            )
            BottomTabItem(
                label = "Lịch sử",
                icon = Icons.Rounded.History,
                selected = currentTab == AppTab.HISTORY,
                onClick = { onSelectTab(AppTab.HISTORY) }
            )
            BottomTabItem(
                label = "Cài đặt",
                icon = Icons.Rounded.Settings,
                selected = currentTab == AppTab.SETTINGS,
                onClick = { onSelectTab(AppTab.SETTINGS) }
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White.copy(alpha = 0.24f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
