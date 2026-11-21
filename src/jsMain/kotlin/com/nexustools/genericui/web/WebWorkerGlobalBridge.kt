package com.nexustools.genericui.web

actual object WebWorkerGlobalBridge {
    private val incomingHandlers = mutableListOf<(String) -> Unit>()
    private var pluginRegistered: Boolean = false

    actual val isWorkerGlobalScope: Boolean
        get() = js(
            "typeof self !== 'undefined' && typeof window === 'undefined' && typeof self.importScripts === 'function'"
        ) as Boolean

    actual fun hasServiceWorkerHost(): Boolean =
        js("typeof self !== 'undefined' && self !== null && typeof self.GenericUiServiceWorker === 'object' && self.GenericUiServiceWorker !== null") as Boolean

    actual fun getBuildHash(): String? {
        if (!hasServiceWorkerHost()) return null
        return js("self.GenericUiServiceWorker.buildHash ? String(self.GenericUiServiceWorker.buildHash) : null") as? String
    }

    actual fun getCacheName(): String? {
        if (!hasServiceWorkerHost()) return null
        return js("self.GenericUiServiceWorker.cacheName ? String(self.GenericUiServiceWorker.cacheName) : null") as? String
    }

    actual fun addIncomingMessageHandler(handler: (String) -> Unit) {
        if (handler !in incomingHandlers) {
            incomingHandlers.add(handler)
        }
        ensureHostPluginRegistered()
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
        val hasClients = js("typeof self !== 'undefined' && self.clients && typeof self.clients.matchAll === 'function'") as Boolean
        if (!hasClients) return false
        return try {
            val clientsApi: dynamic = js("self.clients")
            clientsApi.matchAll().then { list: dynamic ->
                val len = (list?.length as? Int) ?: 0
                for (i in 0 until len) {
                    val client: dynamic = list[i]
                    if (client != null) {
                        client.postMessage(payloadJson)
                    }
                }
                null
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun ensureHostPluginRegistered() {
        if (pluginRegistered || !hasServiceWorkerHost()) return
        pluginRegistered = true
        val host: dynamic = js("self.GenericUiServiceWorker")
        val callback: (dynamic) -> Unit = { event ->
            val raw = event?.data
            val str = when {
                raw == null -> ""
                js("typeof raw === 'string'") as Boolean -> raw as String
                else -> js("JSON.stringify(raw)") as String
            }
            dispatchSimulatedIncomingMessage(str)
        }
        val plugin: dynamic = js("({})")
        plugin.onMessage = callback
        host.registerPlugin(plugin)
    }
}
