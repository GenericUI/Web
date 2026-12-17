package com.nexustools.genericui.web

import com.nexustools.genericui.res.DataUrlCodec
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceType
import com.nexustools.genericui.style.css.BackendStyleMask
import com.nexustools.genericui.style.css.CssRule
import com.nexustools.genericui.style.css.CssStyleSheet
import com.nexustools.genericui.style.css.PrecompiledStyleSheet
import com.nexustools.genericui.style.css.StyleSheetRegistry
import com.nexustools.genericui.style.sass.SassCompiler
import com.nexustools.genericui.style.theme.ThemeStyleSheetRegistry
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webStyleSheetBackendStrippingSuite: JestSuiteNode = jestSuite("WebStyleSheetBackendStrippingTest") {
    beforeEach {

        WebStyleSheetManager.clear()
        WebBrowserDomBridge.clearPreloadedResources()
        StyleSheetRegistry.clear()
        ThemeStyleSheetRegistry.clear()

    }

    afterEach {

        WebStyleSheetManager.clear()
        WebBrowserDomBridge.clearPreloadedResources()
        StyleSheetRegistry.clear()
        ThemeStyleSheetRegistry.clear()

    }


    it("testSerializeCssStyleSheetToCssDropsNonWebRulesAndUnwrapsWebRules") {

        val rules = listOf(
            CssRule(
                selector = "genericui:app .common-card",
                declarations = mapOf("display" to "flex", "padding" to "12px"),
                backendMask = BackendStyleMask.ALL
            ),
            CssRule(
                selector = ".mac-only",
                declarations = mapOf("background-color" to "#111111"),
                backendMask = BackendStyleMask.MACOS
            ),
            CssRule(
                selector = ".system-only",
                declarations = mapOf("background-color" to "#222222"),
                backendMask = BackendStyleMask.SYSTEM
            ),
            CssRule(
                selector = ".desktop-only",
                declarations = mapOf("background-color" to "#333333"),
                backendMask = BackendStyleMask.DESKTOP
            ),
            CssRule(
                selector = ".mobile-only",
                declarations = mapOf("background-color" to "#444444"),
                backendMask = BackendStyleMask.MOBILE
            ),
            CssRule(
                selector = ".not-web-only",
                declarations = mapOf("background-color" to "#555555"),
                backendMask = BackendStyleMask.ALL and BackendStyleMask.WEB.inv()
            ),
            CssRule(
                selector = ".web-only",
                declarations = mapOf("backdrop-filter" to "blur(10px)"),
                backendMask = BackendStyleMask.WEB
            ),
            CssRule(
                selector = ".browser-only",
                declarations = mapOf("cursor" to "pointer"),
                backendMask = BackendStyleMask.BROWSER
            )
        )

        val compiledWithBackendDirectives = SassCompiler.compileToCss(
            """
            @macos {
              @keyframes macOnlyPulse {
                from { opacity: 0.2; }
                to { opacity: 1; }
              }
            }
            @web {
              @keyframes webOnlyFade {
                from { opacity: 0; }
                to { opacity: 1; }
              }
            }
            """.trimIndent()
        )
        val parsedWithKeyframes = CssStyleSheet.parse(compiledWithBackendDirectives)
        val precompiledStyleSheet = CssStyleSheet(
            rules = rules,
            keyframes = parsedWithKeyframes.keyframes,
            isPrecompiled = true,
            sourceCssText = ""
        ).let { base ->
            // Combine with parsed keyframes variants via CssStyleSheet.parse + rule list
            val kfSheet = CssStyleSheet(
                rules = emptyList(),
                keyframes = parsedWithKeyframes.keyframes,
                isPrecompiled = true,
                sourceCssText = ""
            )
            // Verify both rule-based CssStyleSheet and parsed keyframe-variant CssStyleSheet
            val ruleCss = WebStyleSheetManager.serializeCssStyleSheetToCss(base)
            expect(BackendStyleMask.containsGenericUiBackendDirective(ruleCss)).toBe(false)
            expect(ruleCss.contains("genericui\\:app .common-card")).toBe(true)
            expect(ruleCss.contains("padding: 12px")).toBe(true)
            expect(ruleCss.contains(".web-only")).toBe(true)
            expect(ruleCss.contains("backdrop-filter: blur(10px)")).toBe(true)
            expect(ruleCss.contains(".browser-only")).toBe(true)
            expect(ruleCss.contains("cursor: pointer")).toBe(true)
            expect(ruleCss.contains(".mac-only")).toBe(false)
            expect(ruleCss.contains(".system-only")).toBe(false)
            expect(ruleCss.contains(".desktop-only")).toBe(false)
            expect(ruleCss.contains(".mobile-only")).toBe(false)
            expect(ruleCss.contains(".not-web-only")).toBe(false)
            expect(ruleCss.contains("#111111")).toBe(false)
            expect(ruleCss.contains("#222222")).toBe(false)
            expect(ruleCss.contains("#333333")).toBe(false)
            expect(ruleCss.contains("#444444")).toBe(false)
            expect(ruleCss.contains("#555555")).toBe(false)
            kfSheet
        }
        expect(precompiledStyleSheet).toBeNotNull(); if (precompiledStyleSheet == null) throw AssertionError("Expected precompiledStyleSheet to be non-null")

        val parsedRuleSheetWithoutSource = CssStyleSheet(
            rules = parsedWithKeyframes.rules + rules,
            keyframes = parsedWithKeyframes.keyframes,
            isPrecompiled = true,
            sourceCssText = ""
        )
        val parsedRuleCss = WebStyleSheetManager.serializeCssStyleSheetToCss(parsedRuleSheetWithoutSource)
        expect(BackendStyleMask.containsGenericUiBackendDirective(parsedRuleCss)).toBe(false)
        expect(parsedRuleCss.contains(".common-card")).toBe(true)
        expect(parsedRuleCss.contains(".web-only")).toBe(true)
        expect(parsedRuleCss.contains(".browser-only")).toBe(true)
        expect(parsedRuleCss.contains(".mac-only")).toBe(false)
        expect(parsedRuleCss.contains(".system-only")).toBe(false)
        expect(parsedRuleCss.contains(".desktop-only")).toBe(false)
        expect(parsedRuleCss.contains(".mobile-only")).toBe(false)
        expect(parsedRuleCss.contains(".not-web-only")).toBe(false)

        // Also verify sourceCssText containing @ backend directives is filtered for Web without runtime SassCompiler
        val sourceSheet = CssStyleSheet(
            sourceCssText = """
                .shared-box { margin: 8px; }
                @macos { .mac-box { color: #aa0000; } }
                @system { .sys-box { color: #bb0000; } }
                @desktop { .desk-box { color: #cc0000; } }
                @mobile { .mob-box { color: #dd0000; } }
                @backend(not web) { .nonweb-box { color: #ee0000; } }
                @web { .web-box { color: #00aa00; } }
                @browser { .browser-box { color: #00bb00; } }
                @macos {
                  @keyframes macSpin {
                    from { opacity: 0.3; }
                    to { opacity: 1; }
                  }
                }
                @web {
                  @keyframes webReveal {
                    from { opacity: 0; }
                    to { opacity: 1; }
                  }
                }
            """.trimIndent()
        )
        val sanitizedSourceCss = WebStyleSheetManager.serializeCssStyleSheetToCss(sourceSheet)
        expect(BackendStyleMask.containsGenericUiBackendDirective(sanitizedSourceCss)).toBe(false)
        expect(sanitizedSourceCss.contains("@macos")).toBe(false)
        expect(sanitizedSourceCss.contains("@system")).toBe(false)
        expect(sanitizedSourceCss.contains("@desktop")).toBe(false)
        expect(sanitizedSourceCss.contains("@mobile")).toBe(false)
        expect(sanitizedSourceCss.contains("@backend")).toBe(false)
        expect(sanitizedSourceCss.contains("@web")).toBe(false)
        expect(sanitizedSourceCss.contains("@browser")).toBe(false)
        expect(sanitizedSourceCss.contains(".shared-box")).toBe(true)
        expect(sanitizedSourceCss.contains("margin: 8px")).toBe(true)
        expect(sanitizedSourceCss.contains(".web-box")).toBe(true)
        expect(sanitizedSourceCss.contains("#00aa00")).toBe(true)
        expect(sanitizedSourceCss.contains(".browser-box")).toBe(true)
        expect(sanitizedSourceCss.contains("#00bb00")).toBe(true)
        expect(sanitizedSourceCss.contains("@keyframes webReveal")).toBe(true)
        expect(sanitizedSourceCss.contains(".mac-box")).toBe(false)
        expect(sanitizedSourceCss.contains(".sys-box")).toBe(false)
        expect(sanitizedSourceCss.contains(".desk-box")).toBe(false)
        expect(sanitizedSourceCss.contains(".mob-box")).toBe(false)
        expect(sanitizedSourceCss.contains(".nonweb-box")).toBe(false)
        expect(sanitizedSourceCss.contains("macSpin")).toBe(false)

        // Verify parsed keyframeVariants without sourceCssText drop non-web keyframes
        val parsedWithVariants = CssStyleSheet.parse(compiledWithBackendDirectives).apply {
            sourceCssText = ""
        }
        val keyframeOnlyCss = WebStyleSheetManager.serializeCssStyleSheetToCss(parsedWithVariants)
        expect(BackendStyleMask.containsGenericUiBackendDirective(keyframeOnlyCss)).toBe(false)
        expect(keyframeOnlyCss.contains("@keyframes webOnlyFade")).toBe(true)
        expect(keyframeOnlyCss.contains("macOnlyPulse")).toBe(false)

    }


    it("testResolveCssHrefFromRawScssWithBackendDirectivesProducesWebOnlyDataUrl") {

        val rawScss = """
            ${'$'}brand-accent: #2563eb;
            .toolbar-shell {
              gap: 8px;
              @macos {
                background-color: #1c1c1e;
                padding-top: 28px;
              }
              @desktop {
                border-radius: 6px;
              }
              @system {
                box-shadow: none;
              }
              @mobile {
                padding-bottom: 16px;
              }
              @backend(not web) {
                border-width: 2px;
              }
              @web {
                background-color: ${'$'}brand-accent;
                transition: opacity 150ms ease;
              }
              @browser {
                user-select: none;
              }
            }
            @desktop {
              @keyframes desktopSlide {
                from { opacity: 0.5; }
                to { opacity: 1; }
              }
            }
            @web {
              @keyframes webGlow {
                from { opacity: 0; }
                to { opacity: 1; }
              }
            }
        """.trimIndent()

        val precompiledWebCss = SassCompiler.compileToWebCss(rawScss)
        val precompiled = object : PrecompiledStyleSheet {
            override val name: String = "backend_stripped_theme"
            override val styleSheet: CssStyleSheet = CssStyleSheet.empty()
            override val rawCss: String = precompiledWebCss
            override val cssResourcePath: String = "/styles/backend_stripped_theme.css"
        }

        val href = WebStyleSheetManager.resolveCssHref(precompiled)
        expect(href.startsWith("data:text/css;base64,")).toBe(true)
        val decodedCss = DataUrlCodec.decodeUtf8Text(href)
        expect(decodedCss).toBeNotNull(); if (decodedCss == null) throw AssertionError("Expected decodedCss to be non-null")
        expect(BackendStyleMask.containsGenericUiBackendDirective(decodedCss)).toBe(false)
        expect(decodedCss.contains("@macos")).toBe(false)
        expect(decodedCss.contains("@desktop")).toBe(false)
        expect(decodedCss.contains("@system")).toBe(false)
        expect(decodedCss.contains("@mobile")).toBe(false)
        expect(decodedCss.contains("@backend")).toBe(false)
        expect(decodedCss.contains("@web")).toBe(false)
        expect(decodedCss.contains("@browser")).toBe(false)

        expect(decodedCss.contains("gap: 8px")).toBe(true)
        expect(decodedCss.contains("background-color: #2563eb")).toBe(true)
        expect(decodedCss.contains("transition: opacity 150ms ease")).toBe(true)
        expect(decodedCss.contains("user-select: none")).toBe(true)
        expect(decodedCss.contains("@keyframes webGlow")).toBe(true)

        expect(decodedCss.contains("#1c1c1e")).toBe(false)
        expect(decodedCss.contains("padding-top: 28px")).toBe(false)
        expect(decodedCss.contains("border-radius: 6px")).toBe(false)
        expect(decodedCss.contains("box-shadow: none")).toBe(false)
        expect(decodedCss.contains("padding-bottom: 16px")).toBe(false)
        expect(decodedCss.contains("border-width: 2px")).toBe(false)
        expect(decodedCss.contains("desktopSlide")).toBe(false)

        // Also verify resolveIsolatedStyleSheetHref and resolveCssHref(ResourceID)
        val isolatedHref = WebStyleSheetManager.resolveIsolatedStyleSheetHref(precompiled)
        expect(isolatedHref.startsWith("data:text/css;base64,")).toBe(true)
        val isolatedCss = DataUrlCodec.decodeUtf8Text(isolatedHref)
        expect(isolatedCss).toBeNotNull(); if (isolatedCss == null) throw AssertionError("Expected isolatedCss to be non-null")
        expect(BackendStyleMask.containsGenericUiBackendDirective(isolatedCss)).toBe(false)
        expect(isolatedCss.contains("background-color: #2563eb")).toBe(true)
        expect(isolatedCss.contains("#1c1c1e")).toBe(false)

        val resId = ResourceID(
            id = ResourceType.STYLE.buildNumericId(9101),
            type = ResourceType.STYLE,
            name = "backend_stripped_theme",
            relativePath = "styles/backend_stripped_theme.css"
        )
        StyleSheetRegistry.register("backend_stripped_theme", "styles/backend_stripped_theme.css", resId, precompiled)
        val resHref = WebStyleSheetManager.resolveCssHref(resId)
        expect(resHref.startsWith("data:text/css;base64,")).toBe(true)
        val resCss = DataUrlCodec.decodeUtf8Text(resHref)
        expect(resCss).toBeNotNull(); if (resCss == null) throw AssertionError("Expected resCss to be non-null")
        expect(BackendStyleMask.containsGenericUiBackendDirective(resCss)).toBe(false)
        expect(resCss.contains("background-color: #2563eb")).toBe(true)
        expect(resCss.contains("#1c1c1e")).toBe(false)

    }
}
