package com.ledge.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import androidx.appcompat.app.AppCompatActivity

/* Abre o Ledge nativo em ecrã completo. Sem WebView, sem HTML.
   Se existir permissão de sobreposição, passa o controlo ao serviço (fica no topo
   de outras apps). Sem permissão, o Ledge funciona na mesma dentro da activity. */
class MainActivity : AppCompatActivity(), LedgeView.Listener {

    private var ledge: LedgeView? = null
    private val handler = Handler(Looper.getMainLooper())
    private val finishCheck = Runnable {
        if (LedgeOverlayService.active && !isFinishing && !isDestroyed) finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
        val view = LedgeView(this)
        view.listener = this
        ledge = view
        setContentView(view)
        getSharedPreferences("ledge", MODE_PRIVATE).edit().putBoolean("configured", true).apply()
        maybeRequestOverlayPermission()
    }

    override fun onResume() {
        super.onResume()
        startOverlayIfPermitted()
        handler.removeCallbacks(finishCheck)
        handler.postDelayed(finishCheck, 700)
    }

    private fun canOverlay(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)
    }

    private fun startOverlayIfPermitted() {
        if (!canOverlay()) return
        if (LedgeOverlayService.active) {
            finish()
            return
        }
        try {
            val intent = Intent(this, LedgeOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
        } catch (_: Exception) {
        }
    }

    /* Pede a permissão de sobreposição uma única vez. Se a TV não tiver esse ecrã,
       o Ledge continua a funcionar dentro da activity. */
    private fun maybeRequestOverlayPermission() {
        if (canOverlay()) return
        val prefs = getSharedPreferences("ledge", MODE_PRIVATE)
        if (prefs.getBoolean("asked_overlay", false)) return
        prefs.edit().putBoolean("asked_overlay", true).apply()
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } catch (_: Exception) {
        }
    }

    override fun onCloseRequested() {
        try {
            stopService(Intent(this, LedgeOverlayService::class.java))
        } catch (_: Exception) {
        }
        finish()
    }

    override fun onOpenPs() {
        try {
            startActivity(Intent(this, PsActivity::class.java))
        } catch (_: Exception) {
        }
    }

    override fun onExpandedChanged(expanded: Boolean) {
    }

    override fun onBackPressed() {
        val v = ledge
        if (v != null && v.handleBack()) return
        @Suppress("DEPRECATION")
        super.onBackPressed()
    }

    override fun onDestroy() {
        handler.removeCallbacks(finishCheck)
        ledge?.release()
        super.onDestroy()
    }
}
