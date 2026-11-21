package com.nexustools.genericui.web

/**
 * Multiplatform Service Worker / Dedicated Worker global-scope bridge allowing Kotlin/Wasm or
 * JS extensions running inside `./serviceworker.js` or a companion worker context to register
 * handlers with `self.GenericUiServiceWorker` and broadcast events back to controlled pages.
 */
expect object WebWorkerGlobalBridge {
    val isWorkerGlobalScope: Boolean

    fun hasServiceWorkerHost(): Boolean
    fun getBuildHash(): String?
    fun getCacheName(): String?
    fun addIncomingMessageHandler(handler: (String) -> Unit)
    fun removeIncomingMessageHandler(handler: (String) -> Unit)
    fun clearIncomingMessageHandlers()
    fun broadcastToClients(payloadJson: String): Boolean
}
