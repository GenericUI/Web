package com.nexustools.genericui.web

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.form.TextField
import com.nexustools.genericui.component.form.styled.StyledSlider
import com.nexustools.genericui.component.form.styled.StyledTextField
import com.nexustools.genericui.component.layout.Container
import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.core.NativeFactory
import com.nexustools.genericui.event.InputFocusManager
import com.nexustools.genericui.event.KeyEvent
import com.nexustools.genericui.event.KeyShortcut
import com.nexustools.genericui.event.KeyShortcutBinding
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.expect
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val webShortcutDispatchAndPreventDefaultSuite: JestSuiteNode = jestSuite("WebShortcutDispatchAndPreventDefaultTest") {
    var savedActiveFactory: NativeFactory? = null
    var savedActiveWindow: WebWindowImpl? = null
    var savedActiveApplication: WebApplicationImpl? = null

    beforeEach {
        savedActiveFactory = GenericUI.activeFactory
        savedActiveWindow = WebWindowImpl.activeWindow
        savedActiveApplication = WebApplicationImpl.activeApplication
        InputFocusManager.reset()
        Application.current?.dispose()
        val factory = WebNativeFactory()
        GenericUI.initialize(factory)
        factory.createApplication()
    }

    afterEach {
        InputFocusManager.reset()
        Application.current?.dispose()
        GenericUI.activeFactory = savedActiveFactory
        WebWindowImpl.activeWindow = savedActiveWindow
        WebApplicationImpl.activeApplication = savedActiveApplication
    }

    describe("WebShortcutDispatchAndConditionalPreventDefault") {
        it("doesNotPreventDefaultForUnhandledArrowOrSpaceKeysOnRegularPages") {
            val window = Window("Regular Scrollable Page")
            val body = Container()
            val btn = Button("Click")
            body.addChild(btn)
            window.setContent(body)
            window.show(GenericUI.activeFactory)
            val webWin = window.nativeImpl as WebWindowImpl

            val spaceEv = KeyEvent(key = " ", code = "Space")
            val handledSpace = webWin.dispatchWindowKeyDownWithShortcuts(spaceEv)
            expect(handledSpace).toBe(false)
            expect(spaceEv.isDefaultPrevented).toBe(false)
            expect(spaceEv.isPropagationStopped).toBe(false)
            expect(shouldPreventDefaultBrowserKeyEvent(spaceEv)).toBe(false)

            val arrowDownEv = KeyEvent(key = "ArrowDown", code = "ArrowDown")
            val handledArrow = webWin.dispatchWindowKeyDownWithShortcuts(arrowDownEv)
            expect(handledArrow).toBe(false)
            expect(shouldPreventDefaultBrowserKeyEvent(arrowDownEv)).toBe(false)

            window.dispose()
        }

        it("consumesMatchedShortcutsPreventsDefaultAndSkipsComponentOnKeyDown") {
            val window = Window("Media Shortcut Page")
            val body = Container()
            var componentKeyDowns = 0
            body.onKeyDown = { componentKeyDowns++ }
            window.setContent(body)
            window.show(GenericUI.activeFactory)
            val webWin = window.nativeImpl as WebWindowImpl

            var shortcutHits = 0
            window.shortcuts.register(
                KeyShortcutBinding(
                    id = "play-pause",
                    shortcuts = listOf(KeyShortcut.bare(" ")),
                    allowInTextInput = false,
                    action = {
                        shortcutHits++
                        true
                    }
                )
            )

            val spaceEv = KeyEvent(key = " ", code = "Space")
            expect(webWin.dispatchWindowKeyDownWithShortcuts(spaceEv)).toBe(true)
            expect(shortcutHits).toBe(1)
            expect(componentKeyDowns).toBe(0)
            expect(spaceEv.isDefaultPrevented).toBe(true)
            expect(spaceEv.isPropagationStopped).toBe(true)
            expect(shouldPreventDefaultBrowserKeyEvent(spaceEv)).toBe(true)

            // F11 toggles fullscreen on Web and marks preventDefault
            val f11Ev = KeyEvent(key = "F11", code = "F11")
            expect(webWin.dispatchWindowKeyDownWithShortcuts(f11Ev)).toBe(true)
            expect(window.isFullscreen()).toBe(true)
            expect(shouldPreventDefaultBrowserKeyEvent(f11Ev)).toBe(true)

            window.dispose()
        }

        it("yieldsArrowKeysToFocusedStyledSliderAndMarksPreventDefault") {
            val window = Window("Slider Shortcut Page")
            val slider = StyledSlider(min = 0.0, max = 100.0, value = 50.0)
            window.setContent(Container().apply { addChild(slider) })
            window.show(GenericUI.activeFactory)
            val webWin = window.nativeImpl as WebWindowImpl

            var shortcutSeekHits = 0
            window.shortcuts.register(
                KeyShortcutBinding(
                    id = "seek-back",
                    shortcuts = listOf(KeyShortcut.bare("ArrowLeft", allowRepeat = true)),
                    allowInTextInput = false,
                    action = {
                        shortcutSeekHits++
                        true
                    }
                )
            )

            slider.isFocused = true
            val leftEv = KeyEvent(key = "ArrowLeft", code = "ArrowLeft")
            val shouldPrevent = webWin.dispatchWindowKeyDownWithShortcuts(leftEv)
            expect(shortcutSeekHits).toBe(0)
            expect(shouldPrevent).toBe(true)
            expect(leftEv.isDefaultPrevented).toBe(true)
            expect(leftEv.isPropagationStopped).toBe(true)

            window.dispose()
        }

        it("syncsTokenBasedInputFocusAndSuppressesNonInputShortcutsWhenTyping") {
            val window = Window("Text Input Focus Page")
            val fieldA = TextField()
            val fieldB = StyledTextField()
            val container = Container().apply {
                addChild(fieldA)
                addChild(fieldB)
            }
            window.setContent(container)
            window.show(GenericUI.activeFactory)
            val webWin = window.nativeImpl as WebWindowImpl

            var spaceHits = 0
            window.shortcuts.register(
                KeyShortcutBinding(
                    id = "space",
                    shortcuts = listOf(KeyShortcut.bare(" ")),
                    allowInTextInput = false,
                    action = {
                        spaceHits++
                        true
                    }
                )
            )

            val domA = (fieldA.nativeImpl as WebTextInputImpl).nativeWidget
            val domB = (fieldB.nativeImpl as WebStyledTextInputImpl).nativeWidget
            domA.dispatchEvent("focus")
            expect(InputFocusManager.isTypingInTextInput).toBe(true)

            val spaceWhileTyping = KeyEvent(key = " ", code = "Space", isTargetTextInput = true)
            expect(webWin.dispatchWindowKeyDownWithShortcuts(spaceWhileTyping)).toBe(false)
            expect(shouldPreventDefaultBrowserKeyEvent(spaceWhileTyping)).toBe(false)
            expect(spaceHits).toBe(0)

            domB.dispatchEvent("focus")
            domA.dispatchEvent("blur")
            expect(InputFocusManager.isTypingInTextInput).toBe(true)

            fieldB.dispose()
            expect(InputFocusManager.isTypingInTextInput).toBe(false)

            expect(webWin.dispatchWindowKeyDownWithShortcuts(KeyEvent(key = " ", code = "Space"))).toBe(true)
            expect(spaceHits).toBe(1)

            window.dispose()
        }
    }
}
