package com.nexustools.genericui.web

import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.image.ImageColorSpace
import com.nexustools.genericui.image.PixelFormat
import com.nexustools.genericui.res.DataUrlCodec
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.util.db.DatabaseColumnType
import com.nexustools.genericui.util.db.DatabaseRecord
import com.nexustools.genericui.util.db.DatabaseTableSchema
import com.nexustools.genericui.util.db.DatabaseValue
import com.nexustools.knode.buffer.KNodeBuffer

/**
 * Multiplatform bridge synchronizing [WebDomElement] nodes and events with the live browser DOM
 * (`window.document`) when running in a browser environment, while remaining a safe no-op in
 * headless Node/Wasm unit test environments.
 */
expect object WebBrowserDomBridge {
    val isBrowserEnvironment: Boolean

    fun createPeer(element: WebDomElement)
    fun bindApplicationRoot(element: WebDomElement)
    fun syncElementTree(element: WebDomElement)

    fun syncId(element: WebDomElement, id: String)
    fun syncClassName(element: WebDomElement, className: String = element.getEffectiveDomClassName())
    fun syncStyle(element: WebDomElement, property: String, value: String?, important: Boolean = false)
    fun clearStyles(element: WebDomElement)
    fun syncAttribute(element: WebDomElement, name: String, value: String?)
    fun syncTextContent(element: WebDomElement, text: String)
    fun syncInnerHTML(element: WebDomElement, html: String)
    fun syncValue(element: WebDomElement, value: String)
    fun syncChecked(element: WebDomElement, checked: Boolean)
    fun syncDisabled(element: WebDomElement, disabled: Boolean)
    fun syncReadOnly(element: WebDomElement, readOnly: Boolean)
    fun syncMultiple(element: WebDomElement, multiple: Boolean)
    fun syncDirectory(element: WebDomElement, directory: Boolean)
    fun syncAccept(element: WebDomElement, accept: String)
    fun syncScrollTop(element: WebDomElement, scrollTop: Double)
    fun syncScrollLeft(element: WebDomElement, scrollLeft: Double)
    fun scrollTo(element: WebDomElement, x: Int, y: Int, smooth: Boolean = false)
    fun getScrollLeft(element: WebDomElement, fallback: Int): Int
    fun getScrollTop(element: WebDomElement, fallback: Int): Int
    fun getScrollWidth(element: WebDomElement, fallback: Int): Int
    fun getScrollHeight(element: WebDomElement, fallback: Int): Int

    fun appendChild(parent: WebDomElement, child: WebDomElement)
    fun insertChildAt(parent: WebDomElement, index: Int, child: WebDomElement)
    fun removeChild(parent: WebDomElement, child: WebDomElement)
    fun clearChildren(parent: WebDomElement)

    fun getClientWidth(element: WebDomElement, fallback: Int): Int
    fun getClientHeight(element: WebDomElement, fallback: Int): Int
    fun getOffsetLeft(element: WebDomElement, fallback: Int): Int
    fun getOffsetTop(element: WebDomElement, fallback: Int): Int
    fun getViewportWidth(fallback: Int): Int
    fun getViewportHeight(fallback: Int): Int

    fun setDocumentTitle(title: String)
    fun setDocumentTheme(theme: String)
    fun syncBootstrapTheme(themeCssValue: String)
    fun addStyleSheetLink(id: String, href: String)
    fun addStyleSheetLinkBeforeThemeAndApp(id: String, href: String)
    fun removeStyleSheetLink(id: String)
    fun setHeadStyleElement(id: String, cssText: String?)
    fun isBrowserDarkMode(onSystemThemeChanged: ((Boolean) -> Unit)? = null): Boolean

    fun triggerClick(element: WebDomElement): Boolean
    fun focusDomElement(element: WebDomElement)
    fun blurDomElement(element: WebDomElement)
    fun registerWindowResize(onResize: (Int, Int) -> Unit)
    fun observeElementLayoutSize(
        element: WebDomElement,
        onSizeChanged: ((widthPx: Int, heightPx: Int) -> Unit)?
    )
    fun registerWindowKeyEvents(
        onKeyDown: (com.nexustools.genericui.event.KeyEvent) -> Unit,
        onKeyUp: (com.nexustools.genericui.event.KeyEvent) -> Unit,
        onShortcutKeyDown: ((com.nexustools.genericui.event.KeyEvent) -> Boolean)? = null
    )
    fun schedulePostLayoutPass(block: () -> Unit)
    fun requestAnimationFrame(callback: () -> Unit): Int
    fun requestAnimationFrameTimestamped(callback: (Double) -> Unit): Int
    fun cancelAnimationFrame(handle: Int)
    fun animateElementProperty(
        element: WebDomElement,
        property: String,
        fromValue: String?,
        toValue: String,
        durationMs: Int,
        delayMs: Int,
        timingCss: String,
        onComplete: (committed: Boolean) -> Unit
    ): Boolean
    fun cancelElementPropertyAnimation(element: WebDomElement, property: String)
    fun cancelAllElementPropertyAnimations(element: WebDomElement)
    fun scheduleTimeout(delayMs: Int, block: () -> Unit): Boolean
    fun setTimeoutId(delayMs: Int, block: () -> Unit): Int
    fun setIntervalId(intervalMs: Int, block: () -> Unit): Int
    fun clearTimeoutId(timerId: Int): Boolean
    fun clearIntervalId(timerId: Int): Boolean

    fun showAlert(message: String)
    fun showConfirm(message: String): Boolean
    fun showPrompt(message: String, defaultValue: String): String?

    val hasLocalStorage: Boolean
    fun localStorageGetItem(key: String): String?
    fun localStorageSetItem(key: String, value: String): Boolean
    fun localStorageRemoveItem(key: String): Boolean
    fun localStorageClear(): Boolean
    fun localStorageKeys(): List<String>
    fun registerStorageListener(onStorageChanged: (key: String?, newValue: String?) -> Unit)

    fun getLocationHash(): String
    fun setLocationHash(hash: String)
    fun getLocationSearch(): String
    fun setHeadlessLocationSearch(search: String?)
    fun historyPushState(routeHash: String, historyIndex: Int, title: String, stateJson: String?)
    fun historyReplaceState(routeHash: String, historyIndex: Int, title: String, stateJson: String?)
    fun historyBack(): Boolean
    fun historyForward(): Boolean
    fun getCurrentHistoryState(): Pair<Int?, String?>
    fun registerPopStateListener(onPopState: (routeHash: String, historyIndex: Int?, stateJson: String?) -> Unit)
    fun resetSimulatedHistoryState()

    fun getPreloadedResourceUrl(key: String): String?
    fun getPreloadedImageUrl(key: String): String?
    fun isPreloadedImageReady(key: String): Boolean
    fun getPreloadedImageDimensions(key: String): Pair<Int, Int>?
    fun getPreloadedResourceDataUrl(key: String): String?
    fun getPreloadedResourceBytes(key: String): ByteArray?
    fun getPreloadedResourceText(key: String): String?
    fun hasPreloadedResource(key: String): Boolean
    fun registerPreloadedResource(key: String, mimeType: String, bytes: ByteArray, text: String? = null)
    fun registerPreloadedResourceUrl(
        key: String,
        url: String,
        mimeType: String = "",
        kind: String = "deferred",
        loaded: Boolean = false,
        naturalWidth: Int = 0,
        naturalHeight: Int = 0
    )
    fun clearPreloadedResources()
    internal fun readNodeStagedResourceBytes(relativePath: String): ByteArray?

    fun surfacePeerToDataUrl(peer: Any?, mimeType: String = "image/png"): String?
    fun decodePreloadedBrowserImage(
        uriOrKey: String?,
        encodedBytes: ByteArray?,
        targetWidth: Int?,
        targetHeight: Int?,
        preserveAspectRatio: Boolean = true
    ): ImageBuffer?

    fun requestElementFullscreen(element: WebDomElement?): Boolean
    fun exitFullscreen(): Boolean
    fun registerFullscreenChange(onFullscreenChanged: (Boolean) -> Unit)

    fun bindInvisibleHtmlImageLoader(
        imgElement: WebDomElement,
        src: String,
        onLoaded: (naturalWidth: Int, naturalHeight: Int) -> Unit,
        onError: (String) -> Unit
    ): Boolean

    fun unwrapBrowserElement(element: WebDomElement): Any?
    fun <T> withBrowserPeer(element: WebDomElement, block: (Any?) -> T): T
    fun dispatchBrowserElementEvent(element: WebDomElement, eventType: String, payload: Any? = null)

    fun installModalFocusTrap(modalElement: WebDomElement)
    fun releaseModalFocusTrap(modalElement: WebDomElement)
    fun attachOverscrollStretch(scrollElement: WebDomElement, contentViewport: WebDomElement)
    fun attachLazyViewportObserver(
        scrollElement: WebDomElement,
        viewportElement: WebDomElement,
        isHorizontal: () -> Boolean,
        onViewportChanged: (
            scrollOffsetPx: Double,
            viewportExtentPx: Int,
            measuredViewportSpanPx: Int,
            renderedChildCount: Int
        ) -> Unit
    )

    fun setSplashScreenStatus(statusText: String, type: BootstrapType = BootstrapType.NONE)
    fun setSplashScreenProgress(progressPercent: Int, type: BootstrapType = BootstrapType.PRIMARY)
    fun setSplashScreenError(message: String, stackTrace: String? = null, title: String = "Error")
    fun finishSplashScreen(fadeDurationMs: Int = 350)
    fun triggerBrowserFileDownload(fileName: String, mimeType: String, bytes: ByteArray): Boolean

    fun isDocumentHidden(): Boolean
    fun observeDocumentVisibility(listener: (hidden: Boolean) -> Unit): () -> Unit

    val hasNavigatorPermissionsApi: Boolean
    fun queryNavigatorPermission(permissionName: String, onStateChanged: (String?) -> Unit)
    fun requestMediaDevicePermission(video: Boolean, audio: Boolean, onResult: (String?) -> Unit)
    fun requestGeolocationPermission(onResult: (String?) -> Unit)

    fun isBrowserNotificationSupported(): Boolean
    fun getBrowserNotificationPermission(): String
    fun requestBrowserNotificationPermission(onResult: (String) -> Unit)
    fun openBrowserNotification(
        title: String,
        body: String,
        iconUrl: String?,
        tag: String,
        requireInteraction: Boolean,
        onClicked: () -> Unit,
        onClosed: () -> Unit
    ): Int
    fun closeBrowserNotification(handleId: Int): Boolean

    fun presentNativeDialog(dialogElement: WebDomElement)
    fun dismissNativeDialog(dialogElement: WebDomElement)

    fun isAppBadgeSupported(): Boolean
    fun setAppBadge(badge: String?): Boolean

    val hasNavigatorWakeLockApi: Boolean
    fun setScreenWakeLockEnabled(enabled: Boolean)
    fun hasNavigatorClipboardApi(): Boolean
    fun readBrowserClipboardTextAsync(onResult: (String?) -> Unit)
    fun writeBrowserClipboardTextAsync(text: String, onComplete: () -> Unit)

    fun currentEpochMillis(): Long
    val hasIndexedDb: Boolean

    internal fun ensureUserDirBrowserIndexedDb(
        dbName: String,
        onHydratedEntry: (storeName: String, key: String, bytes: ByteArray) -> Unit
    ): Boolean
    internal fun hasUserDirBrowserError(dbName: String): Boolean
    internal fun enqueueUserDirBrowserPut(dbName: String, storeName: String, key: String, bytes: ByteArray): Boolean
    internal fun enqueueUserDirBrowserDelete(dbName: String, storeName: String, key: String): Boolean
    internal fun enqueueUserDirBrowserClear(dbName: String, storeName: String): Boolean

    internal suspend fun browserIdbDatabaseEnsureTable(indexedDbName: String, storeName: String, version: Int): Boolean
    internal suspend fun browserIdbDatabasePutRecord(indexedDbName: String, storeName: String, key: String, encodedRecord: ByteArray): Boolean
    internal suspend fun browserIdbDatabaseGetRecord(indexedDbName: String, storeName: String, key: String): ByteArray?
    internal suspend fun browserIdbDatabaseGetAllRecords(indexedDbName: String, storeName: String): List<ByteArray>
    internal suspend fun browserIdbDatabaseDeleteRecord(indexedDbName: String, storeName: String, key: String): Boolean
    internal suspend fun browserIdbDatabaseKeys(indexedDbName: String, storeName: String, prefix: String): List<String>
    internal suspend fun browserIdbDatabaseClearTable(indexedDbName: String, storeName: String): Int
    internal suspend fun browserIdbDatabaseDropTable(indexedDbName: String, storeName: String): Boolean
    internal suspend fun browserIdbDatabaseTables(indexedDbName: String): List<String>
}

internal fun shouldPreventDefaultBrowserKeyEvent(event: com.nexustools.genericui.event.KeyEvent): Boolean =
    event.isDefaultPrevented || event.isPropagationStopped

internal var lastSplashScreenStatusState: String = WebSplashConfig.STATUS_INITIALIZING
internal var lastSplashScreenStatusTypeState: BootstrapType = BootstrapType.NONE
internal var lastSplashScreenProgressState: Int = 0
internal var lastSplashScreenProgressTypeState: BootstrapType = BootstrapType.PRIMARY
internal var lastSplashScreenErrorMessageState: String? = null
internal var lastSplashScreenErrorStackState: String? = null
internal var lastSplashScreenErrorTitleState: String? = null
internal var isSplashScreenFinishedState: Boolean = false
internal var cachedClipboardTextState: String? = null
internal var screenWakeLockDesiredState: Boolean = false

var WebBrowserDomBridge.lastSplashScreenStatus: String
    get() = lastSplashScreenStatusState
    internal set(value) {
        lastSplashScreenStatusState = value
    }

var WebBrowserDomBridge.lastSplashScreenStatusType: BootstrapType
    get() = lastSplashScreenStatusTypeState
    internal set(value) {
        lastSplashScreenStatusTypeState = value
    }

var WebBrowserDomBridge.lastSplashScreenProgress: Int
    get() = lastSplashScreenProgressState
    internal set(value) {
        lastSplashScreenProgressState = value
    }

var WebBrowserDomBridge.lastSplashScreenProgressType: BootstrapType
    get() = lastSplashScreenProgressTypeState
    internal set(value) {
        lastSplashScreenProgressTypeState = value
    }

var WebBrowserDomBridge.lastSplashScreenErrorMessage: String?
    get() = lastSplashScreenErrorMessageState
    internal set(value) {
        lastSplashScreenErrorMessageState = value
    }

var WebBrowserDomBridge.lastSplashScreenErrorStack: String?
    get() = lastSplashScreenErrorStackState
    internal set(value) {
        lastSplashScreenErrorStackState = value
    }

var WebBrowserDomBridge.lastSplashScreenErrorTitle: String?
    get() = lastSplashScreenErrorTitleState
    internal set(value) {
        lastSplashScreenErrorTitleState = value
    }

var WebBrowserDomBridge.isSplashScreenFinished: Boolean
    get() = isSplashScreenFinishedState
    internal set(value) {
        isSplashScreenFinishedState = value
    }

var WebBrowserDomBridge.cachedClipboardText: String?
    get() = cachedClipboardTextState
    internal set(value) {
        cachedClipboardTextState = value
    }

val WebBrowserDomBridge.isScreenWakeLockDesired: Boolean
    get() = screenWakeLockDesiredState

fun WebBrowserDomBridge.resetHeadlessClipboardState() {
    cachedClipboardTextState = null
}

fun WebBrowserDomBridge.resetHeadlessSplashScreenState() {
    lastSplashScreenStatusState = WebSplashConfig.STATUS_INITIALIZING
    lastSplashScreenStatusTypeState = BootstrapType.NONE
    lastSplashScreenProgressState = 0
    lastSplashScreenProgressTypeState = BootstrapType.PRIMARY
    lastSplashScreenErrorMessageState = null
    lastSplashScreenErrorStackState = null
    lastSplashScreenErrorTitleState = null
    isSplashScreenFinishedState = false
}

private var deferSimulatedImageLoadsFlag: Boolean = false
private var forceSimulatedHistoryInTestFlag: Boolean = false
internal val pendingInvisibleImageRefs = ArrayList<com.nexustools.genericui.util.WeakReference<WebDomElement>>()

/**
 * When `true` in `:web` unit tests running under a live browser, [WebBrowserDomBridge] routes
 * history operations through the deterministic in-memory history stack rather than mutating
 * `window.history` / waiting for asynchronous browser `popstate` events.
 */
var WebBrowserDomBridge.forceSimulatedHistoryInTest: Boolean
    get() = forceSimulatedHistoryInTestFlag
    set(value) {
        forceSimulatedHistoryInTestFlag = value
    }

/**
 * When `true` in headless `:web` unit tests, simulated invisible `HTMLImageElement` loads created by
 * [com.nexustools.genericui.image.ImageLoader] remain in the loading state (displaying any configured
 * placeholder image) until [completePendingImageLoads] or [failPendingImageLoads] is invoked.
 */
var WebBrowserDomBridge.deferSimulatedImageLoads: Boolean
    get() = deferSimulatedImageLoadsFlag
    set(value) {
        deferSimulatedImageLoadsFlag = value
    }

/**
 * Fires `"load"` on all pending simulated invisible `HTMLImageElement` instances.
 */
fun WebBrowserDomBridge.completePendingImageLoads(): Int {
    val snapshot = pendingInvisibleImageRefs.mapNotNull { it.get() }
    pendingInvisibleImageRefs.clear()
    for (img in snapshot) {
        img.dispatchFromBrowser("load", null)
    }
    return snapshot.size
}

/**
 * Fires `"error"` on all pending simulated invisible `HTMLImageElement` instances.
 */
fun WebBrowserDomBridge.failPendingImageLoads(): Int {
    val snapshot = pendingInvisibleImageRefs.mapNotNull { it.get() }
    pendingInvisibleImageRefs.clear()
    for (img in snapshot) {
        img.dispatchFromBrowser("error", null)
    }
    return snapshot.size
}

private var activeFullscreenElementState: WebDomElement? = null
internal val headlessFullscreenListeners = mutableListOf<(Boolean) -> Unit>()

var WebBrowserDomBridge.activeFullscreenElement: WebDomElement?
    get() = activeFullscreenElementState
    internal set(value) {
        activeFullscreenElementState = value
    }

/**
 * Dispatches a simulated browser `fullscreenchange` event to all listeners registered via
 * [WebBrowserDomBridge.registerFullscreenChange].
 */
fun WebBrowserDomBridge.dispatchFullscreenChange(isFullscreen: Boolean) {
    if (!isFullscreen) {
        activeFullscreenElementState = null
    }
    for (listener in headlessFullscreenListeners.toList()) {
        listener(isFullscreen)
    }
}

private var browserOnlineState: Boolean = true
private val browserConnectivityListeners = mutableListOf<(Boolean) -> Unit>()

internal val headlessLocalStorage = LinkedHashMap<String, String>()
internal val headlessStorageListeners = mutableListOf<(key: String?, newValue: String?) -> Unit>()

/**
 * Dispatches a simulated browser `storage` event to all listeners registered via
 * [WebBrowserDomBridge.registerStorageListener].
 */
fun WebBrowserDomBridge.dispatchStorageEvent(key: String?, newValue: String?) {
    if (key == null) {
        localStorageClear()
    } else if (newValue == null) {
        localStorageRemoveItem(key)
    } else {
        localStorageSetItem(key, newValue)
    }
    for (listener in headlessStorageListeners.toList()) {
        listener(key, newValue)
    }
}

private val preloadedDataUrlsByKey = linkedMapOf<String, String>()
private val preloadedUrlsByKey = linkedMapOf<String, String>()
private val preloadedKindsByKey = linkedMapOf<String, String>()
private val preloadedImageReadyByKey = linkedMapOf<String, Boolean>()
private val preloadedImageDimsByKey = linkedMapOf<String, Pair<Int, Int>>()
private val preloadedBytesByKey = linkedMapOf<String, ByteArray>()
private val preloadedTextsByKey = linkedMapOf<String, String>()
private val preloadedMimeTypesByKey = linkedMapOf<String, String>()

private fun isExternalOrInlineResourceKey(rawKey: String): Boolean =
    rawKey.startsWith("http://", ignoreCase = true) ||
        rawKey.startsWith("https://", ignoreCase = true) ||
        rawKey.startsWith("blob:", ignoreCase = true) ||
        rawKey.startsWith("data:", ignoreCase = true)

internal fun expandPreloadedResourceLookupKeys(rawKey: String): List<String> {
    val trimmed = rawKey.trim()
    if (trimmed.isEmpty()) return emptyList()
    if (isExternalOrInlineResourceKey(trimmed)) {
        return listOf(trimmed)
    }

    val keys = linkedSetOf<String>()
    keys.add(trimmed)
    keys.add(trimmed.lowercase())

    val noQuery = trimmed.substringBefore('?').substringBefore('#')
    if (noQuery.isNotEmpty()) {
        keys.add(noQuery)
        keys.add(noQuery.lowercase())
    }
    val clean = noQuery.replace('\\', '/').removePrefix("./").removePrefix("/")
    if (clean.isNotEmpty()) {
        keys.add(clean)
        keys.add(clean.lowercase())
        if (!clean.startsWith("res://", ignoreCase = true)) {
            keys.add("res://$clean")
        }
    }

    val afterScheme = if (clean.startsWith("res://", ignoreCase = true)) clean.substring(6) else clean
    if (clean.startsWith("res://", ignoreCase = true) && afterScheme.isNotEmpty()) {
        keys.add(afterScheme)
        keys.add(afterScheme.lowercase())
    }

    // Add exact numeric ID & scoped canonical path/stem matches BEFORE unscoped fallbacks
    try {
        val table = com.nexustools.genericui.res.Resources.activeTable
        val numericId = afterScheme.toIntOrNull()
        val matchedResId = (numericId?.let { table.findResourceId(it) })
            ?: (if (clean.startsWith("res://", ignoreCase = true)) table.findResourceId(clean) else null)
            ?: (if ('/' in afterScheme) table.findResourceId(afterScheme) else null)
            ?: table.findResourceId(com.nexustools.genericui.resources.ResourceType.DRAWABLE, afterScheme)
            ?: table.getDrawableByName(afterScheme)?.resId
        if (matchedResId != null) {
            keys.add(matchedResId.id.toString())
            keys.add("res://${matchedResId.id}")
            keys.add("res://${matchedResId.canonicalRelativePath}")
            keys.add(matchedResId.canonicalRelativePath)
            keys.add(matchedResId.canonicalRelativePath.lowercase())
            keys.add(matchedResId.canonicalStem)
            keys.add(matchedResId.canonicalStem.lowercase())
            keys.add("res://${matchedResId.canonicalStem}")
            keys.add("res://${matchedResId.type.directoryName}/${matchedResId.name}")
            val rel = matchedResId.relativePath.replace('\\', '/').trimStart('/')
            if (rel.isNotEmpty()) {
                keys.add(rel)
                keys.add(rel.lowercase())
                keys.add("res://$rel")
            }
        }
    } catch (_: Throwable) {
        // Ignore if active resource table has not been initialized yet
    }

    // Scoped path stem (e.g. app/drawable/ic_play or gui/ext/ui/overlay/drawable/ic_play)
    if ('/' in afterScheme) {
        val lastSlash = afterScheme.lastIndexOf('/')
        val lastDot = afterScheme.lastIndexOf('.')
        if (lastDot > lastSlash) {
            val scopedStem = afterScheme.substring(0, lastDot)
            keys.add(scopedStem)
            keys.add(scopedStem.lowercase())
            keys.add("res://$scopedStem")
        }
    }

    if (clean.isNotEmpty() && !clean.startsWith("res://", ignoreCase = true)) {
        if (!clean.startsWith("app/", ignoreCase = true) && !clean.startsWith("gui/", ignoreCase = true) && !clean.startsWith("res/", ignoreCase = true)) {
            keys.add("app/$clean")
            keys.add("gui/$clean")
            keys.add("res/$clean")
        }
    }

    if (clean.endsWith(".scss", ignoreCase = true) || clean.endsWith(".sass", ignoreCase = true)) {
        val cssVariant = clean.dropLast(5) + ".css"
        keys.add(cssVariant)
        keys.add(cssVariant.lowercase())
    }

    if (clean.startsWith("res://", ignoreCase = true) && afterScheme.isNotEmpty()) {
        val typePart = afterScheme.substringBefore('/', "")
        val namePart = afterScheme.substringAfter('/', "")
        if (namePart.isNotEmpty()) {
            keys.add(namePart)
            keys.add(namePart.lowercase())
            keys.add("@$typePart/$namePart")
            if (typePart.equals("style", ignoreCase = true)) {
                keys.add("styles/$namePart.css")
                keys.add("styles/$namePart.scss")
            } else if (typePart.isNotEmpty() && !typePart.equals("app", ignoreCase = true) && !typePart.equals("gui", ignoreCase = true)) {
                keys.add("assets/$typePart/$namePart")
            }
        }
    } else if (clean.startsWith("@") && clean.contains('/')) {
        val afterAt = clean.removePrefix("@")
        keys.add(afterAt)
        keys.add("res://$afterAt")
        val namePart = afterAt.substringAfter('/', "")
        if (namePart.isNotEmpty()) {
            keys.add(namePart)
            keys.add(namePart.lowercase())
        }
    }

    val fileName = afterScheme.substringAfterLast('/')
    val stem = fileName.substringBeforeLast('.')
    if (fileName.isNotEmpty()) {
        keys.add(fileName)
        keys.add(fileName.lowercase())
    }
    if (stem.isNotEmpty() && !stem.startsWith("res:")) {
        keys.add(stem)
        keys.add(stem.lowercase())
        when {
            afterScheme.startsWith("styles/", ignoreCase = true) ||
                fileName.endsWith(".css", ignoreCase = true) ||
                fileName.endsWith(".scss", ignoreCase = true) ||
                fileName.endsWith(".sass", ignoreCase = true) -> {
                keys.add("style/$stem")
                keys.add("res://style/$stem")
                keys.add("@style/$stem")
                keys.add("styles/$stem.css")
            }
            afterScheme.startsWith("assets/drawable/", ignoreCase = true) ||
                afterScheme.startsWith("drawable/", ignoreCase = true) -> {
                keys.add("drawable/$stem")
                keys.add("res://drawable/$stem")
                keys.add("@drawable/$stem")
            }
            afterScheme.startsWith("assets/font/", ignoreCase = true) ||
                afterScheme.startsWith("font/", ignoreCase = true) -> {
                keys.add("font/$stem")
                keys.add("res://font/$stem")
                keys.add("@font/$stem")
            }
            afterScheme.startsWith("assets/xml/", ignoreCase = true) ||
                afterScheme.startsWith("xml/", ignoreCase = true) -> {
                keys.add("xml/$stem")
                keys.add("res://xml/$stem")
                keys.add("@xml/$stem")
            }
            afterScheme.startsWith("assets/raw/", ignoreCase = true) ||
                afterScheme.startsWith("raw/", ignoreCase = true) -> {
                keys.add("raw/$stem")
                keys.add("res://raw/$stem")
                keys.add("@raw/$stem")
            }
        }
    }

    return keys.toList()
}

internal fun expandPreloadedResourceRegistrationKeys(rawKey: String): Pair<List<String>, List<String>> {
    val trimmed = rawKey.trim()
    if (trimmed.isEmpty()) return emptyList<String>() to emptyList()
    if (isExternalOrInlineResourceKey(trimmed)) {
        return listOf(trimmed) to emptyList()
    }
    val scoped = linkedSetOf<String>()
    val unscoped = linkedSetOf<String>()

    scoped.add(trimmed)
    scoped.add(trimmed.lowercase())
    val noQuery = trimmed.substringBefore('?').substringBefore('#')
    if (noQuery.isNotEmpty()) {
        scoped.add(noQuery)
        scoped.add(noQuery.lowercase())
    }
    val clean = noQuery.replace('\\', '/').removePrefix("./").removePrefix("/")
    val afterScheme = if (clean.startsWith("res://", ignoreCase = true)) clean.substring(6) else clean
    if (clean.isNotEmpty()) {
        scoped.add(clean)
        scoped.add(clean.lowercase())
        if (!clean.startsWith("res://", ignoreCase = true)) {
            scoped.add("res://$clean")
        } else if (afterScheme.isNotEmpty()) {
            scoped.add(afterScheme)
            scoped.add(afterScheme.lowercase())
        }
    }
    if ('/' in afterScheme) {
        val lastSlash = afterScheme.lastIndexOf('/')
        val lastDot = afterScheme.lastIndexOf('.')
        if (lastDot > lastSlash) {
            val stemPath = afterScheme.substring(0, lastDot)
            scoped.add(stemPath)
            scoped.add(stemPath.lowercase())
            scoped.add("res://$stemPath")
        }
    }
    if (clean.endsWith(".scss", ignoreCase = true) || clean.endsWith(".sass", ignoreCase = true)) {
        val cssVariant = clean.dropLast(5) + ".css"
        scoped.add(cssVariant)
        scoped.add(cssVariant.lowercase())
    }

    val fileName = afterScheme.substringAfterLast('/')
    val stem = fileName.substringBeforeLast('.')
    if (fileName.isNotEmpty() && fileName !in scoped) {
        unscoped.add(fileName)
        unscoped.add(fileName.lowercase())
    }
    if (stem.isNotEmpty() && !stem.startsWith("res:") && stem !in scoped) {
        unscoped.add(stem)
        unscoped.add(stem.lowercase())
        if (afterScheme.contains("/drawable/", ignoreCase = true) ||
            afterScheme.startsWith("drawable/", ignoreCase = true) ||
            fileName.endsWith(".svg", ignoreCase = true) ||
            fileName.endsWith(".png", ignoreCase = true) ||
            fileName.endsWith(".jpg", ignoreCase = true) ||
            fileName.endsWith(".jpeg", ignoreCase = true) ||
            fileName.endsWith(".webp", ignoreCase = true) ||
            fileName.endsWith(".gif", ignoreCase = true)
        ) {
            unscoped.add("drawable/$stem")
            unscoped.add("res://drawable/$stem")
            unscoped.add("@drawable/$stem")
        } else if (afterScheme.contains("/styles/", ignoreCase = true) ||
            afterScheme.startsWith("styles/", ignoreCase = true) ||
            fileName.endsWith(".css", ignoreCase = true) ||
            fileName.endsWith(".scss", ignoreCase = true)
        ) {
            unscoped.add("style/$stem")
            unscoped.add("res://style/$stem")
            unscoped.add("@style/$stem")
            unscoped.add("styles/$stem.css")
        }
    }
    return scoped.toList() to unscoped.toList()
}

internal fun expandNodeStagedResourceCandidatePaths(relativePath: String): List<String> {
    val noQuery = relativePath.trim()
        .substringBefore('?')
        .substringBefore('#')
        .trim()
    if (noQuery.isEmpty()) return emptyList()
    val withoutScheme = if (noQuery.startsWith("res://", ignoreCase = true)) {
        noQuery.substring(6)
    } else {
        noQuery
    }
    if (withoutScheme.contains(':')) return emptyList()
    var clean = withoutScheme.replace('\\', '/').trimStart('/')
    while (clean.startsWith("./")) {
        clean = clean.removePrefix("./").trimStart('/')
    }
    if (clean.isEmpty()) return emptyList()
    val candidates = linkedSetOf<String>()
    candidates.add(clean)
    if (clean.startsWith("res/", ignoreCase = true)) {
        val withoutRes = clean.substring(4).trimStart('/')
        if (withoutRes.isNotEmpty()) {
            candidates.add(withoutRes)
            if (!withoutRes.contains('/')) {
                candidates.add("app/$withoutRes")
            }
        }
    }
    if (!clean.contains('/')) {
        candidates.add("app/$clean")
    }
    return candidates.toList()
}

internal fun resolvePreloadedImageCanvasDimensions(
    naturalWidth: Int,
    naturalHeight: Int,
    targetWidth: Int?,
    targetHeight: Int?,
    preserveAspectRatio: Boolean
): Pair<Int, Int> = com.nexustools.genericui.image.ImageLoader.resolveTargetDimensions(
    srcWidth = naturalWidth,
    srcHeight = naturalHeight,
    options = com.nexustools.genericui.image.ImageDecodeOptions(
        targetWidth = targetWidth,
        targetHeight = targetHeight,
        preserveAspectRatio = preserveAspectRatio
    )
)

internal fun isTextLikeMimeType(mimeType: String): Boolean {
    val lower = mimeType.trim().lowercase()
    return lower.startsWith("text/") ||
        lower.contains("xml") ||
        lower.contains("json") ||
        lower.contains("svg") ||
        lower.contains("javascript")
}

internal fun registerPreloadedResourceInMemory(
    key: String,
    mimeType: String,
    bytes: ByteArray,
    text: String?
): Triple<String, String, String?> {
    val resolvedMime = mimeType.trim().ifEmpty { DataUrlCodec.guessMimeType(key) }
    val dataUrl = DataUrlCodec.encodeBytes(bytes, resolvedMime)
    val resolvedText = text ?: if (isTextLikeMimeType(resolvedMime)) {
        try {
            bytes.decodeToString()
        } catch (_: Throwable) {
            null
        }
    } else {
        null
    }
    val kind = when {
        resolvedMime.startsWith("image/", ignoreCase = true) -> "image"
        resolvedMime.equals("text/css", ignoreCase = true) -> "style"
        else -> "deferred"
    }
    val (scopedKeys, unscopedKeys) = expandPreloadedResourceRegistrationKeys(key)
    for (candidate in scopedKeys) {
        preloadedDataUrlsByKey[candidate] = dataUrl
        preloadedUrlsByKey[candidate] = dataUrl
        preloadedKindsByKey[candidate] = kind
        preloadedImageReadyByKey[candidate] = (kind == "image")
        preloadedBytesByKey[candidate] = bytes
        preloadedMimeTypesByKey[candidate] = resolvedMime
        if (resolvedText != null) {
            preloadedTextsByKey[candidate] = resolvedText
        }
    }
    for (candidate in unscopedKeys) {
        if (candidate !in preloadedDataUrlsByKey) preloadedDataUrlsByKey[candidate] = dataUrl
        if (candidate !in preloadedUrlsByKey) preloadedUrlsByKey[candidate] = dataUrl
        if (candidate !in preloadedKindsByKey) preloadedKindsByKey[candidate] = kind
        if (candidate !in preloadedImageReadyByKey) preloadedImageReadyByKey[candidate] = (kind == "image")
        if (candidate !in preloadedBytesByKey) preloadedBytesByKey[candidate] = bytes
        if (candidate !in preloadedMimeTypesByKey) preloadedMimeTypesByKey[candidate] = resolvedMime
        if (resolvedText != null && candidate !in preloadedTextsByKey) {
            preloadedTextsByKey[candidate] = resolvedText
        }
    }
    return Triple(resolvedMime, dataUrl, resolvedText)
}

internal fun registerPreloadedResourceUrlInMemory(
    key: String,
    url: String,
    mimeType: String,
    kind: String,
    loaded: Boolean,
    naturalWidth: Int,
    naturalHeight: Int
) {
    val (scopedKeys, unscopedKeys) = expandPreloadedResourceRegistrationKeys(key)
    val resolvedMime = mimeType.trim().ifEmpty { DataUrlCodec.guessMimeType(key) }
    val dims = if (naturalWidth > 0 && naturalHeight > 0) naturalWidth to naturalHeight else null
    for (candidate in scopedKeys) {
        preloadedUrlsByKey[candidate] = url
        preloadedKindsByKey[candidate] = kind
        preloadedImageReadyByKey[candidate] = loaded
        preloadedMimeTypesByKey[candidate] = resolvedMime
        if (dims != null) preloadedImageDimsByKey[candidate] = dims
    }
    for (candidate in unscopedKeys) {
        if (candidate !in preloadedUrlsByKey) preloadedUrlsByKey[candidate] = url
        if (candidate !in preloadedKindsByKey) preloadedKindsByKey[candidate] = kind
        if (candidate !in preloadedImageReadyByKey) preloadedImageReadyByKey[candidate] = loaded
        if (candidate !in preloadedMimeTypesByKey) preloadedMimeTypesByKey[candidate] = resolvedMime
        if (dims != null && candidate !in preloadedImageDimsByKey) preloadedImageDimsByKey[candidate] = dims
    }
}

internal fun getPreloadedUrlFromMemory(key: String): String? {
    for (candidate in expandPreloadedResourceLookupKeys(key)) {
        preloadedUrlsByKey[candidate]?.let { return it }
        preloadedDataUrlsByKey[candidate]?.let { return it }
    }
    return null
}

internal fun getPreloadedImageUrlFromMemory(key: String): String? {
    for (candidate in expandPreloadedResourceLookupKeys(key)) {
        val kind = preloadedKindsByKey[candidate]
        val mime = preloadedMimeTypesByKey[candidate]
        if (kind == "image" || (mime != null && mime.startsWith("image/", ignoreCase = true))) {
            (preloadedUrlsByKey[candidate] ?: preloadedDataUrlsByKey[candidate])?.let { return it }
        }
    }
    return null
}

internal fun isPreloadedImageReadyFromMemory(key: String): Boolean {
    for (candidate in expandPreloadedResourceLookupKeys(key)) {
        if (preloadedImageReadyByKey[candidate] == true) return true
    }
    return false
}

internal fun getPreloadedImageDimensionsFromMemory(key: String): Pair<Int, Int>? {
    for (candidate in expandPreloadedResourceLookupKeys(key)) {
        preloadedImageDimsByKey[candidate]?.let { return it }
    }
    return null
}

internal fun getPreloadedDataUrlFromMemory(key: String): String? {
    for (candidate in expandPreloadedResourceLookupKeys(key)) {
        preloadedDataUrlsByKey[candidate]?.let { return it }
    }
    return null
}

internal fun getPreloadedBytesFromMemory(key: String): ByteArray? {
    for (candidate in expandPreloadedResourceLookupKeys(key)) {
        preloadedBytesByKey[candidate]?.let { return it }
    }
    return null
}

internal fun getPreloadedTextFromMemory(key: String): String? {
    for (candidate in expandPreloadedResourceLookupKeys(key)) {
        preloadedTextsByKey[candidate]?.let { return it }
        preloadedBytesByKey[candidate]?.let { bytes ->
            return try {
                bytes.decodeToString()
            } catch (_: Throwable) {
                null
            }
        }
    }
    return null
}

internal fun hasPreloadedResourceInMemory(key: String): Boolean {
    for (candidate in expandPreloadedResourceLookupKeys(key)) {
        if (candidate in preloadedUrlsByKey || candidate in preloadedDataUrlsByKey || candidate in preloadedBytesByKey || candidate in preloadedTextsByKey) {
            return true
        }
    }
    return false
}

internal fun clearPreloadedResourcesInMemory() {
    preloadedUrlsByKey.clear()
    preloadedKindsByKey.clear()
    preloadedImageReadyByKey.clear()
    preloadedImageDimsByKey.clear()
    preloadedDataUrlsByKey.clear()
    preloadedBytesByKey.clear()
    preloadedTextsByKey.clear()
    preloadedMimeTypesByKey.clear()
}

internal fun createLazyBrowserCanvasImageBuffer(
    width: Int,
    height: Int,
    canvasPeer: Any,
    toDataUrlFn: (String) -> String?,
    readRgbaPixelsFn: () -> ByteArray
): ImageBuffer {
    val outW = width.coerceAtLeast(1)
    val outH = height.coerceAtLeast(1)
    return object : ImageBuffer(
        width = outW,
        height = outH,
        pixelFormat = PixelFormat.RGBA_8888,
        colorSpace = ImageColorSpace.SRGB,
        bytes = ByteArray(0)
    ) {
        private var lazyBytesLoaded: Boolean = false
        private var pixelsMutated: Boolean = false

        private fun ensurePixelsLoaded() {
            if (!lazyBytesLoaded) {
                lazyBytesLoaded = true
                val expectedSize = outW * outH * 4
                val raw = try {
                    readRgbaPixelsFn()
                } catch (_: Throwable) {
                    null
                }
                val loadedBytes = if (raw != null && raw.size == expectedSize) {
                    raw
                } else if (raw != null) {
                    ByteArray(expectedSize) { idx -> if (idx < raw.size) raw[idx] else 0 }
                } else {
                    ByteArray(expectedSize)
                }
                updateDimensionsAndBytes(outW, outH, loadedBytes)
            }
        }

        override val nativeSurfacePeer: Any?
            get() = if (pixelsMutated) null else canvasPeer

        override fun toDataUrl(mimeType: String): String? =
            if (pixelsMutated) null else toDataUrlFn(mimeType)

        override var bytes: ByteArray
            get() {
                ensurePixelsLoaded()
                return super.bytes
            }
            protected set(value) {
                lazyBytesLoaded = true
                super.bytes = value
            }

        override fun getPixel(x: Int, y: Int): RgbaColor {
            ensurePixelsLoaded()
            return super.getPixel(x, y)
        }

        override fun setPixel(x: Int, y: Int, color: RgbaColor) {
            ensurePixelsLoaded()
            pixelsMutated = true
            super.setPixel(x, y, color)
        }

        override fun fill(color: RgbaColor): ImageBuffer {
            ensurePixelsLoaded()
            pixelsMutated = true
            return super.fill(color)
        }

        override fun copy(): ImageBuffer {
            ensurePixelsLoaded()
            if (pixelsMutated) {
                return super.copy()
            }
            val copiedBytes = super.bytes.copyOf()
            return createLazyBrowserCanvasImageBuffer(
                width = width,
                height = height,
                canvasPeer = canvasPeer,
                toDataUrlFn = toDataUrlFn,
                readRgbaPixelsFn = { copiedBytes }
            )
        }

        override fun toRgba8888(): ImageBuffer {
            ensurePixelsLoaded()
            return if (pixelsMutated) super.toRgba8888() else copy()
        }
    }
}

/**
 * Returns `true` when the browser environment has network connectivity (`navigator.onLine`),
 * defaulting to `true` in headless test environments where `navigator` is undefined.
 */
fun WebBrowserDomBridge.isBrowserOnline(): Boolean = browserOnlineState

/**
 * Installs browser `"online"` and `"offline"` connectivity listeners and returns an unsubscribe lambda.
 */
fun WebBrowserDomBridge.installBrowserConnectivityListeners(
    onConnectivityChanged: (Boolean) -> Unit
): () -> Unit {
    browserConnectivityListeners.add(onConnectivityChanged)
    return {
        browserConnectivityListeners.remove(onConnectivityChanged)
    }
}

/**
 * Updates the tracked browser connectivity state and notifies all listeners registered via
 * [installBrowserConnectivityListeners].
 */
fun WebBrowserDomBridge.dispatchBrowserConnectivityChanged(online: Boolean) {
    browserOnlineState = online
    for (listener in browserConnectivityListeners.toList()) {
        listener(online)
    }
}

// ============================================================================
// 1. Direct UserDirectory Browser IndexedDB Namespace ("genericui_user_dirs:<appName>")
//    Object stores: "config" (ConfigDirectory) and "cache" (CacheDirectory)
//    Strictly isolated from Database ("genericui_db:<databaseName>:<sanitizedFilePath>")
// ============================================================================

private val userDirIndexedDbStores =
    LinkedHashMap<String, LinkedHashMap<String, LinkedHashMap<String, ByteArray>>>()

private var userDirIdbPutBrowserHook: ((dbName: String, storeName: String, key: String, bytes: ByteArray) -> Unit)? = null
private var userDirIdbDeleteBrowserHook: ((dbName: String, storeName: String, key: String) -> Unit)? = null
private var userDirIdbClearBrowserHook: ((dbName: String, storeName: String) -> Unit)? = null

/**
 * Resolves the dedicated UserDirectory IndexedDB database name (`"genericui_user_dirs:<appName>"`).
 * Never uses the `"genericui_db:"` namespace reserved for [com.nexustools.genericui.util.Database].
 */
fun WebBrowserDomBridge.resolveUserDirIndexedDbName(appNameOrDbName: String): String {
    val trimmed = appNameOrDbName.trim()
    if (trimmed.startsWith("genericui_user_dirs:")) {
        val after = trimmed.removePrefix("genericui_user_dirs:").trim().ifEmpty { "GenericUI" }
        return "genericui_user_dirs:$after"
    }
    val cleanApp = trimmed.removePrefix("genericui_db:").ifEmpty { "GenericUI" }
    return "genericui_user_dirs:$cleanApp"
}

/**
 * Resolves the dedicated UserDirectory IndexedDB object store name (`"config"` or `"cache"`).
 */
fun WebBrowserDomBridge.resolveUserDirObjectStoreName(kindOrStore: String): String =
    if (kindOrStore.trim().equals("cache", ignoreCase = true)) "cache" else "config"

/**
 * Reads raw file bytes directly from the UserDirectory IndexedDB (`"genericui_user_dirs:<appName>"`,
 * object store `"config"` or `"cache"`) without using [com.nexustools.genericui.util.Database].
 */
fun WebBrowserDomBridge.idbUserDirGet(
    dbNameOrApp: String,
    storeName: String,
    key: String
): ByteArray? {
    val dbName = resolveUserDirIndexedDbName(dbNameOrApp)
    val store = resolveUserDirObjectStoreName(storeName)
    return userDirIndexedDbStores[dbName]?.get(store)?.get(key)?.copyOf()
}

/**
 * Writes raw file bytes directly to the UserDirectory IndexedDB (`"genericui_user_dirs:<appName>"`,
 * object store `"config"` or `"cache"`) without using [com.nexustools.genericui.util.Database].
 */
fun WebBrowserDomBridge.idbUserDirPut(
    dbNameOrApp: String,
    storeName: String,
    key: String,
    bytes: ByteArray
): Boolean {
    val dbName = resolveUserDirIndexedDbName(dbNameOrApp)
    val store = resolveUserDirObjectStoreName(storeName)
    if (hasIndexedDb && hasUserDirBrowserError(dbName)) {
        return false
    }
    val copy = bytes.copyOf()
    if (hasIndexedDb && !enqueueUserDirBrowserPut(dbName, store, key, copy)) {
        return false
    }
    val dbMap = userDirIndexedDbStores.getOrPut(dbName) {
        LinkedHashMap<String, LinkedHashMap<String, ByteArray>>().apply {
            put("config", LinkedHashMap())
            put("cache", LinkedHashMap())
        }
    }
    val objectStore = dbMap.getOrPut(store) { LinkedHashMap() }
    objectStore[key] = copy
    userDirIdbPutBrowserHook?.invoke(dbName, store, key, copy)
    return true
}

/**
 * Deletes a file entry directly from the UserDirectory IndexedDB (`"genericui_user_dirs:<appName>"`,
 * object store `"config"` or `"cache"`).
 */
fun WebBrowserDomBridge.idbUserDirDelete(
    dbNameOrApp: String,
    storeName: String,
    key: String
): Boolean {
    val dbName = resolveUserDirIndexedDbName(dbNameOrApp)
    val store = resolveUserDirObjectStoreName(storeName)
    if (hasIndexedDb && hasUserDirBrowserError(dbName)) {
        return false
    }
    val removed = userDirIndexedDbStores[dbName]?.get(store)?.remove(key) != null
    if (hasIndexedDb) {
        val enqueued = enqueueUserDirBrowserDelete(dbName, store, key)
        if (!enqueued) return false
    }
    if (removed) {
        userDirIdbDeleteBrowserHook?.invoke(dbName, store, key)
    }
    return removed
}

/**
 * Lists all keys (optionally filtered by [prefix]) in the UserDirectory IndexedDB
 * (`"genericui_user_dirs:<appName>"`, object store `"config"` or `"cache"`).
 */
fun WebBrowserDomBridge.idbUserDirKeys(
    dbNameOrApp: String,
    storeName: String,
    prefix: String = ""
): List<String> {
    val dbName = resolveUserDirIndexedDbName(dbNameOrApp)
    val store = resolveUserDirObjectStoreName(storeName)
    val keys = userDirIndexedDbStores[dbName]?.get(store)?.keys ?: return emptyList()
    if (prefix.isEmpty()) return keys.toList()
    return keys.filter { it.startsWith(prefix) }
}

/**
 * Clears all keys (or keys matching [prefix]) in the UserDirectory IndexedDB
 * (`"genericui_user_dirs:<appName>"`, object store `"config"` or `"cache"`), returning the count removed.
 */
fun WebBrowserDomBridge.idbUserDirClear(
    dbNameOrApp: String,
    storeName: String,
    prefix: String = ""
): Int {
    val dbName = resolveUserDirIndexedDbName(dbNameOrApp)
    val store = resolveUserDirObjectStoreName(storeName)
    if (hasIndexedDb && hasUserDirBrowserError(dbName)) {
        return 0
    }
    val objectStore = userDirIndexedDbStores[dbName]?.get(store) ?: return 0
    if (prefix.isEmpty()) {
        if (hasIndexedDb && !enqueueUserDirBrowserClear(dbName, store)) {
            return 0
        }
        val count = objectStore.size
        objectStore.clear()
        userDirIdbClearBrowserHook?.invoke(dbName, store)
        return count
    }
    val matching = objectStore.keys.filter { it.startsWith(prefix) }
    for (k in matching) {
        if (hasIndexedDb && !enqueueUserDirBrowserDelete(dbName, store, k)) {
            return 0
        }
        objectStore.remove(k)
        userDirIdbDeleteBrowserHook?.invoke(dbName, store, k)
    }
    return matching.size
}

/**
 * Returns the active UserDirectory IndexedDB database names (`"genericui_user_dirs:<appName>"`).
 */
fun WebBrowserDomBridge.idbUserDirDatabaseNames(): Set<String> =
    userDirIndexedDbStores.keys.toSet()

/**
 * Returns the object store names (`"config"`, `"cache"`) inside a UserDirectory IndexedDB database.
 */
fun WebBrowserDomBridge.idbUserDirObjectStoreNames(dbNameOrApp: String): Set<String> {
    val dbName = resolveUserDirIndexedDbName(dbNameOrApp)
    return userDirIndexedDbStores[dbName]?.keys?.toSet() ?: emptySet()
}

/**
 * Clears all in-memory UserDirectory IndexedDB stores (for test isolation).
 */
fun WebBrowserDomBridge.idbUserDirResetAll() {
    userDirIndexedDbStores.clear()
}

internal fun WebBrowserDomBridge.installUserDirBrowserHooks(
    onPut: (dbName: String, storeName: String, key: String, bytes: ByteArray) -> Unit,
    onDelete: (dbName: String, storeName: String, key: String) -> Unit,
    onClear: (dbName: String, storeName: String) -> Unit
) {
    userDirIdbPutBrowserHook = onPut
    userDirIdbDeleteBrowserHook = onDelete
    userDirIdbClearBrowserHook = onClear
}

// ============================================================================
// 2. Strictly Isolated Database Browser IndexedDB Namespace
//    ("genericui_db:<databaseName>:<sanitizedFilePath>", object stores "tbl:<tableName>")
//    Can NEVER conflict with ConfigDirectory ("config") or CacheDirectory ("cache")!
// ============================================================================

private val isolatedDbVersions = LinkedHashMap<String, Int>()
private val isolatedDbSchemas = LinkedHashMap<String, LinkedHashMap<String, DatabaseTableSchema>>()
private val isolatedDbStores =
    LinkedHashMap<String, LinkedHashMap<String, LinkedHashMap<String, DatabaseRecord>>>()

/**
 * Builds the strictly isolated IndexedDB database name for a [WebDatabaseNativeImpl] instance:
 * `"genericui_db:<databaseName>:<sanitizedFilePath>"`.
 * Always starts with `"genericui_db:"` and never `"genericui_user_dirs:"`.
 */
fun WebBrowserDomBridge.buildIsolatedIndexedDbName(
    databaseName: String,
    filePath: String = "$databaseName.db"
): String {
    val cleanDb = databaseName.trim()
        .removePrefix("genericui_db:")
        .removePrefix("genericui_user_dirs:")
        .ifEmpty { "GenericUI" }
        .replace(Regex("[^A-Za-z0-9._:-]"), "_")
    val rawPath = filePath.trim().ifEmpty { "$cleanDb.db" }
    val sanitizedPath = rawPath
        .replace('\\', '/')
        .replace("://", "_")
        .replace(Regex("[^A-Za-z0-9._/-]"), "_")
        .trim('/')
        .ifEmpty { "$cleanDb.db" }
    return "genericui_db:$cleanDb:$sanitizedPath"
}

/**
 * Resolves the prefixed IndexedDB object store name (`"tbl:<tableName>"`) for a [Database] table.
 * Because every table store is prefixed with `"tbl:"`, even tables named `"config"` or `"cache"`
 * resolve to `"tbl:config"` and `"tbl:cache"`, never bare `"config"` or `"cache"`.
 */
fun WebBrowserDomBridge.resolveDatabaseObjectStoreName(tableName: String): String {
    val clean = tableName.trim().removePrefix("tbl:").ifEmpty { "default" }
    return "tbl:$clean"
}

private fun ensureIsolatedDbNamespace(rawIndexedDbName: String): String {
    val trimmed = rawIndexedDbName.trim()
    return if (trimmed.startsWith("genericui_db:")) {
        trimmed
    } else {
        WebBrowserDomBridge.buildIsolatedIndexedDbName(trimmed, "$trimmed.db")
    }
}

/**
 * Opens or upgrades an isolated `Database` IndexedDB instance (`"genericui_db:..."`).
 */
fun WebBrowserDomBridge.idbDatabaseOpen(indexedDbName: String, version: Int = 1): Boolean {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val cleanVersion = version.coerceAtLeast(1)
    val prev = isolatedDbVersions[dbKey] ?: 0
    if (cleanVersion > prev) {
        isolatedDbVersions[dbKey] = cleanVersion
    }
    isolatedDbSchemas.getOrPut(dbKey) { LinkedHashMap() }
    isolatedDbStores.getOrPut(dbKey) { LinkedHashMap() }
    return true
}

/**
 * Defines a table schema inside the isolated `Database` IndexedDB (`"genericui_db:..."`) under
 * object store `"tbl:<tableName>"`.
 */
fun WebBrowserDomBridge.idbDatabaseDefineTable(
    indexedDbName: String,
    schema: DatabaseTableSchema
): Boolean {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    idbDatabaseOpen(dbKey)
    val storeName = resolveDatabaseObjectStoreName(schema.tableName)
    isolatedDbSchemas.getOrPut(dbKey) { LinkedHashMap() }[storeName] = schema
    isolatedDbStores.getOrPut(dbKey) { LinkedHashMap() }.getOrPut(storeName) { LinkedHashMap() }
    return true
}

/**
 * Inserts or updates a [DatabaseRecord] in the isolated `Database` IndexedDB (`"genericui_db:..."`)
 * inside object store `"tbl:<tableName>"`.
 */
fun WebBrowserDomBridge.idbDatabasePutRecord(
    indexedDbName: String,
    tableName: String,
    record: DatabaseRecord
): Boolean {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    idbDatabaseOpen(dbKey)
    val storeName = resolveDatabaseObjectStoreName(tableName)
    val store = isolatedDbStores.getOrPut(dbKey) { LinkedHashMap() }
        .getOrPut(storeName) { LinkedHashMap() }

    val enrichedValues = LinkedHashMap(record.values)
    if (!enrichedValues.containsKey("key")) {
        enrichedValues["key"] = DatabaseValue.of(record.key)
    }
    if (!enrichedValues.containsKey("updatedAt")) {
        enrichedValues["updatedAt"] = DatabaseValue.of(currentEpochMillis())
    }
    store[record.key] = DatabaseRecord(key = record.key, values = enrichedValues)
    return true
}

/**
 * Retrieves a single [DatabaseRecord] by [key] from the isolated `Database` IndexedDB
 * (`"genericui_db:..."`, object store `"tbl:<tableName>"`).
 */
fun WebBrowserDomBridge.idbDatabaseGetRecord(
    indexedDbName: String,
    tableName: String,
    key: String
): DatabaseRecord? {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val storeName = resolveDatabaseObjectStoreName(tableName)
    return isolatedDbStores[dbKey]?.get(storeName)?.get(key)
}

/**
 * Deletes a single record by [key] from the isolated `Database` IndexedDB
 * (`"genericui_db:..."`, object store `"tbl:<tableName>"`).
 */
fun WebBrowserDomBridge.idbDatabaseDeleteRecord(
    indexedDbName: String,
    tableName: String,
    key: String
): Boolean {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val storeName = resolveDatabaseObjectStoreName(tableName)
    return isolatedDbStores[dbKey]?.get(storeName)?.remove(key) != null
}

/**
 * Returns all [DatabaseRecord]s stored in the isolated `Database` IndexedDB
 * (`"genericui_db:..."`, object store `"tbl:<tableName>"`).
 */
fun WebBrowserDomBridge.idbDatabaseGetAllRecords(
    indexedDbName: String,
    tableName: String
): List<DatabaseRecord> {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val storeName = resolveDatabaseObjectStoreName(tableName)
    return isolatedDbStores[dbKey]?.get(storeName)?.values?.toList() ?: emptyList()
}

/**
 * Returns all record keys (optionally filtered by [prefix]) in the isolated `Database` IndexedDB
 * (`"genericui_db:..."`, object store `"tbl:<tableName>"`).
 */
fun WebBrowserDomBridge.idbDatabaseKeys(
    indexedDbName: String,
    tableName: String,
    prefix: String = ""
): List<String> {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val storeName = resolveDatabaseObjectStoreName(tableName)
    val keys = isolatedDbStores[dbKey]?.get(storeName)?.keys ?: return emptyList()
    if (prefix.isEmpty()) return keys.toList()
    return keys.filter { it.startsWith(prefix) }
}

/**
 * Clears all records in `"tbl:<tableName>"` inside the isolated `Database` IndexedDB
 * (`"genericui_db:..."`), returning the number of deleted records.
 */
fun WebBrowserDomBridge.idbDatabaseClearTable(
    indexedDbName: String,
    tableName: String
): Int {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val storeName = resolveDatabaseObjectStoreName(tableName)
    val store = isolatedDbStores[dbKey]?.get(storeName) ?: return 0
    val count = store.size
    store.clear()
    return count
}

/**
 * Drops the object store `"tbl:<tableName>"` and its schema from the isolated `Database` IndexedDB
 * (`"genericui_db:..."`).
 */
fun WebBrowserDomBridge.idbDatabaseDropTable(
    indexedDbName: String,
    tableName: String
): Boolean {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val storeName = resolveDatabaseObjectStoreName(tableName)
    val removedSchema = isolatedDbSchemas[dbKey]?.remove(storeName) != null
    val removedStore = isolatedDbStores[dbKey]?.remove(storeName) != null
    return removedSchema || removedStore
}

/**
 * Returns the logical table names (with `"tbl:"` prefix stripped) defined or populated in the
 * isolated `Database` IndexedDB (`"genericui_db:..."`).
 */
fun WebBrowserDomBridge.idbDatabaseTables(indexedDbName: String): List<String> {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val names = LinkedHashSet<String>()
    isolatedDbSchemas[dbKey]?.keys?.forEach { names.add(it.removePrefix("tbl:")) }
    isolatedDbStores[dbKey]?.keys?.forEach { names.add(it.removePrefix("tbl:")) }
    return names.toList()
}

/**
 * Returns the raw IndexedDB object store names (each prefixed with `"tbl:"`) for [indexedDbName].
 */
fun WebBrowserDomBridge.idbDatabaseObjectStoreNames(indexedDbName: String): Set<String> {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val rawStores = LinkedHashSet<String>()
    isolatedDbSchemas[dbKey]?.keys?.let { rawStores.addAll(it) }
    isolatedDbStores[dbKey]?.keys?.let { rawStores.addAll(it) }
    return rawStores
}

internal fun WebBrowserDomBridge.recordIsolatedDbStoreMetadata(
    indexedDbName: String,
    storeName: String
) {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val cleanStore = if (storeName.startsWith("tbl:")) storeName else resolveDatabaseObjectStoreName(storeName)
    isolatedDbStores.getOrPut(dbKey) { LinkedHashMap() }.getOrPut(cleanStore) { LinkedHashMap() }
}

internal fun WebBrowserDomBridge.removeIsolatedDbStoreMetadata(
    indexedDbName: String,
    storeName: String
) {
    val dbKey = ensureIsolatedDbNamespace(indexedDbName)
    val cleanStore = if (storeName.startsWith("tbl:")) storeName else resolveDatabaseObjectStoreName(storeName)
    isolatedDbSchemas[dbKey]?.remove(cleanStore)
    isolatedDbStores[dbKey]?.remove(cleanStore)
}

/**
 * Returns all active isolated `Database` IndexedDB names (`"genericui_db:..."`).
 */
fun WebBrowserDomBridge.idbDatabaseNames(): Set<String> {
    val names = LinkedHashSet<String>()
    names.addAll(isolatedDbVersions.keys)
    names.addAll(isolatedDbSchemas.keys)
    names.addAll(isolatedDbStores.keys)
    return names
}

/**
 * Clears all in-memory isolated `Database` IndexedDB stores (for test isolation).
 */
fun WebBrowserDomBridge.idbDatabaseResetAll() {
    isolatedDbVersions.clear()
    isolatedDbSchemas.clear()
    isolatedDbStores.clear()
}

// ============================================================================
// 3. Modal Focus Trap & Android-Style Overscroll Stretch Helpers
// ============================================================================

private val activeFocusTrapModals = ArrayList<WebDomElement>()
private var focusedModalElementState: WebDomElement? = null

val WebBrowserDomBridge.activeModalFocusTrapStack: List<WebDomElement>
    get() = activeFocusTrapModals.toList()

var WebBrowserDomBridge.focusedModalElement: WebDomElement?
    get() = focusedModalElementState
    internal set(value) {
        focusedModalElementState = value
    }

internal fun findEnclosingWebBaseNativeImpl(element: WebDomElement): WebBaseNativeImpl? {
    var cur: WebDomElement? = element
    while (cur != null) {
        val owner = cur.ownerNativeImpl as? WebBaseNativeImpl
        if (owner != null) return owner
        cur = cur.parent
    }
    return null
}

private fun isElementVisibleForFocus(element: WebDomElement): Boolean {
    var cur: WebDomElement? = element
    while (cur != null) {
        if (
            cur.getStyle("display") == "none" ||
            cur.getStyle("visibility") == "hidden" ||
            cur.enumClasses.contains("d-none") ||
            cur.classList.contains("d-none") ||
            cur.hasAttribute("inert") ||
            (cur.ownerNativeImpl as? WebBaseNativeImpl)?.isFocusable() == false
        ) {
            return false
        }
        cur = cur.parent
    }
    return true
}

private fun isFocusableDomElement(element: WebDomElement): Boolean {
    if (element.disabled || !isElementVisibleForFocus(element)) return false
    if ((element.ownerNativeImpl as? WebBaseNativeImpl)?.isFocusable() == false) return false
    val tabIdx = element.getAttribute("tabindex")?.toIntOrNull()
    if (tabIdx != null) {
        return tabIdx >= 0
    }
    if (element.tabIndex < 0) return false
    val tag = element.tagName.lowercase()
    return when (tag) {
        "button", "select", "textarea" -> true
        "input" -> element.getAttribute("type")?.lowercase() != "hidden"
        "a" -> element.hasAttribute("href")
        else -> false
    }
}

fun WebBrowserDomBridge.findFocusableDescendants(root: WebDomElement): List<WebDomElement> {
    val result = ArrayList<WebDomElement>()
    fun walk(node: WebDomElement) {
        for (child in node.children) {
            if (isFocusableDomElement(child)) {
                result.add(child)
            }
            walk(child)
        }
    }
    walk(root)
    return result
}

fun WebBrowserDomBridge.cycleModalTabFocus(
    modalElement: WebDomElement,
    shiftKey: Boolean,
    currentFocused: WebDomElement? = focusedModalElementState
): WebDomElement? {
    val focusables = findFocusableDescendants(modalElement)
    if (focusables.isEmpty()) {
        focusedModalElementState = modalElement
        modalElement.setAttribute("data-focused-descendant-id", modalElement.id)
        return modalElement
    }
    val currentIndex = if (currentFocused != null) focusables.indexOfFirst { it === currentFocused } else -1
    val nextIndex = if (shiftKey) {
        if (currentIndex <= 0) focusables.lastIndex else currentIndex - 1
    } else {
        if (currentIndex < 0 || currentIndex >= focusables.lastIndex) 0 else currentIndex + 1
    }
    val nextFocused = focusables[nextIndex]
    focusedModalElementState = nextFocused
    modalElement.setAttribute("data-focused-descendant-index", nextIndex.toString())
    return nextFocused
}

internal fun WebBrowserDomBridge.registerHeadlessModalFocusTrap(modalElement: WebDomElement) {
    activeFocusTrapModals.remove(modalElement)
    activeFocusTrapModals.add(modalElement)
    modalElement.setAttribute("data-focus-trap-active", "true")
    val firstFocusable = findFocusableDescendants(modalElement).firstOrNull() ?: modalElement
    focusedModalElementState = firstFocusable
    modalElement.setAttribute("data-focused-descendant-index", if (firstFocusable === modalElement) "-1" else "0")
    if (modalElement.getAttribute("data-focus-trap-listener") != "true") {
        modalElement.setAttribute("data-focus-trap-listener", "true")
        modalElement.addEventListener("keydown") { ev ->
            val ke = ev as? com.nexustools.genericui.event.KeyEvent
            if (ke != null && ke.key.equals("Tab", ignoreCase = true) && activeFocusTrapModals.lastOrNull() === modalElement) {
                cycleModalTabFocus(modalElement, ke.shiftKey)
            }
        }
    }
}

internal fun WebBrowserDomBridge.unregisterHeadlessModalFocusTrap(modalElement: WebDomElement) {
    activeFocusTrapModals.remove(modalElement)
    modalElement.removeAttribute("data-focus-trap-active")
    val nextTop = activeFocusTrapModals.lastOrNull()
    focusedModalElementState = if (nextTop != null) {
        findFocusableDescendants(nextTop).firstOrNull() ?: nextTop
    } else {
        null
    }
}

internal fun computeOverscrollStretchScale(overscrollPx: Double): Double {
    val absDelta = kotlin.math.abs(overscrollPx)
    if (absDelta <= 0.5) return 1.0
    val normalized = (absDelta / 220.0).coerceIn(0.0, 4.0)
    // Smooth saturating curve: x / (1 + x) * maxStretch
    val ratio = normalized / (1.0 + normalized)
    val stretch = (ratio * 0.14).coerceIn(0.0, 0.14)
    return kotlin.math.round((1.0 + stretch) * 10000.0) / 10000.0
}

internal fun WebBrowserDomBridge.attachHeadlessOverscrollStretch(
    scrollElement: WebDomElement,
    contentViewport: WebDomElement
) {
    if (scrollElement.getAttribute("data-overscroll-attached") == "true") return
    scrollElement.setAttribute("data-overscroll-attached", "true")
    scrollElement.setAttribute("data-overscroll-stretch", "1.0")
    if (isBrowserEnvironment) return
    scrollElement.style["overscroll-behavior"] = "contain"

    var dragging = false
    var dragStartX = 0f
    var dragStartY = 0f

    fun isHorizontal(): Boolean =
        scrollElement.getStyle("overflow-x") == "auto" && scrollElement.getStyle("overflow-y") != "auto"

    fun applyStretch(overscrollDelta: Double) {
        val horiz = isHorizontal()
        val scale = computeOverscrollStretchScale(overscrollDelta)
        if (scale <= 1.0001) {
            contentViewport.setStyle("transition", "transform 260ms cubic-bezier(0.22, 1, 0.36, 1)")
            contentViewport.setStyle("transform", if (horiz) "scaleX(1)" else "scaleY(1)")
            scrollElement.setAttribute("data-overscroll-stretch", "1.0")
            scrollElement.removeAttribute("data-overscroll-edge")
            return
        }
        val origin = if (horiz) {
            if (overscrollDelta > 0) "0% 50%" else "100% 50%"
        } else {
            if (overscrollDelta > 0) "50% 0%" else "50% 100%"
        }
        val edge = if (horiz) {
            if (overscrollDelta > 0) "start" else "end"
        } else {
            if (overscrollDelta > 0) "top" else "bottom"
        }
        contentViewport.setStyle("transform-origin", origin)
        contentViewport.setStyle("transition", "none")
        contentViewport.setStyle("transform", if (horiz) "scaleX($scale)" else "scaleY($scale)")
        scrollElement.setAttribute("data-overscroll-stretch", scale.toString())
        scrollElement.setAttribute("data-overscroll-edge", edge)
    }

    fun releaseStretch() {
        val horiz = isHorizontal()
        dragging = false
        contentViewport.setStyle("transition", "transform 260ms cubic-bezier(0.22, 1, 0.36, 1)")
        contentViewport.setStyle("transform", if (horiz) "scaleX(1)" else "scaleY(1)")
        scrollElement.setAttribute("data-overscroll-stretch", "1.0")
        scrollElement.removeAttribute("data-overscroll-edge")
    }

    scrollElement.addEventListener("pointerdown") { ev ->
        val pe = ev as? com.nexustools.genericui.event.PointerEvent ?: return@addEventListener
        dragging = true
        dragStartX = pe.x
        dragStartY = pe.y
    }

    scrollElement.addEventListener("pointermove") { ev ->
        if (!dragging) return@addEventListener
        val pe = ev as? com.nexustools.genericui.event.PointerEvent ?: return@addEventListener
        val horiz = isHorizontal()
        val delta = if (horiz) (pe.x - dragStartX).toDouble() else (pe.y - dragStartY).toDouble()
        val scrollPos = if (horiz) scrollElement.scrollLeft else scrollElement.scrollTop
        val clientExt = if (horiz) scrollElement.clientWidth else scrollElement.clientHeight
        val totalExt = if (horiz) scrollElement.scrollWidth else scrollElement.scrollHeight
        val atStart = scrollPos <= 1.0
        val atEnd = (scrollPos + clientExt) >= (totalExt - 2).coerceAtLeast(0)
        if (atStart && delta > 0.0) {
            applyStretch(delta)
        } else if (atEnd && delta < 0.0) {
            applyStretch(delta)
        } else if (scrollElement.getAttribute("data-overscroll-stretch") != "1.0") {
            applyStretch(0.0)
        }
    }

    scrollElement.addEventListener("pointerup") {
        if (dragging || scrollElement.getAttribute("data-overscroll-stretch") != "1.0") {
            releaseStretch()
        }
    }

    scrollElement.addEventListener("mouseleave") {
        if (dragging || scrollElement.getAttribute("data-overscroll-stretch") != "1.0") {
            releaseStretch()
        }
    }
}

private var activeHeadlessPointerCaptureMove: ((com.nexustools.genericui.event.PointerEvent) -> Unit)? = null
private var activeHeadlessPointerCaptureUp: ((com.nexustools.genericui.event.PointerEvent?) -> Unit)? = null

internal fun dispatchHeadlessPointerCaptureMove(event: com.nexustools.genericui.event.PointerEvent): Boolean {
    val move = activeHeadlessPointerCaptureMove ?: return false
    move(event)
    return true
}

internal fun dispatchHeadlessPointerCaptureUp(event: com.nexustools.genericui.event.PointerEvent?): Boolean {
    val up = activeHeadlessPointerCaptureUp ?: return false
    up(event)
    return true
}

internal var headlessAppBadgeHandler: ((badge: String?) -> Boolean)? = null
internal var headlessDocumentThemeState: String = "dark"
internal var headlessDocumentColorSchemeState: String = "dark"
internal val headlessDocumentThemeClassesState = linkedSetOf("bs-theme-dark")

internal fun recordDocumentThemeState(theme: String): String {
    val resolved = if (theme.trim().lowercase() == "light") "light" else "dark"
    headlessDocumentThemeState = resolved
    headlessDocumentColorSchemeState = resolved
    headlessDocumentThemeClassesState.clear()
    headlessDocumentThemeClassesState.add(if (resolved == "light") "bs-theme-light" else "bs-theme-dark")
    return resolved
}

val WebBrowserDomBridge.lastDocumentTheme: String
    get() = headlessDocumentThemeState

val WebBrowserDomBridge.lastDocumentColorScheme: String
    get() = headlessDocumentColorSchemeState

val WebBrowserDomBridge.lastDocumentThemeClasses: Set<String>
    get() = headlessDocumentThemeClassesState.toSet()

internal fun WebBrowserDomBridge.setAppBadgeHandlerForTests(handler: ((badge: String?) -> Boolean)?) {
    headlessAppBadgeHandler = handler
}

internal fun WebBrowserDomBridge.hydrateUserDirEntry(
    dbNameOrApp: String,
    storeName: String,
    key: String,
    bytes: ByteArray
) {
    val dbName = resolveUserDirIndexedDbName(dbNameOrApp)
    val store = resolveUserDirObjectStoreName(storeName)
    val dbMap = userDirIndexedDbStores.getOrPut(dbName) {
        LinkedHashMap<String, LinkedHashMap<String, ByteArray>>().apply {
            put("config", LinkedHashMap())
            put("cache", LinkedHashMap())
        }
    }
    val objectStore = dbMap.getOrPut(store) { LinkedHashMap() }
    if (!objectStore.containsKey(key)) {
        objectStore[key] = bytes.copyOf()
    }
}

private const val RECORD_MAGIC_0: Byte = 'G'.code.toByte()
private const val RECORD_MAGIC_1: Byte = 'D'.code.toByte()
private const val RECORD_MAGIC_2: Byte = 'B'.code.toByte()
private const val RECORD_MAGIC_3: Byte = 1

internal fun encodeDatabaseRecordBytes(record: DatabaseRecord): ByteArray {
    val parts = ArrayList<ByteArray>(record.values.size * 3 + 4)
    var totalSize = 12
    val keyBytes = record.key.encodeToByteArray()
    totalSize += keyBytes.size

    for ((colName, dbVal) in record.values) {
        val nameBytes = colName.encodeToByteArray()
        val payloadBytes = when {
            dbVal.isNull || dbVal.type == null -> ByteArray(0)
            dbVal.type == DatabaseColumnType.STRING -> (dbVal.stringValue ?: "").encodeToByteArray()
            dbVal.type == DatabaseColumnType.INT64 -> longToBigEndian(dbVal.longValue ?: 0L)
            dbVal.type == DatabaseColumnType.FLOAT64 -> longToBigEndian((dbVal.doubleValue ?: 0.0).toRawBits())
            dbVal.type == DatabaseColumnType.BOOLEAN -> byteArrayOf(if (dbVal.booleanValue == true) 1 else 0)
            dbVal.type == DatabaseColumnType.BLOB -> dbVal.blobValue?.toByteArray() ?: ByteArray(0)
            else -> ByteArray(0)
        }
        parts.add(nameBytes)
        parts.add(byteArrayOf(dbValTypeTag(dbVal)))
        parts.add(payloadBytes)
        totalSize += 4 + nameBytes.size + 1 + 4 + payloadBytes.size
    }

    val out = ByteArray(totalSize)
    var pos = 0
    out[pos++] = RECORD_MAGIC_0
    out[pos++] = RECORD_MAGIC_1
    out[pos++] = RECORD_MAGIC_2
    out[pos++] = RECORD_MAGIC_3
    pos = writeIntBE(out, pos, keyBytes.size)
    keyBytes.copyInto(out, pos)
    pos += keyBytes.size
    pos = writeIntBE(out, pos, record.values.size)
    var i = 0
    while (i < parts.size) {
        val nameBytes = parts[i++]
        val tagByte = parts[i++][0]
        val payloadBytes = parts[i++]
        pos = writeIntBE(out, pos, nameBytes.size)
        nameBytes.copyInto(out, pos)
        pos += nameBytes.size
        out[pos++] = tagByte
        pos = writeIntBE(out, pos, payloadBytes.size)
        payloadBytes.copyInto(out, pos)
        pos += payloadBytes.size
    }
    return out
}

internal fun decodeDatabaseRecordBytes(bytes: ByteArray): DatabaseRecord {
    require(
        bytes.size >= 12 &&
            bytes[0] == RECORD_MAGIC_0 &&
            bytes[1] == RECORD_MAGIC_1 &&
            bytes[2] == RECORD_MAGIC_2 &&
            bytes[3] == RECORD_MAGIC_3
    ) { "Invalid encoded IndexedDB DatabaseRecord header" }
    var pos = 4
    val keyLen = readIntBE(bytes, pos)
    pos += 4
    val key = bytes.decodeToString(pos, pos + keyLen)
    pos += keyLen
    val count = readIntBE(bytes, pos)
    pos += 4
    val values = LinkedHashMap<String, DatabaseValue>(count)
    for (i in 0 until count) {
        val nameLen = readIntBE(bytes, pos)
        pos += 4
        val name = bytes.decodeToString(pos, pos + nameLen)
        pos += nameLen
        val tag = bytes[pos++].toInt() and 0xFF
        val payloadLen = readIntBE(bytes, pos)
        pos += 4
        val dbValue = when (tag) {
            1 -> DatabaseValue.of(bytes.decodeToString(pos, pos + payloadLen))
            2 -> DatabaseValue.of(readLongBE(bytes, pos))
            3 -> DatabaseValue.of(Double.fromBits(readLongBE(bytes, pos)))
            4 -> DatabaseValue.of(payloadLen > 0 && bytes[pos].toInt() != 0)
            5 -> DatabaseValue.of(KNodeBuffer.wrap(bytes.copyOfRange(pos, pos + payloadLen)))
            else -> DatabaseValue.Null
        }
        pos += payloadLen
        values[name] = dbValue
    }
    return DatabaseRecord(key = key, values = values)
}

private fun dbValTypeTag(v: DatabaseValue): Byte = when {
    v.isNull || v.type == null -> 0
    v.type == DatabaseColumnType.STRING -> 1
    v.type == DatabaseColumnType.INT64 -> 2
    v.type == DatabaseColumnType.FLOAT64 -> 3
    v.type == DatabaseColumnType.BOOLEAN -> 4
    v.type == DatabaseColumnType.BLOB -> 5
    else -> 0
}

private fun writeIntBE(buf: ByteArray, offset: Int, value: Int): Int {
    buf[offset] = (value ushr 24).toByte()
    buf[offset + 1] = (value ushr 16).toByte()
    buf[offset + 2] = (value ushr 8).toByte()
    buf[offset + 3] = value.toByte()
    return offset + 4
}

private fun readIntBE(buf: ByteArray, offset: Int): Int =
    ((buf[offset].toInt() and 0xFF) shl 24) or
        ((buf[offset + 1].toInt() and 0xFF) shl 16) or
        ((buf[offset + 2].toInt() and 0xFF) shl 8) or
        (buf[offset + 3].toInt() and 0xFF)

private fun longToBigEndian(value: Long): ByteArray = ByteArray(8).also { buf ->
    for (i in 0 until 8) {
        buf[i] = (value ushr ((7 - i) * 8)).toByte()
    }
}

private fun readLongBE(buf: ByteArray, offset: Int): Long {
    var acc = 0L
    for (i in 0 until 8) {
        acc = (acc shl 8) or (buf[offset + i].toLong() and 0xFFL)
    }
    return acc
}

internal fun buildBrowserPointerEvent(
    clientX: Float,
    clientY: Float,
    rectLeft: Float = 0f,
    rectTop: Float = 0f,
    button: Int = 0,
    buttonsMask: Int = 0,
    pressure: Float = 0.5f,
    pointerId: Int = 0,
    isPrimary: Boolean = true,
    shiftKey: Boolean = false,
    ctrlKey: Boolean = false,
    altKey: Boolean = false,
    metaKey: Boolean = false,
    clickCount: Int = 1
): com.nexustools.genericui.event.PointerEvent = com.nexustools.genericui.event.PointerEvent(
    x = clientX - rectLeft,
    y = clientY - rectTop,
    screenX = clientX,
    screenY = clientY,
    button = button,
    buttonsMask = buttonsMask,
    pressure = pressure,
    pointerId = pointerId,
    isPrimary = isPrimary,
    shiftKey = shiftKey,
    ctrlKey = ctrlKey,
    altKey = altKey,
    metaKey = metaKey,
    clickCount = clickCount.coerceAtLeast(1)
)

internal fun buildBrowserWheelEvent(
    clientX: Float,
    clientY: Float,
    rectLeft: Float = 0f,
    rectTop: Float = 0f,
    deltaX: Float = 0f,
    deltaY: Float = 0f,
    deltaZ: Float = 0f,
    shiftKey: Boolean = false,
    ctrlKey: Boolean = false,
    altKey: Boolean = false,
    metaKey: Boolean = false
): com.nexustools.genericui.event.WheelEvent = com.nexustools.genericui.event.WheelEvent(
    x = clientX - rectLeft,
    y = clientY - rectTop,
    deltaX = deltaX,
    deltaY = deltaY,
    deltaZ = deltaZ,
    shiftKey = shiftKey,
    ctrlKey = ctrlKey,
    altKey = altKey,
    metaKey = metaKey
)
