package com.nexustools.genericui.web

import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.system.PermissionStatus
import com.nexustools.genericui.exception.UnsupportedBackendCapabilityException
import com.nexustools.genericui.permission.PermissionId
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.system.ScreenWakeLockManager
import com.nexustools.genericui.system.SystemClipboard
import com.nexustools.genericui.system.WakeLockKind
import kotlinx.coroutines.withTimeout
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webPermissionsNotificationsAndDialogsSuite: JestSuiteNode = jestSuite("WebPermissionsNotificationsAndDialogsTest") {

    it("webPermissionManagerMapsStatesAndNeverBlindlyGrantsInHeadless") {
        expect(WebPermissionManagerImpl.mapBrowserPermissionState("granted")).toEqual(PermissionStatus.GRANTED)
        expect(WebPermissionManagerImpl.mapBrowserPermissionState("denied")).toEqual(PermissionStatus.DENIED)
        expect(WebPermissionManagerImpl.mapBrowserPermissionState("prompt")).toEqual(PermissionStatus.PROMPT_REQUIRED)
        expect(WebPermissionManagerImpl.mapBrowserPermissionState("default")).toEqual(PermissionStatus.PROMPT_REQUIRED)
        expect(WebPermissionManagerImpl.mapBrowserPermissionState(null)).toEqual(PermissionStatus.NOT_APPLICABLE)

        val perms = WebPermissionManagerImpl()
        val cameraPerm = PermissionId("camera")
        val micPerm = PermissionId("microphone")
        val locationPerm = PermissionId("location")
        val notifPerm = PermissionId("notifications")
        expect(perms.checkPermission(PermissionId.SYSTEM_TRAY)).toEqual(PermissionStatus.NOT_APPLICABLE)
        expect(perms.checkPermission(PermissionId.STORAGE_READ)).toEqual(PermissionStatus.NOT_APPLICABLE)
        expect(perms.checkPermission(PermissionId.STORAGE_WRITE)).toEqual(PermissionStatus.NOT_APPLICABLE)
        expect(perms.checkPermission(PermissionId("ext.custom.capability"))).toEqual(PermissionStatus.NOT_APPLICABLE)

        if (!WebBrowserDomBridge.isBrowserEnvironment) {
            expect(perms.checkPermission(cameraPerm)).toEqual(PermissionStatus.NOT_APPLICABLE)
            expect(perms.checkPermission(micPerm)).toEqual(PermissionStatus.NOT_APPLICABLE)
            expect(perms.checkPermission(locationPerm)).toEqual(PermissionStatus.NOT_APPLICABLE)
            expect(perms.checkPermission(notifPerm)).toEqual(PermissionStatus.NOT_APPLICABLE)
        }

        perms.setPermissionOverride(cameraPerm, PermissionStatus.DENIED)
        expect(perms.checkPermission(cameraPerm)).toEqual(PermissionStatus.DENIED)
        var reqResult: PermissionStatus? = null
        perms.requestPermission(cameraPerm) { reqResult = it }
        expect(reqResult).toEqual(PermissionStatus.DENIED)

        perms.resetForTests()
        if (!WebBrowserDomBridge.isBrowserEnvironment) {
            expect(perms.checkPermission(cameraPerm)).toEqual(PermissionStatus.NOT_APPLICABLE)
        }
        perms.dispose()
        expect(perms.isDisposed).toBe(true)
    }

    it("webFactorySupportsScreenWakeLockAndClipboardService", timeoutMs = 10_000L) {
        val prevFactory = GenericUI.activeFactory
        val factory = WebNativeFactory()
        GenericUI.initialize(factory)
        WebBrowserDomBridge.resetHeadlessClipboardState()
        try {
            expect(factory.supportsScreenWakeLock).toBe(true)
            expect(factory.supportsClipboardService).toBe(true)

            val wakeHandle = ScreenWakeLockManager.acquire("WebVideo", WakeLockKind.SCREEN_BRIGHT)
            expect(ScreenWakeLockManager.activeLockCount).toEqual(1)
            expect(WebBrowserDomBridge.isScreenWakeLockDesired).toBe(true)
            wakeHandle.dispose()
            expect(ScreenWakeLockManager.activeLockCount).toEqual(0)
            expect(WebBrowserDomBridge.isScreenWakeLockDesired).toBe(false)

            withTimeout(5_000L) {
                SystemClipboard.setText("web-sync-clip")
                expect(SystemClipboard.hasText()).toBe(true)
                expect(SystemClipboard.getText()).toEqual("web-sync-clip")

                SystemClipboard.setTextAsync("web-async-clip")
                expect(SystemClipboard.getTextAsync()).toEqual("web-async-clip")

                SystemClipboard.clear()
                expect(SystemClipboard.hasText()).toBe(false)
            }
        } finally {
            SystemClipboard.resetForTests()
            WebBrowserDomBridge.resetHeadlessClipboardState()
            if (prevFactory != null) GenericUI.initialize(prevFactory) else GenericUI.activeFactory = null
        }
    }

    it("webStandardDialogsChoiceAndColorChooserRenderDomDialogsAndAwaitUserAction") {
        val factory = WebNativeFactory()
        val app = factory.createApplication() as WebApplicationImpl
        val dialogs = factory.createStandardDialogs() as WebStandardDialogsImpl

        // 1. showChoice builds <dialog> + <select> + OK/Cancel without firing canned callback
        var choiceResult: Int? = -1
        dialogs.showChoice(
            owner = null,
            title = "Quality",
            message = "Select stream quality",
            options = listOf("720p", "1080p", "4K"),
            selectedIndex = 1
        ) { choiceResult = it }
        expect(choiceResult).toEqual(-1)

        val choiceDialog = dialogs.activeDialogElement
        expect(choiceDialog).toBeNotNull(); if (choiceDialog == null) throw AssertionError("Expected choice dialog")
        expect(choiceDialog.tagName).toEqual("dialog")
        expect(choiceDialog.parent === app.nativeApplication).toBe(true)

        val selectEl = choiceDialog.children.firstOrNull { it.tagName == "select" }
        expect(selectEl).toBeNotNull(); if (selectEl == null) throw AssertionError("Expected <select>")
        expect(selectEl.children.size).toEqual(3)
        expect(selectEl.value).toEqual("1")

        selectEl.value = "2"
        selectEl.dispatchFromBrowser("change", "2")
        val okButton = choiceDialog.children.last().children.first { it.textContent == "OK" }
        okButton.click()
        expect(choiceResult).toEqual(2)
        expect(dialogs.activeDialogElement).toBeNull()

        // Cancel on choice dialog returns null
        var canceledChoice: Int? = 99
        dialogs.showChoice(null, "Quality", "Pick", listOf("A", "B"), 0) { canceledChoice = it }
        val cancelBtn = dialogs.activeDialogElement!!.children.last().children.first { it.textContent == "Cancel" }
        cancelBtn.click()
        expect(canceledChoice).toBeNull()

        // 2. showColorChooser builds <dialog> + <input type="color"> + OK/Cancel
        var colorResult: RgbaColor? = null
        dialogs.showColorChooser(null, "Accent Color", RgbaColor(10, 20, 30, 200)) { colorResult = it }
        expect(colorResult).toBeNull()

        val colorDialog = dialogs.activeDialogElement
        expect(colorDialog).toBeNotNull(); if (colorDialog == null) throw AssertionError("Expected color dialog")
        val colorInput = colorDialog.children
            .flatMap { it.children }
            .firstOrNull { it.tagName == "input" && it.getAttribute("type") == "color" }
        expect(colorInput).toBeNotNull(); if (colorInput == null) throw AssertionError("Expected <input type=color>")
        expect(colorInput.value).toEqual("#0a141e")

        colorInput.value = "#ff8040"
        colorInput.dispatchFromBrowser("input", "#ff8040")
        val colorOkBtn = colorDialog.children.last().children.first { it.textContent == "OK" }
        colorOkBtn.click()
        expect(colorResult).toEqual(RgbaColor(255, 128, 64, 200))
        expect(dialogs.activeDialogElement).toBeNull()

        dialogs.dispose()
    }
}
