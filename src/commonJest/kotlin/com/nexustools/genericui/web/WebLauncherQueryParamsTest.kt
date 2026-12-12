package com.nexustools.genericui.web

import com.nexustools.genericui.component.fragment.Fragment
import com.nexustools.genericui.component.fragment.FragmentBundle
import com.nexustools.genericui.component.fragment.FragmentRegistry
import com.nexustools.genericui.core.GenericUiAppDescriptor
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

private class MainWebFragment : Fragment()
private class PlayerWebFragment : Fragment()

@JestSuite
val webLauncherQueryParamsSuite: JestSuiteNode = jestSuite("WebLauncherQueryParamsTest") {
    beforeEach {

        FragmentRegistry.clear()
        WebBrowserDomBridge.setHeadlessLocationSearch(null)

    }

    afterEach {

        WebBrowserDomBridge.setHeadlessLocationSearch(null)
        FragmentRegistry.clear()

    }


    it("parseLaunchQueryParams decodes fragment route and Base64URL args cleanly") {

        expect(WebLauncher.parseLaunchQueryParams("")).toBeNull()
        expect(WebLauncher.parseLaunchQueryParams("?")).toBeNull()
        expect(WebLauncher.parseLaunchQueryParams("?utm_source=test")).toBeNull()

        val argsPayload = FragmentBundle().apply {
            putString(FragmentBundle.KEY_LAUNCH_FRAGMENT_ID, "com.example.Overridden")
            putInt("episode", 12)
            putString("showTitle", "Cosmos & Stars")
        }.toBase64Url()

        val parsed = WebLauncher.parseLaunchQueryParams(
            "?fragment=com.example.PlayerWebFragment&route=%2Fwatch%2F12&args=$argsPayload"
        )
        expect(parsed).toBeNotNull(); if (parsed == null) throw AssertionError("Expected parsed to be non-null")
        expect(parsed.getString(FragmentBundle.KEY_LAUNCH_FRAGMENT_ID)).toEqual("com.example.PlayerWebFragment")
        expect(parsed.getString(FragmentBundle.KEY_LAUNCH_ROUTE)).toEqual("/watch/12")
        expect(parsed.getInt("episode")).toEqual(12)
        expect(parsed.getString("showTitle")).toEqual("Cosmos & Stars")

    }


    it("WebLauncher prepare passes browser location search into GenericUiLaunchSequence and mounts target fragment") {

        val argsPayload = FragmentBundle().apply {
            putLong("resumeAtMs", 45_000L)
        }.toBase64Url()
        WebBrowserDomBridge.setHeadlessLocationSearch("?route=%2Fplayer&args=$argsPayload")

        val descriptor = GenericUiAppDescriptor(
            appName = "WebQueryApp",
            mainFragmentClass = MainWebFragment::class,
            mainFragmentFactory = { MainWebFragment() },
            fragmentRegistrations = listOf(
                MainWebFragment::class to { _ -> MainWebFragment() },
                PlayerWebFragment::class to { _ -> PlayerWebFragment() }
            ),
            fragmentIds = mapOf(
                MainWebFragment::class to "com.example.MainWebFragment",
                PlayerWebFragment::class to "com.example.PlayerWebFragment"
            ),
            fragmentRoutes = mapOf(
                MainWebFragment::class to "/",
                PlayerWebFragment::class to "/player"
            )
        )

        val app = WebLauncher.prepare(descriptor)
        val active = app.mainWindow.fragmentContainer?.currentFragment
        expect(active).toBeNotNull(); if (active == null) throw AssertionError("Expected active to be non-null")
        expect(active is PlayerWebFragment).toBe(true)
        expect(active.arguments?.getString(FragmentBundle.KEY_LAUNCH_ROUTE)).toEqual("/player")
        expect(active.arguments?.getLong("resumeAtMs")).toEqual(45_000L)

    }
}
