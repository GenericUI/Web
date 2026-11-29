package com.nexustools.genericui.web

import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceType
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webServiceWorkerBridgeSuite: JestSuiteNode = jestSuite("WebServiceWorkerBridgeTest") {
    afterEach {

        WebBrowserDomBridge.clearPreloadedResources()
        WebServiceWorkerClientBridge.clearMessageListeners()
        WebWorkerGlobalBridge.clearIncomingMessageHandlers()

    }


    it("service worker bridges degrade safely in node test runtime and hierarchical gui app keys resolve") {

        // In Node.js headless test runtime there is no navigator.serviceWorker or WorkerGlobalScope.
        expect(WebServiceWorkerClientBridge.isControlled()).toBe(false)
        expect(WebWorkerGlobalBridge.isWorkerGlobalScope).toBe(false)
        expect(WebWorkerGlobalBridge.hasServiceWorkerHost()).toBe(false)

        val bytes = "hello-gui-app".encodeToByteArray()
        WebBrowserDomBridge.registerPreloadedResource("app/raw/hello.txt", "text/plain", bytes, "hello-gui-app")
        WebBrowserDomBridge.registerPreloadedResource("gui/raw/core.txt", "text/plain", "core".encodeToByteArray(), "core")

        val resolver = WebResourceResolverImpl()
        val appRes = ResourceID(0x7f070001, ResourceType.RAW, "hello", "raw/hello.txt")
        val guiRes = ResourceID(0x7e070001, ResourceType.RAW, "core", "gui/raw/core.txt")

        expect(resolver.resolveString(appRes)).toEqual("hello-gui-app")
        expect(resolver.resolveString(guiRes)).toEqual("core")
        expect(resolver.resolveUrl(appRes).startsWith("data:text/plain;base64,")).toBe(true)

    }
}
