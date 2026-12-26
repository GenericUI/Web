package com.nexustools.genericui.web

import com.nexustools.genericui.event.PointerEvent
import com.nexustools.genericui.event.WheelEvent
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.expect
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webPointerAndWheelInputSuite: JestSuiteNode = jestSuite("WebPointerAndWheelInputTest") {

    describe("WebPointerAndWheelCoordinateAndModifierMapping") {

        it("buildsWheelEventWithElementLocalCoordinatesUnSwappedDeltasAndModifierFlags") {
            val ev = buildBrowserWheelEvent(
                clientX = 260f,
                clientY = 195f,
                rectLeft = 100f,
                rectTop = 45f,
                deltaX = -12.5f,
                deltaY = 48.0f,
                deltaZ = 2.0f,
                shiftKey = true,
                ctrlKey = true,
                altKey = false,
                metaKey = true
            )

            expect(ev.x).toEqual(160f)
            expect(ev.y).toEqual(150f)
            expect(ev.deltaX).toEqual(-12.5f)
            expect(ev.deltaY).toEqual(48.0f)
            expect(ev.deltaZ).toEqual(2.0f)
            expect(ev.shiftKey).toBe(true)
            expect(ev.ctrlKey).toBe(true)
            expect(ev.altKey).toBe(false)
            expect(ev.metaKey).toBe(true)
        }

        it("buildsPointerEventWithElementLocalXYScreenClientCoordsAndExtendedPointerFields") {
            val ev = buildBrowserPointerEvent(
                clientX = 320f,
                clientY = 240f,
                rectLeft = 120f,
                rectTop = 80f,
                button = 2,
                buttonsMask = 2,
                pressure = 0.85f,
                pointerId = 7,
                isPrimary = false,
                shiftKey = false,
                ctrlKey = true,
                altKey = true,
                metaKey = false,
                clickCount = 2
            )

            expect(ev.x).toEqual(200f)
            expect(ev.y).toEqual(160f)
            expect(ev.screenX).toEqual(320f)
            expect(ev.screenY).toEqual(240f)
            expect(ev.button).toEqual(2)
            expect(ev.buttonsMask).toEqual(2)
            expect(ev.pressure).toEqual(0.85f)
            expect(ev.pointerId).toEqual(7)
            expect(ev.isPrimary).toBe(false)
            expect(ev.shiftKey).toBe(false)
            expect(ev.ctrlKey).toBe(true)
            expect(ev.altKey).toBe(true)
            expect(ev.metaKey).toBe(false)
            expect(ev.clickCount).toEqual(2)

            // clickCount clamps non-positive values (e.g. DOM detail = 0 on pointermove) to 1
            val moveEv = buildBrowserPointerEvent(
                clientX = 50f,
                clientY = 60f,
                pressure = 0f,
                pointerId = 3,
                isPrimary = true,
                clickCount = 0
            )
            expect(moveEv.x).toEqual(50f)
            expect(moveEv.y).toEqual(60f)
            expect(moveEv.screenX).toEqual(50f)
            expect(moveEv.screenY).toEqual(60f)
            expect(moveEv.pressure).toEqual(0f)
            expect(moveEv.pointerId).toEqual(3)
            expect(moveEv.isPrimary).toBe(true)
            expect(moveEv.clickCount).toEqual(1)
        }

        it("forwardsWheelAndMultiPointerEventsThroughWebBaseNativeImplAndRespectsStopPropagation") {
            val parent = WebContainerImpl()
            val child = WebBaseNativeImpl(tagName = "canvas")
            parent.addChildNative(child, -1)

            val wheelLog = mutableListOf<WheelEvent>()
            val parentWheelLog = mutableListOf<WheelEvent>()
            child.setOnWheel { ev ->
                wheelLog += ev
                ev.stopPropagation()
            }
            parent.setOnWheel { ev ->
                parentWheelLog += ev
            }

            val wheel = buildBrowserWheelEvent(
                clientX = 140f,
                clientY = 90f,
                rectLeft = 40f,
                rectTop = 30f,
                deltaX = 8f,
                deltaY = -24f,
                ctrlKey = true
            )
            child.nativeWidget.dispatchFromBrowser("wheel", wheel)
            expect(wheelLog.size).toEqual(1)
            expect(parentWheelLog.size).toEqual(0)
            expect(wheelLog[0].x).toEqual(100f)
            expect(wheelLog[0].y).toEqual(60f)
            expect(wheelLog[0].deltaX).toEqual(8f)
            expect(wheelLog[0].deltaY).toEqual(-24f)
            expect(wheelLog[0].ctrlKey).toBe(true)

            val pointerLog = mutableListOf<PointerEvent>()
            child.setOnPointerDown { pointerLog += it }
            child.setOnPointerMove { pointerLog += it }
            child.setOnPointerUp { pointerLog += it }

            val pDown = buildBrowserPointerEvent(
                clientX = 55f,
                clientY = 75f,
                rectLeft = 10f,
                rectTop = 15f,
                buttonsMask = 1,
                pressure = 0.7f,
                pointerId = 4,
                isPrimary = false,
                clickCount = 2
            )
            val pMove = buildBrowserPointerEvent(
                clientX = 65f,
                clientY = 85f,
                rectLeft = 10f,
                rectTop = 15f,
                buttonsMask = 1,
                pressure = 0.8f,
                pointerId = 4,
                isPrimary = false,
                clickCount = 1
            )
            val pUp = buildBrowserPointerEvent(
                clientX = 65f,
                clientY = 85f,
                rectLeft = 10f,
                rectTop = 15f,
                buttonsMask = 0,
                pressure = 0f,
                pointerId = 4,
                isPrimary = false,
                clickCount = 1
            )
            child.nativeWidget.dispatchFromBrowser("pointerdown", pDown)
            child.nativeWidget.dispatchFromBrowser("pointermove", pMove)
            child.nativeWidget.dispatchFromBrowser("pointerup", pUp)

            expect(pointerLog.size).toEqual(3)
            expect(pointerLog[0].x).toEqual(45f)
            expect(pointerLog[0].y).toEqual(60f)
            expect(pointerLog[0].screenX).toEqual(55f)
            expect(pointerLog[0].screenY).toEqual(75f)
            expect(pointerLog[0].pointerId).toEqual(4)
            expect(pointerLog[0].isPrimary).toBe(false)
            expect(pointerLog[0].pressure).toEqual(0.7f)
            expect(pointerLog[0].clickCount).toEqual(2)
            expect(pointerLog[1].pointerId).toEqual(4)
            expect(pointerLog[1].pressure).toEqual(0.8f)
            expect(pointerLog[2].buttonsMask).toEqual(0)

            parent.dispose()
        }
    }
}
