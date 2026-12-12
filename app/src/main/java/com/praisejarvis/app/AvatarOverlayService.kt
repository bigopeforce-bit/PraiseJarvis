package com.praisejarvis.app

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager

class AvatarOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var avatar: JarvisAvatarView? = null
    private var params: WindowManager.LayoutParams? = null
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val layout = WindowManager.LayoutParams(
            176, 208, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 18
            y = 150
        }
        params = layout
        val view = JarvisAvatarView(this).apply {
            setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX; downY = event.rawY
                        startX = layout.x; startY = layout.y
                        true
                    }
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
        avatar = view
        windowManager?.addView(view, layout)
    }

    override fun onDestroy() {
        avatar?.let { windowManager?.removeView(it) }
        avatar = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
