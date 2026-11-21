package com.nexustools.genericui.web

import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceType
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WebServiceWorkerBridgeTest {

    @AfterTest
    fun tearDown() {
        WebBrowserDomBridge.clearPreloadedResources()
        WebServiceWorkerClientBridge.clearMessageListeners()
        WebWorkerGlobalBridge.clearIncomingMessageHandlers()
    }

    @Test
    fun `service worker bridges degrade safely in node test runtime and hierarchical gui app keys resolve`() {
        // In Node.js headless test runtime there is no navigator.serviceWorker or WorkerGlobalScope.
        assertFalse(WebServiceWorkerClientBridge.isControlled())
        assertFalse(WebWorkerGlobalBridge.isWorkerGlobalScope)
        assertFalse(WebWorkerGlobalBridge.hasServiceWorkerHost())

        val bytes = "hello-gui-app".encodeToByteArray()
        WebBrowserDomBridge.registerPreloadedResource("app/raw/hello.txt", "text/plain", bytes, "hello-gui-app")
        WebBrowserDomBridge.registerPreloadedResource("gui/raw/core.txt", "text/plain", "core".encodeToByteArray(), "core")

        val resolver = WebResourceResolverImpl()
        val appRes = ResourceID(0x7f070001, ResourceType.RAW, "hello", "raw/hello.txt")
        val guiRes = ResourceID(0x7e070001, ResourceType.RAW, "core", "gui/raw/core.txt")

        assertEquals("hello-gui-app", resolver.resolveString(appRes))
        assertEquals("core", resolver.resolveString(guiRes))
        assertTrue(resolver.resolveUrl(appRes).startsWith("data:text/plain;base64,"))
    }
}
