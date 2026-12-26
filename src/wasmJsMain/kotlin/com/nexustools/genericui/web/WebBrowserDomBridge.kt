@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.nexustools.genericui.web

import com.nexustools.genericui.component.dialog.SelectedFile
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.event.KeyEvent
import com.nexustools.genericui.event.PointerEvent
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.res.DataUrlCodec
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

@JsFun("() => typeof document !== 'undefined' && typeof window !== 'undefined'")
private external fun wasmIsBrowserEnv(): Boolean

@JsFun("(peer) => { " +
    "const target = peer || (typeof document !== 'undefined' ? document.documentElement : null); " +
    "if (target && typeof target.requestFullscreen === 'function') { " +
    "  try { const p = target.requestFullscreen(); if (p && typeof p.catch === 'function') p.catch(() => {}); return true; } catch (_e) { return false; } " +
    "} return false; }")
private external fun wasmRequestElementFullscreen(peer: JsAny?): Boolean

@JsFun("() => { " +
    "if (typeof document !== 'undefined' && document.fullscreenElement && typeof document.exitFullscreen === 'function') { " +
    "  try { const p = document.exitFullscreen(); if (p && typeof p.catch === 'function') p.catch(() => {}); return true; } catch (_e) { return false; } " +
    "} return true; }")
private external fun wasmExitFullscreen(): Boolean

@JsFun("(onFullscreenChanged) => { " +
    "if (typeof document === 'undefined' || typeof document.addEventListener !== 'function') return; " +
    "const notify = () => { " +
    "  const fsEl = document.fullscreenElement || document.webkitFullscreenElement || null; " +
    "  onFullscreenChanged(!!fsEl); " +
    "}; " +
    "document.addEventListener('fullscreenchange', notify); " +
    "document.addEventListener('webkitfullscreenchange', notify); " +
    "}")
private external fun wasmRegisterFullscreenChange(onFullscreenChanged: (Boolean) -> Unit)

@JsFun("(peer, src, onLoaded, onError) => { " +
    "try { " +
    "  peer.style.display = 'none'; " +
    "  peer.style.position = 'fixed'; " +
    "  peer.style.width = '0px'; " +
    "  peer.style.height = '0px'; " +
    "  peer.style.pointerEvents = 'none'; " +
    "  peer.setAttribute('aria-hidden', 'true'); " +
    "  let settled = false; " +
    "  const finishLoad = () => { " +
    "    if (settled) return; settled = true; " +
    "    const w = (peer.naturalWidth && peer.naturalWidth > 0) ? (peer.naturalWidth | 0) : 64; " +
    "    const h = (peer.naturalHeight && peer.naturalHeight > 0) ? (peer.naturalHeight | 0) : 64; " +
    "    peer.setAttribute('data-complete', 'true'); " +
    "    peer.setAttribute('data-natural-width', String(w)); " +
    "    peer.setAttribute('data-natural-height', String(h)); " +
    "    onLoaded(w, h); " +
    "  }; " +
    "  const finishError = () => { " +
    "    if (settled) return; settled = true; " +
    "    peer.setAttribute('data-error', 'true'); " +
    "    onError('Failed to load HTMLImageElement: ' + src); " +
    "  }; " +
    "  peer.addEventListener('load', finishLoad); " +
    "  peer.addEventListener('error', finishError); " +
    "  peer.setAttribute('src', src); " +
    "  if ((peer.complete && peer.naturalWidth && peer.naturalWidth > 0) || src.toLowerCase().indexOf('data:') === 0) { " +
    "    finishLoad(); " +
    "  } " +
    "  return true; " +
    "} catch (_e) { return false; } " +
    "}")
private external fun wasmBindInvisibleImageLoader(
    peer: JsAny,
    src: String,
    onLoaded: (Int, Int) -> Unit,
    onError: (String) -> Unit
): Boolean

@JsFun("(tagName, isSvg) => isSvg ? document.createElementNS('http://www.w3.org/2000/svg', tagName) : document.createElement(tagName)")
private external fun wasmCreateElement(tagName: String, isSvg: Boolean): JsAny

@JsFun("(oldPeer) => { " +
    "const doc = document; " +
    "const attach = () => { " +
    "  const loader = doc.querySelector('body > .loader'); " +
    "  if (loader && loader.parentNode) loader.parentNode.removeChild(loader); " +
    "  let el = (doc.getElementsByTagName('genericui:app') && doc.getElementsByTagName('genericui:app').item(0)) || doc.querySelector('genericui\\\\:app'); " +
    "  if (!el && doc.body) { el = doc.createElement('genericui:app'); doc.body.appendChild(el); } " +
    "  if (el) { " +
    "    if (typeof el.hasAttribute === 'function') { " +
    "      if (el.hasAttribute('id')) el.removeAttribute('id'); " +
    "      if (el.hasAttribute('data-bs-theme')) el.removeAttribute('data-bs-theme'); " +
    "    } " +
    "    if (oldPeer && oldPeer !== el) { " +
    "      while (oldPeer.firstChild) { el.appendChild(oldPeer.firstChild); } " +
    "    } " +
    "  } " +
    "}; " +
    "if (doc.body) attach(); else doc.addEventListener('DOMContentLoaded', attach); " +
    "return (doc.getElementsByTagName('genericui:app') && doc.getElementsByTagName('genericui:app').item(0)) || doc.querySelector('genericui\\\\:app') || oldPeer || doc.createElement('genericui:app'); " +
    "}")
private external fun wasmBindRoot(oldPeer: JsAny?): JsAny

@JsFun("(peer, peerId) => { peer.__genericUiPeerId = peerId; }")
private external fun wasmSetPeerId(peer: JsAny, peerId: Int)

@JsFun("(hasPopupFn, onDownFn, onUpFn, onClickFn) => { " +
    "try { " +
    "  const win = typeof window !== 'undefined' ? window : null; " +
    "  if (!win || win.__genericUiPopupCaptureInstalled) return; " +
    "  win.__genericUiPopupCaptureInstalled = true; " +
    "  const findPid = (t) => { " +
    "    let cur = t; " +
    "    while (cur) { " +
    "      if (typeof cur.__genericUiPeerId === 'number') return cur.__genericUiPeerId | 0; " +
    "      cur = cur.parentElement || cur.parentNode; " +
    "    } " +
    "    return 0; " +
    "  }; " +
    "  const stopEv = (ev) => { " +
    "    if (!ev) return; " +
    "    if (typeof ev.preventDefault === 'function') ev.preventDefault(); " +
    "    if (typeof ev.stopPropagation === 'function') ev.stopPropagation(); " +
    "    if (typeof ev.stopImmediatePropagation === 'function') ev.stopImmediatePropagation(); " +
    "  }; " +
    "  const handleDown = (ev) => { " +
    "    const cx = (ev && typeof ev.clientX === 'number') ? ev.clientX : ((ev && ev.touches && ev.touches[0]) ? (ev.touches[0].clientX || 0) : NaN); " +
    "    const cy = (ev && typeof ev.clientY === 'number') ? ev.clientY : ((ev && ev.touches && ev.touches[0]) ? (ev.touches[0].clientY || 0) : NaN); " +
    "    if (onDownFn(cx, cy, findPid(ev ? ev.target : null))) stopEv(ev); " +
    "  }; " +
    "  const handleUp = (ev) => { " +
    "    const cx = (ev && typeof ev.clientX === 'number') ? ev.clientX : NaN; " +
    "    const cy = (ev && typeof ev.clientY === 'number') ? ev.clientY : NaN; " +
    "    if (onUpFn(cx, cy, findPid(ev ? ev.target : null))) stopEv(ev); " +
    "  }; " +
    "  const handleClick = (ev) => { " +
    "    const cx = (ev && typeof ev.clientX === 'number') ? ev.clientX : NaN; " +
    "    const cy = (ev && typeof ev.clientY === 'number') ? ev.clientY : NaN; " +
    "    if (onClickFn(cx, cy, findPid(ev ? ev.target : null))) stopEv(ev); " +
    "  }; " +
    "  win.addEventListener('pointerdown', handleDown, true); " +
    "  win.addEventListener('mousedown', handleDown, true); " +
    "  win.addEventListener('touchstart', handleDown, true); " +
    "  win.addEventListener('contextmenu', handleDown, true); " +
    "  win.addEventListener('pointerup', handleUp, true); " +
    "  win.addEventListener('mouseup', handleUp, true); " +
    "  win.addEventListener('click', handleClick, true); " +
    "} catch (_e) {} }")
private external fun wasmEnsurePopupCaptureListenersInstalled(
    hasPopupFn: () -> Boolean,
    onDownFn: (Float, Float, Int) -> Boolean,
    onUpFn: (Float, Float, Int) -> Boolean,
    onClickFn: (Float, Float, Int) -> Boolean
)

@JsFun("(peer, onClick, onFocus, onBlur, onDblClick, onMouseEnter, onMouseLeave, onInput, onChange, onCancel, onWheel, onLoad, onError, onScroll) => { " +
    "const isEditable = (el) => { " +
    "  if (!el || !el.tagName) return false; " +
    "  if (el.isContentEditable) return true; " +
    "  const tag = String(el.tagName).toLowerCase(); " +
    "  if (tag === 'textarea') return !el.readOnly && !el.disabled; " +
    "  if (tag === 'select') return !el.disabled; " +
    "  if (tag === 'input') { " +
    "    if (el.readOnly || el.disabled) return false; " +
    "    const t = String(el.getAttribute('type') || el.type || 'text').toLowerCase(); " +
    "    return t !== 'range' && t !== 'button' && t !== 'checkbox' && t !== 'radio' && t !== 'submit' && t !== 'reset' && t !== 'file' && t !== 'color' && t !== 'image'; " +
    "  } " +
    "  return false; " +
    "}; " +
    "peer.addEventListener('click', (ev) => { " +
    "  let cur = ev ? ev.target : null; let pid = 0; " +
    "  while (cur) { if (typeof cur.__genericUiPeerId === 'number') { pid = cur.__genericUiPeerId | 0; break; } cur = cur.parentElement || cur.parentNode; } " +
    "  const isDirect = !ev || !ev.target || ev.target === peer; " +
    "  onClick(pid, isDirect); " +
    "}); " +
    "peer.addEventListener('focus', () => { onFocus(isEditable(peer)); }); " +
    "peer.addEventListener('blur', () => { onBlur(isEditable(peer)); }); " +
    "peer.addEventListener('dblclick', () => { onDblClick(); }); " +
    "peer.addEventListener('mouseenter', () => { onMouseEnter(); }); " +
    "peer.addEventListener('mouseleave', () => { onMouseLeave(); }); " +
    "peer.addEventListener('input', () => { " +
    "  const v = typeof peer.value === 'string' ? peer.value : ''; " +
    "  const c = typeof peer.checked === 'boolean' ? peer.checked : false; " +
    "  onInput(v, c); " +
    "}); " +
    "peer.addEventListener('change', () => { " +
    "  const v = typeof peer.value === 'string' ? peer.value : ''; " +
    "  const c = typeof peer.checked === 'boolean' ? peer.checked : false; " +
    "  onChange(v, c); " +
    "}); " +
    "peer.addEventListener('cancel', () => { onCancel(); }); " +
    "peer.addEventListener('wheel', (ev) => { " +
    "  const cx = ev.clientX || 0; const cy = ev.clientY || 0; " +
    "  let rl = 0; let rt = 0; " +
    "  if (typeof peer.getBoundingClientRect === 'function') { " +
    "    const r = peer.getBoundingClientRect(); " +
    "    if (r && typeof r.left === 'number' && typeof r.top === 'number') { rl = r.left; rt = r.top; } " +
    "  } " +
    "  if (onWheel(cx, cy, rl, rt, ev.deltaX || 0, ev.deltaY || 0, ev.deltaZ || 0, !!ev.shiftKey, !!ev.ctrlKey, !!ev.altKey, !!ev.metaKey) && ev && typeof ev.stopPropagation === 'function') { " +
    "    ev.stopPropagation(); " +
    "  } " +
    "}); " +
    "peer.addEventListener('load', () => { onLoad(); }); " +
    "peer.addEventListener('error', () => { onError(); }); " +
    "peer.addEventListener('scroll', () => { " +
    "  onScroll(peer.scrollTop || 0, peer.scrollLeft || 0, peer.clientWidth || 0, peer.clientHeight || 0, peer.scrollWidth || 0, peer.scrollHeight || 0); " +
    "}); " +
    "}")
private external fun wasmAttachBasicListeners(
    peer: JsAny,
    onClick: (Int, Boolean) -> Unit,
    onFocus: (Boolean) -> Unit,
    onBlur: (Boolean) -> Unit,
    onDblClick: () -> Unit,
    onMouseEnter: () -> Unit,
    onMouseLeave: () -> Unit,
    onInput: (String, Boolean) -> Unit,
    onChange: (String, Boolean) -> Unit,
    onCancel: () -> Unit,
    onWheel: (Float, Float, Float, Float, Float, Float, Float, Boolean, Boolean, Boolean, Boolean) -> Boolean,
    onLoad: () -> Unit,
    onError: () -> Unit,
    onScroll: (Double, Double, Int, Int, Int, Int) -> Unit
)

@JsFun("(peer, hasContextMenuListener, onContextMenu, onLongPressContextMenu, onPointerDown, onPointerMove, onPointerUp, onKeyDown, onKeyUp) => { " +
    "const rectOrigin = () => { " +
    "  if (typeof peer.getBoundingClientRect === 'function') { " +
    "    const r = peer.getBoundingClientRect(); " +
    "    if (r && typeof r.left === 'number' && typeof r.top === 'number') return [r.left, r.top]; " +
    "  } " +
    "  return [0, 0]; " +
    "}; " +
    "const ptr = (ev, defBtn, cb) => { " +
    "  const cx = ev.clientX || 0; const cy = ev.clientY || 0; " +
    "  const ro = rectOrigin(); " +
    "  const pid = typeof ev.pointerId === 'number' ? (ev.pointerId | 0) : 0; " +
    "  const pres = typeof ev.pressure === 'number' ? ev.pressure : 0.5; " +
    "  const cc = (typeof ev.detail === 'number' && ev.detail > 0) ? (ev.detail | 0) : 1; " +
    "  const flags = (ev.shiftKey ? 1 : 0) | (ev.ctrlKey ? 2 : 0) | (ev.altKey ? 4 : 0) | (ev.metaKey ? 8 : 0) | ((typeof ev.isPrimary === 'boolean' ? ev.isPrimary : true) ? 16 : 0); " +
    "  if (cb(cx, cy, ro[0], ro[1], typeof ev.button === 'number' ? ev.button : defBtn, ev.buttons || 0, pres, pid, cc, flags) && ev && typeof ev.stopPropagation === 'function') { " +
    "    ev.stopPropagation(); " +
    "  } " +
    "}; " +
    "const isEditable = (el) => { " +
    "  if (!el || !el.tagName) return false; " +
    "  if (el.isContentEditable) return true; " +
    "  const tag = String(el.tagName).toLowerCase(); " +
    "  if (tag === 'textarea') return !el.readOnly && !el.disabled; " +
    "  if (tag === 'select') return !el.disabled; " +
    "  if (tag === 'input') { " +
    "    if (el.readOnly || el.disabled) return false; " +
    "    const t = String(el.getAttribute('type') || el.type || 'text').toLowerCase(); " +
    "    return t !== 'range' && t !== 'button' && t !== 'checkbox' && t !== 'radio' && t !== 'submit' && t !== 'reset' && t !== 'file' && t !== 'color' && t !== 'image'; " +
    "  } " +
    "  return false; " +
    "}; " +
    "let lpTimer = null; let lpFired = false; let startX = 0; let startY = 0; " +
    "const cancelLp = () => { if (lpTimer !== null) { window.clearTimeout(lpTimer); lpTimer = null; } }; " +
    "peer.addEventListener('contextmenu', (ev) => { " +
    "  if (!peer.disabled && hasContextMenuListener()) { " +
    "    if (typeof ev.preventDefault === 'function') ev.preventDefault(); " +
    "    if (lpFired) { lpFired = false; if (typeof ev.stopPropagation === 'function') ev.stopPropagation(); } else { ptr(ev, 2, onContextMenu); } " +
    "  } " +
    "}); " +
    "peer.addEventListener('touchstart', (ev) => { " +
    "  cancelLp(); lpFired = false; " +
    "  if (!peer.disabled && hasContextMenuListener() && ev.touches && ev.touches.length === 1) { " +
    "    startX = ev.touches[0].clientX || 0; startY = ev.touches[0].clientY || 0; " +
    "    lpTimer = window.setTimeout(() => { " +
    "      lpTimer = null; " +
    "      if (!peer.disabled && hasContextMenuListener()) { lpFired = true; const ro = rectOrigin(); onLongPressContextMenu(startX, startY, ro[0], ro[1]); } " +
    "    }, 500); " +
    "  } " +
    "}); " +
    "peer.addEventListener('touchmove', (ev) => { " +
    "  if (lpTimer !== null) { " +
    "    if (!ev.touches || ev.touches.length !== 1) { cancelLp(); } else { " +
    "      const dx = (ev.touches[0].clientX || 0) - startX; const dy = (ev.touches[0].clientY || 0) - startY; " +
    "      if (dx * dx + dy * dy > 100) cancelLp(); " +
    "    } " +
    "  } " +
    "}); " +
    "peer.addEventListener('touchend', (ev) => { " +
    "  cancelLp(); " +
    "  if (lpFired) { if (typeof ev.preventDefault === 'function') ev.preventDefault(); lpFired = false; } " +
    "}); " +
    "peer.addEventListener('touchcancel', () => { cancelLp(); lpFired = false; }); " +
    "peer.addEventListener('pointerdown', (ev) => ptr(ev, 0, onPointerDown)); " +
    "peer.addEventListener('pointermove', (ev) => ptr(ev, 0, onPointerMove)); " +
    "peer.addEventListener('pointerup', (ev) => ptr(ev, 0, onPointerUp)); " +
    "const key = (ev, cb) => { " +
    "  const k = typeof ev.key === 'string' ? ev.key : ''; " +
    "  const c = typeof ev.code === 'string' ? ev.code : k; " +
    "  const ed = isEditable(ev ? ev.target : null) || (typeof document !== 'undefined' && isEditable(document.activeElement)); " +
    "  const win = typeof window !== 'undefined' ? window : globalThis; " +
    "  let eid = ev && typeof ev.__genericUiKeyEventId === 'number' ? (ev.__genericUiKeyEventId | 0) : 0; " +
    "  if (!eid) { " +
    "    eid = ((win.__genericUiNextKeyEventId || 0) + 1) | 0; " +
    "    if (eid <= 0) eid = 1; " +
    "    win.__genericUiNextKeyEventId = eid; " +
    "    try { if (ev) ev.__genericUiKeyEventId = eid; } catch (_e) {} " +
    "  } " +
    "  const flags = cb(eid, k, c, !!ev.shiftKey, !!ev.ctrlKey, !!ev.altKey, !!ev.metaKey, !!ev.repeat, ed) | 0; " +
    "  if ((flags & 2) !== 0 && ev && typeof ev.preventDefault === 'function') ev.preventDefault(); " +
    "  if ((flags & 1) !== 0 && ev && typeof ev.stopPropagation === 'function') ev.stopPropagation(); " +
    "}; " +
    "peer.addEventListener('keydown', (ev) => { if (ev && ev.__genericUiShortcutConsumed) return; if (peer.tagName && String(peer.tagName).toLowerCase() === 'genericui:window') ev.__genericUiHandledByWindowPeer = true; key(ev, onKeyDown); }); " +
    "peer.addEventListener('keyup', (ev) => { if (peer.tagName && String(peer.tagName).toLowerCase() === 'genericui:window') ev.__genericUiHandledByWindowPeer = true; key(ev, onKeyUp); }); " +
    "}")
private external fun wasmAttachInputListeners(
    peer: JsAny,
    hasContextMenuListener: () -> Boolean,
    onContextMenu: (Float, Float, Float, Float, Int, Int, Float, Int, Int, Int) -> Boolean,
    onLongPressContextMenu: (Float, Float, Float, Float) -> Unit,
    onPointerDown: (Float, Float, Float, Float, Int, Int, Float, Int, Int, Int) -> Boolean,
    onPointerMove: (Float, Float, Float, Float, Int, Int, Float, Int, Int, Int) -> Boolean,
    onPointerUp: (Float, Float, Float, Float, Int, Int, Float, Int, Int, Int) -> Boolean,
    onKeyDown: (Int, String, String, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Int,
    onKeyUp: (Int, String, String, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Int
)

@JsFun("(onResize) => { " +
    "const getW = () => { " +
    "  const iw = window.innerWidth || 0; " +
    "  const cw = (document.documentElement && document.documentElement.clientWidth) ? document.documentElement.clientWidth : 0; " +
    "  const vvw = (window.visualViewport && window.visualViewport.width) ? (window.visualViewport.width | 0) : 0; " +
    "  const arr = [iw, cw, vvw].filter((n) => n > 0); " +
    "  return arr.length > 0 ? Math.min.apply(null, arr) : 1280; " +
    "}; " +
    "const getH = () => { " +
    "  const ih = window.innerHeight || 0; " +
    "  const ch = (document.documentElement && document.documentElement.clientHeight) ? document.documentElement.clientHeight : 0; " +
    "  const vvh = (window.visualViewport && window.visualViewport.height) ? (window.visualViewport.height | 0) : 0; " +
    "  const arr = [ih, ch, vvh].filter((n) => n > 0); " +
    "  return arr.length > 0 ? Math.min.apply(null, arr) : 720; " +
    "}; " +
    "const notify = () => { onResize(getW(), getH()); }; " +
    "window.addEventListener('resize', notify); " +
    "window.addEventListener('orientationchange', notify); " +
    "if (window.visualViewport && typeof window.visualViewport.addEventListener === 'function') { " +
    "  window.visualViewport.addEventListener('resize', notify); " +
    "} " +
    "}")
private external fun wasmRegisterWindowResize(onResize: (Int, Int) -> Unit)

@JsFun("(block) => { " +
    "if (typeof window.requestAnimationFrame === 'function') window.requestAnimationFrame(() => block()); " +
    "else if (typeof window.setTimeout === 'function') window.setTimeout(() => block(), 0); " +
    "else block(); " +
    "}")
private external fun wasmSchedulePostLayout(block: () -> Unit)

@JsFun("(callback) => { " +
    "if (typeof window !== 'undefined' && typeof window.requestAnimationFrame === 'function') { " +
    "  return window.requestAnimationFrame((ts) => { " +
    "    const ms = (typeof ts === 'number') ? ts : ((typeof performance !== 'undefined' && typeof performance.now === 'function') ? performance.now() : Date.now()); " +
    "    callback(ms); " +
    "  }) | 0; " +
    "} " +
    "if (typeof setTimeout === 'function') { " +
    "  const g = typeof globalThis !== 'undefined' ? globalThis : {}; " +
    "  if (!g.__genericUiRafFallbacks) g.__genericUiRafFallbacks = new Map(); " +
    "  const nextId = ((g.__genericUiNextRafId || 0) + 1) | 0; " +
    "  const finalId = nextId > 0 ? nextId : 1; " +
    "  g.__genericUiNextRafId = finalId; " +
    "  const timer = setTimeout(() => { " +
    "    g.__genericUiRafFallbacks.delete(finalId); " +
    "    const ms = (typeof performance !== 'undefined' && typeof performance.now === 'function') ? performance.now() : Date.now(); " +
    "    callback(ms); " +
    "  }, 16); " +
    "  g.__genericUiRafFallbacks.set(finalId, timer); " +
    "  return finalId; " +
    "} " +
    "return -1; }")
private external fun wasmRequestAnimationFrameTimestamped(callback: (Double) -> Unit): Int

@JsFun("(handle) => { " +
    "if (handle <= 0) return false; " +
    "if (typeof window !== 'undefined' && typeof window.requestAnimationFrame === 'function' && typeof window.cancelAnimationFrame === 'function') { " +
    "  window.cancelAnimationFrame(handle); return true; " +
    "} " +
    "const g = typeof globalThis !== 'undefined' ? globalThis : null; " +
    "const map = g && g.__genericUiRafFallbacks; " +
    "if (map && map.has(handle)) { " +
    "  const timer = map.get(handle); " +
    "  map.delete(handle); " +
    "  if (typeof clearTimeout === 'function') clearTimeout(timer); " +
    "  return true; " +
    "} " +
    "return false; }")
private external fun wasmCancelAnimationFrame(handle: Int): Boolean

@JsFun("(peer, cssProp, hasFrom, fromVal, toVal, durationMs, delayMs, timingCss, onComplete) => { " +
    "try { " +
    "  if (!peer) return false; " +
    "  const camelProp = cssProp.replace(/-([a-z])/g, (_, ch) => ch.toUpperCase()); " +
    "  if (!peer.__genericUiActiveAnimations) peer.__genericUiActiveAnimations = {}; " +
    "  const activeMap = peer.__genericUiActiveAnimations; " +
    "  const prev = activeMap[camelProp]; " +
    "  let resolvedFrom = hasFrom ? fromVal : null; " +
    "  if (prev) { " +
    "    try { " +
    "      if (typeof window !== 'undefined' && typeof window.getComputedStyle === 'function') { " +
    "        const cs = window.getComputedStyle(peer); " +
    "        if (cs && cs[camelProp] !== undefined && cs[camelProp] !== '') resolvedFrom = String(cs[camelProp]); " +
    "      } " +
    "    } catch (_e) {} " +
    "    delete activeMap[camelProp]; " +
    "    try { if (typeof prev.cancel === 'function') prev.cancel(); } catch (_e) {} " +
    "  } " +
    "  const dur = durationMs > 0 ? durationMs : 0; " +
    "  const del = delayMs > 0 ? delayMs : 0; " +
    "  if (dur === 0 && del === 0) { " +
    "    try { if (peer.style && typeof peer.style.setProperty === 'function') peer.style.setProperty(cssProp, toVal); } catch (_e) {} " +
    "    onComplete(true); " +
    "    return true; " +
    "  } " +
    "  if (typeof peer.animate === 'function') { " +
    "    const kfTo = {}; kfTo[camelProp] = toVal; " +
    "    const keyframes = (resolvedFrom !== null && resolvedFrom !== undefined && resolvedFrom !== '') " +
    "      ? (() => { const kfFrom = {}; kfFrom[camelProp] = resolvedFrom; return [kfFrom, kfTo]; })() " +
    "      : [kfTo]; " +
    "    let settled = false; let safetyTimer = null; " +
    "    const anim = peer.animate(keyframes, { duration: dur, delay: del, easing: timingCss || 'ease', fill: 'both' }); " +
    "    const entry = { anim: anim, cancel: null }; " +
    "    const settle = (commitFinal) => { " +
    "      if (settled) return; settled = true; " +
    "      if (safetyTimer !== null && typeof clearTimeout === 'function') { clearTimeout(safetyTimer); safetyTimer = null; } " +
    "      if (activeMap[camelProp] === entry) delete activeMap[camelProp]; " +
    "      if (commitFinal) { " +
    "        try { if (peer.style && typeof peer.style.setProperty === 'function') peer.style.setProperty(cssProp, toVal); } catch (_e) {} " +
    "        try { if (typeof anim.cancel === 'function') anim.cancel(); } catch (_e) {} " +
    "      } " +
    "      onComplete(commitFinal); " +
    "    }; " +
    "    entry.cancel = () => { " +
    "      try { if (typeof anim.cancel === 'function') anim.cancel(); } catch (_e) {} " +
    "      settle(false); " +
    "    }; " +
    "    anim.onfinish = () => settle(true); " +
    "    anim.oncancel = () => settle(false); " +
    "    activeMap[camelProp] = entry; " +
    "    if (typeof setTimeout === 'function') { " +
    "      safetyTimer = setTimeout(() => settle(true), dur + del + 120); " +
    "    } " +
    "    return true; " +
    "  } " +
    "  return false; " +
    "} catch (_e) { return false; } " +
    "}")
private external fun wasmAnimateElementProperty(
    peer: JsAny,
    cssProp: String,
    hasFrom: Boolean,
    fromVal: String,
    toVal: String,
    durationMs: Int,
    delayMs: Int,
    timingCss: String,
    onComplete: (Boolean) -> Unit
): Boolean

@JsFun("(peer, cssProp) => { " +
    "try { " +
    "  if (!peer || !peer.__genericUiActiveAnimations) return; " +
    "  const camelProp = cssProp.replace(/-([a-z])/g, (_, ch) => ch.toUpperCase()); " +
    "  const entry = peer.__genericUiActiveAnimations[camelProp]; " +
    "  if (entry) { " +
    "    delete peer.__genericUiActiveAnimations[camelProp]; " +
    "    if (typeof entry.cancel === 'function') entry.cancel(); " +
    "  } " +
    "} catch (_e) {} }")
private external fun wasmCancelElementPropertyAnimation(peer: JsAny, cssProp: String)

@JsFun("(peer) => { " +
    "try { " +
    "  if (!peer || !peer.__genericUiActiveAnimations) return; " +
    "  const activeMap = peer.__genericUiActiveAnimations; " +
    "  const keys = Object.keys(activeMap); " +
    "  for (let i = 0; i < keys.length; i++) { " +
    "    const k = keys[i]; " +
    "    const entry = activeMap[k]; " +
    "    delete activeMap[k]; " +
    "    if (entry && typeof entry.cancel === 'function') entry.cancel(); " +
    "  } " +
    "} catch (_e) {} }")
private external fun wasmCancelAllElementPropertyAnimations(peer: JsAny)

@JsFun("(delayMs, block) => { " +
    "if (typeof window !== 'undefined' && typeof window.setTimeout === 'function') { " +
    "  window.setTimeout(() => block(), delayMs); return true; " +
    "} return false; }")
private external fun wasmScheduleTimeout(delayMs: Int, block: () -> Unit): Boolean

@JsFun("(delayMs, block) => { " +
    "if (typeof window !== 'undefined' && typeof window.setTimeout === 'function') { " +
    "  return window.setTimeout(() => block(), delayMs) | 0; " +
    "} return -1; }")
private external fun wasmSetTimeoutId(delayMs: Int, block: () -> Unit): Int

@JsFun("(intervalMs, block) => { " +
    "if (typeof window !== 'undefined' && typeof window.setInterval === 'function') { " +
    "  return window.setInterval(() => block(), intervalMs) | 0; " +
    "} return -1; }")
private external fun wasmSetIntervalId(intervalMs: Int, block: () -> Unit): Int

@JsFun("(id) => { " +
    "if (typeof window !== 'undefined' && typeof window.clearTimeout === 'function') { " +
    "  window.clearTimeout(id); return true; " +
    "} return false; }")
private external fun wasmClearTimeoutId(id: Int): Boolean

@JsFun("(id) => { " +
    "if (typeof window !== 'undefined' && typeof window.clearInterval === 'function') { " +
    "  window.clearInterval(id); return true; " +
    "} return false; }")
private external fun wasmClearIntervalId(id: Int): Boolean

@JsFun("(peer, id) => { peer.id = id; }")
private external fun wasmSetId(peer: JsAny, id: String)

@JsFun("(peer, cls, isSvg) => { if (isSvg) peer.setAttribute('class', cls); else peer.className = cls; }")
private external fun wasmSetClassName(peer: JsAny, cls: String, isSvg: Boolean)

@JsFun("(peer, prop, val, priority) => { peer.style.setProperty(prop, val, priority); }")
private external fun wasmSetStyle(peer: JsAny, prop: String, value: String, priority: String)

@JsFun("(peer, prop) => { peer.style.removeProperty(prop); }")
private external fun wasmRemoveStyle(peer: JsAny, prop: String)

@JsFun("(peer) => { peer.removeAttribute('style'); }")
private external fun wasmClearStyles(peer: JsAny)

@JsFun("(peer, name, val) => { peer.setAttribute(name, val); }")
private external fun wasmSetAttr(peer: JsAny, name: String, value: String)

@JsFun("(peer, name) => { peer.removeAttribute(name); }")
private external fun wasmRemoveAttr(peer: JsAny, name: String)

@JsFun("(peer, val) => { peer.setAttribute('for', val); if ('htmlFor' in peer) peer.htmlFor = val; }")
private external fun wasmSetForAttr(peer: JsAny, value: String)

@JsFun("(peer) => { peer.removeAttribute('for'); if ('htmlFor' in peer) peer.htmlFor = ''; }")
private external fun wasmRemoveForAttr(peer: JsAny)

@JsFun("(peer, text) => { peer.textContent = text; }")
private external fun wasmSetTextContent(peer: JsAny, text: String)

@JsFun("(peer, html) => { peer.innerHTML = html; }")
private external fun wasmSetInnerHtml(peer: JsAny, html: String)

@JsFun("(peer, val) => { peer.value = val; }")
private external fun wasmSetValue(peer: JsAny, value: String)

@JsFun("(peer, checked) => { peer.checked = checked; }")
private external fun wasmSetChecked(peer: JsAny, checked: Boolean)

@JsFun("(peer, disabled) => { " +
    "peer.disabled = disabled; " +
    "if (disabled) { " +
    "  peer.setAttribute('aria-disabled', 'true'); " +
    "  if (typeof document !== 'undefined' && document.activeElement === peer && typeof peer.blur === 'function') peer.blur(); " +
    "} else { " +
    "  peer.removeAttribute('aria-disabled'); " +
    "} " +
    "}")
private external fun wasmSetDisabled(peer: JsAny, disabled: Boolean)

@JsFun("(peer) => { " +
    "if (typeof document !== 'undefined' && document.activeElement !== peer && typeof peer.focus === 'function') peer.focus(); " +
    "}")
private external fun wasmFocusElement(peer: JsAny)

@JsFun("(peer) => { " +
    "if (typeof document !== 'undefined' && document.activeElement === peer && typeof peer.blur === 'function') peer.blur(); " +
    "}")
private external fun wasmBlurElement(peer: JsAny)

@JsFun("(peer) => { try { if (peer && typeof peer.blur === 'function') peer.blur(); } catch (_e) {} }")
private external fun wasmForceBlurElement(peer: JsAny)

@JsFun("(peer, ro) => { peer.readOnly = ro; }")
private external fun wasmSetReadOnly(peer: JsAny, readOnly: Boolean)

@JsFun("(peer, mult) => { peer.multiple = mult; }")
private external fun wasmSetMultiple(peer: JsAny, multiple: Boolean)

@JsFun("(peer, dir) => { peer.webkitdirectory = dir; }")
private external fun wasmSetDirectory(peer: JsAny, directory: Boolean)

@JsFun("(peer, accept) => { peer.accept = accept; }")
private external fun wasmSetAccept(peer: JsAny, accept: String)

@JsFun("(peer, st) => { const cur = peer.scrollTop || 0; if (Math.abs(cur - st) > 1) peer.scrollTop = st; }")
private external fun wasmSetScrollTop(peer: JsAny, scrollTop: Double)

@JsFun("(peer, sl) => { const cur = peer.scrollLeft || 0; if (Math.abs(cur - sl) > 1) peer.scrollLeft = sl; }")
private external fun wasmSetScrollLeft(peer: JsAny, scrollLeft: Double)

@JsFun("(peer, x, y, smooth) => { " +
    "if (smooth && typeof peer.scrollTo === 'function') { " +
    "  try { peer.scrollTo({ left: x, top: y, behavior: 'smooth' }); return; } catch (_e) {} " +
    "} " +
    "peer.scrollLeft = x; peer.scrollTop = y; }")
private external fun wasmScrollTo(peer: JsAny, x: Int, y: Int, smooth: Boolean)

@JsFun("(peer, fallback) => { return typeof peer.scrollLeft === 'number' ? (peer.scrollLeft | 0) : fallback; }")
private external fun wasmGetScrollLeft(peer: JsAny, fallback: Int): Int

@JsFun("(peer, fallback) => { return typeof peer.scrollTop === 'number' ? (peer.scrollTop | 0) : fallback; }")
private external fun wasmGetScrollTop(peer: JsAny, fallback: Int): Int

@JsFun("(peer, fallback) => { const w = peer.scrollWidth || 0; return w > 0 ? (w | 0) : fallback; }")
private external fun wasmGetScrollWidth(peer: JsAny, fallback: Int): Int

@JsFun("(peer, fallback) => { const h = peer.scrollHeight || 0; return h > 0 ? (h | 0) : fallback; }")
private external fun wasmGetScrollHeight(peer: JsAny, fallback: Int): Int

@JsFun("(modalEl) => { " +
    "try { " +
    "  const win = window; const doc = document; " +
    "  if (!win.__genericUiModalStack) win.__genericUiModalStack = []; " +
    "  const stack = win.__genericUiModalStack; " +
    "  if (stack.length === 0) win.__genericUiPreModalFocus = doc.activeElement; " +
    "  const existingIdx = stack.indexOf(modalEl); " +
    "  if (existingIdx !== -1) stack.splice(existingIdx, 1); " +
    "  stack.push(modalEl); " +
    "  const mainWindows = doc.querySelectorAll('genericui\\\\:window:not([data-tool-modal=\"true\"])'); " +
    "  for (let i = 0; i < mainWindows.length; i++) { " +
    "    mainWindows[i].setAttribute('aria-hidden', 'true'); " +
    "    try { mainWindows[i].inert = true; } catch (_e) {} " +
    "  } " +
    "  const queryFocusables = (root) => { " +
    "    if (!root || typeof root.querySelectorAll !== 'function') return []; " +
    "    const nodes = root.querySelectorAll('button:not([disabled]):not([tabindex=\"-1\"]), [href]:not([disabled]):not([tabindex=\"-1\"]), input:not([disabled]):not([type=\"hidden\"]):not([tabindex=\"-1\"]), select:not([disabled]):not([tabindex=\"-1\"]), textarea:not([disabled]):not([tabindex=\"-1\"]), [tabindex]:not([tabindex=\"-1\"]):not([disabled])'); " +
    "    const list = []; " +
    "    for (let j = 0; j < nodes.length; j++) { " +
    "      const el = nodes[j]; " +
    "      if (typeof el.closest === 'function' && el.closest('[inert]') !== null) continue; " +
    "      const tabAttr = typeof el.getAttribute === 'function' ? el.getAttribute('tabindex') : null; " +
    "      if (tabAttr !== null && tabAttr !== undefined && tabAttr !== '') { " +
    "        const parsedTab = parseInt(tabAttr, 10); " +
    "        if (!isNaN(parsedTab) && parsedTab < 0) continue; " +
    "      } " +
    "      if (el.offsetParent !== null || (typeof el.getClientRects === 'function' && el.getClientRects().length > 0)) list.push(el); " +
    "    } " +
    "    return list; " +
    "  }; " +
    "  if (!win.__genericUiModalTrapInstalled) { " +
    "    win.__genericUiModalTrapInstalled = true; " +
    "    doc.addEventListener('keydown', (ev) => { " +
    "      const st = win.__genericUiModalStack; " +
    "      if (!st || st.length === 0 || ev.key !== 'Tab') return; " +
    "      const topModal = st[st.length - 1]; if (!topModal) return; " +
    "      const focusables = queryFocusables(topModal); " +
    "      if (focusables.length === 0) { ev.preventDefault(); if (typeof topModal.focus === 'function') topModal.focus(); return; } " +
    "      const first = focusables[0]; const last = focusables[focusables.length - 1]; const active = doc.activeElement; " +
    "      if (!topModal.contains(active)) { ev.preventDefault(); (ev.shiftKey ? last : first).focus(); } " +
    "      else if (!ev.shiftKey && active === last) { ev.preventDefault(); first.focus(); } " +
    "      else if (ev.shiftKey && (active === first || active === topModal)) { ev.preventDefault(); last.focus(); } " +
    "    }, true); " +
    "    doc.addEventListener('focusin', (ev) => { " +
    "      const st = win.__genericUiModalStack; " +
    "      if (!st || st.length === 0) return; " +
    "      const topModal = st[st.length - 1]; " +
    "      if (!topModal || !ev.target) return; " +
    "      if (!topModal.contains(ev.target)) { " +
    "        const focusables = queryFocusables(topModal); " +
    "        if (focusables.length > 0) focusables[0].focus(); else if (typeof topModal.focus === 'function') topModal.focus(); " +
    "      } " +
    "    }, true); " +
    "  } " +
    "  setTimeout(() => { " +
    "    const focusables = queryFocusables(modalEl); " +
    "    if (focusables.length > 0 && typeof focusables[0].focus === 'function') focusables[0].focus(); " +
    "    else if (typeof modalEl.focus === 'function') modalEl.focus(); " +
    "  }, 0); " +
    "} catch (_e) {} }")
private external fun wasmInstallModalFocusTrap(modalPeer: JsAny)

@JsFun("(modalEl) => { " +
    "try { " +
    "  const win = window; const doc = document; const stack = win.__genericUiModalStack; if (!stack) return; " +
    "  const idx = stack.indexOf(modalEl); if (idx !== -1) stack.splice(idx, 1); " +
    "  if (stack.length === 0) { " +
    "    const mainWindows = doc.querySelectorAll('genericui\\\\:window:not([data-tool-modal=\"true\"])'); " +
    "    for (let i = 0; i < mainWindows.length; i++) { " +
    "      mainWindows[i].removeAttribute('aria-hidden'); " +
    "      try { mainWindows[i].inert = false; } catch (_e) {} " +
    "    } " +
    "    const prev = win.__genericUiPreModalFocus; win.__genericUiPreModalFocus = null; " +
    "    if (prev && typeof prev.focus === 'function') { try { prev.focus(); } catch (_e) {} } " +
    "  } " +
    "} catch (_e) {} }")
private external fun wasmReleaseModalFocusTrap(modalPeer: JsAny)

@JsFun("(scrollEl, viewportEl) => { " +
    "try { " +
    "  if (!scrollEl || !viewportEl || scrollEl.__genericUiOverscrollAttached) return; " +
    "  scrollEl.__genericUiOverscrollAttached = true; " +
    "  scrollEl.style.overscrollBehavior = 'auto'; " +
    "  let startX = 0, startY = 0, activeTouch = false, wheelResetTimer = null; " +
    "  const isHoriz = () => scrollEl.style.overflowX === 'auto' && scrollEl.style.overflowY !== 'auto'; " +
    "  const calcScale = (delta) => { " +
    "    const abs = Math.abs(delta); if (abs <= 0.5) return 1.0; " +
    "    const norm = Math.min(4.0, abs / 220.0); " +
    "    return 1.0 + Math.min(0.14, (norm / (1.0 + norm)) * 0.14); " +
    "  }; " +
    "  const applyStretch = (delta) => { " +
    "    const h = isHoriz(); const s = calcScale(delta); " +
    "    if (s <= 1.0005) { " +
    "      viewportEl.style.transition = 'transform 260ms cubic-bezier(0.22, 1, 0.36, 1)'; " +
    "      viewportEl.style.transform = h ? 'scaleX(1)' : 'scaleY(1)'; " +
    "      scrollEl.setAttribute('data-overscroll-stretch', '1.0'); " +
    "      scrollEl.removeAttribute('data-overscroll-edge'); " +
    "      return; " +
    "    } " +
    "    viewportEl.style.transformOrigin = h ? (delta > 0 ? '0% 50%' : '100% 50%') : (delta > 0 ? '50% 0%' : '50% 100%'); " +
    "    viewportEl.style.transition = 'none'; " +
    "    viewportEl.style.transform = h ? ('scaleX(' + s.toFixed(4) + ')') : ('scaleY(' + s.toFixed(4) + ')'); " +
    "    scrollEl.setAttribute('data-overscroll-stretch', s.toFixed(4)); " +
    "    scrollEl.setAttribute('data-overscroll-edge', h ? (delta > 0 ? 'start' : 'end') : (delta > 0 ? 'top' : 'bottom')); " +
    "  }; " +
    "  const release = () => { " +
    "    activeTouch = false; const h = isHoriz(); " +
    "    viewportEl.style.transition = 'transform 260ms cubic-bezier(0.22, 1, 0.36, 1)'; " +
    "    viewportEl.style.transform = h ? 'scaleX(1)' : 'scaleY(1)'; " +
    "    scrollEl.setAttribute('data-overscroll-stretch', '1.0'); " +
    "    scrollEl.removeAttribute('data-overscroll-edge'); " +
    "  }; " +
    "  scrollEl.addEventListener('touchstart', (ev) => { " +
    "    if (!ev.touches || ev.touches.length !== 1) return; " +
    "    activeTouch = true; startX = ev.touches[0].clientX; startY = ev.touches[0].clientY; " +
    "  }, { passive: true }); " +
    "  scrollEl.addEventListener('touchmove', (ev) => { " +
    "    if (!activeTouch || !ev.touches || ev.touches.length !== 1) return; " +
    "    const h = isHoriz(); const curX = ev.touches[0].clientX; const curY = ev.touches[0].clientY; " +
    "    const delta = h ? (curX - startX) : (curY - startY); " +
    "    const pos = h ? scrollEl.scrollLeft : scrollEl.scrollTop; " +
    "    const client = h ? scrollEl.clientWidth : scrollEl.clientHeight; " +
    "    const total = h ? scrollEl.scrollWidth : scrollEl.scrollHeight; " +
    "    const atStart = pos <= 1; const atEnd = (pos + client) >= Math.max(0, total - 2); " +
    "    if ((atStart && delta > 0) || (atEnd && delta < 0)) { " +
    "      if (ev.cancelable) ev.preventDefault(); " +
    "      applyStretch(delta); " +
    "    } else { " +
    "      startX = curX; startY = curY; " +
    "      if (scrollEl.getAttribute('data-overscroll-stretch') !== '1.0') applyStretch(0); " +
    "    } " +
    "  }, { passive: false }); " +
    "  scrollEl.addEventListener('touchend', release, { passive: true }); " +
    "  scrollEl.addEventListener('touchcancel', release, { passive: true }); " +
    "} catch (_e) {} }")
private external fun wasmAttachOverscrollStretch(scrollPeer: JsAny, viewportPeer: JsAny)

@JsFun("(scrollEl, viewportEl, isHorizFn, emitCb) => { " +
    "try { " +
    "  if (!scrollEl || !viewportEl) return; " +
    "  scrollEl.__genericUiLazyEmitCb = emitCb; " +
    "  scrollEl.__genericUiLazyIsHorizFn = isHorizFn; " +
    "  if (scrollEl.__genericUiLazyViewportAttached) return; " +
    "  scrollEl.__genericUiLazyViewportAttached = true; " +
    "  const win = typeof window !== 'undefined' ? window : null; " +
    "  const doc = typeof document !== 'undefined' ? document : null; " +
    "  let lastScrollOffset = -1; " +
    "  let lastViewportExtent = -1; " +
    "  let calibratedSpan = false; " +
    "  const findClippingAncestor = (el, horiz) => { " +
    "    let cur = el ? el.parentElement : null; " +
    "    while (cur && cur !== (doc && doc.body) && cur !== (doc && doc.documentElement)) { " +
    "      const scrolled = horiz ? (cur.scrollLeft || 0) > 0 : (cur.scrollTop || 0) > 0; " +
    "      if (scrolled) return cur; " +
    "      if (win && typeof win.getComputedStyle === 'function') { " +
    "        const cs = win.getComputedStyle(cur); " +
    "        const ov = cs ? (horiz ? cs.overflowX : cs.overflowY) : ''; " +
    "        if (ov === 'auto' || ov === 'scroll' || ov === 'overlay' || ov === 'hidden') { " +
    "          const cSpan = horiz ? (cur.clientWidth || 0) : (cur.clientHeight || 0); " +
    "          if (cSpan > 0) return cur; " +
    "        } " +
    "      } " +
    "      cur = cur.parentElement; " +
    "    } " +
    "    return null; " +
    "  }; " +
    "  const sampleAndEmit = (fromScrollEvent) => { " +
    "    const cb = scrollEl.__genericUiLazyEmitCb; " +
    "    const hFn = scrollEl.__genericUiLazyIsHorizFn; " +
    "    if (typeof cb !== 'function') return; " +
    "    const isHoriz = typeof hFn === 'function' ? !!hFn() : false; " +
    "    const winW = (win && win.innerWidth) ? win.innerWidth : 1280; " +
    "    const winH = (win && win.innerHeight) ? win.innerHeight : 720; " +
    "    const ownScroll = isHoriz ? (scrollEl.scrollLeft || 0) : (scrollEl.scrollTop || 0); " +
    "    const ownClient = isHoriz ? (scrollEl.clientWidth || 0) : (scrollEl.clientHeight || 0); " +
    "    const ownTotal = isHoriz ? (scrollEl.scrollWidth || 0) : (scrollEl.scrollHeight || 0); " +
    "    const winSpan = isHoriz ? winW : winH; " +
    "    let scrollOffsetPx = 0; " +
    "    let viewportExtentPx = 600; " +
    "    const selfScrolling = ownScroll > 0 || (ownClient > 0 && ownTotal > ownClient + 2 && ownClient <= winSpan); " +
    "    if (selfScrolling) { " +
    "      scrollOffsetPx = Math.max(0, ownScroll); " +
    "      viewportExtentPx = Math.max(1, Math.round(ownClient || 600)); " +
    "    } else { " +
    "      const clipPeer = findClippingAncestor(scrollEl, isHoriz); " +
    "      const peerRect = typeof scrollEl.getBoundingClientRect === 'function' ? scrollEl.getBoundingClientRect() : null; " +
    "      const clipRect = (clipPeer && typeof clipPeer.getBoundingClientRect === 'function') " +
    "        ? clipPeer.getBoundingClientRect() " +
    "        : { top: 0, left: 0, bottom: winH, right: winW, height: winH, width: winW }; " +
    "      if (peerRect) { " +
    "        if (isHoriz) { " +
    "          scrollOffsetPx = Math.max(0, (clipRect.left - peerRect.left) + (scrollEl.scrollLeft || 0)); " +
    "          const cw = Math.round(clipRect.width || winW || 600); " +
    "          viewportExtentPx = Math.max(1, (ownClient > 0 && ownClient < cw) ? ownClient : cw); " +
    "        } else { " +
    "          scrollOffsetPx = Math.max(0, (clipRect.top - peerRect.top) + (scrollEl.scrollTop || 0)); " +
    "          const ch = Math.round(clipRect.height || winH || 600); " +
    "          viewportExtentPx = Math.max(1, (ownClient > 0 && ownClient < ch) ? ownClient : ch); " +
    "        } " +
    "      } else { " +
    "        scrollOffsetPx = Math.max(0, ownScroll); " +
    "        viewportExtentPx = Math.max(1, Math.round(ownClient || winSpan || 600)); " +
    "      } " +
    "    } " +
    "    const measuredViewportSpanPx = Math.max(0, Math.round( " +
    "      isHoriz " +
    "        ? (viewportEl.clientWidth || viewportEl.offsetWidth || 0) " +
    "        : (viewportEl.clientHeight || viewportEl.offsetHeight || 0) " +
    "    )); " +
    "    const renderedChildCount = (viewportEl.children && typeof viewportEl.children.length === 'number') " +
    "      ? (viewportEl.children.length | 0) " +
    "      : 0; " +
    "    const scrollChanged = Math.abs(scrollOffsetPx - lastScrollOffset) >= 0.5; " +
    "    const extentChanged = Math.abs(viewportExtentPx - lastViewportExtent) >= 1; " +
    "    const needsInitialCalibration = !calibratedSpan && renderedChildCount > 0 && measuredViewportSpanPx > 0; " +
    "    if (!fromScrollEvent && !scrollChanged && !extentChanged && !needsInitialCalibration) return; " +
    "    if (renderedChildCount > 0 && measuredViewportSpanPx > 0) calibratedSpan = true; " +
    "    lastScrollOffset = scrollOffsetPx; " +
    "    lastViewportExtent = viewportExtentPx; " +
    "    cb( " +
    "      scrollOffsetPx, " +
    "      viewportExtentPx | 0, " +
    "      measuredViewportSpanPx | 0, " +
    "      renderedChildCount | 0, " +
    "      (scrollEl.scrollWidth || 0) | 0, " +
    "      (scrollEl.scrollHeight || 0) | 0 " +
    "    ); " +
    "  }; " +
    "  const onScrollHandler = (ev) => { " +
    "    const target = ev ? ev.target : null; " +
    "    if ( " +
    "      !target || " +
    "      target === scrollEl || " +
    "      target === doc || " +
    "      target === (doc && doc.documentElement) || " +
    "      target === (doc && doc.body) || " +
    "      target === win || " +
    "      (typeof target.contains === 'function' && target.contains(scrollEl)) " +
    "    ) { " +
    "      sampleAndEmit(true); " +
    "    } " +
    "  }; " +
    "  scrollEl.addEventListener('scroll', onScrollHandler, { passive: true }); " +
    "  scrollEl.addEventListener('wheel', (ev) => { " +
    "    if (!ev) return; " +
    "    const hFn = scrollEl.__genericUiLazyIsHorizFn; " +
    "    const isHoriz = typeof hFn === 'function' ? !!hFn() : false; " +
    "    const rawDelta = isHoriz ? (ev.deltaX || ev.deltaY || 0) : (ev.deltaY || 0); " +
    "    if (!rawDelta) return; " +
    "    let deltaPx = rawDelta; " +
    "    if (ev.deltaMode === 1) deltaPx = rawDelta * 40; " +
    "    else if (ev.deltaMode === 2) deltaPx = rawDelta * ((isHoriz ? scrollEl.clientWidth : scrollEl.clientHeight) || 400); " +
    "    const ownClient = isHoriz ? (scrollEl.clientWidth || 0) : (scrollEl.clientHeight || 0); " +
    "    const ownTotal = isHoriz ? (scrollEl.scrollWidth || 0) : (scrollEl.scrollHeight || 0); " +
    "    if (ownClient > 0 && ownTotal > ownClient + 2) { " +
    "      const prevOwn = isHoriz ? (scrollEl.scrollLeft || 0) : (scrollEl.scrollTop || 0); " +
    "      if (win && typeof win.requestAnimationFrame === 'function') { " +
    "        win.requestAnimationFrame(() => { " +
    "          const afterOwn = isHoriz ? (scrollEl.scrollLeft || 0) : (scrollEl.scrollTop || 0); " +
    "          if (Math.abs(afterOwn - prevOwn) < 0.5) { " +
    "            if (isHoriz) scrollEl.scrollLeft = Math.max(0, Math.min(ownTotal - ownClient, prevOwn + deltaPx)); " +
    "            else scrollEl.scrollTop = Math.max(0, Math.min(ownTotal - ownClient, prevOwn + deltaPx)); " +
    "          } " +
    "          sampleAndEmit(true); " +
    "        }); " +
    "      } else { sampleAndEmit(true); } " +
    "    } else { " +
    "      const clipPeer = findClippingAncestor(scrollEl, isHoriz); " +
    "      if (clipPeer) { " +
    "        const peerClient = isHoriz ? (clipPeer.clientWidth || 0) : (clipPeer.clientHeight || 0); " +
    "        const peerTotal = isHoriz ? (clipPeer.scrollWidth || 0) : (clipPeer.scrollHeight || 0); " +
    "        if (peerClient > 0 && peerTotal > peerClient + 2) { " +
    "          const prevPeer = isHoriz ? (clipPeer.scrollLeft || 0) : (clipPeer.scrollTop || 0); " +
    "          if (win && typeof win.requestAnimationFrame === 'function') { " +
    "            win.requestAnimationFrame(() => { " +
    "              const afterPeer = isHoriz ? (clipPeer.scrollLeft || 0) : (clipPeer.scrollTop || 0); " +
    "              if (Math.abs(afterPeer - prevPeer) < 0.5) { " +
    "                if (isHoriz) clipPeer.scrollLeft = Math.max(0, Math.min(peerTotal - peerClient, prevPeer + deltaPx)); " +
    "                else clipPeer.scrollTop = Math.max(0, Math.min(peerTotal - peerClient, prevPeer + deltaPx)); " +
    "              } " +
    "              sampleAndEmit(true); " +
    "            }); " +
    "          } else { sampleAndEmit(true); } " +
    "        } " +
    "      } " +
    "    } " +
    "  }, { passive: true }); " +
    "  if (win) { " +
    "    win.addEventListener('scroll', onScrollHandler, { capture: true, passive: true }); " +
    "    win.addEventListener('resize', () => { sampleAndEmit(false); }, { passive: true }); " +
    "  } " +
    "  if (typeof ResizeObserver !== 'undefined') { " +
    "    try { " +
    "      const ro = new ResizeObserver(() => { sampleAndEmit(false); }); " +
    "      ro.observe(scrollEl); " +
    "    } catch (_e) {} " +
    "  } " +
    "} catch (_e) {} }")
private external fun wasmAttachLazyViewportObserver(
    scrollPeer: JsAny,
    viewportPeer: JsAny,
    isHorizFn: () -> Boolean,
    emitCb: (Double, Int, Int, Int, Int, Int) -> Unit
)

@JsFun("(onMove, onUp) => { " +
    "try { " +
    "  const win = typeof window !== 'undefined' ? window : null; " +
    "  if (!win || win.__genericUiGlobalPointerDragInstalled) return; " +
    "  win.__genericUiGlobalPointerDragInstalled = true; " +
    "  const ptr = (ev, cb) => { " +
    "    const cx = ev.clientX || 0; const cy = ev.clientY || 0; " +
    "    const pid = typeof ev.pointerId === 'number' ? (ev.pointerId | 0) : 0; " +
    "    const pres = typeof ev.pressure === 'number' ? ev.pressure : 0.5; " +
    "    const cc = (typeof ev.detail === 'number' && ev.detail > 0) ? (ev.detail | 0) : 1; " +
    "    const flags = (ev.shiftKey ? 1 : 0) | (ev.ctrlKey ? 2 : 0) | (ev.altKey ? 4 : 0) | (ev.metaKey ? 8 : 0) | ((typeof ev.isPrimary === 'boolean' ? ev.isPrimary : true) ? 16 : 0); " +
    "    cb(cx, cy, typeof ev.button === 'number' ? ev.button : 0, ev.buttons || 0, pres, pid, cc, flags); " +
    "  }; " +
    "  const moveHandler = (ev) => ptr(ev, onMove); " +
    "  const upHandler = (ev) => ptr(ev, onUp); " +
    "  win.addEventListener('pointermove', moveHandler, true); " +
    "  win.addEventListener('mousemove', moveHandler, true); " +
    "  win.addEventListener('pointerup', upHandler, true); " +
    "  win.addEventListener('mouseup', upHandler, true); " +
    "  win.addEventListener('pointercancel', upHandler, true); " +
    "} catch (_e) {} }")
private external fun wasmEnsureGlobalWindowPointerDragBridge(
    onMove: (Float, Float, Int, Int, Float, Int, Int, Int) -> Unit,
    onUp: (Float, Float, Int, Int, Float, Int, Int, Int) -> Unit
)

@JsFun("(onShortcutKeyDown, onKeyDown, onKeyUp) => { " +
    "try { " +
    "  const win = typeof window !== 'undefined' ? window : null; if (!win) return; " +
    "  win.__genericUiShortcutKeyDownCb = onShortcutKeyDown; " +
    "  win.__genericUiWindowKeyDownCb = onKeyDown; " +
    "  win.__genericUiWindowKeyUpCb = onKeyUp; " +
    "  if (win.__genericUiWindowKeysInstalled) return; " +
    "  win.__genericUiWindowKeysInstalled = true; " +
    "  const isEditableTarget = (el) => { " +
    "    if (!el || !el.tagName) return false; " +
    "    if (el.isContentEditable) return true; " +
    "    const tag = String(el.tagName).toLowerCase(); " +
    "    if (tag === 'textarea') return !el.readOnly && !el.disabled; " +
    "    if (tag === 'select') return !el.disabled; " +
    "    if (tag === 'input') { " +
    "      if (el.readOnly || el.disabled) return false; " +
    "      const t = String(el.getAttribute('type') || el.type || 'text').toLowerCase(); " +
    "      return t !== 'range' && t !== 'button' && t !== 'checkbox' && t !== 'radio' && t !== 'submit' && t !== 'reset' && t !== 'file' && t !== 'color' && t !== 'image'; " +
    "    } " +
    "    return false; " +
    "  }; " +
    "  const isModalActive = () => { " +
    "    if (win.__genericUiModalStack && win.__genericUiModalStack.length > 0) return true; " +
    "    if (typeof document !== 'undefined') { " +
    "      const openModal = document.querySelector('genericui\\\\:window[data-tool-modal=\"true\"]:not(.d-none)'); " +
    "      if (openModal && openModal.style && openModal.style.display !== 'none') return true; " +
    "    } " +
    "    return false; " +
    "  }; " +
    "  const emit = (ev, cb) => { " +
    "    if (typeof cb !== 'function') return 0; " +
    "    const k = typeof ev.key === 'string' ? ev.key : ''; " +
    "    const c = typeof ev.code === 'string' ? ev.code : k; " +
    "    const ed = isEditableTarget(ev ? ev.target : null) || (typeof document !== 'undefined' && isEditableTarget(document.activeElement)); " +
    "    let eid = ev && typeof ev.__genericUiKeyEventId === 'number' ? (ev.__genericUiKeyEventId | 0) : 0; " +
    "    if (!eid) { " +
    "      eid = ((win.__genericUiNextKeyEventId || 0) + 1) | 0; " +
    "      if (eid <= 0) eid = 1; " +
    "      win.__genericUiNextKeyEventId = eid; " +
    "      try { if (ev) ev.__genericUiKeyEventId = eid; } catch (_e) {} " +
    "    } " +
    "    return cb(eid, k, c, !!ev.shiftKey, !!ev.ctrlKey, !!ev.altKey, !!ev.metaKey, !!ev.repeat, ed) | 0; " +
    "  }; " +
    "  win.addEventListener('keydown', (ev) => { " +
    "    if (isModalActive()) return; " +
    "    const flags = emit(ev, win.__genericUiShortcutKeyDownCb); " +
    "    if ((flags & 2) !== 0 && typeof ev.preventDefault === 'function') ev.preventDefault(); " +
    "    if ((flags & 1) !== 0) { " +
    "      ev.__genericUiShortcutConsumed = true; " +
    "      if (typeof ev.stopPropagation === 'function') ev.stopPropagation(); " +
    "    } " +
    "  }, true); " +
    "  win.addEventListener('keydown', (ev) => { " +
    "    const activeEd = typeof document !== 'undefined' && isEditableTarget(document.activeElement); " +
    "    if (ev.__genericUiShortcutConsumed || ev.__genericUiHandledByWindowPeer || isModalActive() || isEditableTarget(ev.target) || activeEd) return; " +
    "    const flags = emit(ev, win.__genericUiWindowKeyDownCb); " +
    "    if ((flags & 2) !== 0 && typeof ev.preventDefault === 'function') ev.preventDefault(); " +
    "  }, false); " +
    "  win.addEventListener('keyup', (ev) => { " +
    "    const activeEd = typeof document !== 'undefined' && isEditableTarget(document.activeElement); " +
    "    if (ev.__genericUiHandledByWindowPeer || isModalActive() || isEditableTarget(ev.target) || activeEd) return; " +
    "    emit(ev, win.__genericUiWindowKeyUpCb); " +
    "  }, false); " +
    "} catch (_e) {} }")
private external fun wasmRegisterWindowKeyEvents(
    onShortcutKeyDown: (Int, String, String, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Int,
    onKeyDown: (Int, String, String, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Int,
    onKeyUp: (Int, String, String, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit
)

@JsFun("(parent, child) => { " +
    "const target = (parent.tagName && parent.tagName.toLowerCase() === 'iframe') ? ((parent.contentDocument || (parent.contentWindow && parent.contentWindow.document)) && (parent.contentDocument || parent.contentWindow.document).body) : parent; " +
    "if (target) target.appendChild(child); " +
    "}")
private external fun wasmAppendChild(parent: JsAny, child: JsAny)

@JsFun("(parent, index, child) => { " +
    "const target = (parent.tagName && parent.tagName.toLowerCase() === 'iframe') ? ((parent.contentDocument || (parent.contentWindow && parent.contentWindow.document)) && (parent.contentDocument || parent.contentWindow.document).body) : parent; " +
    "if (!target) return; " +
    "const children = target.children; " +
    "const len = children ? children.length : 0; " +
    "if (index < 0 || index >= len) target.appendChild(child); " +
    "else target.insertBefore(child, children[index]); " +
    "}")
private external fun wasmInsertChildAt(parent: JsAny, index: Int, child: JsAny)

@JsFun("(parent, child) => { " +
    "const target = (parent.tagName && parent.tagName.toLowerCase() === 'iframe') ? ((parent.contentDocument || (parent.contentWindow && parent.contentWindow.document)) && (parent.contentDocument || parent.contentWindow.document).body) : parent; " +
    "if (target && child.parentNode === target) target.removeChild(child); " +
    "}")
private external fun wasmRemoveChild(parent: JsAny, child: JsAny)

@JsFun("(parent) => { " +
    "const target = (parent.tagName && parent.tagName.toLowerCase() === 'iframe') ? ((parent.contentDocument || (parent.contentWindow && parent.contentWindow.document)) && (parent.contentDocument || parent.contentWindow.document).body) : parent; " +
    "if (target) { while (target.firstChild) target.removeChild(target.firstChild); } " +
    "}")
private external fun wasmClearChildren(parent: JsAny)

@JsFun("(peer, fallback) => { const w = peer.clientWidth || peer.offsetWidth || 0; return w > 0 ? w : fallback; }")
private external fun wasmGetClientWidth(peer: JsAny, fallback: Int): Int

@JsFun("(peer, fallback) => { const h = peer.clientHeight || peer.offsetHeight || 0; return h > 0 ? h : fallback; }")
private external fun wasmGetClientHeight(peer: JsAny, fallback: Int): Int

@JsFun("(peer, fallback) => { return typeof peer.offsetLeft === 'number' ? (peer.offsetLeft | 0) : fallback; }")
private external fun wasmGetOffsetLeft(peer: JsAny, fallback: Int): Int

@JsFun("(peer, fallback) => { return typeof peer.offsetTop === 'number' ? (peer.offsetTop | 0) : fallback; }")
private external fun wasmGetOffsetTop(peer: JsAny, fallback: Int): Int

@JsFun("(fallback) => { " +
    "const iw = window.innerWidth || 0; " +
    "const cw = (document.documentElement && document.documentElement.clientWidth) ? document.documentElement.clientWidth : 0; " +
    "const vvw = (window.visualViewport && window.visualViewport.width) ? (window.visualViewport.width | 0) : 0; " +
    "const arr = [iw, cw, vvw].filter((n) => n > 0); " +
    "return arr.length > 0 ? Math.min.apply(null, arr) : fallback; }")
private external fun wasmGetViewportWidth(fallback: Int): Int

@JsFun("(fallback) => { " +
    "const ih = window.innerHeight || 0; " +
    "const ch = (document.documentElement && document.documentElement.clientHeight) ? document.documentElement.clientHeight : 0; " +
    "const vvh = (window.visualViewport && window.visualViewport.height) ? (window.visualViewport.height | 0) : 0; " +
    "const arr = [ih, ch, vvh].filter((n) => n > 0); " +
    "return arr.length > 0 ? Math.min.apply(null, arr) : fallback; }")
private external fun wasmGetViewportHeight(fallback: Int): Int

@JsFun("(title) => { document.title = title; }")
private external fun wasmSetDocumentTitle(title: String)

@JsFun("(theme) => { " +
    "const root = document.documentElement; if (!root) return; " +
    "const mode = String(theme || '').trim().toLowerCase() === 'light' ? 'light' : 'dark'; " +
    "root.setAttribute('data-bs-theme', mode); " +
    "if (root.style) root.style.colorScheme = mode; " +
    "if (root.classList) { " +
    "  root.classList.toggle('bs-theme-dark', mode === 'dark'); " +
    "  root.classList.toggle('bs-theme-light', mode === 'light'); " +
    "} " +
    "}")
private external fun wasmSetDocumentTheme(theme: String)

@JsFun("(theme) => { " +
    "const root = document.documentElement; if (!root) return; " +
    "const mode = String(theme || '').trim().toLowerCase() === 'light' ? 'light' : 'dark'; " +
    "root.setAttribute('data-bs-theme', mode); " +
    "if (root.style) root.style.colorScheme = mode; " +
    "if (root.classList) { " +
    "  root.classList.toggle('bs-theme-dark', mode === 'dark'); " +
    "  root.classList.toggle('bs-theme-light', mode === 'light'); " +
    "} " +
    "}")
private external fun wasmSyncBootstrapTheme(theme: String)

@JsFun("(id, href, beforeThemeAndApp) => { " +
    "const head = document.head; if (!head) return; " +
    "const normPath = (u) => { " +
    "  let s = String(u || '').trim().split('?')[0].split('#')[0].replace(/\\\\/g, '/'); " +
    "  try { if (typeof window !== 'undefined' && window.location && /^[a-z]+:/i.test(s)) { s = new URL(s, window.location.href).pathname; } } catch (_e) {} " +
    "  while (s.indexOf('./') === 0) s = s.substring(2); " +
    "  while (s.indexOf('/') === 0) s = s.substring(1); " +
    "  return s; " +
    "}; " +
    "const baseName = (s) => { const idx = s.lastIndexOf('/'); return idx >= 0 ? s.substring(idx + 1) : s; }; " +
    "const linksMatch = (a, b) => { " +
    "  if (a === b) return true; " +
    "  const na = normPath(a); const nb = normPath(b); " +
    "  if (!na || !nb) return false; " +
    "  if (na === nb) return true; " +
    "  if (na.indexOf('/') !== -1 && nb.indexOf('/') !== -1) { " +
    "    return na.endsWith('/' + nb) || nb.endsWith('/' + na); " +
    "  } " +
    "  return baseName(na) === baseName(nb); " +
    "}; " +
    "let link = document.getElementById(id); " +
    "if (!link) { " +
    "  const links = head.querySelectorAll(\"link[rel='stylesheet']\"); " +
    "  for (let i = 0; i < links.length; i++) { " +
    "    const c = links.item(i); const ch = c.getAttribute('href') || ''; " +
    "    if (linksMatch(ch, href)) { link = c; if (!link.id) link.id = id; break; } " +
    "  } " +
    "} " +
    "let created = false; " +
    "if (!link) { link = document.createElement('link'); link.id = id; link.setAttribute('rel', 'stylesheet'); link.setAttribute('href', href); created = true; } " +
    "else { const eh = link.getAttribute('href') || ''; if (!eh || !linksMatch(eh, href) || (href.indexOf('?') !== -1 && eh.indexOf('?') === -1)) link.setAttribute('href', href); } " +
    "if (beforeThemeAndApp) { " +
    "  let anchor = null; " +
    "  const kids = head.children; " +
    "  let linkIdx = -1; let anchorIdx = -1; " +
    "  for (let i = 0; i < kids.length; i++) { " +
    "    const k = kids.item(i); if (!k) continue; " +
    "    if (k === link) { linkIdx = i; continue; } " +
    "    if (!anchor) { " +
    "      const kid = k.id || ''; const tag = String(k.tagName || '').toLowerCase(); " +
    "      if (kid === 'genericui-build-theme-css' || kid === 'genericui-runtime-theme-css') { anchor = k; anchorIdx = i; } " +
    "      else if (tag === 'link' && String(k.getAttribute('rel') || '').toLowerCase() === 'stylesheet') { " +
    "        const kh = String(k.getAttribute('href') || '').trim(); " +
    "        if (kid.indexOf('genericui-app-css') === 0 || kh.indexOf('app/') === 0 || kh.indexOf('./app/') === 0 || kh.indexOf('/app/') !== -1) { anchor = k; anchorIdx = i; } " +
    "      } " +
    "    } " +
    "  } " +
    "  if (anchor && anchor.parentNode === head && (linkIdx < 0 || (anchorIdx >= 0 && linkIdx > anchorIdx))) { head.insertBefore(link, anchor); return; } " +
    "  if (link.parentNode !== head) { head.appendChild(link); } " +
    "} else if (created) { " +
    "  const rt = document.getElementById('genericui-runtime-theme-css'); " +
    "  if (rt && rt.parentNode === head) head.insertBefore(link, rt); else head.appendChild(link); " +
    "} " +
    "}")
private external fun wasmAddStyleSheetLink(id: String, href: String, beforeThemeAndApp: Boolean)

@JsFun("(id) => { " +
    "const link = document.getElementById(id); if (link && link.parentNode) link.parentNode.removeChild(link); " +
    "if (id === 'genericui-bootstrap-css') { const jsEl = document.getElementById('genericui-bootstrap-js'); if (jsEl && jsEl.parentNode) jsEl.parentNode.removeChild(jsEl); } " +
    "}")
private external fun wasmRemoveStyleSheetLink(id: String)

@JsFun("(id, cssText) => { " +
    "const head = document.head; if (!head) return; " +
    "let el = document.getElementById(id); " +
    "if (!cssText || !String(cssText).trim()) { if (el && el.parentNode) el.parentNode.removeChild(el); return; } " +
    "if (!el) { el = document.createElement('style'); el.id = id; head.appendChild(el); } " +
    "el.textContent = cssText; " +
    "if (el.parentNode !== head) head.appendChild(el); " +
    "}")
private external fun wasmSetHeadStyleElement(id: String, cssText: String)

@JsFun("() => { if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') return true; const isDarkMode = window.matchMedia('(prefers-color-scheme: dark)').matches; return !!isDarkMode; }")
private external fun wasmQueryDarkMode(): Boolean

@JsFun("(cb) => { if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') return; const mql = window.matchMedia('(prefers-color-scheme: dark)'); if (mql && typeof mql.addEventListener === 'function') { mql.addEventListener('change', (ev) => { const isDarkMode = ev ? !!ev.matches : window.matchMedia('(prefers-color-scheme: dark)').matches; cb(isDarkMode); }); } }")
private external fun wasmObserveDarkMode(cb: (Boolean) -> Unit)

@JsFun("(peer) => { if (typeof peer.click === 'function') { peer.click(); return true; } return false; }")
private external fun wasmTriggerClick(peer: JsAny): Boolean

@JsFun("(msg) => { if (typeof window.alert === 'function') window.alert(msg); }")
private external fun wasmAlert(msg: String)

@JsFun("(msg) => { try { return typeof window !== 'undefined' && typeof window.confirm === 'function' ? !!window.confirm(msg) : false; } catch (_e) { return false; } }")
private external fun wasmConfirm(msg: String): Boolean

@JsFun("(msg, defVal) => { try { if (typeof window === 'undefined' || typeof window.prompt !== 'function') return null; const r = window.prompt(msg, defVal); return r === null || r === undefined ? null : String(r); } catch (_e) { return null; } }")
private external fun wasmPrompt(msg: String, defVal: String): String?

@JsFun("() => { try { return typeof window !== 'undefined' && typeof window.localStorage !== 'undefined' && window.localStorage !== null; } catch (e) { return false; } }")
private external fun wasmHasLocalStorage(): Boolean

@JsFun("(key) => { try { return window.localStorage.getItem(key); } catch (e) { return null; } }")
private external fun wasmLocalStorageGetItem(key: String): String?

@JsFun("(key, val) => { try { window.localStorage.setItem(key, val); return true; } catch (e) { return false; } }")
private external fun wasmLocalStorageSetItem(key: String, value: String): Boolean

@JsFun("(key) => { try { window.localStorage.removeItem(key); return true; } catch (e) { return false; } }")
private external fun wasmLocalStorageRemoveItem(key: String): Boolean

@JsFun("() => { try { window.localStorage.clear(); return true; } catch (e) { return false; } }")
private external fun wasmLocalStorageClear(): Boolean

@JsFun("() => { try { return window.localStorage.length || 0; } catch (e) { return 0; } }")
private external fun wasmLocalStorageLength(): Int

@JsFun("(idx) => { try { return window.localStorage.key(idx); } catch (e) { return null; } }")
private external fun wasmLocalStorageKeyAt(idx: Int): String?

@JsFun("(cb) => { if (typeof window !== 'undefined') { window.addEventListener('storage', (ev) => { cb(ev.key || '', ev.key !== null && ev.key !== undefined, ev.newValue || '', ev.newValue !== null && ev.newValue !== undefined); }); } }")
private external fun wasmRegisterStorageListener(
    cb: (String, Boolean, String, Boolean) -> Unit
)

@JsFun("() => { try { const h = (typeof window !== 'undefined' && window.location && window.location.hash) ? window.location.hash : ''; return h.startsWith('#') ? h.substring(1) : h; } catch (e) { return ''; } }")
private external fun wasmGetLocationHash(): String

@JsFun("() => { try { return (typeof window !== 'undefined' && window.location && window.location.search) ? window.location.search : ''; } catch (e) { return ''; } }")
private external fun wasmGetLocationSearch(): String

@JsFun("(hash) => { try { if (typeof window !== 'undefined' && window.location) { window.location.hash = hash ? ('#' + hash) : ''; } } catch (e) {} }")
private external fun wasmSetLocationHash(hash: String)

@JsFun("(routeHash, historyIndex, title, stateJson, hasStateJson) => { try { if (typeof window !== 'undefined' && window.history && typeof window.history.pushState === 'function') { const st = { genericUiRoute: routeHash, genericUiIndex: historyIndex, genericUiStateJson: hasStateJson ? stateJson : null }; const url = routeHash ? ('#' + routeHash) : '#'; window.history.pushState(st, title, url); } } catch (e) {} }")
private external fun wasmHistoryPushState(
    routeHash: String,
    historyIndex: Int,
    title: String,
    stateJson: String,
    hasStateJson: Boolean
)

@JsFun("(routeHash, historyIndex, title, stateJson, hasStateJson) => { try { if (typeof window !== 'undefined' && window.history && typeof window.history.replaceState === 'function') { const st = { genericUiRoute: routeHash, genericUiIndex: historyIndex, genericUiStateJson: hasStateJson ? stateJson : null }; const url = routeHash ? ('#' + routeHash) : '#'; window.history.replaceState(st, title, url); } } catch (e) {} }")
private external fun wasmHistoryReplaceState(
    routeHash: String,
    historyIndex: Int,
    title: String,
    stateJson: String,
    hasStateJson: Boolean
)

@JsFun("() => { try { if (typeof window !== 'undefined' && window.history && typeof window.history.back === 'function') { window.history.back(); return true; } } catch (e) {} return false; }")
private external fun wasmHistoryBack(): Boolean

@JsFun("() => { try { if (typeof window !== 'undefined' && window.history && typeof window.history.forward === 'function') { window.history.forward(); return true; } } catch (e) {} return false; }")
private external fun wasmHistoryForward(): Boolean

@JsFun("() => { try { const st = (typeof window !== 'undefined' && window.history) ? window.history.state : null; return st && typeof st.genericUiIndex === 'number'; } catch (e) { return false; } }")
private external fun wasmHasCurrentHistoryIndex(): Boolean

@JsFun("() => { try { const st = (typeof window !== 'undefined' && window.history) ? window.history.state : null; return (st && typeof st.genericUiIndex === 'number') ? (st.genericUiIndex | 0) : 0; } catch (e) { return 0; } }")
private external fun wasmGetCurrentHistoryIndex(): Int

@JsFun("() => { try { const st = (typeof window !== 'undefined' && window.history) ? window.history.state : null; return (st && typeof st.genericUiStateJson === 'string') ? st.genericUiStateJson : null; } catch (e) { return null; } }")
private external fun wasmGetCurrentHistoryStateJson(): String?

@JsFun("(cb) => { if (typeof window !== 'undefined') { window.addEventListener('popstate', (ev) => { const st = ev && ev.state ? ev.state : null; const rawHash = (window.location && window.location.hash) ? window.location.hash : ''; const fallbackRoute = rawHash.startsWith('#') ? rawHash.substring(1) : rawHash; const route = (st && typeof st.genericUiRoute === 'string') ? st.genericUiRoute : fallbackRoute; const hasIdx = !!(st && typeof st.genericUiIndex === 'number'); const idx = hasIdx ? (st.genericUiIndex | 0) : 0; const hasJson = !!(st && typeof st.genericUiStateJson === 'string'); const json = hasJson ? st.genericUiStateJson : ''; cb(route, hasIdx, idx, hasJson, json); }); } }")
private external fun wasmRegisterPopStateListener(
    cb: (String, Boolean, Int, Boolean, String) -> Unit
)

@JsFun("(peer, cb) => { " +
    "try { " +
    "  const prev = peer.__genericUiResizeObserver; " +
    "  if (prev && typeof prev.disconnect === 'function') { prev.disconnect(); peer.__genericUiResizeObserver = null; } " +
    "  peer.__genericUiLayoutSizeCb = cb; " +
    "  const emitCurrent = () => { " +
    "    if (peer.__genericUiLayoutSizeCb !== cb) return; " +
    "    const w = (peer.clientWidth || peer.offsetWidth || 0) | 0; " +
    "    const h = (peer.clientHeight || peer.offsetHeight || 0) | 0; " +
    "    cb(w, h); " +
    "  }; " +
    "  if (typeof ResizeObserver === 'function') { " +
    "    const observer = new ResizeObserver((entries) => { " +
    "      const activeCb = peer.__genericUiLayoutSizeCb; " +
    "      if (typeof activeCb !== 'function') return; " +
    "      let w = (peer.clientWidth || peer.offsetWidth || 0) | 0; " +
    "      let h = (peer.clientHeight || peer.offsetHeight || 0) | 0; " +
    "      if (entries && entries.length > 0 && entries[0].contentRect) { " +
    "        const cr = entries[0].contentRect; " +
    "        if (cr.width > 0) w = Math.round(cr.width) | 0; " +
    "        if (cr.height > 0) h = Math.round(cr.height) | 0; " +
    "      } " +
    "      activeCb(w, h); " +
    "    }); " +
    "    observer.observe(peer); " +
    "    peer.__genericUiResizeObserver = observer; " +
    "  } " +
    "  if (typeof requestAnimationFrame === 'function') requestAnimationFrame(emitCurrent); " +
    "} catch (_e) {} }")
private external fun wasmObserveElementLayoutSize(peer: JsAny, cb: (Int, Int) -> Unit)

@JsFun("(peer) => { " +
    "try { " +
    "  const prev = peer.__genericUiResizeObserver; " +
    "  if (prev && typeof prev.disconnect === 'function') prev.disconnect(); " +
    "  peer.__genericUiResizeObserver = null; " +
    "  peer.__genericUiLayoutSizeCb = null; " +
    "} catch (_e) {} }")
private external fun wasmUnobserveElementLayoutSize(peer: JsAny)

@JsFun("(key) => { try { const g = typeof window !== 'undefined' ? window : globalThis; const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; const e = s && s[key]; if (!e) return null; if (e.imageElement && typeof e.imageElement.src === 'string' && e.imageElement.src) return e.imageElement.src; if (typeof e.url === 'string' && e.url) return e.url; if (typeof e.relativeUrl === 'string' && e.relativeUrl) return e.relativeUrl; return (typeof e.dataUrl === 'string' && e.dataUrl) ? e.dataUrl : null; } catch (err) { return null; } }")
private external fun wasmGetPreloadedResourceUrl(key: String): String?

@JsFun("(key) => { try { const g = typeof window !== 'undefined' ? window : globalThis; const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; const e = s && s[key]; if (!e) return null; const isImg = e.kind === 'image' || (typeof e.mimeType === 'string' && e.mimeType.toLowerCase().indexOf('image/') === 0) || !!e.imageElement; if (!isImg) return null; if (e.imageElement && typeof e.imageElement.src === 'string' && e.imageElement.src) return e.imageElement.src; if (typeof e.url === 'string' && e.url) return e.url; if (typeof e.relativeUrl === 'string' && e.relativeUrl) return e.relativeUrl; return (typeof e.dataUrl === 'string' && e.dataUrl) ? e.dataUrl : null; } catch (err) { return null; } }")
private external fun wasmGetPreloadedImageUrl(key: String): String?

@JsFun("(key) => { try { const g = typeof window !== 'undefined' ? window : globalThis; const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; const e = s && s[key]; if (!e) return false; if (e.loaded === true) return true; if (e.imageElement && e.imageElement.complete === true) return true; return typeof e.dataUrl === 'string' && e.dataUrl.toLowerCase().indexOf('data:image/') === 0; } catch (err) { return false; } }")
private external fun wasmIsPreloadedImageReady(key: String): Boolean

@JsFun("(key) => { try { const g = typeof window !== 'undefined' ? window : globalThis; const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; const e = s && s[key]; if (!e) return 0; const nw = (e.naturalWidth | 0) || (e.imageElement && (e.imageElement.naturalWidth | 0)) || 0; return nw > 0 ? nw : 0; } catch (err) { return 0; } }")
private external fun wasmGetPreloadedImageWidth(key: String): Int

@JsFun("(key) => { try { const g = typeof window !== 'undefined' ? window : globalThis; const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; const e = s && s[key]; if (!e) return 0; const nh = (e.naturalHeight | 0) || (e.imageElement && (e.imageElement.naturalHeight | 0)) || 0; return nh > 0 ? nh : 0; } catch (err) { return 0; } }")
private external fun wasmGetPreloadedImageHeight(key: String): Int

@JsFun("(key) => { try { const g = typeof window !== 'undefined' ? window : globalThis; const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; const e = s && s[key]; if (!e || !e.bytes) return -1; const b = e.bytes; return typeof b.length === 'number' ? (b.length | 0) : (typeof b.byteLength === 'number' ? (b.byteLength | 0) : -1); } catch (err) { return -1; } }")
private external fun wasmGetPreloadedBytesLength(key: String): Int

@JsFun("(key, onByte) => { try { const g = typeof window !== 'undefined' ? window : globalThis; const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; const e = s && s[key]; const b = e && e.bytes; if (!b) return false; const len = typeof b.length === 'number' ? b.length : (typeof b.byteLength === 'number' ? b.byteLength : -1); if (len < 0) return false; for (let i = 0; i < len; i++) onByte(i, b[i] & 0xFF); return true; } catch (err) { return false; } }")
private external fun wasmCopyPreloadedBytes(key: String, onByte: (Int, Int) -> Unit): Boolean

@JsFun("(key) => { try { const g = typeof window !== 'undefined' ? window : globalThis; const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; const e = s && s[key]; return (e && typeof e.dataUrl === 'string') ? e.dataUrl : null; } catch (err) { return null; } }")
private external fun wasmGetPreloadedDataUrl(key: String): String?

@JsFun("(key) => { try { const g = typeof window !== 'undefined' ? window : globalThis; const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; const e = s && s[key]; return (e && typeof e.text === 'string') ? e.text : null; } catch (err) { return null; } }")
private external fun wasmGetPreloadedText(key: String): String?

@JsFun("(key) => { try { const g = typeof window !== 'undefined' ? window : globalThis; const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; return !!(s && s[key]); } catch (err) { return false; } }")
private external fun wasmHasPreloadedResource(key: String): Boolean

@JsFun("(key, mimeType, dataUrl, text, hasText) => { try { const slash = key.lastIndexOf('/'); const base = slash >= 0 ? key.substring(slash + 1) : key; const dot = base.lastIndexOf('.'); const stem = dot > 0 ? base.substring(0, dot) : base; const rec = { id: key, path: key, name: stem, mimeType: mimeType, dataUrl: dataUrl, text: hasText ? text : null }; if (typeof mimeType === 'string' && mimeType.indexOf('image/') === 0 && typeof Image === 'function') { const img = new Image(); img.decoding = 'async'; img.src = dataUrl; rec.imageElement = img; } return rec; } catch (err) { return null; } }")
private external fun wasmCreatePreloadedRecord(
    key: String,
    mimeType: String,
    dataUrl: String,
    text: String,
    hasText: Boolean
): JsAny?

@JsFun("(key, url, mimeType, kind, loaded, naturalWidth, naturalHeight) => { try { const slash = key.lastIndexOf('/'); const base = slash >= 0 ? key.substring(slash + 1) : key; const dot = base.lastIndexOf('.'); const stem = dot > 0 ? base.substring(0, dot) : base; return { kind: kind, id: key, path: key, name: stem, url: url, relativeUrl: url, mimeType: mimeType, loaded: !!loaded, naturalWidth: naturalWidth | 0, naturalHeight: naturalHeight | 0 }; } catch (err) { return null; } }")
private external fun wasmCreatePreloadedUrlRecord(
    key: String,
    url: String,
    mimeType: String,
    kind: String,
    loaded: Boolean,
    naturalWidth: Int,
    naturalHeight: Int
): JsAny?

@JsFun("(key, rec, overwrite) => { try { if (!rec) return; const g = typeof window !== 'undefined' ? window : globalThis; if (!g.__GENERICUI_PRELOADED_RESOURCES__) g.__GENERICUI_PRELOADED_RESOURCES__ = {}; const store = g.__GENERICUI_PRELOADED_RESOURCES__; if (overwrite || !store[key]) store[key] = rec; } catch (err) {} }")
private external fun wasmPutPreloadedRecordKey(key: String, rec: JsAny, overwrite: Boolean)

@JsFun("() => { try { const g = typeof window !== 'undefined' ? window : globalThis; if (g) g.__GENERICUI_PRELOADED_RESOURCES__ = {}; } catch (err) {} }")
private external fun wasmClearPreloadedResources()

@JsFun(
    "(relCandidate) => { " +
        "try { " +
        "  const g = typeof globalThis !== 'undefined' ? globalThis : null; " +
        "  const proc = g && g.process ? g.process : null; " +
        "  const rootDir = proc && proc.env ? proc.env.GENERICUI_WEB_RESOURCE_ROOT : null; " +
        "  if (typeof rootDir !== 'string' || !rootDir.trim()) return null; " +
        "  let fs = null; " +
        "  let path = null; " +
        "  if (proc && typeof proc.getBuiltinModule === 'function') { " +
        "    try { fs = proc.getBuiltinModule('node:fs') || proc.getBuiltinModule('fs'); } catch (_e) {} " +
        "    try { path = proc.getBuiltinModule('node:path') || proc.getBuiltinModule('path'); } catch (_e) {} " +
        "  } " +
        "  if (!fs || !path) { " +
        "    const reqFn = (g && typeof g['require'] === 'function') " +
        "      ? g['require'] " +
        "      : (proc && proc.mainModule && typeof proc.mainModule['require'] === 'function' " +
        "        ? proc.mainModule['require'].bind(proc.mainModule) : null); " +
        "    if (reqFn) { " +
        "      if (!fs) { try { fs = reqFn('node:fs') || reqFn('fs'); } catch (_e) {} } " +
        "      if (!path) { try { path = reqFn('node:path') || reqFn('path'); } catch (_e) {} } " +
        "    } " +
        "  } " +
        "  if (!fs || !path) return null; " +
        "  const rootAbs = path.resolve(rootDir); " +
        "  const targetAbs = path.resolve(rootAbs, relCandidate); " +
        "  const rootPrefix = rootAbs.endsWith(path.sep) ? rootAbs : (rootAbs + path.sep); " +
        "  if (targetAbs !== rootAbs && !targetAbs.startsWith(rootPrefix)) return null; " +
        "  if (!fs.existsSync(targetAbs)) return null; " +
        "  const st = fs.statSync(targetAbs); " +
        "  if (!st || typeof st.isFile !== 'function' || !st.isFile()) return null; " +
        "  const buf = fs.readFileSync(targetAbs); " +
        "  if (!buf) return null; " +
        "  if (typeof Buffer !== 'undefined' && typeof Buffer.from === 'function') { " +
        "    return Buffer.from(buf).toString('base64'); " +
        "  } " +
        "  return null; " +
        "} catch (_e) { return null; } }"
)
private external fun wasmReadNodeStagedResourceBase64(relCandidate: String): String?

@JsFun("(key) => { " +
    "try { " +
    "  const g = typeof window !== 'undefined' ? window : globalThis; " +
    "  const s = g && g.__GENERICUI_PRELOADED_RESOURCES__; " +
    "  return (s && s[key]) ? s[key] : null; " +
    "} catch (_e) { return null; } }")
private external fun wasmFindPreloadedRecordByKey(key: String): JsAny?

@JsFun("(byteLen, getByteAt) => { " +
    "try { " +
    "  const g = typeof window !== 'undefined' ? window : globalThis; " +
    "  const store = g && g.__GENERICUI_PRELOADED_RESOURCES__; " +
    "  if (!store || byteLen <= 0) return null; " +
    "  const keys = Object.keys(store); " +
    "  const headCount = Math.min(16, byteLen); " +
    "  const tailStart = Math.max(0, byteLen - 16); " +
    "  for (let k = 0; k < keys.length; k++) { " +
    "    const rec = store[keys[k]]; " +
    "    if (!rec || !rec.bytes) continue; " +
    "    const b = rec.bytes; " +
    "    const len = typeof b.length === 'number' ? b.length : (typeof b.byteLength === 'number' ? b.byteLength : -1); " +
    "    if (len !== byteLen) continue; " +
    "    let match = true; " +
    "    for (let i = 0; i < headCount; i++) { " +
    "      if ((b[i] & 0xFF) !== (getByteAt(i) & 0xFF)) { match = false; break; } " +
    "    } " +
    "    if (!match) continue; " +
    "    for (let i = tailStart; i < byteLen; i++) { " +
    "      if ((b[i] & 0xFF) !== (getByteAt(i) & 0xFF)) { match = false; break; } " +
    "    } " +
    "    if (match) return rec; " +
    "  } " +
    "  return null; " +
    "} catch (_e) { return null; } }")
private external fun wasmFindPreloadedRecordByBytes(
    byteLen: Int,
    getByteAt: (Int) -> Int
): JsAny?

@JsFun("(rec) => { " +
    "try { " +
    "  if (!rec) return 0; " +
    "  let img = rec.imageElement; " +
    "  const urlCandidate = (typeof rec.url === 'string' && rec.url) ? rec.url : ((typeof rec.dataUrl === 'string' && rec.dataUrl) ? rec.dataUrl : ''); " +
    "  if ((!img || !img.complete || !(img.naturalWidth > 0)) && urlCandidate && (urlCandidate.indexOf('data:image/') === 0 || rec.kind === 'image' || (typeof rec.mimeType === 'string' && rec.mimeType.indexOf('image/') === 0)) && typeof Image === 'function') { " +
    "    if (!img) { img = new Image(); img.decoding = 'async'; img.src = urlCandidate; rec.imageElement = img; } " +
    "  } " +
    "  if (img && img.complete && img.naturalWidth > 0) return img.naturalWidth | 0; " +
    "  if (rec.naturalWidth > 0) return rec.naturalWidth | 0; " +
    "  return 0; " +
    "} catch (_e) { return 0; } }")
private external fun wasmGetPreloadedRecordWidth(rec: JsAny): Int

@JsFun("(rec) => { " +
    "try { " +
    "  if (!rec) return 0; " +
    "  const img = rec.imageElement; " +
    "  if (img && img.complete && img.naturalHeight > 0) return img.naturalHeight | 0; " +
    "  if (rec.naturalHeight > 0) return rec.naturalHeight | 0; " +
    "  return 0; " +
    "} catch (_e) { return 0; } }")
private external fun wasmGetPreloadedRecordHeight(rec: JsAny): Int

@JsFun("(rec, outW, outH) => { " +
    "try { " +
    "  if (!rec || typeof document === 'undefined') return null; " +
    "  const img = rec.imageElement; " +
    "  if (!img || !img.complete || !(img.naturalWidth > 0)) return null; " +
    "  const canvas = document.createElement('canvas'); " +
    "  canvas.width = outW; canvas.height = outH; " +
    "  const ctx = canvas.getContext('2d'); " +
    "  if (!ctx) return null; " +
    "  ctx.drawImage(img, 0, 0, outW, outH); " +
    "  return canvas; " +
    "} catch (_e) { return null; } }")
private external fun wasmRenderPreloadedRecordToCanvas(rec: JsAny, outW: Int, outH: Int): JsAny?

@JsFun("(peer, mimeType) => { " +
    "try { " +
    "  if (!peer) return null; " +
    "  if (typeof peer.toDataURL === 'function') { " +
    "    const url = peer.toDataURL(mimeType); " +
    "    return (typeof url === 'string' && url.indexOf('data:') === 0) ? url : null; " +
    "  } " +
    "  if (peer.complete && peer.naturalWidth > 0 && peer.naturalHeight > 0 && typeof document !== 'undefined') { " +
    "    const c = document.createElement('canvas'); " +
    "    c.width = peer.naturalWidth | 0; c.height = peer.naturalHeight | 0; " +
    "    const ctx = c.getContext('2d'); " +
    "    if (!ctx) return null; " +
    "    ctx.drawImage(peer, 0, 0, c.width, c.height); " +
    "    const url = c.toDataURL(mimeType); " +
    "    return (typeof url === 'string' && url.indexOf('data:') === 0) ? url : null; " +
    "  } " +
    "  return null; " +
    "} catch (_e) { return null; } }")
private external fun wasmSurfacePeerToDataUrl(peer: JsAny, mimeType: String): String?

@JsFun("(canvasPeer, outW, outH, emitFourBytes) => { " +
    "try { " +
    "  const ctx = canvasPeer.getContext('2d'); " +
    "  if (!ctx) return false; " +
    "  const imgData = ctx.getImageData(0, 0, outW, outH); " +
    "  const d = imgData.data; " +
    "  const total = outW * outH * 4; " +
    "  for (let i = 0; i < total; i += 4) { " +
    "    const packed = ((d[i] & 0xFF) << 24) | ((d[i + 1] & 0xFF) << 16) | ((d[i + 2] & 0xFF) << 8) | (d[i + 3] & 0xFF); " +
    "    emitFourBytes(i, packed); " +
    "  } " +
    "  return true; " +
    "} catch (_e) { return false; } }")
private external fun wasmReadCanvasRgbaPixels(
    canvasPeer: JsAny,
    outW: Int,
    outH: Int,
    emitFourBytes: (Int, Int) -> Unit
): Boolean

@JsFun("(text, typeSuffix) => { try { const g = typeof window !== 'undefined' ? window : globalThis; if (g && g.GenericUiSplash) { if (typeof g.GenericUiSplash.setStatus === 'function') g.GenericUiSplash.setStatus(text, typeSuffix); else if (typeof g.GenericUiSplash.setApplicationStatus === 'function') g.GenericUiSplash.setApplicationStatus(text, typeSuffix); } } catch (_e) {} }")
private external fun wasmSetSplashStatus(text: String, typeSuffix: String)

@JsFun("(pct, typeSuffix) => { try { const g = typeof window !== 'undefined' ? window : globalThis; if (g && g.GenericUiSplash && typeof g.GenericUiSplash.setProgress === 'function') g.GenericUiSplash.setProgress(pct, typeSuffix); } catch (_e) {} }")
private external fun wasmSetSplashProgress(pct: Int, typeSuffix: String)

@JsFun("(msg, stack, title) => { try { const g = typeof window !== 'undefined' ? window : globalThis; if (g && g.GenericUiSplash) { if (typeof g.GenericUiSplash.setError === 'function') g.GenericUiSplash.setError(msg, stack, title); else if (typeof g.GenericUiSplash.showError === 'function') { const e = new Error(msg); e.name = title; if (stack) e.stack = stack; g.GenericUiSplash.showError(e, title); } } } catch (_e) {} }")
private external fun wasmSetSplashError(msg: String, stack: String, title: String)

@JsFun("(fadeDurationMs) => { try { const g = typeof window !== 'undefined' ? window : globalThis; if (g && g.GenericUiSplash && typeof g.GenericUiSplash.finish === 'function') g.GenericUiSplash.finish(fadeDurationMs); } catch (_e) {} }")
private external fun wasmFinishSplash(fadeDurationMs: Int)

@JsFun("(peer, onFileRead, onAllDone) => { " +
    "try { " +
    "  const files = peer.files; " +
    "  const len = (files && typeof files.length === 'number') ? (files.length | 0) : 0; " +
    "  if (len <= 0) { onAllDone(); return; } " +
    "  let remaining = len; " +
    "  for (let i = 0; i < len; i++) { " +
    "    const f = files[i]; " +
    "    const name = (f && typeof f.name === 'string') ? f.name : 'file'; " +
    "    const path = (f && typeof f.webkitRelativePath === 'string' && f.webkitRelativePath.length > 0) ? f.webkitRelativePath : name; " +
    "    const size = (f && typeof f.size === 'number') ? f.size : 0; " +
    "    const mime = (f && typeof f.type === 'string') ? f.type : ''; " +
    "    const reader = new FileReader(); " +
    "    reader.onload = () => { " +
    "      const res = typeof reader.result === 'string' ? reader.result : ''; " +
    "      onFileRead(name, path, size, mime, res); " +
    "      remaining--; if (remaining === 0) onAllDone(); " +
    "    }; " +
    "    reader.onerror = () => { " +
    "      remaining--; if (remaining === 0) onAllDone(); " +
    "    }; " +
    "    reader.readAsDataURL(f); " +
    "  } " +
    "} catch (_e) { onAllDone(); } }")
private external fun wasmReadFileInputFiles(
    peer: JsAny,
    onFileRead: (String, String, Double, String, String) -> Unit,
    onAllDone: () -> Unit
)

@JsFun("(fileName, mimeType, dataUrl) => { " +
    "try { " +
    "  const commaIdx = dataUrl.indexOf(','); " +
    "  const b64 = commaIdx >= 0 ? dataUrl.substring(commaIdx + 1) : dataUrl; " +
    "  const binStr = typeof atob === 'function' ? atob(b64) : ''; " +
    "  const u8 = new Uint8Array(binStr.length); " +
    "  for (let i = 0; i < binStr.length; i++) u8[i] = binStr.charCodeAt(i) & 0xFF; " +
    "  const blob = new Blob([u8], { type: mimeType || 'application/octet-stream' }); " +
    "  const url = URL.createObjectURL(blob); " +
    "  const a = document.createElement('a'); " +
    "  a.href = url; a.download = fileName || 'download.bin'; a.style.display = 'none'; " +
    "  if (document.body) document.body.appendChild(a); " +
    "  a.click(); " +
    "  if (a.parentNode) a.parentNode.removeChild(a); " +
    "  setTimeout(() => { URL.revokeObjectURL(url); }, 1000); " +
    "  return true; " +
    "} catch (_e) { return false; } }")
private external fun wasmTriggerBrowserFileDownload(
    fileName: String,
    mimeType: String,
    dataUrl: String
): Boolean

actual object WebBrowserDomBridge {
    private val ACTIVE_ELEMENT_EDITABLE_TOKEN: Any = Any()
    private var nextPeerId: Int = 1
    private val peerById = HashMap<Int, WebDomElement>()
    private var popupCaptureInstalled: Boolean = false
    private var lastDomKeyEventId: Int = 0
    private var lastDomKeyEvent: KeyEvent? = null

    private fun toKeyEvent(
        eventId: Int,
        key: String,
        code: String,
        shiftKey: Boolean,
        ctrlKey: Boolean,
        altKey: Boolean,
        metaKey: Boolean,
        isRepeat: Boolean,
        isTargetTextInput: Boolean
    ): KeyEvent {
        com.nexustools.genericui.event.InputFocusManager.setEditableInputFocused(
            isTargetTextInput,
            ACTIVE_ELEMENT_EDITABLE_TOKEN
        )
        val existing = lastDomKeyEvent
        if (eventId > 0 && eventId == lastDomKeyEventId && existing != null) {
            return existing
        }
        val normalizedKey = KeyEvent.normalizeKeyName(key).ifEmpty { key }
        val created = KeyEvent(
            key = normalizedKey,
            code = code,
            shiftKey = shiftKey,
            ctrlKey = ctrlKey,
            altKey = altKey,
            metaKey = metaKey,
            isRepeat = isRepeat,
            isTargetTextInput = isTargetTextInput
        )
        if (eventId > 0) {
            lastDomKeyEventId = eventId
            lastDomKeyEvent = created
        }
        return created
    }

    private fun pointerFromWasmArgs(
        clientX: Float,
        clientY: Float,
        rectLeft: Float,
        rectTop: Float,
        button: Int,
        buttonsMask: Int,
        pressure: Float,
        pointerId: Int,
        clickCount: Int,
        flags: Int
    ): PointerEvent = buildBrowserPointerEvent(
        clientX = clientX,
        clientY = clientY,
        rectLeft = rectLeft,
        rectTop = rectTop,
        button = button,
        buttonsMask = buttonsMask,
        pressure = pressure,
        pointerId = pointerId,
        isPrimary = (flags and 16) != 0,
        shiftKey = (flags and 1) != 0,
        ctrlKey = (flags and 2) != 0,
        altKey = (flags and 4) != 0,
        metaKey = (flags and 8) != 0,
        clickCount = clickCount
    )

    actual val isBrowserEnvironment: Boolean
        get() = wasmIsBrowserEnv()

    private fun ensurePopupCaptureInstalled() {
        if (popupCaptureInstalled || !isBrowserEnvironment) return
        popupCaptureInstalled = true
        wasmEnsurePopupCaptureListenersInstalled(
            hasPopupFn = { com.nexustools.genericui.event.PopupMouseCaptureManager.hasActivePopup },
            onDownFn = { cx, cy, pid ->
                WebDomElement.interceptPopupPointerDown(cx, cy, peerById[pid])
            },
            onUpFn = { cx, cy, pid ->
                WebDomElement.interceptPopupPointerUp(cx, cy, peerById[pid])
            },
            onClickFn = { cx, cy, pid ->
                WebDomElement.interceptPopupClick(cx, cy, peerById[pid])
            }
        )
    }

    actual fun createPeer(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer = wasmCreateElement(element.tagName, element.isSvgNamespace)
        val pid = nextPeerId++
        peerById[pid] = element
        wasmSetPeerId(peer, pid)
        element.browserPeer = peer
        ensurePopupCaptureInstalled()
        attachInteractiveListeners(element, peer)
    }

    private fun attachInteractiveListeners(model: WebDomElement, peer: JsAny) {
        wasmAttachBasicListeners(
            peer = peer,
            onClick = { originPid, isDirectTarget ->
                if (!model.disabled) {
                    val originModel = peerById[originPid] ?: model
                    val isModalContainer = model.tagName.equals("genericui:dialogwindow", ignoreCase = true) ||
                        model.tagName.equals("genericui:modal", ignoreCase = true) ||
                        model.classList.contains("modal") ||
                        model.enumClasses.contains("modal")
                    if (!isModalContainer || isDirectTarget || originModel === model) {
                        model.dispatchFromBrowser("click", originModel)
                    }
                }
            },
            onFocus = { isEditable ->
                if (findEnclosingWebBaseNativeImpl(model)?.isEffectivelyFocusableInDom() == false) {
                    wasmForceBlurElement(peer)
                } else {
                    if (isEditable) {
                        com.nexustools.genericui.event.InputFocusManager.setEditableInputFocused(true, model)
                    }
                    model.dispatchFromBrowser("focus", null)
                }
            },
            onBlur = { isEditable ->
                if (isEditable) {
                    com.nexustools.genericui.event.InputFocusManager.setEditableInputFocused(false, model)
                }
                model.dispatchFromBrowser("blur", null)
            },
            onDblClick = {
                if (!model.disabled) {
                    model.dispatchFromBrowser("dblclick", null)
                }
            },
            onMouseEnter = {
                if (!model.disabled) {
                    model.dispatchFromBrowser("mouseenter", null)
                }
            },
            onMouseLeave = {
                if (!model.disabled) {
                    model.dispatchFromBrowser("mouseleave", null)
                }
            },
            onInput = { v, c ->
                model.updateValueFromBrowser(v)
                model.updateCheckedFromBrowser(c)
                model.dispatchFromBrowser("input", model.value)
            },
            onChange = { v, c ->
                model.updateValueFromBrowser(v)
                model.updateCheckedFromBrowser(c)
                if (model.tagName.equals("input", ignoreCase = true) && model.getAttribute("type") == "file") {
                    handleWasmFileInputChange(model, peer)
                } else {
                    model.dispatchFromBrowser("change", model.value)
                }
            },
            onCancel = {
                model.dispatchFromBrowser("cancel", null)
            },
            onWheel = { cx, cy, rl, rt, dx, dy, dz, shift, ctrl, alt, meta ->
                val we = buildBrowserWheelEvent(
                    clientX = cx,
                    clientY = cy,
                    rectLeft = rl,
                    rectTop = rt,
                    deltaX = dx,
                    deltaY = dy,
                    deltaZ = dz,
                    shiftKey = shift,
                    ctrlKey = ctrl,
                    altKey = alt,
                    metaKey = meta
                )
                model.dispatchFromBrowser("wheel", we)
                we.isPropagationStopped
            },
            onLoad = {
                model.dispatchFromBrowser("load", null)
            },
            onError = {
                model.dispatchFromBrowser("error", null)
            },
            onScroll = { st, sl, cw, ch, sw, sh ->
                model.updateScrollFromBrowser(st, sl, cw, ch, sw, sh)
                model.dispatchFromBrowser("scroll", null)
            }
        )
        wasmAttachInputListeners(
            peer = peer,
            hasContextMenuListener = { "contextmenu" in model.eventListeners },
            onContextMenu = { cx, cy, rl, rt, btn, btns, pressure, pointerId, clickCount, flags ->
                if (!model.disabled && "contextmenu" in model.eventListeners) {
                    val pe = pointerFromWasmArgs(cx, cy, rl, rt, btn, btns, pressure, pointerId, clickCount, flags)
                    model.dispatchFromBrowser("contextmenu", pe)
                    pe.isPropagationStopped
                } else {
                    false
                }
            },
            onLongPressContextMenu = { lx, ly, rl, rt ->
                if (!model.disabled && "contextmenu" in model.eventListeners) {
                    model.dispatchEvent(
                        "contextmenu",
                        buildBrowserPointerEvent(
                            clientX = lx,
                            clientY = ly,
                            rectLeft = rl,
                            rectTop = rt,
                            button = 2
                        )
                    )
                }
            },
            onPointerDown = { cx, cy, rl, rt, btn, btns, pressure, pointerId, clickCount, flags ->
                if (!model.disabled) {
                    wasmEnsureGlobalWindowPointerDragBridge(
                        onMove = { mx, my, mbtn, mbtns, mpressure, mpid, mcc, mflags ->
                            if (com.nexustools.genericui.event.PointerDragManager.isDragging) {
                                com.nexustools.genericui.event.PointerDragManager.notifyGlobalPointerMove(
                                    pointerFromWasmArgs(mx, my, 0f, 0f, mbtn, mbtns, mpressure, mpid, mcc, mflags)
                                )
                            }
                        },
                        onUp = { ux, uy, ubtn, ubtns, upressure, upid, ucc, uflags ->
                            if (com.nexustools.genericui.event.PointerDragManager.isDragging) {
                                com.nexustools.genericui.event.PointerDragManager.notifyGlobalPointerUp(
                                    pointerFromWasmArgs(ux, uy, 0f, 0f, ubtn, ubtns, upressure, upid, ucc, uflags)
                                )
                            }
                        }
                    )
                    val pe = pointerFromWasmArgs(cx, cy, rl, rt, btn, btns, pressure, pointerId, clickCount, flags)
                    model.dispatchFromBrowser("pointerdown", pe)
                    pe.isPropagationStopped
                } else {
                    false
                }
            },
            onPointerMove = { cx, cy, rl, rt, btn, btns, pressure, pointerId, clickCount, flags ->
                if (!model.disabled) {
                    val pe = pointerFromWasmArgs(cx, cy, rl, rt, btn, btns, pressure, pointerId, clickCount, flags)
                    model.dispatchFromBrowser("pointermove", pe)
                    pe.isPropagationStopped
                } else {
                    false
                }
            },
            onPointerUp = { cx, cy, rl, rt, btn, btns, pressure, pointerId, clickCount, flags ->
                if (!model.disabled) {
                    val pe = pointerFromWasmArgs(cx, cy, rl, rt, btn, btns, pressure, pointerId, clickCount, flags)
                    model.dispatchFromBrowser("pointerup", pe)
                    pe.isPropagationStopped
                } else {
                    false
                }
            },
            onKeyDown = { eventId, key, code, shift, ctrl, alt, meta, repeat, isEditable ->
                if (!model.disabled) {
                    val isWindowTag = model.tagName.equals("genericui:window", ignoreCase = true)
                    val hasListener = isWindowTag ||
                        (model.ownerNativeImpl as? WebBaseNativeImpl)?.hasKeyDownListener() == true ||
                        model.eventListeners["keydown"]?.isNotEmpty() == true
                    if (hasListener) {
                        val ke = toKeyEvent(eventId, key, code, shift, ctrl, alt, meta, repeat, isEditable)
                        model.dispatchFromBrowser("keydown", ke)
                        val stopBit = if (ke.isPropagationStopped) 1 else 0
                        val preventBit = if (shouldPreventDefaultBrowserKeyEvent(ke)) 2 else 0
                        stopBit or preventBit
                    } else {
                        com.nexustools.genericui.event.InputFocusManager.setEditableInputFocused(
                            isEditable,
                            ACTIVE_ELEMENT_EDITABLE_TOKEN
                        )
                        0
                    }
                } else {
                    0
                }
            },
            onKeyUp = { eventId, key, code, shift, ctrl, alt, meta, repeat, isEditable ->
                if (!model.disabled) {
                    val isWindowTag = model.tagName.equals("genericui:window", ignoreCase = true)
                    val hasListener = isWindowTag ||
                        (model.ownerNativeImpl as? WebBaseNativeImpl)?.hasKeyUpListener() == true ||
                        model.eventListeners["keyup"]?.isNotEmpty() == true
                    if (hasListener) {
                        val ke = toKeyEvent(eventId, key, code, shift, ctrl, alt, meta, repeat, isEditable)
                        model.dispatchFromBrowser("keyup", ke)
                        if (ke.isPropagationStopped) 1 else 0
                    } else {
                        com.nexustools.genericui.event.InputFocusManager.setEditableInputFocused(
                            isEditable,
                            ACTIVE_ELEMENT_EDITABLE_TOKEN
                        )
                        0
                    }
                } else {
                    0
                }
            }
        )
    }

    private fun handleWasmFileInputChange(element: WebDomElement, peer: JsAny) {
        val selected = ArrayList<SelectedFile>()
        wasmReadFileInputFiles(
            peer = peer,
            onFileRead = { name, path, size, mime, dataUrl ->
                val bytes = DataUrlCodec.decodeBytes(dataUrl) ?: ByteArray(0)
                selected.add(
                    SelectedFile(
                        name = name,
                        pathOrUri = path,
                        sizeBytes = size.toLong(),
                        mimeType = mime.takeIf { it.isNotEmpty() },
                        isDirectory = false,
                        bytesReader = { bytes }
                    )
                )
            },
            onAllDone = {
                element.dispatchFromBrowser("change", selected)
            }
        )
    }

    actual fun bindApplicationRoot(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        ensurePopupCaptureInstalled()
        val oldPeer = element.browserPeer as? JsAny
        val newPeer = wasmBindRoot(oldPeer)
        val pid = nextPeerId++
        peerById[pid] = element
        wasmSetPeerId(newPeer, pid)
        element.browserPeer = newPeer
    }

    actual fun syncElementTree(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        syncElementTreeNodesRecursive(element)
        WebPrintIframeBridge.syncMountedSubtreeIframes(element)
    }

    private fun syncElementTreeNodesRecursive(element: WebDomElement) {
        val parentPeer = element.browserPeer as? JsAny
        if (parentPeer != null) {
            for ((index, child) in element.children.withIndex()) {
                val childPeer = child.browserPeer as? JsAny ?: continue
                wasmInsertChildAt(parentPeer, index, childPeer)
            }
        }
        for (child in element.children) {
            syncElementTreeNodesRecursive(child)
        }
    }

    actual fun syncId(element: WebDomElement, id: String) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetId(peer, id)
    }

    actual fun syncClassName(element: WebDomElement, className: String) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetClassName(peer, element.getEffectiveDomClassName(), element.isSvgNamespace)
    }

    actual fun syncStyle(element: WebDomElement, property: String, value: String?, important: Boolean) {
        val peer = element.browserPeer as? JsAny ?: return
        if (value == null) {
            wasmRemoveStyle(peer, property)
        } else {
            wasmSetStyle(peer, property, value, if (important) "important" else "")
        }
    }

    actual fun clearStyles(element: WebDomElement) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmClearStyles(peer)
    }

    actual fun syncAttribute(element: WebDomElement, name: String, value: String?) {
        val peer = element.browserPeer as? JsAny ?: return
        if (name == "for") {
            if (value == null) wasmRemoveForAttr(peer) else wasmSetForAttr(peer, value)
            return
        }
        if (value == null) wasmRemoveAttr(peer, name) else wasmSetAttr(peer, name, value)
    }

    actual fun syncTextContent(element: WebDomElement, text: String) {
        val peer = element.browserPeer as? JsAny ?: return
        if (element.children.isEmpty()) wasmSetTextContent(peer, text)
    }

    actual fun syncInnerHTML(element: WebDomElement, html: String) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetInnerHtml(peer, html)
    }

    actual fun syncValue(element: WebDomElement, value: String) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetValue(peer, value)
    }

    actual fun syncChecked(element: WebDomElement, checked: Boolean) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetChecked(peer, checked)
    }

    actual fun syncDisabled(element: WebDomElement, disabled: Boolean) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetDisabled(peer, disabled)
    }

    actual fun syncReadOnly(element: WebDomElement, readOnly: Boolean) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetReadOnly(peer, readOnly)
    }

    actual fun syncMultiple(element: WebDomElement, multiple: Boolean) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetMultiple(peer, multiple)
    }

    actual fun syncDirectory(element: WebDomElement, directory: Boolean) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetDirectory(peer, directory)
    }

    actual fun syncAccept(element: WebDomElement, accept: String) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetAccept(peer, accept)
    }

    actual fun syncScrollTop(element: WebDomElement, scrollTop: Double) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetScrollTop(peer, scrollTop)
    }

    actual fun syncScrollLeft(element: WebDomElement, scrollLeft: Double) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmSetScrollLeft(peer, scrollLeft)
    }

    actual fun scrollTo(element: WebDomElement, x: Int, y: Int, smooth: Boolean) {
        val peer = element.browserPeer as? JsAny ?: return
        wasmScrollTo(peer, x, y, smooth)
    }

    actual fun getScrollLeft(element: WebDomElement, fallback: Int): Int {
        val peer = element.browserPeer as? JsAny ?: return fallback
        return wasmGetScrollLeft(peer, fallback)
    }

    actual fun getScrollTop(element: WebDomElement, fallback: Int): Int {
        val peer = element.browserPeer as? JsAny ?: return fallback
        return wasmGetScrollTop(peer, fallback)
    }

    actual fun getScrollWidth(element: WebDomElement, fallback: Int): Int {
        val peer = element.browserPeer as? JsAny ?: return fallback
        return wasmGetScrollWidth(peer, fallback)
    }

    actual fun getScrollHeight(element: WebDomElement, fallback: Int): Int {
        val peer = element.browserPeer as? JsAny ?: return fallback
        return wasmGetScrollHeight(peer, fallback)
    }

    actual fun appendChild(parent: WebDomElement, child: WebDomElement) {
        val parentPeer = parent.browserPeer as? JsAny
        val childPeer = child.browserPeer as? JsAny
        if (parentPeer != null && childPeer != null) {
            wasmAppendChild(parentPeer, childPeer)
        }
        WebPrintIframeBridge.syncMountedSubtreeIframes(child)
    }

    actual fun insertChildAt(parent: WebDomElement, index: Int, child: WebDomElement) {
        val parentPeer = parent.browserPeer as? JsAny
        val childPeer = child.browserPeer as? JsAny
        if (parentPeer != null && childPeer != null) {
            wasmInsertChildAt(parentPeer, index, childPeer)
        }
        WebPrintIframeBridge.syncMountedSubtreeIframes(child)
    }

    actual fun removeChild(parent: WebDomElement, child: WebDomElement) {
        val parentPeer = parent.browserPeer as? JsAny ?: return
        val childPeer = child.browserPeer as? JsAny ?: return
        wasmRemoveChild(parentPeer, childPeer)
    }

    actual fun clearChildren(parent: WebDomElement) {
        val parentPeer = parent.browserPeer as? JsAny ?: return
        wasmClearChildren(parentPeer)
    }

    actual fun getClientWidth(element: WebDomElement, fallback: Int): Int {
        val peer = element.browserPeer as? JsAny ?: return fallback
        return wasmGetClientWidth(peer, fallback)
    }

    actual fun getClientHeight(element: WebDomElement, fallback: Int): Int {
        val peer = element.browserPeer as? JsAny ?: return fallback
        return wasmGetClientHeight(peer, fallback)
    }

    actual fun getOffsetLeft(element: WebDomElement, fallback: Int): Int {
        val peer = element.browserPeer as? JsAny ?: return fallback
        return wasmGetOffsetLeft(peer, fallback)
    }

    actual fun getOffsetTop(element: WebDomElement, fallback: Int): Int {
        val peer = element.browserPeer as? JsAny ?: return fallback
        return wasmGetOffsetTop(peer, fallback)
    }

    actual fun getViewportWidth(fallback: Int): Int =
        if (isBrowserEnvironment) wasmGetViewportWidth(fallback) else fallback

    actual fun getViewportHeight(fallback: Int): Int =
        if (isBrowserEnvironment) wasmGetViewportHeight(fallback) else fallback

    actual fun setDocumentTitle(title: String) {
        if (isBrowserEnvironment) wasmSetDocumentTitle(title)
    }

    actual fun setDocumentTheme(theme: String) {
        val resolved = recordDocumentThemeState(theme)
        if (isBrowserEnvironment) wasmSetDocumentTheme(resolved)
    }

    actual fun syncBootstrapTheme(themeCssValue: String) {
        val resolved = recordDocumentThemeState(themeCssValue)
        if (isBrowserEnvironment) wasmSyncBootstrapTheme(resolved)
    }

    actual fun addStyleSheetLink(id: String, href: String) {
        if (isBrowserEnvironment) wasmAddStyleSheetLink(id, href, false)
    }

    actual fun addStyleSheetLinkBeforeThemeAndApp(id: String, href: String) {
        if (isBrowserEnvironment) wasmAddStyleSheetLink(id, href, true)
    }

    actual fun removeStyleSheetLink(id: String) {
        if (isBrowserEnvironment) wasmRemoveStyleSheetLink(id)
    }

    actual fun setHeadStyleElement(id: String, cssText: String?) {
        if (isBrowserEnvironment) wasmSetHeadStyleElement(id, cssText.orEmpty())
    }

    actual fun isBrowserDarkMode(onSystemThemeChanged: ((Boolean) -> Unit)?): Boolean {
        if (!isBrowserEnvironment) return true
        if (onSystemThemeChanged != null) {
            wasmObserveDarkMode(onSystemThemeChanged)
        }
        return wasmQueryDarkMode()
    }

    actual fun triggerClick(element: WebDomElement): Boolean {
        if (!isBrowserEnvironment) return false
        val peer = element.browserPeer as? JsAny ?: return false
        return wasmTriggerClick(peer)
    }

    actual fun focusDomElement(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer = element.browserPeer as? JsAny ?: return
        wasmFocusElement(peer)
    }

    actual fun blurDomElement(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer = element.browserPeer as? JsAny ?: return
        wasmBlurElement(peer)
    }

    actual fun registerWindowResize(onResize: (Int, Int) -> Unit) {
        if (!isBrowserEnvironment) return
        wasmRegisterWindowResize(onResize)
    }

    actual fun observeElementLayoutSize(
        element: WebDomElement,
        onSizeChanged: ((widthPx: Int, heightPx: Int) -> Unit)?
    ) {
        if (!isBrowserEnvironment) return
        val peer = element.browserPeer as? JsAny ?: return
        if (onSizeChanged == null) {
            wasmUnobserveElementLayoutSize(peer)
            return
        }
        wasmObserveElementLayoutSize(peer) { w, h ->
            element.clientWidth = w
            element.clientHeight = h
            onSizeChanged(w, h)
        }
    }

    actual fun schedulePostLayoutPass(block: () -> Unit) {
        if (!isBrowserEnvironment) return
        wasmSchedulePostLayout(block)
    }

    actual fun requestAnimationFrame(callback: () -> Unit): Int =
        requestAnimationFrameTimestamped { _ -> callback() }

    actual fun requestAnimationFrameTimestamped(callback: (Double) -> Unit): Int =
        wasmRequestAnimationFrameTimestamped(callback)

    actual fun cancelAnimationFrame(handle: Int) {
        if (handle <= 0) return
        wasmCancelAnimationFrame(handle)
    }

    actual fun animateElementProperty(
        element: WebDomElement,
        property: String,
        fromValue: String?,
        toValue: String,
        durationMs: Int,
        delayMs: Int,
        timingCss: String,
        onComplete: (committed: Boolean) -> Unit
    ): Boolean {
        if (!isBrowserEnvironment) return false
        val peer = element.browserPeer as? JsAny ?: return false
        return wasmAnimateElementProperty(
            peer = peer,
            cssProp = property,
            hasFrom = !fromValue.isNullOrEmpty(),
            fromVal = fromValue ?: "",
            toVal = toValue,
            durationMs = durationMs.coerceAtLeast(0),
            delayMs = delayMs.coerceAtLeast(0),
            timingCss = timingCss,
            onComplete = onComplete
        )
    }

    actual fun cancelElementPropertyAnimation(element: WebDomElement, property: String) {
        if (!isBrowserEnvironment) return
        val peer = element.browserPeer as? JsAny ?: return
        wasmCancelElementPropertyAnimation(peer, property)
    }

    actual fun cancelAllElementPropertyAnimations(element: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer = element.browserPeer as? JsAny ?: return
        wasmCancelAllElementPropertyAnimations(peer)
    }

    actual fun scheduleTimeout(delayMs: Int, block: () -> Unit): Boolean =
        if (isBrowserEnvironment) wasmScheduleTimeout(delayMs.coerceAtLeast(0), block) else false

    actual fun setTimeoutId(delayMs: Int, block: () -> Unit): Int =
        if (isBrowserEnvironment) wasmSetTimeoutId(delayMs.coerceAtLeast(0), block) else -1

    actual fun setIntervalId(intervalMs: Int, block: () -> Unit): Int =
        if (isBrowserEnvironment) wasmSetIntervalId(intervalMs.coerceAtLeast(1), block) else -1

    actual fun clearTimeoutId(timerId: Int): Boolean =
        if (isBrowserEnvironment) wasmClearTimeoutId(timerId) else false

    actual fun clearIntervalId(timerId: Int): Boolean =
        if (isBrowserEnvironment) wasmClearIntervalId(timerId) else false

    actual fun showAlert(message: String) {
        if (isBrowserEnvironment) wasmAlert(message)
    }

    actual fun showConfirm(message: String): Boolean =
        if (isBrowserEnvironment) wasmConfirm(message) else false

    actual fun showPrompt(message: String, defaultValue: String): String? =
        if (isBrowserEnvironment) wasmPrompt(message, defaultValue) else null

    actual val hasLocalStorage: Boolean
        get() = isBrowserEnvironment && wasmHasLocalStorage()

    actual fun localStorageGetItem(key: String): String? {
        if (hasLocalStorage) {
            wasmLocalStorageGetItem(key)?.let { return it }
        }
        return headlessLocalStorage[key]
    }

    actual fun localStorageSetItem(key: String, value: String): Boolean {
        if (!hasLocalStorage) {
            headlessLocalStorage[key] = value
            return true
        }
        val stored = wasmLocalStorageSetItem(key, value)
        if (stored) {
            headlessLocalStorage[key] = value
        }
        return stored
    }

    actual fun localStorageRemoveItem(key: String): Boolean {
        val existedInHeadless = headlessLocalStorage.remove(key) != null
        return if (hasLocalStorage) wasmLocalStorageRemoveItem(key) else existedInHeadless
    }

    actual fun localStorageClear(): Boolean {
        headlessLocalStorage.clear()
        return if (hasLocalStorage) wasmLocalStorageClear() else true
    }

    actual fun localStorageKeys(): List<String> {
        val out = LinkedHashSet<String>()
        if (hasLocalStorage) {
            val len = wasmLocalStorageLength()
            for (i in 0 until len) {
                val k = wasmLocalStorageKeyAt(i)
                if (k != null) out.add(k)
            }
        }
        out.addAll(headlessLocalStorage.keys)
        return out.toList()
    }

    actual fun registerStorageListener(onStorageChanged: (key: String?, newValue: String?) -> Unit) {
        headlessStorageListeners.add(onStorageChanged)
        if (!isBrowserEnvironment) return
        wasmRegisterStorageListener { key, hasKey, newValue, hasNewValue ->
            onStorageChanged(
                if (hasKey) key else null,
                if (hasNewValue) newValue else null
            )
        }
    }

    private val headlessHistoryEntries = mutableListOf<Triple<String, Int, String?>>()
    private var headlessHistoryCursor: Int = -1
    private var headlessCurrentHash: String = ""
    private var headlessLocationSearch: String? = null
    private val headlessPopStateListeners = mutableListOf<(String, Int?, String?) -> Unit>()

    actual fun resetSimulatedHistoryState() {
        headlessHistoryEntries.clear()
        headlessHistoryCursor = -1
        headlessCurrentHash = ""
        headlessLocationSearch = null
        headlessPopStateListeners.clear()
    }

    actual fun getLocationHash(): String {
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) return headlessCurrentHash
        return wasmGetLocationHash()
    }

    actual fun getLocationSearch(): String {
        headlessLocationSearch?.let { return it }
        if (!isBrowserEnvironment) return ""
        return wasmGetLocationSearch()
    }

    actual fun setHeadlessLocationSearch(search: String?) {
        headlessLocationSearch = search
    }

    actual fun setLocationHash(hash: String) {
        val clean = hash.removePrefix("#")
        headlessCurrentHash = clean
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) {
            val state = getCurrentHistoryState()
            for (listener in headlessPopStateListeners.toList()) {
                listener(clean, state.first, state.second)
            }
            return
        }
        wasmSetLocationHash(clean)
    }

    actual fun historyPushState(routeHash: String, historyIndex: Int, title: String, stateJson: String?) {
        val clean = routeHash.removePrefix("#")
        headlessCurrentHash = clean
        while (headlessHistoryEntries.size > headlessHistoryCursor + 1 && headlessHistoryEntries.isNotEmpty()) {
            headlessHistoryEntries.removeAt(headlessHistoryEntries.lastIndex)
        }
        headlessHistoryEntries.add(Triple(clean, historyIndex, stateJson))
        headlessHistoryCursor = headlessHistoryEntries.lastIndex
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) return
        wasmHistoryPushState(
            routeHash = clean,
            historyIndex = historyIndex,
            title = title,
            stateJson = stateJson ?: "",
            hasStateJson = stateJson != null
        )
    }

    actual fun historyReplaceState(routeHash: String, historyIndex: Int, title: String, stateJson: String?) {
        val clean = routeHash.removePrefix("#")
        headlessCurrentHash = clean
        if (headlessHistoryCursor in headlessHistoryEntries.indices) {
            headlessHistoryEntries[headlessHistoryCursor] = Triple(clean, historyIndex, stateJson)
        } else {
            headlessHistoryEntries.add(Triple(clean, historyIndex, stateJson))
            headlessHistoryCursor = headlessHistoryEntries.lastIndex
        }
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) return
        wasmHistoryReplaceState(
            routeHash = clean,
            historyIndex = historyIndex,
            title = title,
            stateJson = stateJson ?: "",
            hasStateJson = stateJson != null
        )
    }

    actual fun historyBack(): Boolean {
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) {
            if (headlessHistoryCursor <= 0) return false
            headlessHistoryCursor -= 1
            val entry = headlessHistoryEntries[headlessHistoryCursor]
            headlessCurrentHash = entry.first
            for (listener in headlessPopStateListeners.toList()) {
                listener(entry.first, entry.second, entry.third)
            }
            return true
        }
        return wasmHistoryBack()
    }

    actual fun historyForward(): Boolean {
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) {
            if (headlessHistoryCursor + 1 >= headlessHistoryEntries.size) return false
            headlessHistoryCursor += 1
            val entry = headlessHistoryEntries[headlessHistoryCursor]
            headlessCurrentHash = entry.first
            for (listener in headlessPopStateListeners.toList()) {
                listener(entry.first, entry.second, entry.third)
            }
            return true
        }
        return wasmHistoryForward()
    }

    actual fun getCurrentHistoryState(): Pair<Int?, String?> {
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) {
            val entry = headlessHistoryEntries.getOrNull(headlessHistoryCursor) ?: return null to null
            return entry.second to entry.third
        }
        val idx = if (wasmHasCurrentHistoryIndex()) wasmGetCurrentHistoryIndex() else null
        val json = wasmGetCurrentHistoryStateJson()
        if (idx == null && json == null) {
            val entry = headlessHistoryEntries.getOrNull(headlessHistoryCursor)
            return (entry?.second) to (entry?.third)
        }
        return idx to json
    }

    actual fun registerPopStateListener(onPopState: (routeHash: String, historyIndex: Int?, stateJson: String?) -> Unit) {
        headlessPopStateListeners.add(onPopState)
        if (!isBrowserEnvironment || forceSimulatedHistoryInTest) return
        wasmRegisterPopStateListener { route, hasIdx, idx, hasJson, json ->
            headlessCurrentHash = route
            onPopState(
                route,
                if (hasIdx) idx else null,
                if (hasJson) json else null
            )
        }
    }

    actual fun getPreloadedResourceUrl(key: String): String? {
        for (candidate in expandPreloadedResourceLookupKeys(key)) {
            val found = wasmGetPreloadedResourceUrl(candidate)
            if (!found.isNullOrBlank()) return found
        }
        return getPreloadedUrlFromMemory(key)
    }

    actual fun getPreloadedImageUrl(key: String): String? {
        for (candidate in expandPreloadedResourceLookupKeys(key)) {
            val found = wasmGetPreloadedImageUrl(candidate)
            if (!found.isNullOrBlank()) return found
        }
        return getPreloadedImageUrlFromMemory(key)
    }

    actual fun isPreloadedImageReady(key: String): Boolean {
        for (candidate in expandPreloadedResourceLookupKeys(key)) {
            if (wasmIsPreloadedImageReady(candidate)) return true
        }
        return isPreloadedImageReadyFromMemory(key)
    }

    actual fun getPreloadedImageDimensions(key: String): Pair<Int, Int>? {
        for (candidate in expandPreloadedResourceLookupKeys(key)) {
            val w = wasmGetPreloadedImageWidth(candidate)
            val h = wasmGetPreloadedImageHeight(candidate)
            if (w > 0 && h > 0) return w to h
        }
        return getPreloadedImageDimensionsFromMemory(key)
    }

    actual fun getPreloadedResourceDataUrl(key: String): String? {
        getPreloadedDataUrlFromMemory(key)?.let { return it }
        for (candidate in expandPreloadedResourceLookupKeys(key)) {
            val found = wasmGetPreloadedDataUrl(candidate)
            if (!found.isNullOrBlank()) return found
        }
        return null
    }

    actual fun getPreloadedResourceBytes(key: String): ByteArray? {
        getPreloadedBytesFromMemory(key)?.let { return it }
        for (candidate in expandPreloadedResourceLookupKeys(key)) {
            val len = wasmGetPreloadedBytesLength(candidate)
            if (len >= 0) {
                val out = ByteArray(len)
                if (wasmCopyPreloadedBytes(candidate) { idx, byteVal ->
                        if (idx in out.indices) {
                            out[idx] = byteVal.toByte()
                        }
                    }) {
                    return out
                }
            }
        }
        val dataUrl = getPreloadedResourceDataUrl(key)
        if (!dataUrl.isNullOrBlank()) {
            DataUrlCodec.decodeBytes(dataUrl)?.let { return it }
        }
        for (candidate in expandPreloadedResourceLookupKeys(key)) {
            val text = wasmGetPreloadedText(candidate)
            if (text != null) return text.encodeToByteArray()
        }
        return null
    }

    actual fun getPreloadedResourceText(key: String): String? {
        getPreloadedTextFromMemory(key)?.let { return it }
        for (candidate in expandPreloadedResourceLookupKeys(key)) {
            val text = wasmGetPreloadedText(candidate)
            if (text != null) return text
        }
        val dataUrl = getPreloadedResourceDataUrl(key)
        if (!dataUrl.isNullOrBlank()) {
            return DataUrlCodec.decodeUtf8Text(dataUrl)
        }
        getPreloadedResourceBytes(key)?.let { return it.decodeToString() }
        return null
    }

    actual fun hasPreloadedResource(key: String): Boolean {
        if (hasPreloadedResourceInMemory(key)) return true
        for (candidate in expandPreloadedResourceLookupKeys(key)) {
            if (wasmHasPreloadedResource(candidate)) return true
        }
        return false
    }

    actual fun registerPreloadedResource(key: String, mimeType: String, bytes: ByteArray, text: String?) {
        val (resolvedMime, dataUrl, resolvedText) = registerPreloadedResourceInMemory(key, mimeType, bytes, text)
        val record = wasmCreatePreloadedRecord(
            key = key,
            mimeType = resolvedMime,
            dataUrl = dataUrl,
            text = resolvedText ?: "",
            hasText = resolvedText != null
        ) ?: return
        val (scopedKeys, unscopedKeys) = expandPreloadedResourceRegistrationKeys(key)
        for (candidate in scopedKeys) {
            wasmPutPreloadedRecordKey(candidate, record, overwrite = true)
        }
        for (candidate in unscopedKeys) {
            wasmPutPreloadedRecordKey(candidate, record, overwrite = false)
        }
    }

    actual fun registerPreloadedResourceUrl(
        key: String,
        url: String,
        mimeType: String,
        kind: String,
        loaded: Boolean,
        naturalWidth: Int,
        naturalHeight: Int
    ) {
        registerPreloadedResourceUrlInMemory(key, url, mimeType, kind, loaded, naturalWidth, naturalHeight)
        val resolvedMime = mimeType.trim().ifEmpty { DataUrlCodec.guessMimeType(key) }
        val record = wasmCreatePreloadedUrlRecord(
            key = key,
            url = url,
            mimeType = resolvedMime,
            kind = kind,
            loaded = loaded,
            naturalWidth = naturalWidth,
            naturalHeight = naturalHeight
        ) ?: return
        val (scopedKeys, unscopedKeys) = expandPreloadedResourceRegistrationKeys(key)
        for (candidate in scopedKeys) {
            wasmPutPreloadedRecordKey(candidate, record, overwrite = true)
        }
        for (candidate in unscopedKeys) {
            wasmPutPreloadedRecordKey(candidate, record, overwrite = false)
        }
    }

    actual fun clearPreloadedResources() {
        clearPreloadedResourcesInMemory()
        wasmClearPreloadedResources()
    }

    actual internal fun readNodeStagedResourceBytes(relativePath: String): ByteArray? {
        if (isBrowserEnvironment || relativePath.isBlank()) return null
        val candidates = expandNodeStagedResourceCandidatePaths(relativePath)
        if (candidates.isEmpty()) return null
        for (candidate in candidates) {
            val b64 = wasmReadNodeStagedResourceBase64(candidate) ?: continue
            val decoded = DataUrlCodec.decodeBytes("data:application/octet-stream;base64,$b64")
            if (decoded != null) {
                return decoded
            }
        }
        return null
    }

    actual fun surfacePeerToDataUrl(peer: Any?, mimeType: String): String? {
        if (!isBrowserEnvironment || peer == null) return null
        val rawPeer = (if (peer is WebDomElement) peer.browserPeer else peer) as? JsAny ?: return null
        return wasmSurfacePeerToDataUrl(rawPeer, mimeType)
    }

    actual fun decodePreloadedBrowserImage(
        uriOrKey: String?,
        encodedBytes: ByteArray?,
        targetWidth: Int?,
        targetHeight: Int?,
        preserveAspectRatio: Boolean
    ): ImageBuffer? {
        if (!isBrowserEnvironment) return null
        var record: JsAny? = null
        if (!uriOrKey.isNullOrBlank()) {
            for (candidate in expandPreloadedResourceLookupKeys(uriOrKey)) {
                val found = wasmFindPreloadedRecordByKey(candidate)
                if (found != null) {
                    record = found
                    break
                }
            }
        }
        if (record == null && encodedBytes != null && encodedBytes.isNotEmpty()) {
            record = wasmFindPreloadedRecordByBytes(encodedBytes.size) { idx ->
                encodedBytes[idx].toInt() and 0xFF
            }
        }
        if (record == null) return null

        val natW = wasmGetPreloadedRecordWidth(record)
        val natH = wasmGetPreloadedRecordHeight(record)
        if (natW <= 0 || natH <= 0) return null

        val (outW, outH) = resolvePreloadedImageCanvasDimensions(
            naturalWidth = natW,
            naturalHeight = natH,
            targetWidth = targetWidth,
            targetHeight = targetHeight,
            preserveAspectRatio = preserveAspectRatio
        )
        val canvasPeer = wasmRenderPreloadedRecordToCanvas(record, outW, outH) ?: return null

        return createLazyBrowserCanvasImageBuffer(
            width = outW,
            height = outH,
            canvasPeer = canvasPeer,
            toDataUrlFn = { mimeType ->
                wasmSurfacePeerToDataUrl(canvasPeer, mimeType)
            },
            readRgbaPixelsFn = {
                val loadedBytes = ByteArray(outW * outH * 4)
                wasmReadCanvasRgbaPixels(canvasPeer, outW, outH) { offset, packed ->
                    if (offset + 3 < loadedBytes.size) {
                        loadedBytes[offset] = ((packed ushr 24) and 0xFF).toByte()
                        loadedBytes[offset + 1] = ((packed ushr 16) and 0xFF).toByte()
                        loadedBytes[offset + 2] = ((packed ushr 8) and 0xFF).toByte()
                        loadedBytes[offset + 3] = (packed and 0xFF).toByte()
                    }
                }
                loadedBytes
            }
        )
    }

    actual fun requestElementFullscreen(element: WebDomElement?): Boolean {
        activeFullscreenElement = element
        if (!isBrowserEnvironment) return true
        return wasmRequestElementFullscreen(element?.browserPeer as? JsAny)
    }

    actual fun exitFullscreen(): Boolean {
        activeFullscreenElement = null
        if (!isBrowserEnvironment) return true
        return wasmExitFullscreen()
    }

    actual fun registerFullscreenChange(onFullscreenChanged: (Boolean) -> Unit) {
        headlessFullscreenListeners.add(onFullscreenChanged)
        if (!isBrowserEnvironment) return
        wasmRegisterFullscreenChange { isFs ->
            if (!isFs) {
                activeFullscreenElement = null
            }
            onFullscreenChanged(isFs)
        }
    }

    actual fun bindInvisibleHtmlImageLoader(
        imgElement: WebDomElement,
        src: String,
        onLoaded: (naturalWidth: Int, naturalHeight: Int) -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        if (!isBrowserEnvironment) return false
        val peer = imgElement.browserPeer as? JsAny ?: return false
        imgElement.setAttribute("src", src)
        return wasmBindInvisibleImageLoader(
            peer = peer,
            src = src,
            onLoaded = { natW, natH ->
                imgElement.setAttribute("data-complete", "true")
                imgElement.setAttribute("data-natural-width", natW.toString())
                imgElement.setAttribute("data-natural-height", natH.toString())
                onLoaded(natW, natH)
            },
            onError = { err ->
                imgElement.setAttribute("data-error", "true")
                onError(err)
            }
        )
    }

    actual fun unwrapBrowserElement(element: WebDomElement): Any? = element.browserPeer

    actual fun <T> withBrowserPeer(element: WebDomElement, block: (Any?) -> T): T =
        block(element.browserPeer)

    actual fun dispatchBrowserElementEvent(element: WebDomElement, eventType: String, payload: Any?) {
        element.dispatchFromBrowser(eventType, payload)
    }

    actual fun installModalFocusTrap(modalElement: WebDomElement) {
        registerHeadlessModalFocusTrap(modalElement)
        if (!isBrowserEnvironment) return
        val peer = modalElement.browserPeer as? JsAny ?: return
        wasmInstallModalFocusTrap(peer)
    }

    actual fun releaseModalFocusTrap(modalElement: WebDomElement) {
        unregisterHeadlessModalFocusTrap(modalElement)
        if (!isBrowserEnvironment) return
        val peer = modalElement.browserPeer as? JsAny ?: return
        wasmReleaseModalFocusTrap(peer)
    }

    actual fun attachOverscrollStretch(scrollElement: WebDomElement, contentViewport: WebDomElement) {
        attachHeadlessOverscrollStretch(scrollElement, contentViewport)
        if (!isBrowserEnvironment) return
        val scrollPeer = scrollElement.browserPeer as? JsAny ?: return
        val viewportPeer = contentViewport.browserPeer as? JsAny ?: return
        wasmAttachOverscrollStretch(scrollPeer, viewportPeer)
    }

    actual fun attachLazyViewportObserver(
        scrollElement: WebDomElement,
        viewportElement: WebDomElement,
        isHorizontal: () -> Boolean,
        onViewportChanged: (
            scrollOffsetPx: Double,
            viewportExtentPx: Int,
            measuredViewportSpanPx: Int,
            renderedChildCount: Int
        ) -> Unit
    ) {
        scrollElement.setAttribute("data-lazy-viewport-observer", "true")
        if (!isBrowserEnvironment) return
        val scrollPeer = scrollElement.browserPeer as? JsAny ?: return
        val viewportPeer = viewportElement.browserPeer as? JsAny ?: return
        wasmAttachLazyViewportObserver(
            scrollPeer = scrollPeer,
            viewportPeer = viewportPeer,
            isHorizFn = isHorizontal
        ) { scrollOffsetPx, viewportExtentPx, measuredSpanPx, childCount, scrollW, scrollH ->
            if (isHorizontal()) {
                scrollElement.updateScrollFromBrowser(
                    newScrollTop = scrollElement.scrollTop,
                    newScrollLeft = scrollOffsetPx,
                    clientW = viewportExtentPx,
                    clientH = scrollElement.clientHeight,
                    scrollW = scrollW,
                    scrollH = scrollH
                )
            } else {
                scrollElement.updateScrollFromBrowser(
                    newScrollTop = scrollOffsetPx,
                    newScrollLeft = scrollElement.scrollLeft,
                    clientW = scrollElement.clientWidth,
                    clientH = viewportExtentPx,
                    scrollW = scrollW,
                    scrollH = scrollH
                )
            }
            onViewportChanged(scrollOffsetPx, viewportExtentPx, measuredSpanPx, childCount)
        }
    }

    actual fun registerWindowKeyEvents(
        onKeyDown: (com.nexustools.genericui.event.KeyEvent) -> Unit,
        onKeyUp: (com.nexustools.genericui.event.KeyEvent) -> Unit,
        onShortcutKeyDown: ((com.nexustools.genericui.event.KeyEvent) -> Boolean)?
    ) {
        if (!isBrowserEnvironment) return
        wasmRegisterWindowKeyEvents(
            onShortcutKeyDown = { eventId, key, code, shift, ctrl, alt, meta, repeat, isEditable ->
                val ke = toKeyEvent(eventId, key, code, shift, ctrl, alt, meta, repeat, isEditable)
                val consumed = onShortcutKeyDown?.invoke(ke) ?: false
                val stopBit = if (consumed || ke.isPropagationStopped) 1 else 0
                val preventBit = if (consumed || shouldPreventDefaultBrowserKeyEvent(ke)) 2 else 0
                stopBit or preventBit
            },
            onKeyDown = { eventId, key, code, shift, ctrl, alt, meta, repeat, isEditable ->
                val ke = toKeyEvent(eventId, key, code, shift, ctrl, alt, meta, repeat, isEditable)
                onKeyDown(ke)
                val stopBit = if (ke.isPropagationStopped) 1 else 0
                val preventBit = if (shouldPreventDefaultBrowserKeyEvent(ke)) 2 else 0
                stopBit or preventBit
            },
            onKeyUp = { eventId, key, code, shift, ctrl, alt, meta, repeat, isEditable ->
                onKeyUp(toKeyEvent(eventId, key, code, shift, ctrl, alt, meta, repeat, isEditable))
            }
        )
    }

    actual fun setSplashScreenStatus(statusText: String, type: BootstrapType) {
        val trimmed = statusText.trim().ifEmpty { WebSplashConfig.STATUS_INITIALIZING }
        lastSplashScreenStatus = trimmed
        lastSplashScreenStatusType = type
        if (!isBrowserEnvironment) return
        wasmSetSplashStatus(trimmed, type.cssSuffix)
    }

    actual fun setSplashScreenProgress(progressPercent: Int, type: BootstrapType) {
        val clamped = progressPercent.coerceIn(0, 100)
        lastSplashScreenProgress = clamped
        lastSplashScreenProgressType = type
        if (!isBrowserEnvironment) return
        wasmSetSplashProgress(clamped, type.cssSuffix)
    }

    actual fun setSplashScreenError(message: String, stackTrace: String?, title: String) {
        val resolvedTitle = title.trim().ifEmpty { WebSplashConfig.STATUS_ERROR }
        lastSplashScreenStatus = WebSplashConfig.STATUS_ERROR
        lastSplashScreenStatusType = BootstrapType.DANGER
        lastSplashScreenProgress = 100
        lastSplashScreenProgressType = BootstrapType.DANGER
        lastSplashScreenErrorMessage = message
        lastSplashScreenErrorStack = stackTrace
        lastSplashScreenErrorTitle = resolvedTitle
        if (!isBrowserEnvironment) return
        wasmSetSplashError(message, stackTrace ?: "", resolvedTitle)
    }

    actual fun finishSplashScreen(fadeDurationMs: Int) {
        lastSplashScreenStatus = WebSplashConfig.STATUS_READY
        lastSplashScreenStatusType = BootstrapType.SUCCESS
        lastSplashScreenProgress = 100
        isSplashScreenFinished = true
        if (!isBrowserEnvironment) return
        wasmFinishSplash(fadeDurationMs.coerceAtLeast(0))
    }

    actual fun triggerBrowserFileDownload(fileName: String, mimeType: String, bytes: ByteArray): Boolean {
        if (!isBrowserEnvironment) return true
        val resolvedMime = mimeType.ifBlank { "application/octet-stream" }
        val resolvedName = fileName.ifBlank { "download.bin" }
        val dataUrl = DataUrlCodec.encodeBytes(bytes, resolvedMime)
        return wasmTriggerBrowserFileDownload(resolvedName, resolvedMime, dataUrl)
    }

    actual fun isDocumentHidden(): Boolean {
        if (!isBrowserEnvironment) return false
        return wasmIsDocumentHidden()
    }

    actual fun observeDocumentVisibility(listener: (hidden: Boolean) -> Unit): () -> Unit {
        if (!isBrowserEnvironment) return {}
        return wasmObserveDocumentVisibility { hidden -> listener(hidden) }
    }

    actual val hasNavigatorPermissionsApi: Boolean
        get() = isBrowserEnvironment && wasmHasNavigatorPermissionsApi()

    actual fun queryNavigatorPermission(permissionName: String, onStateChanged: (String?) -> Unit) {
        if (!hasNavigatorPermissionsApi) {
            onStateChanged(null)
            return
        }
        wasmQueryNavigatorPermission(permissionName) { rawState ->
            onStateChanged(rawState.ifBlank { null })
        }
    }

    actual fun requestMediaDevicePermission(video: Boolean, audio: Boolean, onResult: (String?) -> Unit) {
        if (!isBrowserEnvironment) {
            onResult(null)
            return
        }
        wasmRequestMediaDevicePermission(video, audio) { rawState ->
            onResult(rawState.ifBlank { null })
        }
    }

    actual fun requestGeolocationPermission(onResult: (String?) -> Unit) {
        if (!isBrowserEnvironment) {
            onResult(null)
            return
        }
        wasmRequestGeolocationPermission { rawState ->
            onResult(rawState.ifBlank { null })
        }
    }

    actual fun isBrowserNotificationSupported(): Boolean =
        isBrowserEnvironment && wasmIsBrowserNotificationSupported()

    actual fun getBrowserNotificationPermission(): String =
        if (!isBrowserNotificationSupported()) "unsupported" else wasmGetBrowserNotificationPermission()

    actual fun requestBrowserNotificationPermission(onResult: (String) -> Unit) {
        if (!isBrowserNotificationSupported()) {
            onResult("unsupported")
            return
        }
        wasmRequestBrowserNotificationPermission { perm -> onResult(perm) }
    }

    actual fun openBrowserNotification(
        title: String,
        body: String,
        iconUrl: String?,
        tag: String,
        requireInteraction: Boolean,
        onClicked: () -> Unit,
        onClosed: () -> Unit
    ): Int {
        if (!isBrowserNotificationSupported()) return -1
        return wasmOpenBrowserNotification(
            title = title,
            body = body,
            iconUrl = iconUrl ?: "",
            tag = tag,
            requireInteraction = requireInteraction,
            onClicked = onClicked,
            onClosed = onClosed
        )
    }

    actual fun closeBrowserNotification(handleId: Int): Boolean {
        if (handleId <= 0 || !isBrowserEnvironment) return false
        return wasmCloseBrowserNotification(handleId)
    }

    actual fun presentNativeDialog(dialogElement: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer = dialogElement.browserPeer as? JsAny ?: return
        wasmPresentNativeDialog(peer)
    }

    actual fun dismissNativeDialog(dialogElement: WebDomElement) {
        if (!isBrowserEnvironment) return
        val peer = dialogElement.browserPeer as? JsAny ?: return
        wasmDismissNativeDialog(peer)
    }

    actual fun isAppBadgeSupported(): Boolean {
        if (headlessAppBadgeHandler != null) return true
        return isBrowserEnvironment && wasmIsAppBadgeSupported()
    }

    actual fun setAppBadge(badge: String?): Boolean {
        headlessAppBadgeHandler?.let { return it(badge) }
        if (!isBrowserEnvironment) return false
        val hasBadge = !badge.isNullOrBlank()
        val badgeCount = badge?.trim()?.toIntOrNull()?.takeIf { it >= 0 } ?: -1
        return wasmSetAppBadge(hasBadge, badgeCount)
    }

    actual val hasNavigatorWakeLockApi: Boolean
        get() = isBrowserEnvironment && wasmHasNavigatorWakeLockApi()

    actual fun setScreenWakeLockEnabled(enabled: Boolean) {
        screenWakeLockDesiredState = enabled
        if (!isBrowserEnvironment) return
        wasmSetScreenWakeLock(enabled)
    }

    actual fun hasNavigatorClipboardApi(): Boolean =
        isBrowserEnvironment && wasmHasNavigatorClipboardApi()

    actual fun readBrowserClipboardTextAsync(onResult: (String?) -> Unit) {
        if (!isBrowserEnvironment) {
            onResult(cachedClipboardTextState)
            return
        }
        wasmReadClipboardText { ok, txt ->
            if (ok) {
                cachedClipboardTextState = txt
                onResult(txt)
            } else {
                onResult(null)
            }
        }
    }

    actual fun writeBrowserClipboardTextAsync(text: String, onComplete: () -> Unit) {
        cachedClipboardTextState = text
        if (!isBrowserEnvironment) {
            onComplete()
            return
        }
        wasmWriteClipboardText(text) {
            onComplete()
        }
    }

    actual fun currentEpochMillis(): Long = wasmDateNow().toLong()

    actual val hasIndexedDb: Boolean
        get() = isBrowserEnvironment && wasmHasIndexedDb()

    private fun bytesToJsUint8Array(bytes: ByteArray): JsAny =
        wasmBytesToUint8Array(bytes.size) { idx -> bytes[idx].toInt() and 0xFF }

    private fun jsBufferLikeToByteArray(raw: JsAny): ByteArray? {
        val len = wasmBufferLikeLength(raw)
        if (len < 0) return null
        val out = ByteArray(len)
        if (len > 0) {
            wasmCopyBufferLikeBytes(raw) { idx, byteVal ->
                out[idx] = (byteVal and 0xFF).toByte()
            }
        }
        return out
    }

    actual fun ensureUserDirBrowserIndexedDb(
        dbName: String,
        onHydratedEntry: (storeName: String, key: String, bytes: ByteArray) -> Unit
    ): Boolean {
        if (!hasIndexedDb) return false
        return wasmEnsureUserDirIdb(dbName) { storeName, key, rawVal ->
            val bytes = jsBufferLikeToByteArray(rawVal)
            if (bytes != null) {
                onHydratedEntry(storeName, key, bytes)
            }
        }
    }

    actual fun hasUserDirBrowserError(dbName: String): Boolean =
        if (hasIndexedDb) wasmHasUserDirIdbError(dbName) else false

    actual fun enqueueUserDirBrowserPut(dbName: String, storeName: String, key: String, bytes: ByteArray): Boolean {
        if (!hasIndexedDb) return false
        val u8 = bytesToJsUint8Array(bytes)
        return wasmEnqueueUserDirPut(dbName, storeName, key, u8)
    }

    actual fun enqueueUserDirBrowserDelete(dbName: String, storeName: String, key: String): Boolean =
        if (hasIndexedDb) wasmEnqueueUserDirDelete(dbName, storeName, key) else false

    actual fun enqueueUserDirBrowserClear(dbName: String, storeName: String): Boolean =
        if (hasIndexedDb) wasmEnqueueUserDirClear(dbName, storeName) else false

    private suspend fun openIdbDatabase(dbName: String, ensureStore: String = "", requestedVersion: Int = 1): JsAny =
        suspendCancellableCoroutine { cont ->
            wasmOpenIdbDatabase(
                dbName = dbName,
                storeToEnsure = ensureStore,
                minVer = requestedVersion.coerceAtLeast(1),
                onReady = { db ->
                    if (cont.isActive) cont.resume(db)
                },
                onFail = { msg ->
                    if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                }
            )
        }

    actual suspend fun browserIdbDatabaseEnsureTable(
        indexedDbName: String,
        storeName: String,
        version: Int
    ): Boolean {
        val db = openIdbDatabase(indexedDbName, ensureStore = storeName, requestedVersion = version)
        wasmCloseIdbDatabase(db)
        return true
    }

    actual suspend fun browserIdbDatabasePutRecord(
        indexedDbName: String,
        storeName: String,
        key: String,
        encodedRecord: ByteArray
    ): Boolean {
        val db = openIdbDatabase(indexedDbName, ensureStore = storeName)
        val u8 = bytesToJsUint8Array(encodedRecord)
        return try {
            suspendCancellableCoroutine { cont ->
                wasmIdbPutRecord(
                    db = db,
                    storeName = storeName,
                    key = key,
                    u8 = u8,
                    onDone = { if (cont.isActive) cont.resume(true) },
                    onFail = { msg ->
                        if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                    }
                )
            }
        } finally {
            wasmCloseIdbDatabase(db)
        }
    }

    actual suspend fun browserIdbDatabaseGetRecord(
        indexedDbName: String,
        storeName: String,
        key: String
    ): ByteArray? {
        val db = openIdbDatabase(indexedDbName)
        return try {
            if (!wasmIdbHasStore(db, storeName)) {
                return null
            }
            suspendCancellableCoroutine { cont ->
                wasmIdbGetRecord(
                    db = db,
                    storeName = storeName,
                    key = key,
                    onDone = { found, raw ->
                        if (cont.isActive) {
                            cont.resume(if (found) jsBufferLikeToByteArray(raw) else null)
                        }
                    },
                    onFail = { msg ->
                        if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                    }
                )
            }
        } finally {
            wasmCloseIdbDatabase(db)
        }
    }

    actual suspend fun browserIdbDatabaseGetAllRecords(
        indexedDbName: String,
        storeName: String
    ): List<ByteArray> {
        val db = openIdbDatabase(indexedDbName)
        return try {
            if (!wasmIdbHasStore(db, storeName)) {
                return emptyList()
            }
            suspendCancellableCoroutine { cont ->
                wasmIdbGetAllRecords(
                    db = db,
                    storeName = storeName,
                    onDone = { arr ->
                        val len = wasmJsArrayLength(arr)
                        val out = ArrayList<ByteArray>(len)
                        for (i in 0 until len) {
                            val item = wasmJsArrayItem(arr, i) ?: continue
                            jsBufferLikeToByteArray(item)?.let { out.add(it) }
                        }
                        if (cont.isActive) cont.resume(out)
                    },
                    onFail = { msg ->
                        if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                    }
                )
            }
        } finally {
            wasmCloseIdbDatabase(db)
        }
    }

    actual suspend fun browserIdbDatabaseDeleteRecord(
        indexedDbName: String,
        storeName: String,
        key: String
    ): Boolean {
        val db = openIdbDatabase(indexedDbName)
        return try {
            if (!wasmIdbHasStore(db, storeName)) {
                return false
            }
            suspendCancellableCoroutine { cont ->
                wasmIdbDeleteRecord(
                    db = db,
                    storeName = storeName,
                    key = key,
                    onDone = { removed ->
                        if (cont.isActive) cont.resume(removed)
                    },
                    onFail = { msg ->
                        if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                    }
                )
            }
        } finally {
            wasmCloseIdbDatabase(db)
        }
    }

    actual suspend fun browserIdbDatabaseKeys(
        indexedDbName: String,
        storeName: String,
        prefix: String
    ): List<String> {
        val db = openIdbDatabase(indexedDbName)
        return try {
            if (!wasmIdbHasStore(db, storeName)) {
                return emptyList()
            }
            suspendCancellableCoroutine { cont ->
                wasmIdbGetAllKeys(
                    db = db,
                    storeName = storeName,
                    onDone = { arr ->
                        val len = wasmJsArrayLength(arr)
                        val out = ArrayList<String>(len)
                        for (i in 0 until len) {
                            val k = wasmJsArrayStringItem(arr, i) ?: continue
                            if (prefix.isEmpty() || k.startsWith(prefix)) {
                                out.add(k)
                            }
                        }
                        if (cont.isActive) cont.resume(out)
                    },
                    onFail = { msg ->
                        if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                    }
                )
            }
        } finally {
            wasmCloseIdbDatabase(db)
        }
    }

    actual suspend fun browserIdbDatabaseClearTable(
        indexedDbName: String,
        storeName: String
    ): Int {
        val db = openIdbDatabase(indexedDbName)
        return try {
            if (!wasmIdbHasStore(db, storeName)) {
                return 0
            }
            suspendCancellableCoroutine { cont ->
                wasmIdbClearTable(
                    db = db,
                    storeName = storeName,
                    onDone = { count ->
                        if (cont.isActive) cont.resume(count)
                    },
                    onFail = { msg ->
                        if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                    }
                )
            }
        } finally {
            wasmCloseIdbDatabase(db)
        }
    }

    actual suspend fun browserIdbDatabaseDropTable(
        indexedDbName: String,
        storeName: String
    ): Boolean {
        val db = openIdbDatabase(indexedDbName)
        if (!wasmIdbHasStore(db, storeName)) {
            wasmCloseIdbDatabase(db)
            return false
        }
        val nextVer = wasmIdbVersion(db) + 1
        wasmCloseIdbDatabase(db)
        return suspendCancellableCoroutine { cont ->
            wasmIdbDropTable(
                dbName = indexedDbName,
                storeName = storeName,
                nextVer = nextVer,
                onDone = { dropped ->
                    if (cont.isActive) cont.resume(dropped)
                },
                onFail = { msg ->
                    if (cont.isActive) cont.resumeWithException(IllegalStateException(msg))
                }
            )
        }
    }

    actual suspend fun browserIdbDatabaseTables(indexedDbName: String): List<String> {
        val db = openIdbDatabase(indexedDbName)
        return try {
            val out = ArrayList<String>()
            wasmIdbListTableStores(db) { name ->
                out.add(name)
            }
            out
        } finally {
            wasmCloseIdbDatabase(db)
        }
    }
}

@JsFun("() => typeof document !== 'undefined' && document.hidden === true")
private external fun wasmIsDocumentHidden(): Boolean

@JsFun("(onChanged) => { " +
    "if (typeof document === 'undefined' || typeof document.addEventListener !== 'function') return () => {}; " +
    "const fn = () => { try { onChanged(document.hidden === true); } catch (_e) {} }; " +
    "document.addEventListener('visibilitychange', fn); " +
    "return () => { try { document.removeEventListener('visibilitychange', fn); } catch (_e) {} }; " +
    "}")
private external fun wasmObserveDocumentVisibility(onChanged: (Boolean) -> Unit): () -> Unit

@JsFun("() => { try { return typeof navigator !== 'undefined' && !!navigator.permissions && typeof navigator.permissions.query === 'function'; } catch (_e) { return false; } }")
private external fun wasmHasNavigatorPermissionsApi(): Boolean

@JsFun("(name, callback) => { " +
    "try { " +
    "  navigator.permissions.query({ name: name }).then((status) => { " +
    "    const state = (status && typeof status.state === 'string') ? status.state : ''; " +
    "    callback(state); " +
    "    if (status) { status.onchange = () => callback(typeof status.state === 'string' ? status.state : ''); } " +
    "  }).catch(() => { callback(''); }); " +
    "} catch (_e) { callback(''); } " +
    "}")
private external fun wasmQueryNavigatorPermission(name: String, callback: (String) -> Unit)

@JsFun("(wantVideo, wantAudio, callback) => { " +
    "try { " +
    "  const md = typeof navigator !== 'undefined' ? navigator.mediaDevices : null; " +
    "  if (!md || typeof md.getUserMedia !== 'function') { callback(''); return; } " +
    "  md.getUserMedia({ video: wantVideo, audio: wantAudio }).then((stream) => { " +
    "    if (stream && typeof stream.getTracks === 'function') { " +
    "      const tracks = stream.getTracks(); " +
    "      for (let i = 0; i < tracks.length; i++) { if (tracks[i] && typeof tracks[i].stop === 'function') tracks[i].stop(); } " +
    "    } " +
    "    callback('granted'); " +
    "  }).catch((err) => { " +
    "    const n = (err && err.name) ? String(err.name) : ''; " +
    "    if (n === 'NotAllowedError' || n === 'PermissionDeniedError' || n === 'SecurityError') callback('denied'); " +
    "    else callback(''); " +
    "  }); " +
    "} catch (_e) { callback(''); } " +
    "}")
private external fun wasmRequestMediaDevicePermission(wantVideo: Boolean, wantAudio: Boolean, callback: (String) -> Unit)

@JsFun("(callback) => { " +
    "try { " +
    "  const geo = typeof navigator !== 'undefined' ? navigator.geolocation : null; " +
    "  if (!geo || typeof geo.getCurrentPosition !== 'function') { callback(''); return; } " +
    "  geo.getCurrentPosition(() => callback('granted'), (err) => { " +
    "    if (err && err.code === 1) callback('denied'); else callback('prompt'); " +
    "  }); " +
    "} catch (_e) { callback(''); } " +
    "}")
private external fun wasmRequestGeolocationPermission(callback: (String) -> Unit)

@JsFun("() => { try { return typeof window !== 'undefined' && typeof window.Notification === 'function'; } catch (_e) { return false; } }")
private external fun wasmIsBrowserNotificationSupported(): Boolean

@JsFun("() => { try { return (typeof window !== 'undefined' && window.Notification && typeof window.Notification.permission === 'string') ? window.Notification.permission : 'default'; } catch (_e) { return 'unsupported'; } }")
private external fun wasmGetBrowserNotificationPermission(): String

@JsFun("(callback) => { " +
    "try { " +
    "  const res = window.Notification.requestPermission((legacyPerm) => { " +
    "    callback(typeof legacyPerm === 'string' ? legacyPerm : 'default'); " +
    "  }); " +
    "  if (res && typeof res.then === 'function') { " +
    "    res.then((perm) => callback(typeof perm === 'string' ? perm : 'default')).catch(() => callback('denied')); " +
    "  } " +
    "} catch (_e) { callback('denied'); } " +
    "}")
private external fun wasmRequestBrowserNotificationPermission(callback: (String) -> Unit)

@JsFun("(title, body, iconUrl, tag, requireInteraction, onClicked, onClosed) => { " +
    "try { " +
    "  const g = typeof globalThis !== 'undefined' ? globalThis : window; " +
    "  if (!g.__genericUiNotifications) g.__genericUiNotifications = new Map(); " +
    "  const nextId = ((g.__genericUiNextNotifId || 0) + 1) | 0; " +
    "  const handleId = nextId > 0 ? nextId : 1; " +
    "  g.__genericUiNextNotifId = handleId; " +
    "  const opts = { body: body, tag: tag, requireInteraction: requireInteraction }; " +
    "  if (iconUrl) opts.icon = iconUrl; " +
    "  const n = new window.Notification(title, opts); " +
    "  n.onclick = () => { try { if (typeof window.focus === 'function') window.focus(); } catch (_e) {} onClicked(); }; " +
    "  n.onclose = () => { g.__genericUiNotifications.delete(handleId); onClosed(); }; " +
    "  g.__genericUiNotifications.set(handleId, n); " +
    "  return handleId; " +
    "} catch (_e) { return -1; } " +
    "}")
private external fun wasmOpenBrowserNotification(
    title: String,
    body: String,
    iconUrl: String,
    tag: String,
    requireInteraction: Boolean,
    onClicked: () -> Unit,
    onClosed: () -> Unit
): Int

@JsFun("(handleId) => { " +
    "try { " +
    "  const g = typeof globalThis !== 'undefined' ? globalThis : window; " +
    "  const map = g.__genericUiNotifications; " +
    "  if (!map) return false; " +
    "  const n = map.get(handleId); " +
    "  map.delete(handleId); " +
    "  if (n && typeof n.close === 'function') { n.close(); return true; } " +
    "  return false; " +
    "} catch (_e) { return false; } " +
    "}")
private external fun wasmCloseBrowserNotification(handleId: Int): Boolean

@JsFun("(dlg) => { " +
    "try { " +
    "  if (!dlg.parentNode && document.body) document.body.appendChild(dlg); " +
    "  if (typeof dlg.showModal === 'function' && !dlg.open) { try { dlg.showModal(); } catch (_e) {} } " +
    "} catch (_e) {} " +
    "}")
private external fun wasmPresentNativeDialog(dlg: JsAny)

@JsFun("(dlg) => { " +
    "try { " +
    "  if (typeof dlg.close === 'function' && dlg.open) { try { dlg.close(); } catch (_e) {} } " +
    "  if (dlg.parentNode) dlg.parentNode.removeChild(dlg); " +
    "} catch (_e) {} " +
    "}")
private external fun wasmDismissNativeDialog(dlg: JsAny)

@JsFun("() => { try { return typeof navigator !== 'undefined' && (typeof navigator.setAppBadge === 'function' || typeof navigator.clearAppBadge === 'function'); } catch (_e) { return false; } }")
private external fun wasmIsAppBadgeSupported(): Boolean

@JsFun("(hasBadge, badgeCount) => { " +
    "try { " +
    "  if (typeof navigator === 'undefined') return false; " +
    "  if (!hasBadge) { " +
    "    if (typeof navigator.clearAppBadge === 'function') { " +
    "      const res = navigator.clearAppBadge(); " +
    "      if (res && typeof res.catch === 'function') res.catch(() => {}); " +
    "      return true; " +
    "    } " +
    "    if (typeof navigator.setAppBadge === 'function') { " +
    "      const res = navigator.setAppBadge(0); " +
    "      if (res && typeof res.catch === 'function') res.catch(() => {}); " +
    "      return true; " +
    "    } " +
    "    return false; " +
    "  } " +
    "  if (typeof navigator.setAppBadge !== 'function') return false; " +
    "  const res = badgeCount >= 0 ? navigator.setAppBadge(badgeCount) : navigator.setAppBadge(); " +
    "  if (res && typeof res.catch === 'function') res.catch(() => {}); " +
    "  return true; " +
    "} catch (_e) { return false; } " +
    "}")
private external fun wasmSetAppBadge(hasBadge: Boolean, badgeCount: Int): Boolean

@JsFun("() => { try { return typeof navigator !== 'undefined' && !!navigator.wakeLock && typeof navigator.wakeLock.request === 'function'; } catch (_e) { return false; } }")
private external fun wasmHasNavigatorWakeLockApi(): Boolean

@JsFun("(want) => { " +
    "if (typeof window === 'undefined' || typeof navigator === 'undefined') return; " +
    "try { " +
    "  const win = window; " +
    "  win.__genericUiWakeLockDesired = !!want; " +
    "  const acquireWakeSentinel = () => { " +
    "    if (!win.__genericUiWakeLockDesired) return; " +
    "    if (win.__genericUiWakeSentinel && !win.__genericUiWakeSentinel.released) return; " +
    "    if (typeof document !== 'undefined' && document.visibilityState && document.visibilityState !== 'visible') return; " +
    "    const wl = navigator.wakeLock; " +
    "    if (!wl || typeof wl.request !== 'function') return; " +
    "    try { " +
    "      const p = wl.request('screen'); " +
    "      if (p && typeof p.then === 'function') { " +
    "        p.then((sentinel) => { " +
    "          if (!win.__genericUiWakeLockDesired) { " +
    "            try { sentinel.release(); } catch (_e) {} " +
    "            return; " +
    "          } " +
    "          win.__genericUiWakeSentinel = sentinel; " +
    "          if (sentinel && typeof sentinel.addEventListener === 'function') { " +
    "            sentinel.addEventListener('release', () => { " +
    "              if (win.__genericUiWakeSentinel === sentinel) win.__genericUiWakeSentinel = null; " +
    "            }); " +
    "          } " +
    "        }).catch((_err) => {}); " +
    "      } " +
    "    } catch (_err) {} " +
    "  }; " +
    "  if (!win.__genericUiWakeLockVisInstalled && typeof document !== 'undefined' && typeof document.addEventListener === 'function') { " +
    "    win.__genericUiWakeLockVisInstalled = true; " +
    "    document.addEventListener('visibilitychange', () => { " +
    "      if (win.__genericUiWakeLockDesired && document.visibilityState === 'visible') { " +
    "        acquireWakeSentinel(); " +
    "      } " +
    "    }); " +
    "  } " +
    "  if (want) { " +
    "    acquireWakeSentinel(); " +
    "  } else { " +
    "    const active = win.__genericUiWakeSentinel; " +
    "    win.__genericUiWakeSentinel = null; " +
    "    if (active && typeof active.release === 'function') { " +
    "      try { active.release(); } catch (_e) {} " +
    "    } " +
    "  } " +
    "} catch (_e) {} }")
private external fun wasmSetScreenWakeLock(want: Boolean)

@JsFun("() => { try { return typeof navigator !== 'undefined' && !!navigator.clipboard; } catch (_e) { return false; } }")
private external fun wasmHasNavigatorClipboardApi(): Boolean

@JsFun("(callback) => { " +
    "try { " +
    "  const nav = typeof navigator !== 'undefined' ? navigator : null; " +
    "  if (!nav || !nav.clipboard || typeof nav.clipboard.readText !== 'function') { callback(false, ''); return; } " +
    "  nav.clipboard.readText().then((txt) => { " +
    "    callback(true, typeof txt === 'string' ? txt : ''); " +
    "  }).catch(() => { callback(false, ''); }); " +
    "} catch (_e) { callback(false, ''); } " +
    "}")
private external fun wasmReadClipboardText(callback: (Boolean, String) -> Unit)

@JsFun("(text, onDone) => { " +
    "try { " +
    "  const nav = typeof navigator !== 'undefined' ? navigator : null; " +
    "  if (nav && nav.clipboard && typeof nav.clipboard.writeText === 'function') { " +
    "    const p = nav.clipboard.writeText(text); " +
    "    if (p && typeof p.then === 'function') { " +
    "      p.then(() => { onDone(); }).catch(() => { onDone(); }); " +
    "      return; " +
    "    } " +
    "  } " +
    "  if (typeof document !== 'undefined' && typeof document.createElement === 'function' && document.body) { " +
    "    const ta = document.createElement('textarea'); " +
    "    ta.value = text; " +
    "    ta.setAttribute('readonly', ''); " +
    "    ta.style.position = 'fixed'; " +
    "    ta.style.opacity = '0'; " +
    "    document.body.appendChild(ta); " +
    "    ta.select(); " +
    "    try { document.execCommand('copy'); } catch (_e) {} " +
    "    if (ta.parentNode) ta.parentNode.removeChild(ta); " +
    "  } " +
    "  onDone(); " +
    "} catch (_e) { onDone(); } " +
    "}")
private external fun wasmWriteClipboardText(text: String, onDone: () -> Unit)

@JsFun("() => Date.now()")
private external fun wasmDateNow(): Double

@JsFun("() => typeof window !== 'undefined' && typeof window.indexedDB !== 'undefined' && window.indexedDB !== null && typeof window.indexedDB.open === 'function'")
private external fun wasmHasIndexedDb(): Boolean

@JsFun("(len, getByteAt) => { const u8 = new Uint8Array(len); for (let i = 0; i < len; i++) u8[i] = getByteAt(i) & 0xFF; return u8; }")
private external fun wasmBytesToUint8Array(len: Int, getByteAt: (Int) -> Int): JsAny

@JsFun("(raw) => { if (!raw) return -1; if (raw instanceof Uint8Array) return raw.length | 0; if (raw instanceof ArrayBuffer) return raw.byteLength | 0; if (raw.buffer instanceof ArrayBuffer && typeof raw.byteLength === 'number') return raw.byteLength | 0; return -1; }")
private external fun wasmBufferLikeLength(raw: JsAny): Int

@JsFun("(raw, onByte) => { let u8 = null; if (raw instanceof Uint8Array) u8 = raw; else if (raw instanceof ArrayBuffer) u8 = new Uint8Array(raw); else if (raw && raw.buffer instanceof ArrayBuffer && typeof raw.byteLength === 'number') u8 = new Uint8Array(raw.buffer, raw.byteOffset || 0, raw.byteLength); if (!u8) return; for (let i = 0; i < u8.length; i++) onByte(i, u8[i] & 0xFF); }")
private external fun wasmCopyBufferLikeBytes(raw: JsAny, onByte: (Int, Int) -> Unit)

@JsFun("(dbName, hydrateCb) => { " +
    "try { " +
    "  const g = typeof window !== 'undefined' ? window : globalThis; " +
    "  if (!g.__genericUiUserDirIdbState) g.__genericUiUserDirIdbState = {}; " +
    "  const reg = g.__genericUiUserDirIdbState; " +
    "  if (reg[dbName]) return !reg[dbName].failed; " +
    "  const entry = { db: null, failed: false, queue: [], opening: true }; " +
    "  reg[dbName] = entry; " +
    "  const flushQueue = () => { " +
    "    if (!entry.db || entry.failed) return; " +
    "    while (entry.queue.length > 0) { " +
    "      const op = entry.queue.shift(); " +
    "      try { op(entry.db); } catch (_err) { entry.failed = true; break; } " +
    "    } " +
    "  }; " +
    "  const req = window.indexedDB.open(dbName, 1); " +
    "  req.onupgradeneeded = () => { " +
    "    const db = req.result; " +
    "    if (!db.objectStoreNames.contains('config')) db.createObjectStore('config'); " +
    "    if (!db.objectStoreNames.contains('cache')) db.createObjectStore('cache'); " +
    "  }; " +
    "  req.onsuccess = () => { " +
    "    entry.db = req.result; entry.opening = false; " +
    "    try { " +
    "      const stores = ['config', 'cache']; " +
    "      const tx = entry.db.transaction(stores, 'readonly'); " +
    "      for (let s = 0; s < stores.length; s++) { " +
    "        const sn = stores[s]; " +
    "        if (!entry.db.objectStoreNames.contains(sn)) continue; " +
    "        const curReq = tx.objectStore(sn).openCursor(); " +
    "        curReq.onsuccess = () => { " +
    "          const cur = curReq.result; " +
    "          if (cur) { if (cur.value) hydrateCb(sn, String(cur.key), cur.value); cur.continue(); } " +
    "        }; " +
    "      } " +
    "    } catch (_hErr) {} " +
    "    flushQueue(); " +
    "  }; " +
    "  req.onerror = () => { entry.opening = false; entry.failed = true; }; " +
    "  req.onblocked = () => { entry.opening = false; entry.failed = true; }; " +
    "  return true; " +
    "} catch (_e) { return false; } " +
    "}")
private external fun wasmEnsureUserDirIdb(dbName: String, hydrateCb: (String, String, JsAny) -> Unit): Boolean

@JsFun("(dbName) => { const g = typeof window !== 'undefined' ? window : globalThis; const r = g && g.__genericUiUserDirIdbState; const e = r && r[dbName]; return !!(e && e.failed); }")
private external fun wasmHasUserDirIdbError(dbName: String): Boolean

@JsFun("(dbName, storeName, key, u8) => { " +
    "try { " +
    "  const g = typeof window !== 'undefined' ? window : globalThis; " +
    "  const reg = g && g.__genericUiUserDirIdbState; " +
    "  const entry = reg && reg[dbName]; " +
    "  if (!entry || entry.failed) return false; " +
    "  const op = (db) => { " +
    "    const tx = db.transaction(storeName, 'readwrite'); " +
    "    tx.onerror = () => { entry.failed = true; }; " +
    "    tx.onabort = () => { entry.failed = true; }; " +
    "    tx.objectStore(storeName).put(u8, key); " +
    "  }; " +
    "  if (entry.db) { op(entry.db); return !entry.failed; } " +
    "  entry.queue.push(op); return true; " +
    "} catch (_e) { return false; } " +
    "}")
private external fun wasmEnqueueUserDirPut(dbName: String, storeName: String, key: String, u8: JsAny): Boolean

@JsFun("(dbName, storeName, key) => { " +
    "try { " +
    "  const g = typeof window !== 'undefined' ? window : globalThis; " +
    "  const reg = g && g.__genericUiUserDirIdbState; " +
    "  const entry = reg && reg[dbName]; " +
    "  if (!entry || entry.failed) return false; " +
    "  const op = (db) => { " +
    "    const tx = db.transaction(storeName, 'readwrite'); " +
    "    tx.onerror = () => { entry.failed = true; }; " +
    "    tx.objectStore(storeName).delete(key); " +
    "  }; " +
    "  if (entry.db) { op(entry.db); return !entry.failed; } " +
    "  entry.queue.push(op); return true; " +
    "} catch (_e) { return false; } " +
    "}")
private external fun wasmEnqueueUserDirDelete(dbName: String, storeName: String, key: String): Boolean

@JsFun("(dbName, storeName) => { " +
    "try { " +
    "  const g = typeof window !== 'undefined' ? window : globalThis; " +
    "  const reg = g && g.__genericUiUserDirIdbState; " +
    "  const entry = reg && reg[dbName]; " +
    "  if (!entry || entry.failed) return false; " +
    "  const op = (db) => { " +
    "    const tx = db.transaction(storeName, 'readwrite'); " +
    "    tx.onerror = () => { entry.failed = true; }; " +
    "    tx.objectStore(storeName).clear(); " +
    "  }; " +
    "  if (entry.db) { op(entry.db); return !entry.failed; } " +
    "  entry.queue.push(op); return true; " +
    "} catch (_e) { return false; } " +
    "}")
private external fun wasmEnqueueUserDirClear(dbName: String, storeName: String): Boolean

@JsFun("(dbName, storeToEnsure, minVer, onReady, onFail) => { " +
    "try { " +
    "  const req = window.indexedDB.open(dbName); " +
    "  req.onupgradeneeded = () => { " +
    "    const db = req.result; " +
    "    if (storeToEnsure && !db.objectStoreNames.contains(storeToEnsure)) db.createObjectStore(storeToEnsure); " +
    "  }; " +
    "  req.onsuccess = () => { " +
    "    const db = req.result; " +
    "    const needsStore = !!storeToEnsure && !db.objectStoreNames.contains(storeToEnsure); " +
    "    const needsUpgrade = (db.version | 0) < minVer; " +
    "    if (!needsStore && !needsUpgrade) { onReady(db); return; } " +
    "    const nextVer = Math.max((db.version | 0) + 1, minVer); " +
    "    db.close(); " +
    "    const upReq = window.indexedDB.open(dbName, nextVer); " +
    "    upReq.onupgradeneeded = () => { " +
    "      const upDb = upReq.result; " +
    "      if (storeToEnsure && !upDb.objectStoreNames.contains(storeToEnsure)) upDb.createObjectStore(storeToEnsure); " +
    "    }; " +
    "    upReq.onsuccess = () => { onReady(upReq.result); }; " +
    "    upReq.onerror = () => { onFail('IndexedDB upgrade failed for ' + dbName); }; " +
    "    upReq.onblocked = () => { onFail('IndexedDB upgrade blocked for ' + dbName); }; " +
    "  }; " +
    "  req.onerror = () => { onFail('IndexedDB open failed for ' + dbName); }; " +
    "  req.onblocked = () => { onFail('IndexedDB open blocked for ' + dbName); }; " +
    "} catch (err) { onFail('IndexedDB error: ' + String(err)); } " +
    "}")
private external fun wasmOpenIdbDatabase(
    dbName: String,
    storeToEnsure: String,
    minVer: Int,
    onReady: (JsAny) -> Unit,
    onFail: (String) -> Unit
)

@JsFun("(db) => { try { if (db && typeof db.close === 'function') db.close(); } catch (_e) {} }")
private external fun wasmCloseIdbDatabase(db: JsAny)

@JsFun("(db, storeName) => !!(db && db.objectStoreNames && db.objectStoreNames.contains(storeName))")
private external fun wasmIdbHasStore(db: JsAny, storeName: String): Boolean

@JsFun("(db) => (db && typeof db.version === 'number') ? (db.version | 0) : 1")
private external fun wasmIdbVersion(db: JsAny): Int

@JsFun("(db, storeName, key, u8, onDone, onFail) => { " +
    "try { " +
    "  const tx = db.transaction(storeName, 'readwrite'); " +
    "  tx.oncomplete = () => onDone(); " +
    "  tx.onerror = () => onFail('IndexedDB put failed'); " +
    "  tx.onabort = () => onFail('IndexedDB put aborted'); " +
    "  tx.objectStore(storeName).put(u8, key); " +
    "} catch (err) { onFail('IndexedDB put error: ' + String(err)); } " +
    "}")
private external fun wasmIdbPutRecord(db: JsAny, storeName: String, key: String, u8: JsAny, onDone: () -> Unit, onFail: (String) -> Unit)

@JsFun("(db, storeName, key, onDone, onFail) => { " +
    "try { " +
    "  const tx = db.transaction(storeName, 'readonly'); " +
    "  const req = tx.objectStore(storeName).get(key); " +
    "  req.onsuccess = () => { if (req.result === undefined || req.result === null) onDone(false, db); else onDone(true, req.result); }; " +
    "  req.onerror = () => onFail('IndexedDB get failed'); " +
    "} catch (err) { onFail('IndexedDB get error: ' + String(err)); } " +
    "}")
private external fun wasmIdbGetRecord(db: JsAny, storeName: String, key: String, onDone: (Boolean, JsAny) -> Unit, onFail: (String) -> Unit)

@JsFun("(db, storeName, onDone, onFail) => { " +
    "try { " +
    "  const tx = db.transaction(storeName, 'readonly'); " +
    "  const req = tx.objectStore(storeName).getAll(); " +
    "  req.onsuccess = () => onDone(req.result || []); " +
    "  req.onerror = () => onFail('IndexedDB getAll failed'); " +
    "} catch (err) { onFail('IndexedDB getAll error: ' + String(err)); } " +
    "}")
private external fun wasmIdbGetAllRecords(db: JsAny, storeName: String, onDone: (JsAny) -> Unit, onFail: (String) -> Unit)

@JsFun("(db, storeName, key, onDone, onFail) => { " +
    "try { " +
    "  const tx = db.transaction(storeName, 'readwrite'); " +
    "  const store = tx.objectStore(storeName); " +
    "  let existed = false; " +
    "  const keyReq = store.getKey(key); " +
    "  keyReq.onsuccess = () => { existed = keyReq.result !== undefined; if (existed) store.delete(key); }; " +
    "  tx.oncomplete = () => onDone(existed); " +
    "  tx.onerror = () => onFail('IndexedDB delete failed'); " +
    "  tx.onabort = () => onFail('IndexedDB delete aborted'); " +
    "} catch (err) { onFail('IndexedDB delete error: ' + String(err)); } " +
    "}")
private external fun wasmIdbDeleteRecord(db: JsAny, storeName: String, key: String, onDone: (Boolean) -> Unit, onFail: (String) -> Unit)

@JsFun("(db, storeName, onDone, onFail) => { " +
    "try { " +
    "  const tx = db.transaction(storeName, 'readonly'); " +
    "  const req = tx.objectStore(storeName).getAllKeys(); " +
    "  req.onsuccess = () => onDone(req.result || []); " +
    "  req.onerror = () => onFail('IndexedDB getAllKeys failed'); " +
    "} catch (err) { onFail('IndexedDB getAllKeys error: ' + String(err)); } " +
    "}")
private external fun wasmIdbGetAllKeys(db: JsAny, storeName: String, onDone: (JsAny) -> Unit, onFail: (String) -> Unit)

@JsFun("(db, storeName, onDone, onFail) => { " +
    "try { " +
    "  const tx = db.transaction(storeName, 'readwrite'); " +
    "  const store = tx.objectStore(storeName); " +
    "  let count = 0; " +
    "  const cntReq = store.count(); " +
    "  cntReq.onsuccess = () => { count = cntReq.result | 0; store.clear(); }; " +
    "  tx.oncomplete = () => onDone(count); " +
    "  tx.onerror = () => onFail('IndexedDB clear failed'); " +
    "  tx.onabort = () => onFail('IndexedDB clear aborted'); " +
    "} catch (err) { onFail('IndexedDB clear error: ' + String(err)); } " +
    "}")
private external fun wasmIdbClearTable(db: JsAny, storeName: String, onDone: (Int) -> Unit, onFail: (String) -> Unit)

@JsFun("(dbName, storeName, nextVer, onDone, onFail) => { " +
    "try { " +
    "  let dropped = false; " +
    "  const req = window.indexedDB.open(dbName, nextVer); " +
    "  req.onupgradeneeded = () => { " +
    "    const upDb = req.result; " +
    "    if (upDb.objectStoreNames.contains(storeName)) { upDb.deleteObjectStore(storeName); dropped = true; } " +
    "  }; " +
    "  req.onsuccess = () => { req.result.close(); onDone(dropped); }; " +
    "  req.onerror = () => onFail('IndexedDB dropTable failed'); " +
    "  req.onblocked = () => onFail('IndexedDB dropTable blocked'); " +
    "} catch (err) { onFail('IndexedDB dropTable error: ' + String(err)); } " +
    "}")
private external fun wasmIdbDropTable(dbName: String, storeName: String, nextVer: Int, onDone: (Boolean) -> Unit, onFail: (String) -> Unit)

@JsFun("(db, onItem) => { " +
    "if (!db || !db.objectStoreNames) return; " +
    "const names = db.objectStoreNames; " +
    "for (let i = 0; i < names.length; i++) { " +
    "  const n = names.item(i); " +
    "  if (typeof n === 'string' && n.indexOf('tbl:') === 0) onItem(n.substring(4)); " +
    "} " +
    "}")
private external fun wasmIdbListTableStores(db: JsAny, onItem: (String) -> Unit)

@JsFun("(arr) => (arr && typeof arr.length === 'number') ? (arr.length | 0) : 0")
private external fun wasmJsArrayLength(arr: JsAny): Int

@JsFun("(arr, idx) => (arr && idx >= 0 && idx < arr.length && arr[idx] !== undefined && arr[idx] !== null) ? arr[idx] : null")
private external fun wasmJsArrayItem(arr: JsAny, idx: Int): JsAny?

@JsFun("(arr, idx) => (arr && idx >= 0 && idx < arr.length && arr[idx] !== undefined && arr[idx] !== null) ? String(arr[idx]) : null")
private external fun wasmJsArrayStringItem(arr: JsAny, idx: Int): String?
