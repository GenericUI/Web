package com.nexustools.genericui.web

import com.nexustools.genericui.component.form.NumberField
import com.nexustools.genericui.component.form.PasswordField
import com.nexustools.genericui.component.form.TextField
import com.nexustools.genericui.component.layout.AspectRatioContainer
import com.nexustools.genericui.component.layout.Container
import com.nexustools.genericui.component.layout.HybridColumnContainer
import com.nexustools.genericui.component.layout.HybridFoldMode
import com.nexustools.genericui.component.layout.HybridSplitNavigationContainer
import com.nexustools.genericui.component.layout.LayeredContainer
import com.nexustools.genericui.component.layout.styled.StyledContainer
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.component.tabs.ButtonTab
import com.nexustools.genericui.component.tabs.TabContainer
import com.nexustools.genericui.component.tabs.TabIconPlacement
import com.nexustools.genericui.component.tabs.TabPosition
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.bootstrap.BootstrapAspectRatio
import com.nexustools.genericui.enums.ui.Placement
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.event.KeyShortcut
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webBackendSuite: JestSuiteNode = jestSuite("WebBackendTest") {

    it("testGenericUiRootAndHashedGenericUiCssInRenderedHtmlAndLoader") {

        val factory = WebNativeFactory()
        val app = factory.createApplication() as WebApplicationImpl

        expect(app.nativeApplication.tagName).toEqual("genericui:app")
        expect(app.nativeApplication.id).toEqual("")
        expect(app.nativeApplication.hasAttribute("id")).toBe(false)
        expect(app.nativeApplication.hasAttribute("data-bs-theme")).toBe(false)

        app.setThemeMode(ThemeMode.LIGHT)
        expect(app.nativeApplication.hasAttribute("data-bs-theme")).toBe(false)
        expect(app.appliedBootstrapTheme).toEqual("light")
        app.setThemeMode(ThemeMode.DARK)
        expect(app.nativeApplication.hasAttribute("data-bs-theme")).toBe(false)
        expect(app.appliedBootstrapTheme).toEqual("dark")

        val html = app.renderIndexHtml(
            title = "Studio Web App",
            wasmJsUrl = "studio-wasm.js",
            jsIrUrl = "studio-js.js"
        )
        expect(html.contains("<html lang=\"en\" xmlns:genericui=\"https://nexustools.com/ns/genericui\" data-bs-theme=\"dark\">")).toBe(true)
        expect(html.contains("<link id=\"genericui-css\" rel=\"stylesheet\" href=\"gui/genericui.css?${WebNamespaceSpec.defaultGenericUiCssSha1Hash}\">")).toBe(true)
        expect(html.contains("<genericui:app></genericui:app>")).toBe(true)
        expect(html.contains("<div id=\"genericui-app\"")).toBe(false)

        // Verify genericui.css rules for app, scrollviews, fragment.scroll-fragment, and menuseparator
        val css = WebNamespaceSpec.DEFAULT_GENERICUI_CSS
        expect(css.contains("genericui\\:app")).toBe(true)
        expect(css.contains("position: absolute;")).toBe(true)
        expect(css.contains("overflow: hidden;")).toBe(true)
        expect(css.contains("hr.dropdown-divider,\ngenericui\\:menuseparator")).toBe(true)
        expect(css.contains("genericui\\:fragment.scroll-fragment")).toBe(true)
        expect(css.contains("genericui\\:app.scroll-fragment")).toBe(true)

        // Verify loader JS ensures <genericui:app> without id or data-bs-theme
        expect(WebWasmJsLoader.DEFAULT_LOADER_JS.contains("ensureRootContainer")).toBe(true)
        expect(WebWasmJsLoader.DEFAULT_LOADER_JS.contains("getElementsByTagName(\"genericui:app\")")).toBe(true)
        expect(WebWasmJsLoader.DEFAULT_LOADER_JS.contains("removeAttribute(\"id\")")).toBe(true)
        expect(WebWasmJsLoader.DEFAULT_LOADER_JS.contains("removeAttribute(\"data-bs-theme\")")).toBe(true)

        // Verify namespace mappings
        expect(WebNamespaceSpec.inferTagForClassPrefix("app")).toEqual("genericui:app")
        expect(WebNamespaceSpec.inferTagForClassPrefix("root")).toEqual("genericui:app")
        expect(WebNamespaceSpec.inferTagForClassPrefix("genericui:app")).toEqual("genericui:app")
        expect(WebNamespaceSpec.inferTagForClassPrefix("window")).toEqual("genericui:window")
        expect(WebNamespaceSpec.inferTagForClassPrefix("fragment")).toEqual("genericui:fragment")
        expect(WebNamespaceSpec.inferTagForClassPrefix("fragment-container")).toEqual("genericui:fragment-container")
        expect(WebNamespaceSpec.inferTagForClassPrefix("scroll-fragment")).toEqual("genericui:fragment")

    }


    it("testTopMenuBarInsideGenericUiRootAndBootstrapDropdownMenus") {

        val factory = WebNativeFactory()
        val app = factory.createApplication() as WebApplicationImpl
        val window = factory.createWindow() as WebWindowImpl

        expect(window.nativeWidget.tagName).toEqual("genericui:window")
        expect(window.nativeWidget.enumClasses.contains("genericui-window")).toBe(true)

        window.showWindow()
        expect(app.nativeApplication.children.contains(window.nativeWidget)).toBe(true)

        val menuBar = factory.createMenuBar() as WebMenuBarImpl
        expect(menuBar.nativeWidget.tagName).toEqual("genericui:menubar")
        expect(menuBar.nativeWidget.enumClasses.contains("navbar")).toBe(true)
        expect(menuBar.nativeWidget.enumClasses.contains("navbar-expand")).toBe(true)
        expect(menuBar.nativeWidget.enumClasses.contains("genericui-menubar")).toBe(true)
        expect(menuBar.nativeWidget.getAttribute("role")).toEqual("menubar")

        val fileMenu = factory.createMenu() as WebMenuImpl
        fileMenu.setLabel("File")
        val editMenu = factory.createMenu() as WebMenuImpl
        editMenu.setLabel("Edit")

        val openItem = factory.createMenuItem(checkable = false, radio = false) as WebMenuItemImpl
        openItem.setLabel("Open...")
        openItem.setShortcut(KeyShortcut.parse("Ctrl+O"))
        var openClicked = 0
        openItem.onActionListener = { openClicked++ }

        val separator = factory.createDivider() as WebDividerImpl
        expect(separator.nativeWidget.tagName).toEqual("hr")
        expect(separator.nativeWidget.enumClasses.contains("dropdown-divider")).toBe(true)

        val checkItem = factory.createMenuItem(checkable = true, radio = false) as WebMenuItemImpl
        checkItem.setLabel("Show Grid")

        val radioA = factory.createMenuItem(checkable = true, radio = true) as WebMenuItemImpl
        radioA.setLabel("Mode A")
        val radioB = factory.createMenuItem(checkable = true, radio = true) as WebMenuItemImpl
        radioB.setLabel("Mode B")

        val recentSubmenu = factory.createMenu() as WebMenuImpl
        recentSubmenu.setLabel("Recent Files")

        fileMenu.addChildNative(openItem, -1)
        fileMenu.addChildNative(separator, -1)
        fileMenu.addChildNative(checkItem, -1)
        fileMenu.addChildNative(radioA, -1)
        fileMenu.addChildNative(radioB, -1)
        fileMenu.addChildNative(recentSubmenu, -1)

        expect(recentSubmenu.nativeWidget.classList.contains("dropend")).toBe(true)
        expect(recentSubmenu.nativeWidget.classList.contains("genericui-submenu")).toBe(true)

        menuBar.addChildNative(fileMenu, -1)
        menuBar.addChildNative(editMenu, -1)

        // Attach MenuBar to Window -> mounts at index 0 of <genericui:root>
        window.setMenuBarNative(menuBar)
        expect(app.topMenuBarElement === menuBar.nativeWidget).toBe(true)
        expect(app.nativeApplication.children.first() === menuBar.nativeWidget).toBe(true)

        // Verify Bootstrap dropdown toggle & hover switching
        expect(fileMenu.isOpen).toBe(false)
        expect(fileMenu.dropdownMenu.style["display"]).toEqual("none")
        fileMenu.toggleButton.click()
        expect(fileMenu.isOpen).toBe(true)
        expect(fileMenu.nativeWidget.classList.contains("show")).toBe(true)
        expect(fileMenu.dropdownMenu.style["display"]).toEqual("block")
        expect(fileMenu.toggleButton.getAttribute("aria-expanded")).toEqual("true")

        // Hovering sibling menu while File menu is open switches active dropdown to Edit
        editMenu.nativeWidget.dispatchEvent("mouseenter")
        expect(fileMenu.isOpen).toBe(false)
        expect(editMenu.isOpen).toBe(true)

        // Clicking a check menu item toggles its state and closes the menu hierarchy
        fileMenu.open()
        expect(checkItem.isChecked()).toBe(false)
        checkItem.nativeWidget.click()
        expect(checkItem.isChecked()).toBe(true)
        expect(checkItem.nativeWidget.getAttribute("aria-checked")).toEqual("true")
        expect(fileMenu.isOpen).toBe(false)

        // Clicking radio menu items selects the clicked radio and unchecks siblings
        fileMenu.open()
        radioA.nativeWidget.click()
        expect(radioA.isChecked()).toBe(true)
        expect(radioB.isChecked()).toBe(false)
        fileMenu.open()
        radioB.nativeWidget.click()
        expect(radioA.isChecked()).toBe(false)
        expect(radioB.isChecked()).toBe(true)

        // Clicking leaf action item triggers callback and closes menu
        fileMenu.open()
        openItem.nativeWidget.click()
        expect(openClicked).toEqual(1)
        expect(fileMenu.isOpen).toBe(false)

    }


    it("testWebContextMenuShowAtAndCloseOnItemClick") {

        val factory = WebNativeFactory()
        val app = factory.createApplication() as WebApplicationImpl

        val contextMenu = factory.createContextMenu() as WebContextMenuImpl
        expect(contextMenu.nativeWidget.tagName).toEqual("genericui:contextmenu")
        expect(contextMenu.nativeWidget.enumClasses.contains("dropdown-menu")).toBe(true)
        expect(contextMenu.nativeWidget.enumClasses.contains("genericui-context-menu")).toBe(true)

        val copyItem = factory.createMenuItem(checkable = false, radio = false) as WebMenuItemImpl
        copyItem.setLabel("Copy")
        var copied = false
        copyItem.onActionListener = { copied = true }

        val sep = factory.createDivider() as WebDividerImpl
        val subMenu = factory.createMenu() as WebMenuImpl
        subMenu.setLabel("More")

        contextMenu.addChildNative(copyItem, -1)
        contextMenu.addChildNative(sep, -1)
        contextMenu.addChildNative(subMenu, -1)
        expect(subMenu.nativeWidget.classList.contains("dropend")).toBe(true)
        expect(subMenu.nativeWidget.classList.contains("genericui-submenu")).toBe(true)

        contextMenu.showAt(null, 240, 180)
        expect(contextMenu.nativeWidget.parent === app.nativeApplication).toBe(true)
        expect(contextMenu.nativeWidget.classList.contains("show")).toBe(true)
        expect(contextMenu.nativeWidget.style["position"]).toEqual("fixed")
        expect(contextMenu.nativeWidget.style["left"]).toEqual("240px")
        expect(contextMenu.nativeWidget.style["top"]).toEqual("180px")
        expect(contextMenu.nativeWidget.style["display"]).toEqual("block")
        expect(contextMenu.nativeWidget.style["z-index"]).toEqual("2050")

        copyItem.nativeWidget.click()
        expect(copied).toBe(true)
        expect(contextMenu.nativeWidget.classList.contains("show")).toBe(false)
        expect(contextMenu.nativeWidget.style["display"]).toEqual("none")

    }


    it("testContextMenuRightClickAndMobileLongPressActivation") {

        val factory = WebNativeFactory()
        val app = factory.createApplication() as WebApplicationImpl
        val window = factory.createWindow() as WebWindowImpl
        window.showWindow()

        val targetButton = factory.createButton() as WebButtonImpl
        window.addChildNative(targetButton, -1)

        val contextMenu = factory.createContextMenu() as WebContextMenuImpl
        val cutItem = factory.createMenuItem(checkable = false, radio = false) as WebMenuItemImpl
        cutItem.setLabel("Cut")
        var cutTriggered = 0
        cutItem.onActionListener = { cutTriggered++ }
        contextMenu.addChildNative(cutItem, -1)

        var lastEventX = -1
        var lastEventY = -1
        targetButton.setOnContextMenu { ev ->
            lastEventX = ev.x.toInt()
            lastEventY = ev.y.toInt()
            contextMenu.showAt(targetButton, lastEventX, lastEventY)
        }
        expect(targetButton.nativeWidget.getAttribute("data-has-context-menu")).toEqual("true")
        expect("contextmenu" in targetButton.nativeWidget.eventListeners).toBe(true)

        // 1. Right-click activation where a mouse is available
        targetButton.nativeWidget.simulateRightClick(320, 210)
        expect(lastEventX).toEqual(320)
        expect(lastEventY).toEqual(210)
        expect(contextMenu.nativeWidget.classList.contains("show")).toBe(true)
        expect(contextMenu.nativeWidget.style["left"]).toEqual("320px")
        expect(contextMenu.nativeWidget.style["top"]).toEqual("210px")

        // Click item to execute and close
        cutItem.nativeWidget.click()
        expect(cutTriggered).toEqual(1)
        expect(contextMenu.nativeWidget.classList.contains("show")).toBe(false)

        // 2. Short touch (< 500ms) on mobile does NOT activate context menu
        val shortPressFired = targetButton.nativeWidget.simulateLongPress(140, 160, durationMs = 250)
        expect(shortPressFired).toBe(false)
        expect(contextMenu.nativeWidget.classList.contains("show")).toBe(false)

        // 3. Touch drag (> 10px movement) on mobile cancels long press
        val dragPressFired = targetButton.nativeWidget.simulateLongPress(
            x = 140,
            y = 160,
            durationMs = 600,
            moveDeltaX = 18,
            moveDeltaY = 12
        )
        expect(dragPressFired).toBe(false)
        expect(contextMenu.nativeWidget.classList.contains("show")).toBe(false)

        // 4. Touch long press (>= 500ms, stationary within 10px) on mobile activates context menu
        val longPressFired = targetButton.nativeWidget.simulateLongPress(
            x = 155,
            y = 275,
            durationMs = 520,
            moveDeltaX = 3,
            moveDeltaY = 4
        )
        expect(longPressFired).toBe(true)
        expect(lastEventX).toEqual(155)
        expect(lastEventY).toEqual(275)
        expect(contextMenu.nativeWidget.classList.contains("show")).toBe(true)
        expect(contextMenu.nativeWidget.style["left"]).toEqual("155px")
        expect(contextMenu.nativeWidget.style["top"]).toEqual("275px")
        expect(contextMenu.nativeWidget.parent === app.nativeApplication).toBe(true)

    }


    it("testToolModalPanelWindowAndDockWindowStayOnTopOfOwnerWindow") {

        val factory = WebNativeFactory()
        factory.createApplication()
        val mainWindow = factory.createWindow() as WebWindowImpl
        mainWindow.nativeWidget.id = "studio-main-window"
        mainWindow.showWindow()

        val panelWindow = factory.createWindow() as WebWindowImpl
        panelWindow.configureAsToolModalWindow(
            ownerWindow = mainWindow,
            showInTaskbar = false,
            minimizable = false,
            alwaysOnTopOfOwner = true
        )
        expect(panelWindow.nativeWidget.getAttribute("data-tool-modal")).toEqual("true")
        expect(panelWindow.nativeWidget.getAttribute("data-taskbar-entry")).toEqual("false")
        expect(panelWindow.nativeWidget.getAttribute("data-minimizable")).toEqual("false")
        expect(panelWindow.nativeWidget.getAttribute("data-always-on-top-of-owner")).toEqual("true")
        expect(panelWindow.nativeWidget.getAttribute("data-owner-window")).toEqual("studio-main-window")

        val dockWindow = factory.createDockWindow() as WebDockWindowImpl
        expect(dockWindow.nativeWidget.getAttribute("data-tool-modal")).toEqual("true")
        expect(dockWindow.nativeWidget.getAttribute("data-taskbar-entry")).toEqual("false")
        expect(dockWindow.nativeWidget.getAttribute("data-minimizable")).toEqual("false")
        expect(dockWindow.nativeWidget.getAttribute("data-always-on-top-of-owner")).toEqual("true")
        dockWindow.attachToOwnerWindow(mainWindow)
        expect(dockWindow.nativeWidget.getAttribute("data-owner-window")).toEqual("studio-main-window")

        // Focusing / bringing mainWindow to the front brings all attached panel/dock windows above it
        mainWindow.bringToFront()
        val mainZ = mainWindow.nativeWidget.style["z-index"]?.toIntOrNull() ?: 0
        val panelZ = panelWindow.nativeWidget.style["z-index"]?.toIntOrNull() ?: 0
        val dockZ = dockWindow.nativeWidget.style["z-index"]?.toIntOrNull() ?: 0
        expect(mainZ > 0).toBe(true)
        expect(panelZ > mainZ).toBe(true)
        expect(dockZ > mainZ).toBe(true)

    }


    it("testTabPositionTopBottomAndAdaptiveHybridLayouts") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        factory.createApplication()

        val window = Window("Tab Test")
        val tabContainer = TabContainer()
        tabContainer.addTab("Queue", Container())
        tabContainer.addTab("Shows", Container())
        window.addChild(tabContainer)
        window.show()
        val webTabs = tabContainer.nativeImpl as WebTabContainerImpl

        expect(tabContainer.tabPosition).toEqual(TabPosition.TOP)
        expect(webTabs.currentTabPosition).toEqual(TabPosition.TOP)
        expect(webTabs.nativeWidget.classList.contains(TabPosition.TOP.cssClass)).toBe(true)
        expect(webTabs.nativeWidget.children.first() === webTabs.navListElement).toBe(true)
        expect(webTabs.nativeWidget.children.last() === webTabs.tabContentElement).toBe(true)

        tabContainer.tabPosition = TabPosition.BOTTOM
        expect(tabContainer.tabPosition).toEqual(TabPosition.BOTTOM)
        expect(webTabs.currentTabPosition).toEqual(TabPosition.BOTTOM)
        expect(webTabs.nativeWidget.classList.contains(TabPosition.BOTTOM.cssClass)).toBe(true)
        expect(webTabs.navListElement.classList.contains("mt-auto")).toBe(true)
        expect(webTabs.nativeWidget.children.first() === webTabs.tabContentElement).toBe(true)
        expect(webTabs.nativeWidget.children.last() === webTabs.navListElement).toBe(true)

        // Verify HybridColumnContainer places tabs on bottom on portrait small screens and top on medium/large screens
        val hybridCol = HybridColumnContainer(foldMode = HybridFoldMode.COLLAPSE_ALL_COLUMNS_TO_TABS)
        hybridCol.addColumn(id = "col-a", title = "Col A", component = Container())
        hybridCol.addColumn(id = "col-b", title = "Col B", component = Container())
        hybridCol.addColumn(id = "col-c", title = "Col C", component = Container())

        hybridCol.onResize(390, 844)
        expect(hybridCol.inColumnMode).toBe(false)
        expect(hybridCol.topTabBar.tabPosition).toEqual(TabPosition.BOTTOM)

        hybridCol.onResize(1280, 800)
        expect(hybridCol.inColumnMode).toBe(true)
        expect(hybridCol.topTabBar.tabPosition).toEqual(TabPosition.TOP)

        // Verify HybridSplitNavigationContainer places tabs on bottom on portrait small screens and top on medium/large screens
        val splitNav = HybridSplitNavigationContainer(inColumnMode = false)
        splitNav.addSection(id = "movies", title = "Movies", content = Container())
        splitNav.addSection(id = "shows", title = "TV Shows", content = Container())
        splitNav.addSection(id = "music", title = "Music", content = Container())
        splitNav.addSection(id = "radio", title = "Radio", content = Container())
        splitNav.addSection(id = "podcasts", title = "Podcast", content = Container())
        var searchClicked = 0
        splitNav.addButtonSection(id = "search", title = "Search", icon = "bi-search") {
            searchClicked += 1
        }
        expect(splitNav.topTabLayout.tabPosition).toEqual(TabPosition.BOTTOM)

        window.addChild(splitNav)
        splitNav.inColumnMode = true
        expect(splitNav.topTabLayout.tabPosition).toEqual(TabPosition.TOP)
        val splitWebTabs = splitNav.topTabLayout.nativeImpl as WebTabContainerImpl
        expect(splitWebTabs.navListElement.children.size).toEqual(6)
        expect(splitWebTabs.tabContentElement.children.size).toEqual(5)

    }


    it("testAspectRatioContainerAndWebBootstrapComponents") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        factory.createApplication()

        val ratio16x9 = AspectRatioContainer(BootstrapAspectRatio.RATIO_16X9)
        expect(ratio16x9.hasClass("ratio")).toBe(true)
        expect(ratio16x9.hasClass("ratio-16x9")).toBe(true)
        expect(kotlin.math.abs((ratio16x9.effectiveAspectRatio) - (16f / 9f)) <= (0.001f)).toBe(true)

        val overlayLayered = LayeredContainer()
        val hudLayer = StyledContainer()
        overlayLayered.addFillLayer(hudLayer, zIndex = 10)
        ratio16x9.addChild(overlayLayered)
        overlayLayered.layout.impl.syncLayers()
        val window = Window("Aspect Ratio Test")
        window.addChild(ratio16x9)
        window.show()
        val overlayDom = (overlayLayered.nativeImpl as WebBaseNativeImpl).nativeWidget
        expect(overlayDom.enumClasses.contains("position-relative")).toBe(false)
        expect(overlayDom.classList.contains("position-relative")).toBe(false)
        expect(overlayDom.getStyle("position")).toEqual("absolute")
        expect(overlayDom.getStyle("top")?.removeSuffix("px")).toEqual("0")
        expect(overlayDom.getStyle("left")?.removeSuffix("px")).toEqual("0")
        expect(overlayDom.getStyle("width")).toEqual("100%")
        expect(overlayDom.getStyle("height")).toEqual("100%")

        val customRatio = AspectRatioContainer(widthRatio = 2f, heightRatio = 1f)
        window.addChild(customRatio)
        expect(customRatio.hasClass("ratio")).toBe(true)
        expect(kotlin.math.abs((customRatio.effectiveAspectRatio) - (2f)) <= (0.001f)).toBe(true)
        val customRatioDom = (customRatio.nativeImpl as WebBaseNativeImpl).nativeWidget
        expect(customRatioDom.getStyle("--bs-aspect-ratio")).toEqual("50%")

        val dialog = factory.createDialogWindow() as WebDialogWindowImpl
        dialog.setTitle("Settings")
        expect(dialog.nativeWidget.enumClasses.contains("modal")).toBe(true)
        expect(dialog.modalDialog.classList.contains("modal-dialog")).toBe(true)
        expect(dialog.modalContent.classList.contains("modal-content")).toBe(true)
        expect(dialog.modalHeader.classList.contains("modal-header")).toBe(true)
        expect(dialog.modalBody.classList.contains("modal-body")).toBe(true)

        val navbar = factory.createNavbar() as WebNavbarImpl
        navbar.setBrandTitle("Episode Caster")
        expect(navbar.nativeWidget.enumClasses.contains("navbar")).toBe(true)
        expect(navbar.containerFluid.classList.contains("container-fluid")).toBe(true)
        expect(navbar.brandElement.classList.contains("navbar-brand")).toBe(true)
        expect(navbar.brandElement.textContent).toEqual("Episode Caster")

        val bottomNav = factory.createBottomNavigationBar() as WebBottomNavigationBarImpl
        expect(bottomNav.nativeWidget.enumClasses.contains("navbar")).toBe(true)
        expect(bottomNav.nativeWidget.enumClasses.contains("navbar-bottom")).toBe(true)
        expect(bottomNav.nativeWidget.children.first().classList.contains("nav-pills")).toBe(true)

        val dropdown = factory.createDropdown() as WebDropdownImpl
        dropdown.setLabel("Actions")
        expect(dropdown.nativeWidget.enumClasses.contains("dropdown")).toBe(true)
        expect(dropdown.toggleButton.classList.contains("dropdown-toggle")).toBe(true)
        expect(dropdown.menuList.classList.contains("dropdown-menu")).toBe(true)

        val progress = factory.createProgressBar() as WebProgressBarImpl
        progress.setProgress(0.65f)
        expect(progress.nativeWidget.enumClasses.contains("progress")).toBe(true)
        expect(progress.barElement.classList.contains("progress-bar")).toBe(true)
        expect(progress.barElement.style["width"]).toEqual("65%")

        val popover = factory.createPopover() as WebPopoverImpl
        popover.setTitle("Details")
        popover.setPlacement(Placement.TOP)
        expect(popover.nativeWidget.enumClasses.contains("popover")).toBe(true)
        expect(popover.nativeWidget.classList.contains("bs-popover-top")).toBe(true)
        expect(popover.headerElement.textContent).toEqual("Details")

    }


    it("testDialogBackdropBlurDismissPopupCaptureAndTextInputKeySuppression") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        factory.createApplication()
        com.nexustools.genericui.event.PopupMouseCaptureManager.clear()
        com.nexustools.genericui.event.InputFocusManager.reset()

        // 1. DialogWindow modal backdrop blur + click-outside dismiss vs inside click
        val dialog = factory.createDialogWindow() as WebDialogWindowImpl
        dialog.setTitle("Modal Dialog")
        dialog.setModal(true)
        var dialogClosedCount = 0
        dialog.setOnDialogClosed { dialogClosedCount++ }
        dialog.showDialog(null)
        expect(dialog.isVisible()).toBe(true)
        expect(dialog.backdropElement.style["backdrop-filter"]).toEqual("blur(6px)")
        expect(dialog.backdropElement.style["-webkit-backdrop-filter"]).toEqual("blur(6px)")
        expect(dialog.nativeWidget.style["backdrop-filter"]).toBeNull()
        expect(dialog.nativeWidget.style["-webkit-backdrop-filter"]).toBeNull()
        expect(dialog.nativeWidget.style["background-color"]).toEqual("transparent")

        // Clicking inside modalDialog should NOT dismiss the dialog
        dialog.nativeWidget.dispatchFromBrowser("click", dialog.modalBody)
        expect(dialog.isVisible()).toBe(true)
        expect(dialogClosedCount).toEqual(0)

        // Clicking on nativeWidget backdrop outside modalDialog SHOULD dismiss the dialog
        dialog.nativeWidget.dispatchFromBrowser("click", dialog.nativeWidget)
        expect(dialog.isVisible()).toBe(false)
        expect(dialogClosedCount).toEqual(1)

        // 2. PopupMouseCaptureManager on component with hookMouseWhenPopupVisible = true
        val rootContainer = Container()
        val popupPanel = StyledContainer().apply {
            isVisible = false
            hookMouseWhenPopupVisible = true
        }
        val insideButton = com.nexustools.genericui.component.action.Button("Inside").apply {
            // attached inside popupPanel
        }
        val outsideButton = com.nexustools.genericui.component.action.Button("Outside")
        var insideClicks = 0
        var outsideClicks = 0
        insideButton.onClick = { insideClicks++ }
        outsideButton.onClick = { outsideClicks++ }
        popupPanel.addChild(insideButton)
        rootContainer.addChild(popupPanel)
        rootContainer.addChild(outsideButton)
        val hostWindow = Window("Popup Capture Host")
        hostWindow.addChild(rootContainer)
        hostWindow.show()

        popupPanel.isVisible = true
        expect(com.nexustools.genericui.event.PopupMouseCaptureManager.hasActivePopup).toBe(true)

        // Clicking inside the popup should trigger insideButton and keep popup visible
        val insideDom = (insideButton.nativeImpl as WebBaseNativeImpl).nativeWidget
        insideDom.dispatchEvent("click")
        expect(insideClicks).toEqual(1)
        expect(popupPanel.isVisible).toBe(true)
        expect(com.nexustools.genericui.event.PopupMouseCaptureManager.hasActivePopup).toBe(true)

        // Clicking outsideButton while popup is open should dismiss popup and swallow outsideButton's click
        val outsideDom = (outsideButton.nativeImpl as WebBaseNativeImpl).nativeWidget
        outsideDom.dispatchEvent("click")
        expect(popupPanel.isVisible).toBe(false)
        expect(com.nexustools.genericui.event.PopupMouseCaptureManager.hasActivePopup).toBe(false)
        expect(outsideClicks).toEqual(0)

        // Subsequent click on outsideButton now fires normally
        outsideDom.dispatchEvent("click")
        expect(outsideClicks).toEqual(1)

        // 2b. Direct PopupMouseCaptureManager.registerPopup (without custom hitTester) + nested subtree & same-gesture protection
        val directPopup = StyledContainer().apply {
            isVisible = false
            style.width = com.nexustools.genericui.style.css.CssLength.px(200f)
            style.height = com.nexustools.genericui.style.css.CssLength.px(200f)
        }
        val nestedRow = Container()
        val deepChildBtn = com.nexustools.genericui.component.action.Button("Deep Option")
        var deepClicks = 0
        deepChildBtn.onClick = { deepClicks++ }
        nestedRow.addChild(deepChildBtn)
        directPopup.addChild(nestedRow)
        rootContainer.addChild(directPopup)

        // Simulate opening directPopup during a pointerdown gesture, followed by click on the trigger button
        outsideDom.dispatchEvent("pointerdown")
        directPopup.isVisible = true
        com.nexustools.genericui.event.PopupMouseCaptureManager.registerPopup(directPopup) {
            directPopup.isVisible = false
        }
        outsideDom.dispatchEvent("pointerup")
        outsideDom.dispatchEvent("click")
        // Same-gesture click on the trigger button must NOT immediately dismiss directPopup
        expect(directPopup.isVisible).toBe(true)
        expect(com.nexustools.genericui.event.PopupMouseCaptureManager.hasActivePopup).toBe(true)

        // Clicking a deeply nested child inside directPopup must NOT dismiss directPopup
        val deepChildDom = (deepChildBtn.nativeImpl as WebBaseNativeImpl).nativeWidget
        deepChildDom.dispatchEvent("pointerdown")
        deepChildDom.dispatchEvent("pointerup")
        deepChildDom.dispatchEvent("click")
        expect(deepClicks).toEqual(1)
        expect(directPopup.isVisible).toBe(true)

        // Clicking outsideButton with NaN coordinates must dismiss directPopup even when directPopup.bounds starts at (0,0)
        outsideDom.dispatchEvent("click")
        expect(directPopup.isVisible).toBe(false)
        expect(com.nexustools.genericui.event.PopupMouseCaptureManager.hasActivePopup).toBe(false)

        // 3. TextInput focus suppresses window/component shortcut key events
        val textField = com.nexustools.genericui.component.form.TextField()
        rootContainer.addChild(textField)
        var shortcutTriggered = 0
        rootContainer.onKeyDown = { shortcutTriggered++ }

        val rootDom = (rootContainer.nativeImpl as WebBaseNativeImpl).nativeWidget
        val inputDom = (textField.nativeImpl as WebBaseNativeImpl).nativeWidget

        rootDom.dispatchEvent("keydown", com.nexustools.genericui.event.KeyEvent(key = " ", code = "Space"))
        expect(shortcutTriggered).toEqual(1)

        // Focus text input -> shortcut key events on non-input components must be ignored
        inputDom.dispatchEvent("focus")
        expect(com.nexustools.genericui.event.InputFocusManager.isTypingInTextInput).toBe(true)
        rootDom.dispatchEvent("keydown", com.nexustools.genericui.event.KeyEvent(key = " ", code = "Space"))
        expect(shortcutTriggered).toEqual(1)

        // Blur text input -> shortcut key events resume working
        inputDom.dispatchEvent("blur")
        expect(com.nexustools.genericui.event.InputFocusManager.isTypingInTextInput).toBe(false)
        rootDom.dispatchEvent("keydown", com.nexustools.genericui.event.KeyEvent(key = " ", code = "Space"))
        expect(shortcutTriggered).toEqual(2)

    }


    it("testElementFullscreenExitOnSingleClickAfterViewportResize") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        factory.createApplication()
        val window = Window("Fullscreen Test")
        val primaryVideoStack = LayeredContainer()
        var fullscreenChangedCalls = 0
        var lastElementFullscreenState = false
        primaryVideoStack.onFullscreenChanged = { isFs ->
            fullscreenChangedCalls++
            lastElementFullscreenState = isFs
        }
        window.addChild(primaryVideoStack)
        window.show()

        // 1. Enter element fullscreen via toggleFullscreen()
        val entered = primaryVideoStack.toggleFullscreen()
        expect(entered).toBe(true)
        expect(primaryVideoStack.isFullscreen()).toBe(true)
        expect(window.isFullscreen()).toBe(true)
        expect(window.fullscreenElement === primaryVideoStack).toBe(true)
        expect(lastElementFullscreenState).toBe(true)
        expect(fullscreenChangedCalls).toEqual(1)

        // 2. Simulate browser viewport resize into fullscreen dimensions (e.g., 1920x1080) and post-layout pass
        val webWinImpl = window.nativeImpl as WebWindowImpl
        webWinImpl.setWindowSize(com.nexustools.genericui.geometry.Size(1920, 1080))
        webWinImpl.notifyPostLayoutResize()

        // Fullscreen state MUST remain true after viewport resize!
        expect(primaryVideoStack.isFullscreen()).toBe(true)
        expect(window.isFullscreen()).toBe(true)
        expect(window.fullscreenElement === primaryVideoStack).toBe(true)
        expect(lastElementFullscreenState).toBe(true)
        expect(fullscreenChangedCalls).toEqual(1)

        // 3. Clicking the fullscreen button ONCE must exit fullscreen immediately
        val exited = primaryVideoStack.toggleFullscreen()
        expect(exited).toBe(false)
        expect(primaryVideoStack.isFullscreen()).toBe(false)
        expect(window.isFullscreen()).toBe(false)
        expect(lastElementFullscreenState).toBe(false)
        expect(fullscreenChangedCalls).toEqual(2)

        // 4. Also verify browser-initiated fullscreen exit (e.g., Escape key firing fullscreenchange -> false)
        expect(primaryVideoStack.toggleFullscreen()).toBe(true)
        expect(primaryVideoStack.isFullscreen()).toBe(true)
        WebBrowserDomBridge.dispatchFullscreenChange(false)
        expect(primaryVideoStack.isFullscreen()).toBe(false)
        expect(window.isFullscreen()).toBe(false)
        expect(lastElementFullscreenState).toBe(false)

    }


    it("testWebTextFieldFloatingLabelWrapperLifecycleAndControls") {

        val factory = WebNativeFactory()
        expect(factory.displayDensityScale).toEqual(1f)
        GenericUI.activeFactory = factory
        factory.createApplication()

        val window = Window("Form Label Test")
        val rootContainer = Container()
        window.setContent(rootContainer)
        window.show()

        val rootDom = (rootContainer.nativeImpl as WebBaseNativeImpl).nativeWidget
        val serverField = TextField(value = "", placeholder = "", label = "Server Address")
        val passField = PasswordField(placeholder = "Token", label = "Password")
        val portField = NumberField(numericValue = 8080.0, label = "Port")
        rootContainer.addChild(serverField)
        rootContainer.addChild(passField)
        rootContainer.addChild(portField)

        val serverImpl = serverField.nativeImpl as WebTextInputImpl
        val serverInputDom = serverImpl.nativeWidget
        expect(serverInputDom.tagName).toEqual("input")
        expect(serverImpl.getLabel()).toEqual("Server Address")
        expect(serverInputDom.attributes["placeholder"]).toEqual(" ")
        expect(rootDom.children[0].className).toEqual("form-floating")
        val labelEl = rootDom.children[0].children.firstOrNull { it.tagName == "label" }
        expect(labelEl != null && labelEl.textContent == "Server Address").toBe(true)
        expect(labelEl?.attributes?.get("for")).toEqual(serverInputDom.id)

        // Updating custom id updates <label for="...">
        serverImpl.setAttribute("id", "custom-server-input")
        expect(serverInputDom.id).toEqual("custom-server-input")
        expect(labelEl?.attributes?.get("for")).toEqual("custom-server-input")

        // Hiding hides the floating wrapper as well
        serverField.isVisible = false
        expect(rootDom.children[0].style["display"]).toEqual("none")
        serverField.isVisible = true
        expect(rootDom.children[0].style.containsKey("display")).toBe(false)

        // Clearing label unwraps back to bare <input> in-place at index 0
        serverField.label = null
        expect(rootDom.children[0] === serverInputDom).toBe(true)
        expect(serverInputDom.attributes.containsKey("placeholder")).toBe(false)

        // Re-setting label wraps cleanly again at index 0
        serverField.label = "Host"
        expect(rootDom.children[0].className).toEqual("form-floating")
        expect(rootDom.children[0].children.first { it.tagName == "label" }.textContent).toEqual("Host")

        val passWrapper = rootDom.children[1]
        expect(passWrapper.className).toEqual("form-floating")
        expect((passField.nativeImpl as WebBaseNativeImpl).nativeWidget.attributes["type"]).toEqual("password")
        expect(passWrapper.children.first { it.tagName == "label" }.textContent).toEqual("Password")

        val portWrapper = rootDom.children[2]
        expect(portWrapper.className).toEqual("form-floating")
        expect(portWrapper.children.first { it.tagName == "label" }.textContent).toEqual("Port")

    }


    it("testStyledButtonAndStyledContainerBackdropFilterAndCompositorPromotion") {

        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        factory.createApplication()

        val window = Window("Backdrop Filter Test")
        val root = Container()
        window.setContent(root)
        window.show()

        val glassBtn = com.nexustools.genericui.component.action.styled.StyledButton("Glass").apply {
            style.backdropFilter = com.nexustools.genericui.style.css.CssFilter.blur(com.nexustools.genericui.style.css.CssLength.px(8f))
        }
        val glassBox = StyledContainer().apply {
            style.backdropFilter = com.nexustools.genericui.style.css.CssFilter.blur(com.nexustools.genericui.style.css.CssLength.px(10f))
        }
        root.addChild(glassBtn)
        root.addChild(glassBox)

        val btnImpl = glassBtn.nativeImpl as WebStyledButtonImpl
        val btnDom = btnImpl.nativeWidget
        expect(btnDom.getStyle("backdrop-filter")).toEqual("blur(8px)")
        expect(btnDom.getStyle("-webkit-backdrop-filter")).toEqual("blur(8px)")
        expect(btnDom.getStyle("transform")).toEqual("translateZ(0)")

        glassBtn.style.backdropFilter = null
        expect(btnDom.getStyle("backdrop-filter")).toBeNull()
        expect(btnDom.getStyle("-webkit-backdrop-filter")).toBeNull()
        expect(btnDom.getStyle("transform")).toBeNull()

        // Existing transform is preserved when promoting & clearing compositor layer
        btnDom.setStyle("transform", "scale(1.05)")
        glassBtn.style.backdropFilter = com.nexustools.genericui.style.css.CssFilter.blur(com.nexustools.genericui.style.css.CssLength.px(12f))
        expect(btnDom.getStyle("backdrop-filter")).toEqual("blur(12px)")
        expect(btnDom.getStyle("-webkit-backdrop-filter")).toEqual("blur(12px)")
        expect(btnDom.getStyle("transform")).toEqual("scale(1.05) translateZ(0)")

        glassBtn.style.backdropFilter = null
        expect(btnDom.getStyle("transform")).toEqual("scale(1.05)")

        val boxImpl = glassBox.nativeImpl as WebStyledContainerImpl
        expect(boxImpl.nativeWidget.getStyle("backdrop-filter")).toEqual("blur(10px)")
        expect(boxImpl.nativeWidget.getStyle("-webkit-backdrop-filter")).toEqual("blur(10px)")
        expect(boxImpl.nativeWidget.getStyle("transform")).toEqual("translateZ(0)")

    }

    it("testButtonTabFiresOnceAndTabIconsUseCenteredFlexAndDefaultCssRules") {
        val prevFactory = GenericUI.activeFactory
        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        val window = Window("ButtonTab Test")
        try {
            val container = TabContainer()
            val regularTab = com.nexustools.genericui.component.tabs.Tab(
                tabId = "queue",
                title = "Queue",
                icon = "<svg viewBox=\"0 0 16 16\"></svg>",
                iconPlacement = TabIconPlacement.START
            )
            container.addTab(regularTab, com.nexustools.genericui.component.typography.Text("Queue"))

            var musicClicks = 0
            val musicTab = ButtonTab("Music", id = "music", icon = "<svg viewBox=\"0 0 16 16\"></svg>") {
                musicClicks++
            }
            musicTab.iconPlacement = TabIconPlacement.TOP
            container.addButtonTab(musicTab)

            window.addChild(container)
            window.show(factory)
            val regularWebTab = regularTab.nativeImpl as WebTabImpl
            val musicWebTab = musicTab.nativeImpl as WebTabImpl

            expect(regularWebTab.buttonElement.classList.contains("d-inline-flex")).toBe(true)
            expect(regularWebTab.buttonElement.classList.contains("align-items-center")).toBe(true)
            expect(regularWebTab.buttonElement.classList.contains("justify-content-center")).toBe(true)

            expect(musicWebTab.buttonElement.classList.contains("d-flex")).toBe(true)
            expect(musicWebTab.buttonElement.classList.contains("flex-column")).toBe(true)
            expect(musicWebTab.buttonElement.classList.contains("align-items-center")).toBe(true)
            expect(musicWebTab.buttonElement.classList.contains("justify-content-center")).toBe(true)

            expect(musicWebTab.hasClickListener()).toBe(true)
            musicWebTab.buttonElement.click()
            expect(musicClicks).toEqual(1)

            // Simulated bubble click on nativeWidget must NOT double-fire tabClickAction
            musicWebTab.nativeWidget.click()
            expect(musicClicks).toEqual(1)

            expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains(".styled-slider-knob")).toBe(true)
            expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains(".pip-content-slot > *")).toBe(true)
            expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains(".nav-link .tab-icon > svg")).toBe(true)
        } finally {
            window.dispose()
            GenericUI.activeFactory = prevFactory
        }
    }
}
