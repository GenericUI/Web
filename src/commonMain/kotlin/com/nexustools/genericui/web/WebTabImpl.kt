package com.nexustools.genericui.web

import com.nexustools.genericui.component.tabs.TabIconPlacement
import com.nexustools.genericui.core.NativeImpl
import com.nexustools.genericui.nativeimpl.tabs.TabNativeImpl
import com.nexustools.genericui.res.Resources
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceType

/**
 * Web implementation of [TabNativeImpl], rendering `<genericui:tab class="nav-item" role="presentation">`
 * (or `<genericui:closeabletab>` when [initialClosable] is `true`) containing a `<button class="nav-link" role="tab">`
 * with optional icon, title, optional badge, optional `.btn-close` close button, or an embedded custom [WebDomElement].
 */
internal class WebTabImpl(
    initialClosable: Boolean = false
) : WebBaseContainerNativeImpl(
    if (initialClosable) "genericui:closeabletab" else "genericui:tab",
    "nav-item"
), TabNativeImpl<WebDomElement> {

    val buttonElement: WebDomElement = WebDomElement("button").apply {
        classList.add("nav-link")
        setAttribute("type", "button")
        setAttribute("role", "tab")
    }
    private val iconSpan: WebDomElement = WebDomElement("span").apply {
        classList.add("tab-icon")
        style["display"] = "none"
    }
    private val titleSpan: WebDomElement = WebDomElement("span").apply {
        classList.add("tab-title")
    }
    private val badgeSpan: WebDomElement = WebDomElement("span").apply {
        classList.add("badge")
        classList.add("ms-2")
        style["display"] = "none"
    }
    private val closeBtn: WebDomElement = WebDomElement("button").apply {
        classList.add("btn-close")
        classList.add("ms-2")
        setAttribute("type", "button")
        setAttribute("aria-label", "Close")
        style["display"] = if (initialClosable) "inline-block" else "none"
    }

    var tabIdVal: String = ""
        private set
    var titleVal: String = ""
        private set
    var iconVal: String? = null
        private set
    var iconResIdVal: ResourceID? = null
        private set
    var iconSizePxVal: Int = 20
        private set
    var iconPlacementVal: TabIconPlacement = TabIconPlacement.START
        private set
    var tintImageToThemeVal: Boolean = true
        private set
    var closableVal: Boolean = initialClosable
        private set
    var pinnedVal: Boolean = false
        private set
    private var customHeaderImpl: NativeImpl<*>? = null
    private var onCloseClickedListener: (() -> Unit)? = null
    internal var onContainerCloseRequested: (() -> Unit)? = null
    private var onTitleEditedListener: ((String) -> Unit)? = null
    private var tabClickAction: (() -> Unit)? = null

    init {
        nativeWidget.setAttribute("role", "presentation")
        buttonElement.setAttribute("data-tint-theme", tintImageToThemeVal.toString())
        buttonElement.appendChild(iconSpan)
        buttonElement.appendChild(titleSpan)
        buttonElement.appendChild(badgeSpan)
        buttonElement.appendChild(closeBtn)
        nativeWidget.appendChild(buttonElement)
        closeBtn.addEventListener("click") {
            val listener = onCloseClickedListener ?: onContainerCloseRequested
            listener?.invoke()
        }
    }

    override fun resolveFocusTargetElement(): WebDomElement = buttonElement

    override fun setOnClick(listener: (() -> Unit)?) {
        tabClickAction = listener
        super.setOnClick(null)
    }

    override fun hasClickListener(): Boolean = tabClickAction != null

    internal fun dispatchClick() {
        tabClickAction?.invoke()
    }

    override fun setTabIdNative(id: String) {
        tabIdVal = id
        nativeWidget.setAttribute("data-tab-id", id)
        buttonElement.id = "tab-btn-$id"
    }

    override fun setTitleNative(title: String) {
        titleVal = title
        titleSpan.textContent = title
    }

    override fun setIconNative(icon: String?) {
        if (icon != iconResIdVal?.canonicalRelativePath) {
            iconResIdVal = null
        }
        iconVal = icon
        if (icon != null) {
            val iconAttr = if (icon.trim().startsWith("<")) "inline-svg" else icon
            buttonElement.setAttribute("data-icon", iconAttr)
        } else {
            buttonElement.removeAttribute("data-icon")
        }
        syncIconElement()
    }

    override fun setIconResourceNative(resId: ResourceID?) {
        iconResIdVal = resId
        val pathSpec = resId?.canonicalRelativePath?.takeIf { it.isNotBlank() }
            ?: resId?.name?.takeIf { it.isNotBlank() }
        iconVal = pathSpec
        if (pathSpec != null) {
            buttonElement.setAttribute("data-icon", pathSpec)
        } else {
            buttonElement.removeAttribute("data-icon")
        }
        syncIconElement()
    }

    override fun setIconSizePxNative(sizePx: Int) {
        iconSizePxVal = sizePx.coerceAtLeast(1)
        buttonElement.setAttribute("data-icon-size", iconSizePxVal.toString())
        syncIconElement()
    }

    override fun setIconPlacementNative(placement: TabIconPlacement) {
        iconPlacementVal = placement
        buttonElement.setAttribute("data-icon-placement", placement.name.lowercase())
        syncIconElement()
    }

    override fun setTintImageToThemeNative(tintToTheme: Boolean) {
        tintImageToThemeVal = tintToTheme
        buttonElement.setAttribute("data-tint-theme", tintToTheme.toString())
        syncIconElement()
    }

    private fun syncIconElement() {
        val rawIcon = iconVal?.trim().orEmpty()
        iconSpan.clearChildren()
        if (rawIcon.isEmpty() && iconResIdVal == null) {
            iconSpan.textContent = ""
            iconSpan.style["display"] = "none"
            buttonElement.classList.remove("d-flex")
            buttonElement.classList.remove("flex-column")
            buttonElement.classList.add("d-inline-flex")
            buttonElement.classList.add("align-items-center")
            buttonElement.classList.add("justify-content-center")
            return
        }
        iconSpan.style["display"] = "inline-flex"
        iconSpan.style["align-items"] = "center"
        iconSpan.style["justify-content"] = "center"
        iconSpan.style["flex-shrink"] = "0"
        iconSpan.style["line-height"] = "1"
        iconSpan.style["width"] = "${iconSizePxVal}px"
        iconSpan.style["height"] = "${iconSizePxVal}px"
        if (iconPlacementVal == TabIconPlacement.TOP) {
            buttonElement.classList.remove("d-inline-flex")
            buttonElement.classList.add("d-flex")
            buttonElement.classList.add("flex-column")
            buttonElement.classList.add("align-items-center")
            buttonElement.classList.add("justify-content-center")
            iconSpan.style["margin-bottom"] = "4px"
            iconSpan.style.remove("margin-right")
        } else {
            buttonElement.classList.remove("d-flex")
            buttonElement.classList.remove("flex-column")
            buttonElement.classList.add("d-inline-flex")
            buttonElement.classList.add("align-items-center")
            buttonElement.classList.add("justify-content-center")
            iconSpan.style["margin-right"] = "6px"
            iconSpan.style.remove("margin-bottom")
        }

        iconSpan.style.remove("filter")
        if (rawIcon.startsWith("<svg", ignoreCase = true)) {
            iconSpan.textContent = ""
            val svgEl = WebDomContentBuilder.parseAndSanitizeSvgElement(
                rawSvg = rawIcon,
                tintToTheme = tintImageToThemeVal
            )
            if (svgEl != null) {
                iconSpan.appendChild(svgEl)
            } else {
                iconSpan.style["display"] = "none"
            }
            return
        }

        val resolvedUrl = resolveTabIconUrl(rawIcon)
        if (resolvedUrl != null) {
            val cleanUrl = resolvedUrl.substringBefore('?').substringBefore('#').lowercase()
            val drawableFormat = iconResIdVal?.let { Resources.activeTable.getDrawable(it)?.format }?.lowercase()
            val isSvg = cleanUrl.endsWith(".svg") ||
                resolvedUrl.startsWith("data:image/svg+xml", ignoreCase = true) ||
                drawableFormat == "svg"
            val iconEl = WebDomContentBuilder.buildIconElement(
                iconUrl = resolvedUrl,
                iconClass = "gui-tab-icon",
                isSvg = isSvg,
                tintToTheme = tintImageToThemeVal,
                widthCss = "${iconSizePxVal}px",
                heightCss = "${iconSizePxVal}px"
            )
            if (iconEl != null) {
                iconSpan.textContent = ""
                iconSpan.appendChild(iconEl)
            } else {
                iconSpan.textContent = ""
                iconSpan.style["display"] = "none"
            }
            return
        }

        if (rawIcon.startsWith("res://", ignoreCase = true)) {
            iconSpan.textContent = ""
            iconSpan.style["display"] = "none"
        } else {
            iconSpan.textContent = rawIcon
        }
    }

    private fun resolveTabIconUrl(rawIcon: String): String? {
        iconResIdVal?.let { resId ->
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
        val lowerIcon = rawIcon.substringBefore('?').substringBefore('#').lowercase()
        val isUrlOrPath = rawIcon.startsWith("data:image/", ignoreCase = true) ||
            rawIcon.startsWith("blob:", ignoreCase = true) ||
            rawIcon.startsWith("http://", ignoreCase = true) ||
            rawIcon.startsWith("https://", ignoreCase = true) ||
            rawIcon.startsWith("memory://", ignoreCase = true) ||
            rawIcon.startsWith("/") ||
            rawIcon.startsWith("./") ||
            rawIcon.startsWith("app/", ignoreCase = true) ||
            rawIcon.startsWith("gui/", ignoreCase = true) ||
            lowerIcon.endsWith(".svg") ||
            lowerIcon.endsWith(".png") ||
            lowerIcon.endsWith(".ico") ||
            lowerIcon.endsWith(".jpg") ||
            lowerIcon.endsWith(".jpeg") ||
            lowerIcon.endsWith(".webp") ||
            lowerIcon.endsWith(".gif") ||
            lowerIcon.endsWith(".bmp")
        if (isUrlOrPath) {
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

    override fun setTooltipNative(tooltip: String?) {
        if (tooltip != null) {
            buttonElement.setAttribute("title", tooltip)
        } else {
            buttonElement.removeAttribute("title")
        }
    }

    override fun setClosableNative(closable: Boolean) {
        closableVal = closable
        closeBtn.style["display"] = if (closable && !pinnedVal) "inline-block" else "none"
    }

    override fun setDirtyNative(dirty: Boolean) {
        if (dirty) {
            buttonElement.classList.add("tab-dirty")
        } else {
            buttonElement.classList.remove("tab-dirty")
        }
    }

    override fun setPinnedNative(pinned: Boolean) {
        pinnedVal = pinned
        closeBtn.style["display"] = if (closableVal && !pinned) "inline-block" else "none"
        if (pinned) {
            buttonElement.classList.add("tab-pinned")
        } else {
            buttonElement.classList.remove("tab-pinned")
        }
    }

    override fun setEditableNative(editable: Boolean) {
        buttonElement.setAttribute("data-editable", editable.toString())
    }

    override fun setBadgeNative(badgeText: String?, variantCss: String?) {
        if (!badgeText.isNullOrEmpty()) {
            badgeSpan.textContent = badgeText
            badgeSpan.classList.add("text-bg-${variantCss ?: "primary"}")
            badgeSpan.style["display"] = "inline-block"
        } else {
            badgeSpan.textContent = ""
            badgeSpan.style["display"] = "none"
        }
    }

    override fun setSelectedNative(selected: Boolean) {
        if (selected) {
            buttonElement.classList.add("active")
            buttonElement.setAttribute("aria-selected", "true")
        } else {
            buttonElement.classList.remove("active")
            buttonElement.setAttribute("aria-selected", "false")
        }
    }

    override fun setCustomHeaderComponentNative(customImpl: NativeImpl<*>?) {
        (customHeaderImpl?.nativeWidget as? WebDomElement)?.let { buttonElement.removeChild(it) }
        customHeaderImpl = customImpl
        val customDom = customImpl?.nativeWidget as? WebDomElement
        if (customDom != null) {
            buttonElement.insertChildAt(0, customDom)
        }
    }

    override fun setOnCloseClicked(listener: (() -> Unit)?) {
        onCloseClickedListener = listener
    }

    override fun setOnTitleEdited(listener: ((String) -> Unit)?) {
        onTitleEditedListener = listener
    }
}
