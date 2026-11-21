package com.nexustools.genericui.web

import com.nexustools.genericui.style.css.StyledVisualSpec

/**
 * Shared DOM helper applying CSS `backdrop-filter`, `-webkit-backdrop-filter`, and hardware
 * compositor layer promotion (`transform: translateZ(0)`) for [WebStyledContainerImpl] and
 * [WebStyledButtonImpl].
 */
internal object WebBackdropFilterUtil {

    private const val ATTR_PROMOTED = "data-backdrop-compositor-promoted"

    fun applyToElement(element: WebDomElement, visuals: StyledVisualSpec) {
        val backdropCss = visuals.backdropFilter?.takeIf { !it.isNone }?.toCssString()
            ?: visuals.backdropBlurPx?.takeIf { it > 0f }?.let { "blur(${it}px)" }

        if (backdropCss != null) {
            element.setStyle("backdrop-filter", backdropCss)
            element.setStyle("-webkit-backdrop-filter", backdropCss)
            promoteCompositorLayer(element)
        } else {
            element.setStyle("backdrop-filter", null)
            element.setStyle("-webkit-backdrop-filter", null)
            clearCompositorPromotionIfOwned(element)
        }
    }

    private fun promoteCompositorLayer(element: WebDomElement) {
        val currentTransform = element.getStyle("transform")?.trim()
        when {
            currentTransform.isNullOrEmpty() || currentTransform.equals("none", ignoreCase = true) -> {
                element.setStyle("transform", "translateZ(0)")
                element.setAttribute(ATTR_PROMOTED, "true")
            }
            !currentTransform.contains("translateZ(", ignoreCase = true) &&
                !currentTransform.contains("translate3d(", ignoreCase = true) -> {
                element.setStyle("transform", "$currentTransform translateZ(0)")
                element.setAttribute(ATTR_PROMOTED, "true")
            }
        }
    }

    private fun clearCompositorPromotionIfOwned(element: WebDomElement) {
        if (element.attributes[ATTR_PROMOTED] != "true") return
        val currentTransform = element.getStyle("transform")?.trim()
        if (currentTransform == "translateZ(0)") {
            element.setStyle("transform", null)
        } else if (!currentTransform.isNullOrEmpty()) {
            val cleaned = currentTransform.replace("translateZ(0)", "").trim()
            element.setStyle("transform", cleaned.ifEmpty { null })
        }
        element.removeAttribute(ATTR_PROMOTED)
    }
}
