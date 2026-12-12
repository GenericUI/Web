package com.nexustools.genericui.web

import com.nexustools.genericui.exception.UnsupportedBackendCapabilityException
import com.nexustools.genericui.util.SecureCredentialStore
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webSecureCredentialStoreSuite: JestSuiteNode = jestSuite("WebSecureCredentialStoreTest") {
    it("reports unavailable and throws UnsupportedBackendCapabilityException on WebNativeFactory") {
        val factory = WebNativeFactory()
        expect(factory.supportsSecureCredentialStore).toBe(false)

        val store = SecureCredentialStore("GenericUI.WebTest", factory = factory)
        expect(store.isAvailable).toBe(false)

        var threw = false
        try {
            store.get("api-key")
        } catch (_: UnsupportedBackendCapabilityException) {
            threw = true
        }
        expect(threw).toBe(true)
        store.dispose()
    }
}
