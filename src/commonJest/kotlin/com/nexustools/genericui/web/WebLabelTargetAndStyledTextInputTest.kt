package com.nexustools.genericui.web

import com.nexustools.genericui.component.form.CheckBox
import com.nexustools.genericui.component.form.RadioButton
import com.nexustools.genericui.component.form.Switch
import com.nexustools.genericui.component.form.TextArea
import com.nexustools.genericui.component.form.TextField
import com.nexustools.genericui.component.form.styled.StyledTextArea
import com.nexustools.genericui.component.form.styled.StyledTextField
import com.nexustools.genericui.component.layout.Column
import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.component.typography.Label
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.core.NativeFactory
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.bootstrap.FontWeight
import com.nexustools.genericui.enums.css.CssBorderStyle
import com.nexustools.genericui.enums.css.CssGenericFontFamily
import com.nexustools.genericui.geometry.EdgeInsets
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssFontFamily
import com.nexustools.genericui.style.gradient.Gradient.GradientStop
import com.nexustools.genericui.style.gradient.Gradient.LinearGradient
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webLabelTargetAndStyledTextInputSuite: JestSuiteNode = jestSuite("WebLabelTargetAndStyledTextInputTest") {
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


    it("labelTargetSetsUniqueIdOnInputsAndCheckboxesAndForOnLabelWithoutDuplicateClickListener") {

        val factory = WebNativeFactory()
        GenericUI.initialize(factory)

        val textField = TextField(placeholder = "Email")
        val styledField = StyledTextField(placeholder = "Username")
        val checkBox = CheckBox("Subscribe")
        val switchControl = Switch("Dark mode")
        val radioButton = RadioButton(optionValue = "pro", label = "Pro tier")

        val textLabel = Label("Email", target = textField)
        val styledLabel = Label("Username", target = styledField)
        val cbLabel = Label("Subscribe label", target = checkBox)
        val switchLabel = Label("Switch label", target = switchControl)
        val radioLabel = Label("Radio label", target = radioButton)

        val root = Column().apply {
            addChild(textLabel)
            addChild(textField)
            addChild(styledLabel)
            addChild(styledField)
            addChild(cbLabel)
            addChild(checkBox)
            addChild(switchLabel)
            addChild(switchControl)
            addChild(radioLabel)
            addChild(radioButton)
        }
        val window = Window("Web Label Target Test").apply { setContent(root) }
        window.show(factory)

        val textImpl = textField.nativeImpl as WebTextInputImpl
        val styledImpl = styledField.nativeImpl as WebStyledTextInputImpl
        val cbImpl = checkBox.nativeImpl as WebCheckboxImpl
        val switchImpl = switchControl.nativeImpl as WebCheckboxImpl
        val radioImpl = radioButton.nativeImpl as WebCheckboxImpl

        val textLabelImpl = textLabel.nativeImpl as WebTextImpl
        val styledLabelImpl = styledLabel.nativeImpl as WebTextImpl
        val cbLabelImpl = cbLabel.nativeImpl as WebTextImpl
        val switchLabelImpl = switchLabel.nativeImpl as WebTextImpl
        val radioLabelImpl = radioLabel.nativeImpl as WebTextImpl

        expect(textImpl.nativeWidget.id.isNotBlank()).toBe(true)
        expect(textLabelImpl.nativeWidget.getAttribute("for")).toEqual(textImpl.nativeWidget.id)
        expect(textLabelImpl.hasClickListener()).toBe(false)
        expect(textLabelImpl.nativeWidget.toOuterHtml().contains("for=\"${textImpl.nativeWidget.id}\"")).toBe(true)

        expect(styledImpl.nativeWidget.id.isNotBlank()).toBe(true)
        expect(styledLabelImpl.nativeWidget.getAttribute("for")).toEqual(styledImpl.nativeWidget.id)
        expect(styledLabelImpl.hasClickListener()).toBe(false)

        // Checkbox / Switch / RadioButton route `id` exclusively to inner <input>, never wrapper <div>
        expect(cbImpl.nativeWidget.id).toEqual("")
        expect(cbImpl.nativeWidget.getAttribute("id")).toBeNull()
        expect(cbImpl.inputElement.id.isNotBlank()).toBe(true)
        expect(cbLabelImpl.nativeWidget.getAttribute("for")).toEqual(cbImpl.inputElement.id)
        expect(cbImpl.labelElement.getAttribute("for")).toEqual(cbImpl.inputElement.id)
        expect(cbLabelImpl.hasClickListener()).toBe(false)
        expect(cbImpl.inputElement.toOuterHtml().contains("id=\"${cbImpl.inputElement.id}\"")).toBe(true)

        expect(switchImpl.nativeWidget.id).toEqual("")
        expect(switchImpl.nativeWidget.getAttribute("id")).toBeNull()
        expect(switchImpl.inputElement.id.isNotBlank()).toBe(true)
        expect(switchLabelImpl.nativeWidget.getAttribute("for")).toEqual(switchImpl.inputElement.id)

        expect(radioImpl.nativeWidget.id).toEqual("")
        expect(radioImpl.nativeWidget.getAttribute("id")).toBeNull()
        expect(radioImpl.inputElement.id.isNotBlank()).toBe(true)
        expect(radioLabelImpl.nativeWidget.getAttribute("for")).toEqual(radioImpl.inputElement.id)

        val ids = setOf(
            textImpl.nativeWidget.id,
            styledImpl.nativeWidget.id,
            cbImpl.inputElement.id,
            switchImpl.inputElement.id,
            radioImpl.inputElement.id
        )
        expect(ids.size).toEqual(5)

        // Focus state updates cleanly on target controls & checkbox input
        textField.isFocused = true
        expect(textImpl.isFocusedState()).toBe(true)
        checkBox.isFocused = true
        expect(cbImpl.isFocusedState()).toBe(true)
        expect(cbImpl.nativeWidget.children.first()).toEqual(cbImpl.inputElement)

        // Clearing target removes `for` cleanly
        textLabel.target = null
        cbLabel.target = null
        expect(textLabelImpl.nativeWidget.getAttribute("for")).toBeNull()
        expect(textLabelImpl.nativeWidget.toOuterHtml().contains("for=")).toBe(false)
        expect(cbLabelImpl.nativeWidget.getAttribute("for")).toBeNull()

        expect(styledImpl.nativeWidget.id).not.toEqual(textImpl.nativeWidget.id)
        window.dispose()

    }


    it("styledTextInputAppliesVisualSpecsWithoutAffectingPlainInputsAndIgnoresBootstrapType") {

        val factory = WebNativeFactory()
        GenericUI.initialize(factory)

        val plainField = TextField(placeholder = "Plain")
        val plainArea = TextArea(placeholder = "Plain area")

        val gradient = LinearGradient(
            angleDegrees = 90f,
            stops = listOf(
                GradientStop(RgbaColor(20, 30, 55, 230), 0f),
                GradientStop(RgbaColor(45, 70, 120, 230), 1f)
            )
        )
        val styledField = StyledTextField(placeholder = "Search...").apply {
            bootstrap.type = BootstrapType.DANGER
            style.backgroundImage = com.nexustools.genericui.style.css.CssBackgroundImage.fromGradient(gradient)
            style.borderWidth = com.nexustools.genericui.style.css.CssEdgeLengths.all(com.nexustools.genericui.style.css.CssLength.px(2f))
            style.borderColor = RgbaColor(110, 180, 255, 255)
            style.borderStyle = CssBorderStyle.SOLID
            style.borderRadius = com.nexustools.genericui.style.css.CssCornerRadii.px(999f)
            style.color = RgbaColor(245, 248, 255, 255)
            style.setCustomProperty(
                "--placeholder-color",
                com.nexustools.genericui.style.css.CssCustomPropertyValue.Color(RgbaColor(160, 185, 220, 255))
            )
            style.fontFamily = CssFontFamily.generic(CssGenericFontFamily.MONOSPACE)
            style.fontSize = com.nexustools.genericui.style.css.CssLength.px(15f)
            style.fontWeight = FontWeight.SEMIBOLD
            style.padding = com.nexustools.genericui.style.css.CssEdgeLengths.symmetric(
                com.nexustools.genericui.style.css.CssLength.px(8f),
                com.nexustools.genericui.style.css.CssLength.px(16f)
            )
            style.backdropFilter = com.nexustools.genericui.style.css.CssFilter.blur(com.nexustools.genericui.style.css.CssLength.px(6f))
        }
        val styledArea = StyledTextArea(placeholder = "Notes...").apply {
            style.backgroundColor = RgbaColor(24, 28, 36, 255)
            style.setCustomProperty(
                "--placeholder-color",
                com.nexustools.genericui.style.css.CssCustomPropertyValue.Color(RgbaColor(140, 150, 170, 255))
            )
        }

        val root = Column().apply {
            addChild(plainField)
            addChild(plainArea)
            addChild(styledField)
            addChild(styledArea)
        }
        val window = Window("Styled TextInput Web Test").apply { setContent(root) }
        window.show(factory)

        val plainFieldDom = (plainField.nativeImpl as WebTextInputImpl).nativeWidget
        val plainAreaDom = (plainArea.nativeImpl as WebTextInputImpl).nativeWidget
        expect("form-control" in plainFieldDom.getEffectiveDomClassName()).toBe(true)
        expect("styled-textfield" in plainFieldDom.getEffectiveDomClassName()).toBe(false)
        expect("form-control" in plainAreaDom.getEffectiveDomClassName()).toBe(true)
        expect("styled-textarea" in plainAreaDom.getEffectiveDomClassName()).toBe(false)
        expect(plainFieldDom.getAttribute("data-has-placeholder-color")).toBeNull()

        val fieldImpl = styledField.nativeImpl as WebStyledTextInputImpl
        val areaImpl = styledArea.nativeImpl as WebStyledTextInputImpl
        fieldImpl.setHoverVisuals(
            com.nexustools.genericui.style.css.StyledVisualSpec(
                backgroundColor = RgbaColor(35, 55, 95, 255)
            )
        )
        fieldImpl.setFocusVisuals(
            com.nexustools.genericui.style.css.StyledVisualSpec(
                borderColor = RgbaColor(255, 200, 90, 255),
                focusRingColor = RgbaColor(255, 200, 90, 180),
                focusRingWidthPx = 3f
            )
        )
        fieldImpl.setDisabledVisuals(
            com.nexustools.genericui.style.css.StyledVisualSpec(
                backgroundColor = RgbaColor(60, 60, 70, 255),
                opacity = 0.5f
            )
        )
        val fieldDom = fieldImpl.nativeWidget
        val areaDom = areaImpl.nativeWidget

        expect(fieldDom.tagName).toEqual("input")
        expect(areaDom.tagName).toEqual("textarea")
        expect("styled-textfield" in fieldDom.enumClasses).toBe(true)
        expect("form-control" in fieldDom.enumClasses).toBe(false)
        expect("bg-danger" in fieldDom.enumClasses).toBe(false)
        expect("border-danger" in fieldDom.enumClasses).toBe(false)
        expect("styled-textarea" in areaDom.enumClasses).toBe(true)
        expect("form-control" in areaDom.enumClasses).toBe(false)

        expect(fieldDom.getStyle("background-image")).toBeNotNull()
        expect(fieldDom.getStyle("border-width")?.removeSuffix("px")?.toFloatOrNull()).toEqual(2f)
        expect(fieldDom.getStyle("border-style")).toEqual("solid")
        expect(fieldDom.getStyle("border-radius")?.removeSuffix("px")?.toFloatOrNull()).toEqual(999f)
        expect(fieldDom.getStyle("--gui-placeholder-color")).toEqual(RgbaColor(160, 185, 220, 255).toCssRgbaString())
        expect(fieldDom.getAttribute("data-has-placeholder-color")).toEqual("true")
        expect(fieldDom.getStyle("font-size")?.removeSuffix("px")?.toFloatOrNull()).toEqual(15f)
        expect(fieldDom.getStyle("font-weight")).toEqual("600")
        expect(fieldDom.getStyle("backdrop-filter")?.contains("blur(6px)") == true).toBe(true)
        expect(fieldDom.getStyle("padding")).toEqual("8px 16px 8px 16px")

        fieldImpl.setHoveredState(true)
        expect(fieldDom.getStyle("background-color")).toEqual(RgbaColor(35, 55, 95, 255).toCssRgbaString())
        fieldImpl.setHoveredState(false)
        expect(fieldDom.getStyle("background-color")).toBeNull()

        fieldImpl.setFocusedState(true)
        val focusOutline = fieldDom.getStyle("outline")
        expect(focusOutline).toBeNotNull(); if (focusOutline == null) throw AssertionError("Expected focusOutline to be non-null")
        expect(focusOutline.contains(RgbaColor(255, 200, 90, 180).toCssRgbaString())).toBe(true)
        expect(fieldDom.getStyle("border-color")).toEqual(RgbaColor(255, 200, 90, 255).toCssRgbaString())
        fieldImpl.setFocusedState(false)
        expect(fieldDom.getStyle("outline")).toEqual("none")

        styledField.isEnabled = false
        expect(fieldDom.getStyle("background-color")).toEqual(RgbaColor(60, 60, 70, 255).toCssRgbaString())
        expect(fieldDom.getStyle("opacity")?.toFloatOrNull()).toEqual(0.5f)

        // GenericUI CSS spec includes isolated styled-textfield / styled-textarea & placeholder rule
        expect(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains(".styled-textfield[data-has-placeholder-color=\"true\"]::placeholder")).toBe(true)

        window.dispose()

    }
}
