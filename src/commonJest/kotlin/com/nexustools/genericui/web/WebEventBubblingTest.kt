package com.nexustools.genericui.web

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.layout.styled.StyledContainer
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.event.InputFocusManager
import com.nexustools.genericui.event.KeyEvent
import com.nexustools.genericui.event.PointerEvent
import com.nexustools.genericui.event.PopupMouseCaptureManager
import com.nexustools.genericui.event.WheelEvent
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webEventBubblingSuite: JestSuiteNode = jestSuite("WebEventBubblingTest") {

    it("headlessWebDomElementBubblesInputEventsInChildToParentOrderAndRespectsStopPropagation") {
        PopupMouseCaptureManager.clear()
        InputFocusManager.reset()

        val grandparent = WebDomElement("div")
        val parent = WebDomElement("div")
        val child = WebDomElement("button")
        grandparent.appendChild(parent)
        parent.appendChild(child)

        val bubblingTypes = listOf(
            "pointerdown",
            "pointermove",
            "pointerup",
            "click",
            "dblclick",
            "contextmenu",
            "wheel",
            "keydown",
            "keyup"
        )

        for (eventType in bubblingTypes) {
            val order = mutableListOf<String>()
            val cListener: (Any?) -> Unit = { order.add("child:$eventType") }
            val pListener: (Any?) -> Unit = { order.add("parent:$eventType") }
            val gListener: (Any?) -> Unit = { order.add("grandparent:$eventType") }

            child.addEventListener(eventType, cListener)
            parent.addEventListener(eventType, pListener)
            grandparent.addEventListener(eventType, gListener)

            val payload: Any? = when (eventType) {
                "pointerdown", "pointermove", "pointerup", "contextmenu" -> PointerEvent(x = 12f, y = 24f)
                "wheel" -> WheelEvent(x = 12f, y = 24f, deltaX = 0f, deltaY = 10f)
                "keydown", "keyup" -> KeyEvent(key = "Enter", code = "Enter")
                else -> null
            }

            child.dispatchEvent(eventType, payload)
            expect(order).toEqual(listOf("child:$eventType", "parent:$eventType", "grandparent:$eventType"))

            child.removeEventListener(eventType, cListener)
            parent.removeEventListener(eventType, pListener)
            grandparent.removeEventListener(eventType, gListener)
        }

        // Verify stopPropagation() halts WebDomElement bubbling
        val stoppedLog = mutableListOf<String>()
        val cStop: (Any?) -> Unit = { stoppedLog.add("child:down") }
        val pStop: (Any?) -> Unit = { ev ->
            stoppedLog.add("parent:down:stop")
            (ev as? PointerEvent)?.stopPropagation()
        }
        val gStop: (Any?) -> Unit = { stoppedLog.add("grandparent:down") }
        child.addEventListener("pointerdown", cStop)
        parent.addEventListener("pointerdown", pStop)
        grandparent.addEventListener("pointerdown", gStop)
        val pe = PointerEvent(x = 5f, y = 6f)
        child.dispatchEvent("pointerdown", pe)
        expect(pe.isPropagationStopped).toBe(true)
        expect(stoppedLog).toEqual(listOf("child:down", "parent:down:stop"))
    }

    it("nonBubblingDomEventsDoNotBubbleAndPointerEventsNoneAncestorReceivesBubbledChildEvents") {
        val prevFactory = GenericUI.activeFactory
        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        factory.createApplication()
        PopupMouseCaptureManager.clear()
        InputFocusManager.reset()

        val window = Window("Web Non-Bubbling Test")
        try {
            val parent = StyledContainer()
            val child = Button("Interactive")
            parent.addChild(child)
            window.setContent(parent)
            window.show(factory)

            val log = mutableListOf<String>()
            parent.onPointerEnter = { log.add("parent:enter") }
            child.onPointerEnter = { log.add("child:enter") }
            parent.onPointerLeave = { log.add("parent:leave") }
            child.onPointerLeave = { log.add("child:leave") }
            parent.onClick = { log.add("parent:click") }
            child.onClick = { log.add("child:click") }

            val parentDom = (parent.nativeImpl as WebBaseNativeImpl).nativeWidget
            val childDom = (child.nativeImpl as WebBaseNativeImpl).nativeWidget
            parentDom.addEventListener("pointerenter") { log.add("parent:pointerenter") }
            childDom.addEventListener("pointerenter") { log.add("child:pointerenter") }
            parentDom.addEventListener("pointerleave") { log.add("parent:pointerleave") }
            childDom.addEventListener("pointerleave") { log.add("child:pointerleave") }
            parentDom.addEventListener("focus") { log.add("parent:focus") }
            childDom.addEventListener("focus") { log.add("child:focus") }
            parentDom.addEventListener("blur") { log.add("parent:blur") }
            childDom.addEventListener("blur") { log.add("child:blur") }

            childDom.dispatchEvent("mouseenter", PointerEvent())
            childDom.dispatchEvent("mouseleave", PointerEvent())
            childDom.dispatchEvent("pointerenter", PointerEvent())
            childDom.dispatchEvent("pointerleave", PointerEvent())
            childDom.dispatchEvent("focus")
            childDom.dispatchEvent("blur")

            expect(log).toEqual(
                listOf(
                    "child:enter",
                    "child:leave",
                    "child:pointerenter",
                    "child:pointerleave",
                    "child:focus",
                    "child:blur"
                )
            )

            // Ancestor with pointer-events: none still receives bubbled events from pointer-events: auto child
            log.clear()
            parentDom.setStyle("pointer-events", "none")
            childDom.setStyle("pointer-events", "auto")

            childDom.dispatchEvent("click")
            expect(log).toEqual(listOf("child:click", "parent:click"))

            // Direct click on pointer-events: none element itself is still blocked
            log.clear()
            parentDom.dispatchEvent("click")
            expect(log).toEqual(emptyList<String>())
        } finally {
            window.dispose()
            PopupMouseCaptureManager.clear()
            InputFocusManager.reset()
            GenericUI.activeFactory = prevFactory
        }
    }

    it("clickingChildInsideModalDialogBubblesWithoutDismissingModal") {
        val prevFactory = GenericUI.activeFactory
        val factory = WebNativeFactory()
        GenericUI.activeFactory = factory
        factory.createApplication()
        PopupMouseCaptureManager.clear()
        InputFocusManager.reset()

        try {
            val dialog = factory.createDialogWindow() as WebDialogWindowImpl
            dialog.setModal(true)
            var closedCount = 0
            dialog.setOnDialogClosed { closedCount++ }
            dialog.showDialog(null)
            expect(dialog.isVisible()).toBe(true)

            val childBtn = factory.createButton() as WebButtonImpl
            var childClicks = 0
            childBtn.setOnClick { childClicks++ }
            dialog.modalBody.appendChild(childBtn.nativeWidget)

            // Headless click on child inside modalBody bubbles up with childBtn.nativeWidget as targetDom
            childBtn.nativeWidget.dispatchEvent("click")
            expect(childClicks).toEqual(1)
            expect(dialog.isVisible()).toBe(true)
            expect(closedCount).toEqual(0)

            // Clicking the modal backdrop itself still dismisses the dialog
            dialog.nativeWidget.dispatchEvent("click")
            expect(dialog.isVisible()).toBe(false)
            expect(closedCount).toEqual(1)
        } finally {
            PopupMouseCaptureManager.clear()
            InputFocusManager.reset()
            GenericUI.activeFactory = prevFactory
        }
    }
}
