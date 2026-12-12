package com.nexustools.genericui.web

import com.nexustools.genericui.component.layout.LayerAlignment
import com.nexustools.genericui.component.layout.LayeredContainer
import com.nexustools.genericui.component.layout.styled.StyledContainer
import com.nexustools.genericui.component.lazy.TreeNode
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.ui.Orientation
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webLazyVirtualizationSuite: JestSuiteNode = jestSuite("WebLazyVirtualizationTest") {

    it("testWebLazyListDynamicScrollVirtualizationAndOverflowXHiddenPreserved") {

        val factory = WebNativeFactory()
        val lazyList = factory.createLazyList() as WebLazyListImpl
        lazyList.setEstimatedItemExtent(50f, overscanItems = 2)
        lazyList.setOrientation(Orientation.VERTICAL)

        expect(lazyList.nativeWidget.getStyle("overflow-y")).toEqual("auto")
        expect(lazyList.nativeWidget.getStyle("overflow-x")).toEqual("hidden")

        val items = (0 until 100).map { idx ->
            (factory.createContainer("div", "lazy-item") as WebContainerImpl).also {
                it.nativeWidget.textContent = "Item $idx"
            }
        }
        lazyList.nativeWidget.updateScrollFromBrowser(
            newScrollTop = 0.0,
            newScrollLeft = 0.0,
            clientW = 320,
            clientH = 200
        )
        lazyList.setItemCount(items.size) { index -> items[index] }

        expect(lazyList.firstVisibleIndex).toEqual(0)
        expect(0 in lazyList.mountedItemIndices).toBe(true)
        expect(50 in lazyList.mountedItemIndices).toBe(false)

        // Scroll down to offset 1000px (around item 20)
        var callbackScrollOffset = -1f
        var callbackViewportExtent = -1f
        lazyList.setOnViewportScrollChanged { scrollOffsetPx, viewportExtentPx ->
            callbackScrollOffset = scrollOffsetPx
            callbackViewportExtent = viewportExtentPx
            lazyList.updateViewportMetrics(
                scrollOffsetPx = scrollOffsetPx,
                viewportExtentPx = viewportExtentPx,
                firstActiveIndex = 18,
                lastActiveIndex = 26,
                leadingSpacerPx = 18 * 50f,
                trailingSpacerPx = (99 - 26) * 50f,
                totalContentExtentPx = 100 * 50f
            )
            lazyList.setItemCount(items.size) { index -> items[index] }
        }

        lazyList.nativeWidget.updateScrollFromBrowser(
            newScrollTop = 1000.0,
            newScrollLeft = 0.0,
            clientW = 320,
            clientH = 200
        )
        lazyList.nativeWidget.dispatchFromBrowser("scroll", null)

        expect(callbackScrollOffset).toEqual(1000f)
        expect(callbackViewportExtent).toEqual(200f)
        expect(lazyList.nativeWidget.scrollTop).toEqual(1000.0)
        expect(lazyList.firstVisibleIndex).toEqual(18)
        expect(lazyList.lastVisibleIndex).toEqual(26)
        expect(0 in lazyList.mountedItemIndices).toBe(false)
        expect(20 in lazyList.mountedItemIndices).toBe(true)
        expect(lazyList.nativeWidget.getStyle("overflow-x")).toEqual("hidden")

    }


    it("testWebLazyGridDynamicScrollVirtualizationAndPooledItemPreservation") {

        val factory = WebNativeFactory()
        val lazyGrid = factory.createLazyGrid() as WebLazyGridImpl
        lazyGrid.setColumns(3)
        lazyGrid.setEstimatedRowExtent(100f, overscanRows = 1)

        expect(lazyGrid.nativeWidget.getStyle("overflow-y")).toEqual("auto")
        expect(lazyGrid.nativeWidget.getStyle("overflow-x")).toEqual("hidden")

        val items = (0 until 90).map { idx ->
            (factory.createContainer("div", "grid-cell") as WebContainerImpl).also {
                it.nativeWidget.textContent = "Cell $idx"
            }
        }
        lazyGrid.nativeWidget.updateScrollFromBrowser(
            newScrollTop = 0.0,
            newScrollLeft = 0.0,
            clientW = 360,
            clientH = 200
        )
        lazyGrid.setItemCount(items.size) { index -> items[index] }

        expect(lazyGrid.firstVisibleIndex).toEqual(0)
        expect(0 in lazyGrid.mountedItemIndices).toBe(true)
        expect(45 in lazyGrid.mountedItemIndices).toBe(false)

        var scrollNotified = false
        lazyGrid.setOnViewportScrollChanged { scrollOffsetPx, viewportExtentPx ->
            scrollNotified = true
            lazyGrid.updateViewportMetrics(
                scrollOffsetPx = scrollOffsetPx,
                viewportExtentPx = viewportExtentPx,
                firstActiveIndex = 27,
                lastActiveIndex = 41,
                leadingSpacerPx = 9 * 100f,
                trailingSpacerPx = 16 * 100f,
                totalContentExtentPx = 30 * 100f
            )
            lazyGrid.setItemCount(items.size) { index -> items[index] }
        }

        lazyGrid.nativeWidget.updateScrollFromBrowser(
            newScrollTop = 1000.0,
            newScrollLeft = 0.0,
            clientW = 360,
            clientH = 200
        )
        lazyGrid.nativeWidget.dispatchFromBrowser("scroll", null)

        expect(scrollNotified).toBe(true)
        expect(lazyGrid.firstVisibleIndex).toEqual(27)
        expect(lazyGrid.lastVisibleIndex).toEqual(41)
        expect(0 in lazyGrid.mountedItemIndices).toBe(false)
        expect(30 in lazyGrid.mountedItemIndices).toBe(true)
        // Pooled item 0 must remain undisposed so it can be reused when scrolling back up
        expect(items[0].nativeWidget.textContent).toEqual("Cell 0")

    }


    it("testWebTreeViewDynamicScrollVirtualization") {

        val factory = WebNativeFactory()
        val treeView = factory.createTreeView() as WebTreeViewImpl
        treeView.setEstimatedRowHeight(32f, overscanRows = 2)

        expect(treeView.nativeWidget.getStyle("overflow-y")).toEqual("auto")
        expect(treeView.nativeWidget.getStyle("overflow-x")).toEqual("hidden")

        val roots = (0 until 80).map { idx ->
            TreeNode(id = "node-$idx", label = "Node $idx", data = idx)
        }
        treeView.nativeWidget.updateScrollFromBrowser(
            newScrollTop = 0.0,
            newScrollLeft = 0.0,
            clientW = 280,
            clientH = 160
        )
        treeView.setRootNodes(roots)

        expect(treeView.firstVisibleIndex).toEqual(0)
        expect(0 in treeView.mountedRowIndices).toBe(true)
        expect(40 in treeView.mountedRowIndices).toBe(false)

        var scrollNotified = false
        treeView.setOnViewportScrollChanged { scrollOffsetPx, viewportHeightPx ->
            scrollNotified = true
            treeView.updateViewportMetrics(
                scrollOffsetPx = scrollOffsetPx,
                viewportHeightPx = viewportHeightPx,
                firstActiveIndex = 28,
                lastActiveIndex = 37,
                leadingSpacerPx = 28 * 32f,
                trailingSpacerPx = (79 - 37) * 32f,
                totalContentExtentPx = 80 * 32f
            )
        }

        treeView.nativeWidget.updateScrollFromBrowser(
            newScrollTop = 960.0,
            newScrollLeft = 0.0,
            clientW = 280,
            clientH = 160
        )
        treeView.nativeWidget.dispatchFromBrowser("scroll", null)

        expect(scrollNotified).toBe(true)
        expect(treeView.firstVisibleIndex).toEqual(28)
        expect(treeView.lastVisibleIndex).toEqual(37)
        expect(0 in treeView.mountedRowIndices).toBe(false)
        expect(30 in treeView.mountedRowIndices).toBe(true)

    }


    it("testWebDialogWindowModalFooterButtonBarMountedAfterModalBody") {

        val factory = WebNativeFactory()
        val dialog = factory.createDialogWindow() as WebDialogWindowImpl
        val bodyChild = factory.createContainer("dialog-body-content", "div") as WebContainerImpl
        val footerBar = factory.createContainer("modal-footer d-flex justify-content-end gap-2", "div") as WebContainerImpl

        dialog.addChildNative(bodyChild, -1)
        dialog.addChildNative(footerBar, -1)

        expect(bodyChild.nativeWidget in dialog.modalBody.children).toBe(true)
        expect(footerBar.nativeWidget in dialog.modalBody.children).toBe(false)
        expect(footerBar.nativeWidget in dialog.modalContent.children).toBe(true)
        expect(dialog.modalContent.children.last() === footerBar.nativeWidget).toBe(true)
        expect(footerBar.nativeWidget.getStyle("flex-shrink")).toEqual("0")
        expect("py-2" in footerBar.nativeWidget.classList).toBe(true)
        expect("px-3" in footerBar.nativeWidget.classList).toBe(true)

        dialog.removeChildNative(footerBar)
        expect(footerBar.nativeWidget in dialog.modalContent.children).toBe(false)

    }


    it("testWebNamespaceSpecLayeredContainerAndStyledContainerBackdropBlur") {

        expect("genericui:layered-container" in WebNamespaceSpec.CUSTOM_COMPONENT_TAGS).toBe(true)
        expect("genericui:styled-container" in WebNamespaceSpec.CUSTOM_COMPONENT_TAGS).toBe(true)
        expect(WebNamespaceSpec.inferTagForClassPrefix("gui-layered-container position-relative", "genericui:layered-container")).toEqual("genericui:layered-container")
        expect(WebNamespaceSpec.inferTagForClassPrefix("gui-layered-container")).toEqual("genericui:layered-container")
        expect(WebNamespaceSpec.inferTagForClassPrefix("styled-container", "genericui:styled-container")).toEqual("genericui:styled-container")
        expect(WebNamespaceSpec.inferTagForClassPrefix("styled-container")).toEqual("genericui:styled-container")
        expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains(".gui-layered-container")).toBe(true)
        expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains(".lazy-list-viewport")).toBe(true)
        expect(WebNamespaceSpec.DEFAULT_NAMESPACE_XML.contains("tag=\"genericui:layered-container\"")).toBe(true)
        expect(WebNamespaceSpec.DEFAULT_NAMESPACE_XML.contains("tag=\"genericui:styled-container\"")).toBe(true)

        val prevFactory = GenericUI.activeFactory
        var window: Window? = null
        var app: WebApplicationImpl? = null
        try {
            val factory = WebNativeFactory()
            GenericUI.activeFactory = factory
            app = factory.createApplication() as WebApplicationImpl

            window = Window("Layered StyledContainer Backdrop Test")
            val layered = LayeredContainer()
            val glassPill = StyledContainer(classPrefix = "hud-pill").apply {
                style.backgroundColor = RgbaColor(15, 23, 42, 0.72f)
                style.backdropFilter = com.nexustools.genericui.style.css.CssFilter.blur(com.nexustools.genericui.style.css.CssLength.px(14f))
            }
            layered.addFloatingLayer(
                component = glassPill,
                alignment = LayerAlignment.BOTTOM_CENTER,
                bottomPx = 12
            )
            window.setContent(layered)
            window.show()

            val pillImpl = glassPill.nativeImpl as WebStyledContainerImpl
            expect(pillImpl.nativeWidget.getStyle("backdrop-filter")).toEqual("blur(14px)")
            expect(pillImpl.nativeWidget.getStyle("-webkit-backdrop-filter")).toEqual("blur(14px)")
            expect(pillImpl.nativeWidget.getStyle("transform")?.contains("translateZ(0)") == true).toBe(true)
            expect(pillImpl.nativeWidget.attributes["data-backdrop-compositor-promoted"]).toEqual("true")

            glassPill.style.backdropFilter = null
            expect(pillImpl.nativeWidget.getStyle("backdrop-filter")).toBeNull()
            expect(pillImpl.nativeWidget.getStyle("-webkit-backdrop-filter")).toBeNull()
            expect(pillImpl.nativeWidget.getStyle("transform")?.contains("translateZ(0)") == true).toBe(false)
        } finally {
            window?.dispose()
            app?.dispose()
            GenericUI.activeFactory = prevFactory
        }

    }


    it("testWebLazyListPreservesExplicitMaxHeightAndScrollsOnWheel") {

        val factory = WebNativeFactory()
        val lazyList = factory.createLazyList() as WebLazyListImpl
        lazyList.setEstimatedItemExtent(56f, overscanItems = 2)

        val style = com.nexustools.genericui.style.css.ComponentStyle().apply {
            minHeight = com.nexustools.genericui.style.css.CssLength.px(240)
            maxHeight = com.nexustools.genericui.style.css.CssLength.px(420)
            minWidth = com.nexustools.genericui.style.css.CssLength.px(340)
        }
        lazyList.applyComponentStyle(style)

        expect(lazyList.nativeWidget.getStyle("min-height")).toEqual("240px")
        expect(lazyList.nativeWidget.getStyle("max-height")).toEqual("420px")
        expect(lazyList.nativeWidget.getStyle("min-width")).toEqual("340px")

        lazyList.nativeWidget.updateScrollFromBrowser(
            newScrollTop = 0.0,
            newScrollLeft = 0.0,
            clientW = 340,
            clientH = 420,
            scrollW = 340,
            scrollH = 50 * 56
        )
        lazyList.setItemCount(50) { idx ->
            (factory.createContainer("div", "lazy-item") as WebContainerImpl).also {
                it.nativeWidget.textContent = "Episode $idx"
            }
        }
        expect(lazyList.firstVisibleIndex).toEqual(0)
        expect(0 in lazyList.mountedItemIndices).toBe(true)

        lazyList.nativeWidget.dispatchFromBrowser(
            "wheel",
            com.nexustools.genericui.event.WheelEvent(deltaX = 0f, deltaY = 560f, x = 100f, y = 100f)
        )

        expect(lazyList.nativeWidget.scrollTop).toEqual(560.0)
        expect(lazyList.firstVisibleIndex >= 7).toBe(true)
        expect(10 in lazyList.mountedItemIndices).toBe(true)
        expect(0 in lazyList.mountedItemIndices).toBe(false)

    }
}
