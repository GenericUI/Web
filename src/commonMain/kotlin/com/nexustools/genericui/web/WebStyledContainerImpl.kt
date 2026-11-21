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

    private fun isTextBubbleComponent(): Boolean {
        val raw = "${nativeWidget.tagName} $componentClassPrefix".trim().lowercase()
        val tokens = raw.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return tokens.any {
            val norm = it.removePrefix("genericui:")
            norm == "text-bubble" || norm == "textbubble" || norm == "gui-text-bubble"
        }
    }

    private fun applyStyledVisualsToDom(visuals: StyledVisualSpec) {
        val effVisuals = if (isTextBubbleComponent()) visuals.withoutBackdropFilter() else visuals
        effVisuals.backgroundColor?.let {
            nativeWidget.setStyle("background-color", it.toCssRgbaString())
        }
        effVisuals.backgroundGradient?.let {
            nativeWidget.setStyle("background-image", it.toCssString())
        }
        effVisuals.textColor?.let {
            nativeWidget.setStyle("color", it.toCssRgbaString())
        }
        if (effVisuals.hasBorder) {
            nativeWidget.setStyle("border-width", "${effVisuals.borderWidthPx ?: 1f}px")
            nativeWidget.setStyle("border-style", (effVisuals.borderStyle?.cssValue ?: "solid"))
            effVisuals.borderColor?.let {
                nativeWidget.setStyle("border-color", it.toCssRgbaString())
            }
        } else if (effVisuals.borderWidthPx != null && effVisuals.borderWidthPx <= 0f) {
            nativeWidget.setStyle("border", "none")
            nativeWidget.setStyle("border-width", "0px")
        }
        effVisuals.borderRadiusPx?.let {
            nativeWidget.setStyle("border-radius", "${it}px")
        }
        effVisuals.opacity?.let {
            nativeWidget.setStyle("opacity", it.toString())
        }
        effVisuals.padding?.let { pad ->
            nativeWidget.setStyle("padding", "${pad.top}px ${pad.right}px ${pad.bottom}px ${pad.left}px")
        }
        if (effVisuals.boxShadowColor != null && (effVisuals.boxShadowBlurPx ?: 0f) > 0f) {
            nativeWidget.setStyle(
                "box-shadow",
                "0px 2px ${effVisuals.boxShadowBlurPx}px ${effVisuals.boxShadowColor.toCssRgbaString()}"
            )
        }
        if (isTextBubbleComponent()) {
            WebBackdropFilterUtil.applyToElement(nativeWidget, effVisuals.withoutBackdropFilter())
        } else {
            WebBackdropFilterUtil.applyToElement(nativeWidget, effVisuals)
        }
        effVisuals.filter?.let {
            nativeWidget.setStyle("filter", it.toCssString())
        }
    }
}
