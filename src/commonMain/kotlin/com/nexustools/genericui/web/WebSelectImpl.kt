package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.form.SelectNativeImpl

/**
 * Web implementation of [SelectNativeImpl].
 *
 * When `editable == false`, renders as a standard `<select class="form-select">`.
 * When `editable == true`, renders as a layered editable ComboBox: a wrapper `<div>` containing
 * an underlying full-size `<select class="form-select genericui-combobox-select">` and a foreground
 * `<input type="text" class="form-control genericui-combobox-input">` covering the left text region,
 * leaving the right chevron area directly over the native `<select>` tappable for mobile/desktop menus.
 */
internal class WebSelectImpl(
    private val editable: Boolean = false
) : WebBaseNativeImpl(
    tagName = if (editable) "input" else "select",
    componentClassPrefix = if (editable) "form-control genericui-combobox-input" else "form-select"
), SelectNativeImpl<WebDomElement> {
    private var optionsList: List<Pair<String, String>> = emptyList()
    private var selectedValue: String? = null
    private var onSelectionChangedListener: ((String) -> Unit)? = null

    internal val comboWrapper: WebDomElement? = if (editable) {
        WebDomElement("div").apply {
            setAttribute("class", "genericui-combobox")
            setStyle("position", "relative")
            setStyle("display", "flex")
            setStyle("align-items", "stretch")
            setStyle("width", "100%")
        }
    } else {
        null
    }

    internal val backingSelect: WebDomElement? = if (editable) {
        WebDomElement("select").apply {
            setAttribute("class", "form-select genericui-combobox-select")
            setStyle("position", "absolute")
            setStyle("inset", "0")
            setStyle("width", "100%")
            setStyle("height", "100%")
            setStyle("z-index", "0")
            setStyle("color", "transparent")
            setStyle("text-shadow", "none")
            setStyle("background-color", "transparent")
            setStyle("border", "none")
            setStyle("box-shadow", "none")
        }
    } else {
        null
    }

    init {
        if (editable) {
            nativeWidget.setAttribute("type", "text")
            nativeWidget.setStyle("position", "relative")
            nativeWidget.setStyle("z-index", "1")
            nativeWidget.setStyle("width", "calc(100% - 2rem)")
            nativeWidget.setStyle("flex", "0 0 calc(100% - 2rem)")
            nativeWidget.setStyle("background-color", "transparent")
            nativeWidget.setStyle("border", "none")
            nativeWidget.setStyle("box-shadow", "none")
            nativeWidget.setStyle("outline", "none")
            val wrapper = comboWrapper!!
            val select = backingSelect!!
            wrapper.appendChild(select)
            wrapper.appendChild(nativeWidget)
            nativeWidget.domMountWrapper = wrapper

            select.addEventListener("change") {
                val chosen = select.value
                selectedValue = chosen
                val displayLabel = optionsList.firstOrNull { it.first == chosen }?.second ?: chosen
                nativeWidget.value = displayLabel
                onSelectionChangedListener?.invoke(chosen)
            }
            nativeWidget.addEventListener("input") {
                val typed = nativeWidget.value
                selectedValue = typed
                syncBackingSelectValue(typed)
                onSelectionChangedListener?.invoke(typed)
            }
            nativeWidget.addEventListener("change") {
                val typed = nativeWidget.value
                selectedValue = typed
                syncBackingSelectValue(typed)
                onSelectionChangedListener?.invoke(typed)
            }
            rebuildOptions(emptyList())
        } else {
            nativeWidget.addEventListener("change") {
                selectedValue = nativeWidget.value
                onSelectionChangedListener?.invoke(nativeWidget.value)
            }
        }
    }

    override fun setOptions(options: List<Pair<String, String>>) {
        optionsList = options
        rebuildOptions(options)
        if (!editable && selectedValue == null && options.isNotEmpty()) {
            selectedValue = options.first().first
        }
        if (editable) {
            syncBackingSelectValue(selectedValue)
        }
    }

    private fun rebuildOptions(options: List<Pair<String, String>>) {
        val target = backingSelect ?: nativeWidget
        target.clearChildren()
        if (editable) {
            val placeholderOpt = WebDomElement("option").apply {
                this.value = ""
                this.setAttribute("disabled", "disabled")
                this.setAttribute("hidden", "hidden")
            }
            target.appendChild(placeholderOpt)
        }
        for ((value, label) in options) {
            val opt = WebDomElement("option").apply {
                this.value = value
                this.textContent = label
            }
            target.appendChild(opt)
        }
    }

    private fun syncBackingSelectValue(value: String?) {
        val select = backingSelect ?: return
        val matched = if (value != null && optionsList.any { it.first == value }) value else ""
        select.value = matched
    }

    override fun setSelectedValue(value: String?) {
        selectedValue = value
        if (editable) {
            val displayLabel = if (value != null) {
                optionsList.firstOrNull { it.first == value }?.second ?: value
            } else {
                ""
            }
            nativeWidget.value = displayLabel
            syncBackingSelectValue(value)
        } else {
            nativeWidget.value = value ?: ""
        }
    }

    override fun getSelectedValue(): String? = selectedValue

    override fun setOnSelectionChanged(listener: ((String) -> Unit)?) {
        onSelectionChangedListener = listener
    }

    override fun setVisible(visible: Boolean) {
        val wrapper = comboWrapper
        if (wrapper != null) {
            if (visible) {
                wrapper.setStyle("display", "flex")
            } else {
                wrapper.setStyle("display", "none", true)
            }
        }
        super.setVisible(visible)
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        backingSelect?.disabled = !enabled
    }

    override fun dispose() {
        comboWrapper?.remove()
        nativeWidget.domMountWrapper = null
        super.dispose()
    }
}
