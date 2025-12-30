package com.example.myapplication

import android.os.Bundle
import android.webkit.WebChromeClient // ENV: 支持 H5 alert/confirm/prompt
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 使用 XML 布局（WebView）
        setContentView(R.layout.activity_main)

        val webView = findViewById<WebView>(R.id.webView)

        // 允许JS
        webView.settings.javaScriptEnabled = true
        // ENV: 允许JS打开弹窗
        webView.settings.javaScriptCanOpenWindowsAutomatically = true

        // ENV: 设置 WebChromeClient 以支持 alert/confirm/prompt
        webView.webChromeClient = WebChromeClient()

        webView.webViewClient =
                object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        // 1️⃣ 注入 App Context（页面加载完成后执行）
                        // 此时注入的数据会挂载到当前页面的 window 对象上
                        // 并派发一个事件通知前端数据已就绪
                        val script =
                                """
                    window.__APP_CONTEXT__ = {
                      lang: 'de',
                      token: 'android-demo'
                    };
                    // 触发自定义事件，通知 H5
                    window.dispatchEvent(new Event('AppContextReady'));
                """.trimIndent()
                        view?.evaluateJavascript(script, null)
                    }
                }

        // 2️⃣ 加载 H5 页面（Android Emulator）
        webView.loadUrl("http://10.248.101.5:3002")
        //                webView.loadUrl("http://10.248.101.5:3000")
    }
}
