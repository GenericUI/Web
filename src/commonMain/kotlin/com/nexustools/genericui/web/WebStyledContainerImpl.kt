package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.layout.StyledContainerNativeImpl
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.StyledVisualSpec

/**
 * Web implementation of [StyledContainerNativeImpl] rendering `<genericui:styled-container>`
 * with cross-platform background color (including RGBA alpha transparency), CSS gradients
 * (`linear-gradient` / `radial-gradient`), borders, corner radii, padding, opacity, and
 * full `backdrop-filter` / pseudo-state resolution.
 */
internal class WebStyledContainerImpl(
    classPrefix: String = "styled-container",
    tagName: String = "genericui:styled-container"
) : WebContainerImpl(classPrefix, tagName), StyledContainerNativeImpl<WebDomElement> {

    private var visualsState: StyledVisualSpec = StyledVisualSpec.EMPTY
    private val appliedVisualKeys = linkedSetOf<String>()

    init {
        nativeWidget.setAttribute("data-styled-container", "true")
        WebStyledVisualUtil.attachInteractiveStateListeners(this) {
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun setAttribute(name: String, value: String?) {
        super<WebContainerImpl>.setAttribute(name, value)
        if (WebBackdropFilterUtil.isBackdropAttributeName(name)) {
            syncActiveVisualsToDom()
        }
    }

    override fun setHoveredState(hovered: Boolean) {
        val before = isHoveredState()
        super<WebContainerImpl>.setHoveredState(hovered)
        if (before != isHoveredState()) {
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun setFocusedState(focused: Boolean) {
        val before = isFocusedState()
        super<WebContainerImpl>.setFocusedState(focused)
        if (before != isFocusedState()) {
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun setActivePressedState(active: Boolean) {
        val before = isActivePressedState()
        super<WebContainerImpl>.setActivePressedState(active)
        if (before != isActivePressedState()) {
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        syncInteractiveAttributesAndVisuals()
    }

    override fun setStyledVisuals(visuals: StyledVisualSpec) {
        visualsState = visuals
        syncActiveVisualsToDom()
    }

    override fun getStyledVisuals(): StyledVisualSpec = visualsState

    override fun applyComponentStyle(style: ComponentStyle) {
        super<WebContainerImpl>.applyComponentStyle(style)
        syncActiveVisualsToDom()
    }

    override fun applyComputedStyle(style: ComputedStyle) {
        super<WebContainerImpl>.applyComputedStyle(style)
        syncActiveVisualsToDom()
    }

    fun resolveCurrentVisuals(): StyledVisualSpec =
        WebStyledVisualUtil.resolveStyledVisuals(
            componentStyle = lastComponentStyle,
            computedStyle = lastComputedStyle,
            baseVisuals = visualsState,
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
            baseVisuals = visualsState,
            isFocused = isFocusedState()
        )
    }
}
