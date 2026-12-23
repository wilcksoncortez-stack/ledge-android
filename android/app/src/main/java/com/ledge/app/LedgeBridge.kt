package com.ledge.app

import android.content.Context
import android.content.Intent
import android.webkit.JavascriptInterface

class LedgeBridge(private val context: Context) {

    @JavascriptInterface
    fun stopOverlay() {
        try {
            val intent = Intent(context, LedgeOverlayService::class.java)
            context.stopService(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @JavascriptInterface
    fun openPs5() {
        val intent = Intent(context, PsActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    @JavascriptInterface
    fun startOverlay() {
        val permitted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            android.provider.Settings.canDrawOverlays(context)
        } else true
        if (!permitted) {
            requestOverlayPermission()
            return
        }
        if (context is MainActivity && MainActivity.overlayStarted) {
            context.getSharedPreferences("ledge", android.content.Context.MODE_PRIVATE)
                .edit().putBoolean("configured", true).apply()
            if (context is android.app.Activity) context.runOnUiThread { context.finish() }
            return
        }
        if (context is MainActivity) MainActivity.overlayStarted = true
        try {
            val intent = Intent(context, LedgeOverlayService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        context.getSharedPreferences("ledge", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("configured", true).apply()
        if (context is android.app.Activity) {
            context.runOnUiThread { context.finish() }
        }
    }

    @JavascriptInterface
    fun hasOverlayPermission(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            android.provider.Settings.canDrawOverlays(context)
        } else true
    }

    @JavascriptInterface
    fun requestOverlayPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            try {
                val intent = Intent(
                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:${context.packageName}")
                )
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}