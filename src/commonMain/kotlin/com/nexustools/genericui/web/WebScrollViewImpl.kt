package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.layout.ScrollViewNativeImpl

/**
 * Web implementation of [ScrollViewNativeImpl] rendered as `<genericui:scrollview class="overflow-auto">`.
 */
internal class WebScrollViewImpl(
    tagName: String = "genericui:scrollview"
) : WebBaseContainerNativeImpl(tagName.ifBlank { "genericui:scrollview" }, "overflow-auto"), ScrollViewNativeImpl<WebDomElement> {
    override fun scrollTo(x: Int, y: Int) {
        setScrollPosition(x, y, smooth = false)
    }

    override fun scrollToBottom() {
        setScrollPosition(getScrollX(), getScrollHeight(), smooth = false)
    }
}
