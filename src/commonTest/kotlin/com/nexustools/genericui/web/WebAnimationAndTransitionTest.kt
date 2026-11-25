package com.nexustools.genericui.web

import com.nexustools.genericui.animation.AnimationSpec
import com.nexustools.genericui.animation.Animator
import com.nexustools.genericui.component.layout.Container
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.core.NativeFactory
import com.nexustools.genericui.style.transition.CssTimingFunction
import com.nexustools.genericui.style.transition.CssTransitionSpec
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WebAnimationAndTransitionTest {

    private var savedActiveFactory: NativeFactory? = null

    @BeforeTest
    fun setUp() {
        savedActiveFactory = GenericUI.activeFactory
        Animator.cancelAllAnimations()
    }

    @AfterTest
    fun tearDown() {
        Animator.cancelAllAnimations()
        GenericUI.activeFactory = savedActiveFactory
    }

    @Test
    fun webNativeFactoryProvidesWebAnimationNativeImplWithRefreshRateEstimationAndRafLifecycle() {
        val factory = WebNativeFactory()
        val scheduler = factory.createAnimationScheduler()
        assertTrue(scheduler is WebAnimationNativeImpl)
        assertEquals(60.0, scheduler.getRefreshRateHz())
        assertFalse(scheduler.isRafScheduled)

        val updates = mutableListOf<Float>()
        var done = false
        val handle = scheduler.startAnimation(
            spec = AnimationSpec(durationMs = 100, timingFunction = CssTimingFunction.LINEAR),
            onUpdate = { p -> updates.add(p) },
            onComplete = { cancelled -> done = !cancelled }
        )
        assertTrue(handle.isRunning)

        // Simulate 120Hz VBlank timestamps (~8.333ms deltas)
        scheduler.dispatchNativeVBlankTimestampMsForTest(1000.0)
        scheduler.dispatchNativeVBlankTimestampMsForTest(1008.333)
        scheduler.dispatchNativeVBlankTimestampMsForTest(1016.667)
        assertEquals(120.0, scheduler.getRefreshRateHz())

        scheduler.dispatchNativeVBlankTimestampMsForTest(1060.0)
        assertTrue(updates.isNotEmpty())
        assertTrue(updates.last() in 0.65f..0.85f, "Expected ~0.77f progress, got ${updates.last()}")
        assertFalse(done)

        scheduler.dispatchNativeVBlankTimestampMsForTest(1110.0)
        assertTrue(done)
        assertFalse(handle.isRunning)
        assertFalse(scheduler.isRafScheduled)

        scheduler.dispose()
    }

    @Test
    fun webBaseNativeImplReturnsFalseInHeadlessEnvSoCssTransitionControllerDrivesSoftwareVBlank() {
        val factory = WebNativeFactory()
        GenericUI.initialize(factory)

        val rawImpl = WebContainerImpl()
        assertFalse(
            rawImpl.runNativeTransition(
                property = "opacity",
                fromValue = "1.0",
                toValue = "0.0",
                spec = CssTransitionSpec("opacity", 200f, CssTimingFunction.LINEAR),
                onComplete = {}
            ),
            "Headless WebBaseNativeImpl without browser DOM peer must return false"
        )
        rawImpl.dispose()

        val window = Window(title = "Web Transition Fallback Test")
        val comp = Container()
        window.addChild(comp)
        window.show(factory)

        comp.transitionController.updateTransitionCss("opacity 200ms linear")
        comp.opacity = 1f
        comp.opacity = 0f

        assertTrue(comp.transitionController.hasActiveSoftwareTransition("opacity"))

        Animator.advanceTimeBy(100.0)
        val mid = comp.transitionController.currentFrameState.opacity
        assertTrue(abs(mid - 0.5f) < 0.05f, "Expected ~0.5f mid-transition opacity, got $mid")

        Animator.flushAll()
        assertFalse(comp.transitionController.hasActiveSoftwareTransition("opacity"))
        assertEquals(0f, comp.transitionController.currentFrameState.opacity)

        window.close()
        window.dispose()
    }

    @Test
    fun webBrowserDomBridgeTimestampedRafAndCancelInHeadlessNode() {
        val handle = WebBrowserDomBridge.requestAnimationFrameTimestamped { _ -> }
        if (handle > 0) {
            WebBrowserDomBridge.cancelAnimationFrame(handle)
        }
        val legacyHandle = WebBrowserDomBridge.requestAnimationFrame {}
        if (legacyHandle > 0) {
            WebBrowserDomBridge.cancelAnimationFrame(legacyHandle)
        }
        assertFalse(
            WebBrowserDomBridge.animateElementProperty(
                element = WebDomElement("div"),
                property = "opacity",
                fromValue = "1",
                toValue = "0",
                durationMs = 150,
                delayMs = 0,
                timingCss = "linear",
                onComplete = {}
            )
        )
    }
}
