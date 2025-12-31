package com.example.myapplication

import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.myapplication.bridge.JsBridge
import com.example.myapplication.databinding.ActivityBridgeTestBinding
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

class BridgeTestActivity : ComponentActivity() {

    private lateinit var binding: ActivityBridgeTestBinding
    private lateinit var jsBridge: JsBridge

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBridgeTestBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initWebView()
        setupNativeHandlers()
        
        binding.btnSendEvent.setOnClickListener {
            // 模拟 Native 主动发送事件
            val payload = JSONObject()
            payload.put("timestamp", System.currentTimeMillis())
            payload.put("message", "Hello from Native Button!")
            jsBridge.sendEvent("onNativeClick", payload)
        }

        binding.btnReload.setOnClickListener {
             binding.webView.reload()
        }
    }

    private fun initWebView() {
        val webView = binding.webView
        webView.settings.javaScriptEnabled = true
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = WebViewClient()

        // 初始化 Bridge
        jsBridge = JsBridge(webView)
        
        // 加载测试 HTML (为了方便演示，我们直接注入一段 HTML)
        // 实际开发中应该是 loadUrl("file:///android_asset/test.html") 或 http url
        loadTestHtml()
    }
    
    private fun loadTestHtml() {
        // 读取 assets 下的 native_bridge.js
        val bridgeJs = try {
            assets.open("native_bridge.js").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            "console.error('Bridge JS not found');"
        }

        val htmlContent = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body { padding: 20px; font-family: sans-serif; }
                    .btn { display: block; width: 100%; padding: 15px; margin-bottom: 10px; background: #2196F3; color: white; border: none; border-radius: 8px; font-size: 16px; }
                    #log { background: #f0f0f0; padding: 10px; min-height: 100px; font-size: 12px; white-space: pre-wrap; }
                </style>
                <script>
                    // 注入 Bridge SDK
                    $bridgeJs
                </script>
            </head>
            <body>
                <h2>JSBridge Demo</h2>
                <button class="btn" onclick="testGetUserInfo()">1. Get User Info (Async)</button>
                <button class="btn" onclick="testShowToast()">2. Show Native Toast</button>
                
                <h3>Logs:</h3>
                <div id="log"></div>

                <script>
                    function log(msg) {
                        const el = document.getElementById('log');
                        el.innerHTML = msg + '\n' + el.innerHTML;
                    }

                    // 1. 调用 Native 方法 (Promise)
                    function testGetUserInfo() {
                        log("Calling getUserInfo...");
                        window.NativeBridge.call("getUserInfo", { id: 1001 })
                            .then(data => {
                                log("Success: " + JSON.stringify(data));
                                // 模拟业务后续操作
                                alert("Got User: " + data.name);
                            })
                            .catch(err => {
                                log("Error: " + err);
                            });
                    }

                    // 2. 调用无返回值方法
                    function testShowToast() {
                        window.NativeBridge.call("showToast", { message: "Toast from JS!" });
                    }

                    // 3. 监听 Native 事件
                    window.NativeBridge.register("onNativeClick", function(payload) {
                        log("Received Native Event: " + JSON.stringify(payload));
                    });
                </script>
            </body>
            </html>
        """.trimIndent()

        binding.webView.loadDataWithBaseURL(null, htmlContent, "text/html", "utf-8", null)
    }

    private fun setupNativeHandlers() {
        // 注册: 获取用户信息
        jsBridge.registerHandler("getUserInfo", object : JsBridge.NativeHandler {
            override fun handle(payload: JSONObject?, callback: (Any?, Boolean) -> Unit) {
                val userId = payload?.optInt("id")
                Toast.makeText(this@BridgeTestActivity, "JS requesting User: $userId", Toast.LENGTH_SHORT).show()

                // 模拟耗时操作 (2秒)
                binding.webView.postDelayed({
                    val userInfo = JSONObject()
                    userInfo.put("id", userId)
                    userInfo.put("name", "John Doe")
                    userInfo.put("role", "Admin")
                    
                    // 回调成功
                    callback(userInfo, true)
                }, 2000)
            }
        })

        // 注册: 显示 Toast
        jsBridge.registerHandler("showToast", object : JsBridge.NativeHandler {
            override fun handle(payload: JSONObject?, callback: (Any?, Boolean) -> Unit) {
                val msg = payload?.optString("message")
                Toast.makeText(this@BridgeTestActivity, msg, Toast.LENGTH_LONG).show()
                callback(null, true)
            }
        })
    }
}