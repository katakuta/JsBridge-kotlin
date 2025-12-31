# 📱 Android Hybrid WebView Demo（自用）

> 一个原生 Android (Kotlin) 集成 WebView 的最小化测试壳，演示了 Native 与 H5 (Next.js) 的双向通信架构。

## 🧐 What is this?

- **Native**: Android (Kotlin)
- **H5**: Next.js @ 15
- **Goal**: "Native <-> WebView" 的生产级双向通信方案

## 🎯 Features

- ✅ **基础集成**: 简单的 WebView 容器与配置
- ✅ **双向通信 (JSBridge)**:
  - **Native -> H5**: 主动注入环境信息、调用 JS 方法
  - **H5 -> Native**: 基于 Promise 的异步调用 (RPC 风格)
- ✅ **混合导航**: Native TabBar + WebView 页面
- ✅ **UI 适配**: 沉浸式状态栏、SafeArea 注入

---

## 🚀 Quick Start

1.  **Clone** 项目到本地
2.  使用 **Android Studio** 打开项目
3.  等待 **Gradle Sync** 完成
4.  连接设备并 **Run** (`Shift + F10`)

---

## 🔍 Technical Details

### 1. 目录结构 (Directory Structure)

```text
/MyApplication/app/src/main/
├── assets/
│   └── native_bridge.js         # ⚡️ [Core] H5 侧 Bridge SDK 封装
├── java/com/example/myapplication/
│   ├── bridge/
│   │   └── JsBridge.kt          # ⚡️ [Core] Android 侧 Bridge 核心实现
│   ├── ui/theme/                # Compose/Theme 相关配置
│   ├── WebActivity.kt           # 🌐 WebView 容器 Activity
│   ├── HomeActivity.kt          # 🏠 原生首页
│   ├── MainActivity.kt          # 应用入口
│   └── ...
├── res/
│   ├── layout/                          # XML 布局文件
│   ├── font/                            # 字体资源 (Satoshi) 只是为了测试App侧指定字体的情况下、H5内是否可以不用再指定字体即可保持统一(结论是不行)
│   └── values/                          # 字符串、颜色、主题配置
└── AndroidManifest.xml                  # 应用清单文件
```

### 2. WebView 配置

**初始化**: `WebActivity.kt` -> `setupWebView()`

| 配置项                     | 值     | 说明                                            |
| :------------------------- | :----- | :---------------------------------------------- |
| `javaScriptEnabled`        | `true` | 必须开启，否则无法执行 JS                       |
| `javaScriptCanOpenWindows` | `true` | 允许 `window.open` 等弹窗行为，方便开发环境调试 |
| `usesCleartextTraffic`     | `true` | 允许 HTTP 明文请求 (开发环境必要)               |

**扩展能力**:

- **WebChromeClient**: 接管 `alert`, `confirm`, `prompt`
- **WebViewClient**:
  - `onPageFinished(view, url)`: 页面加载完成后，注入全局对象 `window.__APP_CONTEXT__` 并触发 `AppContextReady` 事件。

---

## 🌉 JSBridge Architecture

采用 **Message-Callback** 异步通信模型，支持 H5 以 `Promise` 方式调用 Native 能力。

- **H5 -> Native**: 通过 `window.AndroidBridge.postMessage(json)` 通道。JS 侧生成唯一 `callbackId` 并挂起 Promise，等待 Native 回调。
- **Native -> H5**: 通过 `webView.evaluateJavascript("window.NativeBridge._onNativeCallback(...)")` 执行 JS 方法，将结果写回。
  > 在 Web 页面加载时自动注入 App 环境信息（Token, Theme, AppVersion, SafeAreaInsets 等），确保 H5 侧接收到 App 端的环境信息。

### 1. 通信流程 (Sequence Diagram)

```mermaid
sequenceDiagram
    participant Web as Next.js (H5)
    participant SDK as native_bridge.js
    participant Android as Android (JsBridge.kt)
    participant Native as Native Handler

    Note over Web, Android: 🚀 1. H5 调用 Native
    Web->>SDK: call('getUserInfo', {id: 1})
    SDK->>SDK: 生成 callbackId, 挂起 Promise
    SDK->>Android: AndroidBridge.postMessage(JSON)

    Note over Android, Native: ⚙️ 2. Native 处理
    Android->>Android: 解析 JSON, 路由分发
    Android->>Native: Handler.handle(payload)
    Native-->>Native: 异步业务逻辑
    Native->>Android: callback(data, success)

    Note over Android, Web: ✅ 3. 回调结果
    Android->>SDK: eval("_onNativeCallback(JSON)")
    SDK->>SDK: 匹配 callbackId, Resolve Promise
    SDK->>Web: return Data
```

### 2. 协议规范 (Protocol)

#### 📤 Request (JS -> Native)

```jsonc
{
  "type": "getUserInfo", // 调用的功能名称
  "payload": { "id": 123 }, // 参数对象
  "callbackId": "cb_timestamp" // 唯一回调 ID
}
```

#### 📥 Response (Native -> JS)

```jsonc
{
  "callbackId": "cb_timestamp", // 对应请求 ID
  "status": "success",          // "success" | "fail"
  "data": { ... },              // 成功数据
  "error": "Error message"      // 失败原因
}
```

---

## 💻 Code Examples

### Android (Kotlin)

```kotlin
// 注册 Handler
jsBridge.registerHandler("getUserInfo", object : JsBridge.NativeHandler {
    override fun handle(payload: JSONObject?, callback: (Any?, Boolean) -> Unit) {
        // 模拟异步操作
        thread {
            Thread.sleep(500)
            val user = mapOf("name" to "Android User", "id" to payload?.optInt("id"))
            callback(user, true) // 回调成功
        }
    }
})
```

### H5 (TypeScript)

```typescript
// 调用封装
async function getUser() {
  try {
    const user = await window.NativeBridge.call("getUserInfo", { id: 1001 });
    console.log("User:", user.name);
  } catch (err) {
    console.error("Bridge Error:", err);
  }
}
```

---

## 📚 API Reference

| Method          | Type   | Payload               | Response             |
| :-------------- | :----- | :-------------------- | :------------------- |
| **getUserInfo** | `POST` | `{ id: number }`      | `{ id, name, role }` |
| **showToast**   | `POST` | `{ message: string }` | `void`               |

> 对接指南参考 `GUIDE.md`
