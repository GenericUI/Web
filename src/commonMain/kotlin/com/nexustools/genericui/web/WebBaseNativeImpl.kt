package com.nexustools.genericui.web

import com.nexustools.genericui.core.NativeImpl
import com.nexustools.genericui.enums.bootstrap.*
import com.nexustools.genericui.event.KeyEvent
import com.nexustools.genericui.event.PointerEvent
import com.nexustools.genericui.event.WheelEvent
import com.nexustools.genericui.geometry.Rect
import com.nexustools.genericui.style.bootstrap.ComponentBootstrap
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.mapper.BootstrapClassMapper
import com.nexustools.genericui.style.mapper.BootstrapStyleSnapshot
import com.nexustools.genericui.style.transition.CssTransitionSpec
import com.nexustools.genericui.web.style.WebCssStyleTranslator
import com.nexustools.genericui.web.style.WebCssValueSerializer

/**
 * Base [NativeImpl] for the `:web` backend.
 *
 * Per the dual-mode styling architecture:
 * - Applies user-added CSS classes strictly to [nativeWidget]'s `classList` (`setClass`, `getClass`, `getClasses`, `addClass`, `removeClass`, `hasClass`).
 * - Applies Bootstrap Enum classes (`ComponentBootstrap`, `setType`, `setSize`, etc.) to [nativeWidget]'s
 *   `enumClasses` (`setEnumClasses`) via [BootstrapClassMapper], keeping them 100% invisible to `getClasses()` / `hasClass()`.
 */
open class WebBaseNativeImpl(
    tagName: String = "div",
    override val componentClassPrefix: String = ""
) : NativeImpl<WebDomElement> {

    override val nativeWidget: WebDomElement = WebDomElement(tagName)

    protected var styleSnapshot: BootstrapStyleSnapshot =
        BootstrapStyleSnapshot(componentPrefix = componentClassPrefix)
    private var bootstrapState: ComponentBootstrap? = null

    private var visibleFlag: Boolean = true
    private var enabledFlag: Boolean = true
    private var focusableState: Boolean = true
    private var hoveredStateFlag: Boolean = false
    private var focusedStateFlag: Boolean = false
    private var activePressedStateFlag: Boolean = false
    private var tooltipValue: String? = null
    private var nextTransitionToken: Int = 0
    private val activeTransitionTokens = linkedMapOf<String, Int>()

    override var isDisposed: Boolean = false
        protected set

    private var onClickCallback: (() -> Unit)? = null
    private var onDoubleClickCallback: (() -> Unit)? = null
    private var onContextMenuCallback: ((PointerEvent) -> Unit)? = null
    private var onPointerDownCallback: ((PointerEvent) -> Unit)? = null
    private var onPointerMoveCallback: ((PointerEvent) -> Unit)? = null
    private var onPointerUpCallback: ((PointerEvent) -> Unit)? = null
    private var onPointerEnterCallback: ((PointerEvent) -> Unit)? = null
    private var onPointerLeaveCallback: ((PointerEvent) -> Unit)? = null
    private var onWheelCallback: ((WheelEvent) -> Unit)? = null
    private var onKeyDownCallback: ((KeyEvent) -> Unit)? = null
    private var onKeyUpCallback: ((KeyEvent) -> Unit)? = null
    private var onLayoutSizeChangedCallback: ((widthDp: Int, heightDp: Int) -> Unit)? = null

    private val contextMenuDomListener: (Any?) -> Unit = { ev ->
        val pe = when (ev) {
            is PointerEvent -> ev
            is String -> {
                val parts = ev.split(",")
                val px = parts.getOrNull(0)?.trim()?.toFloatOrNull() ?: 0f
                val py = parts.getOrNull(1)?.trim()?.toFloatOrNull() ?: 0f
                PointerEvent(x = px, y = py, button = 2)
            }
            else -> PointerEvent(0f, 0f, button = 2)
        }
        onContextMenuCallback?.invoke(pe)
    }

    init {
        nativeWidget.ownerNativeImpl = this
        syncBootstrapClasses()
        nativeWidget.addEventListener("click") { onClickCallback?.invoke() }
        nativeWidget.addEventListener("dblclick") { onDoubleClickCallback?.invoke() }
        nativeWidget.addEventListener("pointerdown") { ev ->
            val pe = (ev as? PointerEvent) ?: PointerEvent(0f, 0f)
            onPointerDownCallback?.invoke(pe)
        }
        nativeWidget.addEventListener("pointermove") { ev ->
            val pe = (ev as? PointerEvent) ?: PointerEvent(0f, 0f)
            onPointerMoveCallback?.invoke(pe)
        }
        nativeWidget.addEventListener("pointerup") { ev ->
            val pe = (ev as? PointerEvent) ?: PointerEvent(0f, 0f)
            onPointerUpCallback?.invoke(pe)
        }
        nativeWidget.addEventListener("mouseenter") { ev ->
            val pe = (ev as? PointerEvent) ?: PointerEvent(0f, 0f)
            onPointerEnterCallback?.invoke(pe)
        }
        nativeWidget.addEventListener("mouseleave") { ev ->
            val pe = (ev as? PointerEvent) ?: PointerEvent(0f, 0f)
            onPointerLeaveCallback?.invoke(pe)
        }
        nativeWidget.addEventListener("wheel") { ev ->
            val we = (ev as? WheelEvent) ?: WheelEvent(0f, 0f, 0f, 0f)
            onWheelCallback?.invoke(we)
        }
        nativeWidget.addEventListener("focus") {
            if (!enabledFlag || !isEffectivelyFocusableInDom()) {
                focusedStateFlag = false
                val focusTarget = resolveFocusTargetElement()
                WebBrowserDomBridge.blurDomElement(nativeWidget)
                if (focusTarget !== nativeWidget) {
                    WebBrowserDomBridge.blurDomElement(focusTarget)
                }
            }
        }
        nativeWidget.addEventListener("keydown") { ev ->
            val ke = (ev as? KeyEvent) ?: KeyEvent("")
            onKeyDownCallback?.invoke(ke)
        }
        nativeWidget.addEventListener("keyup") { ev ->
            val ke = (ev as? KeyEvent) ?: KeyEvent("")
            onKeyUpCallback?.invoke(ke)
        }
    }

    protected fun syncBootstrapClasses() {
        val enumClasses = linkedSetOf<String>()
        val prefix = componentClassPrefix.trim()
        if (prefix.isNotEmpty() && prefix != "btn") {
            WebDomElement.forEachWhitespaceToken(prefix) { enumClasses.add(it) }
        }
        val normalizedSnapshot = styleSnapshot.copy(type = styleSnapshot.type?.takeIf { it != BootstrapType.NONE })
        enumClasses.addAll(BootstrapClassMapper.toEnumClassSet(normalizedSnapshot))
        enumClasses.removeAll { it.endsWith("-") }
        if (!visibleFlag) {
            enumClasses.removeAll(
                setOf(
                    "d-flex",
                    "d-inline-flex",
                    "d-block",
                    "d-inline-block",
                    "d-grid",
                    "d-inline",
                    "d-table",
                    "d-table-row",
                    "d-table-cell"
                )
            )
            enumClasses.add("d-none")
        }
        if (!enabledFlag) {
            enumClasses.add("disabled")
        }
        nativeWidget.setEnumClasses(enumClasses)
    }

    protected fun currentSnapshot(): BootstrapStyleSnapshot =
        styleSnapshot.copy(customClasses = nativeWidget.classList.toSet())

    protected fun applySnapshot(snapshot: BootstrapStyleSnapshot) {
        styleSnapshot = snapshot.copy(componentPrefix = componentClassPrefix)
        syncBootstrapClasses()
    }

    override fun applyComponentBootstrap(bootstrap: ComponentBootstrap) {
        bootstrapState = bootstrap
        styleSnapshot = bootstrap.applyToSnapshot(styleSnapshot)
        syncBootstrapClasses()
    }

    override fun setClass(className: String) {
        nativeWidget.setClassName(className)
    }

    override fun getClass(): String = nativeWidget.className

    override fun getClasses(): Set<String> = nativeWidget.classList.toSet()

    override fun addClass(className: String) {
        nativeWidget.addClass(className)
    }

    override fun removeClass(className: String) {
        nativeWidget.removeClass(className)
    }

    override fun hasClass(className: String): Boolean =
        nativeWidget.hasClass(className)

    private val appliedComputedStyleKeys = mutableSetOf<String>()
    private val appliedComponentStyleKeys = mutableSetOf<String>()
    private val appliedComponentStyleProps = linkedMapOf<String, Pair<String, Boolean>>()
    private var savedDisplayWhenVisible: Pair<String, Boolean>? = null

    protected fun hasExplicitStyleProperty(property: String): Boolean {
        val key = property.trim().lowercase()
        return key in appliedComponentStyleKeys || key in appliedComputedStyleKeys
    }

    internal fun restoreExplicitComponentStyleProperty(property: String): Boolean {
        val key = property.trim().lowercase()
        val saved = appliedComponentStyleProps[key] ?: return false
        nativeWidget.setStyle(key, saved.first, saved.second)
        return true
    }

    private fun setComputedStyleProp(key: String, value: String, important: Boolean = false) {
        appliedComputedStyleKeys.add(key)
        if (key == "display" && value != "none") {
            savedDisplayWhenVisible = value to important
        }
        nativeWidget.setStyle(key, value, important)
    }

    override fun setVisible(visible: Boolean) {
        visibleFlag = visible
        if (visible) {
            val savedDisplay = savedDisplayWhenVisible
            if (savedDisplay != null && ("display" in appliedComponentStyleKeys || "display" in appliedComputedStyleKeys)) {
                nativeWidget.setStyle("display", savedDisplay.first, savedDisplay.second)
            } else if ("display" !in appliedComponentStyleKeys && "display" !in appliedComputedStyleKeys) {
                nativeWidget.setStyle("display", null, false)
            }
        } else {
            nativeWidget.setStyle("display", "none", true)
        }
        syncBootstrapClasses()
    }

    override fun isVisible(): Boolean = visibleFlag

    override fun setEnabled(enabled: Boolean) {
        enabledFlag = enabled
        nativeWidget.disabled = !enabled
        if (!enabled) {
            hoveredStateFlag = false
            focusedStateFlag = false
            activePressedStateFlag = false
            nativeWidget.setAttribute("aria-disabled", "true")
        } else {
            nativeWidget.removeAttribute("aria-disabled")
        }
        syncBootstrapClasses()
    }

    override fun isEnabled(): Boolean = enabledFlag

    protected open fun resolveFocusTargetElement(): WebDomElement = nativeWidget

    internal fun isEffectivelyFocusableInDom(): Boolean {
        if (!focusableState) return false
        var cur: WebDomElement? = nativeWidget
        while (cur != null) {
            if (cur.hasAttribute("inert")) return false
            val owner = cur.ownerNativeImpl as? WebBaseNativeImpl
            if (owner != null && !owner.isFocusable()) return false
            cur = cur.parent
        }
        return true
    }

    protected fun applyElementTabIndex(el: WebDomElement, focusable: Boolean) {
        if (!focusable) {
            el.setAttribute("tabindex", "-1")
            el.tabIndex = -1
        } else {
            if (el.hasAttribute("tabindex")) {
                el.removeAttribute("tabindex")
            }
            el.tabIndex = 0
        }
    }

    protected fun syncUnownedFocusableDescendants(root: WebDomElement, focusable: Boolean) {
        for (child in root.children) {
            if (child.ownerNativeImpl != null) continue
            val tag = child.tagName.lowercase()
            val isNativelyFocusableTag = tag == "button" ||
                tag == "input" ||
                tag == "select" ||
                tag == "textarea" ||
                (tag == "a" && child.hasAttribute("href"))
            if (isNativelyFocusableTag) {
                applyElementTabIndex(child, focusable)
                if (!focusable) {
                    WebBrowserDomBridge.blurDomElement(child)
                }
            }
            syncUnownedFocusableDescendants(child, focusable)
        }
    }

    override fun setFocusable(focusable: Boolean) {
        val wasFocused = focusedStateFlag || isFocusedState()
        focusableState = focusable
        val focusTarget = resolveFocusTargetElement()
        applyElementTabIndex(focusTarget, focusable)
        syncUnownedFocusableDescendants(nativeWidget, focusable)
        if (!focusable) {
            if (wasFocused) {
                setFocusedState(false)
            } else {
                focusedStateFlag = false
            }
            WebBrowserDomBridge.blurDomElement(focusTarget)
        }
    }

    override fun isFocusable(): Boolean = focusableState

    override fun setHoveredState(hovered: Boolean) {
        hoveredStateFlag = if (!enabledFlag) false else hovered
    }

    override fun isHoveredState(): Boolean = if (!enabledFlag) false else hoveredStateFlag

    override fun setFocusedState(focused: Boolean) {
        val coerced = if (!enabledFlag || !isEffectivelyFocusableInDom()) false else focused
        focusedStateFlag = coerced
        val focusTarget = resolveFocusTargetElement()
        if (coerced) {
            WebBrowserDomBridge.focusDomElement(focusTarget)
        } else {
            WebBrowserDomBridge.blurDomElement(focusTarget)
        }
    }

    override fun isFocusedState(): Boolean =
        if (!enabledFlag || !isEffectivelyFocusableInDom()) false else focusedStateFlag

    override fun setActivePressedState(active: Boolean) {
        activePressedStateFlag = if (!enabledFlag) false else active
    }

    override fun isActivePressedState(): Boolean = if (!enabledFlag) false else activePressedStateFlag

    override fun setTooltipText(tooltip: String?) {
        tooltipValue = tooltip
        if (tooltip != null) {
            nativeWidget.setAttribute("title", tooltip)
        } else {
            nativeWidget.removeAttribute("title")
        }
    }

    override fun getTooltipText(): String? = tooltipValue

    override fun setAttribute(name: String, value: String?) {
        if (name == "id") {
            val normalized = value?.takeIf { it.isNotBlank() }
            if (normalized != null) {
                nativeWidget.id = normalized
                nativeWidget.setAttribute("id", normalized)
            } else {
                nativeWidget.id = ""
                nativeWidget.removeAttribute("id")
            }
            return
        }
        if (value != null) {
            nativeWidget.setAttribute(name, value)
        } else {
            nativeWidget.removeAttribute(name)
        }
    }

    override fun getBounds(): Rect {
        val hitTestDom = WebDomElement.activePopupHitTestDom
        if (hitTestDom != null) {
            return if (nativeWidget.containsDomElement(hitTestDom)) {
                Rect(WebDomElement.activePopupHitTestX, WebDomElement.activePopupHitTestY, 1, 1)
            } else {
                Rect(WebDomElement.activePopupHitTestX + 100000, WebDomElement.activePopupHitTestY + 100000, 0, 0)
            }
        }
        return Rect(
            nativeWidget.offsetLeft,
            nativeWidget.offsetTop,
            nativeWidget.clientWidth,
            nativeWidget.clientHeight
        )
    }

    override fun applyComponentStyle(style: ComponentStyle) {
        lastComponentStyle = style
        val newProps = WebCssStyleTranslator.toInlineCssDeclarations(ComputedStyle.EMPTY, style)
        val removedKeys = appliedComponentStyleKeys.filter { it !in newProps }
        for (oldKey in removedKeys) {
            appliedComponentStyleKeys.remove(oldKey)
            appliedComponentStyleProps.remove(oldKey)
            appliedComputedStyleKeys.remove(oldKey)
            if (oldKey == "display") {
                savedDisplayWhenVisible = null
            }
            nativeWidget.setStyle(oldKey, null, false)
        }
        for ((prop, pair) in newProps) {
            if (appliedComponentStyleProps[prop] == pair) continue
            val (value, isImp) = pair
            appliedComponentStyleKeys.add(prop)
            appliedComponentStyleProps[prop] = pair
            if (prop == "display" && value != "none") {
                savedDisplayWhenVisible = pair
            }
            nativeWidget.setStyle(prop, value, isImp)
        }
        val aspect = style.aspectRatio?.numericRatio
        if (aspect != null && aspect > 0f && (nativeWidget.tagName == "genericui:aspectratiocontainer" || nativeWidget.hasClass("ratio") || "ratio" in nativeWidget.enumClasses)) {
            val scaled = ((1f / aspect) * 10000f).let { kotlin.math.round(it).toInt() }
            val percentStr = if (scaled % 100 == 0) "${scaled / 100}%" else "${scaled / 100f}%"
            nativeWidget.setStyle("--bs-aspect-ratio", percentStr, false)
        }
        if (!visibleFlag) {
            nativeWidget.setStyle("display", "none", true)
        }
    }

    protected var lastComponentStyle: ComponentStyle? = null
    protected var lastComputedStyle: ComputedStyle = ComputedStyle()

    override fun applyComputedStyle(style: ComputedStyle) {
        lastComputedStyle = style
        // On :web, all stylesheets (genericui.css, bootstrap.min.css, application .css) are mounted
        // in <head> by WebStyleSheetManager and evaluated natively by the browser (including @media
        // queries, :hover/:focus pseudo-classes, and [data-bs-theme]). Do not stamp ComputedStyle
        // declarations as inline style="..." attributes on DOM elements.
        if (appliedComputedStyleKeys.isNotEmpty()) {
            val removedKeys = appliedComputedStyleKeys.filter { it !in appliedComponentStyleKeys }
            for (oldKey in removedKeys) {
                appliedComputedStyleKeys.remove(oldKey)
                if (oldKey == "display") {
                    savedDisplayWhenVisible = null
                }
                nativeWidget.setStyle(oldKey, null, false)
            }
            appliedComputedStyleKeys.clear()
        }

        if (!visibleFlag) {
            nativeWidget.setStyle("display", "none", true)
        }
    }

    override fun supportsNativeTransitions(): Boolean = true

    override fun configureNativeTransitions(specs: List<CssTransitionSpec>) {
        if (specs.isEmpty()) {
            nativeWidget.setStyle("transition", null, false)
        } else {
            nativeWidget.setStyle("transition", WebCssValueSerializer.serializeTransitionList(specs), false)
        }
    }

    override fun runNativeTransition(
        property: String,
        fromValue: String?,
        toValue: String,
        spec: CssTransitionSpec,
        onComplete: () -> Unit
    ): Boolean {
        if (isDisposed || !WebBrowserDomBridge.isBrowserEnvironment || nativeWidget.nativeBrowserPeer == null) {
            return false
        }
        val normProp = property.trim().lowercase()
        if (normProp.isEmpty()) return false
        val durationMs = spec.durationMs.toInt().coerceAtLeast(0)
        val delayMs = spec.delayMs.toInt().coerceAtLeast(0)
        val timingCss = WebCssValueSerializer.serializeTimingFunction(spec.timingFunction)

        val token = ++nextTransitionToken
        activeTransitionTokens[normProp] = token

        val started = WebBrowserDomBridge.animateElementProperty(
            element = nativeWidget,
            property = normProp,
            fromValue = fromValue,
            toValue = toValue,
            durationMs = durationMs,
            delayMs = delayMs,
            timingCss = timingCss,
            onComplete = { committed ->
                val isCurrent = activeTransitionTokens[normProp] == token
                if (isCurrent) {
                    activeTransitionTokens.remove(normProp)
                    if (committed) {
                        if (normProp == "opacity") {
                            val explicitOpacity = appliedComponentStyleProps["opacity"]
                            if (explicitOpacity != null) {
                                nativeWidget.setStyle("opacity", explicitOpacity.first, explicitOpacity.second)
                            } else {
                                nativeWidget.setStyle("opacity", toValue, false)
                            }
                        } else {
                            nativeWidget.setStyle(normProp, toValue, false)
                        }
                    }
                }
                onComplete()
            }
        )
        if (!started) {
            if (activeTransitionTokens[normProp] == token) {
                activeTransitionTokens.remove(normProp)
            }
            return false
        }
        return true
    }

    override fun scheduleDelayed(delayMs: Int, action: () -> Unit): Boolean =
        WebBrowserDomBridge.scheduleTimeout(delayMs, action)

    override fun setOnClick(listener: (() -> Unit)?) { onClickCallback = listener }
    internal open fun hasClickListener(): Boolean = onClickCallback != null
    override fun setOnDoubleClick(listener: (() -> Unit)?) { onDoubleClickCallback = listener }
    override fun setOnContextMenu(listener: ((PointerEvent) -> Unit)?) {
        onContextMenuCallback = listener
        nativeWidget.removeEventListener("contextmenu", contextMenuDomListener)
        if (listener != null) {
            nativeWidget.setAttribute("data-has-context-menu", "true")
            nativeWidget.addEventListener("contextmenu", contextMenuDomListener)
        } else {
            nativeWidget.removeAttribute("data-has-context-menu")
        }
    }
    override fun setOnPointerDown(listener: ((PointerEvent) -> Unit)?) { onPointerDownCallback = listener }
    internal fun hasPointerDownListener(): Boolean = onPointerDownCallback != null
    override fun setOnPointerMove(listener: ((PointerEvent) -> Unit)?) { onPointerMoveCallback = listener }
    override fun setOnPointerUp(listener: ((PointerEvent) -> Unit)?) { onPointerUpCallback = listener }
    override fun setOnPointerEnter(listener: ((PointerEvent) -> Unit)?) { onPointerEnterCallback = listener }
    override fun setOnPointerLeave(listener: ((PointerEvent) -> Unit)?) { onPointerLeaveCallback = listener }
    override fun setOnWheel(listener: ((WheelEvent) -> Unit)?) { onWheelCallback = listener }
    override fun setOnKeyDown(listener: ((KeyEvent) -> Unit)?) { onKeyDownCallback = listener }
    internal fun hasKeyDownListener(): Boolean = onKeyDownCallback != null
    override fun setOnKeyUp(listener: ((KeyEvent) -> Unit)?) { onKeyUpCallback = listener }
    internal fun hasKeyUpListener(): Boolean = onKeyUpCallback != null

    override fun setOnLayoutSizeChanged(listener: ((widthDp: Int, heightDp: Int) -> Unit)?) {
        onLayoutSizeChangedCallback = listener
        WebBrowserDomBridge.observeElementLayoutSize(nativeWidget, listener)
    }

    override fun dispose() {
        if (isDisposed) return
        isDisposed = true
        activeTransitionTokens.clear()
        onLayoutSizeChangedCallback = null
        WebBrowserDomBridge.observeElementLayoutSize(nativeWidget, null)
        WebBrowserDomBridge.cancelAllElementPropertyAnimations(nativeWidget)
        nativeWidget.remove()
    }
}
