package com.ledge.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import kotlin.math.min
import kotlin.math.roundToInt

/* Serviço que mantém o Ledge nativo por cima de outras apps.
   A janela é do tamanho do Ledge quando recolhido (só a cápsula no topo)
   e ocupa o ecrã todo quando aberto. */
class LedgeOverlayService : Service(), LedgeView.Listener {

    private var windowManager: WindowManager? = null
    private var ledgeView: LedgeView? = null
    private var params: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        active = true
        startForeground(NOTIF_ID, buildNotification())
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val view = LedgeView(this)
        view.listener = this
        ledgeView = view

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        params = p

        try {
            windowManager?.addView(view, p)
            view.requestFocus()
        } catch (e: Exception) {
            active = false
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onCloseRequested() {
        stopSelf()
    }

    override fun onOpenPs() {
        try {
            startActivity(Intent(this, PsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    override fun onExpandedChanged(expanded: Boolean) {
        updateWindow(expanded)
    }

    private fun updateWindow(expanded: Boolean) {
        val view = ledgeView ?: return
        val p = params ?: return
        val wm = windowManager ?: return
        val dm = resources.displayMetrics
        val sc = min(dm.widthPixels / 1920f, dm.heightPixels / 1080f)
        if (expanded) {
            p.width = WindowManager.LayoutParams.MATCH_PARENT
            p.height = WindowManager.LayoutParams.MATCH_PARENT
            p.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        } else {
            p.width = (380f * sc).roundToInt().coerceAtLeast(1)
            p.height = (56f * sc).roundToInt().coerceAtLeast(1)
            p.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        try {
            wm.updateViewLayout(view, p)
        } catch (_: Exception) {
        }
        if (expanded) view.requestFocus()
    }

    override fun onDestroy() {
        active = false
        ledgeView?.let { v ->
            v.release()
            try {
                windowManager?.removeView(v)
            } catch (_: Exception) {
            }
        }
        ledgeView = null
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val channelId = "ledge_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(channelId) == null) {
                val ch = NotificationChannel(channelId, "Ledge", NotificationManager.IMPORTANCE_LOW)
                ch.description = "Mantém o Ledge no topo"
                nm.createNotificationChannel(ch)
            }
        }
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("Ledge")
            .setContentText("Ledge ativo no topo")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val NOTIF_ID = 1001
        @Volatile var active: Boolean = false
    }
}
