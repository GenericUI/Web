package com.nexustools.genericui.web

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.content.ImageView
import com.nexustools.genericui.component.document.BookContainer
import com.nexustools.genericui.component.media.Image
import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.core.NativeFactory
import com.nexustools.genericui.enums.document.PrintPageOrientation
import com.nexustools.genericui.enums.document.PrintPageSize
import com.nexustools.genericui.geometry.Size
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.image.ImageLoader
import com.nexustools.genericui.res.DataUrlCodec
import com.nexustools.genericui.resources.ResourceType
import com.nexustools.genericui.res.Resources
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceResolver
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.StyleSheetRegistry
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webPreloadedResourcesAndDataUrlSuite: JestSuiteNode = jestSuite("WebPreloadedResourcesAndDataUrlTest") {
    var savedFactory: NativeFactory? = null
    var savedApp: WebApplicationImpl? = null

    beforeEach {
        savedFactory = GenericUI.activeFactory
        savedApp = WebApplicationImpl.activeApplication
        WebStyleSheetManager.clear()
        StyleSheetRegistry.clear()
        WebBrowserDomBridge.clearPreloadedResources()
    }

    afterEach {
        Application.current?.dispose()
        val currentWebApp = WebApplicationImpl.activeApplication
        if (currentWebApp !== savedApp) {
            currentWebApp?.dispose()
        }
        WebStyleSheetManager.clear()
        StyleSheetRegistry.clear()
        WebBrowserDomBridge.clearPreloadedResources()
        GenericUI.activeFactory = savedFactory
        WebApplicationImpl.activeApplication = savedApp
    }

    it("testDataUrlCodecRoundTripsBinaryAndUtf8CssAndSvgPayloads") {

        val pngBytes = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
        )
        val encodedPng = DataUrlCodec.encodeBytes(pngBytes, "image/png")
        expect(DataUrlCodec.isDataUrl(encodedPng)).toBe(true)
        expect(encodedPng.startsWith("data:image/png;base64,")).toBe(true)
        expect(DataUrlCodec.extractMimeType(encodedPng)).toEqual("image/png")
        val decodedPng = DataUrlCodec.decodeBytes(encodedPng)
        expect(decodedPng).toBeNotNull(); if (decodedPng == null) throw AssertionError("Expected decodedPng to be non-null")
        expect(decodedPng).toEqual(pngBytes)

        val cssText = ".studio-card { background-color: #1e293b; color: #f8fafc; border-radius: 12px; }"
        val encodedCss = DataUrlCodec.encodeUtf8Text(cssText, "text/css")
        expect(DataUrlCodec.isDataUrl(encodedCss)).toBe(true)
        expect(encodedCss.startsWith("data:text/css;base64,")).toBe(true)
        expect(DataUrlCodec.extractMimeType(encodedCss)).toEqual("text/css")
        expect(DataUrlCodec.decodeUtf8Text(encodedCss)).toEqual(cssText)

        val svgText = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10"/></svg>"""
        val encodedSvg = DataUrlCodec.encodeUtf8Text(svgText, "image/svg+xml")
        expect(encodedSvg.startsWith("data:image/svg+xml;base64,")).toBe(true)
        expect(DataUrlCodec.extractMimeType(encodedSvg)).toEqual("image/svg+xml")
        expect(DataUrlCodec.decodeUtf8Text(encodedSvg)).toEqual(svgText)

        expect(DataUrlCodec.guessMimeType("styles/app.css")).toEqual("text/css")
        expect(DataUrlCodec.guessMimeType("styles/theme.scss")).toEqual("text/css")
        expect(DataUrlCodec.guessMimeType("assets/drawable/logo.png")).toEqual("image/png")
        expect(DataUrlCodec.guessMimeType("photo.jpg")).toEqual("image/jpeg")
        expect(DataUrlCodec.guessMimeType("photo.jpeg")).toEqual("image/jpeg")
        expect(DataUrlCodec.guessMimeType("anim.gif")).toEqual("image/gif")
        expect(DataUrlCodec.guessMimeType("hero.webp")).toEqual("image/webp")
        expect(DataUrlCodec.guessMimeType("icon.svg")).toEqual("image/svg+xml")
        expect(DataUrlCodec.guessMimeType("favicon.ico")).toEqual("image/x-icon")
        expect(DataUrlCodec.guessMimeType("inter.woff2")).toEqual("font/woff2")
        expect(DataUrlCodec.guessMimeType("inter.woff")).toEqual("font/woff")
        expect(DataUrlCodec.guessMimeType("inter.ttf")).toEqual("font/ttf")
        expect(DataUrlCodec.guessMimeType("inter.otf")).toEqual("font/otf")
        expect(DataUrlCodec.guessMimeType("config.json")).toEqual("application/json")
        expect(DataUrlCodec.guessMimeType("layout.xml")).toEqual("application/xml")
        expect(DataUrlCodec.guessMimeType("readme.txt")).toEqual("text/plain")
        expect(DataUrlCodec.guessMimeType("click.mp3")).toEqual("audio/mpeg")
        expect(DataUrlCodec.guessMimeType("tone.wav")).toEqual("audio/wav")
        expect(DataUrlCodec.guessMimeType("music.ogg")).toEqual("audio/ogg")
        expect(DataUrlCodec.guessMimeType("intro.mp4")).toEqual("video/mp4")
        expect(DataUrlCodec.guessMimeType("clip.webm")).toEqual("video/webm")

        expect(DataUrlCodec.guessMimeType("app_theme", "style")).toEqual("text/css")
        expect(DataUrlCodec.guessMimeType("ic_brush", "drawable")).toEqual("image/png")
        expect(DataUrlCodec.guessMimeType("blob_data", "raw")).toEqual("application/octet-stream")

    }


    it("testLoaderShortStatusMessagesAndResourcePreloadPipeline") {

        expect(WebWasmJsLoader.ALLOWED_STATUS_MESSAGES).toEqual(listOf("Initializing", "Loading Resources", "Loading Application", "Loading Fallback", "Error", "Ready"))
        expect(WebSplashConfig().statusText).toEqual("Initializing")
        expect(WebSplashConfig.normalizeStatusText("Detecting WebAssembly support...")).toEqual("Initializing")
        expect(WebSplashConfig.normalizeStatusText("Preloading application resources...")).toEqual("Loading Resources")
        expect(WebSplashConfig.normalizeStatusText("Downloading WebAssembly binary")).toEqual("Loading Application")
        expect(WebSplashConfig.normalizeStatusText("Failed to load application")).toEqual("Error")
        expect(WebSplashConfig.normalizeStatusText("Complete")).toEqual("Ready")

        val script = WebWasmJsLoader.DEFAULT_LOADER_SCRIPT
        expect(script.contains("\"Initializing\"")).toBe(true)
        expect(script.contains("\"Loading Resources\"")).toBe(true)
        expect(script.contains("\"Loading Application\"")).toBe(true)
        expect(script.contains("\"Error\"")).toBe(true)
        expect(script.contains("\"Ready\"")).toBe(true)
        expect(script.contains("__GENERICUI_RESOURCE_MANIFEST__")).toBe(true)
        expect(script.contains("__GENERICUI_PRELOADED_RESOURCES__")).toBe(true)
        expect(script.contains("./resources.json")).toBe(true)
        expect(script.contains("preloadAllResources")).toBe(true)
        expect(script.contains("Downloading JS application bundle")).toBe(false)
        expect(script.contains("Detecting WebAssembly support...")).toBe(false)

    }


    it("testPreloadedResourceIdStylesheetAndDrawableImageDataUrlResolution") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        val app = factory.createApplication() as WebApplicationImpl
        WebStyleSheetManager.clear(app.nativeApplication)
        WebBrowserDomBridge.clearPreloadedResources()

        val styleResId = ResourceID(
            id = ResourceType.STYLE.buildNumericId(1),
            type = ResourceType.STYLE,
            name = "studio_dark_theme",
            relativePath = "styles/studio_dark_theme.scss"
        )
        val cssPayload = ".accent-btn { background-color: #2563eb; color: #ffffff; border-radius: 8px; }"
        WebBrowserDomBridge.registerPreloadedResource(
            key = styleResId.canonicalRelativePath,
            mimeType = "text/css",
            bytes = cssPayload.encodeToByteArray(),
            text = cssPayload
        )

        val resolver = WebResourceResolverImpl()
        val resolvedStyleUrl = resolver.resolveUrl(styleResId)
        expect(resolvedStyleUrl.startsWith("data:text/css;base64,")).toBe(true)
        expect(DataUrlCodec.decodeUtf8Text(resolvedStyleUrl)).toEqual(cssPayload)
        expect(resolver.getText(styleResId)).toEqual(cssPayload)

        // Add stylesheet via ResourceID in WebStyleSheetManager -> attaches <link rel="stylesheet" href="data:text/css;base64,...">
        val linkEl = WebStyleSheetManager.addStyleSheet(styleResId, app.nativeApplication)
        expect(linkEl).toBeNotNull(); if (linkEl == null) throw AssertionError("Expected linkEl to be non-null")
        expect(linkEl.getAttribute("rel")).toEqual("stylesheet")
        val href = linkEl.getAttribute("href").orEmpty()
        expect(href.startsWith("data:text/css;base64,")).toBe(true)
        expect(DataUrlCodec.decodeUtf8Text(href)).toEqual(cssPayload)

        // Verify CSS rules were parsed for ComputedStyle resolution
        val window = Window("Styled Window")
        val btn = Button("Accent")
        btn.addClass("accent-btn")
        window.addChild(btn)
        val computed = WebStyleSheetManager.resolveComputedStyle(styleResId, btn)
        expect(computed.backgroundColor).toEqual(RgbaColor.fromHex("#2563eb"))
        expect(computed.textColor).toEqual(RgbaColor.fromHex("#ffffff"))
        expect(computed.borderRadius?.topLeft).toEqual(com.nexustools.genericui.style.css.CssLength.px(8f))
        expect(StyleSheetRegistry.resolveByResourceId(styleResId)).toBeNotNull()
        expect(Resources.getStyleSheet(styleResId)).toBeNotNull()

        // Register a preloaded PNG drawable resource and verify Image(ResourceID) sets img.src to data:image/png;base64,...
        val logoResId = ResourceID(
            id = ResourceType.DRAWABLE.buildNumericId(2),
            type = ResourceType.DRAWABLE,
            name = "ic_studio_logo",
            relativePath = "drawable/ic_studio_logo.png"
        )
        val fakePngBytes = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x01, 0x02, 0x03, 0x04
        )
        WebBrowserDomBridge.registerPreloadedResource(
            key = logoResId.canonicalRelativePath,
            mimeType = "image/png",
            bytes = fakePngBytes
        )

        val resolvedLogoUrl = ResourceResolver.getUrl(logoResId)
        expect(resolvedLogoUrl.startsWith("data:image/png;base64,")).toBe(true)
        expect(DataUrlCodec.decodeBytes(resolvedLogoUrl)).toEqual(fakePngBytes)
        expect(resolver.getRawBytes(logoResId)).toEqual(fakePngBytes)
        val drawable = resolver.getDrawable(logoResId)
        expect(drawable).toBeNotNull(); if (drawable == null) throw AssertionError("Expected drawable to be non-null")
        expect(drawable.format).toEqual("png")

        val imageComponent = Image(logoResId)
        window.addChild(imageComponent)
        window.show(factory)

        val webImage = imageComponent.nativeImpl as WebImageImpl
        val imgSrc = webImage.nativeWidget.getAttribute("src").orEmpty()
        expect(imgSrc.startsWith("data:image/png;base64,")).toBe(true)
        expect(DataUrlCodec.decodeBytes(imgSrc)).toEqual(fakePngBytes)
        window.dispose()
        app.dispose()

    }


    it("testWebImageSetImageBufferAndBookContainerIframePreview") {

                val factory = WebNativeFactory()
                GenericUI.activeFactory = factory
                val app = factory.createApplication() as WebApplicationImpl

                // 1. Direct WebImageImpl.setImageBuffer(buffer)
                val rawWebImage = factory.createImage() as WebImageImpl
                var loadCallCount = 0
                rawWebImage.setOnLoad { loadCallCount++ }

                val buffer = ImageBuffer(width = 12, height = 8).apply {
                    fill(RgbaColor(37, 99, 235, 1f))
                }
                rawWebImage.setImageBuffer(buffer)

                expect(loadCallCount).toEqual(1)
                expect(rawWebImage.isLoading()).toBe(false)
                expect(rawWebImage.nativeWidget.getAttribute("data-genericui-loading")).toBeNull()
                expect(rawWebImage.nativeWidget.getAttribute("data-genericui-placeholder-active")).toBeNull()
                expect(rawWebImage.nativeWidget.getAttribute("data-load-state")).toEqual("loaded")
                expect(rawWebImage.nativeWidget.getAttribute("data-natural-width")).toEqual("12")
                expect(rawWebImage.nativeWidget.getAttribute("data-natural-height")).toEqual("8")

                val directSrc = rawWebImage.nativeWidget.getAttribute("src").orEmpty()
                expect(directSrc.startsWith("data:image/png;base64,")).toBe(true)
                val memoryUri = rawWebImage.getSourceUrl().orEmpty()
                expect(memoryUri.startsWith("memory://imagebuffer/12x8@")).toBe(true)
                expect(ImageLoader.resolveMemoryBuffer(memoryUri)).toEqual(buffer)

                // Clearing buffer removes attributes cleanly
                rawWebImage.setImageBuffer(null)
                expect(rawWebImage.getSourceUrl()).toEqual("")
                expect(rawWebImage.nativeWidget.getAttribute("src")).toBeNull()
                expect(rawWebImage.nativeWidget.getAttribute("data-load-state")).toBeNull()
                expect(rawWebImage.nativeWidget.getAttribute("data-natural-width")).toBeNull()
                expect(rawWebImage.nativeWidget.getAttribute("data-natural-height")).toBeNull()

                // Setting sourceUrl to a registered memory:// URI resolves directly via setImageBuffer
                ImageLoader.registerMemoryBuffer(memoryUri, buffer)
                rawWebImage.setSourceUrl(memoryUri)
                expect(rawWebImage.nativeWidget.getAttribute("src").orEmpty().startsWith("data:image/png;base64,")).toBe(true)
                expect(rawWebImage.nativeWidget.getAttribute("data-load-state")).toEqual("loaded")

                // 2. ImageView.setImageBuffer(buffer) + BookContainer + BookPage on :web
                val window = Window("Book Print Preview Test")
                val book = BookContainer(
                    pageSize = PrintPageSize.A4,
                    orientation = PrintPageOrientation.PORTRAIT,
                    marginMm = 10f,
                    documentTitle = "Sample Printable Book"
                )
                val pageImageView = ImageView()
                pageImageView.style.width = com.nexustools.genericui.style.css.CssLength.percent(100f)
                pageImageView.style.height = com.nexustools.genericui.style.css.CssLength.AUTO
                pageImageView.setImageBuffer(buffer)
                val unstyledImageView = ImageView()
                unstyledImageView.setImageBuffer(buffer)
                val page1 = book.addPage("Page 1") {
                    addChild(pageImageView)
                    addChild(unstyledImageView)
                }
                window.addChild(book)
                window.show(factory)

                val webPageImage = pageImageView.nativeImpl as WebImageImpl
                val pageImgSrc = webPageImage.nativeWidget.getAttribute("src").orEmpty()
                expect(pageImgSrc.startsWith("data:image/png;base64,")).toBe(true)
                expect(webPageImage.nativeWidget.getAttribute("data-load-state")).toEqual("loaded")
                expect(webPageImage.nativeWidget.getAttribute("data-natural-width")).toEqual("12")
                expect(webPageImage.nativeWidget.getAttribute("data-natural-height")).toEqual("8")

                // Verify explicit ComponentStyle width/height ("100%" / "auto") is preserved across setImageBuffer
                expect(webPageImage.nativeWidget.getStyle("width")).toEqual("100%")
                expect(webPageImage.nativeWidget.getStyle("height")).toEqual("auto")

                // Verify ImageView without explicit ComponentStyle width/height updates cleanly via style and clears on null
                val webUnstyledImage = unstyledImageView.nativeImpl as WebImageImpl
                expect(webUnstyledImage.nativeWidget.getStyle("width")).toEqual("12px")
                expect(webUnstyledImage.nativeWidget.getStyle("height")).toEqual("8px")
                unstyledImageView.style.width = com.nexustools.genericui.style.css.CssLength.px(2480f)
                unstyledImageView.style.height = com.nexustools.genericui.style.css.CssLength.px(3508f)
                expect(webUnstyledImage.nativeWidget.getStyle("width")).toEqual("2480px")
                expect(webUnstyledImage.nativeWidget.getStyle("height")).toEqual("3508px")
                unstyledImageView.style.width = null
                unstyledImageView.style.height = null
                expect(webUnstyledImage.nativeWidget.getStyle("width")).toBeNull()
                expect(webUnstyledImage.nativeWidget.getStyle("height")).toBeNull()

                val webBook = book.nativeImpl as WebBookContainerImpl
                val iframeCss = webBook.nativeWidget.getAttribute("data-iframe-css").orEmpty()
                expect(iframeCss.contains(
                        """.book-page img {
    max-width: 100% !important;
    width: 100% !important;
    height: auto !important;
    display: block !important;
}"""
                    )).toBe(true)
                expect(iframeCss.contains(
                        """    .book-page img {
        max-height: 100vh !important;
        object-fit: contain !important;
    }"""
                    )).toBe(true)
                expect(iframeCss.contains("overflow-y: auto !important;")).toBe(true)
                expect(iframeCss.contains("height: auto !important;")).toBe(true)
                expect(iframeCss.contains("width: 210.0mm;") || iframeCss.contains("width: 210mm;")).toBe(true)
                expect(iframeCss.contains("min-height: 297.0mm;") || iframeCss.contains("min-height: 297mm;")).toBe(true)
                expect(iframeCss.contains("@media print")).toBe(true)
                expect(iframeCss.contains("overflow: visible !important;")).toBe(true)
                expect(iframeCss.contains("page-break-after: always !important;")).toBe(true)
                expect(iframeCss.contains("break-after: page !important;")).toBe(true)

                // Verify BookContainer starts with zero stylesheets even when WebStyleSheetManager has host app stylesheets
                WebStyleSheetManager.addStyleSheet("styles/host_shell.css")
                expect(WebStyleSheetManager.hasStyleSheet("styles/host_shell.css")).toBe(true)
                expect(webBook.getBookStyleSheetHrefs().isEmpty()).toBe(true)
                expect(webBook.nativeWidget.getAttribute("data-book-stylesheets").orEmpty()).toEqual("")

                // Adding a preloaded ResourceID stylesheet to BookContainer resolves to data:text/css;base64,... on the book iframe
                // WITHOUT mounting the book stylesheet in the host document.head (WebStyleSheetManager.getActiveStyleSheetHrefs())
                val bookStyleResId = ResourceID(
                    id = ResourceType.STYLE.buildNumericId(42),
                    type = ResourceType.STYLE,
                    name = "book_print_theme",
                    relativePath = "styles/book_print_theme.scss"
                )
                val bookCssPayload = ".book-page h1 { color: #1e3a8a; font-family: Georgia, serif; }"
                WebBrowserDomBridge.registerPreloadedResource(
                    key = bookStyleResId.canonicalRelativePath,
                    mimeType = "text/css",
                    bytes = bookCssPayload.encodeToByteArray(),
                    text = bookCssPayload
                )
                val hostHrefsBefore = WebStyleSheetManager.getActiveStyleSheetHrefs().toSet()
                book.addStyleSheet(bookStyleResId)

                expect(book.hasStyleSheet(bookStyleResId)).toBe(true)
                val bookHrefs = webBook.getBookStyleSheetHrefs()
                expect(bookHrefs.size).toEqual(1)
                expect(bookHrefs[0].startsWith("data:text/css;base64,")).toBe(true)
                expect(DataUrlCodec.decodeUtf8Text(bookHrefs[0])).toEqual(bookCssPayload)
                expect(webBook.nativeWidget.getAttribute("data-book-stylesheets")).toEqual(bookHrefs[0])
                expect(WebStyleSheetManager.getActiveStyleSheetHrefs().toSet()).toEqual(hostHrefsBefore)

                // Calling syncIframeDocument without styleSheetHrefs (null) preserves existing data-book-stylesheets
                WebPrintIframeBridge.syncIframeDocument(
                    iframeElement = webBook.nativeWidget,
                    documentTitle = "Sample Printable Book",
                    pageSize = PrintPageSize.A4,
                    orientation = PrintPageOrientation.PORTRAIT,
                    marginMm = 10f
                )
                expect(webBook.nativeWidget.getAttribute("data-book-stylesheets")).toEqual(bookHrefs[0])

                // Removing the stylesheet from BookContainer clears it from webBook
                expect(book.removeStyleSheet(bookStyleResId)).toBe(true)
                expect(book.hasStyleSheet(bookStyleResId)).toBe(false)
                expect(webBook.getBookStyleSheetHrefs().isEmpty()).toBe(true)
                expect(webBook.nativeWidget.getAttribute("data-book-stylesheets").orEmpty()).toEqual("")

                expect(webBook.nativeWidget.children.size).toEqual(1)
                val pageDom = (page1.nativeImpl as WebBaseNativeImpl).nativeWidget
                expect(webBook.nativeWidget.children.first()).toEqual(pageDom)
                expect(pageDom.children.contains(webPageImage.nativeWidget)).toBe(true)
                window.dispose()
                app.dispose()

    }

    it("testWebResourceResolverRegistersLoadingPlaceholderWithoutFilenameAliasAndExposesBrowserPeerHelper", timeoutMs = 10_000L) {
        WebBrowserDomBridge.clearPreloadedResources()
        val resolver = WebResourceResolverImpl()
        val expectedLoadingPath = Resources.LOADING_IMAGE.canonicalRelativePath
        expect(resolver.resolveUrl(Resources.LOADING_IMAGE)).toEqual(expectedLoadingPath)

        val hashedLoadingUrl = "$expectedLoadingPath?abc123"
        WebBrowserDomBridge.registerPreloadedResourceUrl(
            key = expectedLoadingPath,
            url = hashedLoadingUrl,
            mimeType = "image/svg+xml",
            kind = "image",
            loaded = true
        )
        expect(resolver.resolveUrl(Resources.LOADING_IMAGE)).toEqual(hashedLoadingUrl)
        expect(WebBrowserDomBridge.getPreloadedImageUrl(expectedLoadingPath)).toEqual(hashedLoadingUrl)

        val img = WebImageImpl()
        img.setPlaceholderUrl(ImageLoader.DEFAULT_PLACEHOLDER_URI)
        expect(img.getPlaceholderUrl()).toEqual(hashedLoadingUrl)

        // Legacy raw filename without res:// scheme is NOT rewritten to DEFAULT_LOADING_SVG
        img.setPlaceholderUrl("custom-relative.svg")
        expect(img.getPlaceholderUrl()).toEqual("custom-relative.svg")

        val domEl = img.nativeWidget
        expect(WebBrowserDomBridge.unwrapBrowserElement(domEl) === domEl.nativeBrowserPeer).toBe(true)
        val peered = WebBrowserDomBridge.withBrowserPeer(domEl) { peer ->
            peer === domEl.nativeBrowserPeer
        }
        expect(peered).toBe(true)
        img.dispose()
    }
}
