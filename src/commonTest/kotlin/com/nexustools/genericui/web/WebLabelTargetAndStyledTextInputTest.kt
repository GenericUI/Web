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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebLabelTargetAndStyledTextInputTest {
    private var savedActiveFactory: NativeFactory? = null

    @BeforeTest
    fun setUp() {
        savedActiveFactory = GenericUI.activeFactory
        Application.current?.dispose()
        GenericUI.activeFactory = null
    }

    @AfterTest
    fun tearDown() {
        Application.current?.dispose()
        GenericUI.activeFactory = savedActiveFactory
    }

    @Test
    fun labelTargetSetsUniqueIdOnInputsAndCheckboxesAndForOnLabelWithoutDuplicateClickListener() {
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

        assertTrue(textImpl.nativeWidget.id.isNotBlank())
        assertEquals(textImpl.nativeWidget.id, textLabelImpl.nativeWidget.getAttribute("for"))
        assertFalse(textLabelImpl.hasClickListener(), "Web Label(target) must rely on native HTML id/for rather than a JS click listener")
        assertTrue(textLabelImpl.nativeWidget.toOuterHtml().contains("for=\"${textImpl.nativeWidget.id}\""))

        assertTrue(styledImpl.nativeWidget.id.isNotBlank())
        assertEquals(styledImpl.nativeWidget.id, styledLabelImpl.nativeWidget.getAttribute("for"))
        assertFalse(styledLabelImpl.hasClickListener())

        // Checkbox / Switch / RadioButton route `id` exclusively to inner <input>, never wrapper <div>
        assertEquals("", cbImpl.nativeWidget.id)
        assertNull(cbImpl.nativeWidget.getAttribute("id"))
        assertTrue(cbImpl.inputElement.id.isNotBlank())
        assertEquals(cbImpl.inputElement.id, cbLabelImpl.nativeWidget.getAttribute("for"))
        assertEquals(cbImpl.inputElement.id, cbImpl.labelElement.getAttribute("for"))
        assertFalse(cbLabelImpl.hasClickListener())
        assertTrue(cbImpl.inputElement.toOuterHtml().contains("id=\"${cbImpl.inputElement.id}\""))

        assertEquals("", switchImpl.nativeWidget.id)
        assertNull(switchImpl.nativeWidget.getAttribute("id"))
        assertTrue(switchImpl.inputElement.id.isNotBlank())
        assertEquals(switchImpl.inputElement.id, switchLabelImpl.nativeWidget.getAttribute("for"))

        assertEquals("", radioImpl.nativeWidget.id)
        assertNull(radioImpl.nativeWidget.getAttribute("id"))
        assertTrue(radioImpl.inputElement.id.isNotBlank())
        assertEquals(radioImpl.inputElement.id, radioLabelImpl.nativeWidget.getAttribute("for"))

        val ids = setOf(
            textImpl.nativeWidget.id,
            styledImpl.nativeWidget.id,
            cbImpl.inputElement.id,
            switchImpl.inputElement.id,
            radioImpl.inputElement.id
        )
        assertEquals(5, ids.size)

        // Focus state updates cleanly on target controls & checkbox input
        textField.isFocused = true
        assertTrue(textImpl.isFocusedState())
        checkBox.isFocused = true
        assertTrue(cbImpl.isFocusedState())
        assertEquals(cbImpl.inputElement, cbImpl.nativeWidget.children.first())

        // Clearing target removes `for` cleanly
        textLabel.target = null
        cbLabel.target = null
        assertNull(textLabelImpl.nativeWidget.getAttribute("for"))
        assertFalse(textLabelImpl.nativeWidget.toOuterHtml().contains("for="))
        assertNull(cbLabelImpl.nativeWidget.getAttribute("for"))

        assertNotEquals(textImpl.nativeWidget.id, styledImpl.nativeWidget.id)
        window.dispose()
    }

    @Test
    fun styledTextInputAppliesVisualSpecsWithoutAffectingPlainInputsAndIgnoresBootstrapType() {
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
            type = BootstrapType.DANGER
            setBackground(gradient)
            setBorder(widthPx = 2f, color = RgbaColor(110, 180, 255, 255), style = CssBorderStyle.SOLID)
            setPill(true)
            textColor = RgbaColor(245, 248, 255, 255)
            placeholderColor = RgbaColor(160, 185, 220, 255)
            setFont(family = CssFontFamily.generic(CssGenericFontFamily.MONOSPACE), sizePx = 15f, weight = FontWeight.SEMIBOLD)
            setPadding(EdgeInsets(top = 8, right = 16, bottom = 8, left = 16))
            setBackdropBlur(6)
            setHoverStyle(backgroundColor = RgbaColor(35, 55, 95, 255))
            setFocusStyle(
                borderColor = RgbaColor(255, 200, 90, 255),
                focusRingColor = RgbaColor(255, 200, 90, 180),
                focusRingWidthPx = 3f
            )
            disabledBackgroundColor = RgbaColor(60, 60, 70, 255)
            disabledOpacity = 0.5f
        }
        val styledArea = StyledTextArea(placeholder = "Notes...").apply {
            backgroundColor = RgbaColor(24, 28, 36, 255)
            placeholderColor = RgbaColor(140, 150, 170, 255)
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
        assertTrue("form-control" in plainFieldDom.getEffectiveDomClassName())
        assertFalse("styled-textfield" in plainFieldDom.getEffectiveDomClassName())
        assertTrue("form-control" in plainAreaDom.getEffectiveDomClassName())
        assertFalse("styled-textarea" in plainAreaDom.getEffectiveDomClassName())
        assertNull(plainFieldDom.getAttribute("data-has-placeholder-color"))

        val fieldImpl = styledField.nativeImpl as WebStyledTextInputImpl
        val areaImpl = styledArea.nativeImpl as WebStyledTextInputImpl
        val fieldDom = fieldImpl.nativeWidget
        val areaDom = areaImpl.nativeWidget

        assertEquals("input", fieldDom.tagName)
        assertEquals("textarea", areaDom.tagName)
        assertTrue("styled-textfield" in fieldDom.enumClasses)
        assertFalse("form-control" in fieldDom.enumClasses)
        assertFalse("bg-danger" in fieldDom.enumClasses)
        assertFalse("border-danger" in fieldDom.enumClasses)
        assertTrue("styled-textarea" in areaDom.enumClasses)
        assertFalse("form-control" in areaDom.enumClasses)

        assertNotNull(fieldDom.getStyle("background-image"))
        assertEquals(2f, fieldDom.getStyle("border-width")?.removeSuffix("px")?.toFloatOrNull())
        assertEquals("solid", fieldDom.getStyle("border-style"))
        assertEquals(999f, fieldDom.getStyle("border-radius")?.removeSuffix("px")?.toFloatOrNull())
        assertEquals(RgbaColor(160, 185, 220, 255).toCssRgbaString(), fieldDom.getStyle("--gui-placeholder-color"))
        assertEquals("true", fieldDom.getAttribute("data-has-placeholder-color"))
        assertEquals(15f, fieldDom.getStyle("font-size")?.removeSuffix("px")?.toFloatOrNull())
        assertEquals("600", fieldDom.getStyle("font-weight"))
        assertTrue(fieldDom.getStyle("backdrop-filter")?.contains("blur(6px)") == true)
        assertEquals("8px 16px 8px 16px", fieldDom.getStyle("padding"))

        fieldImpl.setHoveredState(true)
        assertEquals(RgbaColor(35, 55, 95, 255).toCssRgbaString(), fieldDom.getStyle("background-color"))
        fieldImpl.setHoveredState(false)
        assertNull(fieldDom.getStyle("background-color"))

        fieldImpl.setFocusedState(true)
        val focusOutline = fieldDom.getStyle("outline")
        assertNotNull(focusOutline)
        assertTrue(focusOutline.contains(RgbaColor(255, 200, 90, 180).toCssRgbaString()))
        assertEquals(RgbaColor(255, 200, 90, 255).toCssRgbaString(), fieldDom.getStyle("border-color"))
        fieldImpl.setFocusedState(false)
        assertEquals("none", fieldDom.getStyle("outline"))

        styledField.isEnabled = false
        assertEquals(RgbaColor(60, 60, 70, 255).toCssRgbaString(), fieldDom.getStyle("background-color"))
        assertEquals(0.5f, fieldDom.getStyle("opacity")?.toFloatOrNull())

        // GenericUI CSS spec includes isolated styled-textfield / styled-textarea & placeholder rule
        assertTrue(WebNamespaceSpec.DEFAULT_GENERICUI_CSS.contains(".styled-textfield[data-has-placeholder-color=\"true\"]::placeholder"))

        window.dispose()
    }
}
