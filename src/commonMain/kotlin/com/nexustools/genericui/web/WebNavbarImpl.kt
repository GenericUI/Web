package com.nexustools.genericui.web

import com.nexustools.genericui.core.NativeImpl
import com.nexustools.genericui.nativeimpl.navigation.NavbarNativeImpl
import com.nexustools.genericui.res.Resources
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceType

/**
 * Web implementation of [NavbarNativeImpl] rendered as a Bootstrap 5 `<genericui:navbar class="navbar navbar-expand">`.
 */
internal class WebNavbarImpl :
    WebBaseContainerNativeImpl("genericui:navbar", "navbar navbar-expand bg-body-tertiary border-bottom px-3"),
    NavbarNativeImpl<WebDomElement> {

    private var brandTitleText: String = ""
    private var brandIconSpec: String? = null
    private var brandIconResId: ResourceID? = null
    private var showBrandOverride: Boolean? = null

    val containerFluid = WebDomElement("div").apply {
        classList.addAll(listOf("container-fluid", "px-0", "d-flex", "align-items-center", "justify-content-between", "w-100"))
    }

    val brandIconElement = WebDomElement("img").apply {
        classList.addAll(listOf("navbar-brand-icon", "me-2", "d-none"))
        setAttribute("alt", "")
        style["width"] = "24px"
        style["height"] = "24px"
        style["object-fit"] = "contain"
        style["flex-shrink"] = "0"
    }

    val brandElement = WebDomElement("span").apply {
        classList.addAll(listOf("navbar-brand", "mb-0", "h6", "me-3", "d-none"))
        style["flex-shrink"] = "0"
    }

    val navItemsSlot = WebDomElement("div").apply {
        classList.addAll(listOf("navbar-nav", "d-flex", "flex-row", "align-items-center", "gap-2", "flex-grow-1", "w-100"))
    }

    init {
        nativeWidget.setAttribute("role", "navigation")
        containerFluid.appendChild(brandIconElement)
        containerFluid.appendChild(brandElement)
        containerFluid.appendChild(navItemsSlot)
        nativeWidget.appendChild(containerFluid)
    }

    private fun syncBrandDomVisibility() {
        val visible = isBrandVisible()
        val resolvedIcon = resolveBrandIconUrl()
        if (visible && !resolvedIcon.isNullOrBlank()) {
            brandIconElement.setAttribute("src", resolvedIcon)
            brandIconElement.classList.remove("d-none")
        } else {
            brandIconElement.removeAttribute("src")
            brandIconElement.classList.add("d-none")
        }
        brandElement.textContent = brandTitleText
        if (visible && brandTitleText.isNotEmpty()) {
            brandElement.classList.remove("d-none")
        } else {
            brandElement.classList.add("d-none")
        }
    }

    private fun resolveBrandIconUrl(): String? {
        brandIconResId?.let { resId ->
            val resolved = WebResourceResolverImpl.resolveResourceUrl(resId).trim()
            if (resolved.isNotEmpty()) return resolved
        }
        val raw = brandIconSpec?.takeIf { it.isNotBlank() }?.trim() ?: return null
        if (raw.startsWith("res://", ignoreCase = true)) {
            Resources.activeTable.findResourceId(raw)?.let { resId ->
                val resolved = WebResourceResolverImpl.resolveResourceUrl(resId).trim()
                if (resolved.isNotEmpty()) return resolved
            }
            return WebBrowserDomBridge.getPreloadedImageUrl(raw)
                ?: WebBrowserDomBridge.getPreloadedResourceUrl(raw)
                ?: WebBrowserDomBridge.getPreloadedResourceDataUrl(raw)
        }
        return WebBrowserDomBridge.getPreloadedImageUrl(raw)
            ?: WebBrowserDomBridge.getPreloadedResourceUrl(raw)
            ?: raw
    }

    override fun setBrandTitle(title: String) {
        brandTitleText = title
        nativeWidget.setAttribute("data-brand-title", title)
        syncBrandDomVisibility()
    }

    override fun getBrandTitle(): String = brandTitleText

    override fun setBrandIconResource(resId: ResourceID?) {
        brandIconResId = resId
        val pathSpec = resId?.canonicalRelativePath?.takeIf { it.isNotBlank() }
            ?: resId?.name?.takeIf { it.isNotBlank() }
        brandIconSpec = pathSpec
        if (pathSpec != null) {
            nativeWidget.setAttribute("data-brand-icon", pathSpec)
        } else {
            nativeWidget.removeAttribute("data-brand-icon")
        }
        syncBrandDomVisibility()
    }

    override fun setBrandIcon(icon: String?) {
        if (icon != brandIconResId?.canonicalRelativePath) {
            brandIconResId = null
        }
        brandIconSpec = icon
        if (icon != null) {
            nativeWidget.setAttribute("data-brand-icon", icon)
        } else {
            nativeWidget.removeAttribute("data-brand-icon")
        }
        syncBrandDomVisibility()
    }

    override fun getBrandIcon(): String? = brandIconSpec

    override fun setShowBrand(show: Boolean?) {
        showBrandOverride = show
        syncBrandDomVisibility()
    }

    override fun getShowBrand(): Boolean? = showBrandOverride

    override fun isBrandVisible(): Boolean = showBrandOverride ?: true

    override fun addChildNative(childImpl: NativeImpl<*>, index: Int) {
        val dom = (childImpl.nativeWidget as? WebDomElement)?.resolveMountElement() ?: return
        if (containerFluid.parent == nativeWidget) {
            navItemsSlot.insertChildAt(index, dom)
        } else {
            nativeWidget.insertChildAt(index, dom)
        }
    }

    override fun removeChildNative(childImpl: NativeImpl<*>) {
        val rawDom = childImpl.nativeWidget as? WebDomElement ?: return
        val mountDom = rawDom.resolveMountElement()
        if (containerFluid.parent == nativeWidget) {
            if (!navItemsSlot.removeChild(mountDom)) navItemsSlot.removeChild(rawDom)
        } else {
            if (!nativeWidget.removeChild(mountDom)) nativeWidget.removeChild(rawDom)
        }
    }

    override fun clearChildrenNative() {
        if (containerFluid.parent == nativeWidget) {
            navItemsSlot.clearChildren()
        } else {
            nativeWidget.clearChildren()
        }
    }
}
