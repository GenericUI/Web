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

When `styles { globalStyleSheet = "styles/main.scss" }` is configured, [`WebStyleSheetManager`](src/commonMain/kotlin/com/nexustools/genericui/web/WebStyleSheetManager.kt) mounts precompiled `.css` URLs directly as `<link rel="stylesheet">` tags in `document.head` (or child `<iframe>`s). `:web` performs **zero** runtime SCSS compilation, embeds **zero** raw `.scss`/`.sass` source files in packaged distributions, and compiles **zero** Kotlin `BlinkStyleSheet` / `PrecompiledStyleSheet` stylesheet objects—in production Web builds CSS is minified (`minifyCssSafely`) while development builds emit `.css.map` source maps (`emitSourceMaps = true`). GenericUI libraries (`:common`, `:extensions:*`) NEVER pre-compile or embed `theme.scss` into library artifacts (packaging only raw `META-INF/genericui/themes/<scopeId>.scss` & `META-INF/genericui/module-resources/<scopeId>.json` templates); **only the consumer application's `:gradle-plugin` build (`GenericUiWebDistributionTask`)** extracts those templates, substitutes the app's `genericui { theme { ... } }` variables (`$primary`, `$accent`, `$surface`, `rgba($accent, ...)`, etc.), and emits build-time `gui/genericui-theme.css` (`<link id="genericui-build-theme-css" rel="stylesheet" href="./gui/genericui-theme.css">`) solely into the consumer app distribution, while `app.setThemeConfig(...)` updates `<style id="genericui-runtime-theme-css">` at runtime.

---

## 60+Hz Hardware `backdrop-filter` (`WebBackdropFilterUtil`)

- [`WebBackdropFilterUtil.applyToElement`](src/commonMain/kotlin/com/nexustools/genericui/web/WebBackdropFilterUtil.kt) powers CSS `backdrop-filter` and `-webkit-backdrop-filter` on `WebStyledContainerImpl` ([`StyledContainer`](../common/src/commonMain/kotlin/com/nexustools/genericui/component/layout/StyledContainer.kt)), [`Composite`](../common/src/commonMain/kotlin/com/nexustools/genericui/component/layout/Composite.kt) (which uses `StyledContainerNativeImpl` with zero custom `*NativeImpl`, including [`StyledSlider`](../common/src/commonMain/kotlin/com/nexustools/genericui/component/form/StyledSlider.kt) and `:extensions:media:media`'s `SeekBar` / `ExpandingVolumeSlider`), `WebStyledComponentImpl` ([`StyledComponent`](../common/src/commonMain/kotlin/com/nexustools/genericui/component/display/StyledComponent.kt)), and `WebStyledButtonImpl` ([`StyledButton`](../common/src/commonMain/kotlin/com/nexustools/genericui/component/action/StyledButton.kt)), promoting GPU compositor layers via `transform: translateZ(0)` (tracked on `data-backdrop-compositor-promoted`) for 60+Hz hardware compositing.
- **Namespace Tags, `style.scss`-First Rules, & Containing-Block Parity**: `genericui-namespace.xml` (`common/src/commonMain/resources/xml/genericui-namespace.xml` and `web/src/commonMain/resources/templates/genericui-namespace.xml`, kept 100% byte-for-byte identical) declares `<genericui:composite>`, `<genericui:spacer>`, `<genericui:styled-container>`, `<genericui:layered-container>`, `<genericui:styled-component>`, and `<genericui:styled-slider>`. Static visuals, `:hover`/`:focus`/`:active`/`:disabled` states, `position: absolute` layouts (resolved against the proximal `position: relative` ancestor or viewport, matching `:system`), `transform: translate(...)`, `z-index`, `pointer-events: none`, and `.hidden` CSS `@keyframes` overlay fades live cleanly in `.scss` / compiled `.css` (never via direct Kotlin styles beyond runtime-dynamic `%` values).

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
2. **`BootstrapType.NONE` Default & Strict Control Boundary**: No semantic `btn-*` / color class is emitted unless an explicit semantic `BootstrapType` is configured — and among control components, **ONLY `Button` and `Button` subclasses (`Button`, `IconButton`, `ToggleButton`, `FloatingActionButton`, `StyledButton`)** support `BootstrapType` (plus Bootstrap-specific non-control classes `Badge`, `Alert`, `Banner`, `Toast`, `Card`, `ListGroup`, `ListGroupItem`, `Jumbotron`, `Well`), while `DropdownButton`, `SplitDropdownButton`, `ProgressBar`, `Spinner`, `StyledSlider`, `Composite`, and all other non-`Button` controls MUST NOT support `BootstrapType`.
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
