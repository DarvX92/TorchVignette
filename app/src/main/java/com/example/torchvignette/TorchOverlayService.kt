package com.example.torchvignette

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.WindowManager
import androidx.core.app.NotificationCompat

class TorchOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var cameraManager: CameraManager
    private var vignetteView: VignetteView? = null
    private var backCameraId: String? = null
    private var isOverlayVisible = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            super.onTorchModeChanged(cameraId, enabled)
            if (cameraId == backCameraId) {
                if (enabled) showOverlay() else hideOverlay()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager

        // Trova la fotocamera posteriore dotata di flash
        backCameraId = cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            hasFlash && isBack
        }

        // Registra il listener della torcia
        cameraManager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
    }

    private fun showOverlay() {
        if (isOverlayVisible) return

        vignetteView = VignetteView(this).apply {
            alpha = 0f
            animate().alpha(1f).setDuration(250).start()
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // FLAG_NOT_TOUCHABLE permette di usare il telefono normalmente sotto la vignette
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )

        // Estende l'overlay anche nell'area del notch / fotocamera frontale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        windowManager.addView(vignetteView, params)
        isOverlayVisible = true
    }

    private fun hideOverlay() {
        if (!isOverlayVisible || vignetteView == null) return

        val viewToRemove = vignetteView
        vignetteView = null
        isOverlayVisible = false

        viewToRemove?.animate()
            ?.alpha(0f)
            ?.setDuration(200)
            ?.withEndAction {
                try {
                    windowManager.removeView(viewToRemove)
                } catch (_: Exception) { }
            }?.start()
    }

    private fun startForegroundNotification() {
        val channelId = "torch_vignette_channel"
        val channel = NotificationChannel(
            channelId,
            "Monitoraggio Torcia",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Torch Vignette attivo")
            .setContentText("In ascolto dello stato della torcia")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()

        startForeground(1, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraManager.unregisterTorchCallback(torchCallback)
        hideOverlay()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
