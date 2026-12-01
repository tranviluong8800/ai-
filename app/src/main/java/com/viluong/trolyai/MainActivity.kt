package com.viluong.trolyai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.viluong.trolyai.command.CommandExecutionResult
import com.viluong.trolyai.command.CommandProcessor
import com.viluong.trolyai.model.AppTab
import com.viluong.trolyai.model.AssistantSettingsState
import com.viluong.trolyai.model.BrowserTargetState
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var speechRecognizer: SpeechRecognizer? = null
    private var ttsController: SpeechAndTtsController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as? AssistantApplication ?: run {
            finish()
            return
        }

        val safeSettingsFlow = try {
            app.preferences.settings
        } catch (_: Throwable) {
            MutableStateFlow(AssistantSettingsState())
        }
        val safeNotificationsFlow = try {
            app.preferences.notifications
        } catch (_: Throwable) {
            MutableStateFlow(emptyList())
        }
        val safeHistoryFlow = try {
            app.preferences.history
        } catch (_: Throwable) {
            MutableStateFlow(emptyList())
        }

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val settings by safeSettingsFlow.collectAsState()
            val notifications by safeNotificationsFlow.collectAsState()
            val history by safeHistoryFlow.collectAsState()

            var currentTab by remember { mutableStateOf(AppTab.ASSISTANT) }
            var isListening by remember { mutableStateOf(false) }
            var isSpeaking by remember { mutableStateOf(false) }
            var partialSpeech by remember { mutableStateOf("") }
            var latestReply by remember {
                mutableStateOf("Xin chào anh Trần Vĩ Lương, Trợ Lý AI đã sẵn sàng.")
            }
            var browserTarget by remember { mutableStateOf<BrowserTargetState?>(null) }

            val controller = remember {
                try {
                    SpeechAndTtsController(
                        context = context,
                        onPartialResult = { partial ->
                            partialSpeech = partial
                        },
                        onFinalUtterance = { finalText ->
                            partialSpeech = ""
                            if (finalText.isNotBlank()) {
                                sendCommand(
                                    rawText = finalText,
                                    app = app,
                                    context = context,
                                    scope = scope,
                                    settings = settings,
                                    onLatestReply = { latestReply = it },
                                    onOpenBrowser = { browserTarget = it },
                                    onSetSpeaking = { isSpeaking = it },
                                    controllerRef = { ttsController }
                                )
                            }
                        },
                        onListeningStateChanged = { listening ->
                            isListening = listening
                        },
                        onSpeakingStateChanged = { speaking ->
                            isSpeaking = speaking
                        },
                        onErrorMessage = { err ->
                            isListening = false
                            if (err.isNotBlank()) {
                                latestReply = err
                            }
                        }
                    ).also { ttsController = it }
                } catch (e: Exception) {
                    latestReply = "Chưa bật được giọng nói: ${e.message ?: "lỗi khởi tạo"}"
                    null
                }
            }

            fun startVoiceRecognition() {
                val hasAudio = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasAudio) {
                    latestReply = "Vui lòng cấp quyền Micro để nhận giọng nói."
                    return
                }
                if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                    latestReply = "Thiết bị chưa hỗ trợ nhận diện giọng nói."
                    return
                }

                try {
                    speechRecognizer?.destroy()
                    val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                    speechRecognizer = recognizer

                    recognizer.setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            isListening = true
                            partialSpeech = ""
                        }

                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            isListening = false
                        }

                        override fun onError(error: Int) {
                            isListening = false
                            partialSpeech = ""
                        }

                        override fun onResults(results: Bundle?) {
                            isListening = false
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val spoken = matches?.firstOrNull().orEmpty()
                            if (spoken.isNotBlank()) {
                                sendCommand(
                                    rawText = spoken,
                                    app = app,
                                    context = context,
                                    scope = scope,
                                    settings = settings,
                                    onLatestReply = { latestReply = it },
                                    onOpenBrowser = { browserTarget = it },
                                    onSetSpeaking = { isSpeaking = it },
                                    controllerRef = { controller }
                                )
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            partialSpeech = matches?.firstOrNull().orEmpty()
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })

                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("vi", "VN"))
                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    }
                    recognizer.startListening(intent)
                } catch (e: Exception) {
                    isListening = false
                    latestReply = "Không mở được micro: ${e.message ?: "lỗi thiết bị"}"
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { _ -> }

            fun requestNeededPermissions() {
                val perms = mutableListOf(
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.CALL_PHONE
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                try {
                    permissionLauncher.launch(perms.toTypedArray())
                } catch (_: Exception) {
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                    try {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    } catch (_: Exception) {
                    }
                }
            }

            DisposableEffect(settings.runInBackgroundMedia, settings.lockScreenActivation) {
                try {
                    if (settings.runInBackgroundMedia) {
                        AssistantForegroundService.start(context)
                    }
                    if (settings.lockScreenActivation && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.canDrawOverlays(context)) {
                        FloatingBubbleService.show(context)
                    }
                    AssistantQuickTileService.requestSync(context)
                } catch (_: Exception) {
                }
                onDispose {
                    try {
                        speechRecognizer?.destroy()
                    } catch (_: Exception) {
                    }
                    speechRecognizer = null
                }
            }

            val bgBrush = backgroundBrushFor(settings.violetShade)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgBrush)
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = {
                        BottomNavBar(
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it },
                            shade = settings.violetShade
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            AppTab.ASSISTANT -> AssistantTabScreen(
                                settings = settings,
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                partialSpeech = partialSpeech,
                                latestReply = latestReply,
                                onMicClick = {
                                    if (isListening) {
                                        try {
                                            speechRecognizer?.stopListening()
                                        } catch (_: Exception) {
                                        }
                                        isListening = false
                                    } else {
                                        startVoiceRecognition()
                                    }
                                },
                                onSendTextCommand = { cmd ->
                                    sendCommand(
                                        rawText = cmd,
                                        app = app,
                                        context = context,
                                        scope = scope,
                                        settings = settings,
                                        onLatestReply = { latestReply = it },
                                        onOpenBrowser = { browserTarget = it },
                                        onSetSpeaking = { isSpeaking = it },
                                        controllerRef = { controller }
                                    )
                                },
                                onRequestPermissions = { requestNeededPermissions() }
                            )

                            AppTab.NOTIFICATIONS -> NotificationsTabScreen(
                                settings = settings,
                                notifications = notifications,
                                onUpdateFilter = { updater ->
                                    try {
                                        app.preferences.updateSettings {
                                            it.copy(filterSettings = updater(it.filterSettings))
                                        }
                                    } catch (_: Exception) {
                                    }
                                },
                                onSpeakSample = { sample ->
                                    isSpeaking = true
                                    controller?.speak(
                                        text = sample,
                                        duckMusic = settings.autoDuckMusic,
                                        volumePercent = settings.assistantVolumePercent
                                    ) {
                                        isSpeaking = false
                                    } ?: run { isSpeaking = false }
                                },
                                onClearNotifications = {
                                    try {
                                        app.preferences.clearNotifications()
                                    } catch (_: Exception) {
                                    }
                                }
                            )

                            AppTab.HISTORY -> HistoryTabScreen(
                                settings = settings,
                                history = history,
                                onClearHistory = {
                                    try {
                                        app.preferences.clearHistory()
                                    } catch (_: Exception) {
                                    }
                                }
                            )

                            AppTab.SETTINGS -> SettingsTabScreen(
                                settings = settings,
                                onUpdateSettings = { updater ->
                                    try {
                                        app.preferences.updateSettings(updater)
                                        AssistantQuickTileService.requestSync(context)
                                    } catch (_: Exception) {
                                    }
                                }
                            )
                        }
                    }
                }

                browserTarget?.let { target ->
                    WhiteLiquidGlassShoppingBrowser(
                        target = target,
                        onDismiss = { browserTarget = null }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        try {
            ttsController?.shutdown()
        } catch (_: Exception) {
        }
        ttsController = null
        super.onDestroy()
    }
}

private fun sendCommand(
    rawText: String,
    app: AssistantApplication,
    context: android.content.Context,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AssistantSettingsState,
    onLatestReply: (String) -> Unit,
    onOpenBrowser: (BrowserTargetState) -> Unit,
    onSetSpeaking: (Boolean) -> Unit,
    controllerRef: () -> SpeechAndTtsController?
) {
    val clean = rawText.trim()
    if (clean.isEmpty()) return

    try {
        app.preferences.addHistoryTurn(
            sender = "Anh Lương",
            text = clean,
            actionSummary = "Lệnh"
        )
    } catch (_: Exception) {
    }

    scope.launch {
        try {
            val result = CommandProcessor.processCommand(context, clean)
            when (result) {
                is CommandExecutionResult.SpokenReply -> {
                    onLatestReply(result.replyText)
                    try {
                        app.preferences.addHistoryTurn(
                            sender = "Trợ Lý AI",
                            text = result.replyText,
                            actionSummary = result.tag
                        )
                    } catch (_: Exception) {
                    }
                    onSetSpeaking(true)
                    controllerRef()?.speak(
                        text = result.replyText,
                        duckMusic = settings.autoDuckMusic,
                        volumePercent = settings.assistantVolumePercent
                    ) {
                        onSetSpeaking(false)
                    } ?: onSetSpeaking(false)
                }

                is CommandExecutionResult.OpenBrowserShopping -> {
                    onLatestReply(result.replyText)
                    try {
                        app.preferences.addHistoryTurn(
                            sender = "Trợ Lý AI",
                            text = result.replyText,
                            actionSummary = "Mua sắm"
                        )
                    } catch (_: Exception) {
                    }
                    onOpenBrowser(result.target)
                    onSetSpeaking(true)
                    controllerRef()?.speak(
                        text = result.replyText,
                        duckMusic = settings.autoDuckMusic,
                        volumePercent = settings.assistantVolumePercent
                    ) {
                        onSetSpeaking(false)
                    } ?: onSetSpeaking(false)
                }

                is CommandExecutionResult.ActionCompleted -> {
                    onLatestReply(result.replyText)
                    try {
                        app.preferences.addHistoryTurn(
                            sender = "Trợ Lý AI",
                            text = result.replyText,
                            actionSummary = result.tag
                        )
                    } catch (_: Exception) {
                    }
                    result.externalIntent?.let { intent ->
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    }
                    onSetSpeaking(true)
                    controllerRef()?.speak(
                        text = result.replyText,
                        duckMusic = settings.autoDuckMusic,
                        volumePercent = settings.assistantVolumePercent
                    ) {
                        onSetSpeaking(false)
                    } ?: onSetSpeaking(false)
                }
            }
        } catch (e: Exception) {
            onSetSpeaking(false)
            onLatestReply("Lỗi xử lý lệnh: ${e.message ?: "không xác định"}")
        }
    }
}

private fun backgroundBrushFor(shade: VioletShade): Brush {
    return Brush.verticalGradient(
        colors = listOf(
            shade.primaryColor,
            shade.secondaryColor,
            shade.primaryColor.copy(alpha = 0.85f)
        )
    )
}

private fun iconForTab(tab: AppTab): ImageVector {
    return when (tab) {
        AppTab.ASSISTANT -> Icons.Rounded.Mic
        AppTab.NOTIFICATIONS -> Icons.Rounded.Notifications
        AppTab.HISTORY -> Icons.Rounded.History
        AppTab.SETTINGS -> Icons.Rounded.Settings
    }
}

@Composable
private fun BottomNavBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    shade: VioletShade
) {
    NavigationBar(
        containerColor = shade.primaryColor.copy(alpha = 0.92f),
        contentColor = Color.White
    ) {
        AppTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = iconForTab(tab),
                        contentDescription = tab.title
                    )
                },
                label = {
                    Text(
                        text = tab.title,
                        fontSize = 11.sp,
                        fontWeight = if (currentTab == tab) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color.White.copy(alpha = 0.65f),
                    unselectedTextColor = Color.White.copy(alpha = 0.65f),
                    indicatorColor = Color.White.copy(alpha = 0.22f)
                )
            )
        }
    }
}
