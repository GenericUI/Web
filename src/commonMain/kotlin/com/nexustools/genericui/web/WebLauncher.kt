package com.nexustools.genericui.web

import com.nexustools.genericui.component.fragment.FragmentBundle
import com.nexustools.genericui.component.shell.IApplication
import com.nexustools.genericui.core.GenericUiAppDescriptor
import com.nexustools.genericui.core.GenericUiLaunchSequence

/**
 * Platform launcher for the Web (`js` + `wasmJs`) (`:web`) backend target.
 */
object WebLauncher {

    /**
     * Prepares the [IApplication] for the Web backend without starting the event loop.
     * Command-line arguments are not forwarded on Web (`isSystemTarget = false`), while
     * browser URL query parameters (`?fragment=...&route=...&args=...`) are decoded into the
     * initial launch [FragmentBundle].
     */
    fun prepare(descriptor: GenericUiAppDescriptor): IApplication =
        GenericUiLaunchSequence.prepareApplication(
            factory = WebNativeFactory(),
            args = emptyArray(),
            descriptor = descriptor,
            isSystemTarget = false,
            initialLaunchArgs = resolveInitialLaunchArgs()
        )

    /**
     * Overload accepting [args] for uniform generated entrypoint invocation while ignoring
     * command-line arguments on Web (`isSystemTarget = false`).
     */
    fun prepare(
        args: Array<String>,
        descriptor: GenericUiAppDescriptor
    ): IApplication = prepare(descriptor)

    /**
     * Prepares and launches the [IApplication] on the Web backend (`isSystemTarget = false`),
     * passing parsed browser URL query parameters (`?fragment=...&route=...&args=...`).
     */
    fun launch(descriptor: GenericUiAppDescriptor): IApplication =
        GenericUiLaunchSequence.launch(
            factory = WebNativeFactory(),
            args = emptyArray(),
            descriptor = descriptor,
            isSystemTarget = false,
            initialLaunchArgs = resolveInitialLaunchArgs()
        )

    /**
     * Overload accepting [args] for uniform generated entrypoint invocation while ignoring
     * command-line arguments on Web (`isSystemTarget = false`).
     */
    fun launch(
        args: Array<String>,
        descriptor: GenericUiAppDescriptor
    ): IApplication = launch(descriptor)

    /**
     * Parses browser URL query parameters (`?fragment=<id>&route=<route>&args=<b64>`) into a
     * [FragmentBundle], returning `null` if no recognized launch parameters are present.
     */
    fun parseLaunchQueryParams(search: String): FragmentBundle? {
        val rawQuery = search.trim().removePrefix("?")
        if (rawQuery.isEmpty()) return null

        val params = mutableListOf<Pair<String, String>>()
        for (segment in rawQuery.split('&')) {
            if (segment.isEmpty()) continue
            val eqIndex = segment.indexOf('=')
            val key = if (eqIndex >= 0) segment.substring(0, eqIndex) else segment
            val value = if (eqIndex >= 0) segment.substring(eqIndex + 1) else ""
            params.add(decodePercentComponent(key) to decodePercentComponent(value))
        }

        val bundle = FragmentBundle()
        for ((key, value) in params) {
            if (key == "args" && value.isNotBlank()) {
                val decoded = try {
                    FragmentBundle.fromBase64Url(value)
                } catch (_: Throwable) {
                    null
                }
                decoded?.let { bundle.putAll(it) }
            }
        }
        for ((key, value) in params) {
            when (key) {
                "fragment" -> if (value.isNotBlank()) {
                    bundle.putString(FragmentBundle.KEY_LAUNCH_FRAGMENT_ID, value)
                }
                "route" -> if (value.isNotBlank()) {
                    bundle.putString(FragmentBundle.KEY_LAUNCH_ROUTE, value)
                }
                "launchMode", "launch-mode" -> if (value.isNotBlank()) {
                    bundle.putString(FragmentBundle.KEY_LAUNCH_MODE, value)
                }
                "singleTop", "single-top" -> when (value.trim().lowercase()) {
                    "true" -> bundle.putBoolean(FragmentBundle.KEY_LAUNCH_SINGLE_TOP, true)
                    "false" -> bundle.putBoolean(FragmentBundle.KEY_LAUNCH_SINGLE_TOP, false)
                }
            }
        }
        return bundle.takeIf { it.keys().isNotEmpty() }
    }

    private fun resolveInitialLaunchArgs(): FragmentBundle? =
        parseLaunchQueryParams(WebBrowserDomBridge.getLocationSearch())

    private fun decodePercentComponent(raw: String): String {
        if ('%' !in raw && '+' !in raw) return raw
        val sb = StringBuilder(raw.length)
        val pendingBytes = ArrayList<Byte>(8)
        fun flushPendingBytes() {
            if (pendingBytes.isNotEmpty()) {
                sb.append(pendingBytes.toByteArray().decodeToString())
                pendingBytes.clear()
            }
        }
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            when {
                ch == '+' -> {
                    flushPendingBytes()
                    sb.append(' ')
                    i++
                }
                ch == '%' && i + 2 < raw.length -> {
                    val hi = raw[i + 1].digitToIntOrNull(16)
                    val lo = raw[i + 2].digitToIntOrNull(16)
                    if (hi != null && lo != null) {
                        pendingBytes.add(((hi shl 4) or lo).toByte())
                        i += 3
                    } else {
                        flushPendingBytes()
                        sb.append(ch)
                        i++
                    }
                }
                else -> {
                    flushPendingBytes()
                    sb.append(ch)
                    i++
                }
            }
        }
        flushPendingBytes()
        return sb.toString()
    }
}
