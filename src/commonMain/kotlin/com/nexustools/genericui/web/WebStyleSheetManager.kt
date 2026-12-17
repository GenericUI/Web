package com.nexustools.genericui.web

import com.nexustools.genericui.component.shell.IApplication
import com.nexustools.genericui.core.AbstractComponent
import com.nexustools.genericui.enums.system.BackendTarget
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.res.DataUrlCodec
import com.nexustools.genericui.res.Resources
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.style.css.BackendStyleMask
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.CssStyleSheet
import com.nexustools.genericui.style.css.PrecompiledStyleSheet
import com.nexustools.genericui.style.css.StyleSheetRegistry
import com.nexustools.genericui.style.theme.SystemThemeDetector
import com.nexustools.genericui.style.theme.ThemeConfig
import com.nexustools.genericui.style.theme.ThemeStyleSheetRegistry

/**
 * Manages `<link rel="stylesheet" href="...">` elements in `document.head` (via [WebBrowserDomBridge])
 * and in the `:web` application's root [WebDomElement] for headless inspection and HTML serialization.
 *
 * Resolves preloaded [ResourceID] stylesheets (`R.style.*`) from [WebBrowserDomBridge] /
 * [WebResourceResolverImpl] into `data:text/css;base64,...` Data-URLs and parses their CSS rules
 * into [CssStyleSheet] instances for [ComputedStyle] resolution.
 */
object WebStyleSheetManager {

    const val RUNTIME_THEME_STYLE_ID: String = "genericui-runtime-theme-css"

    private val activeLinksByHref = linkedMapOf<String, WebDomElement>()
    private val activeHrefsByResourceId = linkedMapOf<Int, String>()
    private val parsedStyleSheetsByResourceId = linkedMapOf<Int, CssStyleSheet>()
    private val parsedStyleSheetsByHref = linkedMapOf<String, CssStyleSheet>()
    private var runtimeThemeStyleElement: WebDomElement? = null

    private fun sanitizeCssTextForWeb(raw: String): String {
        if (raw.isBlank()) return ""
        if (BackendStyleMask.containsGenericUiBackendDirective(raw)) {
            return serializeCssStyleSheetToCss(
                CssStyleSheet.parse(raw, BackendTarget.Web).apply { sourceCssText = "" }
            )
        }
        return raw
    }

    private fun isBuiltInStyleSheetResourceId(resourceId: ResourceID): Boolean =
        resourceId.id == Resources.GENERICUI.id ||
            resourceId.id == Resources.BOOTSTRAP.id ||
            resourceId.id == Resources.BOOTSTRAP_ICONS.id

    private fun isBuiltInStyleSheetFileName(pathOrHref: String): Boolean {
        val clean = pathOrHref.trim().substringBefore('?').substringBefore('#').replace('\\', '/').substringAfterLast('/').lowercase()
        return clean == "genericui.css" ||
            clean == "bootstrap.min.css" ||
            clean == "bootstrap-icons.min.css"
    }

    private fun canonicalBuiltInHref(pathOrHref: String): String? {
        val clean = pathOrHref.trim().substringBefore('?').substringBefore('#').replace('\\', '/').substringAfterLast('/').lowercase()
        return when (clean) {
            "genericui.css" -> WebNamespaceSpec.DEFAULT_GENERICUI_CSS_FILENAME
            "bootstrap.min.css" -> WebNamespaceSpec.DEFAULT_BOOTSTRAP_CSS_URL
            "bootstrap-icons.min.css" -> WebNamespaceSpec.DEFAULT_BOOTSTRAP_ICONS_CSS_URL
            "genericui-theme.css" -> "gui/genericui-theme.css"
            else -> null
        }
    }

    /**
     * Normalizes a `.scss`, `.sass`, or `.css` path, logical stylesheet name, or `data:` URL
     * to its compiled `.css` href or Data-URL.
     */
    fun normalizeCssHref(pathOrName: String): String {
        val trimmed = pathOrName.trim()
        if (trimmed.isEmpty()) return ""
        if (DataUrlCodec.isDataUrl(trimmed)) return trimmed

        canonicalBuiltInHref(trimmed)?.let { return it }

        val clean = trimmed.replace('\\', '/').removePrefix("/")
        if (clean.isEmpty()) return ""
        return when {
            clean.endsWith(".scss", ignoreCase = true) -> clean.dropLast(5) + ".css"
            clean.endsWith(".sass", ignoreCase = true) -> clean.dropLast(5) + ".css"
            clean.endsWith(".css", ignoreCase = true) -> clean
            clean.contains('/') -> "$clean.css"
            else -> "styles/$clean.css"
        }
    }

    /**
     * Resolves the `data:text/css;base64,...` Data-URL (when preloaded in [WebBrowserDomBridge] /
     * [WebResourceResolverImpl] / [Resources.activeTable]) or fallback `.css` href for a [ResourceID] (`R.style.<name>`).
     */
    fun resolveCssHref(resourceId: ResourceID): String {
        if (isBuiltInStyleSheetResourceId(resourceId)) {
            resolvePreloadedExternalCssUrlForResource(resourceId)?.let { return it }
            return when (resourceId.id) {
                Resources.GENERICUI.id -> WebNamespaceSpec.DEFAULT_GENERICUI_CSS_FILENAME
                Resources.BOOTSTRAP.id -> WebNamespaceSpec.DEFAULT_BOOTSTRAP_CSS_URL
                Resources.BOOTSTRAP_ICONS.id -> WebNamespaceSpec.DEFAULT_BOOTSTRAP_ICONS_CSS_URL
                else -> normalizeCssHref(resourceId.relativePath)
            }
        }

        resolvePreloadedExternalCssUrlForResource(resourceId)?.let { return it }

        val resolvedFromResolver = WebResourceResolverImpl.resolveResourceUrl(resourceId)
        if (!DataUrlCodec.isDataUrl(resolvedFromResolver) && resolvedFromResolver.isNotBlank()) {
            val candidates = listOf(resourceId.canonicalRelativePath, resourceId.relativePath)
            for (c in candidates) {
                if (c.isNotBlank()) {
                    val preloaded = WebBrowserDomBridge.getPreloadedResourceUrl(c)
                    if (!preloaded.isNullOrBlank() && !DataUrlCodec.isDataUrl(preloaded)) {
                        return preloaded
                    }
                }
            }
        }
        if (DataUrlCodec.isDataUrl(resolvedFromResolver)) {
            return ensureCssDataUrl(resolvedFromResolver)
        }

        val registeredSheet = StyleSheetRegistry.resolveByResourceId(resourceId)
            ?: Resources.getStyleSheet(resourceId)
        if (registeredSheet != null) {
            val candidateHref = normalizeCssHref(registeredSheet.cssResourcePath)
            if (isBuiltInStyleSheetFileName(candidateHref)) {
                return candidateHref
            }
            resolvePreloadedExternalCssUrlByPath(candidateHref)?.let { return it }
            resolvePreloadedCssDataUrlByPath(candidateHref)?.let { return it }
            val cssText = sanitizeCssTextForWeb(
                registeredSheet.rawCss.ifBlank { registeredSheet.styleSheet.sourceCssText }
            )
            if (cssText.isNotBlank()) {
                return DataUrlCodec.encodeUtf8Text(cssText, "text/css")
            }
            val serializedFromRules = serializeCompiledStyleSheetToCss(registeredSheet)
            if (serializedFromRules.isNotBlank()) {
                return DataUrlCodec.encodeUtf8Text(serializedFromRules, "text/css")
            }
            return candidateHref
        }

        val tableEntry = Resources.activeTable.findResourceId(resourceId.id) ?: resourceId
        if (tableEntry.relativePath.isNotBlank()) {
            val candidateHref = normalizeCssHref(tableEntry.relativePath)
            if (isBuiltInStyleSheetFileName(candidateHref)) {
                return candidateHref
            }
            resolvePreloadedCssDataUrlByPath(candidateHref)?.let { return it }
            return candidateHref
        }
        if (tableEntry.name.isNotBlank()) {
            val candidateHref = normalizeCssHref("styles/${tableEntry.name}.css")
            resolvePreloadedCssDataUrlByPath(candidateHref)?.let { return it }
            return candidateHref
        }
        return normalizeCssHref("styles/style_${resourceId.id}.css")
    }

    /**
     * Resolves a CSS href or `data:text/css;base64,...` Data-URL for [styleSheet] without mounting
     * any `<link>` into the host `document.head` ([activeLinksByHref]).
     *
     * Used by [WebBookContainerImpl] so [com.nexustools.genericui.component.document.BookContainer]
     * stylesheets remain completely isolated inside the book `<iframe>`.
     */
    fun resolveIsolatedStyleSheetHref(styleSheet: PrecompiledStyleSheet): String {
        canonicalBuiltInHref(styleSheet.cssResourcePath)?.let { return it }
        canonicalBuiltInHref(styleSheet.sourcePath)?.let { return it }

        for (candidate in listOf(styleSheet.cssResourcePath, styleSheet.sourcePath, styleSheet.name)) {
            if (candidate.isNotBlank()) {
                resolvePreloadedExternalCssUrlByPath(candidate)?.let { return it }
            }
        }

        val inlineCss = sanitizeCssTextForWeb(
            styleSheet.rawCss.ifBlank { styleSheet.styleSheet.sourceCssText }
        )
        if (inlineCss.isNotBlank()) {
            return DataUrlCodec.encodeUtf8Text(inlineCss, "text/css")
        }

        val matchingResId = Resources.activeTable.findResourceId(
            com.nexustools.genericui.resources.ResourceType.STYLE,
            styleSheet.name
        )
        if (matchingResId != null) {
            val resolvedText = WebResourceResolverImpl.resolveText(matchingResId)
            if (!resolvedText.isNullOrBlank()) {
                val sanitizedText = sanitizeCssTextForWeb(resolvedText)
                if (sanitizedText.isNotBlank()) {
                    return DataUrlCodec.encodeUtf8Text(sanitizedText, "text/css")
                }
            }
            val resolvedUrl = WebResourceResolverImpl.resolveResourceUrl(matchingResId)
            if (DataUrlCodec.isDataUrl(resolvedUrl)) {
                return ensureCssDataUrl(resolvedUrl)
            }
        }

        for (candidate in listOf(
            styleSheet.sourcePath,
            styleSheet.cssResourcePath,
            styleSheet.name,
            "res://style/${styleSheet.name}"
        )) {
            if (candidate.isNotBlank()) {
                resolvePreloadedCssDataUrlByPath(candidate)?.let { return it }
            }
        }

        return resolveCssHref(styleSheet)
    }

    /**
     * Resolves the compiled `.css` href (when [PrecompiledStyleSheet.cssResourcePath] is present so `<head>` `<link>`
     * deduplication reuses the pre-packaged `<link id="genericui-compiled-sass-css">`) or `data:text/css;base64,...` Data-URL
     * for a [PrecompiledStyleSheet].
     */
    fun resolveCssHref(styleSheet: PrecompiledStyleSheet): String {
        for (candidate in listOf(styleSheet.cssResourcePath, styleSheet.sourcePath, styleSheet.name)) {
            if (candidate.isNotBlank()) {
                resolvePreloadedExternalCssUrlByPath(candidate)?.let { return it }
            }
        }
        canonicalBuiltInHref(styleSheet.cssResourcePath)?.let { canonical ->
            if (isBuiltInStyleSheetFileName(canonical)) {
                return canonical
            }
            resolvePreloadedCssDataUrlByPath(canonical)?.let { return it }
            resolvePreloadedCssDataUrlByPath(styleSheet.cssResourcePath)?.let { return it }
            val compiledThemeCss = serializeCompiledStyleSheetToCss(styleSheet)
            if (compiledThemeCss.isNotBlank()) {
                return DataUrlCodec.encodeUtf8Text(compiledThemeCss, "text/css")
            }
            return canonical
        }
        val inlineCss = sanitizeCssTextForWeb(
            styleSheet.rawCss.ifBlank { styleSheet.styleSheet.sourceCssText }
        )
        if (inlineCss.isNotBlank()) {
            return DataUrlCodec.encodeUtf8Text(inlineCss, "text/css")
        }
        for (candidate in listOf(styleSheet.sourcePath, styleSheet.cssResourcePath, styleSheet.name)) {
            if (candidate.isNotBlank()) {
                resolvePreloadedCssDataUrlByPath(candidate)?.let { return it }
            }
        }
        val compiledCss = serializeCompiledStyleSheetToCss(styleSheet)
        if (compiledCss.isNotBlank()) {
            return DataUrlCodec.encodeUtf8Text(compiledCss, "text/css")
        }
        if (styleSheet.cssResourcePath.isNotBlank()) {
            return normalizeCssHref(styleSheet.cssResourcePath)
        }
        return normalizeCssHref("styles/${styleSheet.name}.css")
    }

    internal fun serializeCompiledStyleSheetToCss(styleSheet: PrecompiledStyleSheet): String {
        val raw = styleSheet.rawCss.ifBlank { styleSheet.styleSheet.sourceCssText }
        if (raw.isNotBlank()) return sanitizeCssTextForWeb(raw)
        return serializeCssStyleSheetToCss(styleSheet.styleSheet, styleSheet.keyframes)
    }

    internal fun serializeCssStyleSheetToCss(
        cssStyleSheet: CssStyleSheet,
        extraKeyframes: Map<String, Map<String, Map<String, String>>> = emptyMap()
    ): String {
        val source = cssStyleSheet.sourceCssText
        if (source.isNotBlank()) return sanitizeCssTextForWeb(source)
        val webSheet = cssStyleSheet.filterForBackend(BackendTarget.Web)
        val rules = webSheet.rules
        val mergedKeyframes = linkedMapOf<String, Map<String, Map<String, String>>>()
        mergedKeyframes.putAll(webSheet.keyframes)
        mergedKeyframes.putAll(extraKeyframes)
        if (rules.isEmpty() && mergedKeyframes.isEmpty()) return ""

        return buildString {
            for (rule in rules) {
                if (!rule.matchesBackend(BackendTarget.Web)) continue
                val declarations: Map<String, String> = if (rule.declarations.isNotEmpty()) {
                    rule.declarations
                } else {
                    val compiled = rule.compiledStyle ?: continue
                    val translated = com.nexustools.genericui.web.style.WebCssStyleTranslator.toInlineCssDeclarations(compiled)
                    if (translated.isEmpty()) continue
                    translated.mapValues { (_, pair) ->
                        if (pair.second) "${pair.first} !important" else pair.first
                    }
                }
                val selector = escapeNamespaceSelectorColons(rule.selector)
                val minW = rule.mediaMinWidthPx
                val maxW = rule.mediaMaxWidthPx
                val mediaParts = buildList {
                    if (minW != null) add("(min-width: ${minW}px)")
                    if (maxW != null) add("(max-width: ${maxW}px)")
                }
                val hasMedia = mediaParts.isNotEmpty()
                if (hasMedia) {
                    append("@media ")
                    append(mediaParts.joinToString(" and "))
                    append(" { ")
                }
                append(selector)
                append(" { ")
                for ((prop, rawVal) in declarations) {
                    append(prop)
                    append(": ")
                    append(rawVal)
                    append("; ")
                }
                append('}')
                if (hasMedia) {
                    append(" }")
                }
                append('\n')
            }
            for ((kfName, steps) in mergedKeyframes) {
                if (kfName.isBlank() || steps.isEmpty()) continue
                append("@keyframes ")
                append(kfName)
                append(" {\n")
                for ((stepKey, props) in steps) {
                    append("  ")
                    append(stepKey)
                    append(" { ")
                    for ((prop, value) in props) {
                        append(prop)
                        append(": ")
                        append(value)
                        append("; ")
                    }
                    append("}\n")
                }
                append("}\n")
            }
        }
    }

    private fun escapeNamespaceSelectorColons(selector: String): String {
        if (!selector.contains("genericui:", ignoreCase = true)) return selector
        val sb = StringBuilder(selector.length + 8)
        var i = 0
        while (i < selector.length) {
            if (selector.regionMatches(i, "genericui:", 0, 10, ignoreCase = false) &&
                (i == 0 || selector[i - 1] != '\\') &&
                (i == 0 || selector[i - 1] != ':')
            ) {
                sb.append("genericui\\:")
                i += 10
            } else {
                sb.append(selector[i])
                i++
            }
        }
        return sb.toString()
    }

    private fun resolvePreloadedExternalCssUrlByPath(pathOrKey: String): String? {
        val trimmed = pathOrKey.trim()
        if (trimmed.isEmpty() || DataUrlCodec.isDataUrl(trimmed)) return null
        val norm = normalizeCssHref(trimmed)
        val candidates = linkedSetOf(trimmed, norm)
        if (norm.isNotEmpty() && !norm.startsWith("app/") && !norm.startsWith("gui/")) {
            candidates.add("app/$norm")
            candidates.add("gui/$norm")
        }
        for (key in candidates) {
            if (key.isBlank()) continue
            val url = WebBrowserDomBridge.getPreloadedResourceUrl(key)
            if (!url.isNullOrBlank() && !DataUrlCodec.isDataUrl(url)) {
                return url
            }
        }
        return null
    }

    private fun resolvePreloadedExternalCssUrlForResource(resourceId: ResourceID): String? {
        val registeredSheet = StyleSheetRegistry.resolveByResourceId(resourceId)
            ?: Resources.getStyleSheet(resourceId)
        val tableEntry = Resources.activeTable.findResourceId(resourceId.id) ?: resourceId
        val candidates = listOfNotNull(
            resourceId.id.toString(),
            tableEntry.canonicalRelativePath.takeIf { it.isNotBlank() },
            resourceId.canonicalRelativePath.takeIf { it.isNotBlank() },
            tableEntry.relativePath.takeIf { it.isNotBlank() },
            resourceId.relativePath.takeIf { it.isNotBlank() },
            registeredSheet?.cssResourcePath?.takeIf { it.isNotBlank() },
            registeredSheet?.sourcePath?.takeIf { it.isNotBlank() },
            tableEntry.name.takeIf { it.isNotBlank() }?.let { "styles/$it.css" }
        )
        for (candidate in candidates) {
            resolvePreloadedExternalCssUrlByPath(candidate)?.let { return it }
        }
        return null
    }

    private fun resolvePreloadedCssDataUrlByPath(pathOrKey: String): String? {
        val keys = listOf(pathOrKey, normalizeCssHref(pathOrKey))
        for (key in keys) {
            if (key.isBlank()) continue
            WebBrowserDomBridge.getPreloadedResourceDataUrl(key)?.let {
                if (DataUrlCodec.isDataUrl(it)) return ensureCssDataUrl(it)
            }
            WebBrowserDomBridge.getPreloadedResourceText(key)?.let {
                return DataUrlCodec.encodeUtf8Text(sanitizeCssTextForWeb(it), "text/css")
            }
            WebBrowserDomBridge.getPreloadedResourceBytes(key)?.let {
                return ensureCssDataUrl(DataUrlCodec.encodeBytes(it, "text/css"))
            }
        }
        return null
    }

    private fun ensureCssDataUrl(dataUrl: String): String {
        val normalized = if (dataUrl.startsWith("data:text/css", ignoreCase = true)) {
            dataUrl
        } else {
            val bytes = DataUrlCodec.decodeBytes(dataUrl) ?: return dataUrl
            DataUrlCodec.encodeBytes(bytes, "text/css")
        }
        val decoded = DataUrlCodec.decodeUtf8Text(normalized)
        if (!decoded.isNullOrBlank() && BackendStyleMask.containsGenericUiBackendDirective(decoded)) {
            return DataUrlCodec.encodeUtf8Text(sanitizeCssTextForWeb(decoded), "text/css")
        }
        return normalized
    }

    /**
     * Returns the deterministic DOM `id` for a stylesheet `<link>` element in `<head>`.
     */
    fun linkIdForHref(href: String): String {
        canonicalBuiltInHref(href)?.let { builtIn ->
            return when (builtIn) {
                WebNamespaceSpec.DEFAULT_GENERICUI_CSS_FILENAME -> "genericui-css"
                WebNamespaceSpec.DEFAULT_BOOTSTRAP_CSS_URL -> "genericui-bootstrap-css"
                WebNamespaceSpec.DEFAULT_BOOTSTRAP_ICONS_CSS_URL -> "genericui-bootstrap-icons-css"
                "gui/genericui-theme.css" -> "genericui-build-theme-css"
                else -> "genericui-stylesheet-$builtIn"
            }
        }
        val trimmedHref = href.trim()
        val normalized = if (DataUrlCodec.isDataUrl(trimmedHref)) {
            trimmedHref
        } else {
            normalizeCssHref(trimmedHref.substringBefore('?').substringBefore('#'))
        }
        canonicalBuiltInHref(normalized)?.let { builtIn ->
            return when (builtIn) {
                WebNamespaceSpec.DEFAULT_GENERICUI_CSS_FILENAME -> "genericui-css"
                WebNamespaceSpec.DEFAULT_BOOTSTRAP_CSS_URL -> "genericui-bootstrap-css"
                WebNamespaceSpec.DEFAULT_BOOTSTRAP_ICONS_CSS_URL -> "genericui-bootstrap-icons-css"
                "gui/genericui-theme.css" -> "genericui-build-theme-css"
                else -> "genericui-stylesheet-$builtIn"
            }
        }
        if (DataUrlCodec.isDataUrl(normalized)) {
            val hash = WebSha1Hasher.sha1Hex(normalized).take(16)
            return "genericui-stylesheet-data-$hash"
        }
        val slug = normalized.replace(Regex("[^a-zA-Z0-9_-]"), "-")
        return "genericui-stylesheet-$slug"
    }

    /**
     * Loads, parses, and attaches a stylesheet referenced by [resourceId] from preloaded memory
     * ([WebBrowserDomBridge] / [WebResourceResolverImpl] / [Resources.activeTable]), mounting a
     * `<link rel="stylesheet" href="...">` element in `<head>` and registering its parsed
     * [CssStyleSheet] rules for [ComputedStyle] resolution.
     */
    fun loadStyleSheet(
        resourceId: ResourceID,
        rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication
    ): PrecompiledStyleSheet {
        val isBuiltIn = isBuiltInStyleSheetResourceId(resourceId)
        val resolvedText = WebResourceResolverImpl.resolveText(resourceId)
            ?: resolvePreloadedCssDataUrlByPath(resourceId.canonicalRelativePath)?.let { DataUrlCodec.decodeUtf8Text(it) }
            ?: resolvePreloadedCssDataUrlByPath(resourceId.name)?.let { DataUrlCodec.decodeUtf8Text(it) }

        val existingSheet = StyleSheetRegistry.resolveByResourceId(resourceId)
            ?: Resources.getStyleSheet(resourceId)

        val rawCssText = resolvedText
            ?: existingSheet?.rawCss?.takeIf { it.isNotBlank() }
            ?: existingSheet?.styleSheet?.sourceCssText?.takeIf { it.isNotBlank() }
            ?: ""
        val cssText = if (isBuiltIn) rawCssText else sanitizeCssTextForWeb(rawCssText)

        val parsedCss: CssStyleSheet = when {
            cssText.isNotBlank() -> CssStyleSheet.parse(cssText, BackendTarget.Web)
            existingSheet != null && existingSheet.styleSheet.rules.isNotEmpty() ->
                existingSheet.styleSheet.filterForBackend(BackendTarget.Web)
            else -> CssStyleSheet.empty()
        }

        val preloadedExternalUrl = resolvePreloadedExternalCssUrlForResource(resourceId)
        val href = when {
            preloadedExternalUrl != null -> preloadedExternalUrl
            !isBuiltIn && cssText.isNotBlank() -> DataUrlCodec.encodeUtf8Text(cssText, "text/css")
            else -> resolveCssHref(resourceId)
        }

        val logicalName = resourceId.name.ifBlank { existingSheet?.name ?: "style_${resourceId.id}" }
        val cssPath = resourceId.relativePath.ifBlank { existingSheet?.cssResourcePath ?: "styles/$logicalName.css" }

        val precompiled = object : PrecompiledStyleSheet {
            override val name: String = logicalName
            override val styleSheet: CssStyleSheet = parsedCss
            override val rawCss: String = if (isBuiltIn) "" else cssText
            override val cssResourcePath: String = cssPath
            override val sourcePath: String = resourceId.canonicalRelativePath
        }

        Resources.activeTable.registerStyleSheet(resourceId, precompiled)
        StyleSheetRegistry.register(logicalName, cssPath, resourceId, precompiled)
        parsedStyleSheetsByResourceId[resourceId.id] = parsedCss
        parsedStyleSheetsByHref[href] = parsedCss
        activeHrefsByResourceId[resourceId.id] = href

        mountStyleSheetLink(href, rootElement)
        return precompiled
    }

    /**
     * Adds or updates a `<link rel="stylesheet" href="...">` element in `<head>` for [pathOrHref].
     */
    fun addStyleSheet(
        pathOrHref: String,
        rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication
    ): WebDomElement? {
        val preloadedExternalUrl = resolvePreloadedExternalCssUrlByPath(pathOrHref)
        val builtInHref = canonicalBuiltInHref(pathOrHref)
        val preloadedDataUrl = if (preloadedExternalUrl != null || builtInHref != null) {
            null
        } else if (DataUrlCodec.isDataUrl(pathOrHref.trim())) {
            ensureCssDataUrl(pathOrHref.trim())
        } else {
            resolvePreloadedCssDataUrlByPath(pathOrHref)
        }
        val href = preloadedExternalUrl ?: builtInHref ?: preloadedDataUrl ?: normalizeCssHref(pathOrHref)
        if (href.isEmpty()) return null

        if (DataUrlCodec.isDataUrl(href)) {
            val cssText = DataUrlCodec.decodeUtf8Text(href)
            if (!cssText.isNullOrBlank()) {
                val parsed = CssStyleSheet.parse(cssText)
                parsedStyleSheetsByHref[href] = parsed
                val normalizedPath = if (DataUrlCodec.isDataUrl(pathOrHref.trim())) "styles/inline.css" else normalizeCssHref(pathOrHref)
                val stem = normalizedPath.substringAfterLast('/').substringBeforeLast('.').ifBlank { "inline" }
                val sheet = object : PrecompiledStyleSheet {
                    override val name: String = stem
                    override val styleSheet: CssStyleSheet = parsed
                    override val rawCss: String = cssText
                    override val cssResourcePath: String = normalizedPath
                }
                StyleSheetRegistry.register(stem, normalizedPath, null, sheet)
            }
        }

        return mountStyleSheetLink(href, rootElement)
    }

    /**
     * Adds or updates a `<link rel="stylesheet" href="data:text/css;base64,...">` element for [resourceId]
     * and parses its CSS rules for [ComputedStyle] resolution.
     */
    fun addStyleSheet(
        resourceId: ResourceID,
        rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication
    ): WebDomElement? {
        loadStyleSheet(resourceId, rootElement)
        val href = activeHrefsByResourceId[resourceId.id] ?: resolveCssHref(resourceId)
        return activeLinksByHref[href]
    }

    private fun isThemeStyleSheetSpec(sheet: PrecompiledStyleSheet): Boolean {
        if (canonicalBuiltInHref(sheet.cssResourcePath) == "gui/genericui-theme.css" ||
            canonicalBuiltInHref(sheet.sourcePath) == "gui/genericui-theme.css"
        ) {
            return true
        }
        val normName = sheet.name.trim().lowercase()
        return normName == "genericui-theme" || normName == "genericuigeneratedtheme"
    }

    private fun isAppStyleSheetSpec(sheet: PrecompiledStyleSheet): Boolean {
        val css = sheet.cssResourcePath.trim().replace('\\', '/').lowercase().removePrefix("/")
        val src = sheet.sourcePath.trim().replace('\\', '/').lowercase().removePrefix("/")
        return css.startsWith("app/") || src.startsWith("app/") || src.startsWith("res://app/")
    }

    private fun isLibraryStyleSheetSpec(sheet: PrecompiledStyleSheet): Boolean {
        if (isThemeStyleSheetSpec(sheet) || isAppStyleSheetSpec(sheet)) return false
        val isBuiltIn = isBuiltInStyleSheetFileName(sheet.cssResourcePath) ||
            isBuiltInStyleSheetFileName(sheet.name) ||
            isBuiltInStyleSheetFileName("${sheet.name}.css")
        if (isBuiltIn) return false
        val css = sheet.cssResourcePath.trim().replace('\\', '/').lowercase().removePrefix("/")
        val src = sheet.sourcePath.trim().replace('\\', '/').lowercase().removePrefix("/")
        val normName = sheet.name.trim().lowercase()
        return css.startsWith("gui/") ||
            src.startsWith("gui/") ||
            src.startsWith("res://gui/") ||
            normName == "style" ||
            normName.endsWith("_style") ||
            normName.startsWith("module_") ||
            css.endsWith("/style.css") ||
            css == "style.css" ||
            css.endsWith("_style.css") ||
            src.endsWith("/style.scss") ||
            src == "style.scss" ||
            src.endsWith("/style.css") ||
            src == "style.css"
    }

    private fun linkOrderTier(href: String, isLibraryStyleSheet: Boolean = false): Int {
        val builtIn = canonicalBuiltInHref(href)
        return when {
            builtIn == WebNamespaceSpec.DEFAULT_BOOTSTRAP_CSS_URL ||
                builtIn == WebNamespaceSpec.DEFAULT_GENERICUI_CSS_FILENAME ||
                builtIn == WebNamespaceSpec.DEFAULT_BOOTSTRAP_ICONS_CSS_URL -> 0
            isLibraryStyleSheet -> 1
            builtIn == "gui/genericui-theme.css" -> 2
            else -> 3
        }
    }

    private val activeLinkTiersByHref = linkedMapOf<String, Int>()

    /**
     * Adds or updates a `<link rel="stylesheet" href="...">` element for [styleSheet].
     */
    fun addStyleSheet(
        styleSheet: PrecompiledStyleSheet,
        rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication
    ): WebDomElement? = addStyleSheetInternal(
        styleSheet = styleSheet,
        rootElement = rootElement,
        isLibraryStyleSheet = isLibraryStyleSheetSpec(styleSheet)
    )

    private fun addStyleSheetInternal(
        styleSheet: PrecompiledStyleSheet,
        rootElement: WebDomElement?,
        isLibraryStyleSheet: Boolean
    ): WebDomElement? {
        val href = resolveCssHref(styleSheet)
        if (href.isEmpty()) return null
        if (DataUrlCodec.isDataUrl(href)) {
            val cssText = serializeCompiledStyleSheetToCss(styleSheet).ifBlank {
                DataUrlCodec.decodeUtf8Text(href).orEmpty()
            }
            if (cssText.isNotBlank()) {
                val parsed = if (styleSheet.styleSheet.rules.isNotEmpty() || styleSheet.styleSheet.keyframes.isNotEmpty()) {
                    styleSheet.styleSheet.filterForBackend(BackendTarget.Web)
                } else {
                    CssStyleSheet.parse(cssText, BackendTarget.Web)
                }
                parsedStyleSheetsByHref[href] = parsed
            }
        } else if (styleSheet.styleSheet.rules.isNotEmpty() || styleSheet.styleSheet.keyframes.isNotEmpty()) {
            parsedStyleSheetsByHref[href] = styleSheet.styleSheet.filterForBackend(BackendTarget.Web)
        }
        return mountStyleSheetLink(href, rootElement, isLibraryStyleSheet = isLibraryStyleSheet)
    }

    internal fun mountStyleSheetLink(
        href: String,
        @Suppress("UNUSED_PARAMETER") rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication,
        isLibraryStyleSheet: Boolean = false
    ): WebDomElement? {
        if (href.isEmpty()) return null
        val linkId = linkIdForHref(href)
        val tier = linkOrderTier(href, isLibraryStyleSheet)
        val linkEl = activeLinksByHref.getOrPut(href) {
            WebDomElement("link").apply {
                id = linkId
                setAttribute("rel", "stylesheet")
                setAttribute("href", href)
            }
        }
        linkEl.id = linkId
        linkEl.setAttribute("rel", "stylesheet")
        linkEl.setAttribute("href", href)
        activeLinkTiersByHref[href] = tier
        if (tier <= 2) {
            val reordered = linkedMapOf<String, WebDomElement>()
            for ((existingHref, existingEl) in activeLinksByHref) {
                val existingTier = activeLinkTiersByHref[existingHref] ?: linkOrderTier(existingHref)
                if (existingTier <= tier) {
                    reordered[existingHref] = existingEl
                }
            }
            for ((existingHref, existingEl) in activeLinksByHref) {
                if (existingHref !in reordered) {
                    reordered[existingHref] = existingEl
                }
            }
            activeLinksByHref.clear()
            activeLinksByHref.putAll(reordered)
        }
        if (isLibraryStyleSheet) {
            WebBrowserDomBridge.addStyleSheetLinkBeforeThemeAndApp(linkId, href)
        } else {
            WebBrowserDomBridge.addStyleSheetLink(linkId, href)
        }
        return linkEl
    }

    /**
     * Returns the parsed [CssStyleSheet] for [resourceId], if loaded.
     */
    fun getParsedStyleSheet(resourceId: ResourceID): CssStyleSheet? =
        parsedStyleSheetsByResourceId[resourceId.id]
            ?: StyleSheetRegistry.resolveByResourceId(resourceId)?.styleSheet
            ?: Resources.getStyleSheet(resourceId)?.styleSheet

    /**
     * Resolves a [ComputedStyle] for [classes] using the stylesheet identified by [resourceId].
     */
    fun resolveComputedStyle(
        resourceId: ResourceID,
        classes: Set<String>,
        tagName: String = "div",
        id: String? = null,
        viewportWidthPx: Int = 1280
    ): ComputedStyle {
        val sheet = getParsedStyleSheet(resourceId) ?: loadStyleSheet(resourceId).styleSheet
        return sheet.resolveStyleForClasses(
            classes = classes,
            tagName = tagName,
            id = id,
            viewportWidthPx = viewportWidthPx
        )
    }

    /**
     * Resolves a [ComputedStyle] for [component] using the stylesheet identified by [resourceId].
     */
    fun resolveComputedStyle(
        resourceId: ResourceID,
        component: AbstractComponent,
        viewportWidthPx: Int = 1280
    ): ComputedStyle {
        val sheet = getParsedStyleSheet(resourceId) ?: loadStyleSheet(resourceId).styleSheet
        return sheet.resolveStyleForComponent(component, viewportWidthPx = viewportWidthPx)
    }

    /**
     * Removes the `<link rel="stylesheet" href="...">` element corresponding to [pathOrHref].
     */
    fun removeStyleSheet(
        pathOrHref: String,
        rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication
    ): Boolean {
        val candidates = linkedSetOf<String>()
        val normalized = normalizeCssHref(pathOrHref)
        if (normalized.isNotEmpty()) candidates.add(normalized)
        resolvePreloadedCssDataUrlByPath(pathOrHref)?.let { candidates.add(it) }
        if (candidates.isEmpty()) return false

        for (href in candidates) {
            activeLinkTiersByHref.remove(href)
            val removed = activeLinksByHref.remove(href)
            parsedStyleSheetsByHref.remove(href)
            val linkId = linkIdForHref(href)
            if (removed != null) {
                removed.remove()
                rootElement?.removeChild(removed)
                WebBrowserDomBridge.removeStyleSheetLink(linkId)
                return true
            }
            val existingChild = rootElement?.children?.firstOrNull {
                it.tagName == "link" && (it.getAttribute("href") == href || it.id == linkId)
            }
            if (existingChild != null) {
                rootElement.removeChild(existingChild)
                WebBrowserDomBridge.removeStyleSheetLink(linkId)
                return true
            }
        }
        return false
    }

    /**
     * Removes the `<link rel="stylesheet" href="...">` element corresponding to [resourceId].
     */
    fun removeStyleSheet(
        resourceId: ResourceID,
        rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication
    ): Boolean {
        parsedStyleSheetsByResourceId.remove(resourceId.id)
        val trackedHref = activeHrefsByResourceId.remove(resourceId.id)
        if (trackedHref != null && removeStyleSheet(trackedHref, rootElement)) {
            return true
        }
        val href = resolveCssHref(resourceId)
        return removeStyleSheet(href, rootElement)
    }

    /**
     * Removes the `<link rel="stylesheet" href="...">` element corresponding to [styleSheet].
     */
    fun removeStyleSheet(
        styleSheet: PrecompiledStyleSheet,
        rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication
    ): Boolean {
        val href = resolveCssHref(styleSheet)
        return removeStyleSheet(href, rootElement)
    }

    /**
     * Synchronizes active `<link rel="stylesheet">` elements to match [app]'s registered stylesheets.
     */
    fun syncApplicationStyleSheets(
        app: IApplication,
        rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication
    ) {
        val desiredHrefs = linkedSetOf<String>()
        for (builtInId in listOf(Resources.GENERICUI, Resources.BOOTSTRAP, Resources.BOOTSTRAP_ICONS)) {
            if (app.hasStyleSheet(builtInId)) {
                val href = resolveCssHref(builtInId)
                if (href.isNotEmpty()) {
                    desiredHrefs.add(href)
                }
            }
        }
        for (path in app.getStyleSheetPaths()) {
            val href = resolvePreloadedExternalCssUrlByPath(path)
                ?: canonicalBuiltInHref(path)
                ?: resolvePreloadedCssDataUrlByPath(path)
                ?: normalizeCssHref(path)
            if (href.isNotEmpty()) {
                desiredHrefs.add(href)
            }
        }
        for (sheet in app.getStyleSheets()) {
            val href = resolveCssHref(sheet)
            if (href.isNotEmpty()) {
                desiredHrefs.add(href)
            }
        }

        val toRemove = activeLinksByHref.keys.filter { it !in desiredHrefs }
        for (href in toRemove) {
            removeStyleSheet(href, rootElement)
        }
        for (href in desiredHrefs) {
            addStyleSheet(href, rootElement)
        }
        mountRegisteredModuleAndThemeStyleSheets(rootElement)
    }

    /**
     * Mounts registered compiled module `style.scss` stylesheets ([StyleSheetRegistry]), compiled
     * theme layers ([ThemeStyleSheetRegistry]), and preloaded/registered consumer
     * `gui/genericui-theme.css` cleanly into `<head>`.
     */
    fun mountRegisteredModuleAndThemeStyleSheets(
        rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication
    ) {
        val librarySheets = mutableListOf<PrecompiledStyleSheet>()
        for (sheet in StyleSheetRegistry.all()) {
            val isBuiltIn = isBuiltInStyleSheetFileName(sheet.cssResourcePath) ||
                isBuiltInStyleSheetFileName(sheet.name) ||
                isBuiltInStyleSheetFileName("${sheet.name}.css")
            if (isBuiltIn || isThemeStyleSheetSpec(sheet)) continue
            val hasContent = sheet.rawCss.isNotBlank() ||
                sheet.styleSheet.sourceCssText.isNotBlank() ||
                sheet.styleSheet.rules.isNotEmpty() ||
                sheet.styleSheet.keyframes.isNotEmpty() ||
                sheet.keyframes.isNotEmpty() ||
                resolvePreloadedCssDataUrlByPath(sheet.cssResourcePath) != null ||
                resolvePreloadedCssDataUrlByPath(sheet.sourcePath) != null
            if (!hasContent) continue
            if (isLibraryStyleSheetSpec(sheet)) {
                librarySheets.add(sheet)
            }
        }

        for (sheet in librarySheets) {
            addStyleSheetInternal(sheet, rootElement, isLibraryStyleSheet = true)
        }

        if (resolvePreloadedExternalCssUrlByPath("gui/genericui-theme.css") != null ||
            resolvePreloadedExternalCssUrlByPath("genericui-theme.css") != null ||
            resolvePreloadedCssDataUrlByPath("gui/genericui-theme.css") != null ||
            resolvePreloadedCssDataUrlByPath("genericui-theme.css") != null
        ) {
            addStyleSheet("gui/genericui-theme.css", rootElement)
        }

        for ((_, themeCssSheet) in ThemeStyleSheetRegistry.getCompiledThemeEntries()) {
            val cssText = serializeCssStyleSheetToCss(themeCssSheet)
            if (cssText.isNotBlank()) {
                val href = DataUrlCodec.encodeUtf8Text(cssText, "text/css")
                parsedStyleSheetsByHref[href] = themeCssSheet.filterForBackend(BackendTarget.Web)
                mountStyleSheetLink(href, rootElement, isLibraryStyleSheet = false)
            }
        }
    }

    fun hasStyleSheet(pathOrHref: String): Boolean {
        val href = normalizeCssHref(pathOrHref)
        if (href in activeLinksByHref) return true
        val preloaded = resolvePreloadedCssDataUrlByPath(pathOrHref)
        return preloaded != null && preloaded in activeLinksByHref
    }

    fun hasStyleSheet(resourceId: ResourceID): Boolean {
        val tracked = activeHrefsByResourceId[resourceId.id]
        if (tracked != null && tracked in activeLinksByHref) return true
        val href = resolveCssHref(resourceId)
        return href in activeLinksByHref
    }

    fun getActiveStyleSheetHrefs(): List<String> = activeLinksByHref.keys.toList()

    fun getActiveLinkElements(): List<WebDomElement> = activeLinksByHref.values.toList()

    fun getRuntimeThemeStyleElement(): WebDomElement? = runtimeThemeStyleElement

    fun getRuntimeThemeCss(): String = runtimeThemeStyleElement?.textContent.orEmpty()

    /**
     * Generates Bootstrap 5 CSS custom property and semantic class overrides from [themeConfig]
     * (`themeConfig.generateWebBootstrapOverrideCss()`) and injects/updates `<style id="genericui-runtime-theme-css">`
     * in `<head>` (after `bootstrap.min.css` and `genericui.css`).
     *
     * Note: Per `:web` architecture rules, `<style>` elements are never appended inside `<genericui:app>`.
     */
    fun applyThemeConfigOverrides(
        document: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication,
        themeConfig: ThemeConfig,
        resolvedTheme: ThemeMode = SystemThemeDetector.resolveTheme(themeConfig.mode)
    ): WebDomElement? {
        if (!themeConfig.styleSheet.isNullOrBlank()) {
            addStyleSheet(themeConfig.styleSheet!!, document)
        }
        if (!themeConfig.hasColorOverrides) {
            runtimeThemeStyleElement?.remove()
            runtimeThemeStyleElement = null
            WebBrowserDomBridge.setHeadStyleElement(RUNTIME_THEME_STYLE_ID, null)
            return null
        }

        val css = themeConfig.generateWebBootstrapOverrideCss()
        val styleEl = runtimeThemeStyleElement ?: WebDomElement("style").also {
            it.id = RUNTIME_THEME_STYLE_ID
            runtimeThemeStyleElement = it
        }
        styleEl.id = RUNTIME_THEME_STYLE_ID
        styleEl.setAttribute("data-genericui-resolved-theme", if (resolvedTheme == ThemeMode.LIGHT) "light" else "dark")
        styleEl.textContent = css
        if (document != null && !document.tagName.equals(WebNamespaceSpec.APP_TAG, ignoreCase = true)) {
            val headTarget = if (document.tagName.equals("head", ignoreCase = true)) {
                document
            } else {
                document.children.firstOrNull { it.tagName.equals("head", ignoreCase = true) }
            }
            if (headTarget != null && styleEl !in headTarget.children) {
                headTarget.appendChild(styleEl)
            }
        }
        WebBrowserDomBridge.setHeadStyleElement(RUNTIME_THEME_STYLE_ID, css)
        return styleEl
    }

    fun applyThemeConfigOverrides(
        themeConfig: ThemeConfig,
        resolvedTheme: ThemeMode = SystemThemeDetector.resolveTheme(themeConfig.mode)
    ): WebDomElement? = applyThemeConfigOverrides(
        document = WebApplicationImpl.activeApplication?.nativeApplication,
        themeConfig = themeConfig,
        resolvedTheme = resolvedTheme
    )

    fun getHeadStyleSheetLinks(): List<WebDomElement> = activeLinksByHref.values.toList()

    fun getHeadStyleSheetLink(hrefOrId: String): WebDomElement? {
        val trimmed = hrefOrId.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed == RUNTIME_THEME_STYLE_ID || trimmed == "#$RUNTIME_THEME_STYLE_ID") {
            return runtimeThemeStyleElement
        }
        activeLinksByHref[trimmed]?.let { return it }
        val normalized = normalizeCssHref(trimmed)
        activeLinksByHref[normalized]?.let { return it }
        val targetId = linkIdForHref(trimmed)
        return activeLinksByHref.values.firstOrNull {
            it.id == trimmed || it.id == targetId || it.getAttribute("href") == trimmed || it.getAttribute("href") == normalized
        }
    }

    fun clear(rootElement: WebDomElement? = WebApplicationImpl.activeApplication?.nativeApplication) {
        for (href in activeLinksByHref.keys.toList()) {
            removeStyleSheet(href, rootElement)
        }
        activeLinksByHref.clear()
        activeLinkTiersByHref.clear()
        activeHrefsByResourceId.clear()
        parsedStyleSheetsByResourceId.clear()
        parsedStyleSheetsByHref.clear()
        runtimeThemeStyleElement?.remove()
        runtimeThemeStyleElement = null
        WebBrowserDomBridge.setHeadStyleElement(RUNTIME_THEME_STYLE_ID, null)
    }
}
