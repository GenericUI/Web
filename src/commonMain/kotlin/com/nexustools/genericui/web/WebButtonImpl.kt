package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.action.ButtonNativeImpl
import com.nexustools.genericui.res.Resources
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceType

/**
 * Web implementation of [ButtonNativeImpl] rendered as `<button type="button" class="btn ...">` per the Bootstrap `.btn` standard.
 *
 * Supports theme-tinted SVG icons (`currentColor`) resolved via `mask-image` from [ResourceID] / URL assets,
 * inline `<svg...>` markup, or color `<img>` icons, alongside optional button text.
 */
open class WebButtonImpl(
    classPrefix: String = "btn"
) : WebBaseNativeImpl("button", classPrefix), ButtonNativeImpl<WebDomElement> {
    protected var textValue: String = ""
    protected var iconName: String? = null
    protected var iconResId: ResourceID? = null
    protected var tintImageToThemeState: Boolean = true

    init {
        nativeWidget.setAttribute("type", "button")
        nativeWidget.setAttribute("data-tint-theme", "true")
    }

    override fun setText(text: String) {
        textValue = text
        syncButtonContent()
    }

    override fun getText(): String = textValue

    override fun setIconResource(resId: ResourceID?) {
        iconResId = resId
        val pathSpec = resId?.canonicalRelativePath?.takeIf { it.isNotBlank() }
            ?: resId?.name?.takeIf { it.isNotBlank() }
        iconName = pathSpec
        if (pathSpec != null) {
            nativeWidget.setAttribute("data-icon", pathSpec)
        } else {
            nativeWidget.removeAttribute("data-icon")
        }
        syncButtonContent()
    }

    override fun setIcon(icon: String?) {
        if (icon != iconResId?.canonicalRelativePath) {
            iconResId = null
        }
        iconName = icon
        if (icon != null) {
            nativeWidget.setAttribute("data-icon", icon)
        } else {
            nativeWidget.removeAttribute("data-icon")
        }
        syncButtonContent()
    }

    override fun setTintImageToTheme(tintToTheme: Boolean) {
        tintImageToThemeState = tintToTheme
        nativeWidget.setAttribute("data-tint-theme", tintToTheme.toString())
        syncButtonContent()
    }

    override fun getIcon(): String? = iconName

    protected open fun syncButtonContent() {
        val rawIcon = iconName?.trim().orEmpty()
        if (rawIcon.isEmpty() && iconResId == null) {
            nativeWidget.innerHTML = ""
            nativeWidget.textContent = textValue
            return
        }

        // Keep textContent in sync for headless unit tests before setting innerHTML for browser rendering
        nativeWidget.textContent = textValue

        val escapedText = escapeHtml(textValue)
        if (rawIcon.startsWith("<svg", ignoreCase = true)) {
            val svgMarkup = normalizeThemeTintedSvg(rawIcon)
            nativeWidget.innerHTML = if (escapedText.isNotEmpty()) {
                "$svgMarkup<span class=\"genericui-btn-label\" style=\"margin-left:0.35rem;\">$escapedText</span>"
            } else {
                svgMarkup
            }
            return
        }

        val resolvedIcon = resolveIconUrl(rawIcon)
        if (resolvedIcon != null) {
            val iconHtml = buildIconHtml(resolvedIcon)
            nativeWidget.innerHTML = if (escapedText.isNotEmpty()) {
                "$iconHtml<span class=\"genericui-btn-label\" style=\"margin-left:0.35rem;\">$escapedText</span>"
            } else {
                iconHtml
            }
            return
        }

        nativeWidget.innerHTML = ""
        nativeWidget.textContent = when {
            textValue.isNotEmpty() -> textValue
            rawIcon.startsWith("res://", ignoreCase = true) -> ""
            else -> rawIcon
        }
    }

    private fun resolveIconUrl(rawIcon: String): String? {
        iconResId?.let { resId ->
            val resolved = WebResourceResolverImpl.resolveResourceUrl(resId).trim()
            if (resolved.isNotEmpty()) return resolved
        }
        if (rawIcon.isEmpty()) return null
        if (rawIcon.startsWith("res://", ignoreCase = true)) {
            Resources.activeTable.findResourceId(rawIcon)?.let { resId ->
                val resolved = WebResourceResolverImpl.resolveResourceUrl(resId).trim()
                if (resolved.isNotEmpty()) return resolved
            }
            return WebBrowserDomBridge.getPreloadedImageUrl(rawIcon)
                ?: WebBrowserDomBridge.getPreloadedResourceUrl(rawIcon)
                ?: WebBrowserDomBridge.getPreloadedResourceDataUrl(rawIcon)
        }
        val clean = rawIcon.substringBefore('?').substringBefore('#').lowercase()
        val looksLikeUrlOrAsset = rawIcon.startsWith("data:image/", ignoreCase = true) ||
            rawIcon.startsWith("blob:", ignoreCase = true) ||
            rawIcon.startsWith("http://", ignoreCase = true) ||
            rawIcon.startsWith("https://", ignoreCase = true) ||
            rawIcon.startsWith("/") ||
            rawIcon.startsWith("./") ||
            rawIcon.startsWith("app/", ignoreCase = true) ||
            rawIcon.startsWith("gui/", ignoreCase = true) ||
            clean.endsWith(".svg") ||
            clean.endsWith(".png") ||
            clean.endsWith(".jpg") ||
            clean.endsWith(".jpeg") ||
            clean.endsWith(".webp") ||
            clean.endsWith(".gif") ||
            clean.endsWith(".ico") ||
            clean.endsWith(".bmp")
        if (looksLikeUrlOrAsset) {
            return WebBrowserDomBridge.getPreloadedImageUrl(rawIcon)
                ?: WebBrowserDomBridge.getPreloadedResourceUrl(rawIcon)
                ?: rawIcon
        }
        Resources.activeTable.findResourceId(ResourceType.DRAWABLE, rawIcon)?.let { resId ->
            val resolved = WebResourceResolverImpl.resolveResourceUrl(resId).trim()
            if (resolved.isNotEmpty()) return resolved
        }
        return null
    }

    private fun buildIconHtml(iconUrl: String): String {
        val cleanUrl = iconUrl.substringBefore('?').substringBefore('#').lowercase()
        val drawableFormat = iconResId?.let { Resources.activeTable.getDrawable(it)?.format }?.lowercase()
        val isSvg = cleanUrl.endsWith(".svg") ||
            iconUrl.startsWith("data:image/svg+xml", ignoreCase = true) ||
            drawableFormat == "svg"
        return if (tintImageToThemeState && isSvg) {
            val safeCssUrl = iconUrl.replace("'", "\\'")
            "<span class=\"genericui-btn-icon genericui-icon-mask\" aria-hidden=\"true\" style=\"width:1.15em;height:1.15em;-webkit-mask-image:url('$safeCssUrl');mask-image:url('$safeCssUrl');\"></span>"
        } else {
            "<img class=\"genericui-btn-icon-img\" src=\"${escapeHtml(iconUrl)}\" alt=\"\" style=\"width:1.15em;height:1.15em;vertical-align:middle;object-fit:contain;pointer-events:none;\" />"
        }
    }

    private fun normalizeThemeTintedSvg(rawSvg: String): String {
        var svg = rawSvg.trim()
        svg = svg.replace(Regex("fill\\s*=\\s*\"#(?:fff|ffffff|ffffffff|000|000000)\"", RegexOption.IGNORE_CASE), "fill=\"currentColor\"")
        svg = svg.replace(Regex("stroke\\s*=\\s*\"#(?:fff|ffffff|ffffffff|000|000000)\"", RegexOption.IGNORE_CASE), "stroke=\"currentColor\"")
        if (!svg.contains("class=", ignoreCase = true)) {
            svg = svg.replaceFirst("<svg", "<svg class=\"genericui-btn-svg-icon\" style=\"width:1.15em;height:1.15em;vertical-align:middle;pointer-events:none;flex-shrink:0;\"")
        }
        if (!svg.contains("fill=", ignoreCase = true)) {
            svg = svg.replaceFirst("<svg", "<svg fill=\"currentColor\"")
        }
        return svg
    }

    private fun escapeHtml(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
