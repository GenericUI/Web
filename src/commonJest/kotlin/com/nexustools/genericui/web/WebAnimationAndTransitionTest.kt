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
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webAnimationAndTransitionSuite: JestSuiteNode = jestSuite("WebAnimationAndTransitionTest") {
    var savedActiveFactory: NativeFactory? = null

    beforeEach {

        savedActiveFactory = GenericUI.activeFactory
        Animator.cancelAllAnimations()

    }

    afterEach {

        Animator.cancelAllAnimations()
        GenericUI.activeFactory = savedActiveFactory

    }


    it("webNativeFactoryProvidesWebAnimationNativeImplWithRefreshRateEstimationAndRafLifecycle") {

        val factory = WebNativeFactory()
        val rawScheduler = factory.createAnimationScheduler()
        expect(rawScheduler is WebAnimationNativeImpl).toBe(true)
        val scheduler = rawScheduler as WebAnimationNativeImpl
        expect(scheduler.getRefreshRateHz()).toEqual(60.0)
        expect(scheduler.isRafScheduled).toBe(false)

        val updates = mutableListOf<Float>()
        var done = false
        val handle = scheduler.startAnimation(
            spec = AnimationSpec(durationMs = 100, timingFunction = CssTimingFunction.LINEAR),
            onUpdate = { p -> updates.add(p) },
            onComplete = { cancelled -> done = !cancelled }
        )
        expect(handle.isRunning).toBe(true)

        // Simulate 120Hz VBlank timestamps (~8.333ms deltas)
        scheduler.dispatchNativeVBlankTimestampMsForTest(1000.0)
        scheduler.dispatchNativeVBlankTimestampMsForTest(1008.333)
        scheduler.dispatchNativeVBlankTimestampMsForTest(1016.667)
        expect(scheduler.getRefreshRateHz()).toEqual(120.0)

        scheduler.dispatchNativeVBlankTimestampMsForTest(1060.0)
        expect(updates.isNotEmpty()).toBe(true)
        expect(updates.last() in 0.65f..0.85f).toBe(true)
        expect(done).toBe(false)

        scheduler.dispatchNativeVBlankTimestampMsForTest(1110.0)
        expect(done).toBe(true)
        expect(handle.isRunning).toBe(false)
        expect(scheduler.isRafScheduled).toBe(false)

        scheduler.dispose()

    }


    it("webBaseNativeImplReturnsFalseInHeadlessEnvSoCssTransitionControllerDrivesSoftwareVBlank") {

        val factory = WebNativeFactory()
        GenericUI.initialize(factory)

        val isBrowser = WebBrowserDomBridge.isBrowserEnvironment
        val rawImpl = WebContainerImpl()
        expect(rawImpl.runNativeTransition(
                property = "opacity",
                fromValue = "1.0",
                toValue = "0.0",
                spec = CssTransitionSpec(
                    com.nexustools.genericui.style.css.CssTransitionProperty.Property(com.nexustools.genericui.style.css.CssProperty.OPACITY),
                    com.nexustools.genericui.style.css.CssLength.ms(200f),
                    CssTimingFunction.LINEAR
                ),
                onComplete = {}
            )).toBe(isBrowser)
        rawImpl.dispose()

        val window = Window(title = "Web Transition Fallback Test")
        val comp = Container()
        window.addChild(comp)
        window.show(factory)

        comp.transitionController.updateTransitionCss("opacity 200ms linear")
        comp.style.opacity = 1f
        comp.style.opacity = 0f

        if (!isBrowser) {
            expect(comp.transitionController.hasActiveSoftwareTransition("opacity")).toBe(true)

            Animator.advanceTimeBy(100.0)
            val mid = comp.transitionController.currentFrameState.opacity
            expect(abs(mid - 0.5f) < 0.05f).toBe(true)

            Animator.flushAll()
            expect(comp.transitionController.hasActiveSoftwareTransition("opacity")).toBe(false)
            expect(comp.transitionController.currentFrameState.opacity).toEqual(0f)
        } else {
            expect(comp.transitionController.hasActiveSoftwareTransition("opacity")).toBe(false)
        }

        window.close()
        window.dispose()

    }


    it("webBrowserDomBridgeTimestampedRafAndCancelInHeadlessNode") {

        val handle = WebBrowserDomBridge.requestAnimationFrameTimestamped { _ -> }
        if (handle > 0) {
            WebBrowserDomBridge.cancelAnimationFrame(handle)
        }
        val legacyHandle = WebBrowserDomBridge.requestAnimationFrame {}
        if (legacyHandle > 0) {
            WebBrowserDomBridge.cancelAnimationFrame(legacyHandle)
        }
        expect(WebBrowserDomBridge.animateElementProperty(
                element = WebDomElement("div"),
                property = "opacity",
                fromValue = "1",
                toValue = "0",
                durationMs = 150,
                delayMs = 0,
                timingCss = "linear",
                onComplete = {}
            )).toBe(WebBrowserDomBridge.isBrowserEnvironment)

    }
}
