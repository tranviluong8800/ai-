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
import com.viluong.trolyai.command.CommandProcessor
import com.viluong.trolyai.model.AssistantSettingsState
import com.viluong.trolyai.model.BrowserTargetState
import com.viluong.trolyong.model.VioletShade
import com.viluong.trolyai.service.AssistantForegroundService
import com.viluong.trolyai.ui.AssistantTabScreen
import com.viluong.trolyai.ui.HistoryTabScreen
import com.viluong.trolyai.ui.NotificationsTabScreen
import com.viluong.trolyai.ui.SettingsTabScreen
import com.viluong.trolyai.ui.WhiteLiquidGlassShoppingBrowser
import com.viluong.trolyai.voice.SpeechAndTtsController
import kotlinx.coroutines.launch
import java.util.Locale

enum class AppTab(
    val label: String,
    val icon: ImageVector
) {
    ASSISTANT("Trợ lý AI", Icons.Rounded.Mic),
    NOTIFICATIONS("Thông báo", Icons.Rounded.Notifications),
    HISTORY("Lịch sử", Icons.Rounded.History),
    SETTINGS("Cài đặt", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {

    private var speechRecognizer: SpeechRecognizer? = null
    private var ttsController: SpeechAndTtsController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as AssistantApplication
        ttsController = SpeechAndTtsController(this)

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val settings by app.preferences.settings.collectAsState()
            val notifications by app.preferences.notifications.collectAsState()
            val history by app.preferences.history.collectAsState()

            var currentTab by remember { mutableStateOf(AppTab.ASSISTANT) }
            var isListening by remember { mutableStateOf(false) }
            var isSpeaking by remember { mutableStateOf(false) }
            var partialSpeech by remember { mutableStateOf("") }
            var latestReply by remember {
                mutableStateOf("Xin chào anh Trần Vĩ Lương, Trợ Lý AI đã sẵn sàng.")
            }
            var browserTarget by remember { mutableStateOf<BrowserTargetState?>(null) }

            val commandProcessor = remember {
                CommandProcessor(
                    context = context,
                    onOpenBrowser = { target -> browserTarget = target },
                    onSpeak = { text ->
                        isSpeaking = true
                        ttsController?.speak(text, settings.assistantVolumePercent) {
                            isSpeaking = false
                        }
                    }
                )
            }

            fun sendCommand(rawText: String) {
                val clean = rawText.trim()
                if (clean.isEmpty()) return
                partialSpeech = ""
                app.preferences.addHistory(
                    speaker = "Anh Lương",
                    message = clean,
                    tag = "Lệnh"
                )
                scope.launch {
                    val reply = commandProcessor.process(clean)
                    latestReply = reply
                    app.preferences.addHistory(
                        speaker = "Trợ Lý AI",
                        message = reply,
                        tag = "Phản hồi"
                    )
                    isSpeaking = true
                    ttsController?.speak(reply, settings.assistantVolumePercent) {
                        isSpeaking = false
                    }
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { _ -> }

            fun requestNeededPermissions() {
                val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                permissionLauncher.launch(perms.toTypedArray())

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

            fun startVoiceRecognition() {
                val hasAudio = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasAudio) {
                    requestNeededPermissions()
                    return
                }
                if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                    latestReply = "Thiết bị chưa hỗ trợ nhận diện giọng nói ngoại tuyến/trực tuyến."
                    return
                }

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
                            sendCommand(spoken)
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
            }

            DisposableEffect(Unit) {
                if (settings.runInBackgroundMedia) {
                    AssistantForegroundService.start(context)
                }
                onDispose {
                    speechRecognizer?.destroy()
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
                                        speechRecognizer?.stopListening()
                                        isListening = false
                                    } else {
                                        startVoiceRecognition()
                                    }
                                },
                                onSendTextCommand = { sendCommand(it) },
                                onRequestPermissions = { requestNeededPermissions() }
                            )

                            AppTab.NOTIFICATIONS -> NotificationsTabScreen(
                                settings = settings,
                                notifications = notifications,
                                onFilterChange = { mode ->
                                    app.preferences.updateSettings { it.copy(filterSettings = mode) }
                                },
                                onSpeakSample = { sample ->
                                    isSpeaking = true
                                    ttsController?.speak(sample, settings.assistantVolumePercent) {
                                        isSpeaking = false
                                    }
                                },
                                onClearNotifications = { app.preferences.clearNotifications() }
                            )

                            AppTab.HISTORY -> HistoryTabScreen(
                                settings = settings,
                                history = history,
                                onClearHistory = { app.preferences.clearHistory() }
                            )

                            AppTab.SETTINGS -> SettingsTabScreen(
                                settings = settings,
                                onUpdateSettings = { updater: (AssistantSettingsState) -> AssistantSettingsState ->
                                    app.preferences.updateSettings(updater)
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
        speechRecognizer?.destroy()
        speechRecognizer = null
        ttsController?.shutdown()
        ttsController = null
        super.onDestroy()
    }
}

private fun backgroundBrushFor(shade: VioletShade): Brush {
    return when (shade) {
        VioletShade.DEEP_AMETHYST -> Brush.verticalGradient(
            listOf(Color(0xFF1E1035), Color(0xFF3B1D6E), Color(0xFF140B24))
        )
        VioletShade.ROYAL_IRIS -> Brush.verticalGradient(
            listOf(Color(0xFF241446), Color(0xFF4C2882), Color(0xFF1A0F33))
        )
        VioletShade.NEON_ORCHID -> Brush.verticalGradient(
            listOf(Color(0xFF2D1147), Color(0xFF6D28D9), Color(0xFF190A2B))
        )
    }
}

@Composable
private fun BottomNavBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    shade: VioletShade
) {
    val barBg = when (shade) {
        VioletShade.DEEP_AMETHYST -> Color(0xFF1A0E2E).copy(alpha = 0.92f)
        VioletShade.ROYAL_IRIS -> Color(0xFF20113E).copy(alpha = 0.92f)
        VioletShade.NEON_ORCHID -> Color(0xFF250E3B).copy(alpha = 0.92f)
    }

    NavigationBar(
        containerColor = barBg,
        contentColor = Color.White
    ) {
        AppTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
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
