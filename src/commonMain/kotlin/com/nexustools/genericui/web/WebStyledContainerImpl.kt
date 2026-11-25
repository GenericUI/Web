package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.layout.StyledContainerNativeImpl
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.StyledVisualSpec

/**
 * Web implementation of [StyledContainerNativeImpl] rendering `<genericui:styled-container>`
 * with cross-platform background color (including RGBA alpha transparency), CSS gradients
 * (`linear-gradient` / `radial-gradient`), borders, corner radii, padding, and opacity.
 */
class WebStyledContainerImpl(
    classPrefix: String = "styled-container",
    tagName: String = "genericui:styled-container"
) : WebContainerImpl(classPrefix, tagName), StyledContainerNativeImpl<WebDomElement> {

    private var visualsState: StyledVisualSpec = StyledVisualSpec.EMPTY
    private val appliedVisualKeys = linkedSetOf<String>()

    init {
        nativeWidget.setAttribute("data-styled-container", "true")
    }

    override fun setStyledVisuals(visuals: StyledVisualSpec) {
        visualsState = visuals
        applyStyledVisualsToDom(visuals)
    }

    override fun getStyledVisuals(): StyledVisualSpec = visualsState

    override fun applyComponentStyle(style: ComponentStyle) {
        super<WebContainerImpl>.applyComponentStyle(style)
        applyStyledVisualsToDom(visualsState)
    }

    override fun applyComputedStyle(style: ComputedStyle) {
        super<WebContainerImpl>.applyComputedStyle(style)
        applyStyledVisualsToDom(visualsState)
    }

    private fun applyStyledVisualsToDom(visuals: StyledVisualSpec) {
        WebStyledVisualUtil.applyStyledVisualsToDom(
            impl = this,
            appliedVisualKeys = appliedVisualKeys,
            effective = visuals
        )
    }
}
