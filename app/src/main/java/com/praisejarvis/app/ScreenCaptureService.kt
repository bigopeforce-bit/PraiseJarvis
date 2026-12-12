package com.praisejarvis.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import java.util.concurrent.atomic.AtomicInteger
import java.io.File
import java.io.FileOutputStream

/**
 * Captures one user-authorized screen frame. The image remains in app-private storage;
 * it is never uploaded automatically. The user must explicitly choose a later action.
 */
class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!getSharedPreferences("praisejarvis_screen", MODE_PRIVATE).getBoolean("screen_reading_enabled", false)) {
            stopSelf()
            return START_NOT_STICKY
        }
        createChannel()
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("PraiseJarvis screen capture")
            .setContentText("Capturing one screen frame with your permission.")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else startForeground(NOTIFICATION_ID, notification)

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val data = if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
                   else intent?.extras?.get(EXTRA_DATA) as? Intent
        if (resultCode == 0 || data == null) { stopSelf(); return START_NOT_STICKY }

        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, data)
            val metrics = resources.displayMetrics
            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val density = metrics.densityDpi
            reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            projection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { releaseCapture(); stopSelf() }
            }, handler)
            display = projection?.createVirtualDisplay(
                "PraiseJarvisScreenCapture", width, height, density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, handler
            )
            reader?.setOnImageAvailableListener({ source ->
                val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
                val prefs = getSharedPreferences("praisejarvis_screen", MODE_PRIVATE)
                if (!prefs.getBoolean("screen_reading_enabled", false)) {
                    image.close()
                    releaseCapture()
                    stopSelf()
                    return@setOnImageAvailableListener
                }
                var bitmap: Bitmap? = null
                try {
                    val plane = image.planes[0]
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * width
                    val padded = Bitmap.createBitmap(width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888)
                    padded.copyPixelsFromBuffer(plane.buffer)
                    bitmap = Bitmap.createBitmap(padded, 0, 0, width, height)
                    padded.recycle()
                    val file = File(filesDir, "latest_screen_capture.png")
                    if (!prefs.getBoolean("screen_reading_enabled", false)) {
                        bitmap?.recycle()
                        image.close()
                        releaseCapture()
                        stopSelf()
                        return@setOnImageAvailableListener
                    }
                    FileOutputStream(file).use { bitmap!!.compress(Bitmap.CompressFormat.PNG, 88, it) }
                    prefs.edit()
                        .putString("latest_screen_image", file.absolutePath)
                        .putLong("latest_screen_image_time", System.currentTimeMillis())
                        .apply()
                    val completed = AtomicInteger(0)
                    fun finishAnalysis() {
                        if (completed.incrementAndGet() == 2) {
                            if (!prefs.getBoolean("screen_reading_enabled", false)) {
                                file.delete()
                                prefs.edit().remove("latest_screen_text").remove("latest_screen_time")
                                    .remove("latest_screen_image").remove("latest_screen_image_time")
                                    .remove("latest_screen_labels").remove("latest_screen_labels_time").apply()
                            }
                            bitmap?.recycle()
                            image.close()
                            handler.postDelayed({ releaseCapture(); stopSelf() }, 250)
                        }
                    }
                    val input = InputImage.fromBitmap(bitmap!!, 0)
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    recognizer.process(input)
                        .addOnSuccessListener { result ->
                            if (prefs.getBoolean("screen_reading_enabled", false)) {
                                prefs.edit().putString("latest_screen_text", result.text.take(12000))
                                    .putLong("latest_screen_time", System.currentTimeMillis()).apply()
                            }
                        }
                        .addOnFailureListener {
                            prefs.edit().putString("latest_screen_text", "").apply()
                        }
                        .addOnCompleteListener {
                            recognizer.close()
                            finishAnalysis()
                        }

                    // ML Kit image labeling runs on-device and adds coarse visual categories.
                    // It does not interpret arbitrary screen meaning like a multimodal LLM.
                    val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
                    labeler.process(input)
                        .addOnSuccessListener { labels ->
                            if (prefs.getBoolean("screen_reading_enabled", false)) {
                                val summary = labels.sortedByDescending { it.confidence }.take(8)
                                    .joinToString(", ") { "${it.text} (${(it.confidence * 100).toInt()}%)" }
                                prefs.edit().putString("latest_screen_labels", summary)
                                    .putLong("latest_screen_labels_time", System.currentTimeMillis()).apply()
                            }
                        }
                        .addOnFailureListener {
                            prefs.edit().remove("latest_screen_labels")
                                .remove("latest_screen_labels_time").apply()
                        }
                        .addOnCompleteListener {
                            labeler.close()
                            finishAnalysis()
                        }
                } catch (_: Exception) {
                    bitmap?.recycle()
                    image.close()
                    getSharedPreferences("praisejarvis_screen", MODE_PRIVATE).edit()
                        .putString("capture_error", "The screen image could not be processed on this device.").apply()
                    releaseCapture()
                    stopSelf()
                }
            }, handler)
        } catch (_: Exception) {
            releaseCapture()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun releaseCapture() {
        reader?.setOnImageAvailableListener(null, null)
        display?.release(); display = null
        reader?.close(); reader = null
        projection?.stop(); projection = null
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else stopForeground(true)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, "Screen capture", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() { releaseCapture(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "projection_data"
        private const val CHANNEL = "praisejarvis_screen_capture"
        private const val NOTIFICATION_ID = 72
    }
}
