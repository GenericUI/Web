package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.system.ScreenWakeLockNativeImpl
import com.nexustools.genericui.system.WakeLockKind

/**
 * Web implementation of [ScreenWakeLockNativeImpl] backed by the W3C Screen Wake Lock API
 * (`navigator.wakeLock.request("screen")`) when running in a browser, and deterministic
 * state tracking in headless environments.
 */
internal class WebScreenWakeLockNativeImpl : ScreenWakeLockNativeImpl {

    override var isDisposed: Boolean = false
        private set

    private var heldState: Boolean = false
    private var currentKind: WakeLockKind? = null

    override val isHeld: Boolean
        get() = !isDisposed && heldState

    override fun acquire(reason: String, kind: WakeLockKind) {
        if (isDisposed) return
        heldState = true
        currentKind = kind
        WebBrowserDomBridge.setScreenWakeLockEnabled(kind != WakeLockKind.PARTIAL_CPU)
    }

    override fun release() {
        if (!heldState && currentKind == null) return
        heldState = false
        currentKind = null
        WebBrowserDomBridge.setScreenWakeLockEnabled(false)
    }

    override fun dispose() {
        if (!isDisposed) {
            release()
            isDisposed = true
        }
    }
}
