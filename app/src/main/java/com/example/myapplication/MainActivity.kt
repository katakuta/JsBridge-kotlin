package com.example.myapplication

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 使用 XML 布局（WebView）
        setContentView(R.layout.activity_main)

        val webView = findViewById<WebView>(R.id.webView)

        webView.settings.javaScriptEnabled = true
        webView.webViewClient = WebViewClient()

        // 1️⃣ 注入 App Context（一定在 loadUrl 之前）
        webView.evaluateJavascript(
                """
            window.__APP_CONTEXT__ = {
              lang: 'zh',
              token: 'android-demo'
            }
            """.trimIndent(),
                null
        )

        // 2️⃣ 加载 H5 页面（Android Emulator 必须用 10.0.2.2）
        webView.loadUrl("http://10.248.101.5:3002")
    }
}
