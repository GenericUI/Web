package com.nexustools.genericui.web

import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.expect
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
class WebButtonTextAndDomClearTest {
    val suite = jestSuite("WebButtonTextAndDomClear") {
        it("resets textContent and innerHTML on clearChildren and allows reassigning the same text") {
            val el = WebDomElement("button")
            el.textContent = "Continue"
            expect(el.textContent).toBe("Continue")
            expect(el.toOuterHtml()).toContain("Continue")

            el.clearChildren()
            expect(el.textContent).toBe("")
            expect(el.innerHTML).toBe("")

            el.textContent = "Continue"
            expect(el.textContent).toBe("Continue")
            expect(el.toOuterHtml()).toContain("Continue")

            el.innerHTML = "<span>Inner</span>"
            expect(el.innerHTML).toBe("<span>Inner</span>")
            expect(el.textContent).toBe("")

            el.clearChildren()
            expect(el.innerHTML).toBe("")
            expect(el.textContent).toBe("")
        }

        it("preserves button text across tint changes and icon transitions") {
            val button = WebButtonImpl()
            button.setText("Continue")
            expect(button.nativeWidget.textContent).toBe("Continue")
            expect(button.nativeWidget.toOuterHtml()).toContain("Continue")

            button.setTintImageToTheme(true)
            expect(button.nativeWidget.textContent).toBe("Continue")
            expect(button.nativeWidget.toOuterHtml()).toContain("Continue")

            button.setIcon(null)
            expect(button.nativeWidget.textContent).toBe("Continue")
            expect(button.nativeWidget.toOuterHtml()).toContain("Continue")

            button.setIcon("<svg viewBox=\"0 0 16 16\"><path d=\"M0 0h16v16H0z\"/></svg>")
            button.setIcon(null)
            expect(button.nativeWidget.textContent).toBe("Continue")
            expect(button.nativeWidget.toOuterHtml()).toContain("Continue")
        }

        it("configures editable WebSelectImpl with transparent backing select underneath input") {
            val select = WebSelectImpl(editable = true)
            val backing = select.backingSelect
            expect(backing != null).toBe(true)
            expect(backing?.getStyle("color")).toBe("transparent")
            expect(backing?.getStyle("background-color")).toBe("transparent")
            expect(backing?.getStyle("border")).toBe("none")
            expect(backing?.getStyle("box-shadow")).toBe("none")
            expect(select.nativeWidget.getStyle("width")).toBe("calc(100% - 2rem)")
            expect(select.nativeWidget.getStyle("flex")).toBe("0 0 calc(100% - 2rem)")
            expect(select.nativeWidget.getStyle("background-color")).toBe("transparent")
            expect(select.nativeWidget.getStyle("border")).toBe("none")
            expect(select.nativeWidget.getStyle("box-shadow")).toBe("none")
            expect(select.nativeWidget.getStyle("outline")).toBe("none")
        }
    }
}
