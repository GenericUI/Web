package com.nexustools.genericui.web

import com.nexustools.genericui.system.ClipboardService
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Web implementation of [ClipboardService] backed by the Async Clipboard API
 * (`navigator.clipboard.writeText` / `navigator.clipboard.readText`) in live browsers
 * with a synchronized in-memory text cache for synchronous and headless operations.
 */
internal class WebClipboardService : ClipboardService {

    override var isDisposed: Boolean = false
        private set

    override fun hasText(): Boolean {
        check(!isDisposed) { "WebClipboardService has been disposed." }
        return !getText().isNullOrEmpty()
    }

    override fun getText(): String? {
        check(!isDisposed) { "WebClipboardService has been disposed." }
        return WebBrowserDomBridge.cachedClipboardText
    }

    override fun setText(text: String) {
        check(!isDisposed) { "WebClipboardService has been disposed." }
        WebBrowserDomBridge.cachedClipboardText = text
        WebBrowserDomBridge.writeBrowserClipboardTextAsync(text) {}
    }

    override fun clear() {
        setText("")
    }

    override suspend fun getTextAsync(): String? {
        check(!isDisposed) { "WebClipboardService has been disposed." }
        if (!WebBrowserDomBridge.isBrowserEnvironment) {
            return WebBrowserDomBridge.cachedClipboardText
        }
        return suspendCancellableCoroutine { cont ->
            WebBrowserDomBridge.readBrowserClipboardTextAsync { resolved ->
                if (cont.isActive) {
                    val value = resolved ?: WebBrowserDomBridge.cachedClipboardText
                    if (resolved != null) {
                        WebBrowserDomBridge.cachedClipboardText = resolved
                    }
                    cont.resume(value)
                }
            }
        }
    }

    override suspend fun setTextAsync(text: String) {
        check(!isDisposed) { "WebClipboardService has been disposed." }
        WebBrowserDomBridge.cachedClipboardText = text
        if (!WebBrowserDomBridge.isBrowserEnvironment) return
        suspendCancellableCoroutine { cont ->
            WebBrowserDomBridge.writeBrowserClipboardTextAsync(text) {
                if (cont.isActive) {
                    cont.resume(Unit)
                }
            }
        }
    }

    override fun dispose() {
        isDisposed = true
    }
}
