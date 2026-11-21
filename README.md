# `:web` — Browser Backend (`jsMain` & `wasmJsMain` — Bootstrap 5 + DOM + Service Worker)

> **Root Repository**: [**GenericUI (`../README.md`)**](../README.md) | **Related Guides**: [Platform Backends (`../docs/backends.md`)](../docs/backends.md) · [`web-backend.md`](docs/web-backend.md) · [`wasm-js-loader-and-splash.md`](docs/wasm-js-loader-and-splash.md)

## Overview
`:web` is the browser backend for GenericUI, targeting both **Kotlin/Wasm** (`wasmJs`, primary default) and **Kotlin/JS IR** (`js`, automatic fallback). It renders HTML5 DOM elements (`WebDomElement`) styled with Bootstrap 5.3 atop `:common` (no `:system` dependency — `:web` runs on native browser layout and CSS engines), plus a unified root **`./serviceworker.js`** and dual `${appname}.sw.wasm` / `${appname}.sw.js` background worker runtime.

---

## Single-`commonMain` Architecture & `WebLauncher`

Consumer applications write UI and `@MainAppFragment` / `@AppFragment` classes in `src/commonMain/kotlin` and `src/commonMain/resources`. `GenericUiGenerateLaunchersTask` generates `jsMain` and `wasmJsMain` entry points calling `WebLauncher` (and booting Web `@MainServiceWorker` inside `./serviceworker.js` when `WebWorkerGlobalBridge.isWorkerGlobalScope` is `true`):

```kotlin
// Auto-generated in build/generated/genericui/launchers/{jsMain,wasmJsMain}
fun main() {
    val descriptor = GeneratedAppDescriptor.create()
    GenericUI.defaultThemeConfig = descriptor.themeConfig
    // When @MainServiceWorker targets Web:
    if (WebWorkerGlobalBridge.isWorkerGlobalScope) {
        descriptor.resourceRegistryInstaller?.invoke()
        descriptor.providerInstallers.forEach { it.invoke() }
        ServiceWorkerExtension.ensureStarted()
        return
    }
    WebLauncher.launch(descriptor)
}
```

When `styles { globalStyleSheet = "styles/main.scss" }` is configured, `WebStyleSheetManager` links the compiled `.css` in `document.head`. When `genericui { theme { ... } }` is configured, `GenericUiWebDistributionTask` emits build-time `gui/genericui-theme.css` (`<link id="genericui-build-theme-css" rel="stylesheet" href="./gui/genericui-theme.css">`) and `app.setThemeConfig(...)` updates `<style id="genericui-runtime-theme-css">` at runtime.

---

## 60+Hz Hardware `backdrop-filter` (`WebBackdropFilterUtil`)

- [`WebBackdropFilterUtil.applyToElement`](src/commonMain/kotlin/com/nexustools/genericui/web/WebBackdropFilterUtil.kt) powers CSS `backdrop-filter` and `-webkit-backdrop-filter` on `WebStyledContainerImpl` ([`StyledContainer`](../common/src/commonMain/kotlin/com/nexustools/genericui/component/layout/StyledContainer.kt)) and `WebStyledButtonImpl` ([`StyledButton`](../common/src/commonMain/kotlin/com/nexustools/genericui/component/action/StyledButton.kt)), promoting GPU compositor layers via `transform: translateZ(0)` (tracked on `data-backdrop-compositor-promoted`) for 60+Hz hardware compositing.
- [`TextBubble`](../extensions/docs/aichat.md) strips `backdropFilter` via `isTextBubbleComponent()` -> `withoutBackdropFilter()`.

---

## Unified `./serviceworker.js`, `loader.js`, Single-Copy Resources, & Dual `.sw.wasm` / `.sw.js`

- **`loader.js` Post-Preload Registration & Cache Seeding**: [`wasm-js-loader-and-splash.md`](docs/wasm-js-loader-and-splash.md) documents how `loader.js` detects WasmGC, unregisters any stale legacy worker scripts, pre-populates `CacheStorage` (`genericui-offline-<buildHash>`), boots `${baseName}.wasm` + `${baseName}.js` (with JS fallback), hides `#genericui-splash`, and calls `navigator.serviceWorker.register("./serviceworker.js")` **after** preload completes (`registerServiceWorkerIfEnabled()`).
- **Single-Copy Staging Layout**: Static resources reside once at `gui/`, `gui/ext/<extcat>/<ext>/`, and `app/` without duplicate copies.
- **`./serviceworker.js`, `self.GenericUiServiceWorker`, & Dual Worker Bundles**: Unified root `./serviceworker.js` exposes `self.GenericUiServiceWorker` (`buildHash`, `cacheName`, `wasmBases`, `getOfflineResources()`, `registerPlugin(plugin)`) and imports dual `${appname}.sw.wasm` + `${appname}.sw.js` bundles when a Web `@MainServiceWorker` is configured. Kotlin code interacts with the worker host via `WebWorkerGlobalBridge` and from window clients via `WebServiceWorkerClientBridge`.

---

## `WebDomElement` User CSS Class Isolation, `WebCssStyleTranslator`, `ComponentStyle`, & Custom Cursors

1. **Strict Separation of `userClassList` and `enumClassList` (`WebDomElement`)**:
   - `userClassList` is mutated and returned exclusively by `addClass`, `removeClass`, `hasClass`, `getClasses()`, `getClass()`, `setClass`, and `WebDomElement.className`.
   - `enumClassList` holds `ComponentBootstrap` (`getBootstrap()`) utilities and stays invisible to `getClasses()` and `hasClass()`, merging only when syncing the underlying DOM `class` attribute.
2. **`BootstrapType.NONE` Default**: No semantic `btn-*` color class is emitted unless an explicit semantic `BootstrapType` is configured.
3. **Strongly-Typed `ComponentStyle` (`getStyle()`) & `WebCssStyleTranslator`**: Translates typed fields and 128-bit `CssProperty` `!important` bitmasks to inline DOM CSS properties with zero string-keyed style maps.
4. **Custom Cursors (`CssCustomCursor`)**: Translates PNG/SVG/`ImageBuffer` cursors + `(hotspotX, hotspotY)` into CSS `cursor: url(...) <hotspotX> <hotspotY>, <fallback>`.

---

## Stylesheets, `ThemeMode.AUTO`, History, & Chrome Rules

- **`WebStyleSheetManager`**: Manages dynamic `<link rel="stylesheet">` tags, `ThemeMode.AUTO` (`prefers-color-scheme: dark` -> `data-bs-theme="light" | "dark"`), build-time `gui/genericui-theme.css`, and runtime `<style id="genericui-runtime-theme-css">`.
- **`WebFragmentHistoryBridge`**: Maps `FragmentHostFragment` navigation, `args`, and `onSaveState` onto URL `#<tag>` hashes and `window.history.state` (`popstate`).
- **`WebWindowImpl` & `WebNavbarImpl`**: Reports `TitleCapabilities(isTitleBarRequired = false, titleBarRendersAsNavbar = true, menuBarRendersAsNavbar = false, menuBarMergesIntoTitleNavbar = true)`, hiding chrome when neither `TitleBar` nor `MenuBar` is set and rendering `TitleBar` children once (`mountedInTitleBar = true`).

---

## Bare-Metal Browser Async I/O, `PreferenceStore`, `indexedDB`, & Networking

- **`PreferenceStore` (`WebPreferenceStoreImpl`)**: Backed by `window.localStorage` under strict `"genericui:<key>"` prefixing (`storage` event listener for cross-tab sync).
- **`IFileSystem` & `UserDirectory`**: `FileSystem` uses the File System Access API (`FileSystemAvailability.WithPermission`, `<input type="file">`/`<a download>` fallback); `ConfigDirectory` / `CacheDirectory` (`WebUserDirectoryNativeImpl`) persist in `"genericui_user_dirs:<appName>"` (`window.indexedDB`) with `FileSystemAvailability.Always`.
- **`Database` (`WebDatabaseNativeImpl`)**: Stores structured tables under `"genericui_db:<databaseName>"` and object stores `"tbl:<tableName>"` in `window.indexedDB` so user directories and tables never collide.
- **`Network`, `HttpClient`, `WebSocket`, & `isOffline`**: Reports `Network.supportsTcp() == false` and `Network.supportsUdp() == false`; implements `HttpClient` via `window.fetch()`, `WebSocket` / `SocketIoClient` via browser `WebSocket`, and `IApplication.isOffline` via `navigator.onLine` + `"online"`/`"offline"` events.

---

## Detailed Documentation
- [Web Backend Architecture (`docs/web-backend.md`)](docs/web-backend.md)
- [Wasm / JS Loader & Splash Screen (`docs/wasm-js-loader-and-splash.md`)](docs/wasm-js-loader-and-splash.md)
