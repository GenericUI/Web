package com.nexustools.genericui.web

import com.nexustools.genericui.core.AbstractContainerNativeImpl
import com.nexustools.genericui.core.NativeImpl
import com.nexustools.genericui.enums.bootstrap.OverflowBehavior
import com.nexustools.genericui.web.style.WebCssValueSerializer

/**
 * Base container [AbstractContainerNativeImpl] for the `:web` backend.
 */
open class WebBaseContainerNativeImpl(
    tagName: String = "div",
    componentClassPrefix: String = "container"
) : WebBaseNativeImpl(tagName, componentClassPrefix), AbstractContainerNativeImpl<WebDomElement> {

    private var onScrollCallback: ((scrollX: Int, scrollY: Int) -> Unit)? = null
    private var lastSyncedOverflowX: OverflowBehavior? = null
    private var lastSyncedOverflowY: OverflowBehavior? = null

    init {
        nativeWidget.addEventListener("scroll") {
            onScrollCallback?.invoke(getScrollX(), getScrollY())
        }
    }

    override fun setFocusable(focusable: Boolean) {
        if (!focusable) {
            blurFocusedSubtree(nativeWidget)
        }
        super<WebBaseNativeImpl>.setFocusable(focusable)
        applyElementTabIndex(nativeWidget, focusable)
    }

    private fun blurFocusedSubtree(root: WebDomElement) {
        WebBrowserDomBridge.blurDomElement(root)
        fun walk(node: WebDomElement) {
            for (child in node.children) {
                val owner = child.ownerNativeImpl as? WebBaseNativeImpl
                if (owner != null && owner.isFocusedState()) {
                    owner.setFocusedState(false)
                }
                val tag = child.tagName.lowercase()
                if (owner != null ||
                    tag == "button" ||
                    tag == "input" ||
                    tag == "select" ||
                    tag == "textarea" ||
                    (tag == "a" && child.hasAttribute("href")) ||
                    child.hasAttribute("tabindex")
                ) {
                    WebBrowserDomBridge.blurDomElement(child)
                }
                walk(child)
            }
        }
        walk(root)
    }

    override fun addChildNative(childImpl: NativeImpl<*>, index: Int) {
        val childDom = childImpl.nativeWidget as? WebDomElement ?: return
        nativeWidget.insertChildAt(index, childDom.resolveMountElement())
    }

    override fun removeChildNative(childImpl: NativeImpl<*>) {
        val childDom = childImpl.nativeWidget as? WebDomElement ?: return
        val mountDom = childDom.resolveMountElement()
        if (!nativeWidget.removeChild(mountDom)) {
            nativeWidget.removeChild(childDom)
        }
    }

    override fun clearChildrenNative() {
        nativeWidget.clearChildren()
    }

    override fun enableHardwareLayerCache(enabled: Boolean) {
        if (enabled) {
            nativeWidget.style["will-change"] = "transform, opacity"
        } else {
            nativeWidget.style.remove("will-change")
        }
    }

    override fun syncOverflowPolicy(overflowX: OverflowBehavior, overflowY: OverflowBehavior) {
        lastSyncedOverflowX = overflowX
        lastSyncedOverflowY = overflowY
        nativeWidget.setStyle(
            "overflow-x",
            WebCssValueSerializer.serializeOverflow(overflowX),
            nativeWidget.isStyleImportant("overflow-x")
        )
        nativeWidget.setStyle(
            "overflow-y",
            WebCssValueSerializer.serializeOverflow(overflowY),
            nativeWidget.isStyleImportant("overflow-y")
        )
    }

    override fun setScrollPosition(x: Int, y: Int, smooth: Boolean) {
        val allowsHorizontalScroll =
            lastSyncedOverflowX != OverflowBehavior.CLIP && lastSyncedOverflowX != OverflowBehavior.VISIBLE
        val allowsVerticalScroll =
            lastSyncedOverflowY != OverflowBehavior.CLIP && lastSyncedOverflowY != OverflowBehavior.VISIBLE
        val targetX = if (allowsHorizontalScroll) x.coerceAtLeast(0) else getScrollX()
        val targetY = if (allowsVerticalScroll) y.coerceAtLeast(0) else getScrollY()
        nativeWidget.updateScrollFromBrowser(
            newScrollTop = targetY.toDouble(),
            newScrollLeft = targetX.toDouble()
        )
        WebBrowserDomBridge.scrollTo(nativeWidget, targetX, targetY, smooth)
    }

    override fun getScrollX(): Int =
        WebBrowserDomBridge.getScrollLeft(nativeWidget, nativeWidget.scrollLeft.toInt())

    override fun getScrollY(): Int =
        WebBrowserDomBridge.getScrollTop(nativeWidget, nativeWidget.scrollTop.toInt())

    override fun getScrollWidth(): Int =
        WebBrowserDomBridge.getScrollWidth(nativeWidget, nativeWidget.scrollWidth)

    override fun getScrollHeight(): Int =
        WebBrowserDomBridge.getScrollHeight(nativeWidget, nativeWidget.scrollHeight)

    override fun setOnScroll(listener: ((scrollX: Int, scrollY: Int) -> Unit)?) {
        onScrollCallback = listener
    }
}
