package com.nexustools.genericui.web

/**
 * Multiplatform browser-window client bridge for interacting with GenericUI's unified
 * root Service Worker (`./serviceworker.js`), sending structured `postMessage` payloads,
 * listening for worker broadcasts, and gracefully functioning in headless Node test runs.
 */
expect object WebServiceWorkerClientBridge {
    val isServiceWorkerSupported: Boolean

    fun isControlled(): Boolean
    fun getRegisteredScriptUrl(): String?
    fun register(scriptUrl: String = "./serviceworker.js", onResult: ((Boolean, String?) -> Unit)? = null)
    fun postMessage(payloadJson: String): Boolean
    fun addMessageListener(listener: (String) -> Unit)
    fun removeMessageListener(listener: (String) -> Unit)
    fun clearMessageListeners()
}
