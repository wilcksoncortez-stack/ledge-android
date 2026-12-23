package com.ledge.app

import android.webkit.JavascriptInterface

class PsBridge(private val activity: MainActivity) {
    @JavascriptInterface
    fun openPs5() {
        activity.runOnUiThread {
            val intent = Intent(activity, PsActivity::class.java)
            activity.startActivity(intent)
        }
    }
}
