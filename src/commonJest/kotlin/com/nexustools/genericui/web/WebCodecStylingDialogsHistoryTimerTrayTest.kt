package com.nexustools.genericui.web

import com.nexustools.genericui.component.dialog.FileBrowserCallback
import com.nexustools.genericui.component.dialog.FileBrowserRequest
import com.nexustools.genericui.component.dialog.FileTypeFilter
import com.nexustools.genericui.component.dialog.SelectedFile
import com.nexustools.genericui.component.fragment.FragmentBundle
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.css.CssBorderStyle
import com.nexustools.genericui.enums.dialog.FileBrowserMode
import com.nexustools.genericui.exception.SystemTrayUnsupportedException
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.image.ImageDecodeOptions
import com.nexustools.genericui.image.ImageEncodeOptions
import com.nexustools.genericui.image.ImageFormat
import com.nexustools.genericui.image.ImageSource
import com.nexustools.genericui.image.PixelFormat
import com.nexustools.genericui.res.DataUrlCodec
import com.nexustools.genericui.resources.ResourceID
import com.nexustools.genericui.resources.ResourceType
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.CssEdgeLengths
import com.nexustools.genericui.style.css.CssFilter
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.style.css.StyledVisualSpec
import com.nexustools.genericui.style.gradient.Gradient.GradientStop
import com.nexustools.genericui.style.gradient.Gradient.LinearGradient
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webCodecStylingDialogsHistoryTimerTraySuite: JestSuiteNode = jestSuite("WebCodecStylingDialogsHistoryTimerTrayTest") {

    afterEach {
        WebBrowserDomBridge.deferSimulatedImageLoads = false
        WebBrowserDomBridge.completePendingImageLoads()
        WebBrowserDomBridge.clearPreloadedResources()
        WebBrowserDomBridge.setAppBadgeHandlerForTests(null)
    }

    it("webBrowserImageCodecProbesDecodesEncodesAndHandlesAsyncHtmlImageLoads") {
        val codec = WebBrowserImageCodecImpl()
        expect(codec.codecBackendName).toEqual("web-browser-html-image-element")
        expect(codec.usesBrowserManagedImageLoading).toBe(true)
        expect(codec.isDisposed).toBe(false)

        // Create real 2x2 RGBA buffer and encode as PNG, JPEG, and RAW_RGBA
        val srcBuf = ImageBuffer(
            width = 2,
            height = 2,
            pixelFormat = PixelFormat.RGBA_8888,
            bytes = byteArrayOf(
                255.toByte(), 0, 0, 255.toByte(),
                0, 255.toByte(), 0, 255.toByte(),
                0, 0, 255.toByte(), 255.toByte(),
                255.toByte(), 255.toByte(), 0, 255.toByte()
            )
        )
        val pngBytes = codec.encode(srcBuf, ImageEncodeOptions(format = ImageFormat.PNG))
        expect(pngBytes).toBeNotNull(); if (pngBytes == null) throw AssertionError("Expected encoded PNG bytes")
        val jpegBytes = codec.encode(srcBuf, ImageEncodeOptions(format = ImageFormat.JPEG, quality = 85))
        expect(jpegBytes).toBeNotNull(); if (jpegBytes == null) throw AssertionError("Expected encoded JPEG bytes")
        val rawBytes = codec.encode(srcBuf, ImageEncodeOptions(format = ImageFormat.RAW_RGBA))
        expect(rawBytes?.size).toEqual(16)
        expect(codec.encode(srcBuf, ImageEncodeOptions(format = ImageFormat.GIF))).toBeNull()

        // probeMetadata & decode for memoryBuffer, PNG bytes, JPEG bytes, DataURL, and preloaded resource
        val memMeta = codec.probeMetadata(ImageSource.fromBuffer(srcBuf))
        expect(memMeta?.width).toEqual(2)
        expect(memMeta?.height).toEqual(2)
        expect(memMeta?.format).toEqual(ImageFormat.RAW_RGBA)
        expect(codec.decode(ImageSource.fromBuffer(srcBuf), ImageDecodeOptions())?.width).toEqual(2)

        val pngMeta = codec.probeMetadata(ImageSource.fromBytes(pngBytes))
        expect(pngMeta?.width).toEqual(2)
        expect(pngMeta?.height).toEqual(2)
        expect(pngMeta?.format).toEqual(ImageFormat.PNG)
        expect(codec.decode(ImageSource.fromBytes(pngBytes), ImageDecodeOptions())?.width).toEqual(2)

        val jpegMeta = codec.probeMetadata(ImageSource.fromBytes(jpegBytes))
        expect(jpegMeta?.format).toEqual(ImageFormat.JPEG)
        expect(codec.decode(ImageSource.fromBytes(jpegBytes), ImageDecodeOptions())?.width).toEqual(2)

        val pngDataUrl = DataUrlCodec.encodeBytes(pngBytes, "image/png")
        expect(codec.probeMetadata(ImageSource.fromUrl(pngDataUrl))?.format).toEqual(ImageFormat.PNG)
        expect(codec.decode(ImageSource.fromUrl(pngDataUrl), ImageDecodeOptions())?.height).toEqual(2)

        val resId = ResourceID(0x7f010010, ResourceType.DRAWABLE, "sample_badge", "drawable/sample_badge.png")
        WebBrowserDomBridge.registerPreloadedResource("drawable/sample_badge.png", "image/png", pngBytes)
        val animated = codec.decodeAnimated(ImageSource.fromResource(resId), ImageDecodeOptions())
        expect(animated).toBeNotNull()
        expect(animated?.frames?.size).toEqual(1)

        expect(codec.probeMetadata(ImageSource.fromUrl("https://example.com/unknown.bin"))).toBeNull()
        expect(codec.decode(ImageSource.fromBytes(ByteArray(0)), ImageDecodeOptions())).toBeNull()

        // decodeAsync: memoryBuffer fast path
        var memLoaded: ImageBuffer? = null
        codec.decodeAsync(ImageSource.fromBuffer(srcBuf), ImageDecodeOptions(), onLoaded = { memLoaded = it }, onError = {})
        expect(memLoaded?.width).toEqual(2)

        // decodeAsync: blank URL triggers onError
        var emptyErr: Throwable? = null
        codec.decodeAsync(ImageSource.fromUrl("   "), ImageDecodeOptions(), onLoaded = {}, onError = { emptyErr = it })
        expect(emptyErr is IllegalArgumentException).toBe(true)
        expect(codec.lastInvisibleImageElement?.getAttribute("data-error")).toEqual("true")

        // decodeAsync: immediate simulated completion
        var immediateLoaded: ImageBuffer? = null
        codec.decodeAsync(
            ImageSource.fromBytes(pngBytes),
            ImageDecodeOptions(),
            onLoaded = { immediateLoaded = it },
            onError = {}
        )
        expect(immediateLoaded?.width).toEqual(2)
        expect(codec.lastInvisibleImageElement?.getAttribute("data-complete")).toEqual("true")

        // decodeAsync: deferred load + completePendingImageLoads / failPendingImageLoads
        WebBrowserDomBridge.deferSimulatedImageLoads = true
        var deferredLoaded: ImageBuffer? = null
        codec.decodeAsync(
            ImageSource.fromUrl("https://example.com/deferred.png"),
            ImageDecodeOptions(targetWidth = 48, targetHeight = 32),
            onLoaded = { deferredLoaded = it },
            onError = {}
        )
        expect(deferredLoaded).toBeNull()
        expect(WebBrowserDomBridge.completePendingImageLoads()).toEqual(1)
        expect(deferredLoaded?.width).toEqual(48)
        expect(deferredLoaded?.height).toEqual(32)

        var invalidErr: Throwable? = null
        codec.decodeAsync(
            ImageSource.fromUrl("error://broken.png"),
            ImageDecodeOptions(),
            onLoaded = {},
            onError = { invalidErr = it }
        )
        expect(invalidErr).toBeNull()
        expect(WebBrowserDomBridge.failPendingImageLoads()).toEqual(1)
        expect(invalidErr is IllegalStateException).toBe(true)

        // Immediate invalid simulated URL when not deferred
        WebBrowserDomBridge.deferSimulatedImageLoads = false
        var directInvalidErr: Throwable? = null
        codec.decodeAsync(
            ImageSource.fromUrl("invalid://asset.invalid"),
            ImageDecodeOptions(),
            onLoaded = {},
            onError = { directInvalidErr = it }
        )
        expect(directInvalidErr is IllegalStateException).toBe(true)

        codec.dispose()
        expect(codec.isDisposed).toBe(true)
        expect(codec.lastInvisibleImageElement).toBeNull()
    }

    it("webStyledVisualUtilResolvesInteractiveStatesAndAppliesRestoresDomStyles") {
        val baseSpec = StyledVisualSpec(
            backgroundGradient = LinearGradient(
                angleDegrees = 90f,
                stops = listOf(
                    GradientStop(RgbaColor(20, 40, 80), 0f),
                    GradientStop(RgbaColor(40, 80, 140), 1f)
                )
            ),
            textColor = RgbaColor(240, 244, 248),
            placeholderColor = RgbaColor(148, 163, 184),
            fontFamily = "Inter",
            fontSizePx = 15f,
            fontWeightNumeric = 600,
            borderWidthPx = 2f,
            borderStyle = CssBorderStyle.SOLID,
            borderColor = RgbaColor(59, 130, 246),
            borderRadiusPx = 8f,
            opacity = 0.95f,
            padding = CssEdgeLengths.all(CssLength.px(10)).toEdgeInsets(),
            widthPx = 220,
            heightPx = 48,
            minWidthPx = 120,
            minHeightPx = 36,
            focusRingColor = RgbaColor(250, 204, 21),
            focusRingWidthPx = 3f,
            boxShadowColor = RgbaColor(0, 0, 0, 120),
            boxShadowBlurPx = 12f,
            filter = CssFilter.blur(CssLength.px(2))
        )
        val computedStyle = ComputedStyle(
            hoverStyle = ComputedStyle(backgroundColor = RgbaColor(50, 100, 160)),
            focusStyle = ComputedStyle(borderColor = RgbaColor(255, 220, 60)),
            activeStyle = ComputedStyle(opacity = 0.8f),
            disabledStyle = ComputedStyle(opacity = 0.45f)
        )

        val enabledActive = WebStyledVisualUtil.resolveStyledVisuals(
            componentStyle = ComponentStyle().apply {
                backgroundColor = RgbaColor(10, 20, 30)
            },
            computedStyle = computedStyle,
            baseVisuals = baseSpec,
            hoverVisuals = StyledVisualSpec(backgroundColor = RgbaColor(70, 110, 170)),
            focusVisuals = StyledVisualSpec(focusRingWidthPx = 4f),
            activeVisuals = StyledVisualSpec(opacity = 0.75f),
            disabledVisuals = StyledVisualSpec(opacity = 0.3f),
            isEnabled = true,
            isHovered = true,
            isFocused = true,
            isActivePressed = true
        )
        expect(enabledActive.backgroundColor).toEqual(RgbaColor(70, 110, 170))
        expect(enabledActive.focusRingWidthPx).toEqual(4f)
        expect(enabledActive.opacity).toEqual(0.75f)

        val disabledResolved = WebStyledVisualUtil.resolveStyledVisuals(
            componentStyle = null,
            computedStyle = computedStyle,
            baseVisuals = baseSpec,
            disabledVisuals = StyledVisualSpec(opacity = 0.3f),
            isEnabled = false,
            isHovered = true,
            isFocused = true,
            isActivePressed = true
        )
        expect(disabledResolved.opacity).toEqual(0.3f)

        // Interactive DOM listeners and style application + stale cleanup
        val impl = WebStyledContainerImpl("styled-box")
        impl.applyComponentStyle(ComponentStyle().apply { opacity = 0.9f })
        var stateEvents = 0
        WebStyledVisualUtil.attachInteractiveStateListeners(impl) { stateEvents++ }

        impl.nativeWidget.dispatchEvent("mouseenter")
        expect(impl.isHoveredState()).toBe(true)
        impl.nativeWidget.dispatchEvent("pointerdown")
        expect(impl.isActivePressedState()).toBe(true)
        impl.nativeWidget.dispatchEvent("focus")
        expect(impl.isFocusedState()).toBe(true)
        impl.nativeWidget.dispatchEvent("pointerup")
        expect(impl.isActivePressedState()).toBe(false)
        impl.nativeWidget.dispatchEvent("mouseleave")
        expect(impl.isHoveredState()).toBe(false)
        impl.nativeWidget.dispatchEvent("blur")
        expect(impl.isFocusedState()).toBe(false)
        expect(stateEvents).toEqual(6)

        // Disabled blocks hover/focus/press activation
        impl.setEnabled(false)
        impl.nativeWidget.dispatchEvent("mouseenter")
        impl.nativeWidget.dispatchEvent("focus")
        impl.nativeWidget.dispatchEvent("pointerdown")
        expect(impl.isHoveredState()).toBe(false)
        expect(impl.isFocusedState()).toBe(false)
        expect(impl.isActivePressedState()).toBe(false)
        impl.setEnabled(true)

        val appliedKeys = linkedSetOf<String>()
        WebStyledVisualUtil.applyStyledVisualsToDom(
            impl = impl,
            appliedVisualKeys = appliedKeys,
            effective = baseSpec,
            baseVisuals = baseSpec,
            focusVisuals = baseSpec,
            isFocused = true
        )
        expect(impl.nativeWidget.style["background-image"]?.contains("linear-gradient")).toBe(true)
        expect(impl.nativeWidget.getAttribute("data-has-placeholder-color")).toEqual("true")
        expect(impl.nativeWidget.style["outline"]?.contains("3px solid")).toBe(true)
        expect(impl.nativeWidget.style["box-shadow"]?.contains("12px")).toBe(true)
        expect(impl.nativeWidget.style["filter"]?.contains("blur")).toBe(true)

        // Apply solid color without gradient and without focus -> clears gradient, outline, and placeholder attr
        val solidBlurredSpec = StyledVisualSpec(
            backgroundColor = RgbaColor(30, 40, 50),
            borderWidthPx = 0f
        )
        WebStyledVisualUtil.applyStyledVisualsToDom(
            impl = impl,
            appliedVisualKeys = appliedKeys,
            effective = solidBlurredSpec,
            baseVisuals = baseSpec,
            focusVisuals = baseSpec,
            isFocused = false
        )
        expect(impl.nativeWidget.style["background-image"]).toEqual("none")
        expect(impl.nativeWidget.style["outline"]).toEqual("none")
        expect(impl.nativeWidget.style["border"]).toEqual("none")
        expect(impl.nativeWidget.hasAttribute("data-has-placeholder-color")).toBe(false)
        expect(impl.nativeWidget.style["box-shadow"]).toBeNull()
        impl.dispose()
    }

    it("webFileBrowserDialogConfiguresModesValidatesFiltersAndHandlesSelectionAndCancel") {
        val dialog = WebFileBrowserDialogImpl()
        val parentWindow = WebWindowImpl()
        val pngFilter = FileTypeFilter("PNG Images", extensions = listOf("png"), mimeTypes = listOf("image/png"))
        val mediaWildcardFilter = FileTypeFilter("Media", extensions = listOf(), mimeTypes = listOf("audio/*"))
        val anyFilter = FileTypeFilter("Any", extensions = listOf("*"), mimeTypes = listOf("*/*"))

        // 1. OPEN_SINGLE_FILE filters mismatched selection -> onCancelled
        var selectedFiles: List<SelectedFile> = emptyList()
        var cancelCount = 0
        dialog.showFileBrowser(
            parentWindow = parentWindow,
            request = FileBrowserRequest(
                mode = FileBrowserMode.OPEN_SINGLE_FILE,
                filters = listOf(pngFilter)
            ),
            callback = object : FileBrowserCallback {
                override fun onFilesSelected(files: List<SelectedFile>, selectedFilter: FileTypeFilter?) {
                    selectedFiles = files
                }

                override fun onCancelled() {
                    cancelCount++
                }
            }
        )
        val singleInput = dialog.activeHiddenInput
        expect(singleInput).toBeNotNull(); if (singleInput == null) throw AssertionError("Expected hidden input")
        expect(singleInput.multiple).toBe(false)
        expect(singleInput.accept.contains(".png")).toBe(true)

        // Dispatch mismatching .txt file -> filtered out -> onCancelled
        singleInput.dispatchFromBrowser(
            "change",
            listOf(SelectedFile(name = "readme.txt", pathOrUri = "readme.txt", mimeType = "text/plain"))
        )
        expect(selectedFiles.isEmpty()).toBe(true)
        expect(cancelCount).toEqual(1)
        expect(dialog.activeHiddenInput).toBeNull()

        // 2. OPEN_MULTIPLE_FILES with matching MIME & extension succeeds; duplicate cancel ignored
        var matchedFilter: FileTypeFilter? = null
        dialog.showFileBrowser(
            parentWindow = parentWindow,
            request = FileBrowserRequest(
                mode = FileBrowserMode.OPEN_MULTIPLE_FILES,
                filters = listOf(pngFilter, mediaWildcardFilter)
            ),
            callback = object : FileBrowserCallback {
                override fun onFilesSelected(files: List<SelectedFile>, selectedFilter: FileTypeFilter?) {
                    selectedFiles = files
                    matchedFilter = selectedFilter
                }

                override fun onCancelled() {
                    cancelCount++
                }
            }
        )
        val multiInput = dialog.activeHiddenInput!!
        expect(multiInput.multiple).toBe(true)
        multiInput.dispatchFromBrowser(
            "change",
            listOf(
                SelectedFile(name = "cover.png", pathOrUri = "cover.png", mimeType = "application/octet-stream"),
                SelectedFile(name = "track.ogg", pathOrUri = "track.ogg", mimeType = "audio/ogg"),
                SelectedFile(name = "ignored.exe", pathOrUri = "ignored.exe", mimeType = "application/x-msdownload")
            )
        )
        expect(selectedFiles.map { it.name }).toEqual(listOf("cover.png", "track.ogg"))
        expect(matchedFilter).toEqual(pngFilter)

        // 3. SELECT_FOLDER sets webkitdirectory and skips file extension filtering
        selectedFiles = emptyList()
        dialog.showFileBrowser(
            parentWindow = parentWindow,
            request = FileBrowserRequest(
                mode = FileBrowserMode.SELECT_FOLDER,
                filters = listOf(pngFilter)
            ),
            callback = object : FileBrowserCallback {
                override fun onFilesSelected(files: List<SelectedFile>, selectedFilter: FileTypeFilter?) {
                    selectedFiles = files
                }

                override fun onCancelled() {
                    cancelCount++
                }
            }
        )
        val folderInput = dialog.activeHiddenInput!!
        expect(folderInput.webkitdirectory).toBe(true)
        expect(folderInput.getAttribute("directory")).toEqual("true")
        expect(folderInput.accept).toEqual("")
        folderInput.dispatchFromBrowser(
            "change",
            listOf(SelectedFile(name = "episode.mp3", pathOrUri = "folder/episode.mp3", isDirectory = false))
        )
        expect(selectedFiles.size).toEqual(1)

        // 4. cancel and window-focus-fallback events
        dialog.showFileBrowser(
            parentWindow = parentWindow,
            request = FileBrowserRequest(mode = FileBrowserMode.OPEN_SINGLE_FILE),
            callback = object : FileBrowserCallback {
                override fun onFilesSelected(files: List<SelectedFile>, selectedFilter: FileTypeFilter?) {}
                override fun onCancelled() { cancelCount++ }
            }
        )
        dialog.activeHiddenInput!!.dispatchFromBrowser("cancel", null)
        expect(cancelCount).toEqual(2)

        dialog.showFileBrowser(
            parentWindow = parentWindow,
            request = FileBrowserRequest(mode = FileBrowserMode.OPEN_SINGLE_FILE),
            callback = object : FileBrowserCallback {
                override fun onFilesSelected(files: List<SelectedFile>, selectedFilter: FileTypeFilter?) {}
                override fun onCancelled() { cancelCount++ }
            }
        )
        dialog.activeHiddenInput!!.dispatchFromBrowser("window-focus-fallback", null)
        expect(cancelCount).toEqual(3)

        // Wildcard */* and directory checks in matchesFilters
        expect(
            dialog.matchesFilters(
                SelectedFile(name = "anything.xyz", pathOrUri = "anything.xyz", mimeType = "application/custom"),
                listOf(anyFilter)
            )
        ).toBe(true)
        expect(
            dialog.matchesFilters(
                SelectedFile(name = "folder", pathOrUri = "folder", isDirectory = true),
                listOf(pngFilter)
            )
        ).toBe(true)

        dialog.dispose()
        parentWindow.dispose()
    }

    it("webFragmentHistoryBridgeSerializesBundlesNavigatesAndDisposes") {
        WebBrowserDomBridge.resetSimulatedHistoryState()
        WebBrowserDomBridge.forceSimulatedHistoryInTest = true
        val bridge = WebFragmentHistoryBridge()
        try {
            expect(bridge.isSupported).toBe(true)

            val popEvents = mutableListOf<Triple<String, Int?, FragmentBundle?>>()
            bridge.setOnPopStateListener { route, idx, state ->
                popEvents.add(Triple(route, idx, state))
            }

            val bundle1 = FragmentBundle().apply {
                putInt("tab", 2)
                putLong("smallLong", 42L)
                putLong("bigLong", 9_000_000_000_123L)
                putDouble("zoom", 1.5)
                putBoolean("pinned", true)
                putString("query", "podcast")
            }
            bridge.pushState("#/library", 0, "Library", bundle1)
            expect(bridge.currentRouteHash()).toEqual("/library")
            expect(bridge.currentHistoryIndex()).toEqual(0)
            val restored1 = bridge.currentSavedState()
            expect(restored1).toBeNotNull(); if (restored1 == null) throw AssertionError("Expected restored bundle")
            expect(restored1.getInt("tab")).toEqual(2)
            expect(restored1.getLong("smallLong")).toEqual(42L)
            expect(restored1.getLong("bigLong")).toEqual(9_000_000_000_123L)
            expect(restored1.getDouble("zoom")).toEqual(1.5)
            expect(restored1.getBoolean("pinned")).toBe(true)
            expect(restored1.getString("query")).toEqual("podcast")

            val bundle2 = FragmentBundle().apply { putString("episode", "ep-10") }
            bridge.pushState("/player", 1, "Player", bundle2)
            expect(bridge.currentRouteHash()).toEqual("/player")

            bridge.replaceState("/player/details", 1, "Details", FragmentBundle())
            expect(bridge.currentRouteHash()).toEqual("/player/details")

            expect(bridge.goBack()).toBe(true)
            expect(popEvents.last().first).toEqual("/library")
            expect(popEvents.last().second).toEqual(0)
            expect(popEvents.last().third?.getString("query")).toEqual("podcast")

            expect(bridge.goForward()).toBe(true)
            expect(popEvents.last().first).toEqual("/player/details")

            // Static serialization edge cases
            expect(WebFragmentHistoryBridge.serializeBundle(null)).toBeNull()
            expect(WebFragmentHistoryBridge.serializeBundle(FragmentBundle())).toEqual("{}")
            expect(WebFragmentHistoryBridge.deserializeBundle(null)).toBeNull()
            expect(WebFragmentHistoryBridge.deserializeBundle("   ")).toBeNull()
            expect(WebFragmentHistoryBridge.deserializeBundle("{not-json")).toBeNull()

            bridge.dispose()
            expect(bridge.goBack()).toBe(false)
            expect(bridge.goForward()).toBe(false)
            bridge.pushState("/ignored", 2, "Ignored", null)
            bridge.replaceState("/ignored2", 2, "Ignored2", null)
            expect(bridge.currentRouteHash()).toEqual("/player/details")
        } finally {
            bridge.dispose()
            WebBrowserDomBridge.forceSimulatedHistoryInTest = false
            WebBrowserDomBridge.resetSimulatedHistoryState()
        }
    }

    it("webUiTimerImplAndWebSystemTrayImplEnforceTimersAndUnsupportedContracts") {
        // 1. WebUiTimerImpl virtual clock / headless timers
        val timer = WebUiTimerImpl()
        var oneShotHits = 0
        var intervalHits = 0
        val t1 = timer.setTimeout(50) { oneShotHits++ }
        val tCancelled = timer.setTimeout(50) { oneShotHits += 100 }
        timer.clearTimer(tCancelled)
        val intervalId = timer.setInterval(30) { intervalHits++ }
        expect(t1).toBeGreaterThan(0)
        expect(intervalId).toBeGreaterThan(0)

        timer.advanceTimeBy(60)
        expect(oneShotHits).toEqual(1)
        expect(intervalHits).toEqual(2)

        timer.clearAllTimers()
        timer.advanceTimeBy(120)
        expect(intervalHits).toEqual(2)

        timer.dispose()
        expect(timer.isDisposed).toBe(true)
        expect(timer.setTimeout(10) {}).toEqual(-1)
        expect(timer.setInterval(10) {}).toEqual(-1)

        // 2. WebSystemTrayImpl: unsupported mutators throw SystemTrayUnsupportedException("Web")
        val tray = WebSystemTrayImpl()
        expect(tray.isSupported).toBe(false)
        expect(tray.isDisposed).toBe(false)

        val unsupportedCalls = listOf<() -> Unit>(
            { tray.setIcon("tray.png") },
            { tray.setMacosIcon("tray-mac.png") },
            { tray.setTooltip("GenericUI Web") },
            { tray.setContextMenu(null) },
            { tray.setOnTrayIconClicked {} }
        )
        for (call in unsupportedCalls) {
            var err: Throwable? = null
            try {
                call()
            } catch (t: Throwable) {
                err = t
            }
            expect(err is SystemTrayUnsupportedException).toBe(true)
            expect((err as? SystemTrayUnsupportedException)?.backendName).toEqual("Web")
        }

        // In headless test env without mock badge handler, setBadgeText throws SystemTrayUnsupportedException("Web")
        if (!WebBrowserDomBridge.isAppBadgeSupported()) {
            var badgeErr: Throwable? = null
            try {
                tray.setBadgeText("4")
            } catch (t: Throwable) {
                badgeErr = t
            }
            expect(badgeErr is SystemTrayUnsupportedException).toBe(true)
        }

        // With mock badge handler simulating navigator.setAppBadge / clearAppBadge
        val recordedBadges = mutableListOf<String?>()
        WebBrowserDomBridge.setAppBadgeHandlerForTests { badge ->
            recordedBadges.add(badge)
            true
        }
        expect(WebBrowserDomBridge.isAppBadgeSupported()).toBe(true)
        tray.setBadgeText("7")
        tray.setBadgeText(null)
        expect(recordedBadges).toEqual(listOf("7", null))

        // Handler returning false fails fast with SystemTrayUnsupportedException("Web")
        WebBrowserDomBridge.setAppBadgeHandlerForTests { false }
        var rejectedErr: Throwable? = null
        try {
            tray.setBadgeText("9")
        } catch (t: Throwable) {
            rejectedErr = t
        }
        expect(rejectedErr is SystemTrayUnsupportedException).toBe(true)

        // Dispose sets isDisposed = true and prevents further badge calls
        WebBrowserDomBridge.setAppBadgeHandlerForTests { true }
        tray.dispose()
        expect(tray.isDisposed).toBe(true)
        var disposedErr: Throwable? = null
        try {
            tray.setBadgeText("1")
        } catch (t: Throwable) {
            disposedErr = t
        }
        expect(disposedErr is SystemTrayUnsupportedException).toBe(true)
    }
}
