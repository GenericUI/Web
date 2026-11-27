package com.nexustools.genericui.web

import com.nexustools.genericui.style.css.StyledVisualSpec

/**
 * Shared DOM styling & interactive state helper used by [WebStyledContainerImpl],
 * [WebStyledButtonImpl], and [WebStyledComponentImpl] to synchronize [StyledVisualSpec]
 * properties onto a [WebDomElement] without clobbering stylesheet cascade rules or
 * explicit [com.nexustools.genericui.style.css.ComponentStyle] inline overrides.
 */
internal object WebStyledVisualUtil {

    fun attachInteractiveStateListeners(
        impl: WebBaseNativeImpl,
        onStateChanged: () -> Unit
    ) {
        val el = impl.nativeWidget
        el.addEventListener("mouseenter") {
            if (impl.isEnabled()) {
                impl.setHoveredState(true)
                onStateChanged()
            }
        }
        el.addEventListener("mouseleave") {
            impl.setHoveredState(false)
            if (impl.isActivePressedState()) {
                impl.setActivePressedState(false)
            }
            onStateChanged()
        }
        el.addEventListener("focus") {
            if (impl.isEnabled() && impl.isFocusable()) {
                impl.setFocusedState(true)
                onStateChanged()
            }
        }
        el.addEventListener("blur") {
            impl.setFocusedState(false)
            onStateChanged()
        }
        el.addEventListener("pointerdown") {
            if (impl.isEnabled()) {
                impl.setActivePressedState(true)
                onStateChanged()
            }
        }
        el.addEventListener("pointerup") {
            impl.setActivePressedState(false)
            onStateChanged()
        }
    }

    fun applyStyledVisualsToDom(
        impl: WebBaseNativeImpl,
        appliedVisualKeys: MutableSet<String>,
        effective: StyledVisualSpec,
        baseVisuals: StyledVisualSpec = effective,
        focusVisuals: StyledVisualSpec? = null,
        isFocused: Boolean = false
    ) {
        val element = impl.nativeWidget
        val nextKeys = linkedSetOf<String>()

        fun setVisualProp(key: String, value: String, important: Boolean = false) {
            nextKeys.add(key)
            element.setStyle(key, value, important)
        }

        effective.backgroundColor?.let {
            setVisualProp("background-color", it.toCssRgbaString())
        }
        val gradient = effective.backgroundGradient
        if (gradient != null) {
            setVisualProp("background-image", gradient.toCssString())
        } else if (baseVisuals.backgroundGradient != null && effective.backgroundColor != null) {
            setVisualProp("background-image", "none")
        }
        effective.textColor?.let {
            setVisualProp("color", it.toCssRgbaString())
        }
        val placeholderColor = effective.placeholderColor
        if (placeholderColor != null) {
            setVisualProp("--gui-placeholder-color", placeholderColor.toCssRgbaString())
            element.setAttribute("data-has-placeholder-color", "true")
        } else if (element.hasAttribute("data-has-placeholder-color")) {
            element.removeAttribute("data-has-placeholder-color")
        }
        effective.fontFamily?.takeIf { it.isNotBlank() }?.let {
            setVisualProp("font-family", it)
        }
        effective.fontSizePx?.takeIf { it > 0f }?.let {
            setVisualProp("font-size", "${it}px")
        }
        effective.fontWeightNumeric?.takeIf { it > 0 }?.let {
            setVisualProp("font-weight", it.toString())
        }
        if (effective.hasBorder) {
            setVisualProp("border-width", "${effective.borderWidthPx ?: 1f}px")
            setVisualProp("border-style", (effective.borderStyle?.cssValue ?: "solid"))
            effective.borderColor?.let {
                setVisualProp("border-color", it.toCssRgbaString())
            }
        } else if (effective.borderWidthPx != null && effective.borderWidthPx <= 0f) {
            setVisualProp("border", "none", important = true)
            setVisualProp("border-width", "0px", important = true)
        }
        effective.borderRadiusPx?.let {
            setVisualProp("border-radius", "${it}px")
        }
        effective.opacity?.let {
            setVisualProp("opacity", it.toString())
        }
        effective.padding?.let { pad ->
            setVisualProp("padding", "${pad.top}px ${pad.right}px ${pad.bottom}px ${pad.left}px")
        }
        effective.widthPx?.takeIf { it > 0 }?.let {
            setVisualProp("width", "${it}px")
        }
        effective.heightPx?.takeIf { it > 0 }?.let {
            setVisualProp("height", "${it}px")
        }
        effective.minWidthPx?.takeIf { it > 0 }?.let {
            setVisualProp("min-width", "${it}px")
        }
        effective.minHeightPx?.takeIf { it > 0 }?.let {
            setVisualProp("min-height", "${it}px")
        }
        if (isFocused && effective.hasFocusRing) {
            val ringW = effective.focusRingWidthPx ?: 2f
            val ringColor = effective.focusRingColor!!.toCssRgbaString()
            setVisualProp("outline", "${ringW}px solid $ringColor")
            setVisualProp("outline-offset", "1px")
        } else if (!isFocused && (focusVisuals?.hasFocusRing == true || baseVisuals.hasFocusRing)) {
            setVisualProp("outline", "none")
        }
        val shadowColor = effective.boxShadowColor
        if (shadowColor != null && (effective.boxShadowBlurPx ?: 0f) > 0f) {
            setVisualProp(
                "box-shadow",
                "0px 2px ${effective.boxShadowBlurPx}px ${shadowColor.toCssRgbaString()}"
            )
        }
        WebBackdropFilterUtil.applyToElement(element, effective)
        effective.filter?.let {
            setVisualProp("filter", it.toCssString())
        }

        for (staleKey in appliedVisualKeys) {
            if (staleKey !in nextKeys) {
                if (!impl.restoreExplicitComponentStyleProperty(staleKey)) {
                    element.setStyle(staleKey, null, false)
                }
            }
        }
        appliedVisualKeys.clear()
        appliedVisualKeys.addAll(nextKeys)
    }
}
