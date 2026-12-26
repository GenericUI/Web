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
internal open class WebButtonImpl(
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
            val iconAttr = if (icon.trim().startsWith("<")) "inline-svg" else icon
            nativeWidget.setAttribute("data-icon", iconAttr)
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
            if (nativeWidget.children.isNotEmpty()) {
                nativeWidget.clearChildren()
            }
            nativeWidget.textContent = textValue
            return
        }
        nativeWidget.clearChildren()

        if (rawIcon.startsWith("<svg", ignoreCase = true)) {
            val svgEl = WebDomContentBuilder.parseAndSanitizeSvgElement(
                rawSvg = rawIcon,
                tintToTheme = tintImageToThemeState,
                applyButtonSvgDefaults = true
            )
            if (svgEl != null) {
                nativeWidget.textContent = ""
                nativeWidget.appendChild(svgEl)
                appendButtonLabelIfNonEmpty()
                return
            }
        }

        val resolvedIcon = resolveIconUrl(rawIcon)
        if (resolvedIcon != null) {
            val iconEl = buildIconElement(resolvedIcon)
            if (iconEl != null) {
                nativeWidget.textContent = ""
                nativeWidget.appendChild(iconEl)
                appendButtonLabelIfNonEmpty()
                return
            }
        }

        nativeWidget.textContent = when {
            textValue.isNotEmpty() -> textValue
            rawIcon.startsWith("res://", ignoreCase = true) -> ""
            rawIcon.startsWith("<svg", ignoreCase = true) -> ""
            else -> rawIcon
        }
    }

    private fun appendButtonLabelIfNonEmpty() {
        if (textValue.isNotEmpty()) {
            nativeWidget.appendChild(
                WebDomElement("span").apply {
                    classList.add("genericui-btn-label")
                    style["margin-left"] = "0.35rem"
                    textContent = textValue
                }
            )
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

    private fun buildIconElement(iconUrl: String): WebDomElement? {
        val cleanUrl = iconUrl.substringBefore('?').substringBefore('#').lowercase()
        val drawableFormat = iconResId?.let { Resources.activeTable.getDrawable(it)?.format }?.lowercase()
        val isSvg = cleanUrl.endsWith(".svg") ||
            iconUrl.startsWith("data:image/svg+xml", ignoreCase = true) ||
            drawableFormat == "svg"
        return WebDomContentBuilder.buildIconElement(
            iconUrl = iconUrl,
            iconClass = "genericui-btn-icon",
            isSvg = isSvg,
            tintToTheme = tintImageToThemeState,
            widthCss = "1.15em",
            heightCss = "1.15em",
            isButtonIcon = true
        )
    }
}
