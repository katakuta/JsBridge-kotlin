// NativeBridge.js
(function () {
    if (window.NativeBridge) {
        return;
    }

    const callbacks = {};
    let uniqueId = 1;

    // 1. 发送消息给 Native
    function postMessage(type, payload) {
        return new Promise((resolve, reject) => {
            const callbackId = `cb_${uniqueId++}_${new Date().getTime()}`;
            callbacks[callbackId] = { resolve, reject };

            const message = JSON.stringify({
                type: type,
                payload: payload || {},
                callbackId: callbackId
            });

            if (window.AndroidBridge && window.AndroidBridge.postMessage) {
                // 调用 Android 注入的接口
                window.AndroidBridge.postMessage(message);
            } else {
                console.error("NativeBridge: AndroidBridge not found");
                reject("NativeBridge not found");
            }
        });
    }

    // 2. Native 回调 JS (处理 Response)
    function onNativeCallback(responseJson) {
        console.log("NativeBridge: Received callback", responseJson);
        try {
            const response = JSON.parse(responseJson);
            const { callbackId, status, data, error } = response;
            
            const callback = callbacks[callbackId];
            if (callback) {
                if (status === 'success') {
                    callback.resolve(data);
                } else {
                    callback.reject(error || 'Unknown Error');
                }
                delete callbacks[callbackId];
            }
        } catch (e) {
            console.error("NativeBridge: Failed to parse native callback", e);
        }
    }
    
    // 3. Native 主动调用 JS (处理 Event)
    const eventHandlers = {};
    
    function registerHandler(type, handler) {
        eventHandlers[type] = handler;
    }
    
    function onNativeEvent(eventJson) {
        console.log("NativeBridge: Received event", eventJson);
        try {
            const event = JSON.parse(eventJson);
            const { type, payload } = event;
            const handler = eventHandlers[type];
            if (handler) {
                // 如果需要支持 JS 给 Native 返回值，这里也可以改造
                handler(payload);
            }
        } catch (e) {
             console.error("NativeBridge: Failed to parse native event", e);
        }
    }

    // 暴露全局对象
    window.NativeBridge = {
        call: postMessage,
        register: registerHandler,
        // 供 Native 调用的内部方法
        _onNativeCallback: onNativeCallback,
        _onNativeEvent: onNativeEvent
    };
    
    // 通知 Native，JS 环境已就绪
    if (window.AndroidBridge && window.AndroidBridge.onJsReady) {
        window.AndroidBridge.onJsReady();
    }
    
    console.log("NativeBridge: Initialized");

})();