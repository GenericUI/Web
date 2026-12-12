package com.nexustools.genericui.web

import com.nexustools.genericui.component.fragment.Fragment
import com.nexustools.genericui.component.fragment.FragmentRegistry
import com.nexustools.genericui.component.layout.Container
import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.core.GenericUiAppDescriptor
import com.nexustools.genericui.core.NativeFactory
import com.nexustools.genericui.geometry.Size
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

private class PortraitViewportTestFragment : Fragment()

@JestSuite
val webSmallViewportAndButtonStyleSuite: JestSuiteNode = jestSuite("WebSmallViewportAndButtonStyleRegressionTest") {
    var savedActiveFactory: NativeFactory? = null
    var savedActiveWindow: WebWindowImpl? = null
    var savedActiveApplication: WebApplicationImpl? = null

    beforeEach {
        savedActiveFactory = GenericUI.activeFactory
        savedActiveWindow = WebWindowImpl.activeWindow
        savedActiveApplication = WebApplicationImpl.activeApplication
        Application.current?.dispose()
        FragmentRegistry.clear()
    }

    afterEach {
        Application.current?.dispose()
        FragmentRegistry.clear()
        GenericUI.activeFactory = savedActiveFactory
        WebWindowImpl.activeWindow = savedActiveWindow
        WebApplicationImpl.activeApplication = savedActiveApplication
    }

    it("browserMainWindowReportsTrueNarrowPortraitViewportsDespiteDesktopMinSize") {
        val factory = WebNativeFactory()
        GenericUI.initialize(factory)
        val app = factory.createApplication() as WebApplicationImpl
        val win = factory.createWindow() as WebWindowImpl

        var activeViewport = Size(412, 915)
        win.forceBrowserEnvironmentForTest = true
        win.browserViewportSizeProviderForTest = { activeViewport }

        val recordedWidths = mutableListOf<Int>()
        win.setOnWindowResize { cfg ->
            recordedWidths.add(cfg.widthPx)
        }

        win.setMinWindowSize(Size(800, 600))
        win.setWindowSize(Size(1440, 900))
        win.addChildNative(factory.createContainer("test-root"), -1)
        win.showWindow()

        expect(win.getWindowSize()).toEqual(Size(412, 915))
        expect(recordedWidths.lastOrNull()).toEqual(412)

        activeViewport = Size(520, 800)
        win.notifyPostLayoutResize()
        expect(win.getWindowSize()).toEqual(Size(520, 800))
        expect(recordedWidths.lastOrNull()).toEqual(520)

        win.handleBrowserViewportResize(390, 844)
        expect(win.getWindowSize()).toEqual(Size(390, 844))
        expect(recordedWidths.lastOrNull()).toEqual(390)

        win.handleBrowserViewportResize(1280, 800)
        expect(win.getWindowSize()).toEqual(Size(1280, 800))
        expect(recordedWidths.lastOrNull()).toEqual(1280)

        // Window slot layout preserves flex sizing so bottomNavSlot is never clipped
        val contentSlotEl = win.nativeWidget.children.first { it.hasClass("genericui-window-content-slot") }
        expect(contentSlotEl.style["flex"]).toEqual("1 1 0%")
        expect(contentSlotEl.style["min-height"]).toEqual("0")

        // WebLauncher.prepare must not stamp desktop minSize/windowSize onto non-desktop Web mainWindow
        val descriptor = GenericUiAppDescriptor(
            appName = "ResponsiveWebTest",
            mainFragmentClass = PortraitViewportTestFragment::class,
            mainFragmentFactory = { PortraitViewportTestFragment() },
            windowWidth = 1440,
            windowHeight = 900,
            minWindowWidth = 800,
            minWindowHeight = 600,
            windowSizeExplicitlySet = true
        )
        win.dispose()
        app.dispose()

        val prepared = WebLauncher.prepare(descriptor)
        expect(prepared.mainWindow.getMinWindowSize()).toBeNull()
        prepared.dispose()
    }

    it("genericUiCssDoesNotClobberCustomStyledButtonHoverOrFocusAndUsesFlexSlots") {
        val css = WebNamespaceSpec.DEFAULT_GENERICUI_CSS
        // Regression guard: genericui.css must NOT emit the high-specificity (0,5,0) .styled-btn:hover rule
        expect(css.contains(".styled-btn:hover:not(:disabled)")).toBe(false)
        expect(css.contains(".styled-btn:active:not(:disabled)")).toBe(false)
        // Semantic variant rules still provide Bootstrap hover/active variables
        expect(css.contains(":where(.styled-btn-primary,")).toBe(true)
        expect(css.contains(".genericui-window-bottomnav-slot")).toBe(true)
        expect(css.contains("flex: 1 1 0%;")).toBe(true)
        expect(css.contains("min-height: 0;")).toBe(true)
    }
}
