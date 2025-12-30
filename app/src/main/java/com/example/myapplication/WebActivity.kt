package com.example.myapplication

import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import com.example.myapplication.databinding.ActivityWebBinding

class WebActivity : ComponentActivity() {

    private lateinit var binding: ActivityWebBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWebBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        setupWebView()
    }

    private fun setupWebView() {
        val webView = binding.webView

        // 允许JS
        webView.settings.javaScriptEnabled = true
        // 允许JS打开弹窗
        webView.settings.javaScriptCanOpenWindowsAutomatically = true

        // 设置 WebChromeClient 以支持 alert/confirm/prompt
        webView.webChromeClient = WebChromeClient()

        webView.webViewClient =
                object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        // 1️⃣ 注入 App Context（页面加载完成后执行）
                        val script =
                                """
                    window.__APP_CONTEXT__ = {
                      lang: 'de',
                      token: 'android-demo-from-web-activity',
                      theme: "light";
                    platform: "android";
                    appVersion: "1.0.0";
                    safeArea: {
                        top: 56;
                        bottom: 0;
                    };
                    };
                    // 触发自定义事件，通知 React/Next.js
                    window.dispatchEvent(new Event('AppContextReady'));
                """.trimIndent()
                        view?.evaluateJavascript(script, null)
                    }
                }

        // 加载 H5 页面
        webView.loadUrl("http://10.248.101.5:3002")
    }
}
