package com.ledge.app

import android.content.Context
import android.content.Intent
import android.webkit.JavascriptInterface

class PsBridge(private val context: Context) {
    @JavascriptInterface
    fun openPs5() {
        val intent = Intent(context, PsActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}