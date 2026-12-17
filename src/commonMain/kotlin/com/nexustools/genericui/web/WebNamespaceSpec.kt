package com.nexustools.genericui.web

/**
 * XML Namespace Specification (`xmlns:genericui="https://nexustools.com/ns/genericui"`) and
 * custom `<genericui:<componentname>>` DOM tag registry for the `:web` backend.
 *
 * Defines:
 * - [NAMESPACE_PREFIX] (`"genericui"`) and [NAMESPACE_URI] (`"https://nexustools.com/ns/genericui"`)
 * - [DEFAULT_NAMESPACE_XML_FILENAME] (`"genericui-namespace.xml"`) and [DEFAULT_NAMESPACE_XML]
 * - [DEFAULT_NAMESPACE_CSS] ensuring browsers lay out `genericui\:*` custom elements with their proper
 *   `display: block`, `display: flex`, `display: inline-flex`, `display: inline-block`, or `display: grid` defaults
 * - [CUSTOM_COMPONENT_TAGS] containing all supported `genericui:<componentname>` tags
 * - [inferTagForClassPrefix] mapping component class prefixes to `genericui:<componentname>` tags while
 *   preserving standard HTML tags (`div`, `header`, `footer`, `main`, `section`, `article`, `aside`, `form`, etc.)
 */
object WebNamespaceSpec {

    const val NAMESPACE_PREFIX: String = "genericui"
    const val NAMESPACE_URI: String = "https://nexustools.com/ns/genericui"
    const val NAMESPACE_SPEC_URI: String = "https://nexustools.com/ns/genericui/spec"
    const val APP_TAG: String = "genericui:app"
    const val DEFAULT_NAMESPACE_XML_FILENAME: String = "genericui-namespace.xml"
    const val DEFAULT_GENERICUI_CSS_FILENAME: String = "gui/genericui.css"
    const val DEFAULT_BOOTSTRAP_CSS_URL: String = "gui/bootstrap.min.css"
    const val DEFAULT_BOOTSTRAP_JS_URL: String = "gui/bootstrap.bundle.min.js"
    const val DEFAULT_BOOTSTRAP_ICONS_CSS_URL: String = "gui/bootstrap-icons.min.css"

    /**
     * Complete set of custom `genericui:<componentname>` element tag names generated on `:web`
     * and emulated by `CssStyleSheet` on non-Web backends.
     */
    val CUSTOM_COMPONENT_TAGS: Set<String> = linkedSetOf(
        "genericui:app",
        "genericui:component",
        "genericui:composite",
        "genericui:fragment",
        "genericui:fragment-container",
        // Shell & Window Chrome
        "genericui:window",
        "genericui:menubar",
        "genericui:menu",
        "genericui:menuitem",
        "genericui:checkmenuitem",
        "genericui:radiomenuitem",
        "genericui:menuseparator",
        "genericui:contextmenu",
        "genericui:splitpane",
        "genericui:titlebar",
        "genericui:statusbar",
        "genericui:mdicontainer",
        "genericui:mdidesktop",
        "genericui:mdiwindow",
        // Dockable Studio Workspace
        "genericui:dockworkspace",
        "genericui:dockarea",
        "genericui:dockgroup",
        "genericui:dockpanel",
        "genericui:panelwindow",
        "genericui:toolpalette",
        "genericui:toolpaletteitem",
        "genericui:categorizedtreeview",
        "genericui:colorswatchbox",
        // Layout Containers
        "genericui:container",
        "genericui:styled-container",
        "genericui:box",
        "genericui:row",
        "genericui:col",
        "genericui:flexbox",
        "genericui:hstack",
        "genericui:vstack",
        "genericui:spacer",
        "genericui:scrollview",
        "genericui:stepscrollview",
        "genericui:aspectratiocontainer",
        "genericui:layered-container",
        // Lazy Virtualized Collections
        "genericui:lazylist",
        "genericui:lazycolumn",
        "genericui:lazyrow",
        "genericui:lazygrid",
        "genericui:lazygridtree",
        "genericui:treeview",
        // Surface & Grouping Containers
        "genericui:card",
        "genericui:collapsiblepanel",
        "genericui:accordion",
        "genericui:accordionitem",
        "genericui:jumbotron",
        "genericui:well",
        "genericui:listgroup",
        "genericui:listgroupitem",
        "genericui:styled-component",
        // Tabs
        "genericui:tabcontainer",
        "genericui:tab",
        "genericui:closeabletab",
        "genericui:pinnedtab",
        "genericui:badgetab",
        "genericui:editabletab",
        // Navigation
        "genericui:navbar",
        "genericui:nav",
        "genericui:sidenav",
        "genericui:bottomnavigationbar",
        "genericui:breadcrumb",
        "genericui:breadcrumbitem",
        "genericui:pagination",
        "genericui:stepper",
        // Action Controls
        "genericui:dropdown",
        "genericui:buttongroup",
        "genericui:toolbar",
        // Form Groups & Composite Inputs
        "genericui:formgroup",
        "genericui:inputgroup",
        "genericui:radiogroup",
        "genericui:compoundunitinput",
        "genericui:filedropzone",
        "genericui:styled-slider",
        "genericui:seekbar",
        "genericui:expanding-volume-slider",
        "genericui:volume-icon-stack",
        // Rich Typography & Content
        "genericui:markdownview",
        "genericui:avatar",
        "genericui:masterdetailstepselect",
        "genericui:horizontalcarouselselector",
        // Feedback & Progress Indicators
        "genericui:alert",
        "genericui:banner",
        "genericui:toast",
        "genericui:toastcontainer",
        "genericui:progressbar",
        "genericui:spinner",
        "genericui:skeletonplaceholder",
        // Overlays & Modals
        "genericui:modal",
        "genericui:drawer",
        "genericui:bottomsheet",
        "genericui:popover",
        "genericui:tooltip",
        "genericui:backdrop",
        "genericui:overlay-host",
        "genericui:overlay-host-root",
        "genericui:overlay-persistent-root",
        "genericui:desktop-video-overlay",
        // Dialog Windows
        "genericui:dialogwindow"
    )

    val ALL_CUSTOM_TAGS: Set<String>
        get() = CUSTOM_COMPONENT_TAGS

    /**
     * Standard built-in HTML container and semantic element tags preserved when passed explicitly.
     */
    val STANDARD_HTML_CONTAINER_TAGS: Set<String> = linkedSetOf(
        "div",
        "span",
        "header",
        "footer",
        "main",
        "section",
        "article",
        "aside",
        "nav",
        "form",
        "fieldset",
        "figure",
        "figcaption",
        "details",
        "summary",
        "ul",
        "ol",
        "li",
        "table",
        "thead",
        "tbody",
        "tfoot",
        "tr",
        "th",
        "td",
        "p",
        "a",
        "h1",
        "h2",
        "h3",
        "h4",
        "h5",
        "h6",
        "pre",
        "code",
        "blockquote",
        "hr",
        "br"
    )

    /**
     * Default CSS rules injected into `<style id="genericui-namespace-styles">` so browsers
     * apply the proper block, flex, inline-flex, inline-block, or grid display behavior to
     * custom `genericui:<componentname>` elements before component classes/styles override them.
     */
    const val DEFAULT_NAMESPACE_CSS: String = """genericui\:app, genericui\:component, genericui\:composite, genericui\:fragment, genericui\:fragment-container, genericui\:container, genericui\:styled-container, genericui\:styled-component, genericui\:styled-slider, genericui\:box, genericui\:col, genericui\:scrollview, genericui\:stepscrollview, genericui\:aspectratiocontainer, genericui\:layered-container, genericui\:lazylist, genericui\:lazycolumn, genericui\:lazygrid, genericui\:lazygridtree, genericui\:treeview, genericui\:collapsiblepanel, genericui\:accordion, genericui\:accordionitem, genericui\:jumbotron, genericui\:well, genericui\:listgroupitem, genericui\:tabcontainer, genericui\:formgroup, genericui\:radiogroup, genericui\:markdownview, genericui\:alert, genericui\:toast, genericui\:skeletonplaceholder, genericui\:modal, genericui\:popover, genericui\:backdrop, genericui\:dialogwindow, genericui\:dockpanel, genericui\:panelwindow, genericui\:categorizedtreeview, genericui\:menuitem, genericui\:checkmenuitem, genericui\:radiomenuitem, genericui\:menuseparator, genericui\:contextmenu, genericui\:mdidesktop, genericui\:overlay-host, genericui\:overlay-host-root, genericui\:overlay-persistent-root, genericui\:desktop-video-overlay { display: block; box-sizing: border-box; }
genericui\:window, genericui\:menubar, genericui\:splitpane, genericui\:titlebar, genericui\:statusbar, genericui\:mdicontainer, genericui\:mdiwindow, genericui\:dockworkspace, genericui\:dockarea, genericui\:dockgroup, genericui\:row, genericui\:flexbox, genericui\:hstack, genericui\:vstack, genericui\:lazyrow, genericui\:card, genericui\:listgroup, genericui\:navbar, genericui\:nav, genericui\:sidenav, genericui\:bottomnavigationbar, genericui\:breadcrumb, genericui\:pagination, genericui\:stepper, genericui\:toolbar, genericui\:inputgroup, genericui\:compoundunitinput, genericui\:filedropzone, genericui\:masterdetailstepselect, genericui\:horizontalcarouselselector, genericui\:banner, genericui\:toastcontainer, genericui\:progressbar, genericui\:drawer, genericui\:bottomsheet, genericui\:seekbar { display: flex; box-sizing: border-box; }
genericui\:toolpaletteitem, genericui\:colorswatchbox, genericui\:breadcrumbitem, genericui\:buttongroup, genericui\:avatar, genericui\:expanding-volume-slider, genericui\:volume-icon-stack { display: inline-flex; box-sizing: border-box; }
genericui\:menu, genericui\:spacer, genericui\:tab, genericui\:closeabletab, genericui\:pinnedtab, genericui\:badgetab, genericui\:editabletab, genericui\:dropdown, genericui\:spinner, genericui\:tooltip { display: inline-block; box-sizing: border-box; }
genericui\:toolpalette { display: grid; box-sizing: border-box; }"""

    /**
     * Full `genericui.css` stylesheet matching `src/commonMain/resources/templates/genericui.css`.
     */
    const val DEFAULT_GENERICUI_CSS: String = """/* GenericUI Default Namespace & Layout Stylesheet (genericui.css) */
html,
body {
    margin: 0;
    padding: 0;
    width: 100%;
    height: 100%;
    overflow: hidden;
}

genericui\:app {
    display: block;
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    overflow: hidden;
    box-sizing: border-box;
}

.genericui-window,
genericui\:window {
    display: flex;
    flex-direction: column;
    position: relative;
    width: 100%;
    height: 100%;
    overflow: hidden;
    box-sizing: border-box;
}

.genericui-window-content-slot {
    position: relative;
    flex: 1 1 0%;
    width: 100%;
    min-height: 0;
    overflow: hidden;
    box-sizing: border-box;
}

.genericui-window-menubar-slot,
.genericui-window-navbar-slot,
.genericui-window-bottomnav-slot {
    flex: 0 0 auto;
    width: 100%;
    box-sizing: border-box;
}

genericui\:fragment,
genericui\:fragment-container {
    display: block;
    position: relative;
    width: 100%;
    height: 100%;
    box-sizing: border-box;
}

/* Scrolling in a GenericUI web app requires an explicit ScrollView for cross-target uniformity */
genericui\:container,
genericui\:box,
genericui\:hstack,
genericui\:vstack,
genericui\:flexbox,
genericui\:grid,
genericui\:splitpane,
genericui\:dockarea,
genericui\:dockworkspace,
genericui\:dockgroup,
genericui\:card,
genericui\:panelwindow,
genericui\:mdiwindow,
genericui\:mdicontainer,
genericui\:mdidesktop,
genericui\:tabcontainer,
genericui\:collapsiblepanel,
genericui\:accordion,
genericui\:accordionitem,
genericui\:styled-container,
genericui\:styled-component,
genericui\:styled-slider,
genericui\:col,
genericui\:row,
genericui\:formgroup,
genericui\:radiogroup,
genericui\:aspectratiocontainer,
genericui\:banner,
genericui\:jumbotron,
genericui\:well,
genericui\:listgroup,
genericui\:listgroupitem,
genericui\:nav,
genericui\:navbar,
genericui\:sidenav,
genericui\:bottomnavigationbar,
genericui\:breadcrumb,
genericui\:pagination,
genericui\:stepper,
genericui\:toolbar,
genericui\:buttongroup,
genericui\:inputgroup,
genericui\:drawer,
genericui\:bottomsheet,
genericui\:alert,
genericui\:toast,
genericui\:toastcontainer,
genericui\:dialogwindow > .modal-dialog > .modal-content,
genericui\:modal > .modal-dialog > .modal-content {
    overflow: hidden;
    box-sizing: border-box;
}

/* Popup & Menu Chrome must remain overflow: visible so submenus & arrows are not clipped */
genericui\:popover,
.popover,
genericui\:contextmenu,
genericui\:contextmenu.dropdown-menu,
genericui\:menu,
genericui\:dropdown,
.dropdown-menu,
genericui\:tooltip {
    overflow: visible;
}

/* Overlay & Slider Overhang Chrome must remain overflow: visible so seek bubbles, knobs, and popovers never clip */
.player-overlay-bottom,
.seek-bar,
genericui\:seekbar,
.expanding-volume-slider,
genericui\:expanding-volume-slider,
.seek-hover-bubble {
    overflow: visible;
}

genericui\:scrollview,
genericui\:stepscrollview,
genericui\:fragment.scroll-fragment,
genericui\:app.scroll-fragment {
    display: block;
    overflow: auto;
    box-sizing: border-box;
}

/* Top-level MenuBar & Bootstrap Dropdown Menus inside genericui:app */
genericui\:app > genericui\:menubar,
genericui\:menubar {
    display: flex;
    flex-direction: row;
    align-items: center;
    flex-wrap: nowrap;
    position: relative;
    top: 0;
    left: 0;
    width: 100%;
    height: 2.25rem;
    min-height: 2.25rem;
    padding: 0 0.35rem;
    margin: 0;
    z-index: 1050;
    overflow: visible;
    background-color: var(--bs-tertiary-bg, var(--bs-body-bg));
    border-bottom: 1px solid var(--bs-border-color, var(--bs-border-color-translucent));
    user-select: none;
    box-sizing: border-box;
}

genericui\:menubar ~ .genericui-window,
genericui\:menubar ~ genericui\:window {
    height: calc(100% - 2.25rem) !important;
}

genericui\:menu {
    display: inline-block;
    position: relative;
    box-sizing: border-box;
}

genericui\:menu > .genericui-menu-toggle {
    display: inline-flex;
    align-items: center;
    padding: 0.25rem 0.65rem;
    font-size: 0.875rem;
    line-height: 1.25;
    border-radius: 0.25rem;
    color: var(--bs-body-color, inherit);
    background: transparent;
    border: none;
    text-decoration: none;
}

genericui\:menu:not(.disabled):not([aria-disabled="true"]) > .genericui-menu-toggle:not(.disabled):not([aria-disabled="true"]):hover,
genericui\:menu.show > .genericui-menu-toggle,
genericui\:menu > .genericui-menu-toggle.show {
    background-color: var(--bs-secondary-bg);
}

genericui\:menu > .dropdown-menu {
    position: absolute;
    top: 100%;
    left: 0;
    z-index: 1060;
    min-width: 11rem;
    padding: 0.35rem 0;
    margin: 0;
}

genericui\:menu.dropend > .dropdown-menu,
genericui\:menu.genericui-submenu > .dropdown-menu {
    top: 0;
    left: 100%;
}

genericui\:menuitem,
genericui\:checkmenuitem,
genericui\:radiomenuitem {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 1.25rem;
    padding: 0.35rem 0.85rem;
    font-size: 0.875rem;
    cursor: pointer;
    user-select: none;
    white-space: nowrap;
    box-sizing: border-box;
}

genericui\:checkmenuitem::before,
genericui\:radiomenuitem::before {
    content: "";
    display: inline-block;
    width: 1rem;
    margin-right: 0.35rem;
    text-align: center;
    font-weight: 700;
}

genericui\:checkmenuitem[aria-checked="true"]::before {
    content: "\2713";
}

genericui\:radiomenuitem[aria-checked="true"]::before {
    content: "\25CF";
}

genericui\:menuitem[data-shortcut]::after,
genericui\:checkmenuitem[data-shortcut]::after,
genericui\:radiomenuitem[data-shortcut]::after {
    content: attr(data-shortcut);
    margin-left: auto;
    padding-left: 1.5rem;
    font-size: 0.78em;
    opacity: 0.65;
}

hr.dropdown-divider,
genericui\:menuseparator {
    display: block;
    height: 0;
    margin: 0.35rem 0;
    overflow: hidden;
    border-top: 1px solid var(--bs-border-color, var(--bs-border-color-translucent));
    opacity: 1;
}

genericui\:contextmenu.dropdown-menu {
    min-width: 11rem;
    padding: 0.35rem 0;
    margin: 0;
    z-index: 2050;
}

[data-has-context-menu="true"] {
    -webkit-touch-callout: none;
}

/* Block GenericUI Custom Elements */
genericui\:component,
genericui\:composite,
genericui\:container,
genericui\:styled-container,
genericui\:styled-component,
genericui\:styled-slider,
genericui\:box,
genericui\:col,
genericui\:aspectratiocontainer,
genericui\:layered-container,
genericui\:lazylist,
genericui\:lazycolumn,
genericui\:lazygrid,
genericui\:lazygridtree,
genericui\:treeview,
genericui\:collapsiblepanel,
genericui\:accordion,
genericui\:accordionitem,
genericui\:jumbotron,
genericui\:well,
genericui\:listgroupitem,
genericui\:tabcontainer,
genericui\:formgroup,
genericui\:radiogroup,
genericui\:markdownview,
genericui\:alert,
genericui\:toast,
genericui\:skeletonplaceholder,
genericui\:modal,
genericui\:popover,
genericui\:backdrop,
genericui\:dialogwindow,
genericui\:dockpanel,
genericui\:panelwindow,
genericui\:categorizedtreeview,
genericui\:menuseparator,
genericui\:contextmenu,
genericui\:mdidesktop,
genericui\:overlay-host,
genericui\:overlay-host-root,
genericui\:overlay-persistent-root,
genericui\:desktop-video-overlay {
    display: block;
    box-sizing: border-box;
}

/* Flex GenericUI Custom Elements */
genericui\:splitpane,
genericui\:titlebar,
genericui\:statusbar,
genericui\:mdicontainer,
genericui\:mdiwindow,
genericui\:dockworkspace,
genericui\:dockarea,
genericui\:dockgroup,
genericui\:row,
genericui\:flexbox,
genericui\:hstack,
genericui\:vstack,
genericui\:lazyrow,
genericui\:card,
genericui\:listgroup,
genericui\:navbar,
genericui\:nav,
genericui\:sidenav,
genericui\:bottomnavigationbar,
genericui\:breadcrumb,
genericui\:pagination,
genericui\:stepper,
genericui\:toolbar,
genericui\:inputgroup,
genericui\:compoundunitinput,
genericui\:filedropzone,
genericui\:masterdetailstepselect,
genericui\:horizontalcarouselselector,
genericui\:banner,
genericui\:toastcontainer,
genericui\:progressbar,
genericui\:drawer,
genericui\:bottomsheet,
genericui\:seekbar {
    display: flex;
    box-sizing: border-box;
}

/* Inline-Flex GenericUI Custom Elements */
genericui\:toolpaletteitem,
genericui\:colorswatchbox,
genericui\:breadcrumbitem,
genericui\:buttongroup,
genericui\:avatar,
genericui\:expanding-volume-slider,
genericui\:volume-icon-stack {
    display: inline-flex;
    box-sizing: border-box;
}

/* Media Overlay & Control Custom Element Defaults */
genericui\:expanding-volume-slider {
    align-items: center;
    position: relative;
    overflow: visible;
}

genericui\:volume-icon-stack {
    align-items: center;
    justify-content: center;
    position: relative;
}

genericui\:seekbar {
    align-items: center;
    position: relative;
    overflow: visible;
}

genericui\:overlay-host,
genericui\:overlay-host-root,
genericui\:overlay-persistent-root,
genericui\:desktop-video-overlay {
    position: relative;
}

/* Inline-Block GenericUI Custom Elements */
genericui\:tab,
genericui\:closeabletab,
genericui\:pinnedtab,
genericui\:badgetab,
genericui\:editabletab,
genericui\:dropdown,
genericui\:spinner,
genericui\:tooltip {
    display: inline-block;
    box-sizing: border-box;
}

/* Grid GenericUI Custom Elements */
genericui\:toolpalette {
    display: grid;
    box-sizing: border-box;
}

/* Lazy Virtualized Scroll Containers & Viewports */
genericui\:lazylist,
genericui\:lazycolumn,
genericui\:lazygrid,
genericui\:lazygridtree,
genericui\:treeview {
    display: block;
    flex: 1 1 0%;
    min-width: 0;
    min-height: 0;
    width: 100%;
    max-width: 100%;
    max-height: 100%;
    overflow-y: auto;
    overflow-x: hidden;
    box-sizing: border-box;
}

.lazy-list-viewport,
.lazy-grid-viewport,
.tree-view-viewport {
    width: 100%;
    max-width: 100%;
    overflow-x: hidden;
    box-sizing: border-box;
}

/* LayeredContainer */
.gui-layered-container,
genericui\:layered-container,
genericui\:web-pip-root,
.pip-web-floating-root {
    display: block;
    position: relative;
    overflow: hidden;
    box-sizing: border-box;
}

.pip-content-slot,
genericui\:pip-content {
    display: block;
    width: 100%;
    height: 100%;
    box-sizing: border-box;
}

.pip-content-slot > * {
    display: block;
    width: 100%;
    height: 100%;
    box-sizing: border-box;
}

.ratio > .gui-layered-container,
.ratio > genericui\:layered-container {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
}

.gui-layer-item.gui-layer-fill {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    box-sizing: border-box;
}

.gui-layer-item.gui-layer-float {
    position: absolute;
    box-sizing: border-box;
}

.gui-layer-item.gui-layer-float > * {
    pointer-events: auto;
}

.gui-layer-pass-through {
    pointer-events: none;
}

.gui-layer-pass-through a,
.gui-layer-pass-through button,
.gui-layer-pass-through input,
.gui-layer-pass-through select,
.gui-layer-pass-through textarea,
.gui-layer-pass-through [role="button"] {
    pointer-events: auto;
}

/* Splash Screen (#genericui-splash) */
#genericui-splash,
.genericui-splash {
    z-index: 2000;
    transition: opacity 0.35s ease, visibility 0.35s ease;
}

#genericui-splash.genericui-splash-hidden,
.genericui-splash.genericui-splash-hidden {
    opacity: 0;
    visibility: hidden;
    pointer-events: none;
}

.genericui-splash-content {
    max-width: 420px;
}

.genericui-splash-icon {
    object-fit: contain;
}

#genericui-splash-status,
.genericui-splash-status {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 0.5rem;
}

.genericui-splash-status-icon {
    flex: 0 0 auto;
}

.genericui-splash-status-icon.bi {
    font-size: 1rem;
    line-height: 1;
}

#genericui-splash-progress,
.genericui-splash-progress {
    height: 8px;
}

#genericui-splash-progress-bar {
    width: 0%;
}

#genericui-splash-error-stack,
.genericui-splash-error-stack {
    max-height: 240px;
    white-space: pre-wrap;
    word-break: break-word;
}

/* Splash Error Alert & Stacktrace <pre> Text Selection */
#genericui-splash-error,
#genericui-splash-error *,
.genericui-splash-error,
.genericui-splash-error * {
    -webkit-user-select: text !important;
    -moz-user-select: text !important;
    user-select: text !important;
    cursor: text;
}

/* Bootstrap Modal & Dialog Semi-Transparent Black Backdrop with Blur Filter */
.modal-backdrop,
genericui\:backdrop {
    background-color: rgba(0, 0, 0, 0.55);
    -webkit-backdrop-filter: blur(6px);
    backdrop-filter: blur(6px);
}

.modal,
genericui\:modal,
genericui\:dialogwindow.modal,
genericui\:modal.modal,
.genericui-window.modal {
    background-color: transparent;
}

.modal-content {
    background-color: var(--bs-modal-bg, var(--bs-body-bg));
    color: var(--bs-modal-color, var(--bs-body-color));
    border-color: var(--bs-modal-border-color, var(--bs-border-color));
}

/* Fit-to-content DialogWindow default sizing */
genericui\:dialogwindow > .modal-dialog {
    width: fit-content;
    max-width: calc(100vw - 2rem);
}

genericui\:dialogwindow > .modal-dialog > .modal-content {
    width: fit-content;
    min-width: 100%;
    max-width: calc(100vw - 2rem);
    height: auto;
    max-height: calc(100dvh - 2rem);
    overflow: hidden;
}

/* ProgressBar Busy Mode Bouncing Bootstrap Animation */
genericui\:progressbar.progress.genericui-progress-busy,
.progress.genericui-progress-busy {
    position: relative;
    overflow: hidden;
}

genericui\:progressbar.progress.genericui-progress-busy > .progress-bar.genericui-progress-bar-busy,
.progress.genericui-progress-busy > .progress-bar.genericui-progress-bar-busy {
    width: 30% !important;
    border-radius: inherit;
    transform-origin: 0% 50%;
    will-change: transform;
    animation: genericui-progress-busy-bounce 1.35s cubic-bezier(0.45, 0.05, 0.55, 0.95) infinite alternate !important;
}

@keyframes genericui-progress-busy-bounce {
    0% {
        transform: translateX(0%) scaleX(0.86);
    }
    8% {
        transform: translateX(0%) scaleX(1);
    }
    50% {
        transform: translateX(113.3333%) scaleX(1.06);
    }
    92% {
        transform: translateX(233.3333%) scaleX(1);
    }
    100% {
        transform: translateX(247.3333%) scaleX(0.86);
    }
}

.styled-textfield,
.styled-textarea {
    box-sizing: border-box;
    font-family: inherit;
    font-size: 1rem;
    line-height: 1.5;
    padding: 0.375rem 0.75rem;
    border-style: solid;
    border-width: 1px;
    border-color: var(--bs-border-color, #dee2e6);
    border-radius: var(--bs-border-radius, 0.375rem);
    background-color: var(--bs-body-bg, #ffffff);
    color: var(--bs-body-color, inherit);
    background-clip: padding-box;
}

.styled-textarea {
    resize: vertical;
}

.styled-textfield[data-has-placeholder-color="true"]::placeholder,
.styled-textarea[data-has-placeholder-color="true"]::placeholder {
    color: var(--gui-placeholder-color);
    opacity: 1;
}

/* StyledButton Base Reset, Sizing & Semantic Variants */
.styled-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 0.375rem;
    background: transparent;
    background-color: var(--bs-btn-bg, transparent);
    border: 1px solid var(--bs-btn-border-color, transparent);
    border-radius: var(--bs-border-radius, 0.375rem);
    padding: 0.375rem 0.75rem;
    font-family: inherit;
    font-size: 1rem;
    font-weight: 400;
    line-height: 1.5;
    cursor: pointer;
    color: var(--bs-btn-color, inherit);
    text-decoration: none;
    user-select: none;
    -webkit-user-select: none;
    box-sizing: border-box;
    transition: color 0.15s ease-in-out, background-color 0.15s ease-in-out, border-color 0.15s ease-in-out, box-shadow 0.15s ease-in-out;
}

:where(.styled-btn-primary, .styled-btn-secondary, .styled-btn-success, .styled-btn-danger, .styled-btn-warning, .styled-btn-info, .styled-btn-light, .styled-btn-dark, .styled-btn-link, .styled-btn-outline-primary, .styled-btn-outline-secondary, .styled-btn-outline-success, .styled-btn-outline-danger, .styled-btn-outline-warning, .styled-btn-outline-info, .styled-btn-outline-light, .styled-btn-outline-dark):hover:where(:not(:disabled):not(.disabled):not([aria-disabled="true"])) {
    color: var(--bs-btn-hover-color, var(--bs-btn-color, inherit));
    background-color: var(--bs-btn-hover-bg, var(--bs-btn-bg, transparent));
    border-color: var(--bs-btn-hover-border-color, var(--bs-btn-border-color, transparent));
}

:where(.styled-btn-primary, .styled-btn-secondary, .styled-btn-success, .styled-btn-danger, .styled-btn-warning, .styled-btn-info, .styled-btn-light, .styled-btn-dark, .styled-btn-link, .styled-btn-outline-primary, .styled-btn-outline-secondary, .styled-btn-outline-success, .styled-btn-outline-danger, .styled-btn-outline-warning, .styled-btn-outline-info, .styled-btn-outline-light, .styled-btn-outline-dark):active:where(:not(:disabled):not(.disabled):not([aria-disabled="true"])),
:where(.styled-btn-primary, .styled-btn-secondary, .styled-btn-success, .styled-btn-danger, .styled-btn-warning, .styled-btn-info, .styled-btn-light, .styled-btn-dark, .styled-btn-link, .styled-btn-outline-primary, .styled-btn-outline-secondary, .styled-btn-outline-success, .styled-btn-outline-danger, .styled-btn-outline-warning, .styled-btn-outline-info, .styled-btn-outline-light, .styled-btn-outline-dark).active {
    color: var(--bs-btn-active-color, var(--bs-btn-hover-color, var(--bs-btn-color, inherit)));
    background-color: var(--bs-btn-active-bg, var(--bs-btn-hover-bg, var(--bs-btn-bg, transparent)));
    border-color: var(--bs-btn-active-border-color, var(--bs-btn-hover-border-color, var(--bs-btn-border-color, transparent)));
}

:where(.styled-btn):focus-visible {
    outline: 0;
    box-shadow: 0 0 0 0.2rem var(--bs-focus-ring-color, rgba(13, 110, 253, 0.25));
}

.styled-btn:disabled,
.styled-btn.disabled,
.styled-btn[aria-disabled="true"] {
    pointer-events: none;
    cursor: not-allowed;
    opacity: 0.65;
}

:where(.styled-btn-primary, .styled-btn-secondary, .styled-btn-success, .styled-btn-danger, .styled-btn-warning, .styled-btn-info, .styled-btn-light, .styled-btn-dark, .styled-btn-link, .styled-btn-outline-primary, .styled-btn-outline-secondary, .styled-btn-outline-success, .styled-btn-outline-danger, .styled-btn-outline-warning, .styled-btn-outline-info, .styled-btn-outline-light, .styled-btn-outline-dark):where(:disabled, .disabled, [aria-disabled="true"]) {
    color: var(--bs-btn-disabled-color, var(--bs-btn-color, inherit));
    background-color: var(--bs-btn-disabled-bg, var(--bs-btn-bg, transparent));
    border-color: var(--bs-btn-disabled-border-color, var(--bs-btn-border-color, transparent));
}

.styled-btn-sm {
    padding: 0.25rem 0.5rem;
    font-size: 0.875rem;
    border-radius: var(--bs-border-radius-sm, 0.25rem);
}

.styled-btn-lg {
    padding: 0.5rem 1rem;
    font-size: 1.25rem;
    border-radius: var(--bs-border-radius-lg, 0.5rem);
}

.styled-btn-primary {
    --bs-btn-color: #fff;
    --bs-btn-bg: var(--bs-primary, #0d6efd);
    --bs-btn-border-color: var(--bs-primary, #0d6efd);
    --bs-btn-hover-color: #fff;
    --bs-btn-hover-bg: var(--bs-primary, #0d6efd);
    --bs-btn-hover-border-color: var(--bs-primary, #0d6efd);
    --bs-btn-active-color: #fff;
    --bs-btn-active-bg: var(--bs-primary, #0d6efd);
    --bs-btn-active-border-color: var(--bs-primary, #0d6efd);
    --bs-btn-disabled-color: #fff;
    --bs-btn-disabled-bg: var(--bs-primary, #0d6efd);
    --bs-btn-disabled-border-color: var(--bs-primary, #0d6efd);
}

.styled-btn-secondary {
    --bs-btn-color: #fff;
    --bs-btn-bg: var(--bs-secondary, #6c757d);
    --bs-btn-border-color: var(--bs-secondary, #6c757d);
    --bs-btn-hover-color: #fff;
    --bs-btn-hover-bg: var(--bs-secondary, #6c757d);
    --bs-btn-hover-border-color: var(--bs-secondary, #6c757d);
    --bs-btn-active-color: #fff;
    --bs-btn-active-bg: var(--bs-secondary, #6c757d);
    --bs-btn-active-border-color: var(--bs-secondary, #6c757d);
    --bs-btn-disabled-color: #fff;
    --bs-btn-disabled-bg: var(--bs-secondary, #6c757d);
    --bs-btn-disabled-border-color: var(--bs-secondary, #6c757d);
}

.styled-btn-success {
    --bs-btn-color: #fff;
    --bs-btn-bg: var(--bs-success, #198754);
    --bs-btn-border-color: var(--bs-success, #198754);
    --bs-btn-hover-color: #fff;
    --bs-btn-hover-bg: var(--bs-success, #198754);
    --bs-btn-hover-border-color: var(--bs-success, #198754);
    --bs-btn-active-color: #fff;
    --bs-btn-active-bg: var(--bs-success, #198754);
    --bs-btn-active-border-color: var(--bs-success, #198754);
    --bs-btn-disabled-color: #fff;
    --bs-btn-disabled-bg: var(--bs-success, #198754);
    --bs-btn-disabled-border-color: var(--bs-success, #198754);
}

.styled-btn-danger {
    --bs-btn-color: #fff;
    --bs-btn-bg: var(--bs-danger, #dc3545);
    --bs-btn-border-color: var(--bs-danger, #dc3545);
    --bs-btn-hover-color: #fff;
    --bs-btn-hover-bg: var(--bs-danger, #dc3545);
    --bs-btn-hover-border-color: var(--bs-danger, #dc3545);
    --bs-btn-active-color: #fff;
    --bs-btn-active-bg: var(--bs-danger, #dc3545);
    --bs-btn-active-border-color: var(--bs-danger, #dc3545);
    --bs-btn-disabled-color: #fff;
    --bs-btn-disabled-bg: var(--bs-danger, #dc3545);
    --bs-btn-disabled-border-color: var(--bs-danger, #dc3545);
}

.styled-btn-warning {
    --bs-btn-color: #000;
    --bs-btn-bg: var(--bs-warning, #ffc107);
    --bs-btn-border-color: var(--bs-warning, #ffc107);
    --bs-btn-hover-color: #000;
    --bs-btn-hover-bg: var(--bs-warning, #ffc107);
    --bs-btn-hover-border-color: var(--bs-warning, #ffc107);
    --bs-btn-active-color: #000;
    --bs-btn-active-bg: var(--bs-warning, #ffc107);
    --bs-btn-active-border-color: var(--bs-warning, #ffc107);
    --bs-btn-disabled-color: #000;
    --bs-btn-disabled-bg: var(--bs-warning, #ffc107);
    --bs-btn-disabled-border-color: var(--bs-warning, #ffc107);
}

.styled-btn-info {
    --bs-btn-color: #000;
    --bs-btn-bg: var(--bs-info, #0dcaf0);
    --bs-btn-border-color: var(--bs-info, #0dcaf0);
    --bs-btn-hover-color: #000;
    --bs-btn-hover-bg: var(--bs-info, #0dcaf0);
    --bs-btn-hover-border-color: var(--bs-info, #0dcaf0);
    --bs-btn-active-color: #000;
    --bs-btn-active-bg: var(--bs-info, #0dcaf0);
    --bs-btn-active-border-color: var(--bs-info, #0dcaf0);
    --bs-btn-disabled-color: #000;
    --bs-btn-disabled-bg: var(--bs-info, #0dcaf0);
    --bs-btn-disabled-border-color: var(--bs-info, #0dcaf0);
}

.styled-btn-light {
    --bs-btn-color: #000;
    --bs-btn-bg: var(--bs-light, #f8f9fa);
    --bs-btn-border-color: var(--bs-light, #f8f9fa);
    --bs-btn-hover-color: #000;
    --bs-btn-hover-bg: var(--bs-light, #f8f9fa);
    --bs-btn-hover-border-color: var(--bs-light, #f8f9fa);
    --bs-btn-active-color: #000;
    --bs-btn-active-bg: var(--bs-light, #f8f9fa);
    --bs-btn-active-border-color: var(--bs-light, #f8f9fa);
    --bs-btn-disabled-color: #000;
    --bs-btn-disabled-bg: var(--bs-light, #f8f9fa);
    --bs-btn-disabled-border-color: var(--bs-light, #f8f9fa);
}

.styled-btn-dark {
    --bs-btn-color: #fff;
    --bs-btn-bg: var(--bs-dark, #212529);
    --bs-btn-border-color: var(--bs-dark, #212529);
    --bs-btn-hover-color: #fff;
    --bs-btn-hover-bg: var(--bs-dark, #212529);
    --bs-btn-hover-border-color: var(--bs-dark, #212529);
    --bs-btn-active-color: #fff;
    --bs-btn-active-bg: var(--bs-dark, #212529);
    --bs-btn-active-border-color: var(--bs-dark, #212529);
    --bs-btn-disabled-color: #fff;
    --bs-btn-disabled-bg: var(--bs-dark, #212529);
    --bs-btn-disabled-border-color: var(--bs-dark, #212529);
}

.styled-btn-link {
    --bs-btn-color: var(--bs-link-color, var(--bs-primary, #0d6efd));
    --bs-btn-bg: transparent;
    --bs-btn-border-color: transparent;
    --bs-btn-hover-color: var(--bs-link-hover-color, var(--bs-primary, #0d6efd));
    --bs-btn-hover-bg: transparent;
    --bs-btn-hover-border-color: transparent;
    --bs-btn-active-color: var(--bs-link-hover-color, var(--bs-primary, #0d6efd));
    --bs-btn-active-bg: transparent;
    --bs-btn-active-border-color: transparent;
    --bs-btn-disabled-color: var(--bs-secondary-color, #6c757d);
    --bs-btn-disabled-bg: transparent;
    --bs-btn-disabled-border-color: transparent;
    text-decoration: underline;
}

.styled-btn-outline-primary {
    --bs-btn-color: var(--bs-primary, #0d6efd);
    --bs-btn-bg: transparent;
    --bs-btn-border-color: var(--bs-primary, #0d6efd);
    --bs-btn-hover-color: #fff;
    --bs-btn-hover-bg: var(--bs-primary, #0d6efd);
    --bs-btn-hover-border-color: var(--bs-primary, #0d6efd);
    --bs-btn-active-color: #fff;
    --bs-btn-active-bg: var(--bs-primary, #0d6efd);
    --bs-btn-active-border-color: var(--bs-primary, #0d6efd);
    --bs-btn-disabled-color: var(--bs-primary, #0d6efd);
    --bs-btn-disabled-bg: transparent;
    --bs-btn-disabled-border-color: var(--bs-primary, #0d6efd);
}

.styled-btn-outline-secondary {
    --bs-btn-color: var(--bs-body-color, var(--bs-secondary, #6c757d));
    --bs-btn-bg: transparent;
    --bs-btn-border-color: var(--bs-border-color, var(--bs-secondary, #6c757d));
    --bs-btn-hover-color: #fff;
    --bs-btn-hover-bg: var(--bs-secondary, #6c757d);
    --bs-btn-hover-border-color: var(--bs-secondary, #6c757d);
    --bs-btn-active-color: #fff;
    --bs-btn-active-bg: var(--bs-secondary, #6c757d);
    --bs-btn-active-border-color: var(--bs-secondary, #6c757d);
    --bs-btn-disabled-color: var(--bs-secondary-color, #6c757d);
    --bs-btn-disabled-bg: transparent;
    --bs-btn-disabled-border-color: var(--bs-border-color, var(--bs-secondary, #6c757d));
}

.styled-btn-outline-success {
    --bs-btn-color: var(--bs-success, #198754);
    --bs-btn-bg: transparent;
    --bs-btn-border-color: var(--bs-success, #198754);
    --bs-btn-hover-color: #fff;
    --bs-btn-hover-bg: var(--bs-success, #198754);
    --bs-btn-hover-border-color: var(--bs-success, #198754);
    --bs-btn-active-color: #fff;
    --bs-btn-active-bg: var(--bs-success, #198754);
    --bs-btn-active-border-color: var(--bs-success, #198754);
    --bs-btn-disabled-color: var(--bs-success, #198754);
    --bs-btn-disabled-bg: transparent;
    --bs-btn-disabled-border-color: var(--bs-success, #198754);
}

.styled-btn-outline-danger {
    --bs-btn-color: var(--bs-danger, #dc3545);
    --bs-btn-bg: transparent;
    --bs-btn-border-color: var(--bs-danger, #dc3545);
    --bs-btn-hover-color: #fff;
    --bs-btn-hover-bg: var(--bs-danger, #dc3545);
    --bs-btn-hover-border-color: var(--bs-danger, #dc3545);
    --bs-btn-active-color: #fff;
    --bs-btn-active-bg: var(--bs-danger, #dc3545);
    --bs-btn-active-border-color: var(--bs-danger, #dc3545);
    --bs-btn-disabled-color: var(--bs-danger, #dc3545);
    --bs-btn-disabled-bg: transparent;
    --bs-btn-disabled-border-color: var(--bs-danger, #dc3545);
}

.styled-btn-outline-warning {
    --bs-btn-color: var(--bs-warning, #ffc107);
    --bs-btn-bg: transparent;
    --bs-btn-border-color: var(--bs-warning, #ffc107);
    --bs-btn-hover-color: #000;
    --bs-btn-hover-bg: var(--bs-warning, #ffc107);
    --bs-btn-hover-border-color: var(--bs-warning, #ffc107);
    --bs-btn-active-color: #000;
    --bs-btn-active-bg: var(--bs-warning, #ffc107);
    --bs-btn-active-border-color: var(--bs-warning, #ffc107);
    --bs-btn-disabled-color: var(--bs-warning, #ffc107);
    --bs-btn-disabled-bg: transparent;
    --bs-btn-disabled-border-color: var(--bs-warning, #ffc107);
}

.styled-btn-outline-info {
    --bs-btn-color: var(--bs-info, #0dcaf0);
    --bs-btn-bg: transparent;
    --bs-btn-border-color: var(--bs-info, #0dcaf0);
    --bs-btn-hover-color: #000;
    --bs-btn-hover-bg: var(--bs-info, #0dcaf0);
    --bs-btn-hover-border-color: var(--bs-info, #0dcaf0);
    --bs-btn-active-color: #000;
    --bs-btn-active-bg: var(--bs-info, #0dcaf0);
    --bs-btn-active-border-color: var(--bs-info, #0dcaf0);
    --bs-btn-disabled-color: var(--bs-info, #0dcaf0);
    --bs-btn-disabled-bg: transparent;
    --bs-btn-disabled-border-color: var(--bs-info, #0dcaf0);
}

.styled-btn-outline-light {
    --bs-btn-color: var(--bs-light, #f8f9fa);
    --bs-btn-bg: transparent;
    --bs-btn-border-color: var(--bs-light, #f8f9fa);
    --bs-btn-hover-color: #000;
    --bs-btn-hover-bg: var(--bs-light, #f8f9fa);
    --bs-btn-hover-border-color: var(--bs-light, #f8f9fa);
    --bs-btn-active-color: #000;
    --bs-btn-active-bg: var(--bs-light, #f8f9fa);
    --bs-btn-active-border-color: var(--bs-light, #f8f9fa);
    --bs-btn-disabled-color: var(--bs-light, #f8f9fa);
    --bs-btn-disabled-bg: transparent;
    --bs-btn-disabled-border-color: var(--bs-light, #f8f9fa);
}

.styled-btn-outline-dark {
    --bs-btn-color: var(--bs-body-color, var(--bs-dark, #212529));
    --bs-btn-bg: transparent;
    --bs-btn-border-color: var(--bs-dark, #212529);
    --bs-btn-hover-color: #fff;
    --bs-btn-hover-bg: var(--bs-dark, #212529);
    --bs-btn-hover-border-color: var(--bs-dark, #212529);
    --bs-btn-active-color: #fff;
    --bs-btn-active-bg: var(--bs-dark, #212529);
    --bs-btn-active-border-color: var(--bs-dark, #212529);
    --bs-btn-disabled-color: var(--bs-secondary-color, #6c757d);
    --bs-btn-disabled-bg: transparent;
    --bs-btn-disabled-border-color: var(--bs-dark, #212529);
}

/* StyledSlider Structural Layout */
genericui\:styled-slider,
.styled-slider {
    position: relative;
    display: flex;
    align-items: center;
    min-width: 64px;
    height: 24px;
    box-sizing: border-box;
    cursor: pointer;
    user-select: none;
    -webkit-user-select: none;
}

.styled-slider .styled-slider-track {
    position: absolute;
    top: 50%;
    left: 0;
    right: 0;
    height: 4px;
    border: none;
    padding: 0;
    border-radius: 999px;
    transform: translate(0, -50%);
    z-index: 1;
    cursor: pointer;
    background-color: var(--bs-secondary-bg, rgba(128, 128, 128, 0.35));
    transition: height 0.15s ease, background-color 0.15s ease;
}

.styled-slider .styled-slider-progress {
    position: absolute;
    top: 50%;
    left: 0;
    height: 4px;
    border-radius: 999px;
    transform: translate(0, -50%);
    pointer-events: none;
    z-index: 3;
    background-color: var(--bs-secondary, #6c757d);
    transition: height 0.15s ease, background-color 0.15s ease;
}

.styled-slider .styled-slider-knob {
    position: absolute;
    top: 50%;
    width: 14px;
    height: 14px;
    padding: 0;
    margin: 0;
    appearance: none;
    -webkit-appearance: none;
    border-radius: 999px;
    border: 2px solid var(--bs-border-color, var(--bs-secondary-color));
    background-color: var(--bs-body-bg);
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.3);
    transform: translate(-50%, -50%);
    z-index: 4;
    cursor: pointer;
    outline: none;
    transition: transform 0.15s ease, box-shadow 0.15s ease, background-color 0.15s ease;
}

.styled-slider:hover .styled-slider-knob {
    transform: translate(-50%, -50%) scale(1.15);
}

.styled-slider:active .styled-slider-knob {
    transform: translate(-50%, -50%) scale(1.22);
}

/* Tab Link & Icon Vertical Alignment */
.nav-tabs .nav-link,
.nav-pills .nav-link {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    line-height: 1.25;
}

.nav-link .tab-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    line-height: 1;
}

.nav-link .tab-icon > svg {
    width: 100%;
    height: 100%;
    display: block;
}

.nav-link .tab-label,
.nav-link .tab-title {
    display: inline-flex;
    align-items: center;
    line-height: 1.25;
}

/* Theme-Tinted Mask Icons & Button Icon Sizing */
.genericui-icon-mask {
    display: inline-block;
    width: 1.15em;
    height: 1.15em;
    background-color: currentColor;
    -webkit-mask-repeat: no-repeat;
    mask-repeat: no-repeat;
    -webkit-mask-position: center;
    mask-position: center;
    -webkit-mask-size: contain;
    mask-size: contain;
    vertical-align: middle;
    flex-shrink: 0;
    pointer-events: none;
}

.genericui-btn-icon-img {
    display: inline-block;
    width: 1.15em;
    height: 1.15em;
    vertical-align: middle;
    object-fit: contain;
    flex-shrink: 0;
    pointer-events: none;
}

.nav-link .tab-icon .genericui-icon-mask {
    width: 100%;
    height: 100%;
}

.d-flex {
    min-width: 0;
    min-height: 0;
}

.w-100 {
    width: 100%;
}

/* Disabled component interaction lock */
.disabled,
[disabled],
[aria-disabled="true"] {
    pointer-events: none;
    cursor: default;
}

/* Core Hidden Visibility State */
.hidden {
    opacity: 0;
    pointer-events: none;
    cursor: none;
}
"""

    /**
     * SHA-1 hash of [DEFAULT_GENERICUI_CSS] used for `{{GENERICUI_CSS_URL}}?{{GENERICUI_CSS_HASH}}`.
     */
    val defaultGenericUiCssSha1Hash: String by lazy {
        WebSha1Hasher.sha1Hex(DEFAULT_GENERICUI_CSS)
    }

    /**
     * Full XML specification matching `src/commonMain/resources/templates/genericui-namespace.xml`.
     */
    const val DEFAULT_NAMESPACE_XML: String = """<?xml version="1.0" encoding="UTF-8"?>
<namespaceSpec xmlns="https://nexustools.com/ns/genericui/spec" prefix="genericui" uri="https://nexustools.com/ns/genericui" version="1.0">
    <commonAttributes>
        <attribute name="id" type="string" description="Unique DOM element identifier."/>
        <attribute name="class" type="string" description="Space-separated Bootstrap 5 and custom CSS class list."/>
        <attribute name="style" type="string" description="Inline CSS property declarations."/>
        <attribute name="title" type="string" description="Tooltip text displayed on hover."/>
        <attribute name="role" type="string" description="WAI-ARIA semantic role."/>
        <attribute name="data-bs-theme" type="string" description="Bootstrap color mode (dark or light)."/>
    </commonAttributes>
    <elements>
        <!-- Core Base Component -->
        <element name="app" tag="genericui:app" componentClass="GenericUiApplication" category="core" display="block" role="application" description="Root GenericUI application viewport container."/>
        <element name="component" tag="genericui:component" componentClass="AbstractComponent" category="core" display="block" role="generic" description="Base GenericUI component element."/>
        <element name="composite" tag="genericui:composite" componentClass="Composite" category="core" display="block" role="group" description="Self-contained multi-part UI component encapsulating internal styled primitives."/>
        <element name="fragment" tag="genericui:fragment" componentClass="Fragment" category="core" display="block" role="region" description="Modular lifecycle-aware UI fragment container."/>
        <element name="fragment-container" tag="genericui:fragment-container" componentClass="FragmentContainer" category="core" display="block" role="region" description="Host container mounting and transitioning Fragment instances."/>

        <!-- Shell & Window Chrome -->
        <element name="window" tag="genericui:window" componentClass="Window" category="shell" display="flex" role="region" description="Top-level GenericUI window container inside genericui:app."/>
        <element name="menubar" tag="genericui:menubar" componentClass="MenuBar" category="shell" display="flex" role="menubar" description="Top-level horizontal application menu bar."/>
        <element name="menu" tag="genericui:menu" componentClass="Menu" category="shell" display="inline-block" role="menu" description="Pull-down or cascading submenu container.">
            <attribute name="data-menu-label" type="string" description="Menu header label."/>
        </element>
        <element name="menuitem" tag="genericui:menuitem" componentClass="MenuItem" category="shell" display="block" role="menuitem" description="Executable action item inside a menu or context menu.">
            <attribute name="data-icon" type="string" description="Optional leading icon identifier."/>
            <attribute name="data-shortcut" type="string" description="Keyboard shortcut accelerator label."/>
        </element>
        <element name="checkmenuitem" tag="genericui:checkmenuitem" componentClass="CheckMenuItem" category="shell" display="block" role="menuitemcheckbox" description="Checkable toggle menu item.">
            <attribute name="aria-checked" type="boolean" description="Checked state of the menu item."/>
        </element>
        <element name="radiomenuitem" tag="genericui:radiomenuitem" componentClass="RadioMenuItem" category="shell" display="block" role="menuitemradio" description="Mutually exclusive radio menu item.">
            <attribute name="aria-checked" type="boolean" description="Selected state of the radio menu item."/>
        </element>
        <element name="menuseparator" tag="genericui:menuseparator" componentClass="MenuSeparator" category="shell" display="block" role="separator" description="Visual horizontal divider between menu items."/>
        <element name="contextmenu" tag="genericui:contextmenu" componentClass="ContextMenu" category="shell" display="block" role="menu" description="Floating popup context menu anchored at pointer coordinates."/>
        <element name="splitpane" tag="genericui:splitpane" componentClass="SplitPane" category="shell" display="flex" role="group" description="Resizable two-panel horizontal or vertical split container.">
            <attribute name="data-divider-ratio" type="number" description="Normalized split divider ratio between 0.05 and 0.95."/>
        </element>
        <element name="titlebar" tag="genericui:titlebar" componentClass="TitleBar" category="shell" display="flex" role="banner" description="Custom window title bar with window controls and title."/>
        <element name="statusbar" tag="genericui:statusbar" componentClass="StatusBar" category="shell" display="flex" role="status" description="Bottom application status bar displaying status segments and indicators."/>
        <element name="mdicontainer" tag="genericui:mdicontainer" componentClass="MdiContainer" category="shell" display="flex" role="region" description="Multi-Document Interface (MDI) workspace container."/>
        <element name="mdidesktop" tag="genericui:mdidesktop" componentClass="MdiContainer.DesktopSurface" category="shell" display="block" role="group" description="MDI desktop surface hosting internal MDI child windows."/>
        <element name="mdiwindow" tag="genericui:mdiwindow" componentClass="MdiWindow" category="shell" display="flex" role="dialog" description="Movable, resizable, minimizable, and maximizable internal MDI child window."/>

        <!-- Dockable Studio Workspace (GIMP / Photoshop Style) -->
        <element name="dockworkspace" tag="genericui:dockworkspace" componentClass="DockWorkspace" category="dock" display="flex" role="main" description="Root multi-area dockable studio workspace."/>
        <element name="dockarea" tag="genericui:dockarea" componentClass="DockArea" category="dock" display="flex" role="region" description="Left, right, top, or bottom dockable panel area.">
            <attribute name="data-dock-position" type="string" description="Dock position (left, right, top, bottom, center)."/>
        </element>
        <element name="dockgroup" tag="genericui:dockgroup" componentClass="DockGroup" category="dock" display="flex" role="tablist" description="Tabbed or split stack of dockable panels within a dock area.">
            <attribute name="data-group-mode" type="string" description="Dock group mode (tabbed, vertical_stack, horizontal_split)."/>
        </element>
        <element name="dockpanel" tag="genericui:dockpanel" componentClass="DockPanel" category="dock" display="block" role="tabpanel" description="Individual dockable studio tool or inspector panel.">
            <attribute name="data-panel-title" type="string" description="Display title of the dock panel."/>
        </element>
        <element name="panelwindow" tag="genericui:panelwindow" componentClass="PanelWindow" category="dock" display="block" role="dialog" description="Floating utility panel window detached from a dock area.">
            <attribute name="data-dock-window-title" type="string" description="Title of the floating panel window."/>
        </element>
        <element name="toolpalette" tag="genericui:toolpalette" componentClass="ToolPalette" category="dock" display="grid" role="toolbar" description="Multi-column icon tool palette with foreground/background color swatches."/>
        <element name="toolpaletteitem" tag="genericui:toolpaletteitem" componentClass="ToolPaletteItem" category="dock" display="inline-flex" role="button" description="Selectable tool button inside a tool palette."/>
        <element name="categorizedtreeview" tag="genericui:categorizedtreeview" componentClass="CategorizedTreeView" category="dock" display="block" role="tree" description="Categorizedsearchable hierarchy tree view for studio presets and assets."/>
        <element name="colorswatchbox" tag="genericui:colorswatchbox" componentClass="ColorSwatchBox" category="dock" display="inline-flex" role="group" description="Foreground and background color swatch selector box."/>

        <!-- Layout Containers -->
        <element name="container" tag="genericui:container" componentClass="Container" category="layout" display="block" role="region" description="Responsive layout container."/>
        <element name="styled-container" tag="genericui:styled-container" componentClass="StyledContainer" category="layout" display="block" role="group" description="Custom-styled surface and layout container."/>
        <element name="box" tag="genericui:box" componentClass="Box" category="layout" display="block" role="group" description="Single-purpose positioning and alignment box container."/>
        <element name="row" tag="genericui:row" componentClass="Row" category="layout" display="flex" role="group" description="12-column responsive Bootstrap grid row."/>
        <element name="col" tag="genericui:col" componentClass="Col" category="layout" display="block" role="group" description="Responsive grid column within a genericui:row."/>
        <element name="flexbox" tag="genericui:flexbox" componentClass="FlexBox" category="layout" display="flex" role="group" description="Configurable CSS Flexbox layout container."/>
        <element name="hstack" tag="genericui:hstack" componentClass="HStack" category="layout" display="flex" role="group" description="Horizontal flex stack layout container."/>
        <element name="vstack" tag="genericui:vstack" componentClass="VStack" category="layout" display="flex" role="group" description="Vertical flex stack layout container."/>
        <element name="spacer" tag="genericui:spacer" componentClass="Spacer" category="layout" display="inline-block" role="presentation" description="Flexible or fixed-size layout spacing element."/>
        <element name="scrollview" tag="genericui:scrollview" componentClass="ScrollView" category="layout" display="block" role="region" description="Scrollable viewport container."/>
        <element name="stepscrollview" tag="genericui:stepscrollview" componentClass="StepScrollView" category="layout" display="block" role="region" description="Discrete step-by-step scrollable container."/>
        <element name="aspectratiocontainer" tag="genericui:aspectratiocontainer" componentClass="AspectRatioContainer" category="layout" display="block" role="group" description="Bootstrap aspect-ratio layout container (.ratio)."/>
        <element name="layered-container" tag="genericui:layered-container" componentClass="LayeredContainer" category="layout" display="block" role="group" description="Multi-layer Z-ordered stacking container supporting full-bleed and floating corner/edge overlays."/>

        <!-- Lazy Virtualized Collections -->
        <element name="lazylist" tag="genericui:lazylist" componentClass="LazyList" category="lazy" display="block" role="list" description="Virtualized scrolling list mounting only visible item DOM nodes."/>
        <element name="lazycolumn" tag="genericui:lazycolumn" componentClass="LazyColumn" category="lazy" display="block" role="list" description="Vertical virtualized scrolling list."/>
        <element name="lazyrow" tag="genericui:lazyrow" componentClass="LazyRow" category="lazy" display="flex" role="list" description="Horizontal virtualized scrolling list."/>
        <element name="lazygrid" tag="genericui:lazygrid" componentClass="LazyGrid" category="lazy" display="block" role="grid" description="Multi-column virtualized scrolling grid."/>
        <element name="lazygridtree" tag="genericui:lazygridtree" componentClass="LazyGridTree" category="lazy" display="block" role="treegrid" description="Virtualized multi-column collapsible tree-grid supporting text and component cells."/>
        <element name="treeview" tag="genericui:treeview" componentClass="TreeView" category="lazy" display="block" role="tree" description="Virtualized hierarchical tree view with expandable nodes."/>

        <!-- Surface & Grouping Containers -->
        <element name="card" tag="genericui:card" componentClass="Card" category="surface" display="flex" role="region" description="Elevated surface card with optional header, body, and footer."/>
        <element name="collapsiblepanel" tag="genericui:collapsiblepanel" componentClass="CollapsiblePanel" category="surface" display="block" role="region" description="Expandable and collapsible content panel.">
            <attribute name="data-collapse-title" type="string" description="Header title of the collapsible panel."/>
        </element>
        <element name="accordion" tag="genericui:accordion" componentClass="Accordion" category="surface" display="block" role="region" description="Vertically stacked group of collapsible accordion items."/>
        <element name="accordionitem" tag="genericui:accordionitem" componentClass="AccordionItem" category="surface" display="block" role="region" description="Individual collapsible section within an accordion."/>
        <element name="jumbotron" tag="genericui:jumbotron" componentClass="Jumbotron" category="surface" display="block" role="region" description="Hero showcase surface container."/>
        <element name="well" tag="genericui:well" componentClass="Well" category="surface" display="block" role="region" description="Inset bordered surface container."/>
        <element name="listgroup" tag="genericui:listgroup" componentClass="ListGroup" category="surface" display="flex" role="list" description="Bordered vertical list group of interactive or static items."/>
        <element name="listgroupitem" tag="genericui:listgroupitem" componentClass="ListGroupItem" category="surface" display="block" role="listitem" description="Individual item within a genericui:listgroup."/>
        <element name="styled-component" tag="genericui:styled-component" componentClass="StyledComponent" category="surface" display="block" role="img" description="Stylesheet-driven non-container visual leaf component supporting full CSS styling."/>

        <!-- Tabs -->
        <element name="tabcontainer" tag="genericui:tabcontainer" componentClass="TabContainer" category="tabs" display="block" role="region" description="Multi-tab container with a navigation tab strip and tab content panes."/>
        <element name="tab" tag="genericui:tab" componentClass="Tab" category="tabs" display="inline-block" role="presentation" description="Standard tab header item within a genericui:tabcontainer.">
            <attribute name="data-tab-id" type="string" description="Unique identifier of the tab."/>
        </element>
        <element name="closeabletab" tag="genericui:closeabletab" componentClass="CloseableTab" category="tabs" display="inline-block" role="presentation" description="Tab header item with an interactive close button.">
            <attribute name="data-tab-id" type="string" description="Unique identifier of the closeable tab."/>
        </element>
        <element name="pinnedtab" tag="genericui:pinnedtab" componentClass="PinnedTab" category="tabs" display="inline-block" role="presentation" description="Non-closeable pinned tab header item."/>
        <element name="badgetab" tag="genericui:badgetab" componentClass="BadgeTab" category="tabs" display="inline-block" role="presentation" description="Tab header item with an attached status/counter badge."/>
        <element name="editabletab" tag="genericui:editabletab" componentClass="EditableTab" category="tabs" display="inline-block" role="presentation" description="Tab header item supporting inline title renaming."/>

        <!-- Navigation -->
        <element name="navbar" tag="genericui:navbar" componentClass="Navbar" category="navigation" display="flex" role="navigation" description="Responsive top navigation bar with brand title and navigation links.">
            <attribute name="data-brand-title" type="string" description="Application or page brand title."/>
        </element>
        <element name="nav" tag="genericui:nav" componentClass="Nav" category="navigation" display="flex" role="navigation" description="Horizontal or vertical navigation link group."/>
        <element name="sidenav" tag="genericui:sidenav" componentClass="SideNav" category="navigation" display="flex" role="navigation" description="Vertical sidebar navigation panel."/>
        <element name="bottomnavigationbar" tag="genericui:bottomnavigationbar" componentClass="BottomNavigationBar" category="navigation" display="flex" role="navigation" description="Mobile/compact bottom navigation bar with icon/label destinations."/>
        <element name="breadcrumb" tag="genericui:breadcrumb" componentClass="Breadcrumb" category="navigation" display="flex" role="navigation" description="Hierarchical page location breadcrumb trail."/>
        <element name="breadcrumbitem" tag="genericui:breadcrumbitem" componentClass="BreadcrumbItem" category="navigation" display="inline-flex" role="listitem" description="Individual step link inside a genericui:breadcrumb."/>
        <element name="pagination" tag="genericui:pagination" componentClass="Pagination" category="navigation" display="flex" role="navigation" description="Page number navigation bar."/>
        <element name="stepper" tag="genericui:stepper" componentClass="Stepper" category="navigation" display="flex" role="group" description="Multi-step wizard progress and navigation indicator."/>

        <!-- Action Controls -->
        <element name="dropdown" tag="genericui:dropdown" componentClass="DropdownButton" category="action" display="inline-block" role="group" description="Button that toggles a floating action selection menu.">
            <attribute name="data-dropdown-label" type="string" description="Button label of the dropdown."/>
            <attribute name="data-item-count" type="number" description="Number of selectable dropdown items."/>
        </element>
        <element name="buttongroup" tag="genericui:buttongroup" componentClass="ButtonGroup" category="action" display="inline-flex" role="group" description="Segmented horizontal or vertical group of buttons."/>
        <element name="toolbar" tag="genericui:toolbar" componentClass="Toolbar" category="action" display="flex" role="toolbar" description="Action toolbar grouping multiple button groups and controls."/>

        <!-- Form Groups & Composite Inputs -->
        <element name="formgroup" tag="genericui:formgroup" componentClass="FormGroup" category="form" display="block" role="group" description="Labeled form field group with validation feedback and help text."/>
        <element name="inputgroup" tag="genericui:inputgroup" componentClass="InputGroup" category="form" display="flex" role="group" description="Composite input control with attached prefix/suffix addons or buttons."/>
        <element name="radiogroup" tag="genericui:radiogroup" componentClass="RadioGroup" category="form" display="block" role="radiogroup" description="Mutually exclusive group of radio button options."/>
        <element name="compoundunitinput" tag="genericui:compoundunitinput" componentClass="CompoundUnitInput" category="form" display="flex" role="group" description="Numeric input paired with a unit selector (e.g., px, %, em, deg)."/>
        <element name="filedropzone" tag="genericui:filedropzone" componentClass="FileDropZone" category="form" display="flex" role="region" description="Drag-and-drop file upload target zone."/>
        <element name="styled-slider" tag="genericui:styled-slider" componentClass="StyledSlider" category="form" display="block" role="slider" description="Stylesheet-driven composite range slider composing track, progress fill, and draggable knob."/>
        <element name="seekbar" tag="genericui:seekbar" componentClass="SeekBar" category="form" display="block" role="slider" description="Interactive media scrub/seek progress bar with buffered and played tracks."/>
        <element name="expanding-volume-slider" tag="genericui:expanding-volume-slider" componentClass="ExpandingVolumeSlider" category="form" display="inline-flex" role="group" description="Compact volume control whose slider track expands on hover or focus."/>
        <element name="volume-icon-stack" tag="genericui:volume-icon-stack" componentClass="VolumeIconStack" category="content" display="inline-flex" role="img" description="Layered SVG speaker and dynamic wave bars icon indicator for volume level."/>

        <!-- Rich Typography & Content -->
        <element name="markdownview" tag="genericui:markdownview" componentClass="MarkdownView" category="typography" display="block" role="document" description="Formatted Markdown document viewer."/>
        <element name="avatar" tag="genericui:avatar" componentClass="Avatar" category="content" display="inline-flex" role="img" description="Circular or rounded user/entity avatar with image or initials fallback."/>
        <element name="masterdetailstepselect" tag="genericui:masterdetailstepselect" componentClass="MasterDetailStepSelect" category="content" display="flex" role="region" description="Two-pane master category and detail item selector."/>
        <element name="horizontalcarouselselector" tag="genericui:horizontalcarouselselector" componentClass="HorizontalCarouselSelector" category="content" display="flex" role="region" description="Horizontal card carousel with previous/next selection controls."/>

        <!-- Feedback & Progress Indicators -->
        <element name="alert" tag="genericui:alert" componentClass="Alert" category="feedback" display="block" role="alert" description="Contextual feedback alert banner."/>
        <element name="banner" tag="genericui:banner" componentClass="Banner" category="feedback" display="flex" role="banner" description="Full-width top announcement or warning banner."/>
        <element name="toast" tag="genericui:toast" componentClass="Toast" category="feedback" display="block" role="status" description="Transient non-modal notification toast."/>
        <element name="toastcontainer" tag="genericui:toastcontainer" componentClass="ToastContainer" category="feedback" display="flex" role="region" description="Viewport-anchored stack container for transient toasts."/>
        <element name="progressbar" tag="genericui:progressbar" componentClass="ProgressBar" category="feedback" display="flex" role="progressbar" description="Determinate or indeterminate horizontal progress bar.">
            <attribute name="aria-valuenow" type="number" description="Current progress percentage (0 to 100)."/>
        </element>
        <element name="spinner" tag="genericui:spinner" componentClass="Spinner" category="feedback" display="inline-block" role="status" description="Animated border or grow loading spinner.">
            <attribute name="aria-label" type="string" description="Accessible loading label."/>
        </element>
        <element name="skeletonplaceholder" tag="genericui:skeletonplaceholder" componentClass="SkeletonPlaceholder" category="feedback" display="block" role="status" description="Shimmering content placeholder shown while data is loading."/>

        <!-- Overlays & Modals -->
        <element name="modal" tag="genericui:modal" componentClass="Modal" category="overlay" display="block" role="dialog" description="Modal overlay container with header, body, and action footer."/>
        <element name="drawer" tag="genericui:drawer" componentClass="Drawer" category="overlay" display="flex" role="dialog" description="Slide-out offcanvas edge drawer."/>
        <element name="bottomsheet" tag="genericui:bottomsheet" componentClass="BottomSheet" category="overlay" display="flex" role="dialog" description="Bottom-anchored slide-up sheet overlay."/>
        <element name="popover" tag="genericui:popover" componentClass="Popover" category="overlay" display="block" role="tooltip" description="Anchored floating popover card.">
            <attribute name="data-popover-title" type="string" description="Optional popover header title."/>
            <attribute name="data-bs-placement" type="string" description="Anchor placement (top, bottom, left, right)."/>
        </element>
        <element name="tooltip" tag="genericui:tooltip" componentClass="Tooltip" category="overlay" display="inline-block" role="tooltip" description="Floating text tooltip anchored to a target element."/>
        <element name="backdrop" tag="genericui:backdrop" componentClass="Backdrop" category="overlay" display="block" role="presentation" description="Dimmed modal or drawer background scrim."/>
        <element name="overlay-host" tag="genericui:overlay-host" componentClass="OverlayHostContainer" category="overlay" display="block" role="presentation" description="Overlay host root stacking container."/>
        <element name="overlay-host-root" tag="genericui:overlay-host-root" componentClass="OverlayHostRoot" category="overlay" display="block" role="presentation" description="Top-level overlay host root container."/>
        <element name="overlay-persistent-root" tag="genericui:overlay-persistent-root" componentClass="OverlayPersistentRoot" category="overlay" display="block" role="presentation" description="Persistent cross-navigation overlay container root."/>
        <element name="desktop-video-overlay" tag="genericui:desktop-video-overlay" componentClass="DesktopVideoOverlay" category="overlay" display="block" role="presentation" description="Overlay layer mounted above video surface elements."/>

        <!-- Dialog Windows -->
        <element name="dialogwindow" tag="genericui:dialogwindow" componentClass="DialogWindow" category="dialog" display="block" role="dialog" description="Modal or non-modal dialog window.">
            <attribute name="data-dialog-title" type="string" description="Dialog window title."/>
            <attribute name="data-presentation-style" type="string" description="Dialog presentation style (window_modal, pull_down_sheet, fullscreen)."/>
            <attribute name="aria-modal" type="boolean" description="Whether the dialog blocks interaction with background content."/>
        </element>
    </elements>
</namespaceSpec>
"""

    /**
     * SHA-1 hash of [DEFAULT_NAMESPACE_XML] used for `{{NAMESPACE_XML_URL}}?{{NAMESPACE_XML_HASH}}`.
     */
    val defaultNamespaceXmlSha1Hash: String by lazy {
        WebSha1Hasher.sha1Hex(DEFAULT_NAMESPACE_XML)
    }

    /**
     * Infers the `:web` DOM element tag name for a container given its [classPrefix] and
     * optional [explicitTagName].
     *
     * - If [explicitTagName] is non-blank and is not the generic `"genericui:container"` placeholder,
     *   returns [explicitTagName] directly (preserving standard HTML tags like `"div"`, `"header"`,
     *   `"footer"`, `"main"`, `"section"`, `"article"`, `"aside"`, `"form"`, `"fieldset"`, `"figure"`,
     *   `"details"`, `"ul"`, `"ol"`, `"li"`, `"thead"`, `"tbody"`, `"tfoot"`, `"tr"`, `"th"`, `"td"`,
     *   as well as explicit custom tags like `"genericui:box"`, `"genericui:hstack"`, `"genericui:vstack"`).
     * - Otherwise maps [classPrefix] to its corresponding `"genericui:<componentname>"` tag, defaulting
     *   to `"genericui:container"`.
     */
    fun inferTagForClassPrefix(classPrefix: String, explicitTagName: String? = null): String {
        val cleanExplicit = explicitTagName?.trim()?.lowercase().orEmpty()
        if (cleanExplicit.isNotEmpty() && cleanExplicit != "genericui:container") {
            return when (cleanExplicit) {
                "root", "genericui:root" -> "genericui:app"
                "scrollfragment", "genericui:scrollfragment" -> "genericui:fragment"
                else -> cleanExplicit
            }
        }

        val cleanPrefix = classPrefix.trim().lowercase()
        if (cleanPrefix.isEmpty()) {
            return if (cleanExplicit.isNotEmpty()) cleanExplicit else "genericui:container"
        }

        mapSingleClassToken(cleanPrefix)?.let { return it }

        if (cleanPrefix.startsWith("genericui:")) {
            return cleanPrefix
        }

        val tokens = cleanPrefix.split(Regex("\\s+")).filter { it.isNotEmpty() }
        // Check multi-token specificity first (e.g., "offcanvas offcanvas-bottom", "d-flex flex-column")
        if ("app" in tokens || "genericui:app" in tokens || "genericui-app" in tokens || "root" in tokens || "genericui:root" in tokens || "genericui-root" in tokens) return "genericui:app"
        if ("scrollfragment" in tokens || "scroll-fragment" in tokens || "genericui-scrollfragment" in tokens || "genericui-scroll-fragment" in tokens) return "genericui:fragment"
        if ("fragment-container" in tokens || "genericui-fragment-container" in tokens) return "genericui:fragment-container"
        if ("fragment" in tokens || "genericui-fragment" in tokens) return "genericui:fragment"
        if ("window" in tokens || "genericui-window" in tokens) return "genericui:window"
        if ("mdi-desktop-surface" in tokens) return "genericui:mdidesktop"
        if ("mdi-container" in tokens) return "genericui:mdicontainer"
        if ("mdi-window" in tokens) return "genericui:mdiwindow"
        if ("offcanvas-bottom" in tokens) return "genericui:bottomsheet"
        if ("offcanvas" in tokens) return "genericui:drawer"
        if ("hstack" in tokens) return "genericui:hstack"
        if ("vstack" in tokens) return "genericui:vstack"
        if ("list-group-item" in tokens) return "genericui:listgroupitem"
        if ("list-group" in tokens) return "genericui:listgroup"
        if ("breadcrumb-item" in tokens) return "genericui:breadcrumbitem"
        if ("breadcrumb" in tokens) return "genericui:breadcrumb"
        if ("toast-container" in tokens) return "genericui:toastcontainer"
        if ("toast" in tokens) return "genericui:toast"
        if ("accordion-item" in tokens) return "genericui:accordionitem"
        if ("accordion" in tokens) return "genericui:accordion"
        if ("modal-backdrop" in tokens) return "genericui:backdrop"
        if ("modal" in tokens) return "genericui:modal"
        if ("gui-layered-container" in tokens || "layered-container" in tokens) return "genericui:layered-container"

        for (token in tokens) {
            mapSingleClassToken(token)?.let { return it }
        }

        return "genericui:container"
    }

    private fun mapSingleClassToken(token: String): String? {
        if (token == "col" || token.startsWith("col-")) {
            return "genericui:col"
        }
        return when (token) {
            "app", "genericui:app", "genericui-app", "root", "genericui:root", "genericui-root" -> "genericui:app"
            "window", "genericui-window" -> "genericui:window"
            "fragment", "genericui:fragment", "genericui-fragment" -> "genericui:fragment"
            "fragment-container", "fragmentcontainer", "genericui:fragment-container", "genericui-fragment-container" -> "genericui:fragment-container"
            "scrollfragment", "scroll-fragment", "genericui:scrollfragment", "genericui-scrollfragment", "genericui-scroll-fragment" -> "genericui:fragment"
            "composite", "genericui:composite" -> "genericui:composite"
            "container", "container-fluid", "container-sm", "container-md", "container-lg", "container-xl", "container-xxl" -> "genericui:container"
            "styled-container", "styledcontainer", "genericui:styled-container" -> "genericui:styled-container"
            "styled-component", "styledcomponent", "genericui:styled-component" -> "genericui:styled-component"
            "styled-slider", "styledslider", "genericui:styled-slider" -> "genericui:styled-slider"
            "seek-bar", "seekbar", "genericui:seekbar" -> "genericui:seekbar"
            "expanding-volume-slider", "genericui:expanding-volume-slider" -> "genericui:expanding-volume-slider"
            "volume-icon-stack", "expanding-volume-icon-stack", "genericui:volume-icon-stack" -> "genericui:volume-icon-stack"
            "overlay-host", "gui-overlay-host", "genericui:overlay-host" -> "genericui:overlay-host"
            "overlay-host-root", "gui-overlay-host-root", "genericui:overlay-host-root" -> "genericui:overlay-host-root"
            "overlay-persistent-root", "gui-overlay-persistent-root", "genericui:overlay-persistent-root" -> "genericui:overlay-persistent-root"
            "desktop-video-overlay", "genericui:desktop-video-overlay" -> "genericui:desktop-video-overlay"
            "box" -> "genericui:box"
            "row" -> "genericui:row"
            "d-flex", "d-inline-flex", "flexbox" -> "genericui:flexbox"
            "hstack" -> "genericui:hstack"
            "vstack" -> "genericui:vstack"
            "spacer" -> "genericui:spacer"
            "scrollview", "scroll-view", "overflow-auto", "overflow-scroll" -> "genericui:scrollview"
            "stepscrollview", "step-scroll-view" -> "genericui:stepscrollview"
            "ratio", "aspectratiocontainer", "aspect-ratio-container" -> "genericui:aspectratiocontainer"
            "layered-container", "layeredcontainer", "gui-layered-container", "genericui:layered-container" -> "genericui:layered-container"
            "lazylist", "lazy-list" -> "genericui:lazylist"
            "lazycolumn", "lazy-column" -> "genericui:lazycolumn"
            "lazyrow", "lazy-row" -> "genericui:lazyrow"
            "lazygrid", "lazy-grid" -> "genericui:lazygrid"
            "lazygridtree", "lazy-grid-tree" -> "genericui:lazygridtree"
            "treeview", "tree-view" -> "genericui:treeview"
            "card" -> "genericui:card"
            "collapsiblepanel", "collapsible-panel", "collapse" -> "genericui:collapsiblepanel"
            "accordion" -> "genericui:accordion"
            "accordionitem", "accordion-item" -> "genericui:accordionitem"
            "jumbotron" -> "genericui:jumbotron"
            "well" -> "genericui:well"
            "listgroup", "list-group" -> "genericui:listgroup"
            "listgroupitem", "list-group-item" -> "genericui:listgroupitem"
            "tabcontainer", "tab-container" -> "genericui:tabcontainer"
            "tab", "nav-item" -> "genericui:tab"
            "closeabletab", "closeable-tab" -> "genericui:closeabletab"
            "pinnedtab", "pinned-tab" -> "genericui:pinnedtab"
            "badgetab", "badge-tab" -> "genericui:badgetab"
            "editabletab", "editable-tab" -> "genericui:editabletab"
            "navbar" -> "genericui:navbar"
            "nav" -> "genericui:nav"
            "sidenav", "side-nav" -> "genericui:sidenav"
            "bottomnavigationbar", "bottom-navigation-bar", "navbar-bottom" -> "genericui:bottomnavigationbar"
            "breadcrumb" -> "genericui:breadcrumb"
            "breadcrumbitem", "breadcrumb-item" -> "genericui:breadcrumbitem"
            "pagination" -> "genericui:pagination"
            "stepper" -> "genericui:stepper"
            "dropdown" -> "genericui:dropdown"
            "buttongroup", "btn-group", "btn-group-vertical" -> "genericui:buttongroup"
            "toolbar", "btn-toolbar" -> "genericui:toolbar"
            "formgroup", "form-group", "mb-3" -> "genericui:formgroup"
            "inputgroup", "input-group" -> "genericui:inputgroup"
            "radiogroup", "radio-group" -> "genericui:radiogroup"
            "compoundunitinput", "compound-unit-input" -> "genericui:compoundunitinput"
            "filedropzone", "file-drop-zone" -> "genericui:filedropzone"
            "markdownview", "markdown-view", "markdown-body" -> "genericui:markdownview"
            "avatar" -> "genericui:avatar"
            "masterdetailstepselect", "master-detail-step-select" -> "genericui:masterdetailstepselect"
            "horizontalcarouselselector", "horizontal-carousel-selector" -> "genericui:horizontalcarouselselector"
            "alert" -> "genericui:alert"
            "banner" -> "genericui:banner"
            "toast" -> "genericui:toast"
            "toastcontainer", "toast-container" -> "genericui:toastcontainer"
            "progressbar", "progress" -> "genericui:progressbar"
            "spinner", "spinner-border", "spinner-grow" -> "genericui:spinner"
            "skeletonplaceholder", "skeleton-placeholder", "placeholder-glow", "placeholder-wave" -> "genericui:skeletonplaceholder"
            "modal" -> "genericui:modal"
            "drawer", "offcanvas" -> "genericui:drawer"
            "bottomsheet", "bottom-sheet", "offcanvas-bottom" -> "genericui:bottomsheet"
            "popover" -> "genericui:popover"
            "tooltip" -> "genericui:tooltip"
            "backdrop", "modal-backdrop" -> "genericui:backdrop"
            "dialogwindow", "dialog-window" -> "genericui:dialogwindow"
            "menubar", "menu-bar" -> "genericui:menubar"
            "menu" -> "genericui:menu"
            "menuitem", "menu-item", "dropdown-item" -> "genericui:menuitem"
            "checkmenuitem", "check-menu-item" -> "genericui:checkmenuitem"
            "radiomenuitem", "radio-menu-item" -> "genericui:radiomenuitem"
            "menuseparator", "menu-separator" -> "genericui:menuseparator"
            "contextmenu", "context-menu", "dropdown-menu" -> "genericui:contextmenu"
            "splitpane", "split-pane" -> "genericui:splitpane"
            "titlebar", "title-bar" -> "genericui:titlebar"
            "statusbar", "status-bar" -> "genericui:statusbar"
            "mdicontainer", "mdi-container" -> "genericui:mdicontainer"
            "mdidesktop", "mdi-desktop", "mdi-desktop-surface" -> "genericui:mdidesktop"
            "mdiwindow", "mdi-window" -> "genericui:mdiwindow"
            "dockworkspace", "dock-workspace" -> "genericui:dockworkspace"
            "dockarea", "dock-area" -> "genericui:dockarea"
            "dockgroup", "dock-group" -> "genericui:dockgroup"
            "dockpanel", "dock-panel" -> "genericui:dockpanel"
            "panelwindow", "panel-window", "dock-window" -> "genericui:panelwindow"
            "toolpalette", "tool-palette" -> "genericui:toolpalette"
            "toolpaletteitem", "tool-palette-item" -> "genericui:toolpaletteitem"
            "categorizedtreeview", "categorized-tree-view" -> "genericui:categorizedtreeview"
            "colorswatchbox", "color-swatch-box" -> "genericui:colorswatchbox"
            else -> null
        }
    }
}
