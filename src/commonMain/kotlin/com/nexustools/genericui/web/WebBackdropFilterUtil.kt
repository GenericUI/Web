package com.nexustools.genericui.web

import com.nexustools.genericui.style.css.CssFilter
import com.nexustools.genericui.style.css.StyledVisualSpec
import com.nexustools.genericui.web.style.WebCssValueSerializer

/**
 * Shared DOM helper applying CSS `backdrop-filter`, `-webkit-backdrop-filter`, and hardware
 * compositor layer promotion (`transform: translateZ(0)`) for [WebStyledContainerImpl],
 * [WebStyledComponentImpl], and [WebStyledButtonImpl].
 */
internal object WebBackdropFilterUtil {

    private const val ATTR_PROMOTED = "data-backdrop-compositor-promoted"

    fun isBackdropAttributeName(name: String): Boolean =
        name.equals("backdrop-filter", ignoreCase = true) ||
            name.equals("-webkit-backdrop-filter", ignoreCase = true) ||
            name.equals("backdropFilter", ignoreCase = true) ||
            name.equals("backdropBlurPx", ignoreCase = true)

    fun applyToElement(element: WebDomElement, visuals: StyledVisualSpec) {
        val attrFilterRaw = element.getAttribute("backdrop-filter")
            ?: element.getAttribute("-webkit-backdrop-filter")
            ?: element.getAttribute("backdropFilter")
        val attrFilter = attrFilterRaw?.let { CssFilter.parse(it) }
        val attrBlurPx = element.getAttribute("backdropBlurPx")?.toFloatOrNull()
        val effectiveFilter = CssFilter.backdropBlurOrFilter(
            attrBlurPx ?: visuals.backdropBlurPx,
            attrFilter ?: visuals.backdropFilter
        )
        val backdropCss = effectiveFilter?.let(WebCssValueSerializer::serializeFilter)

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
