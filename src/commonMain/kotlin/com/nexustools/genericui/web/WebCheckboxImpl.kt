package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.form.CheckboxNativeImpl

/**
 * Web implementation of [CheckboxNativeImpl] supporting standard checkbox, `.form-switch`, and radio styles.
 *
 * Renders the canonical Bootstrap `<div class="form-check [form-switch]">` containing:
 * - `<input class="form-check-input" type="checkbox|radio" role="switch">`
 * - `<label class="form-check-label">`
 */
internal class WebCheckboxImpl(
    val switchStyle: Boolean = false,
    val radioStyle: Boolean = false
) : WebBaseNativeImpl("div", "form-check"), CheckboxNativeImpl<WebDomElement> {
    private var labelText: String = ""
    private var checkedState: Boolean = false
    private var onCheckedChangedListener: ((Boolean) -> Unit)? = null

    val inputElement: WebDomElement = WebDomElement("input").apply {
        classList.add("form-check-input")
        setAttribute("type", if (radioStyle) "radio" else "checkbox")
        if (switchStyle) {
            setAttribute("role", "switch")
        }
        style["cursor"] = "pointer"
    }

    val labelElement: WebDomElement = WebDomElement("label").apply {
        classList.add("form-check-label")
        style["cursor"] = "pointer"
    }

    init {
        if (switchStyle) {
            nativeWidget.classList.add("form-switch")
        }
        nativeWidget.style["display"] = "flex"
        nativeWidget.style["align-items"] = "center"
        nativeWidget.style["gap"] = "0.5rem"
        nativeWidget.appendChild(inputElement)
        nativeWidget.appendChild(labelElement)

        inputElement.addEventListener("change") {
            if (isEnabled() && checkedState != inputElement.checked) {
                setChecked(inputElement.checked)
            }
        }
        inputElement.addEventListener("focus") {
            if (isEnabled() && isFocusable() && !isFocusedState()) {
                setFocusedState(true)
            }
        }
        inputElement.addEventListener("blur") {
            if (isFocusedState()) {
                setFocusedState(false)
            }
        }
        nativeWidget.addEventListener("click") { origin ->
            if (!isEnabled()) return@addEventListener
            if (WebBrowserDomBridge.isBrowserEnvironment) {
                if (origin === inputElement) return@addEventListener
                if (origin === labelElement && !labelElement.getAttribute("for").isNullOrBlank()) {
                    return@addEventListener
                }
            }
            setChecked(!checkedState)
        }
    }

    override fun resolveFocusTargetElement(): WebDomElement = inputElement

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        inputElement.disabled = !enabled
    }

    override fun setAttribute(name: String, value: String?) {
        if (name == "id") {
            val normalized = value?.takeIf { it.isNotBlank() }
            nativeWidget.id = ""
            nativeWidget.removeAttribute("id")
            if (normalized != null) {
                inputElement.id = normalized
                inputElement.setAttribute("id", normalized)
                labelElement.setAttribute("for", normalized)
            } else {
                inputElement.id = ""
                inputElement.removeAttribute("id")
                labelElement.removeAttribute("for")
            }
            return
        }
        super<WebBaseNativeImpl>.setAttribute(name, value)
    }

    override fun setLabel(label: String) {
        labelText = label
        labelElement.textContent = label
        labelElement.style["display"] = if (label.isEmpty()) "none" else "inline-block"
    }

    override fun getLabel(): String = labelText

    override fun setChecked(checked: Boolean) {
        checkedState = checked
        nativeWidget.checked = checked
        inputElement.checked = checked
        if (checked) {
            inputElement.setAttribute("checked", "checked")
            nativeWidget.setAttribute("aria-checked", "true")
        } else {
            inputElement.removeAttribute("checked")
            nativeWidget.setAttribute("aria-checked", "false")
        }
        onCheckedChangedListener?.invoke(checked)
    }

    override fun isChecked(): Boolean = checkedState

    override fun setOnCheckedChanged(listener: ((Boolean) -> Unit)?) {
        onCheckedChangedListener = listener
    }
}
