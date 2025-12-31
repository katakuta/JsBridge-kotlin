package com.example.myapplication.bridge

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONObject

/**
 * JSBridge 核心交互类
 */
class JsBridge(private val webView: WebView) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val handlers = mutableMapOf<String, NativeHandler>()

    init {
        // 注册给 JS 的对象名
        webView.addJavascriptInterface(this, "AndroidBridge")
    }

    /**
     * 注册 Native 能力处理方法
     */
    fun registerHandler(type: String, handler: NativeHandler) {
        handlers[type] = handler
    }

    /**
     * JS 调用的入口
     * Message 格式: { type: "getUserInfo", payload: {...}, callbackId: "cb_123" }
     */
    @JavascriptInterface
    fun postMessage(messageJson: String) {
        // 切换到主线程执行
        mainHandler.post {
            handleMessage(messageJson)
        }
    }
    
    @JavascriptInterface
    fun onJsReady() {
        mainHandler.post {
             // 可以在这里做一些初始化后的通知
        }
    }

    private fun handleMessage(json: String) {
        try {
            val jsonObject = JSONObject(json)
            val type = jsonObject.optString("type")
            val payload = jsonObject.optJSONObject("payload")
            val callbackId = jsonObject.optString("callbackId")

            val handler = handlers[type]
            if (handler != null) {
                // 执行 Native 逻辑
                handler.handle(payload) { resultData, isSuccess ->
                    // 回调 JS
                    sendResponse(callbackId, isSuccess, resultData)
                }
            } else {
                sendResponse(callbackId, false, null, "No handler for type: $type")
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 回调 JS
     * Response 格式: { callbackId: "cb_123", status: "success", data: {...}, error: "msg" }
     */
    private fun sendResponse(callbackId: String, isSuccess: Boolean, data: Any?, errorMessage: String? = null) {
        if (callbackId.isEmpty()) return

        val response = JSONObject()
        response.put("callbackId", callbackId)
        response.put("status", if (isSuccess) "success" else "fail")
        if (isSuccess) {
            response.put("data", data)
        } else {
            response.put("error", errorMessage)
        }

        val script = "window.NativeBridge._onNativeCallback('${response.toString()}')"
        webView.evaluateJavascript(script, null)
    }
    
    /**
     * Native 主动发送事件给 JS
     */
    fun sendEvent(type: String, payload: Any?) {
        val event = JSONObject()
        event.put("type", type)
        event.put("payload", payload)
        
        val script = "window.NativeBridge._onNativeEvent('${event.toString()}')"
        webView.evaluateJavascript(script, null)
    }

    interface NativeHandler {
        /**
         * @param payload JS 传来的数据
         * @param callback Native 处理完后的回调 (result, isSuccess)
         */
        fun handle(payload: JSONObject?, callback: (Any?, Boolean) -> Unit)
    }
}