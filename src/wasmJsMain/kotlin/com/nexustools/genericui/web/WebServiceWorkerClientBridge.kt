@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.nexustools.genericui.web

@JsFun("() => typeof navigator !== 'undefined' && navigator !== null && 'serviceWorker' in navigator && typeof navigator.serviceWorker.register === 'function'")
private external fun wasmSwSupported(): Boolean

@JsFun("() => typeof navigator !== 'undefined' && navigator !== null && navigator.serviceWorker && navigator.serviceWorker.controller ? true : false")
private external fun wasmSwControlled(): Boolean

@JsFun("() => (typeof navigator !== 'undefined' && navigator !== null && navigator.serviceWorker && navigator.serviceWorker.controller && navigator.serviceWorker.controller.scriptURL) ? String(navigator.serviceWorker.controller.scriptURL) : ''")
private external fun wasmSwScriptUrl(): String

@JsFun("(scriptUrl, onDone) => { if (typeof navigator === 'undefined' || !navigator.serviceWorker || typeof navigator.serviceWorker.register !== 'function') { onDone(false, 'ServiceWorker API unavailable'); return; } navigator.serviceWorker.register(scriptUrl).then(() => onDone(true, ''), (err) => onDone(false, String((err && err.message) || err || 'registration failed'))); }")
private external fun wasmSwRegister(scriptUrl: String, onDone: (Boolean, String) -> Unit)

@JsFun("(payload) => { try { const c = typeof navigator !== 'undefined' && navigator.serviceWorker && navigator.serviceWorker.controller; if (!c) return false; c.postMessage(payload); return true; } catch (_e) { return false; } }")
private external fun wasmSwPostMessage(payload: String): Boolean

@JsFun("(onMsg) => { if (typeof navigator !== 'undefined' && navigator.serviceWorker && typeof navigator.serviceWorker.addEventListener === 'function') { navigator.serviceWorker.addEventListener('message', (ev) => { const d = ev && ev.data; onMsg(d == null ? '' : (typeof d === 'string' ? d : JSON.stringify(d))); }); } }")
private external fun wasmSwListenMessages(onMsg: (String) -> Unit)

actual object WebServiceWorkerClientBridge {
    private val messageListeners = mutableListOf<(String) -> Unit>()
    private var domListenerInstalled: Boolean = false
    private var lastRegisteredUrl: String? = null

    actual val isServiceWorkerSupported: Boolean
        get() = wasmSwSupported()

    actual fun isControlled(): Boolean = wasmSwControlled()

    actual fun getRegisteredScriptUrl(): String? =
        wasmSwScriptUrl().takeIf { it.isNotEmpty() } ?: lastRegisteredUrl

    actual fun register(scriptUrl: String, onResult: ((Boolean, String?) -> Unit)?) {
        val cleanUrl = scriptUrl.trim().ifEmpty { "./serviceworker.js" }
        lastRegisteredUrl = cleanUrl
        wasmSwRegister(cleanUrl) { ok, errMsg ->
            onResult?.invoke(ok, errMsg.takeIf { it.isNotEmpty() })
        }
    }

    actual fun postMessage(payloadJson: String): Boolean = wasmSwPostMessage(payloadJson)

    actual fun addMessageListener(listener: (String) -> Unit) {
        if (listener !in messageListeners) {
            messageListeners.add(listener)
        }
        if (!domListenerInstalled && isServiceWorkerSupported) {
            domListenerInstalled = true
            wasmSwListenMessages { msg -> dispatchSimulatedMessage(msg) }
        }
    }

    actual fun removeMessageListener(listener: (String) -> Unit) {
        messageListeners.remove(listener)
    }

    actual fun clearMessageListeners() {
        messageListeners.clear()
    }

    internal fun dispatchSimulatedMessage(payloadJson: String) {
        for (l in messageListeners.toList()) {
            l(payloadJson)
        }
    }
}
