# Android Hybrid Bridge Integration Guide

**Version**: 1.0.0 | **Target**: Android & Frontend Developers

---

## 1. Context (Why & What)

为了结合 **Android 原生的高性能/能力** 与 **Next.js H5 的动态灵活性**，本项目构建了一套轻量级 Hybrid 架构。

- **Core Mechanism**: 基于 `WebView` 的 `addJavascriptInterface` (Native -> JS) 和 `evaluateJavascript` (JS -> Native) 实现双向通信。
- **Protocol**: 采用 **Message-Callback** 异步 RPC 模型，H5 端通过 Promise 调用 Native 能力。

---

## 2. Architecture (How)

### 2.1 Workflow

```mermaid
  sequenceDiagram
    participant H5 as H5 Page (Next.js)
    participant SDK as NativeBridge.js
    participant Android as Android WebActivity
    participant Bridge as JsBridge.kt

    Note over H5, SDK: 1. 发起调用
    H5->>SDK: NativeBridge.call('getUserInfo', { id: 1001 })
    activate SDK
    SDK-->>SDK: 生成 callbackId: "cb_1_1735600000"
    SDK-->>SDK: 存储 Promise resolve/reject

    Note over SDK, Bridge: 2. 传输消息
    SDK->>Bridge: window.AndroidBridge.postMessage(JSON)
    deactivate SDK

    activate Bridge
    Bridge->>Bridge: 切换至 Main Looper
    Bridge->>Android: handleMessage() -> 查找 Handler

    Note over Android: 3. 执行原生逻辑
    activate Android
    Android-->>Android: 执行业务逻辑 (如查询DB/网络)
    Android-->>Bridge: callback(data, true)
    deactivate Android

    Note over Bridge, SDK: 4. 返回结果
    Bridge->>SDK: eval("window.NativeBridge._onNativeCallback(JSON)")
    deactivate Bridge

    activate SDK
    SDK-->>SDK: 解析 JSON, 匹配 callbackId
    SDK-->>H5: Promise.resolve(data)
    deactivate SDK

    Note over H5: 5. 更新 UI
```

### 2.2 Core Components

#### 🤖 Android Core: `JsBridge.kt`

- **File Path**: [JsBridge.kt](file:///Users/mac/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/myapplication/bridge/JsBridge.kt)
- **Description**: Native 端的核心通信中枢。
- **Key Responsibilities**:
  1.  **Interface Injection**: 通过 `addJavascriptInterface(this, "AndroidBridge")` 将自身暴露给 JS 环境。
  2.  **Message Dispatch**: 在 `postMessage` 中接收 JS 消息，解析 JSON，并根据 `type` 分发给对应的 `NativeHandler`。
  3.  **Thread Management**: 确保 Native 逻辑和回调都在主线程 (`Main Looper`) 执行。
  4.  **Response Handling**: 使用 `evaluateJavascript` 执行 JS 回调函数 `_onNativeCallback`，将结果回传给 H5。

#### 🌐 Web Core: `native_bridge.js`

- **File Path**: [native_bridge.js](file:///Users/mac/AndroidStudioProjects/MyApplication/app/src/main/assets/native_bridge.js)
- **Description**: H5 端的 JS SDK（通常在 WebView 加载时自动注入）。
- **Key Responsibilities**:
  1.  **Global Namespace**: 初始化并挂载全局对象 `window.NativeBridge`。
  2.  **Promise Wrapper**: 将异步的 callback 模式封装为标准的 `Promise`，使前端可以使用 `await` 调用。
  3.  **Callback Management**: 维护 `callbacks` 对象池，生成唯一 `callbackId`，在收到 Native 回包时找到对应的 `resolve/reject` 函数。
  4.  **Protocol Adaptation**: 负责将前端参数序列化为 JSON 字符串，并调用底层的 `window.AndroidBridge.postMessage`。

---

## 3. For Android Developer

### 3.1 核心类与初始化

- **Core Class**: `com.example.myapplication.bridge.JsBridge`
- **Entry Point**: `WebActivity.kt`

在 `WebView` 初始化时接入 Bridge：

```kotlin
// WebActivity.kt
private lateinit var jsBridge: JsBridge

private fun setupWebView() {
    val webView = binding.webView
    // 1. 开启 JS
    webView.settings.javaScriptEnabled = true

    // 2. 初始化 Bridge (自动注入 "AndroidBridge" 对象)
    jsBridge = JsBridge(webView)

    // 3. 注册业务 Handler
    setupBridgeHandlers()
}
```

### 3.2 扩展 Native 能力 (Register Handler)

使用 `registerHandler` 注册供 H5 调用的方法：

```kotlin
jsBridge.registerHandler("getUserInfo", object : JsBridge.NativeHandler {
    override fun handle(payload: JSONObject?, callback: (Any?, Boolean) -> Unit) {
        // payload: H5 传来的参数 { "id": 123 }
        val userId = payload?.optInt("id")

        // 模拟异步操作
        thread {
            // ... 业务逻辑 ...
            val result = JSONObject().apply {
                put("id", userId)
                put("name", "Android User")
            }

            // 回调 H5: callback(数据, 是否成功)
            callback(result, true)
        }
    }
})
```

### 3.3 注入 AppContext (Environment Info)

在页面加载完成时 (`onPageFinished`)，主动注入环境信息：

```kotlin
webView.webViewClient = object : WebViewClient() {
    override fun onPageFinished(view: WebView?, url: String?) {
        val script = """
            window.__APP_CONTEXT__ = {
                token: 'user-token-123',
                theme: 'light',
                safeArea: { top: 56, bottom: 0 },
                platform: 'android'
            };
            window.dispatchEvent(new Event('AppContextReady'));
        """.trimIndent()
        view?.evaluateJavascript(script, null)
    }
}
```

---

## 4. For Frontend Developer

### 4.1 接入环境信息 (AppContext)

App 会在 `window` 对象上挂载 `__APP_CONTEXT__`，并触发 `AppContextReady` 事件。建议在应用入口处监听：

```typescript
// hooks/useAppContext.ts
useEffect(() => {
  const initContext = () => {
    if (window.__APP_CONTEXT__) {
      console.log("App Token:", window.__APP_CONTEXT__.token);
      // Update global store...
    }
  };

  if (window.__APP_CONTEXT__) {
    initContext();
  } else {
    window.addEventListener("AppContextReady", initContext);
  }
  return () => window.removeEventListener("AppContextReady", initContext);
}, []);
```

### 4.2 调用 Native 能力 (Call Bridge)

Native 能力封装在 `window.NativeBridge` 对象下。建议封装一层 TypeScript SDK。

**调用示例**:

```typescript
// api/bridge.ts
export function callNative<T>(method: string, params: object = {}): Promise<T> {
  return new Promise((resolve, reject) => {
    if (window.NativeBridge) {
      window.NativeBridge.call(method, params)
        .then((res: any) => resolve(res as T))
        .catch(reject);
    } else {
      console.warn("Bridge not found, mocking response...");
      // Dev mode mock logic
      resolve({} as T);
    }
  });
}

// Usage
const getUser = async () => {
  try {
    const user = await callNative<{ name: string }>("getUserInfo", { id: 1001 });
    console.log(user.name);
  } catch (err) {
    console.error(err);
  }
};
```

---

## 5. API Reference

### 通用协议

- **Request**: `{ type: string, payload: object, callbackId: string }`
- **Response**: `{ callbackId: string, status: "success"|"fail", data: object, error: string }`

### 已有接口列表

| Method          | Type | Payload (JS -> Native) | Response (Native -> JS) | 说明           |
| :-------------- | :--- | :--------------------- | :---------------------- | :------------- |
| **getUserInfo** | POST | `{ id: number }`       | `{ id, name, role }`    | 获取用户信息   |
| **showToast**   | POST | `{ message: string }`  | `null`                  | 显示原生 Toast |
