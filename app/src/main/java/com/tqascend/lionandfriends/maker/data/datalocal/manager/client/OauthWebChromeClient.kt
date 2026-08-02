package com.tqascend.lionandfriends.maker.data.datalocal.manager.client

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Message
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

class OauthWebChromeClient(private val context: Context) : WebChromeClient() {

    private val isDebuggable: Boolean
        get() = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    override fun onProgressChanged(view: WebView, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        if (isDebuggable) {
            Log.d("WebView_Progress", "Loading: $newProgress%")
        }
    }

    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
        if (isDebuggable) {
            Log.d("WebView_Console",
                "[${consoleMessage.messageLevel()}] ${consoleMessage.message()} " +
                        "-- line ${consoleMessage.lineNumber()}"
            )
        }
        return true
    }
}
