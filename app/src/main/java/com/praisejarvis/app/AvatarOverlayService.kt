package com.praisejarvis.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.content.pm.ServiceInfo
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService

class AvatarOverlayService : LifecycleService() {
    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var overlayState: androidx.compose.runtime.MutableState<String>? = null
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            overlayState?.value = intent?.getStringExtra(EXTRA_STATE).orEmpty()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        ensureForegroundNotification()
        return super.onStartCommand(intent, flags, startId)
    }

    private fun ensureForegroundNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, "Floating assistant avatar", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("PraiseJarvis avatar is active")
            .setContentText("Your floating assistant avatar is running. Tap it to open PraiseJarvis.")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        isRunning = true
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val layout = WindowManager.LayoutParams(
            176, 208, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = 18; y = 150 }

        val view = ComposeView(this).apply {
            setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides this@AvatarOverlayService) {
                    val state = remember { mutableStateOf("SYSTEM STANDBY") }
                    SideEffect { overlayState = state }
                    PraiseJarvisAvatarScene(state.value, Modifier)
                }
            }
            setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> { downX = event.rawX; downY = event.rawY; startX = layout.x; startY = layout.y; true }
                    MotionEvent.ACTION_MOVE -> {
                        layout.x = (startX - (event.rawX - downX).toInt()).coerceAtLeast(0)
                        layout.y = (startY + (event.rawY - downY).toInt()).coerceAtLeast(0)
                        windowManager?.updateViewLayout(this, layout)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (kotlin.math.abs(event.rawX - downX) < 8 && kotlin.math.abs(event.rawY - downY) < 8) {
                            val launch = packageManager.getLaunchIntentForPackage(packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            if (launch != null) startActivity(launch)
                        }
                        true
                    }
                    else -> true
                }
            }
        }
        try {
            windowManager?.addView(view, layout)
            overlayView = view
            ContextCompat.registerReceiver(this, stateReceiver, IntentFilter(ACTION_STATE), ContextCompat.RECEIVER_NOT_EXPORTED)
        } catch (_: Exception) {
            // OEMs may reject overlays even after the special permission screen reports enabled.
            // Fail closed and leave the main app usable instead of crashing the process.
            try { windowManager?.removeView(view) } catch (_: Exception) { }
            view.disposeComposition()
            overlayView = null
            overlayState = null
            isRunning = false
            stopSelf()
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(stateReceiver) } catch (_: Exception) { }
        overlayState = null
        overlayView?.let { view ->
            try { windowManager?.removeView(view) } catch (_: Exception) { }
            view.disposeComposition()
        }
        overlayView = null
        isRunning = false
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else stopForeground(true)
        super.onDestroy()
    }

    companion object {
        const val ACTION_STATE = "com.praisejarvis.app.AVATAR_STATE"
        const val EXTRA_STATE = "state"
        private const val CHANNEL = "praisejarvis_floating_avatar"
        private const val NOTIFICATION_ID = 73
        @Volatile var isRunning: Boolean = false
            private set
    }
}
