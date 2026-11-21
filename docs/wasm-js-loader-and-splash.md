# Wasm-First / JS Loader (`loader.js`), Root `./serviceworker.js`, Resource Layout, & Splash Screen

> **Module Guide**: [**`:web` (`../README.md`)**](../README.md) | **Related**: [`web-backend.md`](web-backend.md) · [`../../docs/backends.md`](../../docs/backends.md)

## Overview
`GenericUiWebDistributionTask` (alongside `GenericUiGenerateSplashTask`) packages a self-contained Web distribution featuring `index.html`, **`loader.js`** (WasmGC-first loader with automatic JS IR fallback and progress reporting to `#genericui-splash`), unified root **`./serviceworker.js`**, single-copy resource folders (`gui/`, `gui/ext/<extcat>/<ext>/`, `app/`), and optional dual `${appname}.sw.wasm` + `${appname}.sw.js` Service Worker bundles.

---

## Distribution Root & Single-Copy Resource Layout

```text
dist/
├── index.html                        # Mounts #genericui-splash, #genericui-root, gui/genericui-theme.css, & loader.js
├── loader.js                         # WasmGC/JS loader, offline CacheStorage preloader, & post-preload ./serviceworker.js registration
├── serviceworker.js                  # Unified root Service Worker (self.GenericUiServiceWorker + offline cache + SW plugins)
├── ${appname}.wasm / ${appname}.js   # Primary Kotlin/WasmGC app bundle (+ Kotlin/JS fallback bundle)
├── ${appname}.sw.wasm / ${appname}.sw.js  # Optional dual Wasm/JS worker bundles when @MainServiceWorker targets Web
├── resources.json                    # Preloadable resource manifest + build hash
├── genericui-namespace.xml
├── gui/                              # Bootstrap 5.3 CSS/JS, Bootstrap Icons, loading.svg, genericui.css, genericui-theme.css
│   └── ext/<extcat>/<ext>/           # Single-copy per-extension assets (no duplicate staging directories)
└── app/                              # Single-copy application resources & stylesheets
```

---

## How `loader.js` & `./serviceworker.js` Execute at Startup

1. **Legacy Cleanup (`unregisterLegacyServiceWorkers()`)**:
   - Before registering the unified worker, `loader.js` proactively checks `navigator.serviceWorker.getRegistrations()` and unregisters any legacy service worker script outside root `./serviceworker.js`.
2. **Offline Resource Preload & `CacheStorage` Seeding**:
   - `loader.js` fetches assets listed in `OFFLINE_RESOURCES` / `resources.json` while animating the `#genericui-splash` progress indicator and seeds `caches.open("genericui-offline-" + BUILD_HASH)` directly from the main thread before Service Worker interception begins.
3. **WasmGC-First Boot with Automatic Kotlin/JS IR Fallback**:
   - Detects WebAssembly Garbage Collection (WasmGC) support in the browser.
   - If supported, loads `${baseName}.wasm` + `${baseName}.js`; otherwise falls back transparently to the Kotlin/JS IR bundle.
   - Once `WebLauncher.launch(...)` mounts the initial `@MainAppFragment` into `#genericui-root`, `window.__genericuiHideSplash()` fades out and removes `#genericui-splash`.
4. **Post-Preload `./serviceworker.js` Registration (`registerServiceWorkerIfEnabled()`)**:
   - **After** asset preload finishes, `loader.js` calls `navigator.serviceWorker.register("./serviceworker.js")`.
   - Inside `./serviceworker.js`, `self.GenericUiServiceWorker` (`buildHash`, `cacheName`, `wasmBases`, `getOfflineResources()`, `registerPlugin(plugin)`) deduplicates already-seeded URLs via `cache.match(url, { ignoreSearch: true })`, loads any configured `SW_WASM_BASES` via `importScripts("./" + base + ".sw.js")`, and bridges `@MainServiceWorker` execution to Kotlin via `WebWorkerGlobalBridge`.
