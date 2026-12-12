package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.navigation.BottomNavItem
import com.nexustools.genericui.nativeimpl.navigation.BottomNavigationBarNativeImpl
import com.nexustools.genericui.res.Resources
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceType

/**
 * Web implementation of [BottomNavigationBarNativeImpl] rendered as a Bootstrap 5 bottom navigation bar
 * (`<genericui:bottomnavigationbar class="navbar navbar-expand navbar-bottom border-top bg-body-tertiary">`)
 * containing a `.navbar-nav.nav-pills.nav-justified` list of `.nav-item` / `.nav-link` buttons.
 */
class WebBottomNavigationBarImpl :
    WebBaseNativeImpl(
        "genericui:bottomnavigationbar",
        "navbar navbar-expand navbar-bottom border-top bg-body-tertiary px-2 py-1"
    ),
    BottomNavigationBarNativeImpl<WebDomElement> {

    private var itemsList: List<Triple<String, String, String?>> = emptyList()
    private val itemResources = linkedMapOf<String, ResourceID?>()
    private var selectedId: String? = null
    private var onItemSelectedListener: ((String) -> Unit)? = null

    private val navList = WebDomElement("ul").apply {
        classList.addAll(
            listOf(
                "navbar-nav",
                "nav-pills",
                "nav-justified",
                "w-100",
                "d-flex",
                "flex-row",
                "align-items-center",
                "justify-content-around",
                "mb-0",
                "gap-1"
            )
        )
        setAttribute("role", "tablist")
    }

    private val itemButtons = linkedMapOf<String, WebDomElement>()

    init {
        nativeWidget.setAttribute("role", "navigation")
        nativeWidget.appendChild(navList)
    }

    override fun setItems(items: List<Triple<String, String, String?>>) {
        itemsList = items
        if (selectedId == null && items.isNotEmpty()) {
            selectedId = items.first().first
        }
        rebuildNavButtons()
    }

    override fun setItemIconResource(itemId: String, resId: ResourceID?) {
        if (resId != null) {
            itemResources[itemId] = resId
        } else {
            itemResources.remove(itemId)
        }
        rebuildNavButtons()
    }

    override fun setItemsWithResources(items: List<BottomNavItem>) {
        itemResources.clear()
        itemsList = items.map { item ->
            if (item.iconRes != null) {
                itemResources[item.id] = item.iconRes
            }
            Triple(item.id, item.label, item.icon ?: item.iconRes?.canonicalRelativePath)
        }
        if (selectedId == null && itemsList.isNotEmpty()) {
            selectedId = itemsList.first().first
        }
        rebuildNavButtons()
    }

    override fun setSelectedItemId(itemId: String) {
        val changed = (selectedId != itemId)
        selectedId = itemId
        syncActiveButtonStates()
        if (changed) {
            onItemSelectedListener?.invoke(itemId)
        }
    }

    override fun getSelectedItemId(): String? = selectedId

    override fun setOnItemSelected(listener: ((String) -> Unit)?) {
        onItemSelectedListener = listener
    }

    private fun resolveNavIconUrl(rawIcon: String?, resId: ResourceID?): String? {
        resId?.let { id ->
            val resolved = WebResourceResolverImpl.resolveResourceUrl(id).trim()
            if (resolved.isNotEmpty()) return resolved
        }
        val raw = rawIcon?.trim().orEmpty()
        if (raw.isEmpty()) return null
        if (raw.startsWith("res://", ignoreCase = true)) {
            Resources.activeTable.findResourceId(raw)?.let { id ->
                val resolved = WebResourceResolverImpl.resolveResourceUrl(id).trim()
                if (resolved.isNotEmpty()) return resolved
            }
            return WebBrowserDomBridge.getPreloadedImageUrl(raw)
                ?: WebBrowserDomBridge.getPreloadedResourceUrl(raw)
                ?: WebBrowserDomBridge.getPreloadedResourceDataUrl(raw)
        }
        val clean = raw.substringBefore('?').substringBefore('#').lowercase()
        val isUrlOrPath = raw.startsWith("data:image/", ignoreCase = true) ||
            raw.startsWith("blob:", ignoreCase = true) ||
            raw.startsWith("http://", ignoreCase = true) ||
            raw.startsWith("https://", ignoreCase = true) ||
            raw.startsWith("/") ||
            raw.startsWith("./") ||
            raw.startsWith("app/", ignoreCase = true) ||
            raw.startsWith("gui/", ignoreCase = true) ||
            clean.endsWith(".svg") ||
            clean.endsWith(".png") ||
            clean.endsWith(".jpg") ||
            clean.endsWith(".jpeg") ||
            clean.endsWith(".webp") ||
            clean.endsWith(".gif") ||
            clean.endsWith(".ico")
        if (isUrlOrPath) {
            return WebBrowserDomBridge.getPreloadedImageUrl(raw)
                ?: WebBrowserDomBridge.getPreloadedResourceUrl(raw)
                ?: raw
        }
        Resources.activeTable.findResourceId(ResourceType.DRAWABLE, raw)?.let { id ->
            val resolved = WebResourceResolverImpl.resolveResourceUrl(id).trim()
            if (resolved.isNotEmpty()) return resolved
        }
        return null
    }

    private fun escapeHtml(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    private fun rebuildNavButtons() {
        navList.clearChildren()
        itemButtons.clear()
        for ((id, label, icon) in itemsList) {
            val iconRes = itemResources[id]
            val resolvedIconUrl = resolveNavIconUrl(icon, iconRes)
            val li = WebDomElement("li").apply {
                classList.addAll(listOf("nav-item", "flex-fill"))
                setAttribute("role", "presentation")
            }
            val btn = WebDomElement("button").apply {
                setAttribute("type", "button")
                setAttribute("role", "tab")
                setAttribute("data-nav-item-id", id)
                classList.addAll(
                    listOf(
                        "nav-link",
                        "w-100",
                        "d-flex",
                        "flex-column",
                        "align-items-center",
                        "justify-content-center",
                        "py-1",
                        "px-2",
                        "small"
                    )
                )
                val iconAttr = resolvedIconUrl ?: icon?.takeIf { it.isNotBlank() }
                if (!iconAttr.isNullOrBlank()) {
                    setAttribute("data-nav-icon", iconAttr)
                }
                textContent = label
                if (!resolvedIconUrl.isNullOrBlank()) {
                    val clean = resolvedIconUrl.substringBefore('?').substringBefore('#').lowercase()
                    val format = iconRes?.let { Resources.activeTable.getDrawable(it)?.format }?.lowercase()
                    val isSvg = clean.endsWith(".svg") ||
                        resolvedIconUrl.startsWith("data:image/svg+xml", ignoreCase = true) ||
                        format == "svg"
                    val iconHtml = if (isSvg) {
                        val safeCssUrl = resolvedIconUrl.replace("'", "\\'")
                        "<span class=\"nav-icon genericui-icon-mask\" aria-hidden=\"true\" style=\"width:18px;height:18px;-webkit-mask-image:url('$safeCssUrl');mask-image:url('$safeCssUrl');margin-bottom:2px;\"></span>"
                    } else {
                        "<img class=\"nav-icon\" src=\"${escapeHtml(resolvedIconUrl)}\" alt=\"\" style=\"width:18px;height:18px;object-fit:contain;margin-bottom:2px;pointer-events:none;\" />"
                    }
                    innerHTML = "$iconHtml<span class=\"nav-label\">${escapeHtml(label)}</span>"
                }
                addEventListener("click") {
                    setSelectedItemId(id)
                }
            }
            if (!isEffectivelyFocusableInDom()) {
                applyElementTabIndex(btn, false)
            }
            itemButtons[id] = btn
            li.appendChild(btn)
            navList.appendChild(li)
        }
        syncActiveButtonStates()
    }

    private fun syncActiveButtonStates() {
        for ((id, btn) in itemButtons) {
            val isActive = (id == selectedId)
            if (isActive) {
                btn.classList.add("active")
                btn.setAttribute("aria-selected", "true")
            } else {
                btn.classList.remove("active")
                btn.setAttribute("aria-selected", "false")
            }
        }
    }
}
