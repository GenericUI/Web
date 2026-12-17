package com.nexustools.genericui.web

import com.nexustools.genericui.exception.SystemTrayUnsupportedException
import com.nexustools.genericui.nativeimpl.shell.ContextMenuNativeImpl
import com.nexustools.genericui.nativeimpl.system.SystemTrayNativeImpl

/**
 * Web implementation of [SystemTrayNativeImpl] (updates PWA app badge via `navigator.setAppBadge`
 * when available, and fails fast with [SystemTrayUnsupportedException] on unsupported tray
 * mutators or when app badging is unavailable).
 */
internal class WebSystemTrayImpl : SystemTrayNativeImpl {
    override val isSupported: Boolean = false
    override var isDisposed: Boolean = false
        private set

    override fun setIcon(iconPathOrUrl: String?) {
        throw SystemTrayUnsupportedException("Web")
    }

    override fun setMacosIcon(iconPathOrUrl: String?) {
        throw SystemTrayUnsupportedException("Web")
    }

    override fun setTooltip(tooltip: String?) {
        throw SystemTrayUnsupportedException("Web")
    }

    override fun setBadgeText(badge: String?) {
        if (isDisposed || !WebBrowserDomBridge.setAppBadge(badge)) {
            throw SystemTrayUnsupportedException("Web")
        }
    }

    override fun setContextMenu(menuImpl: ContextMenuNativeImpl<*>?) {
        throw SystemTrayUnsupportedException("Web")
    }

    override fun setOnTrayIconClicked(listener: (() -> Unit)?) {
        throw SystemTrayUnsupportedException("Web")
    }

    override fun dispose() {
        isDisposed = true
    }
}
