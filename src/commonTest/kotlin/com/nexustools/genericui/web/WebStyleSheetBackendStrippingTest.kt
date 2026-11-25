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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class WebStyleSheetBackendStrippingTest {

    @BeforeTest
    fun setUp() {
        WebStyleSheetManager.clear()
        WebBrowserDomBridge.clearPreloadedResources()
        StyleSheetRegistry.clear()
        ThemeStyleSheetRegistry.clear()
    }

    @AfterTest
    fun tearDown() {
        WebStyleSheetManager.clear()
        WebBrowserDomBridge.clearPreloadedResources()
        StyleSheetRegistry.clear()
        ThemeStyleSheetRegistry.clear()
    }

    @Test
    fun testSerializeCssStyleSheetToCssDropsNonWebRulesAndUnwrapsWebRules() {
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
            assertFalse(BackendStyleMask.containsGenericUiBackendDirective(ruleCss))
            assertTrue(ruleCss.contains("genericui\\:app .common-card"))
            assertTrue(ruleCss.contains("padding: 12px"))
            assertTrue(ruleCss.contains(".web-only"))
            assertTrue(ruleCss.contains("backdrop-filter: blur(10px)"))
            assertTrue(ruleCss.contains(".browser-only"))
            assertTrue(ruleCss.contains("cursor: pointer"))
            assertFalse(ruleCss.contains(".mac-only"))
            assertFalse(ruleCss.contains(".system-only"))
            assertFalse(ruleCss.contains(".desktop-only"))
            assertFalse(ruleCss.contains(".mobile-only"))
            assertFalse(ruleCss.contains(".not-web-only"))
            assertFalse(ruleCss.contains("#111111"))
            assertFalse(ruleCss.contains("#222222"))
            assertFalse(ruleCss.contains("#333333"))
            assertFalse(ruleCss.contains("#444444"))
            assertFalse(ruleCss.contains("#555555"))
            kfSheet
        }
        assertNotNull(precompiledStyleSheet)

        val parsedRuleSheetWithoutSource = CssStyleSheet(
            rules = parsedWithKeyframes.rules + rules,
            keyframes = parsedWithKeyframes.keyframes,
            isPrecompiled = true,
            sourceCssText = ""
        )
        val parsedRuleCss = WebStyleSheetManager.serializeCssStyleSheetToCss(parsedRuleSheetWithoutSource)
        assertFalse(BackendStyleMask.containsGenericUiBackendDirective(parsedRuleCss))
        assertTrue(parsedRuleCss.contains(".common-card"))
        assertTrue(parsedRuleCss.contains(".web-only"))
        assertTrue(parsedRuleCss.contains(".browser-only"))
        assertFalse(parsedRuleCss.contains(".mac-only"))
        assertFalse(parsedRuleCss.contains(".system-only"))
        assertFalse(parsedRuleCss.contains(".desktop-only"))
        assertFalse(parsedRuleCss.contains(".mobile-only"))
        assertFalse(parsedRuleCss.contains(".not-web-only"))

        // Also verify sourceCssText containing @ backend directives is sanitized via SassCompiler.compileToWebCss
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
        assertFalse(BackendStyleMask.containsGenericUiBackendDirective(sanitizedSourceCss))
        assertFalse(sanitizedSourceCss.contains("@macos"))
        assertFalse(sanitizedSourceCss.contains("@system"))
        assertFalse(sanitizedSourceCss.contains("@desktop"))
        assertFalse(sanitizedSourceCss.contains("@mobile"))
        assertFalse(sanitizedSourceCss.contains("@backend"))
        assertFalse(sanitizedSourceCss.contains("@web"))
        assertFalse(sanitizedSourceCss.contains("@browser"))
        assertTrue(sanitizedSourceCss.contains(".shared-box"))
        assertTrue(sanitizedSourceCss.contains("margin: 8px"))
        assertTrue(sanitizedSourceCss.contains(".web-box"))
        assertTrue(sanitizedSourceCss.contains("#00aa00"))
        assertTrue(sanitizedSourceCss.contains(".browser-box"))
        assertTrue(sanitizedSourceCss.contains("#00bb00"))
        assertTrue(sanitizedSourceCss.contains("@keyframes webReveal"))
        assertFalse(sanitizedSourceCss.contains(".mac-box"))
        assertFalse(sanitizedSourceCss.contains(".sys-box"))
        assertFalse(sanitizedSourceCss.contains(".desk-box"))
        assertFalse(sanitizedSourceCss.contains(".mob-box"))
        assertFalse(sanitizedSourceCss.contains(".nonweb-box"))
        assertFalse(sanitizedSourceCss.contains("macSpin"))

        // Verify parsed keyframeVariants without sourceCssText drop non-web keyframes
        val parsedWithVariants = CssStyleSheet.parse(compiledWithBackendDirectives).apply {
            sourceCssText = ""
        }
        val keyframeOnlyCss = WebStyleSheetManager.serializeCssStyleSheetToCss(parsedWithVariants)
        assertFalse(BackendStyleMask.containsGenericUiBackendDirective(keyframeOnlyCss))
        assertTrue(keyframeOnlyCss.contains("@keyframes webOnlyFade"))
        assertFalse(keyframeOnlyCss.contains("macOnlyPulse"))
    }

    @Test
    fun testResolveCssHrefFromRawScssWithBackendDirectivesProducesWebOnlyDataUrl() {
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

        val precompiled = object : PrecompiledStyleSheet {
            override val name: String = "backend_stripped_theme"
            override val styleSheet: CssStyleSheet = CssStyleSheet.empty()
            override val rawCss: String = rawScss
            override val cssResourcePath: String = "/styles/backend_stripped_theme.scss"
        }

        val href = WebStyleSheetManager.resolveCssHref(precompiled)
        assertTrue(href.startsWith("data:text/css;base64,"), "Expected CSS Data-URL, got $href")
        val decodedCss = DataUrlCodec.decodeUtf8Text(href)
        assertNotNull(decodedCss)
        assertFalse(BackendStyleMask.containsGenericUiBackendDirective(decodedCss))
        assertFalse(decodedCss.contains("@macos"))
        assertFalse(decodedCss.contains("@desktop"))
        assertFalse(decodedCss.contains("@system"))
        assertFalse(decodedCss.contains("@mobile"))
        assertFalse(decodedCss.contains("@backend"))
        assertFalse(decodedCss.contains("@web"))
        assertFalse(decodedCss.contains("@browser"))

        assertTrue(decodedCss.contains("gap: 8px"))
        assertTrue(decodedCss.contains("background-color: #2563eb"))
        assertTrue(decodedCss.contains("transition: opacity 150ms ease"))
        assertTrue(decodedCss.contains("user-select: none"))
        assertTrue(decodedCss.contains("@keyframes webGlow"))

        assertFalse(decodedCss.contains("#1c1c1e"))
        assertFalse(decodedCss.contains("padding-top: 28px"))
        assertFalse(decodedCss.contains("border-radius: 6px"))
        assertFalse(decodedCss.contains("box-shadow: none"))
        assertFalse(decodedCss.contains("padding-bottom: 16px"))
        assertFalse(decodedCss.contains("border-width: 2px"))
        assertFalse(decodedCss.contains("desktopSlide"))

        // Also verify resolveIsolatedStyleSheetHref and resolveCssHref(ResourceID)
        val isolatedHref = WebStyleSheetManager.resolveIsolatedStyleSheetHref(precompiled)
        assertTrue(isolatedHref.startsWith("data:text/css;base64,"))
        val isolatedCss = DataUrlCodec.decodeUtf8Text(isolatedHref)
        assertNotNull(isolatedCss)
        assertFalse(BackendStyleMask.containsGenericUiBackendDirective(isolatedCss))
        assertTrue(isolatedCss.contains("background-color: #2563eb"))
        assertFalse(isolatedCss.contains("#1c1c1e"))

        val resId = ResourceID(
            id = ResourceType.STYLE.buildNumericId(9101),
            type = ResourceType.STYLE,
            name = "backend_stripped_theme",
            relativePath = "styles/backend_stripped_theme.scss"
        )
        StyleSheetRegistry.register("backend_stripped_theme", "styles/backend_stripped_theme.scss", resId, precompiled)
        val resHref = WebStyleSheetManager.resolveCssHref(resId)
        assertTrue(resHref.startsWith("data:text/css;base64,"))
        val resCss = DataUrlCodec.decodeUtf8Text(resHref)
        assertNotNull(resCss)
        assertFalse(BackendStyleMask.containsGenericUiBackendDirective(resCss))
        assertTrue(resCss.contains("background-color: #2563eb"))
        assertFalse(resCss.contains("#1c1c1e"))
    }
}
