package com.nexustools.genericui.web

actual object WebServiceWorkerClientBridge {
    private val messageListeners = mutableListOf<(String) -> Unit>()
    private var domListenerInstalled: Boolean = false
    private var lastRegisteredUrl: String? = null

    actual val isServiceWorkerSupported: Boolean
        get() = js(
            "typeof navigator !== 'undefined' && navigator !== null && 'serviceWorker' in navigator && typeof navigator.serviceWorker.register === 'function'"
        ) as Boolean

    actual fun isControlled(): Boolean {
        if (!isServiceWorkerSupported) return false
        return js("Boolean(navigator.serviceWorker && navigator.serviceWorker.controller)") as Boolean
    }

    actual fun getRegisteredScriptUrl(): String? {
        if (!isServiceWorkerSupported) return lastRegisteredUrl
        val url = js(
            "(navigator.serviceWorker && navigator.serviceWorker.controller && navigator.serviceWorker.controller.scriptURL) ? String(navigator.serviceWorker.controller.scriptURL) : null"
        ) as? String
        return url ?: lastRegisteredUrl
    }

    actual fun register(scriptUrl: String, onResult: ((Boolean, String?) -> Unit)?) {
        val cleanUrl = scriptUrl.trim().ifEmpty { "./serviceworker.js" }
        lastRegisteredUrl = cleanUrl
        if (!isServiceWorkerSupported) {
            onResult?.invoke(false, "ServiceWorker API unavailable")
            return
        }
        val sw: dynamic = js("navigator.serviceWorker")
        sw.register(cleanUrl).then(
            { _: dynamic ->
                onResult?.invoke(true, null)
                null
            },
            { err: dynamic ->
                val msg = (err?.message ?: err ?: "registration failed").toString()
                onResult?.invoke(false, msg)
                null
            }
        )
    }

    actual fun postMessage(payloadJson: String): Boolean {
        if (!isServiceWorkerSupported) return false
        val controller: dynamic = js("navigator.serviceWorker && navigator.serviceWorker.controller") ?: return false
        return try {
            controller.postMessage(payloadJson)
            true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun addMessageListener(listener: (String) -> Unit) {
        if (listener !in messageListeners) {
            messageListeners.add(listener)
        }
        ensureDomMessageListener()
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

    private fun ensureDomMessageListener() {
        if (domListenerInstalled || !isServiceWorkerSupported) return
        domListenerInstalled = true
        val sw: dynamic = js("navigator.serviceWorker")
        if (sw != null && js("typeof sw.addEventListener === 'function'") as Boolean) {
            sw.addEventListener("message") { ev: dynamic ->
                val raw = ev?.data
                val str = when {
                    raw == null -> ""
                    js("typeof raw === 'string'") as Boolean -> raw as String
                    else -> js("JSON.stringify(raw)") as String
                }
                dispatchSimulatedMessage(str)
            }
        }
    }
}
