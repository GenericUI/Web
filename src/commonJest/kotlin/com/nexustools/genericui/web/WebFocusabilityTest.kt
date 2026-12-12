package com.nexustools.genericui.web

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.form.CheckBox
import com.nexustools.genericui.component.form.Select
import com.nexustools.genericui.component.form.SelectOption
import com.nexustools.genericui.component.form.TextField
import com.nexustools.genericui.component.layout.Container
import com.nexustools.genericui.component.layout.HStack
import com.nexustools.genericui.component.layout.VStack
import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.component.typography.Text
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.core.NativeFactory
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webFocusabilitySuite: JestSuiteNode = jestSuite("WebFocusabilityTest") {
    var savedActiveFactory: NativeFactory? = null

    beforeEach {
        savedActiveFactory = GenericUI.activeFactory
        Application.current?.dispose()
        GenericUI.activeFactory = null
    }

    afterEach {
        Application.current?.dispose()
        GenericUI.activeFactory = savedActiveFactory
    }

    it("focusableControlsAndContainerInitiallyHaveNoTabIndexAttribute") {
        val factory = WebNativeFactory()
        GenericUI.initialize(factory)

        val button = Button("Save")
        val checkBox = CheckBox("Subscribe")
        val textField = TextField(placeholder = "Name")
        val select = Select(listOf(SelectOption("one", "One")))
        val container = Container()

        container.addChild(button)
        container.addChild(checkBox)
        container.addChild(textField)
        container.addChild(select)

        val window = Window("Initial Focusability").apply { setContent(container) }
        window.show(factory)

        val buttonDom = (button.nativeImpl as WebBaseNativeImpl).nativeWidget
        val checkBoxImpl = checkBox.nativeImpl as WebCheckboxImpl
        val textFieldDom = (textField.nativeImpl as WebBaseNativeImpl).nativeWidget
        val selectDom = (select.nativeImpl as WebBaseNativeImpl).nativeWidget
        val containerDom = (container.nativeImpl as WebBaseContainerNativeImpl).nativeWidget

        expect(buttonDom.hasAttribute("tabindex")).toBe(false)
        expect(buttonDom.getAttribute("tabindex")).toBeNull()
        expect(buttonDom.tabIndex).toEqual(0)

        expect(checkBoxImpl.inputElement.hasAttribute("tabindex")).toBe(false)
        expect(checkBoxImpl.inputElement.getAttribute("tabindex")).toBeNull()
        expect(checkBoxImpl.inputElement.tabIndex).toEqual(0)

        expect(textFieldDom.hasAttribute("tabindex")).toBe(false)
        expect(textFieldDom.getAttribute("tabindex")).toBeNull()
        expect(textFieldDom.tabIndex).toEqual(0)

        expect(selectDom.hasAttribute("tabindex")).toBe(false)
        expect(selectDom.getAttribute("tabindex")).toBeNull()
        expect(selectDom.tabIndex).toEqual(0)

        expect(containerDom.hasAttribute("tabindex")).toBe(false)
        expect(containerDom.getAttribute("tabindex")).toBeNull()
        expect(containerDom.tabIndex).toEqual(0)
    }

    it("setFocusableFalseSetsMinusOneAndTrueRemovesTabIndexCompletely") {
        val factory = WebNativeFactory()
        GenericUI.initialize(factory)

        val button = Button("Action")
        val checkBox = CheckBox("Agree")
        val root = VStack().apply {
            addChild(button)
            addChild(checkBox)
        }
        val window = Window("Toggle Focusability").apply { setContent(root) }
        window.show(factory)

        val rootDom = (root.nativeImpl as WebBaseContainerNativeImpl).nativeWidget
        val buttonImpl = button.nativeImpl as WebBaseNativeImpl
        val buttonDom = buttonImpl.nativeWidget
        val checkBoxImpl = checkBox.nativeImpl as WebCheckboxImpl

        button.setFocusable(false)
        expect(buttonDom.getAttribute("tabindex")).toEqual("-1")
        expect(buttonDom.tabIndex).toEqual(-1)
        expect(WebBrowserDomBridge.findFocusableDescendants(rootDom).any { it === buttonDom }).toBe(false)

        buttonImpl.setFocusedState(true)
        expect(buttonImpl.isFocusedState()).toBe(false)
        buttonDom.dispatchEvent("focus")
        expect(buttonImpl.isFocusedState()).toBe(false)

        button.setFocusable(true)
        expect(buttonDom.hasAttribute("tabindex")).toBe(false)
        expect(buttonDom.getAttribute("tabindex")).toBeNull()
        expect(buttonDom.tabIndex).toEqual(0)
        expect(WebBrowserDomBridge.findFocusableDescendants(rootDom).any { it === buttonDom }).toBe(true)

        checkBox.setFocusable(false)
        expect(checkBoxImpl.inputElement.getAttribute("tabindex")).toEqual("-1")
        expect(checkBoxImpl.inputElement.tabIndex).toEqual(-1)
        expect(WebBrowserDomBridge.findFocusableDescendants(rootDom).any { it === checkBoxImpl.inputElement }).toBe(false)

        checkBox.setFocusable(true)
        expect(checkBoxImpl.inputElement.hasAttribute("tabindex")).toBe(false)
        expect(checkBoxImpl.inputElement.getAttribute("tabindex")).toBeNull()
        expect(checkBoxImpl.inputElement.tabIndex).toEqual(0)
        expect(WebBrowserDomBridge.findFocusableDescendants(rootDom).any { it === checkBoxImpl.inputElement }).toBe(true)
    }

    it("containerSetFocusablePropagatesToDescendantsAndPreservesSelfDisabledChild") {
        val factory = WebNativeFactory()
        GenericUI.initialize(factory)

        val btnEnabled = Button("Enabled")
        val btnSelfDisabled = Button("Self Disabled").apply {
            setFocusable(false)
        }
        val nestedBtn = Button("Nested")
        val nestedHStack = HStack().apply {
            addChild(nestedBtn)
        }
        val text = Text("Static text")
        val container = VStack().apply {
            addChild(btnEnabled)
            addChild(btnSelfDisabled)
            addChild(nestedHStack)
            addChild(text)
        }

        val root = Container().apply {
            addChild(container)
        }
        val window = Window("Container Focusability").apply { setContent(root) }
        window.show(factory)

        val rootDom = (root.nativeImpl as WebBaseContainerNativeImpl).nativeWidget
        val containerDom = (container.nativeImpl as WebBaseContainerNativeImpl).nativeWidget
        val nestedHStackDom = (nestedHStack.nativeImpl as WebBaseContainerNativeImpl).nativeWidget
        val btnEnabledDom = (btnEnabled.nativeImpl as WebBaseNativeImpl).nativeWidget
        val btnSelfDisabledDom = (btnSelfDisabled.nativeImpl as WebBaseNativeImpl).nativeWidget
        val nestedBtnDom = (nestedBtn.nativeImpl as WebBaseNativeImpl).nativeWidget
        val textDom = (text.nativeImpl as WebBaseNativeImpl).nativeWidget

        expect(btnSelfDisabledDom.getAttribute("tabindex")).toEqual("-1")
        expect(btnSelfDisabledDom.tabIndex).toEqual(-1)

        container.setFocusable(false)

        expect(containerDom.hasAttribute("inert")).toBe(false)
        expect(containerDom.getAttribute("tabindex")).toEqual("-1")
        expect(containerDom.tabIndex).toEqual(-1)
        expect(nestedHStackDom.getAttribute("tabindex")).toEqual("-1")
        expect(nestedHStackDom.tabIndex).toEqual(-1)
        expect(btnEnabledDom.getAttribute("tabindex")).toEqual("-1")
        expect(btnEnabledDom.tabIndex).toEqual(-1)
        expect(btnSelfDisabledDom.getAttribute("tabindex")).toEqual("-1")
        expect(btnSelfDisabledDom.tabIndex).toEqual(-1)
        expect(nestedBtnDom.getAttribute("tabindex")).toEqual("-1")
        expect(nestedBtnDom.tabIndex).toEqual(-1)
        expect(textDom.hasAttribute("tabindex")).toBe(false)

        val focusablesWhenDisabled = WebBrowserDomBridge.findFocusableDescendants(rootDom)
        expect(focusablesWhenDisabled.any { it === containerDom }).toBe(false)
        expect(focusablesWhenDisabled.any { it === nestedHStackDom }).toBe(false)
        expect(focusablesWhenDisabled.any { it === btnEnabledDom }).toBe(false)
        expect(focusablesWhenDisabled.any { it === btnSelfDisabledDom }).toBe(false)
        expect(focusablesWhenDisabled.any { it === nestedBtnDom }).toBe(false)

        container.setFocusable(true)

        expect(containerDom.hasAttribute("tabindex")).toBe(false)
        expect(containerDom.tabIndex).toEqual(0)
        expect(nestedHStackDom.hasAttribute("tabindex")).toBe(false)
        expect(nestedHStackDom.tabIndex).toEqual(0)
        expect(btnEnabledDom.hasAttribute("tabindex")).toBe(false)
        expect(btnEnabledDom.tabIndex).toEqual(0)
        expect(nestedBtnDom.hasAttribute("tabindex")).toBe(false)
        expect(nestedBtnDom.tabIndex).toEqual(0)
        expect(textDom.hasAttribute("tabindex")).toBe(false)

        // Self-disabled button must retain tabindex="-1"
        expect(btnSelfDisabledDom.getAttribute("tabindex")).toEqual("-1")
        expect(btnSelfDisabledDom.tabIndex).toEqual(-1)

        val focusablesWhenRestored = WebBrowserDomBridge.findFocusableDescendants(rootDom)
        expect(focusablesWhenRestored.any { it === btnEnabledDom }).toBe(true)
        expect(focusablesWhenRestored.any { it === nestedBtnDom }).toBe(true)
        expect(focusablesWhenRestored.any { it === btnSelfDisabledDom }).toBe(false)
    }

    it("compositeWidgetsRouteTabIndexToInnerFocusTargetsAndUnownedButtons") {
        val dropdownImpl = WebDropdownImpl()
        dropdownImpl.setItems(listOf("a" to "Alpha", "b" to "Beta"))
        expect(dropdownImpl.toggleButton.hasAttribute("tabindex")).toBe(false)

        dropdownImpl.setFocusable(false)
        expect(dropdownImpl.nativeWidget.getAttribute("tabindex")).toEqual("-1")
        expect(dropdownImpl.toggleButton.getAttribute("tabindex")).toEqual("-1")
        expect(WebBrowserDomBridge.findFocusableDescendants(dropdownImpl.nativeWidget).isEmpty()).toBe(true)

        dropdownImpl.setItems(listOf("c" to "Gamma"))
        val gammaBtn = dropdownImpl.menuList.children.first().children.first()
        expect(gammaBtn.getAttribute("tabindex")).toEqual("-1")
        expect(gammaBtn.tabIndex).toEqual(-1)

        dropdownImpl.setFocusable(true)
        expect(dropdownImpl.nativeWidget.hasAttribute("tabindex")).toBe(false)
        expect(dropdownImpl.toggleButton.hasAttribute("tabindex")).toBe(false)
        expect(gammaBtn.hasAttribute("tabindex")).toBe(false)

        val menuImpl = WebMenuImpl()
        menuImpl.setFocusable(false)
        expect(menuImpl.nativeWidget.getAttribute("tabindex")).toEqual("-1")
        expect(menuImpl.toggleButton.getAttribute("tabindex")).toEqual("-1")
        menuImpl.setFocusable(true)
        expect(menuImpl.nativeWidget.hasAttribute("tabindex")).toBe(false)
        expect(menuImpl.toggleButton.hasAttribute("tabindex")).toBe(false)

        val tabImpl = WebTabImpl(initialClosable = true)
        val closeBtn = tabImpl.buttonElement.children.first { it.hasClass("btn-close") }
        tabImpl.setFocusable(false)
        expect(tabImpl.nativeWidget.getAttribute("tabindex")).toEqual("-1")
        expect(tabImpl.buttonElement.getAttribute("tabindex")).toEqual("-1")
        expect(closeBtn.getAttribute("tabindex")).toEqual("-1")
        expect(WebBrowserDomBridge.findFocusableDescendants(tabImpl.nativeWidget).isEmpty()).toBe(true)
        tabImpl.setFocusable(true)
        expect(tabImpl.nativeWidget.hasAttribute("tabindex")).toBe(false)
        expect(tabImpl.buttonElement.hasAttribute("tabindex")).toBe(false)
        expect(closeBtn.hasAttribute("tabindex")).toBe(false)

        val navBarImpl = WebBottomNavigationBarImpl()
        navBarImpl.setFocusable(false)
        navBarImpl.setItems(listOf(Triple("home", "Home", null), Triple("settings", "Settings", null)))
        expect(navBarImpl.nativeWidget.getAttribute("tabindex")).toEqual("-1")
        expect(WebBrowserDomBridge.findFocusableDescendants(navBarImpl.nativeWidget).isEmpty()).toBe(true)
        navBarImpl.setFocusable(true)
        expect(navBarImpl.nativeWidget.hasAttribute("tabindex")).toBe(false)
        expect(WebBrowserDomBridge.findFocusableDescendants(navBarImpl.nativeWidget).size).toEqual(2)
    }
}
