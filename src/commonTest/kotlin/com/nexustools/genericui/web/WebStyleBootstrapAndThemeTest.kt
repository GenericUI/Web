package com.nexustools.genericui.web

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.bootstrap.AlignItems
import com.nexustools.genericui.enums.bootstrap.BootstrapHeight
import com.nexustools.genericui.enums.bootstrap.BootstrapSize
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.bootstrap.BootstrapWidth
import com.nexustools.genericui.enums.bootstrap.DisplayMode
import com.nexustools.genericui.enums.bootstrap.FlexDirection
import com.nexustools.genericui.enums.bootstrap.JustifyContent
import com.nexustools.genericui.enums.bootstrap.SpacingScale
import com.nexustools.genericui.enums.css.CssCursor
import com.nexustools.genericui.enums.css.CssDisplay
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.style.css.CssCustomCursor
import com.nexustools.genericui.style.css.CssEdgeLengths
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.style.css.CssProperty
import com.nexustools.genericui.style.css.CssStyleSheet
import com.nexustools.genericui.style.css.PrecompiledStyleSheet
import com.nexustools.genericui.style.theme.SystemThemeDetector
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class WebStyleBootstrapAndThemeTest {

    @Test
    fun testUserClassesStrictlyIsolatedFromBootstrapEnumClassesOnWebDomElement() {
        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        val window = Window("Test Window")
        val btn = Button("Submit")
        window.addChild(btn)
        window.show()

        val webImpl = btn.nativeImpl as WebButtonImpl
        val dom = webImpl.nativeWidget

        // Initially no user classes and no Bootstrap type
        assertTrue(btn.getClasses().isEmpty())
        assertTrue(webImpl.getClasses().isEmpty())
        assertEquals("", btn.getClass())

        // Configure Bootstrap properties via component.getBootstrap()
        val bs = btn.getBootstrap()
        bs.type = BootstrapType.DANGER
        bs.size = BootstrapSize.LG
        bs.width = BootstrapWidth.W_100
        bs.height = BootstrapHeight.H_50
        bs.marginTop = SpacingScale.S3
        bs.paddingX = SpacingScale.S4

        // Bootstrap enum classes are NEVER visible in getClasses() / hasClass() / getClass()
        assertTrue(btn.getClasses().isEmpty())
        assertFalse(btn.hasClass("btn"))
        assertFalse(btn.hasClass("btn-danger"))
        assertFalse(btn.hasClass("btn-lg"))
        assertFalse(btn.hasClass("w-100"))
        assertFalse(webImpl.hasClass("btn-danger"))
        assertEquals("", webImpl.getClass())

        // Yet on WebDomElement, the enum classes are present in enumClasses and effective DOM className
        assertTrue("btn" in dom.enumClasses)
        assertTrue("btn-danger" in dom.enumClasses)
        assertTrue("btn-lg" in dom.enumClasses)
        assertTrue("w-100" in dom.enumClasses)
        assertTrue("h-50" in dom.enumClasses)
        assertTrue("mt-3" in dom.enumClasses)
        assertTrue("px-4" in dom.enumClasses)
        val effectiveClass = dom.getEffectiveDomClassName()
        assertTrue(effectiveClass.contains("btn-danger"))
        assertTrue(effectiveClass.contains("w-100"))

        // Adding a custom user class makes ONLY the user class visible in getClasses() / hasClass()
        btn.addClass("my-custom-btn")
        assertEquals(setOf("my-custom-btn"), btn.getClasses())
        assertEquals(setOf("my-custom-btn"), webImpl.getClasses())
        assertTrue(btn.hasClass("my-custom-btn"))
        assertFalse(btn.hasClass("btn-danger"))
        assertTrue(dom.getEffectiveDomClassName().contains("my-custom-btn"))
        assertTrue(dom.getEffectiveDomClassName().contains("btn-danger"))

        // Null-clearing or setting BootstrapType.NONE removes semantic enum classes while preserving user classes
        bs.type = BootstrapType.NONE
        assertFalse("btn-danger" in dom.enumClasses)
        assertFalse("btn-" in dom.enumClasses)
        bs.type = null
        bs.size = null
        bs.width = null
        assertFalse("btn-danger" in dom.enumClasses)
        assertFalse("btn-lg" in dom.enumClasses)
        assertFalse("w-100" in dom.enumClasses)
        assertEquals(setOf("my-custom-btn"), btn.getClasses())
    }

    @Test
    fun testComponentStyleInlineCssImportantNullClearingAndCustomCursorInWebDom() {
        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        val window = Window("Style Window")
        val btn = Button("Styled")
        window.addChild(btn)
        window.show()

        val webImpl = btn.nativeImpl as WebButtonImpl
        val dom = webImpl.nativeWidget

        val style = btn.getStyle()
        style.backgroundColor = RgbaColor.fromHex("#112233")
        style.setImportant(CssProperty.BACKGROUND_COLOR, true)
        style.width = CssLength.percent(75f)
        style.cursor = CssCustomCursor(
            urlOrPath = "/assets/cursors/brush.png",
            hotspotX = 4,
            hotspotY = 12,
            fallback = CssCursor.CROSSHAIR
        )

        assertEquals("rgb(17, 34, 51)", dom.getStyle("background-color"))
        assertTrue(dom.isStyleImportant("background-color"))
        assertEquals("75%", dom.getStyle("width"))
        assertEquals("url('/assets/cursors/brush.png') 4 12, crosshair", dom.getStyle("cursor"))

        val outerHtml = dom.toOuterHtml()
        assertTrue(outerHtml.contains("background-color: rgb(17, 34, 51) !important"))
        assertTrue(outerHtml.contains("4 12, crosshair"))

        // Null-clearing a style property removes it from WebDomElement.style and clears !important
        style.backgroundColor = null
        assertNull(dom.getStyle("background-color"))
        assertFalse(dom.isStyleImportant("background-color"))
    }

    @Test
    fun testThemeModeAutoDefaultAndStyleSheetLinkInjection() {
        val factory = WebNativeFactory()
        val appImpl = factory.createApplication() as WebApplicationImpl
        WebStyleSheetManager.clear(appImpl.nativeApplication)

        // Default themeMode is ThemeMode.AUTO
        assertEquals(ThemeMode.AUTO, appImpl.getThemeMode())

        SystemThemeDetector.overrideDetectedTheme = ThemeMode.LIGHT
        appImpl.setThemeMode(ThemeMode.AUTO)
        assertEquals("light", appImpl.appliedBootstrapTheme)

        SystemThemeDetector.overrideDetectedTheme = ThemeMode.DARK
        appImpl.setThemeMode(ThemeMode.AUTO)
        assertEquals("dark", appImpl.appliedBootstrapTheme)
        SystemThemeDetector.overrideDetectedTheme = null

        appImpl.setThemeMode(ThemeMode.LIGHT)
        assertEquals("light", appImpl.appliedBootstrapTheme)

        // Adding a stylesheet with .scss path normalizes to .css and mounts <link rel="stylesheet" href="..."> in <head>
        val sheet = object : PrecompiledStyleSheet {
            override val name: String = "studio-theme"
            override val styleSheet: CssStyleSheet = CssStyleSheet.empty()
            override val rawCss: String = ""
            override val cssResourcePath: String = "/styles/studio-theme.scss"
        }
        appImpl.addStyleSheet(sheet)

        assertTrue(WebStyleSheetManager.getActiveStyleSheetHrefs().contains("styles/studio-theme.css"))
        assertTrue(appImpl.nativeApplication.children.none { it.tagName == "link" })
        val linkNode = WebStyleSheetManager.getHeadStyleSheetLink("styles/studio-theme.css")
        assertTrue(linkNode != null, "Expected <link rel=\"stylesheet\" href=\"styles/studio-theme.css\"> in <head>")
        assertEquals("stylesheet", linkNode.getAttribute("rel"))

        // Removing the stylesheet removes the <link> node from <head>
        appImpl.removeStyleSheet(sheet)
        assertFalse(WebStyleSheetManager.getActiveStyleSheetHrefs().contains("styles/studio-theme.css"))
        val removedLink = WebStyleSheetManager.getHeadStyleSheetLink("styles/studio-theme.css")
        assertNull(removedLink)
    }

    @Test
    fun testWebStyleSheetEngineDisabledAndApplyComputedStyleDoesNotStampInlineStyles() {
        val factory = WebNativeFactory()
        assertFalse(factory.isStyleSheetEngineEnabled)

        val btnImpl = factory.createButton() as WebButtonImpl
        val computed = ComputedStyle(
            backgroundColor = RgbaColor(255, 0, 0),
            minHeight = "100%"
        )
        btnImpl.applyComputedStyle(computed)

        assertNull(btnImpl.nativeWidget.getStyle("background-color"))
        assertNull(btnImpl.nativeWidget.getStyle("min-height"))
    }

    @Test
    fun testWebCssStyleTranslatorTranslatesTypedComponentStyleAndBootstrapProperties() {
        val style = com.nexustools.genericui.style.css.ComponentStyle().apply {
            setBackgroundColor(RgbaColor(13, 110, 253), important = true)
            setTextColor(RgbaColor(255, 255, 255))
            setWidth(CssLength.px(240f))
            setHeight(CssLength.percent(50f))
            setPadding(CssEdgeLengths.symmetric(CssLength.px(8f), CssLength.px(16f)))
            setBorderRadius(CssCornerRadii.px(10f))
            setDisplay(CssDisplay.FLEX)
            setFlexDirection(FlexDirection.ROW)
            setJustifyContent(JustifyContent.BETWEEN)
            setAlignItems(AlignItems.CENTER)
            setGap(CssLength.px(12f))
            setZIndex(42)
        }

        val decls = com.nexustools.genericui.web.style.WebCssStyleTranslator.toInlineCssDeclarations(style)
        assertEquals("rgb(13, 110, 253)" to true, decls["background-color"])
        assertEquals("rgb(255, 255, 255)" to false, decls["color"])
        assertEquals("240px" to false, decls["width"])
        assertEquals("50%" to false, decls["height"])
        assertEquals("8px 16px" to false, decls["padding"])
        assertEquals("10px" to false, decls["border-radius"])
        assertEquals("flex" to false, decls["display"])
        assertEquals("row" to false, decls["flex-direction"])
        assertEquals("space-between" to false, decls["justify-content"])
        assertEquals("center" to false, decls["align-items"])
        assertEquals("12px" to false, decls["gap"])
        assertEquals("42" to false, decls["z-index"])

        val inlineCss = com.nexustools.genericui.web.style.WebCssStyleTranslator.toInlineCssString(style)
        assertTrue(inlineCss.contains("background-color: rgb(13, 110, 253) !important"))
        assertTrue(inlineCss.contains("width: 240px"))

        val bootstrap = com.nexustools.genericui.style.bootstrap.ComponentBootstrap().apply {
            setType(BootstrapType.SUCCESS)
            setOutline(true)
            setSize(BootstrapSize.SM)
            setDisplay(DisplayMode.FLEX)
            setMargin(SpacingScale.TWO)
        }
        val bsClasses = com.nexustools.genericui.web.style.WebCssStyleTranslator.toBootstrapClassSet(bootstrap, "btn")
        assertTrue("btn" in bsClasses)
        assertTrue("btn-outline-success" in bsClasses)
        assertTrue("btn-sm" in bsClasses)
        assertTrue("d-flex" in bsClasses)
        assertTrue("m-2" in bsClasses)
    }

    @Test
    fun testRuntimeThemeConfigAndSetThemeColorInjectAndUpdateRuntimeThemeStyleElement() {
        WebStyleSheetManager.clear()
        val factory = WebNativeFactory()
        val appImpl = factory.createApplication() as WebApplicationImpl

        assertNull(WebStyleSheetManager.getRuntimeThemeStyleElement())

        appImpl.setThemeColor("#e83e8c")
        val afterThemeColorEl = WebStyleSheetManager.getRuntimeThemeStyleElement()
        assertNotNull(afterThemeColorEl)
        assertEquals(WebStyleSheetManager.RUNTIME_THEME_STYLE_ID, afterThemeColorEl.id)
        assertTrue(afterThemeColorEl.textContent.contains("--bs-primary: #e83e8c;"))
        assertTrue(afterThemeColorEl.textContent.contains(".btn-primary"))
        assertTrue(appImpl.nativeApplication.children.none { it.tagName == "style" })

        val customConfig = com.nexustools.genericui.style.theme.ThemeConfig(
            mode = ThemeMode.DARK,
            colors = com.nexustools.genericui.style.theme.ThemeColorSet(
                primary = RgbaColor(32, 201, 151),
                secondary = RgbaColor(108, 117, 125),
                danger = RgbaColor(220, 53, 69)
            )
        )
        appImpl.setThemeConfig(customConfig)
        assertEquals("dark", appImpl.appliedBootstrapTheme)
        val afterConfigEl = WebStyleSheetManager.getHeadStyleSheetLink(WebStyleSheetManager.RUNTIME_THEME_STYLE_ID)
        assertNotNull(afterConfigEl)
        val css = afterConfigEl.textContent
        assertTrue(css.contains("--bs-primary: #20c997;"))
        assertTrue(css.contains("--bs-secondary: #6c757d;"))
        assertTrue(css.contains("--bs-danger: #dc3545;"))
        assertTrue(css.contains(".btn-primary"))
        assertTrue(css.contains(".bg-primary"))
        assertTrue(css.contains(".text-primary"))
        assertTrue(css.contains(".border-primary"))
    }

    @Test
    fun testWebStyledComponentCompositeSliderAnimationAndCompiledModuleStyleMounting() {
        WebStyleSheetManager.clear()
        WebBrowserDomBridge.clearPreloadedResources()
        com.nexustools.genericui.style.css.StyleSheetRegistry.clear()
        com.nexustools.genericui.style.theme.ThemeStyleSheetRegistry.clear()
        val factory = WebNativeFactory()
        com.nexustools.genericui.core.GenericUI.activeFactory = factory

        // 1. Register a compiled module style.scss (with rawCss = "" and @keyframes) + mount gui/genericui-theme.css
        val compiledModuleCss = CssStyleSheet(
            keyframes = mapOf(
                "fadeSlideOut" to mapOf(
                    "0%" to mapOf("opacity" to "1", "transform" to "translateY(0px)"),
                    "100%" to mapOf("opacity" to "0", "transform" to "translateY(8px)")
                )
            ),
            isPrecompiled = true
        )
        val compiledSheet = object : PrecompiledStyleSheet {
            override val name: String = "module_test_style"
            override val styleSheet: CssStyleSheet = compiledModuleCss
            override val rawCss: String = ""
            override val cssResourcePath: String = "gui/ext/test/styles/style.css"
        }
        com.nexustools.genericui.style.css.StyleSheetRegistry.register(compiledSheet)

        val appImpl = factory.createApplication() as WebApplicationImpl
        appImpl.addStyleSheet(object : PrecompiledStyleSheet {
            override val name: String = "genericui-theme"
            override val styleSheet: CssStyleSheet = CssStyleSheet.empty()
            override val rawCss: String = ""
            override val cssResourcePath: String = "genericui-theme.css"
        })
        val activeHrefs = WebStyleSheetManager.getActiveStyleSheetHrefs()
        assertTrue(activeHrefs.contains("gui/genericui-theme.css"))
        val decodedMountedCss = activeHrefs
            .filter { com.nexustools.genericui.res.DataUrlCodec.isDataUrl(it) }
            .mapNotNull { com.nexustools.genericui.res.DataUrlCodec.decodeUtf8Text(it) }
        assertTrue(
            decodedMountedCss.any {
                it.contains("@keyframes fadeSlideOut") && it.contains("translateY(8px)")
            },
            "Expected compiled module style.scss @keyframes to mount in <head>"
        )

        // 2. Verify StyledComponent & StyledSlider (Composite backed by WebStyledContainerImpl)
        val styledComp = com.nexustools.genericui.component.surface.styled.StyledComponent("custom-swatch")
        styledComp.getStyle().apply {
            setOpacity(0.75f)
            setCursor(com.nexustools.genericui.enums.css.CssCursor.NONE)
            setPointerEvents(com.nexustools.genericui.enums.css.CssPointerEvents.NONE)
            setAnimation("fadeSlideOut 250ms ease-out forwards")
            setBackdropFilter(com.nexustools.genericui.style.css.CssFilter.blur(CssLength.px(6f)))
        }
        val slider = com.nexustools.genericui.component.form.styled.StyledSlider(value = 0.5, min = 0.0, max = 1.0)
        val window = com.nexustools.genericui.component.shell.Window("Composite Web Test")
        window.addChild(styledComp)
        window.addChild(slider)
        window.show(factory)

        val compImpl = styledComp.nativeImpl as? WebStyledComponentImpl
        assertNotNull(compImpl)
        assertEquals("genericui:styled-component", compImpl.nativeWidget.tagName)
        assertEquals("0.75", compImpl.nativeWidget.getStyle("opacity"))
        assertEquals("none", compImpl.nativeWidget.getStyle("cursor"))
        assertEquals("none", compImpl.nativeWidget.getStyle("pointer-events"))
        assertEquals("fadeSlideOut 250ms ease-out forwards", compImpl.nativeWidget.getStyle("animation"))
        assertEquals("blur(6px)", compImpl.nativeWidget.getStyle("backdrop-filter"))
        assertTrue(compImpl.nativeWidget.hasPointerEventsDisabled())

        // Verify pointer-events: none blocks clicks cleanly in headless WebDomElement
        var clickedCount = 0
        styledComp.onClick = { clickedCount++ }
        compImpl.nativeWidget.dispatchEvent("click")
        assertEquals(0, clickedCount)

        // Verify StyledComponent hover visuals override and restore cleanly
        compImpl.setStyledVisuals(
            com.nexustools.genericui.style.css.StyledVisualSpec(
                backgroundColor = RgbaColor(10, 20, 30),
                borderRadiusPx = 4f
            )
        )
        compImpl.setHoverVisuals(
            com.nexustools.genericui.style.css.StyledVisualSpec(
                backgroundColor = RgbaColor(40, 50, 60),
                boxShadowColor = RgbaColor(0, 0, 0, 128),
                boxShadowBlurPx = 8f
            )
        )
        compImpl.setHoveredState(true)
        assertEquals("rgb(40, 50, 60)", compImpl.nativeWidget.getStyle("background-color"))
        assertNotNull(compImpl.nativeWidget.getStyle("box-shadow"))
        compImpl.setHoveredState(false)
        assertEquals("rgb(10, 20, 30)", compImpl.nativeWidget.getStyle("background-color"))
        assertNull(compImpl.nativeWidget.getStyle("box-shadow"))

        // Verify StyledSlider realizes as <genericui:styled-slider> backed by WebStyledContainerImpl with 3 sealed DOM children
        val sliderImpl = slider.nativeImpl as? WebStyledContainerImpl
        assertNotNull(sliderImpl)
        assertEquals("genericui:styled-slider", sliderImpl.nativeWidget.tagName)
        assertEquals(3, sliderImpl.nativeWidget.children.size)
        assertEquals("button", sliderImpl.nativeWidget.children[0].tagName)
        assertEquals("genericui:styled-component", sliderImpl.nativeWidget.children[1].tagName)
        assertEquals("button", sliderImpl.nativeWidget.children[2].tagName)

        // 3. Verify WebCssStyleTranslator translates animation & pointer-events & cursor
        val animDecls = com.nexustools.genericui.web.style.WebCssStyleTranslator.toInlineCssDeclarations(
            com.nexustools.genericui.style.css.ComponentStyle().apply {
                setAnimationName("pulseGlow")
                setAnimationDuration("1s")
                setAnimationIterationCount("infinite")
                setCursor(com.nexustools.genericui.enums.css.CssCursor.NONE)
            }
        )
        assertEquals("pulseGlow" to false, animDecls["animation-name"])
        assertEquals("1s" to false, animDecls["animation-duration"])
        assertEquals("infinite" to false, animDecls["animation-iteration-count"])
        assertEquals("none" to false, animDecls["cursor"])

        // Cleanup
        assertTrue(appImpl.nativeApplication.children.none { it.tagName in setOf("link", "style", "script") })
        com.nexustools.genericui.core.GenericUI.activeFactory = null
        com.nexustools.genericui.style.css.StyleSheetRegistry.clear()
        WebStyleSheetManager.clear()
        WebBrowserDomBridge.clearPreloadedResources()
    }
}
