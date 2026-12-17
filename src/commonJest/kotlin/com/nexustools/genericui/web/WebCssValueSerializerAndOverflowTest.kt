package com.nexustools.genericui.web

import com.nexustools.genericui.component.layout.Container
import com.nexustools.genericui.component.layout.ScrollView
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.bootstrap.FlexWrap
import com.nexustools.genericui.enums.bootstrap.OverflowBehavior
import com.nexustools.genericui.enums.css.CalcFunctionKind
import com.nexustools.genericui.enums.css.CalcOperator
import com.nexustools.genericui.enums.css.CssBorderCollapse
import com.nexustools.genericui.enums.css.CssBorderStyle
import com.nexustools.genericui.enums.css.CssDisplay
import com.nexustools.genericui.enums.css.CssGenericFontFamily
import com.nexustools.genericui.enums.css.CssGridAutoFlow
import com.nexustools.genericui.enums.css.CssJustifyItems
import com.nexustools.genericui.enums.css.CssJustifySelf
import com.nexustools.genericui.enums.css.CssListStyleType
import com.nexustools.genericui.enums.css.CssUnit
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CalcExpression
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.CssAnimationSpec
import com.nexustools.genericui.style.css.CssBackgroundImage
import com.nexustools.genericui.style.css.CssContentValue
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.style.css.CssCustomPropertyValue
import com.nexustools.genericui.style.css.CssEdgeLengths
import com.nexustools.genericui.style.css.CssFilter
import com.nexustools.genericui.style.css.CssFontFamily
import com.nexustools.genericui.style.css.CssGridLine
import com.nexustools.genericui.style.css.CssGridPlacement
import com.nexustools.genericui.style.css.CssGridRepeatCount
import com.nexustools.genericui.style.css.CssGridTemplateAreas
import com.nexustools.genericui.style.css.CssGridTrackList
import com.nexustools.genericui.style.css.CssGridTrackSize
import com.nexustools.genericui.style.css.CssIterationCount
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.style.css.CssProperty
import com.nexustools.genericui.style.css.CssShadow
import com.nexustools.genericui.style.css.CssShadowList
import com.nexustools.genericui.style.css.CssTransform
import com.nexustools.genericui.style.css.CssTransformOp
import com.nexustools.genericui.style.css.CssTransitionProperty
import com.nexustools.genericui.style.transition.CssTimingFunction
import com.nexustools.genericui.style.transition.CssTransitionSpec
import com.nexustools.genericui.web.style.WebCssStyleTranslator
import com.nexustools.genericui.web.style.WebCssValueSerializer
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webCssValueSerializerAndOverflowSuite: JestSuiteNode = jestSuite("WebCssValueSerializerAndOverflowTest") {

    it("serializesAllCssUnitsAndCalcAstExpressionsLosslessly") {
        expect(WebCssValueSerializer.serializeLength(CssLength.dp(16f))).toEqual("16px")
        expect(WebCssValueSerializer.serializeLength(CssLength.px(12.5f))).toEqual("12.5px")
        expect(WebCssValueSerializer.serializeLength(CssLength.sp(14f))).toEqual(
            "calc(0.875rem * var(--genericui-font-scale, 1))"
        )
        expect(WebCssValueSerializer.serializeLength(CssLength.sp(16f))).toEqual(
            "calc(1rem * var(--genericui-font-scale, 1))"
        )
        expect(WebCssValueSerializer.serializeLength(CssLength.percent(50f))).toEqual("50%")
        expect(WebCssValueSerializer.serializeLength(CssLength.AUTO)).toEqual("auto")
        expect(WebCssValueSerializer.serializeLength(CssLength.NONE)).toEqual("none")
        expect(WebCssValueSerializer.serializeLength(CssLength(2f, CssUnit.FR))).toEqual("2fr")
        expect(WebCssValueSerializer.serializeLength(CssLength(100f, CssUnit.DVH))).toEqual("100dvh")
        expect(WebCssValueSerializer.serializeLength(CssLength(45f, CssUnit.DEG))).toEqual("45deg")
        expect(WebCssValueSerializer.serializeLength(CssLength(0.25f, CssUnit.TURN))).toEqual("0.25turn")
        expect(WebCssValueSerializer.serializeLength(CssLength(250f, CssUnit.MS))).toEqual("250ms")
        expect(WebCssValueSerializer.serializeLength(CssLength(1.5f, CssUnit.S))).toEqual("1.5s")
        expect(WebCssValueSerializer.serializeLength(CssLength(1f, CssUnit.FIT_CONTENT))).toEqual("fit-content")

        val calcLen = CssLength.calc(
            CalcExpression.BinaryOp(
                op = CalcOperator.SUBTRACT,
                left = CalcExpression.Literal(CssLength.percent(100f)),
                right = CalcExpression.Literal(CssLength.dp(32f))
            )
        )
        expect(WebCssValueSerializer.serializeLength(calcLen)).toEqual("calc(100% - 32px)")

        val clampLen = CssLength.clamp(
            minVal = CssLength.dp(12f),
            preferredVal = CssLength.sp(16f),
            maxVal = CssLength.vw(5f)
        )
        expect(WebCssValueSerializer.serializeLength(clampLen)).toEqual(
            "clamp(12px, calc(1rem * var(--genericui-font-scale, 1)), 5vw)"
        )

        val minLen = CssLength.calc(
            CalcExpression.Func(
                CalcFunctionKind.MIN,
                listOf(
                    CalcExpression.Literal(CssLength.percent(50f)),
                    CalcExpression.BinaryOp(
                        op = CalcOperator.ADD,
                        left = CalcExpression.Literal(CssLength.dp(200f)),
                        right = CalcExpression.Literal(CssLength.rem(2f))
                    )
                )
            )
        )
        expect(WebCssValueSerializer.serializeLength(minLen)).toEqual("min(50%, 200px + 2rem)")
    }

    it("serializesOrderedTransformGridAnimationTransitionAndNewProperties") {
        val style = ComponentStyle().apply {
            display = CssDisplay.GRID
            flexWrap = FlexWrap.WRAP
            gridTemplateColumns = CssGridTrackList.of(
                CssGridTrackSize.Fixed(CssLength.dp(240f)),
                CssGridTrackSize.Repeat(
                    CssGridRepeatCount.AutoFit,
                    listOf(
                        CssGridTrackSize.MinMax(
                            min = CssLength.dp(180f),
                            max = CssLength.fr(1f)
                        )
                    )
                )
            )
            gridTemplateRows = CssGridTrackList.of(
                CssGridTrackSize.FitContent(CssLength.dp(320f)),
                CssGridTrackSize.Fixed(CssLength.fr(1f))
            )
            gridTemplateAreas = CssGridTemplateAreas(
                listOf(
                    listOf("header", "header"),
                    listOf("sidebar", "content")
                )
            )
            gridColumn = CssGridPlacement(start = CssGridLine.Named("sidebar"), end = CssGridLine.Span(2))
            gridRow = CssGridPlacement(start = CssGridLine.Index(2), end = CssGridLine.Auto)
            gridAutoFlow = CssGridAutoFlow.ROW_DENSE
            justifyItems = CssJustifyItems.STRETCH
            justifySelf = CssJustifySelf.CENTER
            order = -1
            outlineWidth = CssLength.dp(2f)
            outlineStyle = CssBorderStyle.DASHED
            outlineColor = RgbaColor(59, 130, 246, 255)
            outlineOffset = CssLength.dp(4f)
            listStyleType = CssListStyleType.DECIMAL
            borderCollapse = CssBorderCollapse.COLLAPSE
            borderSpacing = CssLength.dp(6f)
            content = CssContentValue.Text("->")
            overflowX = OverflowBehavior.CLIP
            overflowY = OverflowBehavior.AUTO
            transform = CssTransform(
                operations = listOf(
                    CssTransformOp.Rotate(CssLength.deg(15f)),
                    CssTransformOp.Translate(CssLength.dp(12f), CssLength.percent(-50f)),
                    CssTransformOp.Scale(1.25f, 0.75f)
                )
            )
            filter = CssFilter(hueRotate = CssLength.deg(90f), blur = CssLength.dp(4f))
            transitions = listOf(
                CssTransitionSpec(
                    property = CssTransitionProperty.Property(CssProperty.TRANSFORM),
                    duration = CssLength.ms(220f),
                    timingFunction = CssTimingFunction.EASE_OUT,
                    delay = CssLength.ms(40f)
                )
            )
            animations = listOf(
                CssAnimationSpec(
                    name = "slideReveal",
                    duration = CssLength.ms(300f),
                    timingFunction = CssTimingFunction.EASE_IN_OUT,
                    iterationCount = CssIterationCount.Infinite
                )
            )
            padding = CssEdgeLengths.symmetric(CssLength.dp(8f), CssLength.dp(16f))
            borderRadius = CssCornerRadii.px(12f)
            boxShadow = CssShadowList(
                listOf(
                    CssShadow(
                        offsetX = CssLength.dp(0f),
                        offsetY = CssLength.dp(4f),
                        blurRadius = CssLength.dp(12f),
                        color = RgbaColor(0, 0, 0, 128)
                    )
                )
            )
            fontFamily = CssFontFamily.named("Inter", CssGenericFontFamily.SANS_SERIF)
            backgroundImage = CssBackgroundImage(urlOrPath = "/images/bg.webp")
            setCustomProperty("--accent-size", CssCustomPropertyValue.Number(CssLength.dp(10f)))
        }

        val decls = WebCssStyleTranslator.toInlineCssDeclarations(style)
        expect(decls["display"]).toEqual("grid" to false)
        expect(decls["flex-wrap"]).toEqual("wrap" to false)
        expect(decls["grid-template-columns"]).toEqual("240px repeat(auto-fit, minmax(180px, 1fr))" to false)
        expect(decls["grid-template-rows"]).toEqual("fit-content(320px) 1fr" to false)
        expect(decls["grid-template-areas"]).toEqual("\"header header\" \"sidebar content\"" to false)
        expect(decls["grid-column"]).toEqual("sidebar / span 2" to false)
        expect(decls["grid-row"]).toEqual("2 / auto" to false)
        expect(decls["grid-auto-flow"]).toEqual("row dense" to false)
        expect(decls["justify-items"]).toEqual("stretch" to false)
        expect(decls["justify-self"]).toEqual("center" to false)
        expect(decls["order"]).toEqual("-1" to false)
        expect(decls["outline-width"]).toEqual("2px" to false)
        expect(decls["outline-style"]).toEqual("dashed" to false)
        expect(decls["outline-color"]).toEqual("rgb(59, 130, 246)" to false)
        expect(decls["outline-offset"]).toEqual("4px" to false)
        expect(decls["list-style-type"]).toEqual("decimal" to false)
        expect(decls["border-collapse"]).toEqual("collapse" to false)
        expect(decls["border-spacing"]).toEqual("6px" to false)
        expect(decls["content"]).toEqual("\"->\"" to false)
        expect(decls["overflow-x"]).toEqual("clip" to false)
        expect(decls["overflow-y"]).toEqual("auto" to false)
        expect(decls["transform"]).toEqual("rotate(15deg) translate(12px, -50%) scale(1.25, 0.75)" to false)
        expect(decls["filter"]).toEqual("blur(4px) hue-rotate(90deg)" to false)
        expect(decls["transition"]).toEqual("transform 220ms ease-out 40ms" to false)
        expect(decls["animation"]).toEqual("slideReveal 300ms ease-in-out infinite" to false)
        expect(decls["padding"]).toEqual("8px 16px" to false)
        expect(decls["border-radius"]).toEqual("12px" to false)
        expect(decls["font-family"]).toEqual("Inter, sans-serif" to false)
        expect(decls["background-image"]).toEqual("url(\"/images/bg.webp\")" to false)
        expect(decls["--accent-size"]).toEqual("10px" to false)
        expect(WebCssValueSerializer.serializeTransform(CssTransform.IDENTITY)).toEqual("none")
    }

    it("wiresContainerOverflowClipScrollPositionAndDefaultCssRules") {
        val prevFactory = GenericUI.activeFactory
        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        factory.createApplication()
        val window = Window("Container Overflow & Scroll Test")
        try {
            val container = Container().apply {
                style.display = CssDisplay.BLOCK
                style.width = CssLength.dp(200f)
                style.height = CssLength.dp(100f)
            }
            val verticalContent = Container().apply {
                style.display = CssDisplay.BLOCK
                style.flexShrink = 0f
                style.width = CssLength.dp(50f)
                style.height = CssLength.dp(600f)
            }
            container.addChild(verticalContent)
            val scrollView = ScrollView().apply {
                style.display = CssDisplay.BLOCK
                style.width = CssLength.dp(200f)
                style.height = CssLength.dp(100f)
            }
            val scrollContent = Container().apply {
                style.display = CssDisplay.BLOCK
                style.flexShrink = 0f
                style.width = CssLength.dp(600f)
                style.height = CssLength.dp(1500f)
            }
            scrollView.addChild(scrollContent)
            window.addChild(container)
            window.addChild(scrollView)
            window.show(factory)

            val impl = container.nativeImpl as WebBaseContainerNativeImpl

            // Universal default container overflow is HIDDEN
            expect(impl.nativeWidget.getStyle("overflow-x")).toEqual("hidden")
            expect(impl.nativeWidget.getStyle("overflow-y")).toEqual("hidden")

            // CLIP blocks scroll writes; AUTO allows scroll writes
            impl.syncOverflowPolicy(OverflowBehavior.CLIP, OverflowBehavior.AUTO)
            expect(impl.nativeWidget.getStyle("overflow-x")).toEqual("clip")
            expect(impl.nativeWidget.getStyle("overflow-y")).toEqual("auto")

            var lastScrollEvent: Pair<Int, Int>? = null
            impl.setOnScroll { x, y -> lastScrollEvent = x to y }
            impl.setScrollPosition(120, 240, smooth = false)
            expect(impl.getScrollX()).toEqual(0)
            expect(impl.getScrollY()).toEqual(240)

            impl.nativeWidget.dispatchEvent("scroll")
            expect(lastScrollEvent).toEqual(0 to 240)

            val scrollImpl = scrollView.nativeImpl as WebScrollViewImpl
            scrollImpl.nativeWidget.scrollHeight = 1500
            scrollImpl.syncOverflowPolicy(OverflowBehavior.AUTO, OverflowBehavior.SCROLL)
            scrollImpl.scrollTo(40, 320)
            expect(scrollImpl.getScrollX()).toEqual(40)
            expect(scrollImpl.getScrollY()).toEqual(320)
            scrollImpl.scrollToBottom()
            val expectedBottomY = if (WebBrowserDomBridge.isBrowserEnvironment) {
                (scrollImpl.getScrollHeight() - 100).coerceAtLeast(0)
            } else {
                1500
            }
            expect(scrollImpl.getScrollY()).toEqual(expectedBottomY)

            expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains("genericui\\:container,")).toBe(true)
            expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains("genericui\\:popover,")).toBe(true)
        } finally {
            window.dispose()
            GenericUI.activeFactory = prevFactory
        }
    }
}
