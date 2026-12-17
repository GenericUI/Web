package com.nexustools.genericui.web

import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.image.ImageDecodeOptions
import com.nexustools.genericui.image.ImageEncodeOptions
import com.nexustools.genericui.image.ImageFormat
import com.nexustools.genericui.image.ImageSource
import com.nexustools.genericui.image.PixelFormat
import com.nexustools.genericui.res.DataUrlCodec
import com.nexustools.genericui.res.DrawableResource
import com.nexustools.genericui.res.Resources
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceType
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webZeroBakedIndividualResourceSuite: JestSuiteNode = jestSuite("WebZeroBakedIndividualResourceTest") {

    afterEach {
        WebBrowserDomBridge.clearPreloadedResources()
    }

    it("resolvesZeroBakedDrawableResourceFromPreloadedIndividualFileAndDecodesPng", timeoutMs = 10_000L) {
        WebBrowserDomBridge.clearPreloadedResources()

        val codec = WebBrowserImageCodecImpl()
        val srcBuffer = ImageBuffer(
            width = 4,
            height = 4,
            pixelFormat = PixelFormat.RGBA_8888
        ).apply {
            fill(RgbaColor(16, 185, 129, 1f))
        }
        val realPngBytes = codec.encode(srcBuffer, ImageEncodeOptions(format = ImageFormat.PNG))
            ?: throw AssertionError("Expected LibPngCodec to encode 4x4 RGBA buffer to PNG")

        val resId = ResourceID(
            id = ResourceType.DRAWABLE.buildNumericId(0x7F11),
            type = ResourceType.DRAWABLE,
            name = "test_icon",
            relativePath = "app/test_icon.png"
        )
        Resources.activeTable.registerDrawable(
            DrawableResource(
                resId = resId,
                format = "png"
            )
        )

        val registeredDrawable = Resources.activeTable.getDrawable(resId)
        expect(registeredDrawable).toBeNotNull()
        expect(registeredDrawable?.format).toEqual("png")

        try {
            WebBrowserDomBridge.registerPreloadedResource(
                key = "app/test_icon.png",
                mimeType = "image/png",
                bytes = realPngBytes
            )

            val resolver = WebResourceResolverImpl()

            val resolvedBytes = resolver.getRawBytes(resId)
            expect(resolvedBytes).toBeNotNull()
            expect(resolvedBytes).toEqual(realPngBytes)

            val resolvedDrawable = resolver.getDrawable(resId)
            expect(resolvedDrawable).toBeNotNull()
            expect(resolvedDrawable?.format).toEqual("png")

            val resolvedUrl = resolver.resolveUrl(resId)
            expect(resolvedUrl.startsWith("data:image/png;base64,")).toBe(true)
            expect(DataUrlCodec.decodeBytes(resolvedUrl)).toEqual(realPngBytes)

            val decodedBuffer = codec.decode(ImageSource.fromResource(resId), ImageDecodeOptions())
            expect(decodedBuffer).toBeNotNull()
            expect(decodedBuffer?.width).toEqual(4)
            expect(decodedBuffer?.height).toEqual(4)
            expect(decodedBuffer?.getPixel(0, 0)).toEqual(RgbaColor(16, 185, 129, 1f))
        } finally {
            WebBrowserDomBridge.clearPreloadedResources()
            codec.dispose()
        }
    }

    it("rejectsTraversalAndNonRelativeUrisInNodeStagedResourceReader", timeoutMs = 10_000L) {
        expect(WebBrowserDomBridge.readNodeStagedResourceBytes("")).toBeNull()
        expect(WebBrowserDomBridge.readNodeStagedResourceBytes("   ")).toBeNull()
        expect(WebBrowserDomBridge.readNodeStagedResourceBytes("../outside.png")).toBeNull()
        expect(WebBrowserDomBridge.readNodeStagedResourceBytes("app/../../secret.txt")).toBeNull()
        expect(WebBrowserDomBridge.readNodeStagedResourceBytes("https://example.com/icon.png")).toBeNull()
        expect(WebBrowserDomBridge.readNodeStagedResourceBytes("data:image/png;base64,AA==")).toBeNull()
    }

    it("resolvesPreloadedUrlsAndMaskIconsWithoutDataUrlEncoding", timeoutMs = 10_000L) {
        WebBrowserDomBridge.clearPreloadedResources()
        WebStyleSheetManager.clear()

        val svgIconId = ResourceID(
            id = ResourceType.DRAWABLE.buildNumericId(0x7F21),
            type = ResourceType.DRAWABLE,
            name = "ic_play_test",
            relativePath = "drawable/ic_play_test.svg"
        )
        val pngBannerId = ResourceID(
            id = ResourceType.DRAWABLE.buildNumericId(0x7F22),
            type = ResourceType.DRAWABLE,
            name = "banner_test",
            relativePath = "drawable/banner_test.png"
        )
        val cssResId = ResourceID(
            id = ResourceType.STYLE.buildNumericId(0x7F23),
            type = ResourceType.STYLE,
            name = "overlay_test_style",
            relativePath = "styles/overlay_test_style.css"
        )
        Resources.activeTable.registerDrawable(DrawableResource(resId = svgIconId, format = "svg"))
        Resources.activeTable.registerDrawable(DrawableResource(resId = pngBannerId, format = "png"))

        try {
            val hashedSvgUrl = "app/drawable/ic_play_test.svg?deadbeef"
            val hashedPngUrl = "app/drawable/banner_test.png?cafebabe"
            val hashedCssUrl = "app/styles/overlay_test_style.css?12345678"

            WebBrowserDomBridge.registerPreloadedResourceUrl(
                key = "app/drawable/ic_play_test.svg",
                url = hashedSvgUrl,
                mimeType = "image/svg+xml",
                kind = "image",
                loaded = true,
                naturalWidth = 24,
                naturalHeight = 24
            )
            WebBrowserDomBridge.registerPreloadedResourceUrl(
                key = "app/drawable/banner_test.png",
                url = hashedPngUrl,
                mimeType = "image/png",
                kind = "image",
                loaded = true,
                naturalWidth = 320,
                naturalHeight = 180
            )
            WebBrowserDomBridge.registerPreloadedResourceUrl(
                key = "app/styles/overlay_test_style.css",
                url = hashedCssUrl,
                mimeType = "text/css",
                kind = "style",
                loaded = true
            )

            val resolver = WebResourceResolverImpl()
            expect(resolver.resolveUrl(svgIconId)).toEqual(hashedSvgUrl)
            expect(resolver.resolveUrl(pngBannerId)).toEqual(hashedPngUrl)

            // Preloaded ready image sets src synchronously and skips placeholder loading
            val img = WebImageImpl()
            var loadCount = 0
            img.setOnLoad { loadCount++ }
            img.setSourceResource(pngBannerId)
            expect(img.isLoading()).toBe(false)
            expect(img.nativeWidget.getAttribute("src")).toEqual(hashedPngUrl)
            expect(img.nativeWidget.getAttribute("data-load-state")).toEqual("loaded")
            expect(img.nativeWidget.getAttribute("data-natural-width")).toEqual("320")
            expect(loadCount).toEqual(1)
            img.dispose()

            // Button SVG tinted uses .genericui-icon-mask; untinted falls back to <img>
            val btn = WebButtonImpl()
            btn.setIconResource(svgIconId)
            val tintedBtnHtml = btn.nativeWidget.toOuterHtml()
            expect(tintedBtnHtml.contains("genericui-icon-mask")).toBe(true)
            expect(tintedBtnHtml.contains(hashedSvgUrl)).toBe(true)
            btn.setTintImageToTheme(false)
            val untintedBtnHtml = btn.nativeWidget.toOuterHtml()
            expect(untintedBtnHtml.contains("<img")).toBe(true)
            expect(untintedBtnHtml.contains(hashedSvgUrl)).toBe(true)

            // Inline SVG sanitization strips <script>, on* handlers, <foreignObject>, and javascript: URLs
            btn.setTintImageToTheme(true)
            btn.setIcon(
                "<svg viewBox=\"0 0 24 24\" onload=\"alert(1)\"><script>alert(2)</script><foreignObject><div>bad</div></foreignObject><a href=\"javascript:alert(3)\"><path d=\"M0 0h24v24H0z\" fill=\"#000000\" onclick=\"alert(4)\"/></a></svg>"
            )
            val sanitizedBtnHtml = btn.nativeWidget.toOuterHtml()
            expect(sanitizedBtnHtml.contains("<svg")).toBe(true)
            expect(sanitizedBtnHtml.contains("<script")).toBe(false)
            expect(sanitizedBtnHtml.contains("foreignObject")).toBe(false)
            expect(sanitizedBtnHtml.contains("onload")).toBe(false)
            expect(sanitizedBtnHtml.contains("onclick")).toBe(false)
            expect(sanitizedBtnHtml.contains("javascript:")).toBe(false)
            expect(sanitizedBtnHtml.contains("currentColor")).toBe(true)
            btn.dispose()

            // Tab SVG tinted uses .gui-tab-icon.genericui-icon-mask; external URLs stay untouched in lookup keys
            val tab = WebTabImpl()
            tab.setIconResourceNative(svgIconId)
            expect(tab.buttonElement.toOuterHtml().contains("genericui-icon-mask")).toBe(true)
            tab.dispose()

            // External URL lookup key expansion never strips external URLs to bare filenames
            val extKeys = expandPreloadedResourceLookupKeys("https://cdn.example.com/posters/cover.jpg")
            expect(extKeys).toEqual(listOf("https://cdn.example.com/posters/cover.jpg"))

            // Stylesheet manager reuses preloaded external CSS link instead of generating data: URL
            expect(WebStyleSheetManager.resolveCssHref(cssResId)).toEqual(hashedCssUrl)
            val linkEl = WebStyleSheetManager.addStyleSheet(cssResId)
            expect(linkEl?.getAttribute("href")).toEqual(hashedCssUrl)
        } finally {
            WebStyleSheetManager.clear()
            WebBrowserDomBridge.clearPreloadedResources()
        }
    }
}
