package com.nexustools.genericui.web

import com.nexustools.genericui.nativeimpl.system.DefaultAnimationNativeImpl
import kotlin.math.abs

/**
 * Web (`js` + `wasmJs`) [com.nexustools.genericui.nativeimpl.system.AnimationNativeImpl]
 * driven by `window.requestAnimationFrame` (`DOMHighResTimeStamp` ms via
 * [WebBrowserDomBridge.requestAnimationFrameTimestamped]) when VBlank consumers are active,
 * remaining completely idle (0 scheduled frames) when no animations or VBlank watchers exist.
 */
internal class WebAnimationNativeImpl : DefaultAnimationNativeImpl() {

    private var wantsVBlankActive: Boolean = false
    private var pendingRafHandle: Int = -1
    private var lastSampleTimestampMs: Double? = null
    private var smoothedDeltaMs: Double? = null
    private var estimatedRefreshRateHz: Double = DEFAULT_REFRESH_RATE_HZ

    internal val isRafScheduled: Boolean
        get() = pendingRafHandle > 0

    override fun getRefreshRateHz(): Double = estimatedRefreshRateHz

    override fun onActiveVBlankWorkChanged(hasActiveWork: Boolean) {
        wantsVBlankActive = hasActiveWork && !isDisposed
        if (wantsVBlankActive) {
            scheduleNextFrameIfNeeded()
        } else {
            cancelPendingFrame()
            lastSampleTimestampMs = null
        }
    }

    private fun scheduleNextFrameIfNeeded() {
        if (!wantsVBlankActive || isDisposed || pendingRafHandle > 0) return
        val handle = WebBrowserDomBridge.requestAnimationFrameTimestamped { timestampMs ->
            pendingRafHandle = -1
            if (!wantsVBlankActive || isDisposed) return@requestAnimationFrameTimestamped
            recordVBlankTimestamp(timestampMs)
            onNativeVBlankTick(timestampMs)
            if (wantsVBlankActive && !isDisposed) {
                scheduleNextFrameIfNeeded()
            }
        }
        if (handle > 0 && wantsVBlankActive && !isDisposed) {
            pendingRafHandle = handle
        } else if (handle > 0) {
            WebBrowserDomBridge.cancelAnimationFrame(handle)
        }
    }

    private fun cancelPendingFrame() {
        val handle = pendingRafHandle
        if (handle > 0) {
            pendingRafHandle = -1
            WebBrowserDomBridge.cancelAnimationFrame(handle)
        }
    }

    private fun recordVBlankTimestamp(timestampMs: Double) {
        val prev = lastSampleTimestampMs
        lastSampleTimestampMs = timestampMs
        if (prev == null) return
        val dt = timestampMs - prev
        if (dt in MIN_SAMPLE_DELTA_MS..MAX_SAMPLE_DELTA_MS) {
            val prevEma = smoothedDeltaMs
            val nextEma = if (prevEma == null) dt else prevEma * 0.8 + dt * 0.2
            smoothedDeltaMs = nextEma
            val rawHz = 1000.0 / nextEma
            val snapped = STANDARD_REFRESH_RATES_HZ.firstOrNull { abs(rawHz - it) <= SNAP_TOLERANCE_HZ }
            estimatedRefreshRateHz = snapped ?: rawHz
        }
    }

    internal fun dispatchNativeVBlankTimestampMsForTest(timestampMs: Double): Int {
        recordVBlankTimestamp(timestampMs)
        return onNativeVBlankTick(timestampMs)
    }

    override fun dispose() {
        wantsVBlankActive = false
        cancelPendingFrame()
        lastSampleTimestampMs = null
        super.dispose()
    }

    private companion object {
        const val DEFAULT_REFRESH_RATE_HZ: Double = 60.0
        const val MIN_SAMPLE_DELTA_MS: Double = 1.0
        const val MAX_SAMPLE_DELTA_MS: Double = 100.0
        const val SNAP_TOLERANCE_HZ: Double = 2.0
        val STANDARD_REFRESH_RATES_HZ = doubleArrayOf(60.0, 72.0, 75.0, 90.0, 120.0, 144.0, 165.0, 240.0)
    }
}
