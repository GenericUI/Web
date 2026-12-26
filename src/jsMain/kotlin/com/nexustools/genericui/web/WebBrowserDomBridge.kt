package com.nexustools.genericui.web

import com.nexustools.genericui.component.dialog.SelectedFile
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.event.KeyEvent
import com.nexustools.genericui.event.PointerEvent
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.res.DataUrlCodec
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

actual object WebBrowserDomBridge {
    private val ACTIVE_ELEMENT_EDITABLE_TOKEN: Any = Any()

    actual val isBrowserEnvironment: Boolean
        get() = js("typeof document !== 'undefined' && typeof window !== 'undefined'") as Boolean

    actual fun createPeer(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        val doc: dynamic = js("document")
        val peer: dynamic = if (element.isSvgNamespace) {
            doc.createElementNS("http://www.w3.org/2000/svg", element.tagName)
        } else {
            doc.createElement(element.tagName)
        }
        peer.__genericUiModel = element
        element.browserPeer = peer
        ensurePopupCaptureListenersInstalled()
        attachInteractiveListeners(element, peer)
    }

    actual fun bindApplicationRoot(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        ensurePopupCaptureListenersInstalled()
        val doc: dynamic = js("document")
        val attachToDocument = {
            // Remove any legacy standalone .loader element directly inside body outside genericui:app
            val bodyLoader: dynamic = doc.querySelector("body > .loader")
            if (bodyLoader != null && bodyLoader.parentNode != null) {
                bodyLoader.parentNode.removeChild(bodyLoader)
            }

            val existing: dynamic = doc.getElementsByTagName("genericui:app")?.item(0)
                ?: doc.querySelector("genericui\\:app")
            val host: dynamic = existing ?: doc.createElement("genericui:app")
            if (host != null) {
                if (js("typeof host.hasAttribute === 'function'") as Boolean) {
                    if (host.hasAttribute("id") as Boolean) host.removeAttribute("id")
                    if (host.hasAttribute("data-bs-theme") as Boolean) host.removeAttribute("data-bs-theme")
                }
                val oldPeer: dynamic = element.browserPeer
                if (oldPeer != null && oldPeer !== host) {
                    while (oldPeer.firstChild != null) {
                        host.appendChild(oldPeer.firstChild)
                    }
                }
                host.__genericUiModel = element
                element.browserPeer = host
                if (host.parentNode == null && doc.body != null) {
                    doc.body.appendChild(host)
                }
            }
        }

        if (doc.body != null) {
            attachToDocument()
        } else {
            doc.addEventListener("DOMContentLoaded", {
                attachToDocument()
            })
        }
    }

    actual fun syncElementTree(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        syncElementTreeNodesRecursive(element)
        WebPrintIframeBridge.syncMountedSubtreeIframes(element)
    }

    private fun syncElementTreeNodesRecursive(element: WebDomElement) {
        val parentPeer: dynamic = resolveContainerTarget(element)
        if (parentPeer != null) {
            for ((index, child) in element.children.withIndex()) {
                val childPeer: dynamic = child.browserPeer ?: continue
                val currentAtIdx: dynamic = parentPeer.children?.item(index)
                if (currentAtIdx !== childPeer) {
                    if (currentAtIdx != null) {
                        parentPeer.insertBefore(childPeer, currentAtIdx)
                    } else {
                        parentPeer.appendChild(childPeer)
                    }
                }
            }
        }
        for (child in element.children) {
            syncElementTreeNodesRecursive(child)
        }
    }

    private fun findNearestWebDomElement(target: dynamic): WebDomElement? {
        var cur: dynamic = target
        while (cur != null) {
            val model = cur.__genericUiModel as? WebDomElement
            if (model != null) return model
            cur = cur.parentElement ?: cur.parentNode
        }
        return null
    }

    private fun isEditableDomTarget(el: dynamic): Boolean {
        if (el == null) return false
        if ((el.isContentEditable as? Boolean) == true) return true
        val rawTag = (el.tagName as? String)?.lowercase() ?: return false
        if (rawTag == "textarea") {
            return (el.readOnly as? Boolean) != true && (el.disabled as? Boolean) != true
        }
        if (rawTag == "select") {
            return (el.disabled as? Boolean) != true
        }
        if (rawTag == "input") {
            if ((el.readOnly as? Boolean) == true || (el.disabled as? Boolean) == true) return false
            val attrType = js("(typeof el.getAttribute === 'function' ? el.getAttribute('type') : null)") as? String
            val rawType = (attrType ?: (el.type as? String) ?: "text").lowercase()
            return rawType != "button" &&
                rawType != "checkbox" &&
                rawType != "radio" &&
                rawType != "range" &&
                rawType != "submit" &&
                rawType != "reset" &&
                rawType != "file" &&
                rawType != "color" &&
                rawType != "image"
        }
        return false
    }

    private var popupCaptureListenersInstalled: Boolean = false

    private fun ensurePopupCaptureListenersInstalled() {
        if (popupCaptureListenersInstalled || !isBrowserEnvironment) return
        popupCaptureListenersInstalled = true
        val win: dynamic = js("window")
        val stopEvent: (dynamic) -> Unit = { ev ->
            if (ev != null) {
                if (js("typeof ev.preventDefault === 'function'") as Boolean) ev.preventDefault()
                if (js("typeof ev.stopPropagation === 'function'") as Boolean) ev.stopPropagation()
                if (js("typeof ev.stopImmediatePropagation === 'function'") as Boolean) ev.stopImmediatePropagation()
            }
        }
        val onCaptureDown: (dynamic) -> Unit = { ev ->
            val cx = (ev?.clientX as? Number)?.toFloat()
                ?: (ev?.touches?.item(0)?.clientX as? Number)?.toFloat()
                ?: Float.NaN
            val cy = (ev?.clientY as? Number)?.toFloat()
                ?: (ev?.touches?.item(0)?.clientY as? Number)?.toFloat()
                ?: Float.NaN
            val originModel = findNearestWebDomElement(ev?.target)
            if (WebDomElement.interceptPopupPointerDown(cx, cy, originModel)) {
                stopEvent(ev)
            }
        }
        val onCaptureUp: (dynamic) -> Unit = { ev ->
            val cx = (ev?.clientX as? Number)?.toFloat() ?: Float.NaN
            val cy = (ev?.clientY as? Number)?.toFloat() ?: Float.NaN
            val originModel = findNearestWebDomElement(ev?.target)
            if (WebDomElement.interceptPopupPointerUp(cx, cy, originModel)) {
                stopEvent(ev)
            }
        }
        val onCaptureClick: (dynamic) -> Unit = { ev ->
            val cx = (ev?.clientX as? Number)?.toFloat() ?: Float.NaN
            val cy = (ev?.clientY as? Number)?.toFloat() ?: Float.NaN
            val originModel = findNearestWebDomElement(ev?.target)
            if (WebDomElement.interceptPopupClick(cx, cy, originModel)) {
                stopEvent(ev)
            }
        }
        win.addEventListener("pointerdown", onCaptureDown, true)
        win.addEventListener("mousedown", onCaptureDown, true)
        win.addEventListener("touchstart", onCaptureDown, true)
        win.addEventListener("contextmenu", onCaptureDown, true)
        win.addEventListener("pointerup", onCaptureUp, true)
        win.addEventListener("mouseup", onCaptureUp, true)
        win.addEventListener("click", onCaptureClick, true)
    }

    private fun attachInteractiveListeners(model: WebDomElement, peer: dynamic) {
        val stopDomPropagationIfStopped: (dynamic, Boolean) -> Unit = { ev, stopped ->
            if (stopped && ev != null && js("typeof ev.stopPropagation === 'function'") as Boolean) {
                ev.stopPropagation()
            }
        }
        peer.addEventListener("click", { ev: dynamic ->
            if (!model.disabled) {
                val originModel = findNearestWebDomElement(ev?.target) ?: model
                val isModalContainer = model.tagName.equals("genericui:dialogwindow", ignoreCase = true) ||
                    model.tagName.equals("genericui:modal", ignoreCase = true) ||
                    model.classList.contains("modal") ||
                    model.enumClasses.contains("modal")
                if (!isModalContainer || ev?.target === peer || originModel === model) {
                    model.dispatchFromBrowser("click", originModel)
                }
            }
        })
        peer.addEventListener("focus", { _: dynamic ->
            if (findEnclosingWebBaseNativeImpl(model)?.isEffectivelyFocusableInDom() == false) {
                if (js("typeof peer.blur === 'function'") as Boolean) {
                    peer.blur()
                }
                return@addEventListener
            }
            if (isEditableDomTarget(peer)) {
                com.nexustools.genericui.event.InputFocusManager.setEditableInputFocused(true, model)
            }
            model.dispatchFromBrowser("focus", null)
        })
        peer.addEventListener("blur", { _: dynamic ->
            if (isEditableDomTarget(peer)) {
                com.nexustools.genericui.event.InputFocusManager.setEditableInputFocused(false, model)
            }
            model.dispatchFromBrowser("blur", null)
        })
        peer.addEventListener("dblclick", { _: dynamic ->
            if (!model.disabled) {
                model.dispatchFromBrowser("dblclick", null)
            }
        })
        peer.addEventListener("mouseenter", { _: dynamic ->
            if (!model.disabled) {
                model.dispatchFromBrowser("mouseenter", null)
            }
        })
        peer.addEventListener("mouseleave", { _: dynamic ->
            if (!model.disabled) {
                model.dispatchFromBrowser("mouseleave", null)
            }
        })
        peer.addEventListener("input", { _: dynamic ->
            val v = peer.value
            if (v is String) {
                model.updateValueFromBrowser(v)
            }
            val c = peer.checked
            if (c is Boolean) {
                model.updateCheckedFromBrowser(c)
            }
            model.dispatchFromBrowser("input", model.value)
        })
        peer.addEventListener("change", { _: dynamic ->
            val v = peer.value
            if (v is String) {
                model.updateValueFromBrowser(v)
            }
            val c = peer.checked
            if (c is Boolean) {
                model.updateCheckedFromBrowser(c)
            }
            if (model.tagName.equals("input", ignoreCase = true) && model.getAttribute("type") == "file") {
                handleFileInputChange(model, peer)
            } else {
                model.dispatchFromBrowser("change", model.value)
            }
        })
        peer.addEventListener("cancel", { _: dynamic ->
            model.dispatchFromBrowser("cancel", null)
        })
        var longPressTimer: dynamic = null
        var longPressTriggered = false
        var touchStartX = 0f
        var touchStartY = 0f
        val cancelLongPress = {
            if (longPressTimer != null) {
                val win: dynamic = js("window")
                win.clearTimeout(longPressTimer)
                longPressTimer = null
            }
        }
        peer.addEventListener("contextmenu", { event: dynamic ->
            if (!model.disabled && "contextmenu" in model.eventListeners) {
                if (js("typeof event.preventDefault === 'function'") as Boolean) event.preventDefault()
                if (longPressTriggered) {
                    longPressTriggered = false
                    stopDomPropagationIfStopped(event, true)
                } else {
                    val pe = toPointerEvent(event, defaultButton = 2, targetPeer = peer)
                    model.dispatchFromBrowser("contextmenu", pe)
                    stopDomPropagationIfStopped(event, pe.isPropagationStopped)
                }
            }
        })
        peer.addEventListener("touchstart", { event: dynamic ->
            cancelLongPress()
            longPressTriggered = false
            val touchCount = (event.touches?.length as? Number)?.toInt() ?: 0
            if (!model.disabled && "contextmenu" in model.eventListeners && touchCount == 1) {
                val touch: dynamic = event.touches?.item(0)
                if (touch != null) {
                    touchStartX = (touch.clientX as? Number)?.toFloat() ?: 0f
                    touchStartY = (touch.clientY as? Number)?.toFloat() ?: 0f
                    val win: dynamic = js("window")
                    longPressTimer = win.setTimeout({
                        longPressTimer = null
                        if (!model.disabled && "contextmenu" in model.eventListeners) {
                            longPressTriggered = true
                            val (rectLeft, rectTop) = readElementRectOrigin(peer)
                            model.dispatchEvent(
                                "contextmenu",
                                buildBrowserPointerEvent(
                                    clientX = touchStartX,
                                    clientY = touchStartY,
                                    rectLeft = rectLeft,
                                    rectTop = rectTop,
                                    button = 2
                                )
                            )
                        }
                    }, WebDomElement.LONG_PRESS_THRESHOLD_MS)
                }
            }
        })
        peer.addEventListener("touchmove", { event: dynamic ->
            if (longPressTimer != null) {
                val touchCount = (event.touches?.length as? Number)?.toInt() ?: 0
                val touch: dynamic = event.touches?.item(0)
                if (touchCount != 1 || touch == null) {
                    cancelLongPress()
                } else {
                    val dx = ((touch.clientX as? Number)?.toFloat() ?: 0f) - touchStartX
                    val dy = ((touch.clientY as? Number)?.toFloat() ?: 0f) - touchStartY
                    if (dx * dx + dy * dy > 100f) {
                        cancelLongPress()
                    }
                }
            }
        })
        peer.addEventListener("touchend", { event: dynamic ->
            cancelLongPress()
            if (longPressTriggered) {
                if (js("typeof event.preventDefault === 'function'") as Boolean) event.preventDefault()
                longPressTriggered = false
            }
        })
        peer.addEventListener("touchcancel", { _: dynamic ->
            cancelLongPress()
            longPressTriggered = false
        })
        peer.addEventListener("pointerdown", { ev: dynamic ->
            if (!model.disabled) {
                ensureGlobalWindowPointerDragBridge()
                val pe = toPointerEvent(ev, defaultButton = 0, targetPeer = peer)
                model.dispatchFromBrowser("pointerdown", pe)
                stopDomPropagationIfStopped(ev, pe.isPropagationStopped)
            }
        })
        peer.addEventListener("pointermove", { ev: dynamic ->
            if (!model.disabled) {
                val pe = toPointerEvent(ev, defaultButton = 0, targetPeer = peer)
                model.dispatchFromBrowser("pointermove", pe)
                stopDomPropagationIfStopped(ev, pe.isPropagationStopped)
            }
        })
        peer.addEventListener("pointerup", { ev: dynamic ->
            if (!model.disabled) {
                val pe = toPointerEvent(ev, defaultButton = 0, targetPeer = peer)
                model.dispatchFromBrowser("pointerup", pe)
                stopDomPropagationIfStopped(ev, pe.isPropagationStopped)
            }
        })
        peer.addEventListener("wheel", { ev: dynamic ->
            val cx = (ev.clientX as? Number)?.toFloat() ?: 0f
            val cy = (ev.clientY as? Number)?.toFloat() ?: 0f
            val (rectLeft, rectTop) = readElementRectOrigin(peer)
            val dx = (ev.deltaX as? Number)?.toFloat() ?: 0f
            val dy = (ev.deltaY as? Number)?.toFloat() ?: 0f
            val dz = (ev.deltaZ as? Number)?.toFloat() ?: 0f
            val we = buildBrowserWheelEvent(
                clientX = cx,
                clientY = cy,
                rectLeft = rectLeft,
                rectTop = rectTop,
                deltaX = dx,
                deltaY = dy,
                deltaZ = dz,
                shiftKey = (ev.shiftKey as? Boolean) ?: false,
                ctrlKey = (ev.ctrlKey as? Boolean) ?: false,
                altKey = (ev.altKey as? Boolean) ?: false,
                metaKey = (ev.metaKey as? Boolean) ?: false
            )
            model.dispatchFromBrowser("wheel", we)
            stopDomPropagationIfStopped(ev, we.isPropagationStopped)
        })
        peer.addEventListener("keydown", { ev: dynamic ->
            if (!model.disabled && (ev?.__genericUiShortcutConsumed as? Boolean) != true) {
                val isWindowTag = model.tagName.equals("genericui:window", ignoreCase = true)
                if (isWindowTag) {
                    ev.__genericUiHandledByWindowPeer = true
                }
                val hasListener = isWindowTag ||
                    (model.ownerNativeImpl as? WebBaseNativeImpl)?.hasKeyDownListener() == true ||
                    model.eventListeners["keydown"]?.isNotEmpty() == true
                if (hasListener) {
                    val ke = toKeyEvent(ev)
                    model.dispatchFromBrowser("keydown", ke)
                    if (shouldPreventDefaultBrowserKeyEvent(ke) &&
                        ev != null &&
                        js("typeof ev.preventDefault === 'function'") as Boolean
                    ) {
                        ev.preventDefault()
                    }
                    stopDomPropagationIfStopped(ev, ke.isPropagationStopped)
                }
            }
        })
        peer.addEventListener("keyup", { ev: dynamic ->
            if (!model.disabled) {
                val isWindowTag = model.tagName.equals("genericui:window", ignoreCase = true)
                if (isWindowTag) {
                    ev.__genericUiHandledByWindowPeer = true
                }
                val hasListener = isWindowTag ||
                    (model.ownerNativeImpl as? WebBaseNativeImpl)?.hasKeyUpListener() == true ||
                    model.eventListeners["keyup"]?.isNotEmpty() == true
                if (hasListener) {
                    val ke = toKeyEvent(ev)
                    model.dispatchFromBrowser("keyup", ke)
                    stopDomPropagationIfStopped(ev, ke.isPropagationStopped)
                }
            }
        })
        peer.addEventListener("load", { _: dynamic ->
            model.dispatchFromBrowser("load", null)
        })
        peer.addEventListener("error", { _: dynamic ->
            model.dispatchFromBrowser("error", null)
        })
        peer.addEventListener("scroll", { _: dynamic ->
            val st = (peer.scrollTop as? Number)?.toDouble() ?: 0.0
            val sl = (peer.scrollLeft as? Number)?.toDouble() ?: 0.0
            val cw = (peer.clientWidth as? Number)?.toInt() ?: 0
            val ch = (peer.clientHeight as? Number)?.toInt() ?: 0
            val sw = (peer.scrollWidth as? Number)?.toInt() ?: 0
            val sh = (peer.scrollHeight as? Number)?.toInt() ?: 0
            model.updateScrollFromBrowser(st, sl, cw, ch, sw, sh)
            model.dispatchFromBrowser("scroll", null)
        })
    }

    private fun handleFileInputChange(element: WebDomElement, peer: dynamic) {
        val files: dynamic = peer.files
        val len = (files?.length as? Number)?.toInt() ?: 0
        if (len <= 0) {
            element.dispatchFromBrowser("change", emptyList<SelectedFile>())
            return
        }
        val selected = ArrayList<SelectedFile>(len)
        var remaining = len
        for (i in 0 until len) {
            val f: dynamic = files[i]
            val name = (f.name as? String) ?: "file"
            val path = (f.webkitRelativePath as? String)?.takeIf { it.isNotEmpty() } ?: name
            val size = (f.size as? Number)?.toLong() ?: 0L
            val mime = (f.type as? String)?.takeIf { it.isNotEmpty() }
            val reader: dynamic = js("new FileReader()")
            reader.onload = { _: dynamic ->
                val arrayBuffer: dynamic = reader.result
                val uint8: dynamic = js("new Uint8Array(arrayBuffer)")
                val byteLen = (uint8.length as? Number)?.toInt() ?: 0
                val bytes = ByteArray(byteLen) { idx -> ((uint8[idx] as Number).toInt() and 0xFF).toByte() }
                selected.add(
                    SelectedFile(
                        name = name,
                        pathOrUri = path,
                        sizeBytes = size,
                        mimeType = mime,
                        isDirectory = false,
                        bytesReader = { bytes }
                    )
                )
                remaining--
                if (remaining == 0) {
                    element.dispatchFromBrowser("change", selected)
                }
            }
            reader.onerror = { _: dynamic ->
                remaining--
                if (remaining == 0) {
                    element.dispatchFromBrowser("change", selected)
                }
            }
            reader.readAsArrayBuffer(f)
        }
    }

    private fun readElementRectOrigin(peer: dynamic): Pair<Float, Float> {
        if (peer == null) return 0f to 0f
        val hasRectFn = js("(function(p) { return !!p && typeof p.getBoundingClientRect === 'function'; })")(peer) as Boolean
        if (!hasRectFn) return 0f to 0f
        val rect: dynamic = peer.getBoundingClientRect() ?: return 0f to 0f
        val left = (rect.left as? Number)?.toFloat() ?: 0f
        val top = (rect.top as? Number)?.toFloat() ?: 0f
        return left to top
    }

    private fun toPointerEvent(ev: dynamic, defaultButton: Int, targetPeer: dynamic = null): PointerEvent {
        val cx = (ev.clientX as? Number)?.toFloat() ?: 0f
        val cy = (ev.clientY as? Number)?.toFloat() ?: 0f
        val (rectLeft, rectTop) = readElementRectOrigin(targetPeer)
        val btn = (ev.button as? Number)?.toInt() ?: defaultButton
        val btns = (ev.buttons as? Number)?.toInt() ?: 0
        val pressure = (ev.pressure as? Number)?.toFloat() ?: 0.5f
        val pointerId = (ev.pointerId as? Number)?.toInt() ?: 0
        val isPrimary = (ev.isPrimary as? Boolean) ?: true
        val shift = (ev.shiftKey as? Boolean) ?: false
        val ctrl = (ev.ctrlKey as? Boolean) ?: false
        val alt = (ev.altKey as? Boolean) ?: false
        val meta = (ev.metaKey as? Boolean) ?: false
        val clickCount = ((ev.detail as? Number)?.toInt() ?: 1).coerceAtLeast(1)
        return buildBrowserPointerEvent(
            clientX = cx,
            clientY = cy,
            rectLeft = rectLeft,
            rectTop = rectTop,
            button = btn,
            buttonsMask = btns,
            pressure = pressure,
            pointerId = pointerId,
            isPrimary = isPrimary,
            shiftKey = shift,
            ctrlKey = ctrl,
            altKey = alt,
            metaKey = meta,
            clickCount = clickCount
        )
    }

    private fun toKeyEvent(ev: dynamic): KeyEvent {
        val cached = ev?.__genericUiKeyEvent as? KeyEvent
        if (cached != null) return cached
        val rawKey = (ev?.key as? String) ?: ""
        val key = KeyEvent.normalizeKeyName(rawKey).ifEmpty { rawKey }
        val code = (ev?.code as? String) ?: key
        val shift = (ev?.shiftKey as? Boolean) ?: false
        val ctrl = (ev?.ctrlKey as? Boolean) ?: false
        val alt = (ev?.altKey as? Boolean) ?: false
        val meta = (ev?.metaKey as? Boolean) ?: false
        val repeat = (ev?.repeat as? Boolean) ?: false
        val doc: dynamic = if (isBrowserEnvironment) js("document") else null
        val isEditable = isEditableDomTarget(ev?.target) || isEditableDomTarget(doc?.activeElement)
        com.nexustools.genericui.event.InputFocusManager.setEditableInputFocused(
            isEditable,
            ACTIVE_ELEMENT_EDITABLE_TOKEN
        )
        val created = KeyEvent(
            key = key,
            code = code,
            shiftKey = shift,
            ctrlKey = ctrl,
            altKey = alt,
            metaKey = meta,
            isRepeat = repeat,
            isTargetTextInput = isEditable
        )
        if (ev != null) {
            try {
                ev.__genericUiKeyEvent = created
            } catch (_: Throwable) {
                // Ignore non-extensible event objects
            }
        }
        return created
    }

    actual fun syncId(element: WebDomElement, id: String) {
        val peer: dynamic = element.browserPeer ?: return
        peer.id = id
    }

    actual fun syncClassName(element: WebDomElement, className: String) {
        val peer: dynamic = element.browserPeer ?: return
        val effective = element.getEffectiveDomClassName()
        if (element.isSvgNamespace) {
            peer.setAttribute("class", effective)
        } else {
            peer.className = effective
        }
    }

    actual fun syncStyle(element: WebDomElement, property: String, value: String?, important: Boolean) {
        val peer: dynamic = element.browserPeer ?: return
        if (value == null) {
            peer.style.removeProperty(property)
        } else {
            val priority = if (important) "important" else ""
            peer.style.setProperty(property, value, priority)
        }
    }

    actual fun clearStyles(element: WebDomElement) {
        val peer: dynamic = element.browserPeer ?: return
        peer.removeAttribute("style")
    }

    actual fun syncAttribute(element: WebDomElement, name: String, value: String?) {
        val peer: dynamic = element.browserPeer ?: return
        if (value == null) {
            peer.removeAttribute(name)
            if (name == "for" && js("typeof peer.htmlFor !== 'undefined'") as Boolean) {
                peer.htmlFor = ""
            }
        } else {
            peer.setAttribute(name, value)
            if (name == "for" && js("typeof peer.htmlFor !== 'undefined'") as Boolean) {
                peer.htmlFor = value
            }
        }
    }

    actual fun syncTextContent(element: WebDomElement, text: String) {
        val peer: dynamic = element.browserPeer ?: return
        if (element.children.isEmpty()) {
            peer.textContent = text
        }
    }

    actual fun syncInnerHTML(element: WebDomElement, html: String) {
        val peer: dynamic = element.browserPeer ?: return
        peer.innerHTML = html
    }

    actual fun syncValue(element: WebDomElement, value: String) {
        val peer: dynamic = element.browserPeer ?: return
        peer.value = value
    }

    actual fun syncChecked(element: WebDomElement, checked: Boolean) {
        val peer: dynamic = element.browserPeer ?: return
        peer.checked = checked
    }

    actual fun syncDisabled(element: WebDomElement, disabled: Boolean) {
        val peer: dynamic = element.browserPeer ?: return
        peer.disabled = disabled
        if (disabled) {
            peer.setAttribute("aria-disabled", "true")
            if (js("typeof document !== 'undefined' && document.activeElement === peer && typeof peer.blur === 'function'") as Boolean) {
                peer.blur()
            }
        } else {
            peer.removeAttribute("aria-disabled")
        }
    }

    actual fun syncReadOnly(element: WebDomElement, readOnly: Boolean) {
        val peer: dynamic = element.browserPeer ?: return
        peer.readOnly = readOnly
    }

    actual fun syncMultiple(element: WebDomElement, multiple: Boolean) {
        val peer: dynamic = element.browserPeer ?: return
        peer.multiple = multiple
    }

    actual fun syncDirectory(element: WebDomElement, directory: Boolean) {
        val peer: dynamic = element.browserPeer ?: return
        peer.webkitdirectory = directory
    }

    actual fun syncAccept(element: WebDomElement, accept: String) {
        val peer: dynamic = element.browserPeer ?: return
        peer.accept = accept
    }

    actual fun syncScrollTop(element: WebDomElement, scrollTop: Double) {
        val peer: dynamic = element.browserPeer ?: return
        val current = (peer.scrollTop as? Number)?.toDouble() ?: 0.0
        if (kotlin.math.abs(current - scrollTop) > 1.0) {
            peer.scrollTop = scrollTop
        }
    }

    actual fun syncScrollLeft(element: WebDomElement, scrollLeft: Double) {
        val peer: dynamic = element.browserPeer ?: return
        val current = (peer.scrollLeft as? Number)?.toDouble() ?: 0.0
        if (kotlin.math.abs(current - scrollLeft) > 1.0) {
            peer.scrollLeft = scrollLeft
        }
    }

    actual fun scrollTo(element: WebDomElement, x: Int, y: Int, smooth: Boolean) {
        val peer: dynamic = element.browserPeer ?: return
        if (smooth && js("typeof peer.scrollTo === 'function'") as Boolean) {
            try {
                val opts: dynamic = js("({})")
                opts.left = x
                opts.top = y
                opts.behavior = "smooth"
                peer.scrollTo(opts)
                return
            } catch (_: Throwable) {
                // Fall back to direct assignment
            }
        }
        peer.scrollLeft = x
        peer.scrollTop = y
    }

    actual fun getScrollLeft(element: WebDomElement, fallback: Int): Int {
        val peer: dynamic = element.browserPeer ?: return fallback
        return (peer.scrollLeft as? Number)?.toInt() ?: fallback
    }

    actual fun getScrollTop(element: WebDomElement, fallback: Int): Int {
        val peer: dynamic = element.browserPeer ?: return fallback
        return (peer.scrollTop as? Number)?.toInt() ?: fallback
    }

    actual fun getScrollWidth(element: WebDomElement, fallback: Int): Int {
        val peer: dynamic = element.browserPeer ?: return fallback
        val sw = (peer.scrollWidth as? Number)?.toInt() ?: 0
        return if (sw > 0) sw else fallback
    }

    actual fun getScrollHeight(element: WebDomElement, fallback: Int): Int {
        val peer: dynamic = element.browserPeer ?: return fallback
        val sh = (peer.scrollHeight as? Number)?.toInt() ?: 0
        return if (sh > 0) sh else fallback
    }

    private fun resolveContainerTarget(parent: WebDomElement): dynamic {
        val parentPeer: dynamic = parent.browserPeer ?: return null
        if (parent.tagName.equals("iframe", ignoreCase = true)) {
            val iframeDoc: dynamic = parentPeer.contentDocument ?: parentPeer.contentWindow?.document
            val body: dynamic = iframeDoc?.body
            if (body != null) return body
            return null
        }
        return parentPeer
    }

    actual fun appendChild(parent: WebDomElement, child: WebDomElement) {
        val parentPeer: dynamic = resolveContainerTarget(parent)
        val childPeer: dynamic = child.browserPeer
        if (parentPeer != null && childPeer != null) {
            parentPeer.appendChild(childPeer)
        }
        WebPrintIframeBridge.syncMountedSubtreeIframes(child)
    }

    actual fun insertChildAt(parent: WebDomElement, index: Int, child: WebDomElement) {
        val parentPeer: dynamic = resolveContainerTarget(parent)
        val childPeer: dynamic = child.browserPeer
        if (parentPeer != null && childPeer != null) {
            val children: dynamic = parentPeer.children
            val len = (children?.length as? Number)?.toInt() ?: 0
            if (index < 0 || index >= len) {
                parentPeer.appendChild(childPeer)
            } else {
                val refNode: dynamic = children[index]
                if (refNode != null) {
                    parentPeer.insertBefore(childPeer, refNode)
                } else {
                    parentPeer.appendChild(childPeer)
                }
            }
        }
        WebPrintIframeBridge.syncMountedSubtreeIframes(child)
    }

    actual fun removeChild(parent: WebDomElement, child: WebDomElement) {
        val parentPeer: dynamic = resolveContainerTarget(parent) ?: return
        val childPeer: dynamic = child.browserPeer ?: return
        if (childPeer.parentNode === parentPeer) {
            parentPeer.removeChild(childPeer)
        }
    }

    actual fun clearChildren(parent: WebDomElement) {
        val parentPeer: dynamic = resolveContainerTarget(parent) ?: return
        while (parentPeer.firstChild != null) {
            parentPeer.removeChild(parentPeer.firstChild)
        }
    }

    actual fun getClientWidth(element: WebDomElement, fallback: Int): Int {
        val peer: dynamic = element.browserPeer ?: return fallback
        val cw = (peer.clientWidth as? Number)?.toInt() ?: 0
        if (cw > 0) return cw
        val ow = (peer.offsetWidth as? Number)?.toInt() ?: 0
        return if (ow > 0) ow else fallback
    }

    actual fun getClientHeight(element: WebDomElement, fallback: Int): Int {
        val peer: dynamic = element.browserPeer ?: return fallback
        val ch = (peer.clientHeight as? Number)?.toInt() ?: 0
        if (ch > 0) return ch
        val oh = (peer.offsetHeight as? Number)?.toInt() ?: 0
        return if (oh > 0) oh else fallback
    }

    actual fun getOffsetLeft(element: WebDomElement, fallback: Int): Int {
        val peer: dynamic = element.browserPeer ?: return fallback
        return (peer.offsetLeft as? Number)?.toInt() ?: fallback
    }

    actual fun getOffsetTop(element: WebDomElement, fallback: Int): Int {
        val peer: dynamic = element.browserPeer ?: return fallback
        return (peer.offsetTop as? Number)?.toInt() ?: fallback
    }

    actual fun getViewportWidth(fallback: Int): Int {
        if (!isBrowserEnvironment) return fallback
        val win: dynamic = js("window")
        val doc: dynamic = js("document")
        val iw = (win.innerWidth as? Number)?.toInt() ?: 0
        val cw = (doc.documentElement?.clientWidth as? Number)?.toInt() ?: 0
        val vvw = (win.visualViewport?.width as? Number)?.toInt() ?: 0
        val candidates = listOf(iw, cw, vvw).filter { it > 0 }
        return if (candidates.isNotEmpty()) candidates.min() else fallback
    }

    actual fun getViewportHeight(fallback: Int): Int {
        if (!isBrowserEnvironment) return fallback
        val win: dynamic = js("window")
        val doc: dynamic = js("document")
        val ih = (win.innerHeight as? Number)?.toInt() ?: 0
        val ch = (doc.documentElement?.clientHeight as? Number)?.toInt() ?: 0
        val vvh = (win.visualViewport?.height as? Number)?.toInt() ?: 0
        val candidates = listOf(ih, ch, vvh).filter { it > 0 }
        return if (candidates.isNotEmpty()) candidates.min() else fallback
    }

    actual fun setDocumentTitle(title: String) {
        if (!isBrowserEnvironment) return
        val doc: dynamic = js("document")
        doc.title = title
    }

    actual fun setDocumentTheme(theme: String) {
        val resolved = recordDocumentThemeState(theme)
        if (!isBrowserEnvironment) return
        val doc: dynamic = js("document")
        val root: dynamic = doc.documentElement ?: return
        root.setAttribute("data-bs-theme", resolved)
        if (root.style != null) {
            root.style.colorScheme = resolved
        }
        if (root.classList != null) {
            root.classList.toggle("bs-theme-dark", resolved == "dark")
            root.classList.toggle("bs-theme-light", resolved == "light")
        }
    }

    actual fun syncBootstrapTheme(themeCssValue: String) {
        setDocumentTheme(themeCssValue)
    }

    private fun stripLinkPath(rawHref: String): String {
        val noQuery = rawHref.trim().substringBefore('?').substringBefore('#')
        val withoutOrigin = if (noQuery.startsWith("http://", ignoreCase = true) || noQuery.startsWith("https://", ignoreCase = true)) {
            val schemeEnd = noQuery.indexOf("://") + 3
            val pathStart = noQuery.indexOf('/', schemeEnd)
            if (pathStart >= 0) noQuery.substring(pathStart) else ""
        } else {
            noQuery
        }
        return withoutOrigin.replace('\\', '/').removePrefix("./").trimStart('/')
    }

    private fun styleLinkPathsMatch(candHref: String, targetHref: String): Boolean {
        if (candHref == targetHref) return true
        val candPath = stripLinkPath(candHref)
        val targetPath = stripLinkPath(targetHref)
        if (candPath.isEmpty() || targetPath.isEmpty()) return false
        if (candPath == targetPath) return true
        if ('/' in targetPath) {
            return candPath.endsWith("/$targetPath") || targetPath.endsWith("/$candPath")
        }
        return candPath.substringAfterLast('/') == targetPath
    }

    private fun resolveOrCreateStyleSheetLink(doc: dynamic, head: dynamic, id: String, href: String): Pair<dynamic, Boolean> {
        var link: dynamic = doc.getElementById(id)
        if (link == null) {
            val existingLinks: dynamic = head.querySelectorAll("link[rel='stylesheet']")
            val len = (existingLinks?.length as? Number)?.toInt() ?: 0
            for (i in 0 until len) {
                val candidate: dynamic = existingLinks.item(i)
                val candHref = (candidate?.getAttribute("href") as? String).orEmpty()
                if (styleLinkPathsMatch(candHref, href)) {
                    link = candidate
                    val existingId = (link.id as? String).orEmpty()
                    if (existingId.isEmpty()) {
                        link.id = id
                    }
                    break
                }
            }
        }
        if (link == null) {
            link = doc.createElement("link")
            link.id = id
            link.setAttribute("rel", "stylesheet")
            link.setAttribute("href", href)
            return Pair(link, true)
        } else {
            val existingHref = (link.getAttribute("href") as? String).orEmpty()
            if (existingHref.isEmpty() || !styleLinkPathsMatch(existingHref, href) || ('?' in href && '?' !in existingHref)) {
                link.setAttribute("href", href)
            }
            return Pair(link, false)
        }
    }

    private fun findFirstThemeOrAppStyleAnchor(doc: dynamic, head: dynamic, selfLink: dynamic): dynamic {
        val children: dynamic = head.children ?: return null
        val len = (children.length as? Number)?.toInt() ?: 0
        for (i in 0 until len) {
            val child: dynamic = children.item(i) ?: continue
            if (child === selfLink) continue
            val cid = (child.id as? String).orEmpty()
            val tag = (child.tagName as? String)?.lowercase().orEmpty()
            if (cid == "genericui-build-theme-css" || cid == WebStyleSheetManager.RUNTIME_THEME_STYLE_ID) {
                return child
            }
            if (tag == "link") {
                val rel = (child.getAttribute("rel") as? String)?.lowercase().orEmpty()
                if (rel == "stylesheet") {
                    val chref = (child.getAttribute("href") as? String).orEmpty().trim()
                    if (cid.startsWith("genericui-app-css") ||
                        chref.startsWith("app/") ||
                        chref.startsWith("./app/") ||
                        chref.contains("/app/")
                    ) {
                        return child
                    }
                }
            }
        }
        return doc.getElementById("genericui-build-theme-css")
    }

    actual fun addStyleSheetLink(id: String, href: String) {
        if (!isBrowserEnvironment) return
        val doc: dynamic = js("document")
        val head: dynamic = doc.head ?: return
        val (link, created) = resolveOrCreateStyleSheetLink(doc, head, id, href)
        if (created) {
            val runtimeThemeEl: dynamic = doc.getElementById(WebStyleSheetManager.RUNTIME_THEME_STYLE_ID)
            if (runtimeThemeEl != null && runtimeThemeEl.parentNode === head) {
                head.insertBefore(link, runtimeThemeEl)
            } else {
                head.appendChild(link)
            }
        }
    }

    actual fun addStyleSheetLinkBeforeThemeAndApp(id: String, href: String) {
        if (!isBrowserEnvironment) return
        val doc: dynamic = js("document")
        val head: dynamic = doc.head ?: return
        val (link, _) = resolveOrCreateStyleSheetLink(doc, head, id, href)
        val anchor: dynamic = findFirstThemeOrAppStyleAnchor(doc, head, link)
        if (anchor != null && anchor.parentNode === head) {
            val children: dynamic = head.children
            val len = (children?.length as? Number)?.toInt() ?: 0
            var linkIdx = -1
            var anchorIdx = -1
            for (i in 0 until len) {
                val item: dynamic = children.item(i)
                if (item === link) linkIdx = i
                if (item === anchor) anchorIdx = i
            }
            if (linkIdx < 0 || (anchorIdx >= 0 && linkIdx > anchorIdx)) {
                head.insertBefore(link, anchor)
            }
        } else if (link.parentNode !== head) {
            head.appendChild(link)
        }
    }

    actual fun removeStyleSheetLink(id: String) {
        if (!isBrowserEnvironment) return
        val doc: dynamic = js("document")
        val link: dynamic = doc.getElementById(id)
        if (link != null && link.parentNode != null) {
            link.parentNode.removeChild(link)
        }
        if (id == "genericui-bootstrap-css") {
            val jsEl: dynamic = doc.getElementById("genericui-bootstrap-js")
            if (jsEl != null && jsEl.parentNode != null) {
                jsEl.parentNode.removeChild(jsEl)
            }
        }
    }

    actual fun setHeadStyleElement(id: String, cssText: String?) {
        if (!isBrowserEnvironment) return
        val doc: dynamic = js("document")
        val head: dynamic = doc.head ?: return
        val existing: dynamic = doc.getElementById(id)
        if (cssText.isNullOrBlank()) {
            if (existing != null && existing.parentNode != null) {
                existing.parentNode.removeChild(existing)
            }
            return
        }
        val styleEl: dynamic = if (existing != null) {
            existing
        } else {
            val created: dynamic = doc.createElement("style")
            created.id = id
            head.appendChild(created)
            created
        }
        styleEl.textContent = cssText
        if (styleEl.parentNode !== head) {
            head.appendChild(styleEl)
        }
    }

    actual fun isBrowserDarkMode(onSystemThemeChanged: ((Boolean) -> Unit)?): Boolean {
        if (!isBrowserEnvironment) return true
        val win: dynamic = js("window")
        if (!(js("typeof win.matchMedia === 'function'") as Boolean)) return true
        val mql: dynamic = win.matchMedia("(prefers-color-scheme: dark)") ?: return true
        val isDarkMode = (mql.matches as? Boolean) ?: true
        if (onSystemThemeChanged != null && js("typeof mql.addEventListener === 'function'") as Boolean) {
            mql.addEventListener("change", { ev: dynamic ->
                val matches = (ev?.matches as? Boolean) ?: true
                onSystemThemeChanged(matches)
            })
        }
        return isDarkMode
    }

    actual fun triggerClick(element: WebDomElement): Boolean {
        if (!isBrowserEnvironment) return false
        val peer: dynamic = element.browserPeer ?: return false
        if (js("typeof peer.click === 'function'") as Boolean) {
            peer.click()
            return true
        }
        return false
    }

    actual fun focusDomElement(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer: dynamic = element.browserPeer ?: return
        if (js("typeof document !== 'undefined' && document.activeElement !== peer && typeof peer.focus === 'function'") as Boolean) {
            peer.focus()
        }
    }

    actual fun blurDomElement(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer: dynamic = element.browserPeer ?: return
        if (js("typeof document !== 'undefined' && document.activeElement === peer && typeof peer.blur === 'function'") as Boolean) {
            peer.blur()
        }
    }

    actual fun registerWindowResize(onResize: (Int, Int) -> Unit) {
        if (!isBrowserEnvironment) return
        val win: dynamic = js("window")
        val notify = {
            val w = getViewportWidth(1280)
            val h = getViewportHeight(720)
            onResize(w, h)
        }
        win.addEventListener("resize", { notify() })
        win.addEventListener("orientationchange", { notify() })
        val vv: dynamic = win.visualViewport
        if (vv != null && js("typeof vv.addEventListener === 'function'") as Boolean) {
            vv.addEventListener("resize", { notify() })
        }
    }

    actual fun observeElementLayoutSize(
        element: WebDomElement,
        onSizeChanged: ((widthPx: Int, heightPx: Int) -> Unit)?
    ) {
        if (!isBrowserEnvironment) return
        val peer: dynamic = element.browserPeer ?: return
        try {
            val prevObserver: dynamic = peer.__genericUiResizeObserver
            if (prevObserver != null && js("typeof prevObserver.disconnect === 'function'") as Boolean) {
                prevObserver.disconnect()
                peer.__genericUiResizeObserver = null
            }
            if (onSizeChanged == null) {
                peer.__genericUiLayoutSizeCb = null
                return
            }
            peer.__genericUiLayoutSizeCb = onSizeChanged
            val emitCurrent = {
                val w = (peer.clientWidth as? Number)?.toInt() ?: 0
                val h = (peer.clientHeight as? Number)?.toInt() ?: 0
                element.clientWidth = w
                element.clientHeight = h
                onSizeChanged(w, h)
            }
            if (js("typeof ResizeObserver === 'function'") as Boolean) {
                val observer = js(
                    "new ResizeObserver(function(entries) { " +
                        "var cb = peer.__genericUiLayoutSizeCb; " +
                        "if (typeof cb !== 'function') return; " +
                        "var w = peer.clientWidth | 0; " +
                        "var h = peer.clientHeight | 0; " +
                        "if (entries && entries.length > 0 && entries[0].contentRect) { " +
                        "  var cr = entries[0].contentRect; " +
                        "  if (cr.width > 0) w = Math.round(cr.width); " +
                        "  if (cr.height > 0) h = Math.round(cr.height); " +
                        "} " +
                        "cb(w, h); " +
                        "})"
                )
                observer.observe(peer)
                peer.__genericUiResizeObserver = observer
            }
            schedulePostLayoutPass {
                if (peer.__genericUiLayoutSizeCb === onSizeChanged) {
                    emitCurrent()
                }
            }
        } catch (_: Throwable) {
            // Ignore ResizeObserver unsupported errors
        }
    }

    actual fun schedulePostLayoutPass(block: () -> Unit) {
        if (!isBrowserEnvironment) return
        val win: dynamic = js("window")
        if (js("typeof win.requestAnimationFrame === 'function'") as Boolean) {
            win.requestAnimationFrame({
                block()
            })
        } else if (js("typeof win.setTimeout === 'function'") as Boolean) {
            win.setTimeout({
                block()
            }, 0)
        }
    }

    actual fun requestAnimationFrame(callback: () -> Unit): Int =
        requestAnimationFrameTimestamped { _ -> callback() }

    actual fun requestAnimationFrameTimestamped(callback: (Double) -> Unit): Int {
        val hasWindowRaf = js(
            "typeof window !== 'undefined' && typeof window.requestAnimationFrame === 'function'"
        ) as Boolean
        if (hasWindowRaf) {
            val win: dynamic = js("window")
            return (win.requestAnimationFrame({ ts: dynamic ->
                val ms = (ts as? Number)?.toDouble()
                    ?: (js("typeof performance !== 'undefined' && typeof performance.now === 'function' ? performance.now() : Date.now()") as Number).toDouble()
                callback(ms)
            }) as? Number)?.toInt() ?: -1
        }
        val hasSetTimeout = js("typeof setTimeout === 'function'") as Boolean
        if (hasSetTimeout) {
            val g: dynamic = js("typeof globalThis !== 'undefined' ? globalThis : ({})")
            if (g.__genericUiRafFallbacks == null) {
                g.__genericUiRafFallbacks = js("new Map()")
            }
            val rawNext = ((g.__genericUiNextRafId as? Number)?.toInt() ?: 0) + 1
            val finalId = if (rawNext > 0) rawNext else 1
            g.__genericUiNextRafId = finalId
            val timerCallback: () -> Unit = {
                g.__genericUiRafFallbacks.delete(finalId)
                val ms = (js("typeof performance !== 'undefined' && typeof performance.now === 'function' ? performance.now() : Date.now()") as Number).toDouble()
                callback(ms)
            }
            val timer: dynamic = js("(function(fn) { return setTimeout(fn, 16); })")(timerCallback)
            g.__genericUiRafFallbacks.set(finalId, timer)
            return finalId
        }
        return -1
    }

    actual fun cancelAnimationFrame(handle: Int) {
        if (handle <= 0) return
        val hasWindowRaf = js(
            "typeof window !== 'undefined' && typeof window.requestAnimationFrame === 'function' && typeof window.cancelAnimationFrame === 'function'"
        ) as Boolean
        if (hasWindowRaf) {
            val win: dynamic = js("window")
            win.cancelAnimationFrame(handle)
            return
        }
        val g: dynamic = js("typeof globalThis !== 'undefined' ? globalThis : null")
        val map: dynamic = g?.__genericUiRafFallbacks
        if (map != null && (map.has(handle) as? Boolean) == true) {
            val timer: dynamic = map.get(handle)
            map.delete(handle)
            if (js("typeof clearTimeout === 'function'") as Boolean) {
                js("(function(t) { clearTimeout(t); })")(timer)
            }
        }
    }

    actual fun animateElementProperty(
        element: WebDomElement,
        property: String,
        fromValue: String?,
        toValue: String,
        durationMs: Int,
        delayMs: Int,
        timingCss: String,
        onComplete: (committed: Boolean) -> Unit
    ): Boolean {
        if (!isBrowserEnvironment) return false
        val peer: dynamic = element.browserPeer ?: return false
        val hasFrom = !fromValue.isNullOrEmpty()
        val animateFn: dynamic = js(
            """
            (function(peer, cssProp, hasFrom, fromVal, toVal, durationMs, delayMs, timingCss, onComplete) {
                try {
                    if (!peer) return false;
                    var camelProp = cssProp.replace(/-([a-z])/g, function(_, ch) { return ch.toUpperCase(); });
                    if (!peer.__genericUiActiveAnimations) peer.__genericUiActiveAnimations = {};
                    var activeMap = peer.__genericUiActiveAnimations;
                    var prev = activeMap[camelProp];
                    var resolvedFrom = hasFrom ? fromVal : null;
                    if (prev) {
                        try {
                            if (typeof window !== 'undefined' && typeof window.getComputedStyle === 'function') {
                                var cs = window.getComputedStyle(peer);
                                if (cs && cs[camelProp] !== undefined && cs[camelProp] !== '') {
                                    resolvedFrom = String(cs[camelProp]);
                                }
                            }
                        } catch (_e) {}
                        delete activeMap[camelProp];
                        try { if (typeof prev.cancel === 'function') prev.cancel(); } catch (_e) {}
                    }
                    var dur = durationMs > 0 ? durationMs : 0;
                    var del = delayMs > 0 ? delayMs : 0;
                    if (dur === 0 && del === 0) {
                        try {
                            if (peer.style && typeof peer.style.setProperty === 'function') {
                                peer.style.setProperty(cssProp, toVal);
                            }
                        } catch (_e) {}
                        onComplete(true);
                        return true;
                    }
                    if (typeof peer.animate === 'function') {
                        var kfTo = {};
                        kfTo[camelProp] = toVal;
                        var keyframes;
                        if (resolvedFrom !== null && resolvedFrom !== undefined && resolvedFrom !== '') {
                            var kfFrom = {};
                            kfFrom[camelProp] = resolvedFrom;
                            keyframes = [kfFrom, kfTo];
                        } else {
                            keyframes = [kfTo];
                        }
                        var settled = false;
                        var safetyTimer = null;
                        var anim = peer.animate(keyframes, {
                            duration: dur,
                            delay: del,
                            easing: timingCss || 'ease',
                            fill: 'both'
                        });
                        var entry = { anim: anim, cancel: null };
                        var settle = function(commitFinal) {
                            if (settled) return;
                            settled = true;
                            if (safetyTimer !== null && typeof clearTimeout === 'function') {
                                clearTimeout(safetyTimer);
                                safetyTimer = null;
                            }
                            if (activeMap[camelProp] === entry) {
                                delete activeMap[camelProp];
                            }
                            if (commitFinal) {
                                try {
                                    if (peer.style && typeof peer.style.setProperty === 'function') {
                                        peer.style.setProperty(cssProp, toVal);
                                    }
                                } catch (_e) {}
                                try { if (typeof anim.cancel === 'function') anim.cancel(); } catch (_e) {}
                            }
                            onComplete(commitFinal);
                        };
                        entry.cancel = function() {
                            try { if (typeof anim.cancel === 'function') anim.cancel(); } catch (_e) {}
                            settle(false);
                        };
                        anim.onfinish = function() { settle(true); };
                        anim.oncancel = function() { settle(false); };
                        activeMap[camelProp] = entry;
                        if (typeof setTimeout === 'function') {
                            safetyTimer = setTimeout(function() { settle(true); }, dur + del + 120);
                        }
                        return true;
                    }
                    return false;
                } catch (_e) {
                    return false;
                }
            })
            """
        )
        return (animateFn(
            peer,
            property,
            hasFrom,
            fromValue ?: "",
            toValue,
            durationMs.coerceAtLeast(0),
            delayMs.coerceAtLeast(0),
            timingCss,
            onComplete
        ) as? Boolean) == true
    }

    actual fun cancelElementPropertyAnimation(element: WebDomElement, property: String) {
        if (!isBrowserEnvironment) return
        val peer: dynamic = element.browserPeer ?: return
        val cancelFn: dynamic = js(
            """
            (function(peer, cssProp) {
                try {
                    if (!peer || !peer.__genericUiActiveAnimations) return;
                    var camelProp = cssProp.replace(/-([a-z])/g, function(_, ch) { return ch.toUpperCase(); });
                    var entry = peer.__genericUiActiveAnimations[camelProp];
                    if (entry) {
                        delete peer.__genericUiActiveAnimations[camelProp];
                        if (typeof entry.cancel === 'function') entry.cancel();
                    }
                } catch (_e) {}
            })
            """
        )
        cancelFn(peer, property)
    }

    actual fun cancelAllElementPropertyAnimations(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer: dynamic = element.browserPeer ?: return
        val cancelAllFn: dynamic = js(
            """
            (function(peer) {
                try {
                    if (!peer || !peer.__genericUiActiveAnimations) return;
                    var activeMap = peer.__genericUiActiveAnimations;
                    var keys = Object.keys(activeMap);
                    for (var i = 0; i < keys.length; i++) {
                        var k = keys[i];
                        var entry = activeMap[k];
                        delete activeMap[k];
                        if (entry && typeof entry.cancel === 'function') {
                            entry.cancel();
                        }
                    }
                } catch (_e) {}
            })
            """
        )
        cancelAllFn(peer)
    }

    actual fun scheduleTimeout(delayMs: Int, block: () -> Unit): Boolean {
        if (!isBrowserEnvironment) return false
        val win: dynamic = js("window")
        if (js("typeof win.setTimeout === 'function'") as Boolean) {
            win.setTimeout({
                block()
            }, delayMs.coerceAtLeast(0))
            return true
        }
        return false
    }

    actual fun setTimeoutId(delayMs: Int, block: () -> Unit): Int {
        if (!isBrowserEnvironment) return -1
        val win: dynamic = js("window")
        if (js("typeof win.setTimeout === 'function'") as Boolean) {
            return (win.setTimeout({
                block()
            }, delayMs.coerceAtLeast(0)) as? Number)?.toInt() ?: -1
        }
        return -1
    }

    actual fun setIntervalId(intervalMs: Int, block: () -> Unit): Int {
        if (!isBrowserEnvironment) return -1
        val win: dynamic = js("window")
        if (js("typeof win.setInterval === 'function'") as Boolean) {
            return (win.setInterval({
                block()
            }, intervalMs.coerceAtLeast(1)) as? Number)?.toInt() ?: -1
        }
        return -1
    }

    actual fun clearTimeoutId(timerId: Int): Boolean {
        if (!isBrowserEnvironment) return false
        val win: dynamic = js("window")
        if (js("typeof win.clearTimeout === 'function'") as Boolean) {
            win.clearTimeout(timerId)
            return true
        }
        return false
    }

    actual fun clearIntervalId(timerId: Int): Boolean {
        if (!isBrowserEnvironment) return false
        val win: dynamic = js("window")
        if (js("typeof win.clearInterval === 'function'") as Boolean) {
            win.clearInterval(timerId)
            return true
        }
        return false
    }

    actual fun showAlert(message: String) {
        if (!isBrowserEnvironment) return
        val win: dynamic = js("window")
        if (js("typeof win.alert === 'function'") as Boolean) {
            win.alert(message)
        }
    }

    actual fun showConfirm(message: String): Boolean {
        if (!isBrowserEnvironment) return false
        return try {
            val win: dynamic = js("window")
            if (js("typeof win.confirm === 'function'") as Boolean) {
                (win.confirm(message) as? Boolean) ?: false
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    actual fun showPrompt(message: String, defaultValue: String): String? {
        if (!isBrowserEnvironment) return null
        return try {
            val win: dynamic = js("window")
            if (js("typeof win.prompt === 'function'") as Boolean) {
                win.prompt(message, defaultValue) as? String
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    actual val hasLocalStorage: Boolean
        get() = isBrowserEnvironment && (js("typeof window.localStorage !== 'undefined' && window.localStorage !== null") as Boolean)

    actual fun localStorageGetItem(key: String): String? {
        if (hasLocalStorage) {
            val stored = try {
                val ls: dynamic = js("window.localStorage")
                ls.getItem(key) as? String
            } catch (_: Throwable) {
                null
            }
            if (stored != null) return stored
        }
        return headlessLocalStorage[key]
    }

    actual fun localStorageSetItem(key: String, value: String): Boolean {
        if (!hasLocalStorage) {
            headlessLocalStorage[key] = value
            return true
        }
        return try {
            val ls: dynamic = js("window.localStorage")
            ls.setItem(key, value)
            headlessLocalStorage[key] = value
            true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun localStorageRemoveItem(key: String): Boolean {
        val existedInHeadless = headlessLocalStorage.remove(key) != null
        if (!hasLocalStorage) return existedInHeadless
        return try {
            val ls: dynamic = js("window.localStorage")
            ls.removeItem(key)
            true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun localStorageClear(): Boolean {
        if (!hasLocalStorage) {
            headlessLocalStorage.clear()
            return true
        }
        return try {
            val ls: dynamic = js("window.localStorage")
            ls.clear()
            headlessLocalStorage.clear()
            true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun localStorageKeys(): List<String> {
        val out = LinkedHashSet<String>()
        if (hasLocalStorage) {
            try {
                val ls: dynamic = js("window.localStorage")
                val len = (ls.length as? Number)?.toInt() ?: 0
                for (i in 0 until len) {
                    val k = ls.key(i) as? String
                    if (k != null) out.add(k)
                }
            } catch (_: Throwable) {
                // Ignore localStorage security errors
            }
        }
        out.addAll(headlessLocalStorage.keys)
        return out.toList()
    }

    actual fun registerStorageListener(onStorageChanged: (key: String?, newValue: String?) -> Unit) {
        headlessStorageListeners.add(onStorageChanged)
        if (!isBrowserEnvironment) return
        val win: dynamic = js("window")
        win.addEventListener("storage", { ev: dynamic ->
            val k = ev.key as? String
            val nv = ev.newValue as? String
            onStorageChanged(k, nv)
        })
    }

    private val headlessHistoryEntries = mutableListOf<Triple<String, Int, String?>>()
    private var headlessHistoryCursor: Int = -1
    private var headlessCurrentHash: String = ""
    private var headlessLocationSearch: String? = null
    private val headlessPopStateListeners = mutableListOf<(String, Int?, String?) -> Unit>()

    actual fun resetSimulatedHistoryState() {
        headlessHistoryEntries.clear()
        headlessHistoryCursor = -1
        headlessCurrentHash = ""
        headlessLocationSearch = null
        headlessPopStateListeners.clear()
    }

    actual fun getLocationHash(): String {
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) return headlessCurrentHash
        return try {
            val raw = (js("window.location.hash") as? String).orEmpty()
            raw.removePrefix("#")
        } catch (_: Throwable) {
            headlessCurrentHash
        }
    }

    actual fun getLocationSearch(): String {
        headlessLocationSearch?.let { return it }
        if (!isBrowserEnvironment) return ""
        return try {
            (js("window.location.search") as? String).orEmpty()
        } catch (_: Throwable) {
            ""
        }
    }

    actual fun setHeadlessLocationSearch(search: String?) {
        headlessLocationSearch = search
    }

    actual fun setLocationHash(hash: String) {
        val clean = hash.removePrefix("#")
        headlessCurrentHash = clean
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) {
            val state = getCurrentHistoryState()
            for (listener in headlessPopStateListeners.toList()) {
                listener(clean, state.first, state.second)
            }
            return
        }
        try {
            val win: dynamic = js("window")
            win.location.hash = if (clean.isEmpty()) "" else "#$clean"
        } catch (_: Throwable) {
            // Ignore restricted location hash updates
        }
    }

    actual fun historyPushState(routeHash: String, historyIndex: Int, title: String, stateJson: String?) {
        val clean = routeHash.removePrefix("#")
        headlessCurrentHash = clean
        while (headlessHistoryEntries.size > headlessHistoryCursor + 1 && headlessHistoryEntries.isNotEmpty()) {
            headlessHistoryEntries.removeAt(headlessHistoryEntries.lastIndex)
        }
        headlessHistoryEntries.add(Triple(clean, historyIndex, stateJson))
        headlessHistoryCursor = headlessHistoryEntries.lastIndex
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) return
        try {
            val win: dynamic = js("window")
            val stateObj: dynamic = js("({})")
            stateObj.genericUiRoute = clean
            stateObj.genericUiIndex = historyIndex
            stateObj.genericUiStateJson = stateJson
            val urlHash = if (clean.isEmpty()) "#" else "#$clean"
            win.history.pushState(stateObj, title, urlHash)
        } catch (_: Throwable) {
            // Ignore sandboxed history errors
        }
    }

    actual fun historyReplaceState(routeHash: String, historyIndex: Int, title: String, stateJson: String?) {
        val clean = routeHash.removePrefix("#")
        headlessCurrentHash = clean
        if (headlessHistoryCursor in headlessHistoryEntries.indices) {
            headlessHistoryEntries[headlessHistoryCursor] = Triple(clean, historyIndex, stateJson)
        } else {
            headlessHistoryEntries.add(Triple(clean, historyIndex, stateJson))
            headlessHistoryCursor = headlessHistoryEntries.lastIndex
        }
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) return
        try {
            val win: dynamic = js("window")
            val stateObj: dynamic = js("({})")
            stateObj.genericUiRoute = clean
            stateObj.genericUiIndex = historyIndex
            stateObj.genericUiStateJson = stateJson
            val urlHash = if (clean.isEmpty()) "#" else "#$clean"
            win.history.replaceState(stateObj, title, urlHash)
        } catch (_: Throwable) {
            // Ignore sandboxed history errors
        }
    }

    actual fun historyBack(): Boolean {
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) {
            if (headlessHistoryCursor <= 0) return false
            headlessHistoryCursor -= 1
            val entry = headlessHistoryEntries[headlessHistoryCursor]
            headlessCurrentHash = entry.first
            for (listener in headlessPopStateListeners.toList()) {
                listener(entry.first, entry.second, entry.third)
            }
            return true
        }
        return try {
            val win: dynamic = js("window")
            win.history.back()
            true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun historyForward(): Boolean {
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) {
            if (headlessHistoryCursor + 1 >= headlessHistoryEntries.size) return false
            headlessHistoryCursor += 1
            val entry = headlessHistoryEntries[headlessHistoryCursor]
            headlessCurrentHash = entry.first
            for (listener in headlessPopStateListeners.toList()) {
                listener(entry.first, entry.second, entry.third)
            }
            return true
        }
        return try {
            val win: dynamic = js("window")
            win.history.forward()
            true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun getCurrentHistoryState(): Pair<Int?, String?> {
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) {
            val entry = headlessHistoryEntries.getOrNull(headlessHistoryCursor) ?: return null to null
            return entry.second to entry.third
        }
        return try {
            val st: dynamic = js("window.history && window.history.state")
            if (st == null || st == undefined) {
                val entry = headlessHistoryEntries.getOrNull(headlessHistoryCursor)
                (entry?.second) to (entry?.third)
            } else {
                val idx = (st.genericUiIndex as? Number)?.toInt()
                val json = st.genericUiStateJson as? String
                idx to json
            }
        } catch (_: Throwable) {
            null to null
        }
    }

    actual fun registerPopStateListener(onPopState: (routeHash: String, historyIndex: Int?, stateJson: String?) -> Unit) {
        headlessPopStateListeners.add(onPopState)
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) return
        try {
            val win: dynamic = js("window")
            win.addEventListener("popstate", { ev: dynamic ->
                val st = ev.state
                val route = (st?.genericUiRoute as? String)
                    ?: ((win.location.hash as? String).orEmpty().removePrefix("#"))
                val idx = (st?.genericUiIndex as? Number)?.toInt()
                val json = st?.genericUiStateJson as? String
                headlessCurrentHash = route
                onPopState(route, idx, json)
            })
            win.addEventListener("hashchange", { _: dynamic ->
                val route = (win.location.hash as? String).orEmpty().removePrefix("#")
                if (route != headlessCurrentHash) {
                    headlessCurrentHash = route
                    val st = win.history?.state
                    val idx = (st?.genericUiIndex as? Number)?.toInt()
                    val json = st?.genericUiStateJson as? String
                    onPopState(route, idx, json)
                }
            })
        } catch (_: Throwable) {
            // Ignore listener registration errors
        }
    }

    private fun getJsPreloadedStore(): dynamic = try {
        js("(typeof window !== 'undefined' && window.__GENERICUI_PRELOADED_RESOURCES__) || (typeof globalThis !== 'undefined' && globalThis.__GENERICUI_PRELOADED_RESOURCES__) || null")
    } catch (_: Throwable) {
        null
    }

    private fun ensureJsPreloadedStore(): dynamic = try {
        js(
            "(() => { " +
                "const g = typeof window !== 'undefined' ? window : globalThis; " +
                "if (!g.__GENERICUI_PRELOADED_RESOURCES__) g.__GENERICUI_PRELOADED_RESOURCES__ = {}; " +
                "return g.__GENERICUI_PRELOADED_RESOURCES__; " +
                "})()"
        )
    } catch (_: Throwable) {
        null
    }

    private fun findJsPreloadedEntry(key: String): dynamic {
        val store: dynamic = getJsPreloadedStore() ?: return null
        for (candidate in expandPreloadedResourceLookupKeys(key)) {
            val found: dynamic = store[candidate]
            if (found != null && found !== undefined) {
                return found
            }
        }
        return null
    }

    actual fun getPreloadedResourceUrl(key: String): String? {
        val entry: dynamic = findJsPreloadedEntry(key)
        if (entry != null) {
            val imgSrc = (entry.imageElement?.src as? String)?.takeIf { it.isNotBlank() }
            if (imgSrc != null) return imgSrc
            val url = (entry.url as? String)?.takeIf { it.isNotBlank() }
            if (url != null) return url
            val relUrl = (entry.relativeUrl as? String)?.takeIf { it.isNotBlank() }
            if (relUrl != null) return relUrl
            val dataUrl = (entry.dataUrl as? String)?.takeIf { it.isNotBlank() }
            if (dataUrl != null) return dataUrl
        }
        return getPreloadedUrlFromMemory(key)
    }

    actual fun getPreloadedImageUrl(key: String): String? {
        val entry: dynamic = findJsPreloadedEntry(key)
        if (entry != null) {
            val kind = (entry.kind as? String).orEmpty()
            val mime = (entry.mimeType as? String).orEmpty()
            if (kind == "image" || mime.startsWith("image/", ignoreCase = true) || entry.imageElement != null) {
                val imgSrc = (entry.imageElement?.src as? String)?.takeIf { it.isNotBlank() }
                if (imgSrc != null) return imgSrc
                val url = (entry.url as? String)?.takeIf { it.isNotBlank() }
                if (url != null) return url
                val relUrl = (entry.relativeUrl as? String)?.takeIf { it.isNotBlank() }
                if (relUrl != null) return relUrl
                val dataUrl = (entry.dataUrl as? String)?.takeIf { it.isNotBlank() }
                if (dataUrl != null) return dataUrl
            }
        }
        return getPreloadedImageUrlFromMemory(key)
    }

    actual fun isPreloadedImageReady(key: String): Boolean {
        val entry: dynamic = findJsPreloadedEntry(key)
        if (entry != null) {
            if ((entry.loaded as? Boolean) == true) return true
            val img: dynamic = entry.imageElement
            if (img != null && (img.complete as? Boolean) == true) return true
            val dataUrl = entry.dataUrl as? String
            if (!dataUrl.isNullOrBlank() && dataUrl.startsWith("data:image/", ignoreCase = true)) return true
        }
        return isPreloadedImageReadyFromMemory(key)
    }

    actual fun getPreloadedImageDimensions(key: String): Pair<Int, Int>? {
        val entry: dynamic = findJsPreloadedEntry(key)
        if (entry != null) {
            val w = (entry.naturalWidth as? Number)?.toInt()
                ?: (entry.imageElement?.naturalWidth as? Number)?.toInt()
                ?: 0
            val h = (entry.naturalHeight as? Number)?.toInt()
                ?: (entry.imageElement?.naturalHeight as? Number)?.toInt()
                ?: 0
            if (w > 0 && h > 0) return w to h
        }
        return getPreloadedImageDimensionsFromMemory(key)
    }

    actual fun getPreloadedResourceDataUrl(key: String): String? {
        getPreloadedDataUrlFromMemory(key)?.let { return it }
        val entry: dynamic = findJsPreloadedEntry(key) ?: return null
        val directDataUrl = entry.dataUrl as? String
        if (!directDataUrl.isNullOrBlank()) {
            return directDataUrl
        }
        val bytes = extractJsEntryBytes(entry)
        val mime = (entry.mimeType as? String)?.takeIf { it.isNotBlank() } ?: DataUrlCodec.guessMimeType(key)
        if (bytes != null) {
            return DataUrlCodec.encodeBytes(bytes, mime)
        }
        val text = entry.text as? String
        if (text != null) {
            return DataUrlCodec.encodeUtf8Text(text, mime)
        }
        return null
    }

    private fun extractJsEntryBytes(entry: dynamic): ByteArray? {
        val rawBytes: dynamic = entry.bytes
        if (rawBytes != null && rawBytes !== undefined) {
            val len = (rawBytes.length as? Number)?.toInt() ?: (rawBytes.byteLength as? Number)?.toInt() ?: -1
            if (len >= 0) {
                return ByteArray(len) { idx -> ((rawBytes[idx] as Number).toInt() and 0xFF).toByte() }
            }
        }
        val dataUrl = entry.dataUrl as? String
        if (!dataUrl.isNullOrBlank()) {
            DataUrlCodec.decodeBytes(dataUrl)?.let { return it }
        }
        val text = entry.text as? String
        if (text != null) {
            return text.encodeToByteArray()
        }
        return null
    }

    actual fun getPreloadedResourceBytes(key: String): ByteArray? {
        getPreloadedBytesFromMemory(key)?.let { return it }
        val entry: dynamic = findJsPreloadedEntry(key) ?: return null
        return extractJsEntryBytes(entry)
    }

    actual fun getPreloadedResourceText(key: String): String? {
        getPreloadedTextFromMemory(key)?.let { return it }
        val entry: dynamic = findJsPreloadedEntry(key) ?: return null
        val text = entry.text as? String
        if (text != null) return text
        return extractJsEntryBytes(entry)?.decodeToString()
    }

    actual fun hasPreloadedResource(key: String): Boolean {
        if (hasPreloadedResourceInMemory(key)) return true
        return findJsPreloadedEntry(key) != null
    }

    actual fun registerPreloadedResource(key: String, mimeType: String, bytes: ByteArray, text: String?) {
        val (resolvedMime, dataUrl, resolvedText) = registerPreloadedResourceInMemory(key, mimeType, bytes, text)
        try {
            val store: dynamic = ensureJsPreloadedStore() ?: return
            val uint8: dynamic = js("new Uint8Array(bytes.length)")
            for (i in bytes.indices) {
                uint8[i] = bytes[i].toInt() and 0xFF
            }
            val record: dynamic = js("({})")
            record.id = key
            record.name = key.substringAfterLast('/').substringBeforeLast('.')
            record.path = key
            record.mimeType = resolvedMime
            record.bytes = uint8
            record.dataUrl = dataUrl
            record.text = resolvedText
            if (resolvedMime.startsWith("image/", ignoreCase = true) && (js("typeof Image === 'function'") as Boolean)) {
                val img: dynamic = js("new Image()")
                img.decoding = "async"
                img.src = dataUrl
                record.imageElement = img
            }
            val (scopedKeys, unscopedKeys) = expandPreloadedResourceRegistrationKeys(key)
            for (candidate in scopedKeys) {
                store[candidate] = record
            }
            for (candidate in unscopedKeys) {
                if (store[candidate] == null || store[candidate] === undefined) {
                    store[candidate] = record
                }
            }
        } catch (_: Throwable) {
            // Ignore JS store write errors
        }
    }

    actual fun registerPreloadedResourceUrl(
        key: String,
        url: String,
        mimeType: String,
        kind: String,
        loaded: Boolean,
        naturalWidth: Int,
        naturalHeight: Int
    ) {
        registerPreloadedResourceUrlInMemory(key, url, mimeType, kind, loaded, naturalWidth, naturalHeight)
        try {
            val store: dynamic = ensureJsPreloadedStore() ?: return
            val record: dynamic = js("({})")
            record.kind = kind
            record.id = key
            record.name = key.substringAfterLast('/').substringBeforeLast('.')
            record.path = key
            record.url = url
            record.relativeUrl = url
            record.mimeType = mimeType.trim().ifEmpty { DataUrlCodec.guessMimeType(key) }
            record.loaded = loaded
            record.naturalWidth = naturalWidth
            record.naturalHeight = naturalHeight
            val (scopedKeys, unscopedKeys) = expandPreloadedResourceRegistrationKeys(key)
            for (candidate in scopedKeys) {
                store[candidate] = record
            }
            for (candidate in unscopedKeys) {
                if (store[candidate] == null || store[candidate] === undefined) {
                    store[candidate] = record
                }
            }
        } catch (_: Throwable) {
            // Ignore JS store write errors
        }
    }

    actual fun clearPreloadedResources() {
        clearPreloadedResourcesInMemory()
        try {
            js(
                "(() => { " +
                    "const g = typeof window !== 'undefined' ? window : globalThis; " +
                    "g.__GENERICUI_PRELOADED_RESOURCES__ = {}; " +
                    "})()"
            )
        } catch (_: Throwable) {
            // Ignore JS store clear errors
        }
    }

    private fun readNodeResourceRootEnv(): String? {
        val value = js(
            "(function() { " +
                "var g = typeof globalThis !== 'undefined' ? globalThis : null; " +
                "var env = g && g.process && g.process.env ? g.process.env : null; " +
                "var root = env ? env.GENERICUI_WEB_RESOURCE_ROOT : null; " +
                "return (typeof root === 'string' && root.trim().length > 0) ? root.trim() : null; " +
                "})()"
        ) as? String
        return value?.takeIf { it.isNotBlank() }
    }

    private fun readNodeStagedFileUint8Array(rootDir: String, relCandidate: String): dynamic {
        return js(
            """
            (function(root, candidate) {
                var g = typeof globalThis !== 'undefined' ? globalThis : null;
                var proc = g && g.process ? g.process : null;
                var fs = null;
                var path = null;
                if (proc && typeof proc.getBuiltinModule === 'function') {
                    try { fs = proc.getBuiltinModule('node:fs') || proc.getBuiltinModule('fs'); } catch (_e) {}
                    try { path = proc.getBuiltinModule('node:path') || proc.getBuiltinModule('path'); } catch (_e) {}
                }
                if (!fs || !path) {
                    var reqFn = (g && typeof g['require'] === 'function')
                        ? g['require']
                        : (proc && proc.mainModule && typeof proc.mainModule['require'] === 'function'
                            ? proc.mainModule['require'].bind(proc.mainModule)
                            : null);
                    if (reqFn) {
                        if (!fs) { try { fs = reqFn('node:fs') || reqFn('fs'); } catch (_e) {} }
                        if (!path) { try { path = reqFn('node:path') || reqFn('path'); } catch (_e) {} }
                    }
                }
                if (!fs || !path) return null;
                var rootAbs = path.resolve(root);
                var targetAbs = path.resolve(rootAbs, candidate);
                var rootPrefix = rootAbs.endsWith(path.sep) ? rootAbs : (rootAbs + path.sep);
                if (targetAbs !== rootAbs && !targetAbs.startsWith(rootPrefix)) return null;
                if (!fs.existsSync(targetAbs)) return null;
                var st = fs.statSync(targetAbs);
                if (!st || typeof st.isFile !== 'function' || !st.isFile()) return null;
                return fs.readFileSync(targetAbs);
            })(rootDir, relCandidate)
            """
        )
    }

    actual internal fun readNodeStagedResourceBytes(relativePath: String): ByteArray? {
        if (isBrowserEnvironment || relativePath.isBlank()) return null
        val candidates = expandNodeStagedResourceCandidatePaths(relativePath)
        if (candidates.isEmpty()) return null
        val rootDir = readNodeResourceRootEnv() ?: return null
        for (candidate in candidates) {
            val raw: dynamic = readNodeStagedFileUint8Array(rootDir, candidate) ?: continue
            val len = (raw.length as? Number)?.toInt() ?: (raw.byteLength as? Number)?.toInt() ?: continue
            return ByteArray(len) { idx -> ((raw[idx] as Number).toInt() and 0xFF).toByte() }
        }
        return null
    }

    actual fun surfacePeerToDataUrl(peer: Any?, mimeType: String): String? {
        if (!isBrowserEnvironment || peer == null) return null
        return try {
            val rawPeer: dynamic = if (peer is WebDomElement) peer.browserPeer else peer
            var result: String? = null
            if (rawPeer != null) {
                if (jsTypeOf(rawPeer.toDataURL) == "function") {
                    val url = rawPeer.toDataURL(mimeType) as? String
                    if (!url.isNullOrBlank() && url.startsWith("data:")) {
                        result = url
                    }
                }
                if (result == null) {
                    val natW = (rawPeer.naturalWidth as? Number)?.toInt() ?: 0
                    val natH = (rawPeer.naturalHeight as? Number)?.toInt() ?: 0
                    if (natW > 0 && natH > 0) {
                        val doc: dynamic = js("document")
                        val canvas: dynamic = doc.createElement("canvas")
                        canvas.width = natW
                        canvas.height = natH
                        val ctx: dynamic = canvas.getContext("2d")
                        if (ctx != null) {
                            ctx.drawImage(rawPeer, 0, 0, natW, natH)
                            val url = canvas.toDataURL(mimeType) as? String
                            if (!url.isNullOrBlank() && url.startsWith("data:")) {
                                result = url
                            }
                        }
                    }
                }
            }
            result
        } catch (_: Throwable) {
            null
        }
    }

    private fun findJsPreloadedEntryByBytes(encodedBytes: ByteArray): dynamic {
        if (encodedBytes.isEmpty()) return null
        val store: dynamic = getJsPreloadedStore() ?: return null
        val keys: Array<String> = try {
            val obj: dynamic = js("Object")
            obj.keys(store) as Array<String>
        } catch (_: Throwable) {
            return null
        }
        val targetLen = encodedBytes.size
        val headCount = minOf(16, targetLen)
        val tailStart = (targetLen - 16).coerceAtLeast(0)
        for (key in keys) {
            val rec: dynamic = store[key] ?: continue
            val rawBytes: dynamic = rec.bytes ?: continue
            val len = (rawBytes.length as? Number)?.toInt()
                ?: (rawBytes.byteLength as? Number)?.toInt()
                ?: -1
            if (len != targetLen) continue
            var matches = true
            for (i in 0 until headCount) {
                val b = ((rawBytes[i] as Number).toInt() and 0xFF).toByte()
                if (b != encodedBytes[i]) {
                    matches = false
                    break
                }
            }
            if (!matches) continue
            for (i in tailStart until targetLen) {
                val b = ((rawBytes[i] as Number).toInt() and 0xFF).toByte()
                if (b != encodedBytes[i]) {
                    matches = false
                    break
                }
            }
            if (matches) return rec
        }
        return null
    }

    actual fun decodePreloadedBrowserImage(
        uriOrKey: String?,
        encodedBytes: ByteArray?,
        targetWidth: Int?,
        targetHeight: Int?,
        preserveAspectRatio: Boolean
    ): ImageBuffer? {
        if (!isBrowserEnvironment) return null
        return try {
            var record: dynamic = if (!uriOrKey.isNullOrBlank()) {
                findJsPreloadedEntry(uriOrKey)
            } else {
                null
            }
            if (record == null && encodedBytes != null && encodedBytes.isNotEmpty()) {
                record = findJsPreloadedEntryByBytes(encodedBytes)
            }
            if (record == null) return null

            var img: dynamic = record.imageElement
            val fallbackImgSrc = (record.dataUrl as? String)?.takeIf { it.startsWith("data:image/") }
                ?: (record.url as? String)?.takeIf {
                    (record.kind as? String) == "image" || (record.mimeType as? String)?.startsWith("image/", ignoreCase = true) == true
                }
            if ((img == null || (img.complete as? Boolean) != true) &&
                fallbackImgSrc != null &&
                (js("typeof Image === 'function'") as Boolean)
            ) {
                val createdImg: dynamic = js("new Image()")
                createdImg.decoding = "async"
                createdImg.src = fallbackImgSrc
                record.imageElement = createdImg
                img = createdImg
            }
            if (img == null || (img.complete as? Boolean) != true) return null
            val natW = (img.naturalWidth as? Number)?.toInt() ?: 0
            val natH = (img.naturalHeight as? Number)?.toInt() ?: 0
            if (natW <= 0 || natH <= 0) return null

            val (outW, outH) = resolvePreloadedImageCanvasDimensions(
                naturalWidth = natW,
                naturalHeight = natH,
                targetWidth = targetWidth,
                targetHeight = targetHeight,
                preserveAspectRatio = preserveAspectRatio
            )
            val doc: dynamic = js("document")
            val canvas: dynamic = doc.createElement("canvas")
            canvas.width = outW
            canvas.height = outH
            val ctx: dynamic = canvas.getContext("2d") ?: return null
            ctx.drawImage(img, 0, 0, outW, outH)

            createLazyBrowserCanvasImageBuffer(
                width = outW,
                height = outH,
                canvasPeer = canvas as Any,
                toDataUrlFn = { mimeType ->
                    try {
                        (canvas.toDataURL(mimeType) as? String)?.takeIf { it.startsWith("data:") }
                    } catch (_: Throwable) {
                        null
                    }
                },
                readRgbaPixelsFn = {
                    val imgData: dynamic = ctx.getImageData(0, 0, outW, outH)
                    val data: dynamic = imgData.data
                    val total = outW * outH * 4
                    ByteArray(total) { idx -> ((data[idx] as Number).toInt() and 0xFF).toByte() }
                }
            )
        } catch (_: Throwable) {
            null
        }
    }

    actual fun requestElementFullscreen(element: WebDomElement?): Boolean {
        activeFullscreenElement = element
        if (!isBrowserEnvironment) return true
        return try {
            val doc: dynamic = js("document")
            val target: dynamic = element?.browserPeer ?: doc.documentElement
            if (target != null && js("typeof target.requestFullscreen === 'function'") as Boolean) {
                val promise: dynamic = target.requestFullscreen()
                if (promise != null && js("typeof promise.catch === 'function'") as Boolean) {
                    promise.catch { _: dynamic -> Unit }
                }
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    actual fun exitFullscreen(): Boolean {
        activeFullscreenElement = null
        if (!isBrowserEnvironment) return true
        return try {
            val doc: dynamic = js("document")
            if (doc.fullscreenElement != null && js("typeof doc.exitFullscreen === 'function'") as Boolean) {
                val promise: dynamic = doc.exitFullscreen()
                if (promise != null && js("typeof promise.catch === 'function'") as Boolean) {
                    promise.catch { _: dynamic -> Unit }
                }
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun registerFullscreenChange(onFullscreenChanged: (Boolean) -> Unit) {
        headlessFullscreenListeners.add(onFullscreenChanged)
        if (!isBrowserEnvironment) return
        try {
            val doc: dynamic = js("document")
            if (doc != null && js("typeof doc.addEventListener === 'function'") as Boolean) {
                val notify = {
                    val fsEl: dynamic = doc.fullscreenElement ?: doc.webkitFullscreenElement
                    val isFs = fsEl != null
                    if (!isFs) {
                        activeFullscreenElement = null
                    }
                    onFullscreenChanged(isFs)
                }
                doc.addEventListener("fullscreenchange", { notify() })
                doc.addEventListener("webkitfullscreenchange", { notify() })
            }
        } catch (_: Throwable) {
            // Ignore fullscreen event listener errors
        }
    }

    actual fun bindInvisibleHtmlImageLoader(
        imgElement: WebDomElement,
        src: String,
        onLoaded: (naturalWidth: Int, naturalHeight: Int) -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        if (!isBrowserEnvironment) return false
        val peer: dynamic = imgElement.browserPeer ?: return false
        return try {
            peer.style.display = "none"
            peer.style.position = "fixed"
            peer.style.width = "0px"
            peer.style.height = "0px"
            peer.style.pointerEvents = "none"
            peer.setAttribute("aria-hidden", "true")
            var settled = false
            val finishLoad = {
                if (!settled) {
                    settled = true
                    val natW = ((peer.naturalWidth as? Number)?.toInt() ?: 0).let { if (it > 0) it else 64 }
                    val natH = ((peer.naturalHeight as? Number)?.toInt() ?: 0).let { if (it > 0) it else 64 }
                    imgElement.setAttribute("data-complete", "true")
                    imgElement.setAttribute("data-natural-width", natW.toString())
                    imgElement.setAttribute("data-natural-height", natH.toString())
                    onLoaded(natW, natH)
                }
            }
            val finishError = {
                if (!settled) {
                    settled = true
                    imgElement.setAttribute("data-error", "true")
                    onError("Failed to load HTMLImageElement: $src")
                }
            }
            peer.addEventListener("load", { _: dynamic -> finishLoad() })
            peer.addEventListener("error", { _: dynamic -> finishError() })
            imgElement.setAttribute("src", src)
            val isComplete = (peer.complete as? Boolean) == true
            val hasDimensions = ((peer.naturalWidth as? Number)?.toInt() ?: 0) > 0
            if ((isComplete && hasDimensions) || src.startsWith("data:", ignoreCase = true)) {
                finishLoad()
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun unwrapBrowserElement(element: WebDomElement): Any? = element.browserPeer

    actual fun <T> withBrowserPeer(element: WebDomElement, block: (Any?) -> T): T =
        block(element.browserPeer)

    actual fun dispatchBrowserElementEvent(element: WebDomElement, eventType: String, payload: Any?) {
        element.dispatchFromBrowser(eventType, payload)
    }

    actual fun installModalFocusTrap(modalElement: WebDomElement) {
        registerHeadlessModalFocusTrap(modalElement)
        if (!isBrowserEnvironment) return
        val peer: dynamic = modalElement.browserPeer ?: return
        js(
            """
            (function(modalEl) {
                var win = window;
                var doc = document;
                if (!win.__genericUiModalStack) {
                    win.__genericUiModalStack = [];
                }
                var stack = win.__genericUiModalStack;
                if (stack.length === 0) {
                    win.__genericUiPreModalFocus = doc.activeElement;
                }
                var existingIdx = stack.indexOf(modalEl);
                if (existingIdx !== -1) {
                    stack.splice(existingIdx, 1);
                }
                stack.push(modalEl);
                var mainWindows = doc.querySelectorAll('genericui\\:window:not([data-tool-modal="true"])');
                for (var i = 0; i < mainWindows.length; i++) {
                    mainWindows[i].setAttribute('aria-hidden', 'true');
                    try { mainWindows[i].inert = true; } catch (_e) {}
                }
                var queryFocusables = function(root) {
                    if (!root || typeof root.querySelectorAll !== 'function') return [];
                    var nodes = root.querySelectorAll('button:not([disabled]):not([tabindex="-1"]), [href]:not([disabled]):not([tabindex="-1"]), input:not([disabled]):not([type="hidden"]):not([tabindex="-1"]), select:not([disabled]):not([tabindex="-1"]), textarea:not([disabled]):not([tabindex="-1"]), [tabindex]:not([tabindex="-1"]):not([disabled])');
                    var list = [];
                    for (var j = 0; j < nodes.length; j++) {
                        var el = nodes[j];
                        if (typeof el.closest === 'function' && el.closest('[inert]') !== null) continue;
                        var tabAttr = typeof el.getAttribute === 'function' ? el.getAttribute('tabindex') : null;
                        if (tabAttr !== null && tabAttr !== undefined && tabAttr !== '') {
                            var parsedTab = parseInt(tabAttr, 10);
                            if (!isNaN(parsedTab) && parsedTab < 0) continue;
                        }
                        if (el.offsetParent !== null || (typeof el.getClientRects === 'function' && el.getClientRects().length > 0)) {
                            list.push(el);
                        }
                    }
                    return list;
                };
                if (!win.__genericUiModalTrapInstalled) {
                    win.__genericUiModalTrapInstalled = true;
                    doc.addEventListener('keydown', function(ev) {
                        var st = win.__genericUiModalStack;
                        if (!st || st.length === 0) return;
                        if (ev.key !== 'Tab') return;
                        var topModal = st[st.length - 1];
                        if (!topModal) return;
                        var focusables = queryFocusables(topModal);
                        if (focusables.length === 0) {
                            ev.preventDefault();
                            if (typeof topModal.focus === 'function') topModal.focus();
                            return;
                        }
                        var first = focusables[0];
                        var last = focusables[focusables.length - 1];
                        var active = doc.activeElement;
                        if (!topModal.contains(active)) {
                            ev.preventDefault();
                            (ev.shiftKey ? last : first).focus();
                        } else if (!ev.shiftKey && active === last) {
                            ev.preventDefault();
                            first.focus();
                        } else if (ev.shiftKey && (active === first || active === topModal)) {
                            ev.preventDefault();
                            last.focus();
                        }
                    }, true);
                    doc.addEventListener('focusin', function(ev) {
                        var st = win.__genericUiModalStack;
                        if (!st || st.length === 0) return;
                        var topModal = st[st.length - 1];
                        if (!topModal || !ev.target) return;
                        if (!topModal.contains(ev.target)) {
                            var focusables = queryFocusables(topModal);
                            if (focusables.length > 0) {
                                focusables[0].focus();
                            } else if (typeof topModal.focus === 'function') {
                                topModal.focus();
                            }
                        }
                    }, true);
                }
                setTimeout(function() {
                    var focusables = queryFocusables(modalEl);
                    if (focusables.length > 0 && typeof focusables[0].focus === 'function') {
                        focusables[0].focus();
                    } else if (typeof modalEl.focus === 'function') {
                        modalEl.focus();
                    }
                }, 0);
            })(peer)
            """
        )
    }

    actual fun releaseModalFocusTrap(modalElement: WebDomElement) {
        unregisterHeadlessModalFocusTrap(modalElement)
        if (!isBrowserEnvironment) return
        val peer: dynamic = modalElement.browserPeer ?: return
        js(
            """
            (function(modalEl) {
                var win = window;
                var doc = document;
                var stack = win.__genericUiModalStack;
                if (!stack) return;
                var idx = stack.indexOf(modalEl);
                if (idx !== -1) {
                    stack.splice(idx, 1);
                }
                if (stack.length === 0) {
                    var mainWindows = doc.querySelectorAll('genericui\\:window:not([data-tool-modal="true"])');
                    for (var i = 0; i < mainWindows.length; i++) {
                        mainWindows[i].removeAttribute('aria-hidden');
                        try { mainWindows[i].inert = false; } catch (_e) {}
                    }
                    var prev = win.__genericUiPreModalFocus;
                    win.__genericUiPreModalFocus = null;
                    if (prev && typeof prev.focus === 'function') {
                        try { prev.focus(); } catch (_e) {}
                    }
                }
            })(peer)
            """
        )
    }

    actual fun attachOverscrollStretch(scrollElement: WebDomElement, contentViewport: WebDomElement) {
        attachHeadlessOverscrollStretch(scrollElement, contentViewport)
        if (!isBrowserEnvironment) return
        val scrollPeer: dynamic = scrollElement.browserPeer ?: return
        val viewportPeer: dynamic = contentViewport.browserPeer ?: return
        js(
            """
            (function(scrollEl, viewportEl) {
                if (!scrollEl || !viewportEl || scrollEl.__genericUiOverscrollAttached) return;
                scrollEl.__genericUiOverscrollAttached = true;
                scrollEl.style.overscrollBehavior = 'auto';
                var startX = 0, startY = 0, activeTouch = false, wheelResetTimer = null;
                var isHoriz = function() {
                    return scrollEl.style.overflowX === 'auto' && scrollEl.style.overflowY !== 'auto';
                };
                var calcScale = function(delta) {
                    var abs = Math.abs(delta);
                    if (abs <= 0.5) return 1.0;
                    var norm = Math.min(4.0, abs / 220.0);
                    var stretch = Math.min(0.14, (norm / (1.0 + norm)) * 0.14);
                    return 1.0 + stretch;
                };
                var applyStretch = function(delta) {
                    var h = isHoriz();
                    var s = calcScale(delta);
                    if (s <= 1.0005) {
                        viewportEl.style.transition = 'transform 260ms cubic-bezier(0.22, 1, 0.36, 1)';
                        viewportEl.style.transform = h ? 'scaleX(1)' : 'scaleY(1)';
                        scrollEl.setAttribute('data-overscroll-stretch', '1.0');
                        scrollEl.removeAttribute('data-overscroll-edge');
                        return;
                    }
                    var origin = h ? (delta > 0 ? '0% 50%' : '100% 50%') : (delta > 0 ? '50% 0%' : '50% 100%');
                    viewportEl.style.transformOrigin = origin;
                    viewportEl.style.transition = 'none';
                    viewportEl.style.transform = h ? ('scaleX(' + s.toFixed(4) + ')') : ('scaleY(' + s.toFixed(4) + ')');
                    scrollEl.setAttribute('data-overscroll-stretch', s.toFixed(4));
                    scrollEl.setAttribute('data-overscroll-edge', h ? (delta > 0 ? 'start' : 'end') : (delta > 0 ? 'top' : 'bottom'));
                };
                var release = function() {
                    activeTouch = false;
                    var h = isHoriz();
                    viewportEl.style.transition = 'transform 260ms cubic-bezier(0.22, 1, 0.36, 1)';
                    viewportEl.style.transform = h ? 'scaleX(1)' : 'scaleY(1)';
                    scrollEl.setAttribute('data-overscroll-stretch', '1.0');
                    scrollEl.removeAttribute('data-overscroll-edge');
                };
                scrollEl.addEventListener('touchstart', function(ev) {
                    if (!ev.touches || ev.touches.length !== 1) return;
                    activeTouch = true;
                    startX = ev.touches[0].clientX;
                    startY = ev.touches[0].clientY;
                }, { passive: true });
                scrollEl.addEventListener('touchmove', function(ev) {
                    if (!activeTouch || !ev.touches || ev.touches.length !== 1) return;
                    var h = isHoriz();
                    var curX = ev.touches[0].clientX;
                    var curY = ev.touches[0].clientY;
                    var delta = h ? (curX - startX) : (curY - startY);
                    var pos = h ? scrollEl.scrollLeft : scrollEl.scrollTop;
                    var client = h ? scrollEl.clientWidth : scrollEl.clientHeight;
                    var total = h ? scrollEl.scrollWidth : scrollEl.scrollHeight;
                    var atStart = pos <= 1;
                    var atEnd = (pos + client) >= Math.max(0, total - 2);
                    if ((atStart && delta > 0) || (atEnd && delta < 0)) {
                        if (ev.cancelable) ev.preventDefault();
                        applyStretch(delta);
                    } else {
                        startX = curX;
                        startY = curY;
                        if (scrollEl.getAttribute('data-overscroll-stretch') !== '1.0') {
                            applyStretch(0);
                        }
                    }
                }, { passive: false });
                scrollEl.addEventListener('touchend', release, { passive: true });
                scrollEl.addEventListener('touchcancel', release, { passive: true });
            })(scrollPeer, viewportPeer)
            """
        )
    }

    actual fun attachLazyViewportObserver(
        scrollElement: WebDomElement,
        viewportElement: WebDomElement,
        isHorizontal: () -> Boolean,
        onViewportChanged: (
            scrollOffsetPx: Double,
            viewportExtentPx: Int,
            measuredViewportSpanPx: Int,
            renderedChildCount: Int
        ) -> Unit
    ) {
        scrollElement.setAttribute("data-lazy-viewport-observer", "true")
        if (!isBrowserEnvironment) return
        val scrollPeer: dynamic = scrollElement.browserPeer ?: return
        val viewportPeer: dynamic = viewportElement.browserPeer ?: return
        val dispatchMetrics: (Double, Int, Int, Int, Int, Int) -> Unit = { scrollOffsetPx, viewportExtentPx, measuredSpanPx, childCount, scrollW, scrollH ->
            if (isHorizontal()) {
                scrollElement.updateScrollFromBrowser(
                    newScrollTop = scrollElement.scrollTop,
                    newScrollLeft = scrollOffsetPx,
                    clientW = viewportExtentPx,
                    clientH = scrollElement.clientHeight,
                    scrollW = scrollW,
                    scrollH = scrollH
                )
            } else {
                scrollElement.updateScrollFromBrowser(
                    newScrollTop = scrollOffsetPx,
                    newScrollLeft = scrollElement.scrollLeft,
                    clientW = scrollElement.clientWidth,
                    clientH = viewportExtentPx,
                    scrollW = scrollW,
                    scrollH = scrollH
                )
            }
            onViewportChanged(scrollOffsetPx, viewportExtentPx, measuredSpanPx, childCount)
        }
        js(
            """
            (function(scrollEl, viewportEl, isHorizFn, emitCb) {
                if (!scrollEl || !viewportEl) return;
                scrollEl.__genericUiLazyEmitCb = emitCb;
                scrollEl.__genericUiLazyIsHorizFn = isHorizFn;
                if (scrollEl.__genericUiLazyViewportAttached) return;
                scrollEl.__genericUiLazyViewportAttached = true;
                var win = typeof window !== 'undefined' ? window : null;
                var doc = typeof document !== 'undefined' ? document : null;
                var lastScrollOffset = -1;
                var lastViewportExtent = -1;
                var calibratedSpan = false;
                var findClippingAncestor = function(el, horiz) {
                    var cur = el ? el.parentElement : null;
                    while (cur && cur !== doc.body && cur !== doc.documentElement) {
                        var scrolled = horiz ? (cur.scrollLeft || 0) > 0 : (cur.scrollTop || 0) > 0;
                        if (scrolled) return cur;
                        if (win && typeof win.getComputedStyle === 'function') {
                            var cs = win.getComputedStyle(cur);
                            var ov = cs ? (horiz ? cs.overflowX : cs.overflowY) : '';
                            if (ov === 'auto' || ov === 'scroll' || ov === 'overlay' || ov === 'hidden') {
                                var cSpan = horiz ? (cur.clientWidth || 0) : (cur.clientHeight || 0);
                                if (cSpan > 0) return cur;
                            }
                        }
                        cur = cur.parentElement;
                    }
                    return null;
                };
                var sampleAndEmit = function(fromScrollEvent) {
                    var cb = scrollEl.__genericUiLazyEmitCb;
                    var hFn = scrollEl.__genericUiLazyIsHorizFn;
                    if (typeof cb !== 'function') return;
                    var isHoriz = typeof hFn === 'function' ? !!hFn() : false;
                    var winW = (win && win.innerWidth) ? win.innerWidth : 1280;
                    var winH = (win && win.innerHeight) ? win.innerHeight : 720;
                    var ownScroll = isHoriz ? (scrollEl.scrollLeft || 0) : (scrollEl.scrollTop || 0);
                    var ownClient = isHoriz ? (scrollEl.clientWidth || 0) : (scrollEl.clientHeight || 0);
                    var ownTotal = isHoriz ? (scrollEl.scrollWidth || 0) : (scrollEl.scrollHeight || 0);
                    var winSpan = isHoriz ? winW : winH;
                    var scrollOffsetPx = 0;
                    var viewportExtentPx = 600;
                    var selfScrolling = ownScroll > 0 || (ownClient > 0 && ownTotal > ownClient + 2 && ownClient <= winSpan);
                    if (selfScrolling) {
                        scrollOffsetPx = Math.max(0, ownScroll);
                        viewportExtentPx = Math.max(1, Math.round(ownClient || 600));
                    } else {
                        var clipPeer = findClippingAncestor(scrollEl, isHoriz);
                        var peerRect = typeof scrollEl.getBoundingClientRect === 'function' ? scrollEl.getBoundingClientRect() : null;
                        var clipRect = (clipPeer && typeof clipPeer.getBoundingClientRect === 'function')
                            ? clipPeer.getBoundingClientRect()
                            : { top: 0, left: 0, bottom: winH, right: winW, height: winH, width: winW };
                        if (peerRect) {
                            if (isHoriz) {
                                scrollOffsetPx = Math.max(0, (clipRect.left - peerRect.left) + (scrollEl.scrollLeft || 0));
                                var cw = Math.round(clipRect.width || winW || 600);
                                viewportExtentPx = Math.max(1, (ownClient > 0 && ownClient < cw) ? ownClient : cw);
                            } else {
                                scrollOffsetPx = Math.max(0, (clipRect.top - peerRect.top) + (scrollEl.scrollTop || 0));
                                var ch = Math.round(clipRect.height || winH || 600);
                                viewportExtentPx = Math.max(1, (ownClient > 0 && ownClient < ch) ? ownClient : ch);
                            }
                        } else {
                            scrollOffsetPx = Math.max(0, ownScroll);
                            viewportExtentPx = Math.max(1, Math.round(ownClient || winSpan || 600));
                        }
                    }
                    var measuredViewportSpanPx = Math.max(0, Math.round(
                        isHoriz
                            ? (viewportEl.clientWidth || viewportEl.offsetWidth || 0)
                            : (viewportEl.clientHeight || viewportEl.offsetHeight || 0)
                    ));
                    var renderedChildCount = (viewportEl.children && typeof viewportEl.children.length === 'number')
                        ? (viewportEl.children.length | 0)
                        : 0;
                    var scrollChanged = Math.abs(scrollOffsetPx - lastScrollOffset) >= 0.5;
                    var extentChanged = Math.abs(viewportExtentPx - lastViewportExtent) >= 1;
                    var needsInitialCalibration = !calibratedSpan && renderedChildCount > 0 && measuredViewportSpanPx > 0;
                    if (!fromScrollEvent && !scrollChanged && !extentChanged && !needsInitialCalibration) {
                        return;
                    }
                    if (renderedChildCount > 0 && measuredViewportSpanPx > 0) {
                        calibratedSpan = true;
                    }
                    lastScrollOffset = scrollOffsetPx;
                    lastViewportExtent = viewportExtentPx;
                    cb(
                        scrollOffsetPx,
                        viewportExtentPx | 0,
                        measuredViewportSpanPx | 0,
                        renderedChildCount | 0,
                        (scrollEl.scrollWidth || 0) | 0,
                        (scrollEl.scrollHeight || 0) | 0
                    );
                };
                var onScrollHandler = function(ev) {
                    var target = ev ? ev.target : null;
                    if (
                        !target ||
                        target === scrollEl ||
                        target === doc ||
                        target === (doc && doc.documentElement) ||
                        target === (doc && doc.body) ||
                        target === win ||
                        (typeof target.contains === 'function' && target.contains(scrollEl))
                    ) {
                        sampleAndEmit(true);
                    }
                };
                scrollEl.addEventListener('scroll', onScrollHandler, { passive: true });
                scrollEl.addEventListener('wheel', function(ev) {
                    if (!ev) return;
                    var hFn = scrollEl.__genericUiLazyIsHorizFn;
                    var isHoriz = typeof hFn === 'function' ? !!hFn() : false;
                    var rawDelta = isHoriz ? (ev.deltaX || ev.deltaY || 0) : (ev.deltaY || 0);
                    if (!rawDelta) return;
                    var deltaPx = rawDelta;
                    if (ev.deltaMode === 1) deltaPx = rawDelta * 40;
                    else if (ev.deltaMode === 2) deltaPx = rawDelta * ((isHoriz ? scrollEl.clientWidth : scrollEl.clientHeight) || 400);
                    var ownClient = isHoriz ? (scrollEl.clientWidth || 0) : (scrollEl.clientHeight || 0);
                    var ownTotal = isHoriz ? (scrollEl.scrollWidth || 0) : (scrollEl.scrollHeight || 0);
                    if (ownClient > 0 && ownTotal > ownClient + 2) {
                        var prevOwn = isHoriz ? (scrollEl.scrollLeft || 0) : (scrollEl.scrollTop || 0);
                        if (win && typeof win.requestAnimationFrame === 'function') {
                            win.requestAnimationFrame(function() {
                                var afterOwn = isHoriz ? (scrollEl.scrollLeft || 0) : (scrollEl.scrollTop || 0);
                                if (Math.abs(afterOwn - prevOwn) < 0.5) {
                                    if (isHoriz) scrollEl.scrollLeft = Math.max(0, Math.min(ownTotal - ownClient, prevOwn + deltaPx));
                                    else scrollEl.scrollTop = Math.max(0, Math.min(ownTotal - ownClient, prevOwn + deltaPx));
                                }
                                sampleAndEmit(true);
                            });
                        } else {
                            sampleAndEmit(true);
                        }
                    } else {
                        var clipPeer = findClippingAncestor(scrollEl, isHoriz);
                        if (clipPeer) {
                            var peerClient = isHoriz ? (clipPeer.clientWidth || 0) : (clipPeer.clientHeight || 0);
                            var peerTotal = isHoriz ? (clipPeer.scrollWidth || 0) : (clipPeer.scrollHeight || 0);
                            if (peerClient > 0 && peerTotal > peerClient + 2) {
                                var prevPeer = isHoriz ? (clipPeer.scrollLeft || 0) : (clipPeer.scrollTop || 0);
                                if (win && typeof win.requestAnimationFrame === 'function') {
                                    win.requestAnimationFrame(function() {
                                        var afterPeer = isHoriz ? (clipPeer.scrollLeft || 0) : (clipPeer.scrollTop || 0);
                                        if (Math.abs(afterPeer - prevPeer) < 0.5) {
                                            if (isHoriz) clipPeer.scrollLeft = Math.max(0, Math.min(peerTotal - peerClient, prevPeer + deltaPx));
                                            else clipPeer.scrollTop = Math.max(0, Math.min(peerTotal - peerClient, prevPeer + deltaPx));
                                        }
                                        sampleAndEmit(true);
                                    });
                                } else {
                                    sampleAndEmit(true);
                                }
                            }
                        }
                    }
                }, { passive: true });
                if (win) {
                    win.addEventListener('scroll', onScrollHandler, { capture: true, passive: true });
                    win.addEventListener('resize', function() { sampleAndEmit(false); }, { passive: true });
                }
                if (typeof ResizeObserver !== 'undefined') {
                    try {
                        var ro = new ResizeObserver(function() { sampleAndEmit(false); });
                        ro.observe(scrollEl);
                    } catch (_e) {}
                }
            })(scrollPeer, viewportPeer, isHorizontal, dispatchMetrics)
            """
        )
    }

    private var globalWindowPointerDragBridgeInstalled: Boolean = false

    private fun ensureGlobalWindowPointerDragBridge() {
        if (globalWindowPointerDragBridgeInstalled || !isBrowserEnvironment) return
        globalWindowPointerDragBridgeInstalled = true
        val win: dynamic = js("window")
        val handleMove: (dynamic) -> Unit = { ev ->
            if (com.nexustools.genericui.event.PointerDragManager.isDragging) {
                val pe = toPointerEvent(ev, defaultButton = 0)
                com.nexustools.genericui.event.PointerDragManager.notifyGlobalPointerMove(pe)
            }
        }
        val handleUp: (dynamic) -> Unit = { ev ->
            if (com.nexustools.genericui.event.PointerDragManager.isDragging) {
                val pe = toPointerEvent(ev, defaultButton = 0)
                com.nexustools.genericui.event.PointerDragManager.notifyGlobalPointerUp(pe)
            }
        }
        win.addEventListener("pointermove", handleMove, true)
        win.addEventListener("mousemove", handleMove, true)
        win.addEventListener("pointerup", handleUp, true)
        win.addEventListener("mouseup", handleUp, true)
        win.addEventListener("pointercancel", handleUp, true)
    }

    actual fun registerWindowKeyEvents(
        onKeyDown: (com.nexustools.genericui.event.KeyEvent) -> Unit,
        onKeyUp: (com.nexustools.genericui.event.KeyEvent) -> Unit,
        onShortcutKeyDown: ((com.nexustools.genericui.event.KeyEvent) -> Boolean)?
    ) {
        if (!isBrowserEnvironment) return
        val dispatchShortcut: (dynamic) -> Boolean = { ev ->
            val ke = toKeyEvent(ev)
            val consumed = onShortcutKeyDown?.invoke(ke) ?: false
            consumed || shouldPreventDefaultBrowserKeyEvent(ke)
        }
        val dispatchDown: (dynamic) -> Boolean = { ev ->
            val ke = toKeyEvent(ev)
            onKeyDown(ke)
            shouldPreventDefaultBrowserKeyEvent(ke)
        }
        val dispatchUp: (dynamic) -> Unit = { ev ->
            onKeyUp(toKeyEvent(ev))
        }
        js(
            """
            (function(shortcutCb, downCb, upCb) {
                var win = typeof window !== 'undefined' ? window : null;
                if (!win) return;
                win.__genericUiShortcutKeyDownCb = shortcutCb;
                win.__genericUiWindowKeyDownCb = downCb;
                win.__genericUiWindowKeyUpCb = upCb;
                if (win.__genericUiWindowKeysInstalled) return;
                win.__genericUiWindowKeysInstalled = true;
                var isEditableTarget = function(el) {
                    if (!el || !el.tagName) return false;
                    if (el.isContentEditable) return true;
                    var tag = String(el.tagName).toLowerCase();
                    if (tag === 'textarea') return !el.readOnly && !el.disabled;
                    if (tag === 'select') return !el.disabled;
                    if (tag === 'input') {
                        if (el.readOnly || el.disabled) return false;
                        var t = String(el.getAttribute('type') || el.type || 'text').toLowerCase();
                        return t !== 'range' && t !== 'button' && t !== 'checkbox' && t !== 'radio' &&
                            t !== 'submit' && t !== 'reset' && t !== 'file' && t !== 'color' && t !== 'image';
                    }
                    return false;
                };
                var isModalActive = function() {
                    if (win.__genericUiModalStack && win.__genericUiModalStack.length > 0) return true;
                    if (typeof document !== 'undefined') {
                        var openModal = document.querySelector('genericui\\:window[data-tool-modal="true"]:not(.d-none)');
                        if (openModal && openModal.style && openModal.style.display !== 'none') return true;
                    }
                    return false;
                };
                win.addEventListener('keydown', function(ev) {
                    if (isModalActive()) return;
                    if (typeof win.__genericUiShortcutKeyDownCb === 'function') {
                        if (win.__genericUiShortcutKeyDownCb(ev)) {
                            ev.__genericUiShortcutConsumed = true;
                            if (typeof ev.preventDefault === 'function') ev.preventDefault();
                            if (typeof ev.stopPropagation === 'function') ev.stopPropagation();
                        }
                    }
                }, true);
                win.addEventListener('keydown', function(ev) {
                    if (ev.__genericUiShortcutConsumed || ev.__genericUiHandledByWindowPeer) return;
                    var doc = typeof document !== 'undefined' ? document : null;
                    if (isModalActive() || isEditableTarget(ev.target) || (doc && isEditableTarget(doc.activeElement))) return;
                    if (typeof win.__genericUiWindowKeyDownCb === 'function') {
                        if (win.__genericUiWindowKeyDownCb(ev) && typeof ev.preventDefault === 'function') {
                            ev.preventDefault();
                        }
                    }
                }, false);
                win.addEventListener('keyup', function(ev) {
                    if (ev.__genericUiHandledByWindowPeer) return;
                    var doc = typeof document !== 'undefined' ? document : null;
                    if (isModalActive() || isEditableTarget(ev.target) || (doc && isEditableTarget(doc.activeElement))) return;
                    if (typeof win.__genericUiWindowKeyUpCb === 'function') {
                        win.__genericUiWindowKeyUpCb(ev);
                    }
                }, false);
            })(dispatchShortcut, dispatchDown, dispatchUp)
            """
        )
    }

    actual fun setSplashScreenStatus(statusText: String, type: BootstrapType) {
        val trimmed = statusText.trim().ifEmpty { WebSplashConfig.STATUS_INITIALIZING }
        lastSplashScreenStatus = trimmed
        lastSplashScreenStatusType = type
        if (!isBrowserEnvironment) return
        try {
            val typeSuffix = type.cssSuffix
            js(
                """
                (function(text, t) {
                    var g = typeof window !== 'undefined' ? window : globalThis;
                    if (g && g.GenericUiSplash) {
                        if (typeof g.GenericUiSplash.setStatus === 'function') {
                            g.GenericUiSplash.setStatus(text, t);
                        } else if (typeof g.GenericUiSplash.setApplicationStatus === 'function') {
                            g.GenericUiSplash.setApplicationStatus(text, t);
                        }
                    }
                })(trimmed, typeSuffix)
                """
            )
        } catch (_: Throwable) {
            // Ignore splash notification errors
        }
    }

    actual fun setSplashScreenProgress(progressPercent: Int, type: BootstrapType) {
        val clamped = progressPercent.coerceIn(0, 100)
        lastSplashScreenProgress = clamped
        lastSplashScreenProgressType = type
        if (!isBrowserEnvironment) return
        try {
            val typeSuffix = type.cssSuffix
            js(
                """
                (function(pct, t) {
                    var g = typeof window !== 'undefined' ? window : globalThis;
                    if (g && g.GenericUiSplash && typeof g.GenericUiSplash.setProgress === 'function') {
                        g.GenericUiSplash.setProgress(pct, t);
                    }
                })(clamped, typeSuffix)
                """
            )
        } catch (_: Throwable) {
            // Ignore splash progress errors
        }
    }

    actual fun setSplashScreenError(message: String, stackTrace: String?, title: String) {
        val resolvedTitle = title.trim().ifEmpty { WebSplashConfig.STATUS_ERROR }
        lastSplashScreenStatus = WebSplashConfig.STATUS_ERROR
        lastSplashScreenStatusType = BootstrapType.DANGER
        lastSplashScreenProgress = 100
        lastSplashScreenProgressType = BootstrapType.DANGER
        lastSplashScreenErrorMessage = message
        lastSplashScreenErrorStack = stackTrace
        lastSplashScreenErrorTitle = resolvedTitle
        if (!isBrowserEnvironment) return
        try {
            val resolvedStack = stackTrace ?: ""
            js(
                """
                (function(msg, stack, errTitle) {
                    var g = typeof window !== 'undefined' ? window : globalThis;
                    if (g && g.GenericUiSplash) {
                        if (typeof g.GenericUiSplash.setError === 'function') {
                            g.GenericUiSplash.setError(msg, stack, errTitle);
                        } else if (typeof g.GenericUiSplash.showError === 'function') {
                            var e = new Error(msg);
                            e.name = errTitle;
                            if (stack) e.stack = stack;
                            g.GenericUiSplash.showError(e, errTitle);
                        }
                    }
                })(message, resolvedStack, resolvedTitle)
                """
            )
        } catch (_: Throwable) {
            // Ignore splash error overlay failures
        }
    }

    actual fun finishSplashScreen(fadeDurationMs: Int) {
        lastSplashScreenStatus = WebSplashConfig.STATUS_READY
        lastSplashScreenStatusType = BootstrapType.SUCCESS
        lastSplashScreenProgress = 100
        isSplashScreenFinished = true
        if (!isBrowserEnvironment) return
        try {
            val dur = fadeDurationMs.coerceAtLeast(0)
            js(
                """
                (function(d) {
                    var g = typeof window !== 'undefined' ? window : globalThis;
                    if (g && g.GenericUiSplash && typeof g.GenericUiSplash.finish === 'function') {
                        g.GenericUiSplash.finish(d);
                    }
                })(dur)
                """
            )
        } catch (_: Throwable) {
            // Ignore splash finish errors
        }
    }

    actual fun triggerBrowserFileDownload(fileName: String, mimeType: String, bytes: ByteArray): Boolean {
        if (!isBrowserEnvironment) return true
        return try {
            val len = bytes.size
            val u8: dynamic = js("new Uint8Array(len)")
            for (i in 0 until len) {
                u8[i] = bytes[i].toInt() and 0xFF
            }
            val resolvedMime = mimeType.ifBlank { "application/octet-stream" }
            val resolvedName = fileName.ifBlank { "download.bin" }
            js(
                """
                (function(data, mime, name) {
                    var blob = new Blob([data], { type: mime });
                    var url = URL.createObjectURL(blob);
                    var a = document.createElement('a');
                    a.href = url;
                    a.download = name;
                    a.style.display = 'none';
                    if (document.body) {
                        document.body.appendChild(a);
                    }
                    a.click();
                    if (a.parentNode) {
                        a.parentNode.removeChild(a);
                    }
                    setTimeout(function() {
                        URL.revokeObjectURL(url);
                    }, 1000);
                })(u8, resolvedMime, resolvedName)
                """
            )
            true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun isDocumentHidden(): Boolean {
        if (!isBrowserEnvironment) return false
        return try {
            js("typeof document !== 'undefined' && document.hidden === true") as Boolean
        } catch (_: Throwable) {
            false
        }
    }

    actual fun observeDocumentVisibility(listener: (hidden: Boolean) -> Unit): () -> Unit {
        if (!isBrowserEnvironment) return {}
        val handler: () -> Unit = {
            listener(isDocumentHidden())
        }
        val jsHandler: dynamic = handler
        try {
            js("if (typeof document !== 'undefined' && document.addEventListener) { document.addEventListener('visibilitychange', jsHandler); }")
        } catch (_: Throwable) {
            // Ignore listener registration errors
        }
        return {
            try {
                js("if (typeof document !== 'undefined' && document.removeEventListener) { document.removeEventListener('visibilitychange', jsHandler); }")
            } catch (_: Throwable) {
                // Ignore listener cleanup errors
            }
        }
    }

    private var nextNotificationHandleId: Int = 1
    private val activeNotificationInstances = LinkedHashMap<Int, dynamic>()

    actual val hasNavigatorPermissionsApi: Boolean
        get() = isBrowserEnvironment && (js(
            "typeof navigator !== 'undefined' && !!navigator.permissions && typeof navigator.permissions.query === 'function'"
        ) as Boolean)

    actual fun queryNavigatorPermission(permissionName: String, onStateChanged: (String?) -> Unit) {
        if (!hasNavigatorPermissionsApi) {
            onStateChanged(null)
            return
        }
        val cb: (String?) -> Unit = onStateChanged
        try {
            js(
                """
                (function(name, callback) {
                    try {
                        navigator.permissions.query({ name: name }).then(function(status) {
                            var current = status && typeof status.state === 'string' ? status.state : null;
                            callback(current);
                            if (status) {
                                status.onchange = function() {
                                    callback(typeof status.state === 'string' ? status.state : null);
                                };
                            }
                        }).catch(function() {
                            callback(null);
                        });
                    } catch (_e) {
                        callback(null);
                    }
                })(permissionName, cb)
                """
            )
        } catch (_: Throwable) {
            onStateChanged(null)
        }
    }

    actual fun requestMediaDevicePermission(video: Boolean, audio: Boolean, onResult: (String?) -> Unit) {
        if (!isBrowserEnvironment) {
            onResult(null)
            return
        }
        val cb: (String?) -> Unit = onResult
        try {
            js(
                """
                (function(wantVideo, wantAudio, callback) {
                    try {
                        var md = typeof navigator !== 'undefined' ? navigator.mediaDevices : null;
                        if (!md || typeof md.getUserMedia !== 'function') {
                            callback(null);
                            return;
                        }
                        md.getUserMedia({ video: wantVideo, audio: wantAudio }).then(function(stream) {
                            if (stream && typeof stream.getTracks === 'function') {
                                var tracks = stream.getTracks();
                                for (var i = 0; i < tracks.length; i++) {
                                    if (tracks[i] && typeof tracks[i].stop === 'function') tracks[i].stop();
                                }
                            }
                            callback('granted');
                        }).catch(function(err) {
                            var name = err && err.name ? String(err.name) : '';
                            if (name === 'NotAllowedError' || name === 'PermissionDeniedError' || name === 'SecurityError') {
                                callback('denied');
                            } else {
                                callback(null);
                            }
                        });
                    } catch (_e) {
                        callback(null);
                    }
                })(video, audio, cb)
                """
            )
        } catch (_: Throwable) {
            onResult(null)
        }
    }

    actual fun requestGeolocationPermission(onResult: (String?) -> Unit) {
        if (!isBrowserEnvironment) {
            onResult(null)
            return
        }
        val cb: (String?) -> Unit = onResult
        try {
            js(
                """
                (function(callback) {
                    try {
                        var geo = typeof navigator !== 'undefined' ? navigator.geolocation : null;
                        if (!geo || typeof geo.getCurrentPosition !== 'function') {
                            callback(null);
                            return;
                        }
                        geo.getCurrentPosition(
                            function() { callback('granted'); },
                            function(err) {
                                if (err && err.code === 1) callback('denied');
                                else callback('prompt');
                            }
                        );
                    } catch (_e) {
                        callback(null);
                    }
                })(cb)
                """
            )
        } catch (_: Throwable) {
            onResult(null)
        }
    }

    actual fun isBrowserNotificationSupported(): Boolean {
        if (!isBrowserEnvironment) return false
        return try {
            js("typeof window !== 'undefined' && typeof window.Notification === 'function'") as Boolean
        } catch (_: Throwable) {
            false
        }
    }

    actual fun getBrowserNotificationPermission(): String {
        if (!isBrowserNotificationSupported()) return "unsupported"
        return try {
            (js("typeof window.Notification.permission === 'string' ? window.Notification.permission : 'default'") as? String)
                ?: "default"
        } catch (_: Throwable) {
            "unsupported"
        }
    }

    actual fun requestBrowserNotificationPermission(onResult: (String) -> Unit) {
        if (!isBrowserNotificationSupported()) {
            onResult("unsupported")
            return
        }
        val cb: (String) -> Unit = onResult
        try {
            js(
                """
                (function(callback) {
                    try {
                        var res = window.Notification.requestPermission(function(legacyPerm) {
                            callback(typeof legacyPerm === 'string' ? legacyPerm : 'default');
                        });
                        if (res && typeof res.then === 'function') {
                            res.then(function(perm) {
                                callback(typeof perm === 'string' ? perm : 'default');
                            }).catch(function() {
                                callback('denied');
                            });
                        }
                    } catch (_e) {
                        callback('denied');
                    }
                })(cb)
                """
            )
        } catch (_: Throwable) {
            onResult("denied")
        }
    }

    actual fun openBrowserNotification(
        title: String,
        body: String,
        iconUrl: String?,
        tag: String,
        requireInteraction: Boolean,
        onClicked: () -> Unit,
        onClosed: () -> Unit
    ): Int {
        if (!isBrowserNotificationSupported()) return -1
        val handleId = nextNotificationHandleId++
        val clickCb: () -> Unit = onClicked
        val closeCb: () -> Unit = {
            activeNotificationInstances.remove(handleId)
            onClosed()
        }
        val instance: dynamic = try {
            val resolvedIcon = iconUrl ?: ""
            js(
                """
                (function(t, b, icon, notifTag, reqInt, onClk, onCls) {
                    var opts = { body: b, tag: notifTag, requireInteraction: reqInt };
                    if (icon) opts.icon = icon;
                    var n = new window.Notification(t, opts);
                    n.onclick = function() {
                        try { if (typeof window.focus === 'function') window.focus(); } catch (_e) {}
                        onClk();
                    };
                    n.onclose = function() {
                        onCls();
                    };
                    return n;
                })(title, body, resolvedIcon, tag, requireInteraction, clickCb, closeCb)
                """
            )
        } catch (_: Throwable) {
            return -1
        }
        activeNotificationInstances[handleId] = instance
        return handleId
    }

    actual fun closeBrowserNotification(handleId: Int): Boolean {
        val instance = activeNotificationInstances.remove(handleId) ?: return false
        return try {
            js("(function(n) { if (n && typeof n.close === 'function') n.close(); })(instance)")
            true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun presentNativeDialog(dialogElement: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer: dynamic = dialogElement.browserPeer ?: return
        try {
            js(
                """
                (function(dlg) {
                    if (!dlg.parentNode && document.body) {
                        document.body.appendChild(dlg);
                    }
                    if (typeof dlg.showModal === 'function' && !dlg.open) {
                        try { dlg.showModal(); } catch (_e) {}
                    }
                })(peer)
                """
            )
        } catch (_: Throwable) {
            // Ignore dialog showModal errors
        }
    }

    actual fun dismissNativeDialog(dialogElement: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer: dynamic = dialogElement.browserPeer ?: return
        try {
            js(
                """
                (function(dlg) {
                    if (typeof dlg.close === 'function' && dlg.open) {
                        try { dlg.close(); } catch (_e) {}
                    }
                    if (dlg.parentNode) {
                        dlg.parentNode.removeChild(dlg);
                    }
                })(peer)
                """
            )
        } catch (_: Throwable) {
            // Ignore dialog close errors
        }
    }

    actual fun isAppBadgeSupported(): Boolean {
        if (headlessAppBadgeHandler != null) return true
        if (!isBrowserEnvironment) return false
        return try {
            js("typeof navigator !== 'undefined' && (typeof navigator.setAppBadge === 'function' || typeof navigator.clearAppBadge === 'function')") as Boolean
        } catch (_: Throwable) {
            false
        }
    }

    actual fun setAppBadge(badge: String?): Boolean {
        headlessAppBadgeHandler?.let { return it(badge) }
        if (!isBrowserEnvironment) return false
        val hasBadge = !badge.isNullOrBlank()
        val badgeCount = badge?.trim()?.toIntOrNull()?.takeIf { it >= 0 } ?: -1
        return try {
            js(
                """
                (function(hasB, count) {
                    try {
                        if (typeof navigator === 'undefined') return false;
                        if (!hasB) {
                            if (typeof navigator.clearAppBadge === 'function') {
                                var r1 = navigator.clearAppBadge();
                                if (r1 && typeof r1.catch === 'function') r1.catch(function() {});
                                return true;
                            }
                            if (typeof navigator.setAppBadge === 'function') {
                                var r2 = navigator.setAppBadge(0);
                                if (r2 && typeof r2.catch === 'function') r2.catch(function() {});
                                return true;
                            }
                            return false;
                        }
                        if (typeof navigator.setAppBadge !== 'function') return false;
                        var r3 = count >= 0 ? navigator.setAppBadge(count) : navigator.setAppBadge();
                        if (r3 && typeof r3.catch === 'function') r3.catch(function() {});
                        return true;
                    } catch (_e) {
                        return false;
                    }
                })(hasBadge, badgeCount)
                """
            ) as Boolean
        } catch (_: Throwable) {
            false
        }
    }

    actual val hasNavigatorWakeLockApi: Boolean
        get() = isBrowserEnvironment && try {
            js("typeof navigator !== 'undefined' && !!navigator.wakeLock && typeof navigator.wakeLock.request === 'function'") as Boolean
        } catch (_: Throwable) {
            false
        }

    actual fun setScreenWakeLockEnabled(enabled: Boolean) {
        screenWakeLockDesiredState = enabled
        if (!isBrowserEnvironment) return
        js(
            """
            (function(want) {
                if (typeof window === 'undefined' || typeof navigator === 'undefined') return;
                var win = window;
                win.__genericUiWakeLockDesired = !!want;
                var acquireWakeSentinel = function() {
                    if (!win.__genericUiWakeLockDesired) return;
                    if (win.__genericUiWakeSentinel && !win.__genericUiWakeSentinel.released) return;
                    if (typeof document !== 'undefined' && document.visibilityState && document.visibilityState !== 'visible') return;
                    var wl = navigator.wakeLock;
                    if (!wl || typeof wl.request !== 'function') return;
                    try {
                        var p = wl.request('screen');
                        if (p && typeof p.then === 'function') {
                            p.then(function(sentinel) {
                                if (!win.__genericUiWakeLockDesired) {
                                    try { sentinel.release(); } catch (_e) {}
                                    return;
                                }
                                win.__genericUiWakeSentinel = sentinel;
                                if (sentinel && typeof sentinel.addEventListener === 'function') {
                                    sentinel.addEventListener('release', function() {
                                        if (win.__genericUiWakeSentinel === sentinel) {
                                            win.__genericUiWakeSentinel = null;
                                        }
                                    });
                                }
                            }).catch(function(_err) {});
                        }
                    } catch (_err) {}
                };
                if (!win.__genericUiWakeLockVisInstalled && typeof document !== 'undefined' && typeof document.addEventListener === 'function') {
                    win.__genericUiWakeLockVisInstalled = true;
                    document.addEventListener('visibilitychange', function() {
                        if (win.__genericUiWakeLockDesired && document.visibilityState === 'visible') {
                            acquireWakeSentinel();
                        }
                    });
                }
                if (want) {
                    acquireWakeSentinel();
                } else {
                    var active = win.__genericUiWakeSentinel;
                    win.__genericUiWakeSentinel = null;
                    if (active && typeof active.release === 'function') {
                        try { active.release(); } catch (_e) {}
                    }
                }
            })(enabled)
            """
        )
    }

    actual fun hasNavigatorClipboardApi(): Boolean {
        if (!isBrowserEnvironment) return false
        return try {
            js("typeof navigator !== 'undefined' && !!navigator.clipboard") as Boolean
        } catch (_: Throwable) {
            false
        }
    }

    actual fun readBrowserClipboardTextAsync(onResult: (String?) -> Unit) {
        if (!isBrowserEnvironment) {
            onResult(cachedClipboardTextState)
            return
        }
        try {
            val cb: (String?, Boolean) -> Unit = { txt, ok ->
                if (ok && txt != null) {
                    cachedClipboardTextState = txt
                    onResult(txt)
                } else {
                    onResult(null)
                }
            }
            js(
                """
                (function(done) {
                    try {
                        var nav = typeof navigator !== 'undefined' ? navigator : null;
                        if (!nav || !nav.clipboard || typeof nav.clipboard.readText !== 'function') {
                            done(null, false);
                            return;
                        }
                        nav.clipboard.readText().then(function(t) {
                            done(typeof t === 'string' ? t : '', true);
                        }).catch(function(_e) {
                            done(null, false);
                        });
                    } catch (_e) {
                        done(null, false);
                    }
                })(cb)
                """
            )
        } catch (_: Throwable) {
            onResult(null)
        }
    }

    actual fun writeBrowserClipboardTextAsync(text: String, onComplete: () -> Unit) {
        cachedClipboardTextState = text
        if (!isBrowserEnvironment) {
            onComplete()
            return
        }
        try {
            val cb: () -> Unit = { onComplete() }
            js(
                """
                (function(val, done) {
                    try {
                        var nav = typeof navigator !== 'undefined' ? navigator : null;
                        if (nav && nav.clipboard && typeof nav.clipboard.writeText === 'function') {
                            var p = nav.clipboard.writeText(val);
                            if (p && typeof p.then === 'function') {
                                p.then(function() { done(); }).catch(function() { done(); });
                                return;
                            }
                        }
                        if (typeof document !== 'undefined' && typeof document.createElement === 'function' && document.body) {
                            var ta = document.createElement('textarea');
                            ta.value = val;
                            ta.setAttribute('readonly', '');
                            ta.style.position = 'fixed';
                            ta.style.opacity = '0';
                            document.body.appendChild(ta);
                            ta.select();
                            try { document.execCommand('copy'); } catch (_e) {}
                            if (ta.parentNode) ta.parentNode.removeChild(ta);
                        }
                        done();
                    } catch (_e) {
                        done();
                    }
                })(text, cb)
                """
            )
        } catch (_: Throwable) {
            onComplete()
        }
    }

    actual fun currentEpochMillis(): Long =
        (js("Date.now()") as Number).toLong()

    actual val hasIndexedDb: Boolean
        get() = isBrowserEnvironment && (js(
            "typeof window.indexedDB !== 'undefined' && window.indexedDB !== null && typeof window.indexedDB.open === 'function'"
        ) as Boolean)

    private fun bytesToJsUint8Array(bytes: ByteArray): dynamic {
        val len = bytes.size
        val u8: dynamic = js("new Uint8Array(len)")
        for (i in 0 until len) {
            u8[i] = bytes[i].toInt() and 0xFF
        }
        return u8
    }

    private fun jsBufferLikeToByteArray(raw: dynamic): ByteArray? {
        if (raw == null) return null
        val u8: dynamic = if (js("raw instanceof Uint8Array") as Boolean) {
            raw
        } else if (js("raw instanceof ArrayBuffer") as Boolean) {
            js("new Uint8Array(raw)")
        } else if (js("raw && raw.buffer instanceof ArrayBuffer && typeof raw.byteLength === 'number'") as Boolean) {
            val off = (raw.byteOffset as? Number)?.toInt() ?: 0
            val blen = (raw.byteLength as? Number)?.toInt() ?: 0
            js("new Uint8Array(raw.buffer, off, blen)")
        } else {
            return null
        }
        val len = (u8.length as? Number)?.toInt() ?: return null
        return ByteArray(len) { idx -> ((u8[idx] as Number).toInt() and 0xFF).toByte() }
    }

    private fun ensureUserDirRegistry(): dynamic {
        val g: dynamic = js("typeof window !== 'undefined' ? window : globalThis")
        if (g.__genericUiUserDirIdbState == null) {
            g.__genericUiUserDirIdbState = js("({})")
        }
        return g.__genericUiUserDirIdbState
    }

    actual fun ensureUserDirBrowserIndexedDb(
        dbName: String,
        onHydratedEntry: (storeName: String, key: String, bytes: ByteArray) -> Unit
    ): Boolean {
        if (!hasIndexedDb) return false
        return try {
            val registry: dynamic = ensureUserDirRegistry()
            val existing: dynamic = registry[dbName]
            if (existing != null) {
                return existing.failed != true
            }
            val onHydrate: (String, String, dynamic) -> Unit = { storeName, key, rawVal ->
                val bytes = jsBufferLikeToByteArray(rawVal)
                if (bytes != null) {
                    onHydratedEntry(storeName, key, bytes)
                }
            }
            val state: dynamic = js(
                """
                (function(name, hydrateCb) {
                    var entry = { db: null, failed: false, queue: [], opening: true };
                    var flushQueue = function() {
                        if (!entry.db || entry.failed) return;
                        while (entry.queue.length > 0) {
                            var op = entry.queue.shift();
                            try {
                                op(entry.db);
                            } catch (_err) {
                                entry.failed = true;
                                break;
                            }
                        }
                    };
                    try {
                        var req = window.indexedDB.open(name, 1);
                        req.onupgradeneeded = function() {
                            var db = req.result;
                            if (!db.objectStoreNames.contains('config')) db.createObjectStore('config');
                            if (!db.objectStoreNames.contains('cache')) db.createObjectStore('cache');
                        };
                        req.onsuccess = function() {
                            entry.db = req.result;
                            entry.opening = false;
                            try {
                                var stores = ['config', 'cache'];
                                var tx = entry.db.transaction(stores, 'readonly');
                                for (var s = 0; s < stores.length; s++) {
                                    (function(sn) {
                                        if (!entry.db.objectStoreNames.contains(sn)) return;
                                        var cursorReq = tx.objectStore(sn).openCursor();
                                        cursorReq.onsuccess = function() {
                                            var cur = cursorReq.result;
                                            if (cur) {
                                                hydrateCb(sn, String(cur.key), cur.value);
                                                cur.continue();
                                            }
                                        };
                                    })(stores[s]);
                                }
                            } catch (_hydrateErr) {}
                            flushQueue();
                        };
                        req.onerror = function() {
                            entry.opening = false;
                            entry.failed = true;
                        };
                        req.onblocked = function() {
                            entry.opening = false;
                            entry.failed = true;
                        };
                    } catch (_openErr) {
                        entry.opening = false;
                        entry.failed = true;
                    }
                    return entry;
                })(dbName, onHydrate)
                """
            )
            registry[dbName] = state
            state.failed != true
        } catch (_: Throwable) {
            false
        }
    }

    actual fun hasUserDirBrowserError(dbName: String): Boolean {
        if (!hasIndexedDb) return false
        val registry: dynamic = ensureUserDirRegistry()
        val entry: dynamic = registry[dbName] ?: return false
        return entry.failed == true
    }

    private fun runOrEnqueueUserDirOp(dbName: String, op: (dynamic) -> Unit): Boolean {
        if (!hasIndexedDb) return false
        if (!ensureUserDirBrowserIndexedDb(dbName) { store, key, bytes ->
                hydrateUserDirEntry(dbName, store, key, bytes)
            }
        ) {
            return false
        }
        val registry: dynamic = ensureUserDirRegistry()
        val entry: dynamic = registry[dbName] ?: return false
        if (entry.failed == true) return false
        val db: dynamic = entry.db
        if (db != null) {
            return try {
                op(db)
                entry.failed != true
            } catch (_: Throwable) {
                entry.failed = true
                false
            }
        }
        entry.queue.push(op)
        return true
    }

    actual fun enqueueUserDirBrowserPut(dbName: String, storeName: String, key: String, bytes: ByteArray): Boolean {
        val u8: dynamic = bytesToJsUint8Array(bytes)
        return runOrEnqueueUserDirOp(dbName) { db ->
            val tx: dynamic = db.transaction(storeName, "readwrite")
            tx.onerror = { _: dynamic ->
                val entry: dynamic = ensureUserDirRegistry()[dbName]
                if (entry != null) entry.failed = true
            }
            tx.onabort = { _: dynamic ->
                val entry: dynamic = ensureUserDirRegistry()[dbName]
                if (entry != null) entry.failed = true
            }
            tx.objectStore(storeName).put(u8, key)
        }
    }

    actual fun enqueueUserDirBrowserDelete(dbName: String, storeName: String, key: String): Boolean =
        runOrEnqueueUserDirOp(dbName) { db ->
            val tx: dynamic = db.transaction(storeName, "readwrite")
            tx.onerror = { _: dynamic ->
                val entry: dynamic = ensureUserDirRegistry()[dbName]
                if (entry != null) entry.failed = true
            }
            tx.objectStore(storeName).delete(key)
        }

    actual fun enqueueUserDirBrowserClear(dbName: String, storeName: String): Boolean =
        runOrEnqueueUserDirOp(dbName) { db ->
            val tx: dynamic = db.transaction(storeName, "readwrite")
            tx.onerror = { _: dynamic ->
                val entry: dynamic = ensureUserDirRegistry()[dbName]
                if (entry != null) entry.failed = true
            }
            tx.objectStore(storeName).clear()
        }

    private suspend fun openIdbDatabase(dbName: String, ensureStore: String? = null, requestedVersion: Int = 1): dynamic =
        suspendCancellableCoroutine { cont ->
            val safeVer = requestedVersion.coerceAtLeast(1)
            val onReady: (dynamic) -> Unit = { db ->
                if (cont.isActive) cont.resume(db)
            }
            val onFail: (String) -> Unit = { msg ->
                if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
            }
            js(
                """
                (function(name, storeToEnsure, minVer, resolve, reject) {
                    try {
                        var req = window.indexedDB.open(name);
                        req.onupgradeneeded = function() {
                            var db = req.result;
                            if (storeToEnsure && !db.objectStoreNames.contains(storeToEnsure)) {
                                db.createObjectStore(storeToEnsure);
                            }
                        };
                        req.onsuccess = function() {
                            var db = req.result;
                            var needsStore = storeToEnsure && !db.objectStoreNames.contains(storeToEnsure);
                            var needsUpgrade = (db.version | 0) < minVer;
                            if (!needsStore && !needsUpgrade) {
                                resolve(db);
                                return;
                            }
                            var nextVer = Math.max((db.version | 0) + 1, minVer);
                            db.close();
                            var upReq = window.indexedDB.open(name, nextVer);
                            upReq.onupgradeneeded = function() {
                                var upDb = upReq.result;
                                if (storeToEnsure && !upDb.objectStoreNames.contains(storeToEnsure)) {
                                    upDb.createObjectStore(storeToEnsure);
                                }
                            };
                            upReq.onsuccess = function() { resolve(upReq.result); };
                            upReq.onerror = function() { reject('IndexedDB upgrade failed for ' + name); };
                            upReq.onblocked = function() { reject('IndexedDB upgrade blocked for ' + name); };
                        };
                        req.onerror = function() { reject('IndexedDB open failed for ' + name); };
                        req.onblocked = function() { reject('IndexedDB open blocked for ' + name); };
                    } catch (err) {
                        reject('IndexedDB error: ' + String(err));
                    }
                })(dbName, ensureStore, safeVer, onReady, onFail)
                """
            )
        }

    actual suspend fun browserIdbDatabaseEnsureTable(
        indexedDbName: String,
        storeName: String,
        version: Int
    ): Boolean {
        val db: dynamic = openIdbDatabase(indexedDbName, ensureStore = storeName, requestedVersion = version)
        db.close()
        return true
    }

    actual suspend fun browserIdbDatabasePutRecord(
        indexedDbName: String,
        storeName: String,
        key: String,
        encodedRecord: ByteArray
    ): Boolean {
        val db: dynamic = openIdbDatabase(indexedDbName, ensureStore = storeName)
        val u8: dynamic = bytesToJsUint8Array(encodedRecord)
        return try {
            suspendCancellableCoroutine { cont ->
                val onDone: () -> Unit = { if (cont.isActive) cont.resume(true) }
                val onFail: (String) -> Unit = { msg ->
                    if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                }
                js(
                    """
                    (function(dbRef, sn, k, val, resolve, reject) {
                        try {
                            var tx = dbRef.transaction(sn, 'readwrite');
                            tx.oncomplete = function() { resolve(); };
                            tx.onerror = function() { reject('IndexedDB put failed'); };
                            tx.onabort = function() { reject('IndexedDB put aborted'); };
                            tx.objectStore(sn).put(val, k);
                        } catch (err) {
                            reject('IndexedDB put error: ' + String(err));
                        }
                    })(db, storeName, key, u8, onDone, onFail)
                    """
                )
            }
        } finally {
            db.close()
        }
    }

    actual suspend fun browserIdbDatabaseGetRecord(
        indexedDbName: String,
        storeName: String,
        key: String
    ): ByteArray? {
        val db: dynamic = openIdbDatabase(indexedDbName, ensureStore = null)
        return try {
            if (!(db.objectStoreNames.contains(storeName) as Boolean)) {
                return null
            }
            suspendCancellableCoroutine { cont ->
                val onDone: (dynamic) -> Unit = { raw ->
                    if (cont.isActive) cont.resume(jsBufferLikeToByteArray(raw))
                }
                val onFail: (String) -> Unit = { msg ->
                    if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                }
                js(
                    """
                    (function(dbRef, sn, k, resolve, reject) {
                        try {
                            var tx = dbRef.transaction(sn, 'readonly');
                            var req = tx.objectStore(sn).get(k);
                            req.onsuccess = function() { resolve(req.result === undefined ? null : req.result); };
                            req.onerror = function() { reject('IndexedDB get failed'); };
                        } catch (err) {
                            reject('IndexedDB get error: ' + String(err));
                        }
                    })(db, storeName, key, onDone, onFail)
                    """
                )
            }
        } finally {
            db.close()
        }
    }

    actual suspend fun browserIdbDatabaseGetAllRecords(
        indexedDbName: String,
        storeName: String
    ): List<ByteArray> {
        val db: dynamic = openIdbDatabase(indexedDbName, ensureStore = null)
        return try {
            if (!(db.objectStoreNames.contains(storeName) as Boolean)) {
                return emptyList()
            }
            suspendCancellableCoroutine { cont ->
                val onDone: (dynamic) -> Unit = { arr ->
                    val len = (arr?.length as? Number)?.toInt() ?: 0
                    val out = ArrayList<ByteArray>(len)
                    for (i in 0 until len) {
                        jsBufferLikeToByteArray(arr[i])?.let { out.add(it) }
                    }
                    if (cont.isActive) cont.resume(out)
                }
                val onFail: (String) -> Unit = { msg ->
                    if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                }
                js(
                    """
                    (function(dbRef, sn, resolve, reject) {
                        try {
                            var tx = dbRef.transaction(sn, 'readonly');
                            var req = tx.objectStore(sn).getAll();
                            req.onsuccess = function() { resolve(req.result || []); };
                            req.onerror = function() { reject('IndexedDB getAll failed'); };
                        } catch (err) {
                            reject('IndexedDB getAll error: ' + String(err));
                        }
                    })(db, storeName, onDone, onFail)
                    """
                )
            }
        } finally {
            db.close()
        }
    }

    actual suspend fun browserIdbDatabaseDeleteRecord(
        indexedDbName: String,
        storeName: String,
        key: String
    ): Boolean {
        val db: dynamic = openIdbDatabase(indexedDbName, ensureStore = null)
        return try {
            if (!(db.objectStoreNames.contains(storeName) as Boolean)) {
                return false
            }
            suspendCancellableCoroutine { cont ->
                val onDone: (Boolean) -> Unit = { removed ->
                    if (cont.isActive) cont.resume(removed)
                }
                val onFail: (String) -> Unit = { msg ->
                    if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                }
                js(
                    """
                    (function(dbRef, sn, k, resolve, reject) {
                        try {
                            var tx = dbRef.transaction(sn, 'readwrite');
                            var store = tx.objectStore(sn);
                            var existed = false;
                            var keyReq = store.getKey(k);
                            keyReq.onsuccess = function() {
                                existed = keyReq.result !== undefined;
                                if (existed) store.delete(k);
                            };
                            tx.oncomplete = function() { resolve(existed); };
                            tx.onerror = function() { reject('IndexedDB delete failed'); };
                            tx.onabort = function() { reject('IndexedDB delete aborted'); };
                        } catch (err) {
                            reject('IndexedDB delete error: ' + String(err));
                        }
                    })(db, storeName, key, onDone, onFail)
                    """
                )
            }
        } finally {
            db.close()
        }
    }

    actual suspend fun browserIdbDatabaseKeys(
        indexedDbName: String,
        storeName: String,
        prefix: String
    ): List<String> {
        val db: dynamic = openIdbDatabase(indexedDbName, ensureStore = null)
        return try {
            if (!(db.objectStoreNames.contains(storeName) as Boolean)) {
                return emptyList()
            }
            suspendCancellableCoroutine { cont ->
                val onDone: (dynamic) -> Unit = { arr ->
                    val len = (arr?.length as? Number)?.toInt() ?: 0
                    val out = ArrayList<String>(len)
                    for (i in 0 until len) {
                        val k = arr[i]?.toString() ?: continue
                        if (prefix.isEmpty() || k.startsWith(prefix)) {
                            out.add(k)
                        }
                    }
                    if (cont.isActive) cont.resume(out)
                }
                val onFail: (String) -> Unit = { msg ->
                    if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                }
                js(
                    """
                    (function(dbRef, sn, resolve, reject) {
                        try {
                            var tx = dbRef.transaction(sn, 'readonly');
                            var req = tx.objectStore(sn).getAllKeys();
                            req.onsuccess = function() { resolve(req.result || []); };
                            req.onerror = function() { reject('IndexedDB getAllKeys failed'); };
                        } catch (err) {
                            reject('IndexedDB getAllKeys error: ' + String(err));
                        }
                    })(db, storeName, onDone, onFail)
                    """
                )
            }
        } finally {
            db.close()
        }
    }

    actual suspend fun browserIdbDatabaseClearTable(
        indexedDbName: String,
        storeName: String
    ): Int {
        val db: dynamic = openIdbDatabase(indexedDbName, ensureStore = null)
        return try {
            if (!(db.objectStoreNames.contains(storeName) as Boolean)) {
                return 0
            }
            suspendCancellableCoroutine { cont ->
                val onDone: (Int) -> Unit = { count ->
                    if (cont.isActive) cont.resume(count)
                }
                val onFail: (String) -> Unit = { msg ->
                    if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                }
                js(
                    """
                    (function(dbRef, sn, resolve, reject) {
                        try {
                            var tx = dbRef.transaction(sn, 'readwrite');
                            var store = tx.objectStore(sn);
                            var count = 0;
                            var cntReq = store.count();
                            cntReq.onsuccess = function() {
                                count = cntReq.result | 0;
                                store.clear();
                            };
                            tx.oncomplete = function() { resolve(count); };
                            tx.onerror = function() { reject('IndexedDB clear failed'); };
                            tx.onabort = function() { reject('IndexedDB clear aborted'); };
                        } catch (err) {
                            reject('IndexedDB clear error: ' + String(err));
                        }
                    })(db, storeName, onDone, onFail)
                    """
                )
            }
        } finally {
            db.close()
        }
    }

    actual suspend fun browserIdbDatabaseDropTable(
        indexedDbName: String,
        storeName: String
    ): Boolean {
        val db: dynamic = openIdbDatabase(indexedDbName, ensureStore = null)
        if (!(db.objectStoreNames.contains(storeName) as Boolean)) {
            db.close()
            return false
        }
        val nextVer = ((db.version as? Number)?.toInt() ?: 1) + 1
        db.close()
        return suspendCancellableCoroutine { cont ->
            val onDone: (Boolean) -> Unit = { dropped ->
                if (cont.isActive) cont.resume(dropped)
            }
            val onFail: (String) -> Unit = { msg ->
                if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
            }
            js(
                """
                (function(name, sn, ver, resolve, reject) {
                    try {
                        var dropped = false;
                        var req = window.indexedDB.open(name, ver);
                        req.onupgradeneeded = function() {
                            var upDb = req.result;
                            if (upDb.objectStoreNames.contains(sn)) {
                                upDb.deleteObjectStore(sn);
                                dropped = true;
                            }
                        };
                        req.onsuccess = function() {
                            req.result.close();
                            resolve(dropped);
                        };
                        req.onerror = function() { reject('IndexedDB dropTable failed'); };
                        req.onblocked = function() { reject('IndexedDB dropTable blocked'); };
                    } catch (err) {
                        reject('IndexedDB dropTable error: ' + String(err));
                    }
                })(indexedDbName, storeName, nextVer, onDone, onFail)
                """
            )
        }
    }

    actual suspend fun browserIdbDatabaseTables(indexedDbName: String): List<String> {
        val db: dynamic = openIdbDatabase(indexedDbName, ensureStore = null)
        return try {
            val names: dynamic = db.objectStoreNames
            val len = (names?.length as? Number)?.toInt() ?: 0
            val out = ArrayList<String>(len)
            for (i in 0 until len) {
                val n = (names.item(i) as? String) ?: continue
                if (n.startsWith("tbl:")) {
                    out.add(n.removePrefix("tbl:"))
                }
            }
            out
        } finally {
            db.close()
        }
    }
}
