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

        webView = findViewById(R.id.webview)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.setBackgroundColor(android.graphics.Color.parseColor("#0E0E12"))
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                view?.evaluateJavascript(
                    "try{var d=JSON.parse(localStorage.getItem('meulauncher.demo.v2')||'{}');if(d.ledgeConfigured && window.Android){Android.startOverlay();}}catch(e){}",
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

        if (isConfigured()) {
            tryStartOverlayIfPermitted()
        }
    }

    private fun isConfigured(): Boolean {
        return getSharedPreferences("ledge", MODE_PRIVATE).getBoolean("configured", false)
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
        }
    }

    override fun onResume() {
        super.onResume()
        if (isConfigured()) {
            tryStartOverlayIfPermitted()
        }
        try {
            webView.evaluateJavascript(
                "try{var d=JSON.parse(localStorage.getItem('meulauncher.demo.v2')||'{}');if(d.ledgeConfigured && window.Android){Android.startOverlay();}}catch(e){}",
                null
            )
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        try { webView.destroy() } catch (_: Exception) {}
    }
}
