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
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webStyleBootstrapAndThemeSuite: JestSuiteNode = jestSuite("WebStyleBootstrapAndThemeTest") {

    it("testUserClassesStrictlyIsolatedFromBootstrapEnumClassesOnWebDomElement") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        val window = Window("Test Window")
        val btn = Button("Submit")
        window.addChild(btn)
        window.show()

        val webImpl = btn.nativeImpl as WebButtonImpl
        val dom = webImpl.nativeWidget

        // Initially no user classes and no Bootstrap type
        expect(btn.getClasses().isEmpty()).toBe(true)
        expect(webImpl.getClasses().isEmpty()).toBe(true)
        expect(btn.getClass()).toEqual("")

        // Configure Bootstrap properties via component.bootstrap
        val bs = btn.bootstrap
        bs.type = BootstrapType.DANGER
        bs.size = BootstrapSize.LG
        bs.width = BootstrapWidth.W_100
        bs.height = BootstrapHeight.H_50
        bs.marginTop = SpacingScale.S3
        bs.paddingX = SpacingScale.S4

        // Bootstrap enum classes are NEVER visible in getClasses() / hasClass() / getClass()
        expect(btn.getClasses().isEmpty()).toBe(true)
        expect(btn.hasClass("btn")).toBe(false)
        expect(btn.hasClass("btn-danger")).toBe(false)
        expect(btn.hasClass("btn-lg")).toBe(false)
        expect(btn.hasClass("w-100")).toBe(false)
        expect(webImpl.hasClass("btn-danger")).toBe(false)
        expect(webImpl.getClass()).toEqual("")

        // Yet on WebDomElement, the enum classes are present in enumClasses and effective DOM className
        expect("btn" in dom.enumClasses).toBe(true)
        expect("btn-danger" in dom.enumClasses).toBe(true)
        expect("btn-lg" in dom.enumClasses).toBe(true)
        expect("w-100" in dom.enumClasses).toBe(true)
        expect("h-50" in dom.enumClasses).toBe(true)
        expect("mt-3" in dom.enumClasses).toBe(true)
        expect("px-4" in dom.enumClasses).toBe(true)
        val effectiveClass = dom.getEffectiveDomClassName()
        expect(effectiveClass.contains("btn-danger")).toBe(true)
        expect(effectiveClass.contains("w-100")).toBe(true)

        // Adding a custom user class makes ONLY the user class visible in getClasses() / hasClass()
        btn.addClass("my-custom-btn")
        expect(btn.getClasses()).toEqual(setOf("my-custom-btn"))
        expect(webImpl.getClasses()).toEqual(setOf("my-custom-btn"))
        expect(btn.hasClass("my-custom-btn")).toBe(true)
        expect(btn.hasClass("btn-danger")).toBe(false)
        expect(dom.getEffectiveDomClassName().contains("my-custom-btn")).toBe(true)
        expect(dom.getEffectiveDomClassName().contains("btn-danger")).toBe(true)

        // Null-clearing or setting BootstrapType.NONE removes semantic enum classes while preserving user classes
        bs.type = BootstrapType.NONE
        expect("btn-danger" in dom.enumClasses).toBe(false)
        expect("btn-" in dom.enumClasses).toBe(false)
        bs.type = null
        bs.size = null
        bs.width = null
        expect("btn-danger" in dom.enumClasses).toBe(false)
        expect("btn-lg" in dom.enumClasses).toBe(false)
        expect("w-100" in dom.enumClasses).toBe(false)
        expect(btn.getClasses()).toEqual(setOf("my-custom-btn"))

    }


    it("testComponentStyleInlineCssImportantNullClearingAndCustomCursorInWebDom") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        val window = Window("Style Window")
        val btn = Button("Styled")
        window.addChild(btn)
        window.show()

        val webImpl = btn.nativeImpl as WebButtonImpl
        val dom = webImpl.nativeWidget

        val style = btn.style
        style.backgroundColor = RgbaColor.fromHex("#112233")
        style.markImportant(CssProperty.BACKGROUND_COLOR, true)
        style.width = CssLength.percent(75f)
        style.cursor = CssCustomCursor(
            urlOrPath = "/assets/cursors/brush.png",
            hotspotX = 4,
            hotspotY = 12,
            fallback = CssCursor.CROSSHAIR
        )

        expect(dom.getStyle("background-color")).toEqual("rgb(17, 34, 51)")
        expect(dom.isStyleImportant("background-color")).toBe(true)
        expect(dom.getStyle("width")).toEqual("75%")
        expect(dom.getStyle("cursor")).toEqual("url('/assets/cursors/brush.png') 4 12, crosshair")

        val outerHtml = dom.toOuterHtml()
        expect(outerHtml.contains("background-color: rgb(17, 34, 51) !important")).toBe(true)
        expect(outerHtml.contains("4 12, crosshair")).toBe(true)

        // Null-clearing a style property removes it from WebDomElement.style and clears !important
        style.backgroundColor = null
        expect(dom.getStyle("background-color")).toBeNull()
        expect(dom.isStyleImportant("background-color")).toBe(false)

    }


    it("testThemeModeAutoDefaultAndStyleSheetLinkInjection") {

        val factory = WebNativeFactory()
        val appImpl = factory.createApplication() as WebApplicationImpl
        WebStyleSheetManager.clear(appImpl.nativeApplication)

        // Default themeMode is ThemeMode.AUTO
        expect(appImpl.getThemeMode()).toEqual(ThemeMode.AUTO)

        SystemThemeDetector.overrideDetectedTheme = ThemeMode.LIGHT
        appImpl.setThemeMode(ThemeMode.AUTO)
        expect(appImpl.appliedBootstrapTheme).toEqual("light")

        SystemThemeDetector.overrideDetectedTheme = ThemeMode.DARK
        appImpl.setThemeMode(ThemeMode.AUTO)
        expect(appImpl.appliedBootstrapTheme).toEqual("dark")
        SystemThemeDetector.overrideDetectedTheme = null

        appImpl.setThemeMode(ThemeMode.LIGHT)
        expect(appImpl.appliedBootstrapTheme).toEqual("light")

        // Adding a stylesheet with .scss path normalizes to .css and mounts <link rel="stylesheet" href="..."> in <head>
        val sheet = object : PrecompiledStyleSheet {
            override val name: String = "studio-theme"
            override val styleSheet: CssStyleSheet = CssStyleSheet.empty()
            override val rawCss: String = ""
            override val cssResourcePath: String = "/styles/studio-theme.scss"
        }
        appImpl.addStyleSheet(sheet)

        expect(WebStyleSheetManager.getActiveStyleSheetHrefs().contains("styles/studio-theme.css")).toBe(true)
        expect(appImpl.nativeApplication.children.none { it.tagName == "link" }).toBe(true)
        val linkNode = WebStyleSheetManager.getHeadStyleSheetLink("styles/studio-theme.css")
        expect(linkNode).toBeNotNull(); if (linkNode == null) throw AssertionError("Expected linkNode to be non-null")
        expect(linkNode.getAttribute("rel")).toEqual("stylesheet")

        // Removing the stylesheet removes the <link> node from <head>
        appImpl.removeStyleSheet(sheet)
        expect(WebStyleSheetManager.getActiveStyleSheetHrefs().contains("styles/studio-theme.css")).toBe(false)
        val removedLink = WebStyleSheetManager.getHeadStyleSheetLink("styles/studio-theme.css")
        expect(removedLink).toBeNull()

    }


    it("testWebStyleSheetEngineDisabledAndApplyComputedStyleDoesNotStampInlineStyles") {

        val factory = WebNativeFactory()
        expect(factory.isStyleSheetEngineEnabled).toBe(false)

        val btnImpl = factory.createButton() as WebButtonImpl
        val computed = ComputedStyle(
            backgroundColor = RgbaColor(255, 0, 0),
            minHeight = CssLength.percent(100f)
        )
        btnImpl.applyComputedStyle(computed)

        expect(btnImpl.nativeWidget.getStyle("background-color")).toBeNull()
        expect(btnImpl.nativeWidget.getStyle("min-height")).toBeNull()

    }


    it("testWebCssStyleTranslatorTranslatesTypedComponentStyleAndBootstrapProperties") {

        val style = com.nexustools.genericui.style.css.ComponentStyle().apply {
            backgroundColor = RgbaColor(13, 110, 253)
            markImportant(CssProperty.BACKGROUND_COLOR, true)
            color = RgbaColor(255, 255, 255)
            width = CssLength.px(240f)
            height = CssLength.percent(50f)
            padding = CssEdgeLengths.symmetric(CssLength.px(8f), CssLength.px(16f))
            borderRadius = CssCornerRadii.px(10f)
            display = CssDisplay.FLEX
            flexDirection = FlexDirection.ROW
            justifyContent = JustifyContent.BETWEEN
            alignItems = AlignItems.CENTER
            gap = CssLength.px(12f)
            zIndex = 42
        }

        val decls = com.nexustools.genericui.web.style.WebCssStyleTranslator.toInlineCssDeclarations(style)
        expect(decls["background-color"]).toEqual("rgb(13, 110, 253)" to true)
        expect(decls["color"]).toEqual("rgb(255, 255, 255)" to false)
        expect(decls["width"]).toEqual("240px" to false)
        expect(decls["height"]).toEqual("50%" to false)
        expect(decls["padding"]).toEqual("8px 16px" to false)
        expect(decls["border-radius"]).toEqual("10px" to false)
        expect(decls["display"]).toEqual("flex" to false)
        expect(decls["flex-direction"]).toEqual("row" to false)
        expect(decls["justify-content"]).toEqual("space-between" to false)
        expect(decls["align-items"]).toEqual("center" to false)
        expect(decls["gap"]).toEqual("12px" to false)
        expect(decls["z-index"]).toEqual("42" to false)

        val inlineCss = com.nexustools.genericui.web.style.WebCssStyleTranslator.toInlineCssString(style)
        expect(inlineCss.contains("background-color: rgb(13, 110, 253) !important")).toBe(true)
        expect(inlineCss.contains("width: 240px")).toBe(true)

        val bootstrap = com.nexustools.genericui.style.bootstrap.ComponentBootstrap().apply {
            type = BootstrapType.SUCCESS
            outline = true
            size = BootstrapSize.SM
            display = DisplayMode.FLEX
            margin = SpacingScale.TWO
        }
        val bsClasses = com.nexustools.genericui.web.style.WebCssStyleTranslator.toBootstrapClassSet(bootstrap, "btn")
        expect("btn" in bsClasses).toBe(true)
        expect("btn-outline-success" in bsClasses).toBe(true)
        expect("btn-sm" in bsClasses).toBe(true)
        expect("d-flex" in bsClasses).toBe(true)
        expect("m-2" in bsClasses).toBe(true)

    }


    it("testRuntimeThemeConfigAndSetThemeColorInjectAndUpdateRuntimeThemeStyleElement") {

        WebStyleSheetManager.clear()
        val factory = WebNativeFactory()
        val appImpl = factory.createApplication() as WebApplicationImpl

        expect(WebStyleSheetManager.getRuntimeThemeStyleElement()).toBeNull()

        appImpl.setThemeColor("#e83e8c")
        val afterThemeColorEl = WebStyleSheetManager.getRuntimeThemeStyleElement()
        expect(afterThemeColorEl).toBeNotNull(); if (afterThemeColorEl == null) throw AssertionError("Expected afterThemeColorEl to be non-null")
        expect(afterThemeColorEl.id).toEqual(WebStyleSheetManager.RUNTIME_THEME_STYLE_ID)
        expect(afterThemeColorEl.textContent.contains("--bs-primary: #e83e8c;")).toBe(true)
        expect(afterThemeColorEl.textContent.contains(".btn-primary")).toBe(true)
        expect(appImpl.nativeApplication.children.none { it.tagName == "style" }).toBe(true)

        val customConfig = com.nexustools.genericui.style.theme.ThemeConfig(
            mode = ThemeMode.DARK,
            colors = com.nexustools.genericui.style.theme.ThemeColorSet(
                primary = RgbaColor(32, 201, 151),
                secondary = RgbaColor(108, 117, 125),
                danger = RgbaColor(220, 53, 69)
            )
        )
        appImpl.setThemeConfig(customConfig)
        expect(appImpl.appliedBootstrapTheme).toEqual("dark")
        val afterConfigEl = WebStyleSheetManager.getHeadStyleSheetLink(WebStyleSheetManager.RUNTIME_THEME_STYLE_ID)
        expect(afterConfigEl).toBeNotNull(); if (afterConfigEl == null) throw AssertionError("Expected afterConfigEl to be non-null")
        val css = afterConfigEl.textContent
        expect(css.contains("--bs-primary: #20c997;")).toBe(true)
        expect(css.contains("--bs-secondary: #6c757d;")).toBe(true)
        expect(css.contains("--bs-danger: #dc3545;")).toBe(true)
        expect(css.contains(".btn-primary")).toBe(true)
        expect(css.contains(".bg-primary")).toBe(true)
        expect(css.contains(".text-primary")).toBe(true)
        expect(css.contains(".border-primary")).toBe(true)

    }


    it("testWebStyledComponentCompositeSliderAnimationAndCompiledModuleStyleMounting") {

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
        expect(activeHrefs.contains("gui/genericui-theme.css")).toBe(true)
        val decodedMountedCss = activeHrefs
            .filter { com.nexustools.genericui.res.DataUrlCodec.isDataUrl(it) }
            .mapNotNull { com.nexustools.genericui.res.DataUrlCodec.decodeUtf8Text(it) }
        expect(decodedMountedCss.any {
                it.contains("@keyframes fadeSlideOut") && it.contains("translateY(8px)")
            }).toBe(true)

        // 2. Verify StyledComponent & StyledSlider (Composite backed by WebStyledContainerImpl)
        val styledComp = com.nexustools.genericui.component.surface.styled.StyledComponent("custom-swatch")
        styledComp.style.apply {
            opacity = 0.75f
            cursor = com.nexustools.genericui.enums.css.CssCursor.NONE
            pointerEvents = com.nexustools.genericui.enums.css.CssPointerEvents.NONE
            animations = com.nexustools.genericui.style.css.CssAnimationSpec.parseList("fadeSlideOut 250ms ease-out forwards")
            backdropFilter = com.nexustools.genericui.style.css.CssFilter.blur(CssLength.px(6f))
        }
        val slider = com.nexustools.genericui.component.form.styled.StyledSlider(value = 0.5, min = 0.0, max = 1.0)
        val window = com.nexustools.genericui.component.shell.Window("Composite Web Test")
        window.addChild(styledComp)
        window.addChild(slider)
        window.show(factory)

        val compImpl = styledComp.nativeImpl as? WebStyledComponentImpl
        expect(compImpl).toBeNotNull(); if (compImpl == null) throw AssertionError("Expected compImpl to be non-null")
        expect(compImpl.nativeWidget.tagName).toEqual("genericui:styled-component")
        expect(compImpl.nativeWidget.getStyle("opacity")).toEqual("0.75")
        expect(compImpl.nativeWidget.getStyle("cursor")).toEqual("none")
        expect(compImpl.nativeWidget.getStyle("pointer-events")).toEqual("none")
        expect(compImpl.nativeWidget.getStyle("animation")).toEqual("fadeSlideOut 250ms ease-out forwards")
        expect(compImpl.nativeWidget.getStyle("backdrop-filter")).toEqual("blur(6px)")
        expect(compImpl.nativeWidget.hasPointerEventsDisabled()).toBe(true)

        // Verify pointer-events: none blocks clicks cleanly in headless WebDomElement
        var clickedCount = 0
        styledComp.onClick = { clickedCount++ }
        compImpl.nativeWidget.dispatchEvent("click")
        expect(clickedCount).toEqual(0)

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
        expect(compImpl.nativeWidget.getStyle("background-color")).toEqual("rgb(40, 50, 60)")
        expect(compImpl.nativeWidget.getStyle("box-shadow")).toBeNotNull()
        compImpl.setHoveredState(false)
        expect(compImpl.nativeWidget.getStyle("background-color")).toEqual("rgb(10, 20, 30)")
        expect(compImpl.nativeWidget.getStyle("box-shadow")).toBeNull()

        // Verify StyledSlider realizes as <genericui:styled-slider> backed by WebStyledContainerImpl with 3 sealed DOM children
        val sliderImpl = slider.nativeImpl as? WebStyledContainerImpl
        expect(sliderImpl).toBeNotNull(); if (sliderImpl == null) throw AssertionError("Expected sliderImpl to be non-null")
        expect(sliderImpl.nativeWidget.tagName).toEqual("genericui:styled-slider")
        expect(sliderImpl.nativeWidget.children.size).toEqual(3)
        expect(sliderImpl.nativeWidget.children[0].tagName).toEqual("button")
        expect(sliderImpl.nativeWidget.children[1].tagName).toEqual("genericui:styled-component")
        expect(sliderImpl.nativeWidget.children[2].tagName).toEqual("button")

        // 3. Verify WebCssStyleTranslator translates animation & pointer-events & cursor
        val animDecls = com.nexustools.genericui.web.style.WebCssStyleTranslator.toInlineCssDeclarations(
            com.nexustools.genericui.style.css.ComponentStyle().apply {
                animationNames = listOf("pulseGlow")
                animationDurations = listOf(CssLength.s(1f))
                animationIterationCounts = listOf(com.nexustools.genericui.style.css.CssIterationCount.Infinite)
                cursor = com.nexustools.genericui.enums.css.CssCursor.NONE
            }
        )
        expect(animDecls["animation-name"]).toEqual("pulseGlow" to false)
        expect(animDecls["animation-duration"]).toEqual("1s" to false)
        expect(animDecls["animation-iteration-count"]).toEqual("infinite" to false)
        expect(animDecls["cursor"]).toEqual("none" to false)

        // Cleanup
        expect(appImpl.nativeApplication.children.none { it.tagName in setOf("link", "style", "script") }).toBe(true)
        com.nexustools.genericui.core.GenericUI.activeFactory = null
        com.nexustools.genericui.style.css.StyleSheetRegistry.clear()
        WebStyleSheetManager.clear()
        WebBrowserDomBridge.clearPreloadedResources()

    }

    it("testThemeSyncStylesheetOrderingStyledVisualsAndDialogTheming") {
        val prevFactory = GenericUI.activeFactory
        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        WebStyleSheetManager.clear()
        WebBrowserDomBridge.clearPreloadedResources()
        com.nexustools.genericui.style.css.StyleSheetRegistry.clear()

        try {
            // 1. WebStyleSheetManager maps gui/genericui-theme.css?sha1 -> genericui-build-theme-css
            // and mounts library style.scss BEFORE #genericui-build-theme-css and app stylesheets.
            expect(WebStyleSheetManager.linkIdForHref("gui/genericui-theme.css?deadbeef")).toEqual("genericui-build-theme-css")
            val testThemeCss = ":root { --gui-test-theme: 1; }"
            WebBrowserDomBridge.registerPreloadedResource(
                "gui/genericui-theme.css",
                "text/css",
                testThemeCss.encodeToByteArray(),
                testThemeCss
            )

            val libSheet = object : PrecompiledStyleSheet {
                override val name: String = "media_style"
                override val rawCss: String = ".expanding-volume { display: flex; }"
                override val sourcePath: String = "extensions/media/media/src/commonMain/resources/styles/style.scss"
                override val cssResourcePath: String = "styles/media_style.css"
                override val styleSheet: CssStyleSheet = CssStyleSheet.parse(
                    ".expanding-volume { display: flex; }",
                    com.nexustools.genericui.enums.system.BackendTarget.Web
                )
            }
            com.nexustools.genericui.style.css.StyleSheetRegistry.register(libSheet)

            val app = factory.createApplication() as WebApplicationImpl
            WebStyleSheetManager.addStyleSheet("app/main.css", app.nativeApplication)
            WebStyleSheetManager.mountRegisteredModuleAndThemeStyleSheets(app.nativeApplication)

            val linkIds = WebStyleSheetManager.getActiveLinkElements().map { it.id }
            val libIdx = linkIds.indexOfFirst { it.contains("data-") || it.contains("media") }
            val themeIdx = linkIds.indexOf("genericui-build-theme-css")
            val appIdx = linkIds.indexOfFirst { it.contains("app-main-css") }
            expect(libIdx >= 0).toBe(true)
            expect(themeIdx >= 0).toBe(true)
            expect(appIdx >= 0).toBe(true)
            expect(libIdx < themeIdx).toBe(true)
            expect(themeIdx < appIdx).toBe(true)

            // 2. Document theme syncs data-bs-theme, colorScheme, and .bs-theme-light/.bs-theme-dark
            app.setThemeMode(ThemeMode.LIGHT)
            expect(WebBrowserDomBridge.lastDocumentTheme).toEqual("light")
            expect(WebBrowserDomBridge.lastDocumentColorScheme).toEqual("light")
            expect("bs-theme-light" in WebBrowserDomBridge.lastDocumentThemeClasses).toBe(true)
            expect("bs-theme-dark" in WebBrowserDomBridge.lastDocumentThemeClasses).toBe(false)
            expect("bs-theme-light" in app.nativeApplication.enumClasses).toBe(true)

            app.setThemeMode(ThemeMode.DARK)
            expect(WebBrowserDomBridge.lastDocumentTheme).toEqual("dark")
            expect(WebBrowserDomBridge.lastDocumentColorScheme).toEqual("dark")
            expect("bs-theme-dark" in WebBrowserDomBridge.lastDocumentThemeClasses).toBe(true)
            expect("bs-theme-light" in WebBrowserDomBridge.lastDocumentThemeClasses).toBe(false)
            expect("bs-theme-dark" in app.nativeApplication.enumClasses).toBe(true)

            // 3. setThemeColor preserves opposite-mode lightColors/darkColors
            val dualConfig = com.nexustools.genericui.style.theme.ThemeConfig(
                mode = ThemeMode.DARK,
                lightColors = com.nexustools.genericui.style.theme.ThemeColorSet(
                    primary = RgbaColor(10, 100, 200),
                    surface = RgbaColor(245, 246, 248)
                ),
                darkColors = com.nexustools.genericui.style.theme.ThemeColorSet(
                    primary = RgbaColor(80, 140, 255),
                    surface = RgbaColor(20, 24, 30)
                )
            )
            app.setThemeConfig(dualConfig)
            app.setThemeColor("#ff3366")
            val updatedConfig = app.getThemeConfig()
            expect(updatedConfig.darkColors.primary).toEqual(RgbaColor(255, 51, 102))
            expect(updatedConfig.lightColors.primary).toEqual(RgbaColor(10, 100, 200))
            expect(updatedConfig.lightColors.surface).toEqual(RgbaColor(245, 246, 248))

            // 4. WebStyledVisualUtil resolves ancestor theme and skips redundant inline button colors
            val darkHost = WebDomElement("div").apply { setAttribute("data-surface-theme", "dark") }
            val lightHost = WebDomElement("div").apply { setAttribute("data-bs-theme", "light") }
            val nestedChild = WebDomElement("span")
            darkHost.appendChild(lightHost)
            lightHost.appendChild(nestedChild)
            expect(WebStyledVisualUtil.resolveIsDarkTheme(darkHost)).toBe(true)
            expect(WebStyledVisualUtil.resolveIsDarkTheme(nestedChild)).toBe(false)

            val semanticBtn = WebStyledButtonImpl().apply {
                nativeWidget.setEnumClasses(listOf("styled-btn", "styled-btn-primary"))
                setBaseVisuals(
                    com.nexustools.genericui.style.css.StyledVisualSpec(
                        backgroundColor = RgbaColor(1, 2, 3),
                        textColor = RgbaColor(250, 250, 250),
                        borderWidthPx = 1f,
                        borderColor = RgbaColor(4, 5, 6),
                        borderRadiusPx = 6f
                    )
                )
            }
            expect(semanticBtn.nativeWidget.getStyle("background-color")).toBeNull()
            expect(semanticBtn.nativeWidget.getStyle("color")).toBeNull()
            expect(semanticBtn.nativeWidget.getStyle("border-color")).toBeNull()
            expect(semanticBtn.nativeWidget.getStyle("border-radius")).toEqual("6px")

            // Explicit ComponentStyle color override is still respected on semantic button
            semanticBtn.applyComponentStyle(
                com.nexustools.genericui.style.css.ComponentStyle().apply {
                    color = RgbaColor(220, 30, 40)
                }
            )
            expect(semanticBtn.nativeWidget.getStyle("color")).toEqual("rgb(220, 30, 40)")

            // 5. WebDialogWindowImpl syncs surfaceThemeOverride -> data-bs-theme and forwards surface styles to modalContent
            val dialog = factory.createDialogWindow() as WebDialogWindowImpl
            dialog.setAttribute("data-surface-theme", "light")
            expect(dialog.nativeWidget.getAttribute("data-bs-theme")).toEqual("light")
            expect("bs-theme-light" in dialog.nativeWidget.classList).toBe(true)
            dialog.applyComponentStyle(
                com.nexustools.genericui.style.css.ComponentStyle().apply {
                    backgroundColor = RgbaColor(30, 35, 45)
                    borderRadius = CssCornerRadii.px(14f)
                    backdropFilter = com.nexustools.genericui.style.css.CssFilter.blur(CssLength.px(12f))
                }
            )
            expect(dialog.modalContent.getStyle("background-color")).toEqual("rgb(30, 35, 45)")
            expect(dialog.modalContent.getStyle("border-radius")).toEqual("14px")
            expect(dialog.modalContent.getStyle("backdrop-filter")).toEqual("blur(12px)")
            expect(dialog.nativeWidget.getStyle("background-color")).toEqual("transparent")
            expect(dialog.nativeWidget.getStyle("backdrop-filter")).toBeNull()
            dialog.dispose()

            // 6. WebStandardDialogsImpl attaches modal-content theming and owner data-bs-theme
            val ownerWindow = factory.createWindow() as WebWindowImpl
            ownerWindow.nativeWidget.setAttribute("data-surface-theme", "dark")
            val stdDialogs = factory.createStandardDialogs() as WebStandardDialogsImpl
            stdDialogs.showChoice(ownerWindow, "Theme Choice", "Pick one", listOf("One", "Two"), 0) {}
            val stdDialogEl = stdDialogs.activeDialogElement
            expect(stdDialogEl).toBeNotNull()
            if (stdDialogEl != null) {
                expect("modal-content" in stdDialogEl.classList).toBe(true)
                expect(stdDialogEl.getAttribute("data-bs-theme")).toEqual("dark")
                expect(stdDialogEl.style["background-color"]).toEqual("var(--bs-modal-bg, var(--bs-body-bg))")
            }
            stdDialogs.dispose()
            app.dispose()
        } finally {
            GenericUI.activeFactory = prevFactory
            com.nexustools.genericui.style.css.StyleSheetRegistry.clear()
            WebStyleSheetManager.clear()
            WebBrowserDomBridge.clearPreloadedResources()
        }
    }
}
