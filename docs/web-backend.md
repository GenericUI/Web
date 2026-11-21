# `:web` Backend Architecture (`jsMain` & `wasmJsMain`)

> **Module Guide**: [**`:web` (`../README.md`)**](../README.md) | **Related**: [`wasm-js-loader-and-splash.md`](wasm-js-loader-and-splash.md) · [`../../docs/backends.md`](../../docs/backends.md)

## Overview
`:web` implements GenericUI's complete widget, container, dialog, window, styling, navigation history, CSS `backdrop-filter`, Service Worker bridge, and IndexedDB/Fetch system contract for browsers using Kotlin/Wasm (`wasmJsMain`) and Kotlin/JS IR (`jsMain`) directly atop `:common`.

---

## Source Set Layout

```text
web/
├── src/commonMain/kotlin/com/nexustools/genericui/web/
│   ├── WebLauncher.kt                  # Entry launcher invoked by generated jsMain/wasmJsMain mains
│   ├── WebDomElement.kt                # DOM abstraction separating userClassList and enumClassList + !important styles
│   ├── WebCssStyleTranslator.kt        # Translates typed ComponentStyle & ComponentBootstrap to DOM CSS/classes
│   ├── WebBackdropFilterUtil.kt        # CSS backdrop-filter / -webkit-backdrop-filter + translateZ(0) GPU promotion
│   ├── WebStyleSheetManager.kt         # Manages <link rel="stylesheet"> & runtime <style id="genericui-runtime-theme-css">
│   ├── WebFragmentHistoryBridge.kt     # #hash + window.history.state integration for FragmentHostFragment
│   ├── WebServiceWorkerClientBridge.kt # Window-side register("./serviceworker.js") + postMessage client bridge
│   ├── WebWorkerGlobalBridge.kt        # Worker-side bridge to self.GenericUiServiceWorker + broadcastToClients
│   ├── WebBrowserDomBridge.kt          # Expect/actual bridge to DOM, History, matchMedia, and Storage APIs
│   ├── WebBaseNativeImpl.kt            # Base web widget (ComponentStyle, ComponentBootstrap, CssCustomCursor)
│   ├── WebBaseContainerNativeImpl.kt   # Base web container
│   ├── WebStyledButtonImpl.kt          # Custom-styled button wiring WebBackdropFilterUtil + stateful CSS
│   ├── WebStyledContainerImpl.kt       # Custom-styled container wiring WebBackdropFilterUtil (TextBubble excluded)
│   ├── WebWindowImpl.kt                # Browser viewport window + 4-state Navbar/MenuBar chrome
│   ├── WebNavbarImpl.kt                # Bootstrap 5 <nav class="navbar"> renderer
│   └── Web{ResourceResolver,PreferenceStore,Database,FileSystem,HttpClient,WebSocket}*Impl.kt
├── src/jsMain/kotlin/                  # Kotlin/JS actuals (DOM, Worker global, ServiceWorker client)
└── src/wasmJsMain/kotlin/              # Kotlin/Wasm actuals (DOM, Worker global, ServiceWorker client)
```

---

## Strict User CSS Class Isolation, `WebCssStyleTranslator`, & `WebBackdropFilterUtil`

| Feature | Implementation in `:web` |
|---------|--------------------------|
| **User CSS Class Isolation** | `WebDomElement` keeps user classes in `userClassList` and `ComponentBootstrap` enums in `enumClassList`. `addClass`, `removeClass`, `hasClass`, `getClasses()`, `getClass()`, and `className` inspect/modify **only** `userClassList`. `getEffectiveDomClassName()` combines both only on DOM sync. |
| **Strongly-Typed `ComponentStyle` & `WebCssStyleTranslator`** | Translates all strongly-typed `ComponentStyle` properties and 128-bit `CssProperty` `!important` masks (`importantMaskLo` / `importantMaskHi`) via `WebDomElement.setStyle(...)` with zero string-keyed `setStyleProperty(String, String)` maps. |
| **60+Hz Hardware `backdrop-filter` (`WebBackdropFilterUtil`)** | [`WebBackdropFilterUtil.applyToElement`](../src/commonMain/kotlin/com/nexustools/genericui/web/WebBackdropFilterUtil.kt) emits CSS `backdrop-filter` and `-webkit-backdrop-filter` declarations onto `WebStyledContainerImpl` and `WebStyledButtonImpl` while promoting a GPU compositor layer (`transform: translateZ(0)`, `data-backdrop-compositor-promoted = "true"`). `TextBubble` explicitly strips `backdropFilter` via `withoutBackdropFilter()`. |
| **Custom Cursors (`CssCustomCursor`)** | Maps PNG/SVG/`ImageBuffer` + `(hotspotX, hotspotY)` into CSS `cursor: url("...") <hotspotX> <hotspotY>, <fallback>`. |
| **Stylesheets & Themes (`WebStyleSheetManager`)** | Manages `.css` stylesheet `<link>` tags, `ThemeMode.AUTO` -> `data-bs-theme`, build-time `gui/genericui-theme.css` (`<link id="genericui-build-theme-css">`), and runtime `<style id="genericui-runtime-theme-css">`. |

---

## Service Worker Host & Client Bridges (`./serviceworker.js`)

| Component | Context | Responsibility |
|-----------|---------|----------------|
| **`self.GenericUiServiceWorker`** | `./serviceworker.js` root worker script | Exposes `buildHash`, `cacheName` (`genericui-offline-<buildHash>`), `wasmBases`, `getOfflineResources()`, and `registerPlugin(plugin)`; imports generated `${appname}.sw.js` + `${appname}.sw.wasm` dual worker bundles via `importScripts(...)`. |
| [`WebWorkerGlobalBridge`](../src/commonMain/kotlin/com/nexustools/genericui/web/WebWorkerGlobalBridge.kt) | Service Worker / Worker scope | Checks `isWorkerGlobalScope` / `hasServiceWorkerHost()`, forwards incoming `postMessage` JSON payloads to Kotlin handlers, and broadcasts updates back via `broadcastToClients(payloadJson)`. |
| [`WebServiceWorkerClientBridge`](../src/commonMain/kotlin/com/nexustools/genericui/web/WebServiceWorkerClientBridge.kt) | Window / Page context (and Node tests) | Registers `"./serviceworker.js"`, dispatches `postMessage(payloadJson)`, attaches message listeners, and reports `isServiceWorkerSupported == false` safely in headless Node test runs. |

---

## `FragmentHostFragment` Browser History Integration (`WebFragmentHistoryBridge`)

| Operation | Browser API Invoked | Behavior |
|-----------|---------------------|----------|
| `navigate(fragment, args, tag)` | `window.history.pushState(json, "", "#$tag")` | Updates URL hash and serializes `args` + `savedState` in `window.history.state` |
| `replace(fragment, args, tag)` | `window.history.replaceState(json, "", "#$tag")` | Replaces active hash and state entry without adding history entries |
| `saveCurrentState(...)` | `window.history.replaceState(json, "", "#$fragmentId")` | Persists updated `onSaveState(outState)` into the active history entry |
| Back / Forward (`popstate`) | `window.addEventListener("popstate", ...)` | Restores `FragmentHistoryState` and calls `onRestoreState(savedState)` |

---

## 4-State Top Chrome Rendering (`WebWindowImpl` & `WebNavbarImpl`)

`WebWindowImpl` sets `isTitleBarRequired = false`, `titleBarRendersAsNavbar = true`, `menuBarRendersAsNavbar = false`, and `menuBarMergesIntoTitleNavbar = true`:

| `window.titleBar` | `window.menuBar` | Rendered DOM Top Chrome |
|-------------------|------------------|-------------------------|
| `null` | `null` | None (zero top chrome; root container fills `100vw x 100vh`) |
| `null` | `MenuBar` | `<nav class="genericui-menubar">` horizontal menu bar |
| `TitleBar` | `null` | `<nav class="navbar navbar-expand">` with icon, title, subtitle, and leading/center/trailing components |
| `TitleBar` | `MenuBar` | Single merged `<nav class="navbar navbar-expand">` combining `TitleBar` and `MenuBar` (`mountedInTitleBar = true`) |
