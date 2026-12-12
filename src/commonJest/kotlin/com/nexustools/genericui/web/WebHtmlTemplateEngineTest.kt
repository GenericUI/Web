package com.nexustools.genericui.web

import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webHtmlTemplateEngineSuite: JestSuiteNode = jestSuite("WebHtmlTemplateEngineTest") {

    it("testRenderIndexHtmlContainsBootstrapCdnSplashAndHashedLoaderScripts") {

        val engine = WebHtmlTemplateEngine()
        val html = engine.renderIndexHtml(
            title = "My GenericUI Web App",
            themeMode = ThemeMode.DARK,
            wasmJsUrl = "app-wasm.js",
            wasmHash = "1111111111111111111111111111111111111111",
            jsIrUrl = "app-js.js",
            jsHash = "2222222222222222222222222222222222222222",
            webIconUrl = "icon.svg"
        )

        expect(html.contains("<html lang=\"en\" xmlns:genericui=\"https://nexustools.com/ns/genericui\" data-bs-theme=\"dark\">")).toBe(true)
        expect(html.contains("<title>My GenericUI Web App</title>")).toBe(true)
        expect(html.contains("<link id=\"genericui-namespace-spec\" rel=\"namespace\" data-namespace-prefix=\"genericui\" data-namespace-uri=\"https://nexustools.com/ns/genericui\" type=\"application/xml\" href=\"genericui-namespace.xml?${WebNamespaceSpec.defaultNamespaceXmlSha1Hash}\">")).toBe(true)
        expect(html.contains("<link id=\"genericui-resources-manifest\" rel=\"resources\" type=\"application/json\" href=\"resources.json?${WebSha1Hasher.sha1Hex("[]\n")}\">")).toBe(true)
        expect(html.contains("<link id=\"genericui-css\" rel=\"stylesheet\" href=\"gui/genericui.css?${WebNamespaceSpec.defaultGenericUiCssSha1Hash}\">")).toBe(true)
        expect(html.contains("<genericui:app></genericui:app>")).toBe(true)
        expect(html.contains("<genericui:app id=")).toBe(false)
        expect(html.contains("<genericui:app data-bs-theme=")).toBe(false)
        expect(html.contains("<link id=\"genericui-bootstrap-css\" rel=\"stylesheet\" href=\"gui/bootstrap.min.css\">")).toBe(true)
        expect(html.contains("<script id=\"genericui-bootstrap-js\" src=\"gui/bootstrap.bundle.min.js\" defer></script>")).toBe(true)
        expect(html.contains("<link id=\"genericui-bootstrap-icons-css\" rel=\"stylesheet\" href=\"gui/bootstrap-icons.min.css\">")).toBe(true)
        expect(html.contains("cdn.jsdelivr.net")).toBe(false)
        expect(html.contains("data-bs-theme=\"dark\"")).toBe(true)
        expect(html.contains("<link id=\"genericui-favicon\" rel=\"icon\" type=\"image/svg+xml\" href=\"icon.svg\">")).toBe(true)
        expect(html.contains("id=\"genericui-splash\"")).toBe(true)
        expect(html.contains("<span id=\"genericui-splash-status-icon\" class=\"genericui-splash-status-icon spinner-border spinner-border-sm\" aria-hidden=\"true\"></span><span id=\"genericui-splash-status-text\" class=\"genericui-splash-status-text\">Initializing</span>")).toBe(true)
        expect(WebWasmJsLoader.DEFAULT_LOADER_SCRIPT.contains("bi bi-check-circle-fill text-success")).toBe(true)
        expect(WebWasmJsLoader.DEFAULT_LOADER_SCRIPT.contains("\"Error\": \"genericui-splash-status-icon bi bi-dash-circle-fill text-danger\"")).toBe(true)
        expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains(".genericui-splash-status-icon {")).toBe(true)
        expect(html.contains("id=\"genericui-splash-icon\" src=\"icon.svg\" alt=\"Application Icon\" class=\"genericui-splash-icon mb-3 rounded\" width=\"64\" height=\"64\"")).toBe(true)
        expect(html.contains("id=\"genericui-splash-progress-bar\"")).toBe(true)
        expect(html.contains("id=\"genericui-splash-error\"")).toBe(true)
        expect(html.contains("id=\"genericui-splash-error-stack\"")).toBe(true)
        expect(html.contains("<script type=\"loader-wasm\" src=\"app-wasm.js?1111111111111111111111111111111111111111\"></script>")).toBe(true)
        expect(html.contains("<script type=\"loader-js\" src=\"app-js.js?2222222222222222222222222222222222222222\"></script>")).toBe(true)
        expect(html.contains("<script id=\"genericui-loader-script\" src=\"loader.js?${WebWasmJsLoader.defaultLoaderSha1Hash}\" defer></script>")).toBe(true)
        expect(html.contains("{{APP_BUNDLE_SCRIPT}}")).toBe(false)

    }


    it("testRenderWebAppManifestAndAndroidChromeInstallableHeadTags") {

        val engine = WebHtmlTemplateEngine(
            themeColor = "#2A80FF",
            manifestConfig = WebAppManifestConfig(
                enabled = true,
                allowInstallAsWebApp = true,
                shortName = "GenericWebApp",
                description = "Cross-platform web application showcase",
                display = "standalone",
                orientation = "any",
                backgroundColor = "#0B0E14",
                categories = listOf("productivity", "utilities")
            )
        )

        val manifestJson = engine.renderManifestJson(
            title = "GenericUI Web App",
            webIconUrl = "icon.svg"
        )
        expect(manifestJson.contains("\"name\": \"GenericUI Web App\"")).toBe(true)
        expect(manifestJson.contains("\"short_name\": \"GenericWebApp\"")).toBe(true)
        expect(manifestJson.contains("\"display\": \"standalone\"")).toBe(true)
        expect(manifestJson.contains("\"theme_color\": \"#2A80FF\"")).toBe(true)
        expect(manifestJson.contains("\"background_color\": \"#0B0E14\"")).toBe(true)
        expect(manifestJson.contains("\"sizes\": \"192x192 512x512\"")).toBe(true)

        val html = engine.renderIndexHtml(
            title = "GenericUI Web App",
            webIconUrl = "icon.svg"
        )
        expect(html.contains("<link id=\"genericui-web-manifest\" rel=\"manifest\" href=\"manifest.webmanifest?")).toBe(true)
        expect(html.contains("<meta id=\"genericui-theme-color\" name=\"theme-color\" content=\"#2A80FF\">")).toBe(true)
        expect(html.contains("<meta id=\"genericui-mobile-web-app-capable\" name=\"mobile-web-app-capable\" content=\"yes\">")).toBe(true)
        expect(html.contains("<meta id=\"genericui-apple-mobile-web-app-capable\" name=\"apple-mobile-web-app-capable\" content=\"yes\">")).toBe(true)
        expect(html.contains("<link id=\"genericui-apple-touch-icon\" rel=\"apple-touch-icon\" href=\"icon.svg\">")).toBe(true)

    }


    it("testWebApplicationInjectsCdnResourceElements") {

        val factory = WebNativeFactory()
        val app = factory.createApplication() as WebApplicationImpl

        // <genericui:app> must NEVER have <link>, <style>, or <script> child elements injected inside it
        expect(app.nativeApplication.tagName).toEqual("genericui:app")
        expect(app.nativeApplication.children.none { it.tagName in setOf("link", "style", "script") }).toBe(true)

        // Built-in stylesheets are mounted in <head> via WebStyleSheetManager
        val genericUiLink = WebStyleSheetManager.getHeadStyleSheetLink("genericui-css")
        val bootstrapLink = WebStyleSheetManager.getHeadStyleSheetLink("genericui-bootstrap-css")
        val iconsLink = WebStyleSheetManager.getHeadStyleSheetLink("genericui-bootstrap-icons-css")

        expect(genericUiLink).toBeNotNull(); if (genericUiLink == null) throw AssertionError("Expected genericUiLink to be non-null")
        expect(bootstrapLink).toBeNotNull(); if (bootstrapLink == null) throw AssertionError("Expected bootstrapLink to be non-null")
        expect(iconsLink).toBeNotNull(); if (iconsLink == null) throw AssertionError("Expected iconsLink to be non-null")
        expect(genericUiLink.getAttribute("href")).toEqual("gui/genericui.css")
        expect(bootstrapLink.getAttribute("href")).toEqual("gui/bootstrap.min.css")
        expect(iconsLink.getAttribute("href")).toEqual("gui/bootstrap-icons.min.css")

    }


    it("testWebBaseNativeImplSpaceSeparatedPrefixAndComputedStyleTypedPrecedence") {

        val impl = WebBaseNativeImpl("div", "menu modal-panel")
        expect(impl.nativeWidget.enumClasses.contains("menu")).toBe(true)
        expect(impl.nativeWidget.enumClasses.contains("modal-panel")).toBe(true)
        expect(impl.hasClass("menu")).toBe(false)

        impl.addClass("border")
        impl.applyComponentBootstrap(com.nexustools.genericui.style.bootstrap.ComponentBootstrap().apply {
            textAlignment = com.nexustools.genericui.enums.bootstrap.TextAlignment.CENTER
        })
        expect(impl.hasClass("border")).toBe(true)
        expect(impl.hasClass("text-center")).toBe(false)
        expect(impl.nativeWidget.enumClasses.contains("text-center")).toBe(true)

        val compStyle = com.nexustools.genericui.style.css.ComponentStyle().apply {
            transform = com.nexustools.genericui.style.css.CssTransform.parse("translate(-50%, -50%) scale(1.5, 1.5)")
            left = com.nexustools.genericui.style.css.CssLength.percent(50f)
        }
        impl.applyComponentStyle(compStyle)
        expect(impl.nativeWidget.style["transform"]).toEqual("translate(-50%, -50%) scale(1.5, 1.5)")
        expect(impl.nativeWidget.style["left"]).toEqual("50%")

    }


    it("testWebNamespaceSpecDefinesAllCustomComponentTagsAndXmlSpec") {

        expect(WebNamespaceSpec.NAMESPACE_PREFIX).toEqual("genericui")
        expect(WebNamespaceSpec.NAMESPACE_URI).toEqual("https://nexustools.com/ns/genericui")
        expect(WebNamespaceSpec.DEFAULT_NAMESPACE_XML_FILENAME).toEqual("genericui-namespace.xml")
        expect(WebNamespaceSpec.defaultNamespaceXmlSha1Hash.length == 40).toBe(true)
        expect(WebNamespaceSpec.DEFAULT_NAMESPACE_XML.contains("<namespaceSpec xmlns=\"https://nexustools.com/ns/genericui/spec\" prefix=\"genericui\" uri=\"https://nexustools.com/ns/genericui\" version=\"1.0\">")).toBe(true)

        for (tag in WebNamespaceSpec.CUSTOM_COMPONENT_TAGS) {
            expect(WebNamespaceSpec.DEFAULT_NAMESPACE_XML.contains("tag=\"$tag\"")).toBe(true)
        }

    }


    it("testWebImplClassesGenerateButtonAndCustomGenericUiNamespaceTags") {

        val factory = WebNativeFactory()

        // Button uses <button type="button"> per Bootstrap .btn standard
        val btn = factory.createButton() as WebButtonImpl
        expect(btn.nativeWidget.tagName).toEqual("button")
        expect(btn.nativeWidget.getAttribute("type")).toEqual("button")

        // Shell & Dock custom tags
        expect((factory.createMenuBar() as WebMenuBarImpl).nativeWidget.tagName).toEqual("genericui:menubar")
        expect((factory.createMenu() as WebMenuImpl).nativeWidget.tagName).toEqual("genericui:menu")
        expect((factory.createMenuItem(checkable = false, radio = false) as WebMenuItemImpl).nativeWidget.tagName).toEqual("genericui:menuitem")
        expect((factory.createMenuItem(checkable = true, radio = false) as WebMenuItemImpl).nativeWidget.tagName).toEqual("genericui:checkmenuitem")
        expect((factory.createMenuItem(checkable = false, radio = true) as WebMenuItemImpl).nativeWidget.tagName).toEqual("genericui:radiomenuitem")
        expect((factory.createContextMenu() as WebContextMenuImpl).nativeWidget.tagName).toEqual("genericui:contextmenu")
        expect((factory.createContainer("split-pane", "genericui:splitpane") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:splitpane")
        expect((factory.createDockWorkspace() as WebDockWorkspaceImpl).nativeWidget.tagName).toEqual("genericui:dockworkspace")
        expect((factory.createDockArea() as WebDockAreaImpl).nativeWidget.tagName).toEqual("genericui:dockarea")
        expect((factory.createDockGroup() as WebDockGroupImpl).nativeWidget.tagName).toEqual("genericui:dockgroup")
        expect((factory.createDockPanel() as WebDockPanelImpl).nativeWidget.tagName).toEqual("genericui:dockpanel")
        expect((factory.createDockWindow() as WebDockWindowImpl).nativeWidget.tagName).toEqual("genericui:panelwindow")
        expect((factory.createToolPalette() as WebToolPaletteImpl).nativeWidget.tagName).toEqual("genericui:toolpalette")

        // Layout, Surface, Tabs, Navigation, Action, Feedback, Overlay, Dialog, Lazy
        expect((factory.createContainer("container") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:container")
        expect((factory.createContainer("row") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:row")
        expect((factory.createContainer("col-md-6") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:col")
        expect((factory.createContainer("d-flex") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:flexbox")
        expect((factory.createContainer("card") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:card")
        expect((factory.createContainer("alert") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:alert")
        expect((factory.createContainer("modal") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:modal")
        expect((factory.createContainer("offcanvas") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:drawer")
        expect((factory.createContainer("offcanvas-bottom") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:bottomsheet")
        expect((factory.createContainer("titlebar") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:titlebar")
        expect((factory.createContainer("statusbar") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:statusbar")
        expect((factory.createContainer("mdi-container") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:mdicontainer")
        expect((factory.createContainer("mdi-desktop-surface") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:mdidesktop")
        expect((factory.createContainer("mdi-window") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:mdiwindow")

        // Standard semantic HTML container tags are preserved when passed explicitly
        expect((factory.createContainer("", "div") as WebContainerImpl).nativeWidget.tagName).toEqual("div")
        expect((factory.createContainer("", "header") as WebContainerImpl).nativeWidget.tagName).toEqual("header")
        expect((factory.createContainer("", "footer") as WebContainerImpl).nativeWidget.tagName).toEqual("footer")
        expect((factory.createContainer("", "main") as WebContainerImpl).nativeWidget.tagName).toEqual("main")
        expect((factory.createContainer("", "section") as WebContainerImpl).nativeWidget.tagName).toEqual("section")

        expect((factory.createScrollView() as WebScrollViewImpl).nativeWidget.tagName).toEqual("genericui:scrollview")
        expect((factory.createMarkdownView() as WebMarkdownViewImpl).nativeWidget.tagName).toEqual("genericui:markdownview")
        expect((factory.createDropdown() as WebDropdownImpl).nativeWidget.tagName).toEqual("genericui:dropdown")
        expect((factory.createContainer("collapse", "genericui:collapsiblepanel") as WebContainerImpl).nativeWidget.tagName).toEqual("genericui:collapsiblepanel")
        expect((factory.createTab(closable = false) as WebTabImpl).nativeWidget.tagName).toEqual("genericui:tab")
        expect((factory.createTab(closable = true) as WebTabImpl).nativeWidget.tagName).toEqual("genericui:closeabletab")
        expect((factory.createTabContainer() as WebTabContainerImpl).nativeWidget.tagName).toEqual("genericui:tabcontainer")
        expect((factory.createNavbar() as WebNavbarImpl).nativeWidget.tagName).toEqual("genericui:navbar")
        expect((factory.createBottomNavigationBar() as WebBottomNavigationBarImpl).nativeWidget.tagName).toEqual("genericui:bottomnavigationbar")
        expect((factory.createProgressBar() as WebProgressBarImpl).nativeWidget.tagName).toEqual("genericui:progressbar")
        expect((factory.createSpinner() as WebSpinnerImpl).nativeWidget.tagName).toEqual("genericui:spinner")
        expect((factory.createPopover() as WebPopoverImpl).nativeWidget.tagName).toEqual("genericui:popover")
        expect((factory.createDialogWindow() as WebDialogWindowImpl).nativeWidget.tagName).toEqual("genericui:dialogwindow")
        expect((factory.createLazyList() as WebLazyListImpl).nativeWidget.tagName).toEqual("genericui:lazylist")
        expect((factory.createLazyGrid() as WebLazyGridImpl).nativeWidget.tagName).toEqual("genericui:lazygrid")
        expect((factory.createTreeView() as WebTreeViewImpl).nativeWidget.tagName).toEqual("genericui:treeview")

        // Loader JS completely removes the splash div from the DOM after fade-out
        expect(WebWasmJsLoader.DEFAULT_LOADER_SCRIPT.contains("splash.remove()")).toBe(true)
        expect(WebWasmJsLoader.DEFAULT_LOADER_SCRIPT.contains("splash.parentNode.removeChild(splash)")).toBe(true)
        expect(WebWasmJsLoader.DEFAULT_LOADER_SCRIPT.contains("0x01, 0x03, 0x01, 0x5f, 0x00")).toBe(true)
        expect(WebWasmJsLoader.DEFAULT_LOADER_SCRIPT.contains("0x01, 0x04, 0x01, 0x5f, 0x00, 0x0b")).toBe(false)
        expect(WebWasmJsLoader.DEFAULT_LOADER_SCRIPT.contains("warnWasmUnsupported")).toBe(true)
        expect(WebWasmJsLoader.DEFAULT_LOADER_SCRIPT.contains("[GenericUI Loader] WebAssembly detected as not supported:")).toBe(true)

    }


    it("testLoaderPreloadsResourcesFallsBackToJsAndErrorStackIsSelectable") {

        val loader = WebWasmJsLoader.DEFAULT_LOADER_SCRIPT
        // Resources are always preloaded into the window global before Wasm/JS, regardless of manifest.webmanifest
        expect(loader.contains("__GENERICUI_PRELOADED_RESOURCES__")).toBe(true)
        expect(loader.contains("link[rel=\"resources\"]")).toBe(true)
        expect(loader.contains("buildHashedResourceUrl")).toBe(true)
        expect(loader.contains("./resources.json")).toBe(true)
        expect(loader.indexOf("return preloadAllResources(config)") < loader.indexOf("return loadWasmPrimaryWithFallback(config);")).toBe(true)
        // WebAssembly failures log silently to the console and show "Loading Fallback" while loading the JS bundle
        expect(loader.contains("\"Loading Fallback\"")).toBe(true)
        expect(loader.contains("logWasmFallbackErrorSilently(wasmErr);")).toBe(true)
        expect(loader.contains("return loadJsIrFallback(config, STATUS_LOADING_FALLBACK, wasmErr);")).toBe(true)
        // Verbose diagnostics: cause chains with stacktraces, HTTP status/URL context, WebAssembly call context, loader log
        expect(loader.contains("\"Caused by: \"")).toBe(true)
        expect(loader.contains("httpStatus: response.status")).toBe(true)
        expect(loader.contains("genericUiWasmContext")).toBe(true)
        expect(loader.contains("Loader log (most recent last):")).toBe(true)
        expect(loader.contains("Both the WebAssembly bundle and the JS fallback bundle failed to load")).toBe(true)
        expect(WebSplashConfig.STATUS_LOADING_FALLBACK in WebSplashConfig.ALLOWED_STATUS_MESSAGES).toBe(true)
        expect(WebSplashConfig.normalizeStatusText("loading fallback bundle")).toEqual(WebSplashConfig.STATUS_LOADING_FALLBACK)
        // Splash error stacktrace <pre> is text-selectable
        val html = WebHtmlTemplateEngine().renderIndexHtml(title = "Selectable")
        expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains("user-select: text !important")).toBe(true)
        expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains("#genericui-splash-error-stack")).toBe(true)
        expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains(".genericui-splash.genericui-splash-hidden")).toBe(true)
        // Splash markup carries no inline style="" attributes; all static styling lives in genericui.css
        val splashMarkup = html.substring(html.indexOf("id=\"genericui-splash\""), html.indexOf("<genericui:app>"))
        expect(splashMarkup.contains("style=\"")).toBe(false)
        expect(html.contains("<link id=\"genericui-css\" rel=\"stylesheet\" href=\"gui/genericui.css?")).toBe(true)

    }


    it("testAllThreeThemeModesInIndexHtmlAndAutoThemeDetectionInLoader") {

        val engine = WebHtmlTemplateEngine()

        val autoHtml = engine.renderIndexHtml(title = "Auto App", themeMode = ThemeMode.AUTO)
        expect(autoHtml.contains("<html lang=\"en\" xmlns:genericui=\"https://nexustools.com/ns/genericui\" data-bs-theme=\"auto\">")).toBe(true)

        val darkHtml = engine.renderIndexHtml(title = "Dark App", themeMode = ThemeMode.DARK)
        expect(darkHtml.contains("<html lang=\"en\" xmlns:genericui=\"https://nexustools.com/ns/genericui\" data-bs-theme=\"dark\">")).toBe(true)

        val lightHtml = engine.renderIndexHtml(title = "Light App", themeMode = ThemeMode.LIGHT)
        expect(lightHtml.contains("<html lang=\"en\" xmlns:genericui=\"https://nexustools.com/ns/genericui\" data-bs-theme=\"light\">")).toBe(true)

        val loader = WebWasmJsLoader.DEFAULT_LOADER_SCRIPT
        expect(loader.contains("document.documentElement.setAttribute('data-bs-theme', theme);")).toBe(true)
        expect(loader.contains("currentTheme === \"auto\"")).toBe(true)
        expect(loader.contains("matchMedia('(prefers-color-scheme: dark)').matches")).toBe(true)
        expect(loader.contains("isDarkMode ? 'Dark mode' : 'Light mode'")).toBe(true)
        expect(loader.contains("setTheme(isDarkMode ? 'dark' : 'light');")).toBe(true)
        expect(loader.indexOf("applyInitialBrowserTheme();") < loader.indexOf("var STATUS_INITIALIZING")).toBe(true)

    }


    it("testApplicationDrivenWebSplashLifecycleAndCustomStatusCallback") {

        val loader = WebWasmJsLoader.DEFAULT_LOADER_SCRIPT
        expect(loader.contains("function setStatus(statusText, bootstrapType)")).toBe(true)
        expect(loader.contains("function setProgress(percent, bootstrapType)")).toBe(true)
        expect(loader.contains("function setError(message, stackTrace, title)")).toBe(true)
        expect(loader.contains("setStatus: setStatus")).toBe(true)
        expect(loader.contains("setProgress: setProgress")).toBe(true)
        expect(loader.contains("setError: setError")).toBe(true)
        expect(loader.contains("function setApplicationStatus(statusText, percent)")).toBe(true)
        expect(loader.contains("setApplicationStatus: setApplicationStatus")).toBe(true)
        expect(loader.contains("if (!config.wasmJsUrl && !config.jsIrUrl)")).toBe(true)
        expect(loader.indexOf("state.wasmSupported = detectWasmSupport();") < loader.indexOf("return preloadAllResources(config)")).toBe(true)
        expect(loader.contains("state.totalBytes = state.resourceBytes + appBundleBytes;")).toBe(true)

        // 1. Default Application automatically finishes the splash screen once mainWindow is shown
        WebBrowserDomBridge.resetHeadlessSplashScreenState()
        val webFactory = WebNativeFactory()
        expect(webFactory.isSplashScreenSupported).toBe(true)
        val defaultApp = Application(com.nexustools.genericui.component.layout.Container(), "DefaultWebApp")
        defaultApp.run(webFactory)
        expect(defaultApp.isSplashScreenSupported).toBe(true)
        expect(WebBrowserDomBridge.isSplashScreenFinished).toBe(true)
        expect(WebBrowserDomBridge.lastSplashScreenStatus).toEqual(WebSplashConfig.STATUS_READY)
        expect(WebBrowserDomBridge.lastSplashScreenProgress).toEqual(100)

        // 2. Application overriding finishSplashScreen() keeps the splash screen visible with custom status/progress until super.finishSplashScreen() is invoked
        WebBrowserDomBridge.resetHeadlessSplashScreenState()
        var completeDeferredSplash: (() -> Unit)? = null
        val deferredApp = object : Application(com.nexustools.genericui.component.layout.Container(), "DeferredWebApp") {
            override fun finishSplashScreen() {
                setSplashScreenStatus("Initializing")
                setSplashScreenProgress(99, com.nexustools.genericui.enums.bootstrap.BootstrapType.INFO)
                completeDeferredSplash = {
                    super.finishSplashScreen()
                }
            }
        }
        deferredApp.run(WebNativeFactory())
        expect(WebBrowserDomBridge.isSplashScreenFinished).toBe(false)
        expect(WebBrowserDomBridge.lastSplashScreenStatus).toEqual("Initializing")
        expect(WebBrowserDomBridge.lastSplashScreenStatusType).toEqual(com.nexustools.genericui.enums.bootstrap.BootstrapType.NONE)
        expect(WebBrowserDomBridge.lastSplashScreenProgress).toEqual(99)
        expect(WebBrowserDomBridge.lastSplashScreenProgressType).toEqual(com.nexustools.genericui.enums.bootstrap.BootstrapType.INFO)

        // 3. Verify BootstrapType.DANGER status and setSplashScreenError state before finishing
        deferredApp.setSplashScreenStatus("Connection Failed", com.nexustools.genericui.enums.bootstrap.BootstrapType.DANGER)
        expect(WebBrowserDomBridge.lastSplashScreenStatus).toEqual("Connection Failed")
        expect(WebBrowserDomBridge.lastSplashScreenStatusType).toEqual(com.nexustools.genericui.enums.bootstrap.BootstrapType.DANGER)

        deferredApp.setSplashScreenError("Server unreachable", "at App.connect(App.kt:42)", "Connection Error")
        expect(WebBrowserDomBridge.lastSplashScreenErrorMessage).toEqual("Server unreachable")
        expect(WebBrowserDomBridge.lastSplashScreenErrorStack).toEqual("at App.connect(App.kt:42)")
        expect(WebBrowserDomBridge.lastSplashScreenErrorTitle).toEqual("Connection Error")

        val finishCallback = completeDeferredSplash
        expect(finishCallback).toBeNotNull(); if (finishCallback == null) throw AssertionError("Expected finishCallback to be non-null")
        finishCallback.invoke()
        expect(WebBrowserDomBridge.isSplashScreenFinished).toBe(true)
        expect(WebBrowserDomBridge.lastSplashScreenStatus).toEqual(WebSplashConfig.STATUS_READY)
        expect(WebBrowserDomBridge.lastSplashScreenProgress).toEqual(100)

    }
}
