package com.nexustools.genericui.web

import com.nexustools.genericui.component.layout.Container
import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.core.NativeFactory
import com.nexustools.genericui.enums.window.WindowState
import com.nexustools.genericui.geometry.Size
import com.nexustools.genericui.window.WindowAspectRatioHelper
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webWindowAlwaysOnTopAndAspectRatioSuite: JestSuiteNode = jestSuite("WebWindowAlwaysOnTopAndAspectRatioTest") {
    var savedActiveFactory: NativeFactory? = null

    var savedActiveWindow: WebWindowImpl? = null

    var savedActiveApplication: WebApplicationImpl? = null

    beforeEach {

        savedActiveFactory = GenericUI.activeFactory
        savedActiveWindow = WebWindowImpl.activeWindow
        savedActiveApplication = WebApplicationImpl.activeApplication
        Application.current?.dispose()

    }

    afterEach {

        Application.current?.dispose()
        GenericUI.activeFactory = savedActiveFactory
        WebWindowImpl.activeWindow = savedActiveWindow
        WebApplicationImpl.activeApplication = savedActiveApplication

    }


    it("webWindowImplElevatesAndRestoresZIndexAndSets16By9AspectRatioCss") {

        val factory = WebNativeFactory()
        val app = factory.createApplication() as WebApplicationImpl
        val win = (factory.createWindow() as WebWindowImpl).apply {
            forceBrowserEnvironmentForTest = false
        }

        expect(win.isAlwaysOnTop()).toBe(false)
        expect(win.nativeWidget.getAttribute("data-always-on-top")).toEqual("false")

        win.bringToFront()
        val baselineZ = win.nativeWidget.style["z-index"]?.toIntOrNull() ?: 0
        expect(baselineZ in 1 until 100000).toBe(true)

        win.setAlwaysOnTop(true)
        expect(win.isAlwaysOnTop()).toBe(true)
        expect(win.nativeWidget.getAttribute("data-always-on-top")).toEqual("true")
        val elevatedZ = win.nativeWidget.style["z-index"]?.toIntOrNull() ?: 0
        expect(elevatedZ >= 100000).toBe(true)

        win.bringToFront()
        val afterBringToFrontZ = win.nativeWidget.style["z-index"]?.toIntOrNull() ?: 0
        expect(afterBringToFrontZ >= 100000).toBe(true)

        win.setAlwaysOnTop(false)
        expect(win.isAlwaysOnTop()).toBe(false)
        expect(win.nativeWidget.getAttribute("data-always-on-top")).toEqual("false")
        expect(win.nativeWidget.style["z-index"]).toEqual(baselineZ.toString())

        // 16:9 aspect ratio in WindowState.NORMAL
        win.setWindowSize(Size(1280, 800))
        val ratio16By9 = 16.0 / 9.0
        win.setAspectRatio(ratio16By9)
        expect(kotlin.math.abs((win.getAspectRatio() ?: 0.0) - (ratio16By9)) <= (1e-6)).toBe(true)
        expect(win.nativeWidget.style["aspect-ratio"]).toEqual(ratio16By9.toString())
        expect(win.getWindowSize()).toEqual(Size(1280, 720))

        win.setMinWindowSize(Size(640, 360))
        win.setWindowSize(Size(960, 900))
        expect(win.getWindowSize()).toEqual(Size(960, 540))

        // Maximized clears style["aspect-ratio"] and allows unconstrained size
        win.setWindowState(WindowState.MAXIMIZED)
        expect(win.nativeWidget.style["aspect-ratio"]).toBeNull()
        win.setWindowSize(Size(1920, 1200))
        expect(win.getWindowSize()).toEqual(Size(1920, 1200))

        // Restoring NORMAL re-applies style["aspect-ratio"] and clamps
        win.setWindowState(WindowState.NORMAL)
        expect(win.nativeWidget.style["aspect-ratio"]).toEqual(ratio16By9.toString())
        expect(WindowAspectRatioHelper.matchesAspectRatio(win.getWindowSize(), ratio16By9)).toBe(true)

        // Fullscreen clears style["aspect-ratio"] and allows unconstrained size
        win.setFullscreen(true)
        expect(win.isFullscreen()).toBe(true)
        expect(win.nativeWidget.style["aspect-ratio"]).toBeNull()
        win.setWindowSize(Size(2560, 1600))
        expect(win.getWindowSize()).toEqual(Size(2560, 1600))

        // Exiting fullscreen restores style["aspect-ratio"] and clamps
        win.setFullscreen(false)
        expect(win.isFullscreen()).toBe(false)
        expect(win.getWindowState()).toEqual(WindowState.NORMAL)
        expect(win.nativeWidget.style["aspect-ratio"]).toEqual(ratio16By9.toString())
        expect(WindowAspectRatioHelper.matchesAspectRatio(win.getWindowSize(), ratio16By9)).toBe(true)

        win.setAspectRatio(null)
        expect(win.getAspectRatio()).toBeNull()
        expect(win.nativeWidget.style["aspect-ratio"]).toBeNull()

        win.dispose()
        app.dispose()

    }


    it("commonWindowIntegratesAlwaysOnTopAnd16By9WithWebWindowImpl") {

        val factory = WebNativeFactory()
        GenericUI.initialize(factory)
        val appImpl = factory.createApplication() as WebApplicationImpl

        val window = Window(title = "Web Ratio", initialSize = Size(1280, 800))
        window.addChild(Container())
        window.show(factory)

        val webImpl = (window.nativeImpl as WebWindowImpl).apply {
            forceBrowserEnvironmentForTest = false
        }
        window.setAlwaysOnTop(true)
        expect(window.isAlwaysOnTop).toBe(true)
        expect(webImpl.isAlwaysOnTop()).toBe(true)
        expect(webImpl.nativeWidget.getAttribute("data-always-on-top")).toEqual("true")
        expect((webImpl.nativeWidget.style["z-index"]?.toIntOrNull() ?: 0) >= 100000).toBe(true)

        window.setAlwaysOnTop(false)
        expect(window.isAlwaysOnTop).toBe(false)
        expect(webImpl.nativeWidget.getAttribute("data-always-on-top")).toEqual("false")
        expect((webImpl.nativeWidget.style["z-index"]?.toIntOrNull() ?: 0) < 100000).toBe(true)

        window.setWindowSize(Size(1280, 800))
        val ratio16By9 = 16.0 / 9.0
        window.setAspectRatio(16, 9)
        expect(window.getWindowSize()).toEqual(Size(1280, 720))
        expect(webImpl.nativeWidget.style["aspect-ratio"]).toEqual(ratio16By9.toString())

        window.setMinWindowSize(Size(640, 360))
        window.setWindowSize(Size(960, 900))
        expect(window.getWindowSize()).toEqual(Size(960, 540))

        window.setWindowState(WindowState.MAXIMIZED)
        expect(webImpl.nativeWidget.style["aspect-ratio"]).toBeNull()
        window.setWindowSize(Size(1920, 1200))
        expect(window.getWindowSize()).toEqual(Size(1920, 1200))

        window.restore()
        expect(window.getWindowState()).toEqual(WindowState.NORMAL)
        expect(window.getWindowSize()).toEqual(Size(960, 540))
        expect(webImpl.nativeWidget.style["aspect-ratio"]).toEqual(ratio16By9.toString())

        window.setFullscreen(true)
        expect(window.isFullscreen()).toBe(true)
        expect(webImpl.nativeWidget.style["aspect-ratio"]).toBeNull()
        window.setWindowSize(Size(2560, 1600))
        expect(window.getWindowSize()).toEqual(Size(2560, 1600))

        window.setFullscreen(false)
        expect(window.isFullscreen()).toBe(false)
        expect(window.getWindowState()).toEqual(WindowState.NORMAL)
        expect(window.getWindowSize()).toEqual(Size(960, 540))
        expect(webImpl.nativeWidget.style["aspect-ratio"]).toEqual(ratio16By9.toString())

        window.dispose()
        appImpl.dispose()

    }
}
