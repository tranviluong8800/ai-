package com.viluong.trolyai.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.viluong.trolyai.AssistantApplication
import com.viluong.trolyai.MainActivity
import com.viluong.trolyai.model.ReadNotificationItem
import com.viluong.trolyai.util.VietnameseTextNormalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AssistantForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "viluong_trolyai_fg_channel"
        const val NOTIF_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, AssistantForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AssistantForegroundService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildNotification())
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Dịch vụ Trợ Lý AI chạy nền",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Trợ Lý AI đang hoạt động")
            .setContentText("Giữ kết nối nền ổn định khi chơi game / xem YouTube")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }
}

class FloatingBubbleService : Service() {

    companion object {
        const val ACTION_SHOW = "com.viluong.trolyai.ACTION_SHOW_BUBBLE"
        const val ACTION_HIDE = "com.viluong.trolyai.ACTION_HIDE_BUBBLE"

        fun show(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                return
            }
            val i = Intent(context, FloatingBubbleService::class.java).apply { action = ACTION_SHOW }
            context.startService(i)
        }

        fun hide(context: Context) {
            val i = Intent(context, FloatingBubbleService::class.java).apply { action = ACTION_HIDE }
            context.startService(i)
        }
    }

    private var windowManager: WindowManager? = null
    private var bubbleView: View? = null
    private var serviceLifecycleOwner: BubbleLifecycleOwner? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_HIDE -> {
                removeBubble()
                stopSelf()
            }
            else -> showBubble()
        }
        return START_NOT_STICKY
    }

    private fun showBubble() {
        if (bubbleView != null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) return

        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 32
            y = 280
        }

        val owner = BubbleLifecycleOwner().apply { onCreate() }
        serviceLifecycleOwner = owner

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val infiniteTransition = rememberInfiniteTransition(label = "bubble_anim")
                val pulseScale by infiniteTransition.animateFloat(
                    initialValue = 0.94f,
                    targetValue = 1.12f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "bubble_pulse"
                )
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF7C3AED).copy(alpha = 0.42f),
                                    Color(0xFF2563EB).copy(alpha = 0.36f),
                                    Color.White.copy(alpha = 0.24f)
                                )
                            )
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                        .clickable {
                            val openApp = Intent(this@FloatingBubbleService, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                putExtra("wake_from_bubble", true)
                            }
                            startActivity(openApp)
                            removeBubble()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Trợ lý đang nghe",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        composeView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (initialTouchX - event.rawX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) > 12 || kotlin.math.abs(dy) > 12) {
                        params.x = initialX + dx
                        params.y = initialY + dy
                        wm.updateViewLayout(composeView, params)
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }

        bubbleView = composeView
        wm.addView(composeView, params)
    }

    private fun removeBubble() {
        bubbleView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
            }
        }
        bubbleView = null
        serviceLifecycleOwner?.onDestroy()
        serviceLifecycleOwner = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        removeBubble()
        super.onDestroy()
    }

    private class BubbleLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val store = ViewModelStore()
        private val controller = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val viewModelStore: ViewModelStore get() = store
        override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

        fun onCreate() {
            controller.performRestore(null)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onDestroy() {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            store.clear()
        }
    }
}

class AssistantNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        if (notification.packageName == packageName) return

        val prefs = (applicationContext as? AssistantApplication)?.preferences ?: return
        val state = prefs.settings.value
        if (!state.assistantEnabled) return

        val extras = notification.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: ""

        val combined = listOf(title, text).filter { it.isNotBlank() }.joinToString(": ")
        if (combined.isBlank()) return

        val appLabel = try {
            val ai = packageManager.getApplicationInfo(notification.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        } catch (_: Exception) {
            notification.packageName
        }

        val normalized = VietnameseTextNormalizer.normalizeForSpeech(combined, state.filterSettings)
        val now = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        prefs.addReadNotification(
            ReadNotificationItem(
                id = System.currentTimeMillis(),
                packageName = notification.packageName,
                appLabel = appLabel,
                rawText = combined,
                normalizedText = normalized,
                timestamp = now
            )
        )
    }
}

class AssistantQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileWithAppState()
    }

    override fun onClick() {
        super.onClick()
        val prefs = (applicationContext as? AssistantApplication)?.preferences ?: return
        val nextEnabled = !prefs.settings.value.assistantEnabled
        prefs.setAssistantEnabled(nextEnabled)
        if (!nextEnabled) {
            AssistantForegroundService.stop(this)
            FloatingBubbleService.hide(this)
        } else if (prefs.settings.value.runInBackgroundMedia) {
            AssistantForegroundService.start(this)
        }
        syncTileWithAppState()
    }

    private fun syncTileWithAppState() {
        val tile = qsTile ?: return
        val prefs = (applicationContext as? AssistantApplication)?.preferences
        val enabled = prefs?.settings?.value?.assistantEnabled ?: true
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Trợ lý AI"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (enabled) "Đang bật" else "Đã tắt"
        }
        tile.updateTile()
    }

    companion object {
        fun requestSync(context: Context) {
            try {
                TileService.requestListeningState(
                    context,
                    ComponentName(context, AssistantQuickTileService::class.java)
                )
            } catch (_: Exception) {
            }
        }
    }
}
