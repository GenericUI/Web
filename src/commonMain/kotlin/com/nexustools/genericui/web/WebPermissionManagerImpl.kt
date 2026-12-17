package com.nexustools.genericui.web

import com.nexustools.genericui.enums.system.PermissionStatus
import com.nexustools.genericui.nativeimpl.system.PermissionManagerNativeImpl
import com.nexustools.genericui.permission.PermissionId

/**
 * Web `navigator.permissions` and `Notification.permission` implementation of
 * [PermissionManagerNativeImpl].
 */
internal class WebPermissionManagerImpl : PermissionManagerNativeImpl {
    override var isDisposed: Boolean = false
        private set

    private val cachedStatuses = mutableMapOf<PermissionId, PermissionStatus>()
    private val queriedDescriptors = mutableSetOf<PermissionId>()
    private val overrideStatuses = mutableMapOf<PermissionId, PermissionStatus>()

    fun setPermissionOverride(permission: PermissionId, status: PermissionStatus?) {
        check(!isDisposed) { "WebPermissionManagerImpl has been disposed." }
        if (status == null) {
            overrideStatuses.remove(permission)
        } else {
            overrideStatuses[permission] = status
        }
    }

    fun resetForTests() {
        cachedStatuses.clear()
        queriedDescriptors.clear()
        overrideStatuses.clear()
    }

    override fun checkPermission(permission: PermissionId): PermissionStatus {
        check(!isDisposed) { "WebPermissionManagerImpl has been disposed." }
        overrideStatuses[permission]?.let { return it }

        val descriptorName = descriptorNameFor(permission)
            ?: return PermissionStatus.NOT_APPLICABLE

        if (canonicalPermissionKey(permission) == "notifications") {
            cachedStatuses[permission]?.let { return it }
            val notifPerm = WebBrowserDomBridge.getBrowserNotificationPermission()
            if (notifPerm != "unsupported") {
                return mapBrowserPermissionState(notifPerm)
            }
            if (!WebBrowserDomBridge.hasNavigatorPermissionsApi) {
                return PermissionStatus.NOT_APPLICABLE
            }
            ensureAsyncPermissionQuery(permission, descriptorName)
            return PermissionStatus.PROMPT_REQUIRED
        }

        cachedStatuses[permission]?.let { return it }
        if (!WebBrowserDomBridge.hasNavigatorPermissionsApi) {
            return PermissionStatus.NOT_APPLICABLE
        }
        ensureAsyncPermissionQuery(permission, descriptorName)
        return PermissionStatus.PROMPT_REQUIRED
    }

    override fun requestPermission(permission: PermissionId, onResult: (PermissionStatus) -> Unit) {
        check(!isDisposed) { "WebPermissionManagerImpl has been disposed." }
        overrideStatuses[permission]?.let {
            onResult(it)
            return
        }

        val descriptorName = descriptorNameFor(permission)
        if (descriptorName == null) {
            onResult(PermissionStatus.NOT_APPLICABLE)
            return
        }

        when (canonicalPermissionKey(permission)) {
            "notifications" -> {
                if (!WebBrowserDomBridge.isBrowserNotificationSupported()) {
                    onResult(PermissionStatus.NOT_APPLICABLE)
                    return
                }
                WebBrowserDomBridge.requestBrowserNotificationPermission { raw ->
                    val mapped = mapBrowserPermissionState(raw)
                    cachedStatuses[permission] = mapped
                    onResult(mapped)
                }
            }

            "camera",
            "microphone" -> {
                if (!WebBrowserDomBridge.isBrowserEnvironment) {
                    onResult(PermissionStatus.NOT_APPLICABLE)
                    return
                }
                val wantVideo = canonicalPermissionKey(permission) == "camera"
                val wantAudio = canonicalPermissionKey(permission) == "microphone"
                if (WebBrowserDomBridge.hasNavigatorPermissionsApi) {
                    WebBrowserDomBridge.queryNavigatorPermission(descriptorName) { queried ->
                        val mappedQuery = mapBrowserPermissionState(queried)
                        if (mappedQuery == PermissionStatus.GRANTED || mappedQuery == PermissionStatus.DENIED) {
                            cachedStatuses[permission] = mappedQuery
                            onResult(mappedQuery)
                        } else {
                            WebBrowserDomBridge.requestMediaDevicePermission(video = wantVideo, audio = wantAudio) { raw ->
                                val resolved = mapBrowserPermissionState(raw)
                                cachedStatuses[permission] = resolved
                                onResult(resolved)
                            }
                        }
                    }
                } else {
                    WebBrowserDomBridge.requestMediaDevicePermission(video = wantVideo, audio = wantAudio) { raw ->
                        val resolved = mapBrowserPermissionState(raw)
                        cachedStatuses[permission] = resolved
                        onResult(resolved)
                    }
                }
            }

            "location" -> {
                if (!WebBrowserDomBridge.isBrowserEnvironment) {
                    onResult(PermissionStatus.NOT_APPLICABLE)
                    return
                }
                if (WebBrowserDomBridge.hasNavigatorPermissionsApi) {
                    WebBrowserDomBridge.queryNavigatorPermission(descriptorName) { queried ->
                        val mappedQuery = mapBrowserPermissionState(queried)
                        if (mappedQuery == PermissionStatus.GRANTED || mappedQuery == PermissionStatus.DENIED) {
                            cachedStatuses[permission] = mappedQuery
                            onResult(mappedQuery)
                        } else {
                            WebBrowserDomBridge.requestGeolocationPermission { raw ->
                                val resolved = mapBrowserPermissionState(raw)
                                cachedStatuses[permission] = resolved
                                onResult(resolved)
                            }
                        }
                    }
                } else {
                    WebBrowserDomBridge.requestGeolocationPermission { raw ->
                        val resolved = mapBrowserPermissionState(raw)
                        cachedStatuses[permission] = resolved
                        onResult(resolved)
                    }
                }
            }

            else -> onResult(PermissionStatus.NOT_APPLICABLE)
        }
    }

    override fun dispose() {
        isDisposed = true
        cachedStatuses.clear()
        queriedDescriptors.clear()
        overrideStatuses.clear()
    }

    private fun ensureAsyncPermissionQuery(permission: PermissionId, descriptorName: String) {
        if (!queriedDescriptors.add(permission)) return
        WebBrowserDomBridge.queryNavigatorPermission(descriptorName) { rawState ->
            if (!isDisposed) {
                cachedStatuses[permission] = mapBrowserPermissionState(rawState)
            }
        }
    }

    companion object {
        private fun canonicalPermissionKey(permission: PermissionId): String =
            when (val normalized = permission.id.trim().lowercase()) {
                "read_media_storage" -> PermissionId.STORAGE_READ.id
                "write_media_storage" -> PermissionId.STORAGE_WRITE.id
                else -> normalized
            }

        fun descriptorNameFor(permission: PermissionId): String? = when (canonicalPermissionKey(permission)) {
            "notifications" -> "notifications"
            "camera" -> "camera"
            "microphone" -> "microphone"
            "location" -> "geolocation"
            PermissionId.SYSTEM_TRAY.id,
            PermissionId.STORAGE_READ.id,
            PermissionId.STORAGE_WRITE.id -> null
            else -> null
        }

        fun mapBrowserPermissionState(rawState: String?): PermissionStatus =
            when (rawState?.trim()?.lowercase()) {
                "granted" -> PermissionStatus.GRANTED
                "denied" -> PermissionStatus.DENIED
                "prompt", "default" -> PermissionStatus.PROMPT_REQUIRED
                else -> PermissionStatus.NOT_APPLICABLE
            }
    }
}
