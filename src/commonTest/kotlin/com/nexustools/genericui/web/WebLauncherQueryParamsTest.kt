package com.nexustools.genericui.web

import com.nexustools.genericui.component.fragment.Fragment
import com.nexustools.genericui.component.fragment.FragmentBundle
import com.nexustools.genericui.component.fragment.FragmentRegistry
import com.nexustools.genericui.core.GenericUiAppDescriptor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebLauncherQueryParamsTest {

    private class MainWebFragment : Fragment()
    private class PlayerWebFragment : Fragment()

    @BeforeTest
    fun setup() {
        FragmentRegistry.clear()
        WebBrowserDomBridge.setHeadlessLocationSearch(null)
    }

    @AfterTest
    fun teardown() {
        WebBrowserDomBridge.setHeadlessLocationSearch(null)
        FragmentRegistry.clear()
    }

    @Test
    fun `parseLaunchQueryParams decodes fragment route and Base64URL args cleanly`() {
        assertNull(WebLauncher.parseLaunchQueryParams(""))
        assertNull(WebLauncher.parseLaunchQueryParams("?"))
        assertNull(WebLauncher.parseLaunchQueryParams("?utm_source=test"))

        val argsPayload = FragmentBundle().apply {
            putString(FragmentBundle.KEY_LAUNCH_FRAGMENT_ID, "com.example.Overridden")
            putInt("episode", 12)
            putString("showTitle", "Cosmos & Stars")
        }.toBase64Url()

        val parsed = WebLauncher.parseLaunchQueryParams(
            "?fragment=com.example.PlayerWebFragment&route=%2Fwatch%2F12&args=$argsPayload"
        )
        assertNotNull(parsed)
        assertEquals("com.example.PlayerWebFragment", parsed.getString(FragmentBundle.KEY_LAUNCH_FRAGMENT_ID))
        assertEquals("/watch/12", parsed.getString(FragmentBundle.KEY_LAUNCH_ROUTE))
        assertEquals(12, parsed.getInt("episode"))
        assertEquals("Cosmos & Stars", parsed.getString("showTitle"))
    }

    @Test
    fun `WebLauncher prepare passes browser location search into GenericUiLaunchSequence and mounts target fragment`() {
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
        assertNotNull(active)
        assertTrue(active is PlayerWebFragment, "Web single-window launch should display targeted route fragment.")
        assertEquals("/player", active.arguments?.getString(FragmentBundle.KEY_LAUNCH_ROUTE))
        assertEquals(45_000L, active.arguments?.getLong("resumeAtMs"))
    }
}
