package com.nexustools.genericui.web

import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.CssFilter
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.style.css.CssShadow
import com.nexustools.genericui.style.css.StyledVisualSpec
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webBackdropFilterParitySuite: JestSuiteNode = jestSuite("WebBackdropFilterParityTest") {

    it("backdropBlurOrFilterCombinesLegacyBlurPxAndNonBlurFilterAcrossStyles") {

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
        expect(el.getStyle("backdrop-filter")).toEqual(expected)
        expect(el.getStyle("-webkit-backdrop-filter")).toEqual(expected)
        expect(el.getStyle("transform")?.contains("translateZ(0)") == true).toBe(true)

        val allTenOps = CssFilter(
            blur = CssLength.px(22f),
            brightness = 1.1f,
            contrast = 1.2f,
            grayscale = 0.25f,
            hueRotate = CssLength.deg(45f),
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
        expect(css.contains("blur(22px)")).toBe(true)
        expect(css.contains("brightness(1.1)")).toBe(true)
        expect(css.contains("contrast(1.2)")).toBe(true)
        expect(css.contains("grayscale(0.25)")).toBe(true)
        expect(css.contains("hue-rotate(45deg)")).toBe(true)
        expect(css.contains("invert(0.1)")).toBe(true)
        expect(css.contains("opacity(0.85)")).toBe(true)
        expect(css.contains("saturate(1.4)")).toBe(true)
        expect(css.contains("sepia(0.2)")).toBe(true)
        expect(css.contains("drop-shadow(")).toBe(true)
        expect(el.getStyle("-webkit-backdrop-filter")).toEqual(css)

        WebBackdropFilterUtil.applyToElement(el, StyledVisualSpec(backdropFilter = CssFilter.NONE))
        expect(el.getStyle("backdrop-filter")).toBeNull()
        expect(el.getStyle("-webkit-backdrop-filter")).toBeNull()
        expect(el.getStyle("transform")).toBeNull()

    }


    it("setAttributeAndComputedStatePropagationParityAcrossWebStyledWidgets") {

        val container = WebStyledContainerImpl()
        val component = WebStyledComponentImpl()
        val button = WebStyledButtonImpl()

        val impls: List<WebBaseNativeImpl> = listOf(container, component, button)
        for (impl in impls) {
            impl.setAttribute("backdrop-filter", "blur(22px) saturate(1.4)")
            expect(impl.nativeWidget.getStyle("backdrop-filter")).toEqual("blur(22px) saturate(1.4)")
            expect(impl.nativeWidget.getStyle("-webkit-backdrop-filter")).toEqual("blur(22px) saturate(1.4)")

            impl.setAttribute("backdrop-filter", null)
            impl.setAttribute("backdropFilter", "invert(1) opacity(0.5)")
            expect(impl.nativeWidget.getStyle("backdrop-filter")).toEqual("invert(1) opacity(0.5)")
            expect(impl.nativeWidget.getStyle("-webkit-backdrop-filter")).toEqual("invert(1) opacity(0.5)")

            impl.setAttribute("backdropFilter", null)
            impl.setAttribute("backdropBlurPx", "16")
            expect(impl.nativeWidget.getStyle("backdrop-filter")).toEqual("blur(16px)")
            expect(impl.nativeWidget.getStyle("-webkit-backdrop-filter")).toEqual("blur(16px)")

            impl.setAttribute("backdropBlurPx", null)
            expect(impl.nativeWidget.getStyle("backdrop-filter")).toBeNull()
            expect(impl.nativeWidget.getStyle("-webkit-backdrop-filter")).toBeNull()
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
            expect(impl.nativeWidget.getStyle("backdrop-filter")).toEqual("blur(6px)")
        }

        container.setHoveredState(true)
        component.setHoveredState(true)
        button.setHoveredState(true)
        for (impl in impls) {
            expect(impl.nativeWidget.getStyle("backdrop-filter")).toEqual("blur(14px) saturate(1.5)")
        }

        container.setHoveredState(false)
        component.setHoveredState(false)
        button.setHoveredState(false)
        container.setFocusedState(true)
        component.setFocusedState(true)
        button.setFocusedState(true)
        for (impl in impls) {
            expect(impl.nativeWidget.getStyle("backdrop-filter")).toEqual("blur(10px) brightness(1.2)")
        }

        container.setFocusedState(false)
        component.setFocusedState(false)
        button.setFocusedState(false)
        container.setActivePressedState(true)
        component.setActivePressedState(true)
        button.setActivePressedState(true)
        for (impl in impls) {
            expect(impl.nativeWidget.getStyle("backdrop-filter")).toEqual("blur(8px) contrast(1.3)")
        }

        container.setEnabled(false)
        component.setEnabled(false)
        button.setEnabled(false)
        for (impl in impls) {
            expect(impl.nativeWidget.getStyle("backdrop-filter")).toEqual("grayscale(1) opacity(0.4)")
        }

        // ComponentStyle on WebStyledContainerImpl also resolves cleanly
        val styleContainer = WebStyledContainerImpl()
        styleContainer.applyComponentStyle(ComponentStyle().apply {
            backdropFilter = CssFilter.parse("blur(18px) sepia(0.5)")
        })
        expect(styleContainer.nativeWidget.getStyle("backdrop-filter")).toEqual("blur(18px) sepia(0.5)")
        expect(styleContainer.nativeWidget.getStyle("-webkit-backdrop-filter")).toEqual("blur(18px) sepia(0.5)")

    }
}
