@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.nexustools.genericui.web

@JsFun("() => typeof self !== 'undefined' && typeof window === 'undefined' && typeof self.importScripts === 'function'")
private external fun wasmIsWorkerGlobalScope(): Boolean

@JsFun("() => typeof self !== 'undefined' && self !== null && typeof self.GenericUiServiceWorker === 'object' && self.GenericUiServiceWorker !== null")
private external fun wasmHasSwHost(): Boolean

@JsFun("() => (typeof self !== 'undefined' && self.GenericUiServiceWorker && self.GenericUiServiceWorker.buildHash) ? String(self.GenericUiServiceWorker.buildHash) : ''")
private external fun wasmSwHostBuildHash(): String

@JsFun("() => (typeof self !== 'undefined' && self.GenericUiServiceWorker && self.GenericUiServiceWorker.cacheName) ? String(self.GenericUiServiceWorker.cacheName) : ''")
private external fun wasmSwHostCacheName(): String

@JsFun("(onMsg) => { if (typeof self !== 'undefined' && self.GenericUiServiceWorker && typeof self.GenericUiServiceWorker.registerPlugin === 'function') { self.GenericUiServiceWorker.registerPlugin({ onMessage: (ev) => { const d = ev && ev.data; onMsg(d == null ? '' : (typeof d === 'string' ? d : JSON.stringify(d))); } }); } }")
private external fun wasmSwHostRegisterMessagePlugin(onMsg: (String) -> Unit)

@JsFun("(payload) => { try { if (typeof self === 'undefined' || !self.clients || typeof self.clients.matchAll !== 'function') return false; self.clients.matchAll().then((list) => { if (!list) return; for (let i = 0; i < list.length; i++) { if (list[i]) list[i].postMessage(payload); } }); return true; } catch (_e) { return false; } }")
private external fun wasmSwHostBroadcast(payload: String): Boolean

actual object WebWorkerGlobalBridge {
    private val incomingHandlers = mutableListOf<(String) -> Unit>()
    private var pluginRegistered: Boolean = false

    actual val isWorkerGlobalScope: Boolean
        get() = wasmIsWorkerGlobalScope()

    actual fun hasServiceWorkerHost(): Boolean = wasmHasSwHost()

    actual fun getBuildHash(): String? = wasmSwHostBuildHash().takeIf { it.isNotEmpty() }

    actual fun getCacheName(): String? = wasmSwHostCacheName().takeIf { it.isNotEmpty() }

    actual fun addIncomingMessageHandler(handler: (String) -> Unit) {
        if (handler !in incomingHandlers) {
            incomingHandlers.add(handler)
        }
        if (!pluginRegistered && hasServiceWorkerHost()) {
            pluginRegistered = true
            wasmSwHostRegisterMessagePlugin { msg -> dispatchSimulatedIncomingMessage(msg) }
        }
    }

    actual fun removeIncomingMessageHandler(handler: (String) -> Unit) {
        incomingHandlers.remove(handler)
    }

    actual fun clearIncomingMessageHandlers() {
        incomingHandlers.clear()
    }

    internal fun dispatchSimulatedIncomingMessage(payloadJson: String) {
        for (h in incomingHandlers.toList()) {
            h(payloadJson)
        }
    }

    actual fun broadcastToClients(payloadJson: String): Boolean {
        if (!isWorkerGlobalScope) return false
        return wasmSwHostBroadcast(payloadJson)
    }
}
