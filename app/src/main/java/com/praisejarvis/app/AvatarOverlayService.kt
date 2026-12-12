package com.praisejarvis.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.ViewTreeLifecycleOwner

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

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val layout = WindowManager.LayoutParams(
            176, 208, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = 18; y = 150 }

        val view = ComposeView(this).apply {
            ViewTreeLifecycleOwner.set(this, this@AvatarOverlayService)
            setContent {
                val state = remember { mutableStateOf("SYSTEM STANDBY") }
                SideEffect { overlayState = state }
                PraiseJarvisAvatarScene(state.value, Modifier)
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
        overlayView = view
        windowManager?.addView(view, layout)
        ContextCompat.registerReceiver(this, stateReceiver, IntentFilter(ACTION_STATE), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy() {
        try { unregisterReceiver(stateReceiver) } catch (_: Exception) { }
        overlayState = null
        overlayView?.let { view ->
            try { windowManager?.removeView(view) } catch (_: Exception) { }
            view.disposeComposition()
        }
        overlayView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STATE = "com.praisejarvis.app.AVATAR_STATE"
        const val EXTRA_STATE = "state"
    }
}
