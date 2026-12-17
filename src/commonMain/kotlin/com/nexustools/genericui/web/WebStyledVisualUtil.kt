package com.nexustools.genericui.web

import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.StyledVisualSpec
import com.nexustools.genericui.style.theme.SystemThemeDetector
import com.nexustools.genericui.web.style.WebCssValueSerializer

/**
 * Shared DOM styling & interactive state helper used by [WebStyledContainerImpl],
 * [WebStyledButtonImpl], and [WebStyledComponentImpl] to synchronize [StyledVisualSpec]
 * properties onto a [WebDomElement] without clobbering stylesheet cascade rules or
 * explicit [com.nexustools.genericui.style.css.ComponentStyle] inline overrides.
 */
internal object WebStyledVisualUtil {

    private val SEMANTIC_BUTTON_CLASS_REGEX =
        Regex("^(?:styled-)?btn-(?:outline-)?(?:primary|secondary|success|danger|warning|info|light|dark|link)$")

    internal fun resolveIsDarkTheme(element: WebDomElement? = null): Boolean {
        var cur: WebDomElement? = element
        while (cur != null) {
            when (cur.getAttribute("data-surface-theme")?.trim()?.lowercase()) {
                "dark" -> return true
                "light" -> return false
                "auto" -> {
                    val appTheme = Application.current?.getResolvedTheme()
                    if (appTheme != null) return appTheme == ThemeMode.DARK
                    return SystemThemeDetector.detectSystemTheme() == ThemeMode.DARK
                }
            }
            when (cur.getAttribute("data-bs-theme")?.trim()?.lowercase()) {
                "dark" -> return true
                "light" -> return false
            }
            val classes = cur.enumClasses + cur.classList
            if ("bs-theme-dark" in classes) return true
            if ("bs-theme-light" in classes) return false
            cur = cur.parent
        }
        val appTheme = Application.current?.getResolvedTheme()
        if (appTheme != null) {
            return appTheme == ThemeMode.DARK
        }
        return SystemThemeDetector.detectSystemTheme() == ThemeMode.DARK
    }

    internal fun isSemanticStyledButton(element: WebDomElement): Boolean {
        if (!element.tagName.equals("button", ignoreCase = true)) return false
        return (element.enumClasses + element.classList).any { token ->
            SEMANTIC_BUTTON_CLASS_REGEX.matches(token)
        }
    }

    fun resolveStyledVisuals(
        componentStyle: ComponentStyle?,
        computedStyle: ComputedStyle,
        baseVisuals: StyledVisualSpec,
        hoverVisuals: StyledVisualSpec? = null,
        focusVisuals: StyledVisualSpec? = null,
        activeVisuals: StyledVisualSpec? = null,
        disabledVisuals: StyledVisualSpec? = null,
        isEnabled: Boolean,
        isHovered: Boolean,
        isFocused: Boolean,
        isActivePressed: Boolean,
        element: WebDomElement? = null
    ): StyledVisualSpec {
        val isDark = resolveIsDarkTheme(element)
        val computedBase = StyledVisualSpec.fromComponentAndComputed(
            componentStyle = componentStyle,
            computedStyle = computedStyle,
            snapshot = null,
            darkTheme = isDark
        )
        var effective = computedBase.mergeWith(baseVisuals)
        if (!isEnabled) {
            val disabledSpec = computedStyle.disabledStyle?.let { StyledVisualSpec.fromComputedStyle(it) }
            return effective.mergeWith(disabledSpec).mergeWith(disabledVisuals)
        }
        if (isFocused) {
            val focusSpec = computedStyle.focusStyle?.let { StyledVisualSpec.fromComputedStyle(it) }
            effective = effective.mergeWith(focusSpec).mergeWith(focusVisuals)
        }
        if (isHovered) {
            val hoverSpec = computedStyle.hoverStyle?.let { StyledVisualSpec.fromComputedStyle(it) }
            effective = effective.mergeWith(hoverSpec).mergeWith(hoverVisuals)
        }
        if (isActivePressed) {
            val activeSpec = computedStyle.activeStyle?.let { StyledVisualSpec.fromComputedStyle(it) }
            effective = effective.mergeWith(activeSpec).mergeWith(activeVisuals)
        }
        return effective
    }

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
        val semanticButton = isSemanticStyledButton(element)
        val nextKeys = linkedSetOf<String>()

        fun setVisualProp(key: String, value: String, important: Boolean = false) {
            nextKeys.add(key)
            element.setStyle(key, value, important)
        }

        val gradient = effective.backgroundGradient
        effective.backgroundColor?.let {
            if (!semanticButton || gradient != null) {
                setVisualProp("background-color", it.toCssRgbaString())
            } else {
                impl.restoreExplicitComponentStyleProperty("background-color")
            }
        }
        if (gradient != null) {
            setVisualProp("background-image", WebCssValueSerializer.serializeGradient(gradient))
        } else if (baseVisuals.backgroundGradient != null && effective.backgroundColor != null) {
            setVisualProp("background-image", "none")
        }
        effective.textColor?.let {
            if (!semanticButton) {
                setVisualProp("color", it.toCssRgbaString())
            } else {
                impl.restoreExplicitComponentStyleProperty("color")
            }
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
            setVisualProp("font-size", "${WebCssValueSerializer.formatFloat(it)}px")
        }
        effective.fontWeightNumeric?.takeIf { it > 0 }?.let {
            setVisualProp("font-weight", it.toString())
        }
        if (!semanticButton) {
            if (effective.hasBorder) {
                setVisualProp("border-width", "${WebCssValueSerializer.formatFloat(effective.borderWidthPx ?: 1f)}px")
                setVisualProp("border-style", (effective.borderStyle?.cssValue ?: "solid"))
                effective.borderColor?.let {
                    setVisualProp("border-color", it.toCssRgbaString())
                }
            } else if (effective.borderWidthPx != null && effective.borderWidthPx <= 0f) {
                setVisualProp("border", "none", important = true)
                setVisualProp("border-width", "0px", important = true)
            }
        } else {
            impl.restoreExplicitComponentStyleProperty("border")
            impl.restoreExplicitComponentStyleProperty("border-width")
            impl.restoreExplicitComponentStyleProperty("border-style")
            impl.restoreExplicitComponentStyleProperty("border-color")
        }
        effective.borderRadiusPx?.let {
            setVisualProp("border-radius", "${WebCssValueSerializer.formatFloat(it)}px")
        }
        effective.opacity?.let {
            setVisualProp("opacity", WebCssValueSerializer.formatFloat(it))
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
            val ringW = WebCssValueSerializer.formatFloat(effective.focusRingWidthPx ?: 2f)
            val ringColor = effective.focusRingColor!!.toCssRgbaString()
            setVisualProp("outline", "${ringW}px solid $ringColor")
            setVisualProp("outline-offset", "1px")
        } else if (!isFocused && (focusVisuals?.hasFocusRing == true || baseVisuals.hasFocusRing)) {
            setVisualProp("outline", "none")
        }
        val shadowColor = effective.boxShadowColor
        val shadowBlur = effective.boxShadowBlurPx
        if (shadowColor != null && shadowBlur != null && shadowBlur > 0f) {
            setVisualProp(
                "box-shadow",
                "0px 2px ${WebCssValueSerializer.formatFloat(shadowBlur)}px ${shadowColor.toCssRgbaString()}"
            )
        }
        WebBackdropFilterUtil.applyToElement(element, effective)
        effective.filter?.let {
            setVisualProp("filter", WebCssValueSerializer.serializeFilter(it))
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
