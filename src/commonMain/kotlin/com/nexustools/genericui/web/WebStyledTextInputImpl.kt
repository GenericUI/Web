package com.nexustools.genericui.web

import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.nativeimpl.form.StyledTextInputNativeImpl
import com.nexustools.genericui.style.bootstrap.ComponentBootstrap
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.StyledVisualSpec

/**
 * Web implementation of [StyledTextInputNativeImpl] extending [WebTextInputImpl] using the
 * dedicated `.styled-textfield` / `.styled-textarea` CSS classes (without interfering with plain
 * Bootstrap `.form-control` inputs) and supporting full [StyledVisualSpec] base, `:hover`,
 * `:focus`, `:active`, and `:disabled` visual state overrides cleanly.
 */
class WebStyledTextInputImpl(
    multiline: Boolean = false,
    classPrefix: String = if (multiline) "styled-textarea" else "styled-textfield"
) : WebTextInputImpl(multiline = multiline, classPrefix = classPrefix), StyledTextInputNativeImpl<WebDomElement> {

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
        nativeWidget.setAttribute("data-styled-textinput", "true")
        WebStyledVisualUtil.attachInteractiveStateListeners(this) {
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun setType(type: BootstrapType?) = Unit

    override fun setBackgroundType(type: BootstrapType?) = Unit

    override fun setTextColorType(type: BootstrapType?) = Unit

    override fun setBorderType(type: BootstrapType?) = Unit

    override fun applyComponentBootstrap(bootstrap: ComponentBootstrap) {
        super<WebTextInputImpl>.applyComponentBootstrap(bootstrap)
        if (getType() != null || getBackgroundType() != null || getTextColorType() != null || getBorderType() != null) {
            applySnapshot(
                currentSnapshot().copy(
                    type = null,
                    backgroundType = null,
                    textColorType = null,
                    borderType = null
                )
            )
        }
    }

    override fun setHoveredState(hovered: Boolean) {
        val coerced = if (!isEnabled()) false else hovered
        if (hoveredFlag != coerced) {
            hoveredFlag = coerced
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun isHoveredState(): Boolean = if (!isEnabled()) false else hoveredFlag

    override fun setFocusedState(focused: Boolean) {
        val coerced = if (!isEnabled() || !isFocusable()) false else focused
        val changed = focusedFlag != coerced
        focusedFlag = coerced
        super<WebTextInputImpl>.setFocusedState(coerced)
        if (changed) {
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun isFocusedState(): Boolean = if (!isEnabled() || !isFocusable()) false else focusedFlag

    override fun setActivePressedState(active: Boolean) {
        val coerced = if (!isEnabled()) false else active
        if (activePressedFlag != coerced) {
            activePressedFlag = coerced
            syncInteractiveAttributesAndVisuals()
        }
    }

    override fun isActivePressedState(): Boolean = if (!isEnabled()) false else activePressedFlag

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        if (!enabled) {
            hoveredFlag = false
            focusedFlag = false
            activePressedFlag = false
            super<WebTextInputImpl>.setFocusedState(false)
        }
        syncInteractiveAttributesAndVisuals()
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
        super<WebTextInputImpl>.applyComponentStyle(style)
        syncActiveVisualsToDom()
    }

    override fun applyComputedStyle(style: ComputedStyle) {
        super<WebTextInputImpl>.applyComputedStyle(style)
        syncActiveVisualsToDom()
    }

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
