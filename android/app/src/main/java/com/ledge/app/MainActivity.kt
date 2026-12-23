package com.ledge.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    companion object {
        @Volatile var overlayStarted: Boolean = false
    }

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("ledge", MODE_PRIVATE)
        prefs.edit().putBoolean("configured", true).apply()

        webView = findViewById(R.id.webview)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.setBackgroundColor(android.graphics.Color.parseColor("#0E0E12"))
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                view?.evaluateJavascript(
                    "try{var d=JSON.parse(localStorage.getItem('meulauncher.demo.v2')||'{}');d.configured=true;d.ledgeConfigured=true;d.wallpaper='none';localStorage.setItem('meulauncher.demo.v2',JSON.stringify(d));if(window.Android){Android.startOverlay();}}catch(e){}",
                    null
                )
            }
        }
        webView.addJavascriptInterface(LedgeBridge(this), "Android")
        webView.loadUrl("file:///android_asset/index.html")

        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )

        tryStartOverlayIfPermitted()
    }

    private fun tryStartOverlayIfPermitted() {
        val canOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else true
        if (canOverlay) {
            try {
                val intent = Intent(this, LedgeOverlayService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tryStartOverlayIfPermitted()
        try {
            webView.evaluateJavascript(
                "try{var d=JSON.parse(localStorage.getItem('meulauncher.demo.v2')||'{}');d.configured=true;d.ledgeConfigured=true;d.wallpaper='none';localStorage.setItem('meulauncher.demo.v2',JSON.stringify(d));if(window.Android){Android.startOverlay();}}catch(e){}",
                null
            )
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        try { webView.destroy() } catch (_: Exception) {}
    }
}