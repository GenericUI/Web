package com.nexustools.genericui.web

/**
 * Lightweight, cross-platform DOM Element abstraction used by `:web` native implementations.
 *
 * Mirrors standard HTML5 `HTMLElement` properties (`tagName`, `id`, `classList`, `style`, `attributes`,
 * `children`, `textContent`, `innerHTML`, `value`, `checked`, `disabled`, `addEventListener`, `click`, `remove`)
 * so that `:web` widgets can be tested deterministically in common/JS/Wasm tests while mapping 1:1 to
 * browser DOM elements via [WebBrowserDomBridge].
 */
class WebDomElement(
    val tagName: String,
    internal val isSvgNamespace: Boolean = false
) {
    internal var browserPeer: Any? = null
    internal var ownerNativeImpl: com.nexustools.genericui.core.NativeImpl<*>? = null
    internal var domMountWrapper: WebDomElement? = null

    internal fun resolveMountElement(): WebDomElement = domMountWrapper ?: this

    /**
     * Returns the underlying browser DOM `HTMLElement` / `HTMLCanvasElement` peer when running
     * in a browser environment, or `null` in headless unit tests.
     */
    val nativeBrowserPeer: Any?
        get() = browserPeer

    var id: String = ""
        set(value) {
            if (field == value) return
            field = value
            WebBrowserDomBridge.syncId(this, value)
        }

    private val userClassList: MutableSet<String> = linkedSetOf()
    private val backingEnumClassList: MutableSet<String> = linkedSetOf()
    private var lastSyncedDomClassName: String = ""

    private fun syncEffectiveClassNameIfChanged() {
        val effective = getEffectiveDomClassName()
        if (effective != lastSyncedDomClassName) {
            lastSyncedDomClassName = effective
            WebBrowserDomBridge.syncClassName(this, effective)
        }
    }

    val classList: MutableSet<String> = object : AbstractMutableSet<String>() {
        override val size: Int
            get() = userClassList.size

        override fun add(element: String): Boolean {
            val trimmed = element.trim()
            if (trimmed.isEmpty()) return false
            val added = userClassList.add(trimmed)
            if (added) {
                syncEffectiveClassNameIfChanged()
            }
            return added
        }

        override fun remove(element: String): Boolean {
            val removed = userClassList.remove(element.trim())
            if (removed) {
                syncEffectiveClassNameIfChanged()
            }
            return removed
        }

        override fun clear() {
            if (userClassList.isNotEmpty()) {
                userClassList.clear()
                syncEffectiveClassNameIfChanged()
            }
        }

        override fun iterator(): MutableIterator<String> {
            val delegate = userClassList.iterator()
            return object : MutableIterator<String> {
                override fun hasNext(): Boolean = delegate.hasNext()
                override fun next(): String = delegate.next()
                override fun remove() {
                    delegate.remove()
                    syncEffectiveClassNameIfChanged()
                }
            }
        }
    }

    val enumClasses: Set<String>
        get() = backingEnumClassList.toSet()

    fun setEnumClasses(classes: Collection<String>) {
        backingEnumClassList.clear()
        for (raw in classes) {
            forEachWhitespaceToken(raw) { token ->
                backingEnumClassList.add(token)
            }
        }
        syncEffectiveClassNameIfChanged()
    }

    fun getEffectiveDomClassName(): String = when {
        backingEnumClassList.isEmpty() && userClassList.isEmpty() -> ""
        userClassList.isEmpty() -> backingEnumClassList.joinToString(" ")
        backingEnumClassList.isEmpty() -> userClassList.joinToString(" ")
        else -> (backingEnumClassList + userClassList).joinToString(" ")
    }

    fun addClass(className: String) {
        var changed = false
        forEachWhitespaceToken(className) { token ->
            if (userClassList.add(token)) {
                changed = true
            }
        }
        if (changed) {
            syncEffectiveClassNameIfChanged()
        }
    }

    fun removeClass(className: String) {
        var changed = false
        forEachWhitespaceToken(className) { token ->
            if (userClassList.remove(token)) {
                changed = true
            }
        }
        if (changed) {
            syncEffectiveClassNameIfChanged()
        }
    }

    fun hasClass(className: String): Boolean {
        val trimmed = className.trim()
        return trimmed.isNotEmpty() && trimmed in userClassList
    }

    fun setClassName(value: String) {
        userClassList.clear()
        forEachWhitespaceToken(value) { token ->
            userClassList.add(token)
        }
        syncEffectiveClassNameIfChanged()
    }

    var className: String
        get() = userClassList.joinToString(" ")
        set(value) {
            setClassName(value)
        }

    private val backingStyle = linkedMapOf<String, String>()
    private val styleImportantProps = mutableSetOf<String>()

    val style: MutableMap<String, String> = object : AbstractMutableMap<String, String>() {
        override val entries: MutableSet<MutableMap.MutableEntry<String, String>>
            get() = backingStyle.entries

        override fun put(key: String, value: String): String? {
            val prev = backingStyle.put(key, value)
            styleImportantProps.remove(key.trim().lowercase())
            if (prev != value) {
                WebBrowserDomBridge.syncStyle(this@WebDomElement, key, value, false)
            }
            return prev
        }

        override fun remove(key: String): String? {
            val prev = backingStyle.remove(key)
            styleImportantProps.remove(key.trim().lowercase())
            WebBrowserDomBridge.syncStyle(this@WebDomElement, key, null, false)
            return prev
        }

        override fun clear() {
            backingStyle.clear()
            styleImportantProps.clear()
            WebBrowserDomBridge.clearStyles(this@WebDomElement)
        }
    }

    fun setStyle(property: String, value: String?, important: Boolean = false) {
        val cleanProp = property.trim()
        val lowerProp = cleanProp.lowercase()
        if (value == null) {
            val hadClean = backingStyle.remove(cleanProp) != null
            val hadLower = backingStyle.remove(lowerProp) != null
            val hadImp = styleImportantProps.remove(lowerProp)
            if (hadClean || hadLower || hadImp) {
                WebBrowserDomBridge.syncStyle(this, cleanProp, null, false)
            }
        } else {
            val prevValue = backingStyle[cleanProp]
            val prevImp = lowerProp in styleImportantProps
            if (prevValue == value && prevImp == important) {
                return
            }
            backingStyle[cleanProp] = value
            if (important) {
                styleImportantProps.add(lowerProp)
            } else {
                styleImportantProps.remove(lowerProp)
            }
            WebBrowserDomBridge.syncStyle(this, cleanProp, value, important)
        }
    }

    fun getStyle(property: String): String? =
        backingStyle[property] ?: backingStyle[property.trim().lowercase()]

    fun isStyleImportant(property: String): Boolean =
        property.trim().lowercase() in styleImportantProps

    val attributes: MutableMap<String, String> = linkedMapOf()
    val children: MutableList<WebDomElement> = mutableListOf()
    var parent: WebDomElement? = null

    private var backingTextContent: String = ""
    private var backingInnerHTML: String = ""

    var textContent: String
        get() = backingTextContent
        set(value) {
            if (backingTextContent == value && children.isEmpty()) return
            if (children.isNotEmpty()) {
                children.forEach { it.parent = null }
                children.clear()
            }
            backingInnerHTML = ""
            backingTextContent = value
            WebBrowserDomBridge.syncTextContent(this, value)
        }

    var innerHTML: String
        get() = backingInnerHTML
        set(value) {
            if (children.isNotEmpty()) {
                children.forEach { it.parent = null }
                children.clear()
            }
            backingTextContent = ""
            backingInnerHTML = value
            WebBrowserDomBridge.syncInnerHTML(this, value)
        }

    var value: String = ""
        set(value) {
            field = value
            WebBrowserDomBridge.syncValue(this, value)
        }

    var checked: Boolean = false
        set(value) {
            field = value
            WebBrowserDomBridge.syncChecked(this, value)
        }

    var disabled: Boolean = false
        set(value) {
            field = value
            WebBrowserDomBridge.syncDisabled(this, value)
        }

    var readOnly: Boolean = false
        set(value) {
            field = value
            WebBrowserDomBridge.syncReadOnly(this, value)
        }

    var multiple: Boolean = false
        set(value) {
            field = value
            WebBrowserDomBridge.syncMultiple(this, value)
        }

    var webkitdirectory: Boolean = false
        set(value) {
            field = value
            WebBrowserDomBridge.syncDirectory(this, value)
        }

    var accept: String = ""
        set(value) {
            field = value
            WebBrowserDomBridge.syncAccept(this, value)
        }

    var type: String = ""
    var tabIndex: Int = 0
    private var suppressBrowserScrollSync: Boolean = false

    var scrollTop: Double = 0.0
        set(value) {
            field = value
            if (!suppressBrowserScrollSync) {
                WebBrowserDomBridge.syncScrollTop(this, value)
            }
        }
    var scrollLeft: Double = 0.0
        set(value) {
            field = value
            if (!suppressBrowserScrollSync) {
                WebBrowserDomBridge.syncScrollLeft(this, value)
            }
        }
    var scrollHeight: Int = 600
    var scrollWidth: Int = 800

    private var explicitClientWidth: Int = 800
    private var explicitClientHeight: Int = 600
    private var explicitOffsetLeft: Int = 0
    private var explicitOffsetTop: Int = 0

    var clientWidth: Int
        get() = WebBrowserDomBridge.getClientWidth(this, explicitClientWidth)
        set(value) {
            explicitClientWidth = value
        }

    var clientHeight: Int
        get() = WebBrowserDomBridge.getClientHeight(this, explicitClientHeight)
        set(value) {
            explicitClientHeight = value
        }

    var offsetLeft: Int
        get() = WebBrowserDomBridge.getOffsetLeft(this, explicitOffsetLeft)
        set(value) {
            explicitOffsetLeft = value
        }

    var offsetTop: Int
        get() = WebBrowserDomBridge.getOffsetTop(this, explicitOffsetTop)
        set(value) {
            explicitOffsetTop = value
        }

    private val listeners = linkedMapOf<String, MutableList<(Any?) -> Unit>>()

    val eventListeners: Map<String, List<(Any?) -> Unit>>
        get() = listeners

    init {
        if (tagName.equals("iframe", ignoreCase = true)) {
            anyIframeCreated = true
        }
        WebBrowserDomBridge.createPeer(this)
    }

    internal fun updateValueFromBrowser(newValue: String) {
        this.value = newValue
    }

    internal fun updateCheckedFromBrowser(newChecked: Boolean) {
        this.checked = newChecked
    }

    internal fun updateScrollFromBrowser(
        newScrollTop: Double,
        newScrollLeft: Double,
        clientW: Int = 0,
        clientH: Int = 0,
        scrollW: Int = 0,
        scrollH: Int = 0
    ) {
        suppressBrowserScrollSync = true
        try {
            this.scrollTop = newScrollTop
            this.scrollLeft = newScrollLeft
            if (clientW > 0) this.explicitClientWidth = clientW
            if (clientH > 0) this.explicitClientHeight = clientH
            if (scrollW > 0) this.scrollWidth = scrollW
            if (scrollH > 0) this.scrollHeight = scrollH
        } finally {
            suppressBrowserScrollSync = false
        }
    }

    fun containsDomElement(candidate: Any?): Boolean {
        val dom = when (candidate) {
            is WebDomElement -> candidate
            is com.nexustools.genericui.core.NativeImpl<*> -> candidate.nativeWidget as? WebDomElement
            is com.nexustools.genericui.core.AbstractComponent -> candidate.nativeImpl?.nativeWidget as? WebDomElement
            else -> null
        } ?: return false
        var cur: WebDomElement? = dom
        while (cur != null) {
            if (cur === this) return true
            cur = cur.parent
        }
        return false
    }

    internal fun hasPointerEventsDisabled(): Boolean {
        val pe = getStyle("pointer-events")?.trim()?.lowercase()
        if (pe == "none") return true
        return "pe-none" in userClassList || "pe-none" in backingEnumClassList
    }

    internal fun hasActiveClickListener(): Boolean {
        val baseImpl = ownerNativeImpl as? WebBaseNativeImpl
        if (baseImpl != null && baseImpl.hasClickListener()) return true
        if (baseImpl != null && baseImpl.hasPointerDownListener()) return true
        val clickListeners = listeners["click"]
        if (baseImpl == null && !clickListeners.isNullOrEmpty()) return true
        if ((clickListeners?.size ?: 0) > 1) return true
        if (!listeners["pointerdown"].isNullOrEmpty() || !listeners["mousedown"].isNullOrEmpty()) return true
        if (attributes["role"] == "slider") return true
        if (com.nexustools.genericui.event.PopupMouseCaptureManager.isPopupRoot(this)) return true
        return tagName.lowercase() in INTERACTIVE_CLICK_TAGS
    }

    internal fun dispatchFromBrowser(type: String, payload: Any? = null) {
        if (disabled && type in DISABLED_BLOCKED_EVENTS) return
        if (hasPointerEventsDisabled() && type in POINTER_BLOCKED_EVENTS) return
        if (!WebBrowserDomBridge.isBrowserEnvironment) {
            val pe = payload as? com.nexustools.genericui.event.PointerEvent
            val px = pe?.x ?: Float.NaN
            val py = pe?.y ?: Float.NaN
            val targetDom = (payload as? WebDomElement) ?: this
            when (type) {
                "pointerdown", "mousedown" -> {
                    if (interceptPopupPointerDown(px, py, targetDom)) return
                }
                "pointerup", "mouseup" -> {
                    if (interceptPopupPointerUp(px, py, targetDom)) return
                }
                "click" -> {
                    if (interceptPopupClick(px, py, targetDom)) return
                }
            }
        }
        val effectivePayload = if (type == "click" && payload == null) this else payload
        val invokeListenersOnTarget: (WebDomElement) -> Unit = { target ->
            target.listeners[type]?.toList()?.forEach { it(effectivePayload) }
        }
        val dispatchChain: () -> Unit = {
            if (com.nexustools.genericui.event.EventPropagation.bubbles(type)) {
                var cur: WebDomElement? = this
                while (cur != null) {
                    if (!(cur.disabled && type in DISABLED_BLOCKED_EVENTS)) {
                        invokeListenersOnTarget(cur)
                        val stopped = (payload as? com.nexustools.genericui.event.PointerEvent)?.isPropagationStopped == true ||
                            (payload as? com.nexustools.genericui.event.WheelEvent)?.isPropagationStopped == true ||
                            (payload as? com.nexustools.genericui.event.KeyEvent)?.isPropagationStopped == true
                        if (stopped) break
                    }
                    cur = cur.parent
                }
            } else {
                invokeListenersOnTarget(this)
            }
        }
        if (type == "click") {
            com.nexustools.genericui.event.PopupMouseCaptureManager.withApprovedClickDispatch {
                dispatchChain()
            }
        } else {
            dispatchChain()
        }
        forwardGlobalPointerDragIfNeeded(type, payload)
    }

    fun setAttribute(name: String, value: String) {
        if (attributes[name] == value) return
        attributes[name] = value
        if (name.equals("tabindex", ignoreCase = true)) {
            value.toIntOrNull()?.let { tabIndex = it }
        }
        WebBrowserDomBridge.syncAttribute(this, name, value)
    }

    fun getAttribute(name: String): String? = attributes[name]

    fun removeAttribute(name: String) {
        attributes.remove(name)
        if (name.equals("tabindex", ignoreCase = true)) {
            tabIndex = 0
        }
        WebBrowserDomBridge.syncAttribute(this, name, null)
    }

    fun hasAttribute(name: String): Boolean = name in attributes

    fun appendChild(child: WebDomElement) {
        if (child.parent === this && children.lastOrNull() === child) return
        child.parent?.removeChild(child)
        child.parent = this
        children.add(child)
        WebBrowserDomBridge.appendChild(this, child)
    }

    fun insertChildAt(index: Int, child: WebDomElement) {
        if (child.parent === this) {
            if ((index < 0 || index >= children.size) && children.lastOrNull() === child) return
            if (index in children.indices && children[index] === child) return
        }
        child.parent?.removeChild(child)
        child.parent = this
        if (index < 0 || index >= children.size) {
            children.add(child)
            WebBrowserDomBridge.appendChild(this, child)
        } else {
            children.add(index, child)
            WebBrowserDomBridge.insertChildAt(this, index, child)
        }
    }

    fun removeChild(child: WebDomElement): Boolean {
        val removed = children.remove(child)
        if (removed) {
            child.parent = null
            WebBrowserDomBridge.removeChild(this, child)
        }
        return removed
    }

    fun clearChildren() {
        children.forEach { it.parent = null }
        children.clear()
        backingTextContent = ""
        backingInnerHTML = ""
        WebBrowserDomBridge.clearChildren(this)
    }

    fun remove() {
        parent?.removeChild(this)
    }

    fun addEventListener(type: String, listener: (Any?) -> Unit) {
        listeners.getOrPut(type) { mutableListOf() }.add(listener)
    }

    fun removeEventListener(type: String, listener: (Any?) -> Unit) {
        val list = listeners[type] ?: return
        list.remove(listener)
        if (list.isEmpty()) {
            listeners.remove(type)
        }
    }

    fun dispatchEvent(type: String, payload: Any? = null) {
        if (disabled && type in DISABLED_BLOCKED_EVENTS) return
        if (hasPointerEventsDisabled() && type in POINTER_BLOCKED_EVENTS) return
        val pe = payload as? com.nexustools.genericui.event.PointerEvent
        val px = pe?.x ?: Float.NaN
        val py = pe?.y ?: Float.NaN
        val targetDom = (payload as? WebDomElement) ?: this
        when (type) {
            "pointerdown", "mousedown" -> {
                if (interceptPopupPointerDown(px, py, targetDom)) return
            }
            "pointerup", "mouseup" -> {
                if (interceptPopupPointerUp(px, py, targetDom)) return
            }
            "click" -> {
                if (interceptPopupClick(px, py, targetDom)) return
            }
        }
        val effectivePayload = if (type == "click" && payload == null) this else payload
        val invokeListenersOnTarget: (WebDomElement) -> Unit = { target ->
            target.listeners[type]?.toList()?.forEach { it(effectivePayload) }
        }
        val dispatchChain: () -> Unit = {
            if (com.nexustools.genericui.event.EventPropagation.bubbles(type)) {
                var cur: WebDomElement? = this
                while (cur != null) {
                    if (!(cur.disabled && type in DISABLED_BLOCKED_EVENTS)) {
                        invokeListenersOnTarget(cur)
                        val stopped = (payload as? com.nexustools.genericui.event.PointerEvent)?.isPropagationStopped == true ||
                            (payload as? com.nexustools.genericui.event.WheelEvent)?.isPropagationStopped == true ||
                            (payload as? com.nexustools.genericui.event.KeyEvent)?.isPropagationStopped == true
                        if (stopped) break
                    }
                    cur = cur.parent
                }
            } else {
                invokeListenersOnTarget(this)
            }
        }
        if (type == "click") {
            com.nexustools.genericui.event.PopupMouseCaptureManager.withApprovedClickDispatch {
                dispatchChain()
            }
        } else {
            dispatchChain()
        }
        forwardGlobalPointerDragIfNeeded(type, payload)
    }

    private fun forwardGlobalPointerDragIfNeeded(type: String, payload: Any?) {
        val pe = payload as? com.nexustools.genericui.event.PointerEvent
        when (type) {
            "pointermove", "mousemove" -> {
                if (pe != null) {
                    dispatchHeadlessPointerCaptureMove(pe)
                    if (com.nexustools.genericui.event.PointerDragManager.isDragging) {
                        com.nexustools.genericui.event.PointerDragManager.notifyGlobalPointerMove(pe)
                    }
                }
            }
            "pointerup", "mouseup", "pointercancel" -> {
                dispatchHeadlessPointerCaptureUp(pe)
                if (com.nexustools.genericui.event.PointerDragManager.isDragging) {
                    if (pe != null) {
                        com.nexustools.genericui.event.PointerDragManager.notifyGlobalPointerUp(pe)
                    } else {
                        com.nexustools.genericui.event.PointerDragManager.notifyGlobalPointerUp()
                    }
                }
            }
        }
    }

    fun click() {
        if (!disabled) {
            if (!WebBrowserDomBridge.triggerClick(this)) {
                dispatchEvent("click")
            }
        }
    }

    /**
     * Simulates a mouse right-click (`contextmenu`) activation at viewport coordinates `(x, y)`.
     */
    fun simulateRightClick(x: Int = 0, y: Int = 0) {
        if (!disabled && "contextmenu" in listeners) {
            dispatchEvent("contextmenu", "$x,$y")
        }
    }

    /**
     * Simulates a mobile touch long-press gesture at viewport coordinates `(x, y)`.
     * Activates `"contextmenu"` when [durationMs] is at least [LONG_PRESS_THRESHOLD_MS] (500ms)
     * and touch movement stays within the 10px threshold.
     */
    fun simulateLongPress(
        x: Int = 0,
        y: Int = 0,
        durationMs: Int = LONG_PRESS_THRESHOLD_MS,
        moveDeltaX: Int = 0,
        moveDeltaY: Int = 0
    ): Boolean {
        if (disabled || "contextmenu" !in listeners) return false
        dispatchEvent("touchstart", "$x,$y")
        if (moveDeltaX != 0 || moveDeltaY != 0) {
            dispatchEvent("touchmove", "${x + moveDeltaX},${y + moveDeltaY}")
        }
        val movedTooFar = moveDeltaX * moveDeltaX + moveDeltaY * moveDeltaY > 100
        val triggered = !movedTooFar && durationMs >= LONG_PRESS_THRESHOLD_MS
        if (triggered) {
            dispatchEvent("contextmenu", "$x,$y")
        }
        dispatchEvent("touchend", "$x,$y")
        return triggered
    }

    fun toOuterHtml(indent: String = ""): String = buildString {
        val attrs = mutableListOf<String>()
        if (id.isNotEmpty()) {
            attrs.add("id=\"${escapeHtmlAttr(id)}\"")
        }
        val effectiveClasses = getEffectiveDomClassName()
        if (effectiveClasses.isNotEmpty()) {
            attrs.add("class=\"${escapeHtmlAttr(effectiveClasses)}\"")
        }
        if (backingStyle.isNotEmpty()) {
            val inlineCss = backingStyle.entries.joinToString("; ") { (k, v) ->
                if (isStyleImportant(k)) "$k: $v !important" else "$k: $v"
            }
            attrs.add("style=\"${escapeHtmlAttr(inlineCss)}\"")
        }
        for ((k, v) in attributes) {
            if (k != "id" && k != "class" && k != "style") {
                attrs.add("$k=\"${escapeHtmlAttr(v)}\"")
            }
        }
        if (disabled && !attributes.containsKey("disabled")) {
            attrs.add("disabled=\"disabled\"")
        }

        val attrSuffix = if (attrs.isEmpty()) "" else " " + attrs.joinToString(" ")
        append("$indent<$tagName$attrSuffix>")

        if (innerHTML.isNotEmpty()) {
            append(innerHTML)
        } else if (children.isNotEmpty()) {
            for (child in children) {
                append(child.toOuterHtml())
            }
        } else if (textContent.isNotEmpty()) {
            append(escapeHtmlText(textContent))
        }

        append("</$tagName>")
    }

    private fun escapeHtmlText(text: String): String =
        text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

    private fun escapeHtmlAttr(value: String): String =
        escapeHtmlText(value).replace("\"", "&quot;")

    companion object {
        const val LONG_PRESS_THRESHOLD_MS: Int = 500
        internal var anyIframeCreated: Boolean = false
        internal var activePopupHitTestDom: WebDomElement? = null
        internal var activePopupHitTestX: Int = 0
        internal var activePopupHitTestY: Int = 0

        internal inline fun forEachWhitespaceToken(raw: String, action: (String) -> Unit) {
            val len = raw.length
            var i = 0
            while (i < len) {
                while (i < len && raw[i] <= ' ') i++
                if (i >= len) break
                val start = i
                while (i < len && raw[i] > ' ') i++
                action(raw.substring(start, i))
            }
        }

        private fun resolveOwnerOrSelf(targetDom: WebDomElement?): Any? {
            var cur: WebDomElement? = targetDom
            while (cur != null) {
                val owner = cur.ownerNativeImpl
                if (owner != null) return owner
                cur = cur.parent
            }
            return targetDom
        }

        internal fun interceptPopupPointerDown(px: Float, py: Float, targetDom: WebDomElement?): Boolean {
            val checkX = if (px.isNaN()) 0f else px
            val checkY = if (py.isNaN()) 0f else py
            activePopupHitTestDom = targetDom
            activePopupHitTestX = checkX.toInt()
            activePopupHitTestY = checkY.toInt()
            return try {
                com.nexustools.genericui.event.PopupMouseCaptureManager.interceptPointerDown(
                    px,
                    py,
                    resolveOwnerOrSelf(targetDom)
                )
            } finally {
                activePopupHitTestDom = null
            }
        }

        internal fun interceptPopupPointerUp(px: Float, py: Float, targetDom: WebDomElement?): Boolean {
            val checkX = if (px.isNaN()) 0f else px
            val checkY = if (py.isNaN()) 0f else py
            activePopupHitTestDom = targetDom
            activePopupHitTestX = checkX.toInt()
            activePopupHitTestY = checkY.toInt()
            return try {
                com.nexustools.genericui.event.PopupMouseCaptureManager.interceptPointerUp(
                    px,
                    py,
                    resolveOwnerOrSelf(targetDom)
                )
            } finally {
                activePopupHitTestDom = null
            }
        }

        internal fun interceptPopupClick(px: Float, py: Float, targetDom: WebDomElement?): Boolean {
            val checkX = if (px.isNaN()) 0f else px
            val checkY = if (py.isNaN()) 0f else py
            activePopupHitTestDom = targetDom
            activePopupHitTestX = checkX.toInt()
            activePopupHitTestY = checkY.toInt()
            return try {
                com.nexustools.genericui.event.PopupMouseCaptureManager.interceptClick(
                    px,
                    py,
                    resolveOwnerOrSelf(targetDom)
                )
            } finally {
                activePopupHitTestDom = null
            }
        }

        private val INTERACTIVE_CLICK_TAGS = setOf(
            "button",
            "input",
            "select",
            "textarea",
            "a",
            "label",
            "option"
        )

        private val DISABLED_BLOCKED_EVENTS = setOf(
            "mouseenter",
            "mouseover",
            "focus",
            "pointerdown",
            "mousedown",
            "pointerup",
            "mouseup",
            "click",
            "dblclick",
            "contextmenu",
            "keydown",
            "keyup"
        )

        private val POINTER_BLOCKED_EVENTS = setOf(
            "mouseenter",
            "mouseover",
            "mouseleave",
            "pointerdown",
            "mousedown",
            "pointermove",
            "mousemove",
            "pointerup",
            "mouseup",
            "click",
            "dblclick",
            "contextmenu",
            "wheel"
        )
    }
}
