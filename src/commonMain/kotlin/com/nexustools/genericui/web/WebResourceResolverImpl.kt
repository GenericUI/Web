package com.nexustools.genericui.web

import com.nexustools.genericui.res.DataUrlCodec
import com.nexustools.genericui.res.DrawableResource
import com.nexustools.genericui.res.Resources
import com.nexustools.genericui.resources.ResourceType
import com.nexustools.genericui.resources.DefaultResourceResolverNativeImpl
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.style.css.StyleSheetRegistry
import com.nexustools.knode.KNode
import com.nexustools.knode.io.KNodeReadable
import com.nexustools.knode.modules.stream.KNodeStream
import kotlinx.coroutines.CancellationException

/**
 * Web (`:web`) implementation of [com.nexustools.genericui.resources.ResourceResolverNativeImpl]
 * that resolves preloaded [ResourceID] handles (`STYLE`, `DRAWABLE`, `RAW`, `FONT`, `XML`, `STRING`)
 * from [WebBrowserDomBridge] (`window.__GENERICUI_PRELOADED_RESOURCES__`) and [Resources.activeTable]
 * to `data:<mimeType>;base64,...` Data-URLs, falling back to relative Web asset paths when not preloaded.
 */
internal class WebResourceResolverImpl : DefaultResourceResolverNativeImpl() {

    init {
        ensureBuiltinsRegistered()
    }

    override fun resolveUrl(resId: ResourceID): String {
        ensureBuiltinsRegistered()
        return Companion.resolveResourceUrl(resId)
    }

    override fun resolveBytes(resId: ResourceID): ByteArray? =
        getRawBytes(resId)

    override fun resolveString(resId: ResourceID): String? =
        getText(resId) ?: super.resolveString(resId)

    override suspend fun openResourceStream(resId: ResourceID): KNodeReadable? {
        require(resId.type.isReadable) {
            "Resource ${resId.canonicalRelativePath} (${resId.type}) is not readable as a stream"
        }
        resolveBytes(resId)?.let { return KNodeStream.readableFromBytes(it) }
        resolveString(resId)?.let { return KNodeStream.readableFromBytes(it.encodeToByteArray()) }
        if (WebBrowserDomBridge.isBrowserEnvironment) {
            val url = resolveUrl(resId)
            if (url.isNotBlank() && !DataUrlCodec.isDataUrl(url)) {
                try {
                    val response = KNode.fetch.fetch(url).await()
                    if (response.ok) {
                        return response.body ?: KNodeStream.readableFromBuffer(response.bytes().await())
                    }
                } catch (err: CancellationException) {
                    throw err
                } catch (err: Throwable) {
                    println("[GenericUI:Web] Failed to fetch resource stream '$url': ${err.message ?: err::class.simpleName}")
                }
            }
        }
        return super.openResourceStream(resId)
    }

    /**
     * Asynchronously opens a [KNodeReadable] stream for a numeric resource ID [resId]
     * from [WebBrowserDomBridge] preloaded resources or [Resources.activeTable].
     */
    suspend fun openResourceStream(resId: Int): KNodeReadable? {
        val registered = Resources.activeTable.findResourceId(resId)
        if (registered != null) {
            return openResourceStream(registered)
        }
        val synthetic = ResourceID(
            id = resId,
            type = ResourceType.RAW,
            name = resId.toString(),
            relativePath = ""
        )
        return openResourceStream(synthetic)
    }

    /**
     * Resolves a [DrawableResource] for [id] from preloaded memory ([WebBrowserDomBridge]) or [Resources.activeTable].
     */
    fun getDrawable(id: ResourceID): DrawableResource? =
        Companion.resolveDrawable(id)

    /**
     * Resolves raw binary bytes for [id] from preloaded memory ([WebBrowserDomBridge]) or [Resources.activeTable].
     */
    fun getRawBytes(id: ResourceID): ByteArray? =
        Companion.resolveRawBytes(id)

    /**
     * Resolves UTF-8 text content for [id] from preloaded memory ([WebBrowserDomBridge]) or [Resources.activeTable].
     */
    fun getText(id: ResourceID): String? =
        Companion.resolveText(id)

    /**
     * Registers preloaded binary bytes for [id] into [WebBrowserDomBridge] so [resolveUrl],
     * [getRawBytes], [getDrawable], and [getText] resolve it immediately as a `data:` URL.
     */
    fun registerPreloadedResource(
        id: ResourceID,
        bytes: ByteArray,
        mimeType: String? = null,
        text: String? = null
    ) {
        Companion.registerPreloadedResource(id, bytes, mimeType, text)
    }

    /**
     * Registers preloaded UTF-8 text (such as CSS or SVG) for [id] into [WebBrowserDomBridge].
     */
    fun registerPreloadedResource(
        id: ResourceID,
        text: String,
        mimeType: String? = null
    ) {
        Companion.registerPreloadedResource(id, text.encodeToByteArray(), mimeType, text)
    }

    companion object {

        internal fun ensureBuiltinsRegistered() {
            Resources.ensureBuiltInResourcesRegistered()
        }

        fun registerPreloadedResource(
            id: ResourceID,
            bytes: ByteArray,
            mimeType: String? = null,
            text: String? = null
        ) {
            val resolvedMime = mimeType?.trim()?.takeIf { it.isNotEmpty() } ?: inferMimeType(id, bytes)
            for (key in candidateKeysFor(id)) {
                WebBrowserDomBridge.registerPreloadedResource(key, resolvedMime, bytes, text)
            }
        }

        fun registerPreloadedResource(
            id: ResourceID,
            text: String,
            mimeType: String? = null
        ) {
            registerPreloadedResource(id, text.encodeToByteArray(), mimeType, text)
        }

        fun resolveResourceUrl(resId: ResourceID): String {
            val registered = findRegisteredResourceId(resId)
            val candidates = candidateKeysFor(registered, resId)

            for (key in candidates) {
                val preloadedUrl = if (registered.type == ResourceType.DRAWABLE) {
                    WebBrowserDomBridge.getPreloadedImageUrl(key)
                        ?: WebBrowserDomBridge.getPreloadedResourceUrl(key)
                } else {
                    WebBrowserDomBridge.getPreloadedResourceUrl(key)
                }
                if (!preloadedUrl.isNullOrBlank() && !DataUrlCodec.isDataUrl(preloadedUrl)) {
                    return preloadedUrl
                }
            }

            for (key in candidates) {
                val preloadedDataUrl = WebBrowserDomBridge.getPreloadedResourceDataUrl(key)
                if (!preloadedDataUrl.isNullOrBlank() && DataUrlCodec.isDataUrl(preloadedDataUrl)) {
                    if (registered.type == ResourceType.STYLE && !preloadedDataUrl.startsWith("data:text/css", ignoreCase = true)) {
                        val decoded = DataUrlCodec.decodeBytes(preloadedDataUrl)
                        if (decoded != null) {
                            return DataUrlCodec.encodeBytes(decoded, "text/css")
                        }
                    }
                    return preloadedDataUrl
                }
                val preloadedBytes = WebBrowserDomBridge.getPreloadedResourceBytes(key)
                if (preloadedBytes != null) {
                    return DataUrlCodec.encodeBytes(preloadedBytes, inferMimeType(registered, preloadedBytes))
                }
                val preloadedText = WebBrowserDomBridge.getPreloadedResourceText(key)
                if (preloadedText != null) {
                    return DataUrlCodec.encodeUtf8Text(preloadedText, inferMimeType(registered))
                }
            }

            tryLoadNodeStagedResourceBytes(registered, resId, candidates)?.let { loadedBytes ->
                return DataUrlCodec.encodeBytes(loadedBytes, inferMimeType(registered, loadedBytes))
            }

            if (registered.type == ResourceType.STYLE) {
                val sheet = StyleSheetRegistry.resolveByResourceId(registered)
                    ?: Resources.getStyleSheet(registered)
                if (sheet != null) {
                    for (pathKey in listOf(sheet.cssResourcePath, sheet.sourcePath)) {
                        if (pathKey.isNotBlank()) {
                            WebBrowserDomBridge.getPreloadedResourceUrl(pathKey)
                                ?.takeIf { it.isNotBlank() && !DataUrlCodec.isDataUrl(it) }
                                ?.let { return it }
                        }
                    }
                    val cssSource = sheet.rawCss.ifBlank { sheet.styleSheet.sourceCssText }
                    if (cssSource.isNotBlank()) {
                        return DataUrlCodec.encodeUtf8Text(cssSource, "text/css")
                    }
                    for (pathKey in listOf(sheet.cssResourcePath, sheet.sourcePath)) {
                        if (pathKey.isNotBlank()) {
                            WebBrowserDomBridge.getPreloadedResourceDataUrl(pathKey)?.let { return it }
                            WebBrowserDomBridge.getPreloadedResourceText(pathKey)?.let {
                                return DataUrlCodec.encodeUtf8Text(it, "text/css")
                            }
                        }
                    }
                }
            }

            return fallbackRelativeAssetPath(registered, resId)
        }

        fun resolveRawBytes(id: ResourceID): ByteArray? {
            val registered = findRegisteredResourceId(id)
            val candidates = candidateKeysFor(registered, id)
            for (key in candidates) {
                WebBrowserDomBridge.getPreloadedResourceBytes(key)?.let { return it }
                WebBrowserDomBridge.getPreloadedResourceDataUrl(key)?.let { url ->
                    DataUrlCodec.decodeBytes(url)?.let { return it }
                }
                WebBrowserDomBridge.getPreloadedResourceText(key)?.let { text ->
                    return text.encodeToByteArray()
                }
            }
            tryLoadNodeStagedResourceBytes(registered, id, candidates)?.let { return it }
            if (registered.type == ResourceType.STYLE) {
                val sheet = StyleSheetRegistry.resolveByResourceId(registered)
                    ?: Resources.getStyleSheet(registered)
                val css = sheet?.rawCss?.ifBlank { sheet.styleSheet.sourceCssText }.orEmpty()
                if (css.isNotEmpty()) {
                    return css.encodeToByteArray()
                }
            }
            return null
        }

        fun resolveText(id: ResourceID): String? {
            val registered = findRegisteredResourceId(id)
            val candidates = candidateKeysFor(registered, id)
            for (key in candidates) {
                WebBrowserDomBridge.getPreloadedResourceText(key)?.let { return it }
                WebBrowserDomBridge.getPreloadedResourceBytes(key)?.let { bytes ->
                    return try {
                        bytes.decodeToString()
                    } catch (_: Throwable) {
                        null
                    }
                }
                WebBrowserDomBridge.getPreloadedResourceDataUrl(key)?.let { url ->
                    DataUrlCodec.decodeUtf8Text(url)?.let { return it }
                }
            }
            tryLoadNodeStagedResourceBytes(registered, id, candidates)?.let { bytes ->
                return try {
                    bytes.decodeToString()
                } catch (_: Throwable) {
                    null
                }
            }
            Resources.activeTable.getStringOrNull(registered)?.let { return it }
            if (registered.type == ResourceType.STYLE) {
                val sheet = StyleSheetRegistry.resolveByResourceId(registered)
                    ?: Resources.getStyleSheet(registered)
                val css = sheet?.rawCss?.ifBlank { sheet.styleSheet.sourceCssText }.orEmpty()
                if (css.isNotEmpty()) return css
            }
            return null
        }

        fun resolveDrawable(id: ResourceID): DrawableResource? {
            val registered = findRegisteredResourceId(id)
            val existing = Resources.activeTable.getDrawable(registered)
            if (existing != null) {
                return existing
            }
            val candidates = candidateKeysFor(registered, id)
            for (key in candidates) {
                val preloadedUrl = WebBrowserDomBridge.getPreloadedImageUrl(key)
                    ?: WebBrowserDomBridge.getPreloadedResourceUrl(key)
                val dataUrl = WebBrowserDomBridge.getPreloadedResourceDataUrl(key)
                val bytes = WebBrowserDomBridge.getPreloadedResourceBytes(key)
                val text = WebBrowserDomBridge.getPreloadedResourceText(key)
                if (!preloadedUrl.isNullOrBlank() || dataUrl != null || bytes != null || text != null) {
                    return buildDrawableFromPreloaded(
                        registered = registered,
                        existing = null,
                        urlOrDataUrl = preloadedUrl ?: dataUrl,
                        bytes = bytes
                    )
                }
            }
            tryLoadNodeStagedResourceBytes(registered, id, candidates)?.let { loadedBytes ->
                return buildDrawableFromPreloaded(
                    registered = registered,
                    existing = null,
                    urlOrDataUrl = null,
                    bytes = loadedBytes
                )
            }
            return null
        }

        private fun tryLoadNodeStagedResourceBytes(
            registered: ResourceID,
            original: ResourceID = registered,
            candidates: List<String> = candidateKeysFor(registered, original)
        ): ByteArray? {
            if (WebBrowserDomBridge.isBrowserEnvironment) return null
            val probeKeys = linkedSetOf<String>()
            registered.canonicalRelativePath.takeIf { it.isNotBlank() }?.let { probeKeys.add(it) }
            registered.relativePath.takeIf { it.isNotBlank() }?.let { probeKeys.add(it) }
            original.canonicalRelativePath.takeIf { it.isNotBlank() }?.let { probeKeys.add(it) }
            original.relativePath.takeIf { it.isNotBlank() }?.let { probeKeys.add(it) }
            probeKeys.addAll(candidates)
            for (key in probeKeys) {
                val loaded = WebBrowserDomBridge.readNodeStagedResourceBytes(key)
                if (loaded != null) {
                    val mime = inferMimeType(registered, loaded)
                    registerPreloadedResource(registered, loaded, mime)
                    if (original != registered) {
                        registerPreloadedResource(original, loaded, mime)
                    }
                    return loaded
                }
            }
            return null
        }

        private fun buildDrawableFromPreloaded(
            registered: ResourceID,
            existing: DrawableResource?,
            urlOrDataUrl: String?,
            bytes: ByteArray?
        ): DrawableResource {
            val mime = (urlOrDataUrl?.takeIf { DataUrlCodec.isDataUrl(it) }?.let { DataUrlCodec.extractMimeType(it) })
                ?: (urlOrDataUrl?.substringBefore('?')?.substringBefore('#')?.let { DataUrlCodec.guessMimeType(it, "drawable") })
                ?: inferMimeType(registered, bytes)
            val format = when {
                mime.contains("svg", ignoreCase = true) -> "svg"
                mime.contains("png", ignoreCase = true) -> "png"
                mime.contains("jpeg", ignoreCase = true) || mime.contains("jpg", ignoreCase = true) -> "jpg"
                mime.contains("webp", ignoreCase = true) -> "webp"
                mime.contains("gif", ignoreCase = true) -> "gif"
                mime.contains("icon", ignoreCase = true) -> "ico"
                else -> existing?.format?.ifBlank { "png" } ?: "png"
            }
            return DrawableResource(
                resId = registered,
                format = format,
                viewBoxWidth = existing?.viewBoxWidth ?: 24f,
                viewBoxHeight = existing?.viewBoxHeight ?: 24f
            )
        }

        internal fun findRegisteredResourceId(resId: ResourceID): ResourceID =
            Resources.activeTable.findResourceId(resId.id)
                ?: Resources.activeTable.findResourceId(resId.type, resId.name)
                ?: resId

        internal fun candidateKeysFor(primary: ResourceID, secondary: ResourceID = primary): List<String> {
            val keys = linkedSetOf<String>()
            for (r in listOf(primary, secondary)) {
                keys.add(r.id.toString())
                keys.add("res://${r.id}")
                keys.add(r.canonicalRelativePath)
                keys.add("res://${r.canonicalRelativePath}")
                keys.add(r.canonicalStem)
                keys.add("res://${r.canonicalStem}")
                if (r.name.isNotBlank()) {
                    keys.add("res://${r.type.directoryName}/${r.name}")
                }
                if (r.relativePath.isNotBlank()) {
                    keys.add(r.relativePath)
                    val cleanRel = r.relativePath.trim().replace('\\', '/').removePrefix("/")
                    keys.add(cleanRel)
                    keys.add("app/$cleanRel")
                    keys.add("gui/$cleanRel")
                    keys.add("res/$cleanRel")
                    if (cleanRel.startsWith("app/") || cleanRel.startsWith("gui/") || cleanRel.startsWith("res/")) {
                        keys.add(cleanRel.substring(4))
                    }
                    if (r.type == ResourceType.STYLE) {
                        val normalizedCss = WebStyleSheetManager.normalizeCssHref(cleanRel)
                        keys.add(normalizedCss)
                        keys.add("app/$normalizedCss")
                        keys.add("gui/$normalizedCss")
                        keys.add("res/$normalizedCss")
                    }
                }
                if (r.name.isNotBlank()) {
                    keys.add(r.name)
                    keys.add("${r.type.directoryName}/${r.name}")
                    keys.add("app/${r.type.directoryName}/${r.name}")
                    keys.add("gui/${r.type.directoryName}/${r.name}")
                    keys.add("res/${r.type.directoryName}/${r.name}")
                    keys.add("@${r.type.directoryName}/${r.name}")
                    if (r.type == ResourceType.STYLE) {
                        keys.add("styles/${r.name}.css")
                        keys.add("app/styles/${r.name}.css")
                        keys.add("res/styles/${r.name}.css")
                        keys.add("styles/${r.name}.scss")
                    }
                }
            }
            keys.add(fallbackRelativeAssetPath(primary, secondary))
            return keys.filter { it.isNotBlank() }
        }

        internal fun inferMimeType(resId: ResourceID, bytes: ByteArray? = null): String {
            if (resId.type == ResourceType.STYLE) {
                return "text/css"
            }
            if (bytes != null) {
                sniffImageOrTextMimeType(bytes)?.let { return it }
            }
            if (resId.type == ResourceType.DRAWABLE) {
                val drawable = Resources.activeTable.getDrawable(resId)
                if (drawable != null && drawable.format.isNotBlank()) {
                    return DataUrlCodec.guessMimeType(drawable.format, "drawable")
                }
            }
            val pathOrName = resId.relativePath.ifBlank { resId.name }
            return DataUrlCodec.guessMimeType(pathOrName, resId.type.directoryName)
        }

        private fun sniffImageOrTextMimeType(bytes: ByteArray): String? {
            if (bytes.size >= 8 &&
                bytes[0] == 0x89.toByte() &&
                bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() &&
                bytes[3] == 0x47.toByte()
            ) {
                return "image/png"
            }
            if (bytes.size >= 3 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xD8.toByte() &&
                bytes[2] == 0xFF.toByte()
            ) {
                return "image/jpeg"
            }
            if (bytes.size >= 6 &&
                bytes[0] == 'G'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte()
            ) {
                return "image/gif"
            }
            if (bytes.size >= 12 &&
                bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() &&
                bytes[9] == 'E'.code.toByte() &&
                bytes[10] == 'B'.code.toByte() &&
                bytes[11] == 'P'.code.toByte()
            ) {
                return "image/webp"
            }
            val head = try {
                bytes.copyOfRange(0, minOf(bytes.size, 128)).decodeToString().trimStart()
            } catch (_: Throwable) {
                null
            }
            if (head != null && (head.startsWith("<svg", ignoreCase = true) || head.contains("<svg", ignoreCase = true))) {
                return "image/svg+xml"
            }
            return null
        }

        internal fun fallbackRelativeAssetPath(registered: ResourceID, original: ResourceID = registered): String {
            val relPath = registered.relativePath.ifEmpty { original.relativePath }
                .trim()
                .replace('\\', '/')
                .removePrefix("/")
            if (registered.type == ResourceType.STYLE) {
                if (relPath.isNotBlank()) {
                    val normalized = WebStyleSheetManager.normalizeCssHref(relPath)
                    return if (normalized.startsWith("gui/") || normalized.startsWith("app/") || normalized.startsWith("res/") || normalized.startsWith("http")) {
                        normalized
                    } else {
                        "${ResourceID.scopePrefixFromModuleByte(registered.moduleByte)}/$normalized"
                    }
                }
                return "${ResourceID.scopePrefixFromModuleByte(registered.moduleByte)}/styles/${registered.name.ifBlank { "style_${registered.id}" }}.css"
            }
            if (relPath.startsWith("gui/") || relPath.startsWith("app/") || relPath.startsWith("res/") || relPath == WebNamespaceSpec.DEFAULT_NAMESPACE_XML_FILENAME) {
                return relPath
            }
            if (relPath.isNotBlank()) {
                return "${ResourceID.scopePrefixFromModuleByte(registered.moduleByte)}/$relPath"
            }
            val drawable = Resources.activeTable.getDrawable(registered)
            val ext = drawable?.format?.ifEmpty { "svg" } ?: when (registered.type) {
                ResourceType.DRAWABLE -> "svg"
                ResourceType.FONT -> "ttf"
                ResourceType.XML -> "xml"
                else -> "bin"
            }
            val fileName = "${registered.name}.$ext"
            val prefix = ResourceID.scopePrefixFromModuleByte(registered.moduleByte)
            return "$prefix/${registered.type.directoryName}/$fileName"
        }
    }
}
