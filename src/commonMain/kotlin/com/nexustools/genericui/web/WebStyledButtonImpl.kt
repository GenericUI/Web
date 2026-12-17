package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.action.StyledButtonNativeImpl
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.StyledVisualSpec

/**
 * Web implementation of [StyledButtonNativeImpl] extending [WebButtonImpl] with full support
 * for solid/transparent/gradient backgrounds, borders, corner radii, SVG/image icon tinting,
 * and interactive `:hover`, `:focus`, `:active`, and `:disabled` visual state overrides.
 */
internal class WebStyledButtonImpl(
    classPrefix: String = "styled-btn"
) : WebButtonImpl(classPrefix), StyledButtonNativeImpl<WebDomElement> {

    private var baseVisualsState: StyledVisualSpec = StyledVisualSpec.EMPTY
    private var hoverVisualsState: StyledVisualSpec? = null
    private var focusVisualsState: StyledVisualSpec? = null
    private var activeVisualsState: StyledVisualSpec? = null
    private var disabledVisualsState: StyledVisualSpec? = null

    private var hoveredFlag: Boolean = false
    private var focusedFlag: Boolean = false
    private var activePressedFlag: Boolean = false
    private val appliedVisualKeys = linkedSetOf<String>()

    init {
        nativeWidget.setAttribute("data-styled-button", "true")
        WebStyledVisualUtil.attachInteractiveStateListeners(this) {
            nativeWidget.setAttribute("data-hovered", isHoveredState().toString())
            nativeWidget.setAttribute("data-focused", isFocusedState().toString())
            nativeWidget.setAttribute("data-active-pressed", isActivePressedState().toString())
            syncActiveVisualsToDom()
        }
    }

    override fun setAttribute(name: String, value: String?) {
        super<WebButtonImpl>.setAttribute(name, value)
        if (WebBackdropFilterUtil.isBackdropAttributeName(name)) {
            syncActiveVisualsToDom()
        }
    }

    override fun setHoveredState(hovered: Boolean) {
        val coerced = if (!isEnabled()) false else hovered
        if (hoveredFlag != coerced) {
            hoveredFlag = coerced
            nativeWidget.setAttribute("data-hovered", coerced.toString())
            syncActiveVisualsToDom()
        }
    }

    override fun isHoveredState(): Boolean = if (!isEnabled()) false else hoveredFlag

    override fun setFocusedState(focused: Boolean) {
        val coerced = if (!isEnabled() || !isFocusable()) false else focused
        val changed = focusedFlag != coerced
        focusedFlag = coerced
        super<WebButtonImpl>.setFocusedState(coerced)
        if (changed) {
            nativeWidget.setAttribute("data-focused", coerced.toString())
            syncActiveVisualsToDom()
        }
    }

    override fun isFocusedState(): Boolean = if (!isEnabled() || !isFocusable()) false else focusedFlag

    override fun setActivePressedState(active: Boolean) {
        val coerced = if (!isEnabled()) false else active
        if (activePressedFlag != coerced) {
            activePressedFlag = coerced
            nativeWidget.setAttribute("data-active-pressed", coerced.toString())
            syncActiveVisualsToDom()
        }
    }

    override fun isActivePressedState(): Boolean = if (!isEnabled()) false else activePressedFlag

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (!enabled) {
            hoveredFlag = false
            focusedFlag = false
            activePressedFlag = false
            super<WebButtonImpl>.setFocusedState(false)
            nativeWidget.setAttribute("data-hovered", "false")
            nativeWidget.setAttribute("data-focused", "false")
            nativeWidget.setAttribute("data-active-pressed", "false")
        }
        syncActiveVisualsToDom()
    }

    override fun setBaseVisuals(visuals: StyledVisualSpec) {
        baseVisualsState = visuals
        syncActiveVisualsToDom()
    }

    override fun getBaseVisuals(): StyledVisualSpec = baseVisualsState

    override fun setHoverVisuals(visuals: StyledVisualSpec?) {
        hoverVisualsState = visuals
        syncActiveVisualsToDom()
    }

    override fun getHoverVisuals(): StyledVisualSpec? = hoverVisualsState

    override fun setFocusVisuals(visuals: StyledVisualSpec?) {
        focusVisualsState = visuals
        syncActiveVisualsToDom()
    }

    override fun getFocusVisuals(): StyledVisualSpec? = focusVisualsState

    override fun setActiveVisuals(visuals: StyledVisualSpec?) {
        activeVisualsState = visuals
        syncActiveVisualsToDom()
    }

    override fun getActiveVisuals(): StyledVisualSpec? = activeVisualsState

    override fun setDisabledVisuals(visuals: StyledVisualSpec?) {
        disabledVisualsState = visuals
        syncActiveVisualsToDom()
    }

    override fun getDisabledVisuals(): StyledVisualSpec? = disabledVisualsState

    override fun applyComponentStyle(style: ComponentStyle) {
        super<WebButtonImpl>.applyComponentStyle(style)
        syncActiveVisualsToDom()
    }

    override fun applyComputedStyle(style: ComputedStyle) {
        super<WebButtonImpl>.applyComputedStyle(style)
        syncActiveVisualsToDom()
    }

    override fun resolveCurrentVisuals(): StyledVisualSpec =
        WebStyledVisualUtil.resolveStyledVisuals(
            componentStyle = lastComponentStyle,
            computedStyle = lastComputedStyle,
            baseVisuals = baseVisualsState,
            hoverVisuals = hoverVisualsState,
            focusVisuals = focusVisualsState,
            activeVisuals = activeVisualsState,
            disabledVisuals = disabledVisualsState,
            isEnabled = isEnabled(),
            isHovered = hoveredFlag,
            isFocused = focusedFlag,
            isActivePressed = activePressedFlag
        )

    private fun syncActiveVisualsToDom() {
        WebStyledVisualUtil.applyStyledVisualsToDom(
            impl = this,
            appliedVisualKeys = appliedVisualKeys,
            effective = resolveCurrentVisuals(),
            baseVisuals = baseVisualsState,
            focusVisuals = focusVisualsState,
            isFocused = focusedFlag
        )
    }
}
