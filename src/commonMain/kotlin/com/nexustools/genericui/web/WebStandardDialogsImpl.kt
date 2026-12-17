package com.nexustools.genericui.web

import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.nativeimpl.dialog.StandardDialogsNativeImpl
import com.nexustools.genericui.nativeimpl.shell.WindowNativeImpl
import com.nexustools.genericui.style.color.RgbaColor

/**
 * Web implementation of [StandardDialogsNativeImpl] delegating alert/confirm/prompt to browser
 * window dialogs and presenting lightweight modal `<dialog>` DOM overlays for `showChoice` and
 * `showColorChooser`.
 */
internal class WebStandardDialogsImpl : StandardDialogsNativeImpl {
    var activeDialogElement: WebDomElement? = null
        private set

    private var activeCancelAction: (() -> Unit)? = null

    override fun showAlert(
        owner: WindowNativeImpl<*>?,
        title: String,
        message: String,
        type: BootstrapType,
        okButtonText: String,
        onDismissed: () -> Unit
    ) {
        WebBrowserDomBridge.showAlert(message)
        onDismissed()
    }

    override fun showConfirm(
        owner: WindowNativeImpl<*>?,
        title: String,
        message: String,
        confirmText: String,
        cancelText: String,
        type: BootstrapType,
        onResult: (Boolean) -> Unit
    ) {
        onResult(WebBrowserDomBridge.showConfirm(message))
    }

    override fun showPrompt(
        owner: WindowNativeImpl<*>?,
        title: String,
        message: String,
        defaultValue: String,
        placeholder: String,
        confirmText: String,
        cancelText: String,
        onResult: (String?) -> Unit
    ) {
        onResult(WebBrowserDomBridge.showPrompt(message, defaultValue))
    }

    override fun showChoice(
        owner: WindowNativeImpl<*>?,
        title: String,
        message: String,
        options: List<String>,
        selectedIndex: Int,
        onResult: (Int?) -> Unit
    ) {
        if (options.isEmpty()) {
            onResult(null)
            return
        }
        dismissActiveDialog()

        var currentIndex = selectedIndex.coerceIn(options.indices)
        val selectElement = WebDomElement("select").apply {
            classList.addAll(listOf("form-select", "mb-3"))
            setAttribute("aria-label", title.ifBlank { "Choice" })
            for ((idx, label) in options.withIndex()) {
                val optionEl = WebDomElement("option").apply {
                    setAttribute("value", idx.toString())
                    textContent = label
                    if (idx == currentIndex) {
                        setAttribute("selected", "selected")
                    }
                }
                appendChild(optionEl)
            }
            value = currentIndex.toString()
            setAttribute("value", currentIndex.toString())
            addEventListener("change") { raw ->
                val parsed = (raw as? String)?.toIntOrNull() ?: value.toIntOrNull()
                if (parsed != null && parsed in options.indices) {
                    currentIndex = parsed
                }
            }
        }

        presentDomDialog(
            owner = owner,
            title = title,
            message = message,
            bodyContent = selectElement,
            onAccept = {
                val resolved = selectElement.value.toIntOrNull()?.takeIf { it in options.indices }
                    ?: currentIndex
                onResult(resolved)
            },
            onCancel = {
                onResult(null)
            }
        )
    }

    override fun showColorChooser(
        owner: WindowNativeImpl<*>?,
        title: String,
        initialColor: RgbaColor,
        onResult: (RgbaColor?) -> Unit
    ) {
        dismissActiveDialog()

        var currentColor = initialColor
        val initialHex = initialColor.toHex(includeAlpha = false)
        val hexLabel = WebDomElement("span").apply {
            classList.add("font-monospace")
            textContent = initialHex
        }
        val colorInput = WebDomElement("input").apply {
            setAttribute("type", "color")
            classList.addAll(listOf("form-control", "form-control-color"))
            setAttribute("aria-label", title.ifBlank { "Choose Color" })
            value = initialHex
            setAttribute("value", initialHex)
            fun updateFromHex(raw: String) {
                val parsed = RgbaColor.fromCss(raw) ?: return
                currentColor = parsed.copy(a = initialColor.a)
                hexLabel.textContent = currentColor.toHex(includeAlpha = false)
            }
            addEventListener("input") { payload ->
                updateFromHex((payload as? String) ?: value)
            }
            addEventListener("change") { payload ->
                updateFromHex((payload as? String) ?: value)
            }
        }
        val pickerRow = WebDomElement("div").apply {
            classList.addAll(listOf("d-flex", "align-items-center", "gap-2", "mb-3"))
            appendChild(colorInput)
            appendChild(hexLabel)
        }

        presentDomDialog(
            owner = owner,
            title = title.ifBlank { "Select Color" },
            message = "",
            bodyContent = pickerRow,
            onAccept = {
                val finalColor = RgbaColor.fromCss(colorInput.value)?.copy(a = initialColor.a)
                    ?: currentColor
                onResult(finalColor)
            },
            onCancel = {
                onResult(null)
            }
        )
    }

    override fun dispose() {
        dismissActiveDialog()
    }

    private fun presentDomDialog(
        owner: WindowNativeImpl<*>?,
        title: String,
        message: String,
        bodyContent: WebDomElement,
        onAccept: () -> Unit,
        onCancel: () -> Unit
    ) {
        val ownerDom = owner?.nativeWidget as? WebDomElement
        val dialog = WebDomElement("dialog").apply {
            setAttribute("role", "dialog")
            setAttribute("aria-modal", "true")
            classList.addAll(listOf("genericui-standard-dialog", "modal-content", "shadow-lg"))
            val surfaceTheme = ownerDom?.getAttribute("data-surface-theme")
            if (surfaceTheme != null) {
                setAttribute("data-surface-theme", surfaceTheme)
            }
            val bsTheme = ownerDom?.getAttribute("data-bs-theme")
                ?: surfaceTheme?.trim()?.lowercase()?.takeIf { it == "dark" || it == "light" }
            if (bsTheme != null) {
                setAttribute("data-bs-theme", bsTheme)
            }
            style["padding"] = "1rem 1.25rem"
            style["background-color"] = "var(--bs-modal-bg, var(--bs-body-bg))"
            style["color"] = "var(--bs-modal-color, var(--bs-body-color))"
            style["border"] = "1px solid var(--bs-modal-border-color, var(--bs-border-color, rgba(128, 128, 128, 0.35)))"
            style["border-radius"] = "var(--bs-modal-border-radius, 0.5rem)"
            style["min-width"] = "280px"
            style["max-width"] = "min(440px, calc(100vw - 2rem))"
            style["z-index"] = "2300"
        }

        if (title.isNotBlank()) {
            val heading = WebDomElement("h5").apply {
                classList.addAll(listOf("fs-6", "fw-semibold", "mb-2"))
                textContent = title
            }
            dialog.appendChild(heading)
        }
        if (message.isNotBlank()) {
            val msgEl = WebDomElement("p").apply {
                classList.add("mb-3")
                textContent = message
            }
            dialog.appendChild(msgEl)
        }
        dialog.appendChild(bodyContent)

        var settled = false
        fun closeAndClear() {
            WebBrowserDomBridge.dismissNativeDialog(dialog)
            dialog.remove()
            if (activeDialogElement === dialog) {
                activeDialogElement = null
                activeCancelAction = null
            }
        }

        val cancelBtn = WebDomElement("button").apply {
            setAttribute("type", "button")
            classList.addAll(listOf("btn", "btn-secondary", "btn-sm"))
            textContent = "Cancel"
            addEventListener("click") {
                if (settled) return@addEventListener
                settled = true
                closeAndClear()
                onCancel()
            }
        }
        val okBtn = WebDomElement("button").apply {
            setAttribute("type", "button")
            classList.addAll(listOf("btn", "btn-primary", "btn-sm"))
            textContent = "OK"
            addEventListener("click") {
                if (settled) return@addEventListener
                settled = true
                closeAndClear()
                onAccept()
            }
        }
        val actionsRow = WebDomElement("div").apply {
            classList.addAll(listOf("d-flex", "justify-content-end", "gap-2"))
            appendChild(cancelBtn)
            appendChild(okBtn)
        }
        dialog.appendChild(actionsRow)

        dialog.addEventListener("cancel") {
            if (settled) return@addEventListener
            settled = true
            closeAndClear()
            onCancel()
        }

        val hostRoot = WebApplicationImpl.activeApplication?.nativeApplication
            ?: (owner?.nativeWidget as? WebDomElement)
        hostRoot?.appendChild(dialog)

        activeDialogElement = dialog
        activeCancelAction = {
            if (!settled) {
                settled = true
                closeAndClear()
                onCancel()
            }
        }
        WebBrowserDomBridge.presentNativeDialog(dialog)
    }

    private fun dismissActiveDialog() {
        activeCancelAction?.invoke()
    }
}
