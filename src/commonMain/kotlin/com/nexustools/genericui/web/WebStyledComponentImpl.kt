package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.surface.StyledComponentNativeImpl
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.StyledVisualSpec

/**
 * Web implementation of [StyledComponentNativeImpl] rendering `<genericui:styled-component>`
 * (or an explicit custom tag) with full [StyledVisualSpec] support and interactive `:hover`,
 * `:focus`, `:active`, and `:disabled` visual state overrides.
 */
internal class WebStyledComponentImpl(
    classPrefix: String = "styled-component",
    tagName: String = "genericui:styled-component"
) : WebBaseNativeImpl(
    WebNamespaceSpec.inferTagForClassPrefix(classPrefix, tagName),
    classPrefix
), StyledComponentNativeImpl<WebDomElement> {

    private var baseVisualsState: StyledVisualSpec = StyledVisualSpec.EMPTY
    private var hoverVisualsState: StyledVisualSpec? = null
    private var focusVisualsState: StyledVisualSpec? = null
    private var activeVisualsState: StyledVisualSpec? = null
    private var disabledVisualsState: StyledVisualSpec? = null
    private val appliedVisualKeys = linkedSetOf<String>()

    init {
        nativeWidget.setAttribute("data-styled-component", "true")
        WebStyledVisualUtil.attachInteractiveStateListeners(this) {
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun setAttribute(name: String, value: String?) {
        super<WebBaseNativeImpl>.setAttribute(name, value)
        if (WebBackdropFilterUtil.isBackdropAttributeName(name)) {
            syncActiveVisualsToDom()
        }
    }

    override fun setHoveredState(hovered: Boolean) {
        val before = isHoveredState()
        super<WebBaseNativeImpl>.setHoveredState(hovered)
        if (before != isHoveredState()) {
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun setFocusedState(focused: Boolean) {
        val before = isFocusedState()
        super<WebBaseNativeImpl>.setFocusedState(focused)
        if (before != isFocusedState()) {
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun setActivePressedState(active: Boolean) {
        val before = isActivePressedState()
        super<WebBaseNativeImpl>.setActivePressedState(active)
        if (before != isActivePressedState()) {
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        syncInteractiveAttributesAndVisuals()
    }

    override fun setStyledVisuals(visuals: StyledVisualSpec) {
        baseVisualsState = visuals
        syncActiveVisualsToDom()
    }

    override fun getStyledVisuals(): StyledVisualSpec = baseVisualsState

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
        super<WebBaseNativeImpl>.applyComponentStyle(style)
        syncActiveVisualsToDom()
    }

    override fun applyComputedStyle(style: ComputedStyle) {
        super<WebBaseNativeImpl>.applyComputedStyle(style)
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
            isHovered = isHoveredState(),
            isFocused = isFocusedState(),
            isActivePressed = isActivePressedState()
        )

    private fun syncInteractiveAttributesAndVisuals() {
        nativeWidget.setAttribute("data-hovered", isHoveredState().toString())
        nativeWidget.setAttribute("data-focused", isFocusedState().toString())
        nativeWidget.setAttribute("data-active-pressed", isActivePressedState().toString())
        syncActiveVisualsToDom()
    }

    private fun syncActiveVisualsToDom() {
        WebStyledVisualUtil.applyStyledVisualsToDom(
            impl = this,
            appliedVisualKeys = appliedVisualKeys,
            effective = resolveCurrentVisuals(),
            baseVisuals = baseVisualsState,
            focusVisuals = focusVisualsState,
            isFocused = isFocusedState()
        )
    }
}
