package com.example.myapplication

import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.myapplication.bridge.JsBridge
import com.example.myapplication.databinding.ActivityWebBinding
import org.json.JSONObject

class WebActivity : ComponentActivity() {

    private lateinit var binding: ActivityWebBinding
    private lateinit var jsBridge: JsBridge

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWebBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        setupWebView()
        setupBridgeHandlers()
    }

    private fun setupWebView() {
        val webView = binding.webView

        // 允许JS
        webView.settings.javaScriptEnabled = true
        // 允许JS打开弹窗
        webView.settings.javaScriptCanOpenWindowsAutomatically = true

        // 初始化 JsBridge (自动注入 AndroidBridge 对象)
        jsBridge = JsBridge(webView)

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
                      theme: "light",
                      platform: "android",
                      appVersion: "1.0.0",
                      safeArea: {
                        top: 56,
                        bottom: 0
                      }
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

    private fun setupBridgeHandlers() {
        // 注册: 获取用户信息
        jsBridge.registerHandler(
                "getUserInfo",
                object : JsBridge.NativeHandler {
                    override fun handle(payload: JSONObject?, callback: (Any?, Boolean) -> Unit) {
                        // 模拟耗时操作
                        val userId = payload?.optInt("id")
                        Toast.makeText(
                                        this@WebActivity,
                                        "JS calling getUserInfo: $userId",
                                        Toast.LENGTH_SHORT
                                )
                                .show()

                        binding.webView.postDelayed(
                                {
                                    val userInfo = JSONObject()
                                    userInfo.put("id", userId)
                                    userInfo.put("name", "Android User")
                                    userInfo.put("role", "Vip")
                                    callback(userInfo, true)
                                },
                                1000
                        )
                    }
                }
        )

        // 注册: 显示 Toast
        jsBridge.registerHandler(
                "showToast",
                object : JsBridge.NativeHandler {
                    override fun handle(payload: JSONObject?, callback: (Any?, Boolean) -> Unit) {
                        val msg = payload?.optString("message")
                        Toast.makeText(this@WebActivity, msg, Toast.LENGTH_SHORT).show()
                        callback(null, true)
                    }
                }
        )
    }
}
