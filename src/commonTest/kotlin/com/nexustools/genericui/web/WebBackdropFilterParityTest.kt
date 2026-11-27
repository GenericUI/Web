package com.nexustools.genericui.web

import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.CssFilter
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.style.css.CssShadow
import com.nexustools.genericui.style.css.StyledVisualSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebBackdropFilterParityTest {

    @Test
    fun backdropBlurOrFilterCombinesLegacyBlurPxAndNonBlurFilterAcrossStyles() {
        val el = WebDomElement("div")
        val combined = StyledVisualSpec(
            backdropBlurPx = 14f,
            backdropFilter = CssFilter(
                brightness = 1.2f,
                contrast = 1.1f,
                saturate = 1.4f
            )
        )
        WebBackdropFilterUtil.applyToElement(el, combined)

        val expected = "blur(14px) brightness(1.2) contrast(1.1) saturate(1.4)"
        assertEquals(expected, el.getStyle("backdrop-filter"))
        assertEquals(expected, el.getStyle("-webkit-backdrop-filter"))
        assertTrue(el.getStyle("transform")?.contains("translateZ(0)") == true)

        val allTenOps = CssFilter(
            blur = CssLength.px(22f),
            brightness = 1.1f,
            contrast = 1.2f,
            grayscale = 0.25f,
            hueRotateDeg = 45f,
            invert = 0.1f,
            opacity = 0.85f,
            saturate = 1.4f,
            sepia = 0.2f,
            dropShadow = CssShadow(
                offsetX = CssLength.px(4f),
                offsetY = CssLength.px(6f),
                blurRadius = CssLength.px(8f),
                color = RgbaColor(0, 0, 0, 180)
            )
        )
        WebBackdropFilterUtil.applyToElement(el, StyledVisualSpec(backdropFilter = allTenOps))
        val css = el.getStyle("backdrop-filter")!!
        assertTrue(css.contains("blur(22px)"))
        assertTrue(css.contains("brightness(1.1)"))
        assertTrue(css.contains("contrast(1.2)"))
        assertTrue(css.contains("grayscale(0.25)"))
        assertTrue(css.contains("hue-rotate(45deg)"))
        assertTrue(css.contains("invert(0.1)"))
        assertTrue(css.contains("opacity(0.85)"))
        assertTrue(css.contains("saturate(1.4)"))
        assertTrue(css.contains("sepia(0.2)"))
        assertTrue(css.contains("drop-shadow("))
        assertEquals(css, el.getStyle("-webkit-backdrop-filter"))

        WebBackdropFilterUtil.applyToElement(el, StyledVisualSpec(backdropFilter = CssFilter.NONE))
        assertNull(el.getStyle("backdrop-filter"))
        assertNull(el.getStyle("-webkit-backdrop-filter"))
        assertNull(el.getStyle("transform"))
    }

    @Test
    fun setAttributeAndComputedStatePropagationParityAcrossWebStyledWidgets() {
        val container = WebStyledContainerImpl()
        val component = WebStyledComponentImpl()
        val button = WebStyledButtonImpl()

        val impls: List<WebBaseNativeImpl> = listOf(container, component, button)
        for (impl in impls) {
            impl.setAttribute("backdrop-filter", "blur(22px) saturate(1.4)")
            assertEquals("blur(22px) saturate(1.4)", impl.nativeWidget.getStyle("backdrop-filter"))
            assertEquals("blur(22px) saturate(1.4)", impl.nativeWidget.getStyle("-webkit-backdrop-filter"))

            impl.setAttribute("backdrop-filter", null)
            impl.setAttribute("backdropFilter", "invert(1) opacity(0.5)")
            assertEquals("invert(1) opacity(0.5)", impl.nativeWidget.getStyle("backdrop-filter"))
            assertEquals("invert(1) opacity(0.5)", impl.nativeWidget.getStyle("-webkit-backdrop-filter"))

            impl.setAttribute("backdropFilter", null)
            impl.setAttribute("backdropBlurPx", "16")
            assertEquals("blur(16px)", impl.nativeWidget.getStyle("backdrop-filter"))
            assertEquals("blur(16px)", impl.nativeWidget.getStyle("-webkit-backdrop-filter"))

            impl.setAttribute("backdropBlurPx", null)
            assertNull(impl.nativeWidget.getStyle("backdrop-filter"))
            assertNull(impl.nativeWidget.getStyle("-webkit-backdrop-filter"))
        }

        val stateStyle = ComputedStyle(
            backdropFilter = CssFilter.parse("blur(6px)"),
            hoverStyle = ComputedStyle(backdropFilter = CssFilter.parse("blur(14px) saturate(1.5)")),
            focusStyle = ComputedStyle(backdropFilter = CssFilter.parse("blur(10px) brightness(1.2)")),
            activeStyle = ComputedStyle(backdropFilter = CssFilter.parse("blur(8px) contrast(1.3)")),
            disabledStyle = ComputedStyle(backdropFilter = CssFilter.parse("grayscale(1) opacity(0.4)"))
        )

        container.applyComputedStyle(stateStyle)
        component.applyComputedStyle(stateStyle)
        button.applyComputedStyle(stateStyle)

        for (impl in impls) {
            assertEquals("blur(6px)", impl.nativeWidget.getStyle("backdrop-filter"))
        }

        container.setHoveredState(true)
        component.setHoveredState(true)
        button.setHoveredState(true)
        for (impl in impls) {
            assertEquals("blur(14px) saturate(1.5)", impl.nativeWidget.getStyle("backdrop-filter"))
        }

        container.setHoveredState(false)
        component.setHoveredState(false)
        button.setHoveredState(false)
        container.setFocusedState(true)
        component.setFocusedState(true)
        button.setFocusedState(true)
        for (impl in impls) {
            assertEquals("blur(10px) brightness(1.2)", impl.nativeWidget.getStyle("backdrop-filter"))
        }

        container.setFocusedState(false)
        component.setFocusedState(false)
        button.setFocusedState(false)
        container.setActivePressedState(true)
        component.setActivePressedState(true)
        button.setActivePressedState(true)
        for (impl in impls) {
            assertEquals("blur(8px) contrast(1.3)", impl.nativeWidget.getStyle("backdrop-filter"))
        }

        container.setEnabled(false)
        component.setEnabled(false)
        button.setEnabled(false)
        for (impl in impls) {
            assertEquals("grayscale(1) opacity(0.4)", impl.nativeWidget.getStyle("backdrop-filter"))
        }

        // ComponentStyle on WebStyledContainerImpl also resolves cleanly
        val styleContainer = WebStyledContainerImpl()
        styleContainer.applyComponentStyle(ComponentStyle().apply {
            setBackdropFilter(CssFilter.parse("blur(18px) sepia(0.5)"))
        })
        assertEquals("blur(18px) sepia(0.5)", styleContainer.nativeWidget.getStyle("backdrop-filter"))
        assertEquals("blur(18px) sepia(0.5)", styleContainer.nativeWidget.getStyle("-webkit-backdrop-filter"))
    }
}
