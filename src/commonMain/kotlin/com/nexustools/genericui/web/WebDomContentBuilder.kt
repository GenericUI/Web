package com.nexustools.genericui.web

/**
 * Typed [WebDomElement] child-node and SVG sanitization helpers for `:web` components,
 * avoiding unsanitized `innerHTML` string concatenation.
 */
internal object WebDomContentBuilder {

    private val DANGEROUS_SVG_TAGS = setOf(
        "script",
        "foreignobject",
        "iframe",
        "object",
        "embed",
        "link",
        "meta",
        "base",
        "style",
        "animate",
        "animatemotion",
        "animatetransform",
        "set"
    )

    private val URL_ATTRS = setOf("href", "xlink:href", "src", "action", "formaction")

    private val TINTABLE_BLACK_OR_WHITE = setOf(
        "#fff",
        "#ffffff",
        "#ffffffff",
        "#000",
        "#000000",
        "#000000ff"
    )

    fun isSafeUrl(rawUrl: String): Boolean {
        val cleaned = buildString(rawUrl.length) {
            for (ch in rawUrl) {
                if (ch.code > 0x20 && ch.code != 0x7F) {
                    append(ch)
                }
            }
        }
        if (cleaned.isEmpty()) return false
        val colonIdx = cleaned.indexOf(':')
        if (colonIdx < 0) return true
        val slashIdx = cleaned.indexOf('/')
        val queryIdx = cleaned.indexOf('?')
        val hashIdx = cleaned.indexOf('#')
        val firstDelimiter = listOf(slashIdx, queryIdx, hashIdx).filter { it >= 0 }.minOrNull() ?: Int.MAX_VALUE
        if (colonIdx > firstDelimiter) return true
        val scheme = cleaned.substring(0, colonIdx).lowercase()
        return when (scheme) {
            "http", "https", "blob", "memory", "res" -> true
            "data" -> {
                val afterColon = cleaned.substring(colonIdx + 1).lowercase()
                afterColon.startsWith("image/") && !afterColon.startsWith("image/svg+xml;charset=utf-8,<script")
            }
            else -> false
        }
    }

    fun isSafeSvgReference(attrName: String, rawValue: String): Boolean {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.startsWith("#")) return true
        if (attrName.equals("href", ignoreCase = true) || attrName.equals("xlink:href", ignoreCase = true)) {
            return isSafeUrl(trimmed) && !trimmed.lowercase().startsWith("data:image/svg+xml")
        }
        return isSafeUrl(trimmed)
    }

    fun sanitizeCssUrl(rawUrl: String): String? {
        if (!isSafeUrl(rawUrl)) return null
        val trimmed = rawUrl.trim()
        val sb = StringBuilder(trimmed.length)
        for (ch in trimmed) {
            when (ch) {
                '\n', '\r', '\u0000' -> continue
                '\'' -> sb.append("\\'")
                '"' -> sb.append("\\\"")
                '(' -> sb.append("\\(")
                ')' -> sb.append("\\)")
                '\\' -> sb.append("\\\\")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun buildIconElement(
        iconUrl: String,
        iconClass: String,
        isSvg: Boolean,
        tintToTheme: Boolean,
        widthCss: String,
        heightCss: String,
        isButtonIcon: Boolean = false,
        marginBottomCss: String? = null
    ): WebDomElement? {
        if (tintToTheme && isSvg) {
            val safeCssUrl = sanitizeCssUrl(iconUrl) ?: return null
            return WebDomElement("span").apply {
                classList.add(iconClass)
                classList.add("genericui-icon-mask")
                setAttribute("aria-hidden", "true")
                style["width"] = widthCss
                style["height"] = heightCss
                style["-webkit-mask-image"] = "url('$safeCssUrl')"
                style["mask-image"] = "url('$safeCssUrl')"
                if (marginBottomCss != null) {
                    style["margin-bottom"] = marginBottomCss
                }
            }
        }
        if (!isSafeUrl(iconUrl)) return null
        return WebDomElement("img").apply {
            classList.add(if (isButtonIcon) "genericui-btn-icon-img" else iconClass)
            setAttribute("src", iconUrl)
            setAttribute("alt", "")
            style["width"] = widthCss
            style["height"] = heightCss
            style["object-fit"] = "contain"
            style["pointer-events"] = "none"
            if (isButtonIcon) {
                style["vertical-align"] = "middle"
            }
            if (marginBottomCss != null) {
                style["margin-bottom"] = marginBottomCss
            }
        }
    }

    fun parseAndSanitizeSvgElement(
        rawSvg: String,
        tintToTheme: Boolean = false,
        applyButtonSvgDefaults: Boolean = false
    ): WebDomElement? {
        val trimmed = rawSvg.trim()
        if (!trimmed.startsWith("<")) return null
        val root = SvgXmlParser(trimmed, tintToTheme).parseRootSvg() ?: return null
        if (!root.tagName.equals("svg", ignoreCase = true)) return null
        if (applyButtonSvgDefaults) {
            if (root.className.isEmpty()) {
                root.classList.add("genericui-btn-svg-icon")
                root.style.putIfAbsent("width", "1.15em")
                root.style.putIfAbsent("height", "1.15em")
                root.style.putIfAbsent("vertical-align", "middle")
                root.style.putIfAbsent("pointer-events", "none")
                root.style.putIfAbsent("flex-shrink", "0")
            }
            if (tintToTheme && !root.hasAttribute("fill")) {
                root.setAttribute("fill", "currentColor")
            }
        }
        return root
    }

    private fun <K, V> MutableMap<K, V>.putIfAbsent(key: K, value: V) {
        if (!containsKey(key)) {
            put(key, value)
        }
    }

    private fun isSafeInlineStyleDeclaration(prop: String, rawValue: String): Boolean {
        val compact = buildString(rawValue.length) {
            for (ch in rawValue) {
                if (!ch.isWhitespace() && ch.code >= 0x20) {
                    append(ch.lowercaseChar())
                }
            }
        }
        if (compact.contains("javascript:") ||
            compact.contains("vbscript:") ||
            compact.contains("expression(") ||
            compact.contains("-moz-binding")
        ) {
            return false
        }
        if (compact.contains("url(")) {
            val urlIdx = compact.indexOf("url(") + 4
            val endIdx = compact.indexOf(')', urlIdx).takeIf { it >= 0 } ?: compact.length
            val inner = compact.substring(urlIdx, endIdx).trim('\'', '"')
            if (!inner.startsWith("#") && !isSafeUrl(inner)) {
                return false
            }
        }
        return prop.isNotEmpty()
    }

    private class SvgXmlParser(
        private val input: String,
        private val tintToTheme: Boolean
    ) {
        private var pos: Int = 0
        private val len: Int = input.length

        fun parseRootSvg(): WebDomElement? {
            while (pos < len) {
                skipWhitespace()
                if (pos >= len) return null
                if (input[pos] != '<') {
                    pos++
                    continue
                }
                if (startsWith("<!--")) {
                    skipUntil("-->")
                    continue
                }
                if (startsWith("<?")) {
                    skipUntil("?>")
                    continue
                }
                if (startsWith("<!")) {
                    skipDoctypeOrCdata()
                    continue
                }
                if (startsWith("</")) {
                    skipUntil(">")
                    continue
                }
                val el = parseElement(depth = 0)
                if (el != null && el.tagName.equals("svg", ignoreCase = true)) {
                    return el
                }
            }
            return null
        }

        private fun parseElement(depth: Int): WebDomElement? {
            if (depth > 64 || pos >= len || input[pos] != '<') return null
            pos++ // '<'
            val rawTagName = readName()
            if (rawTagName.isEmpty()) {
                skipUntil(">")
                return null
            }
            val lowerTag = rawTagName.lowercase()
            val isDangerous = lowerTag in DANGEROUS_SVG_TAGS
            val attrs = readAttributes()
            skipWhitespace()
            var selfClosing = false
            if (pos < len && input[pos] == '/') {
                selfClosing = true
                pos++
            }
            if (pos < len && input[pos] == '>') {
                pos++
            }

            if (isDangerous) {
                if (!selfClosing) {
                    skipDangerousSubtree(lowerTag)
                }
                return null
            }

            val element = WebDomElement(rawTagName, isSvgNamespace = true)
            applySanitizedAttributes(element, attrs)

            if (!selfClosing) {
                val textBuf = StringBuilder()
                while (pos < len) {
                    if (input[pos] == '<') {
                        if (startsWith("<!--")) {
                            skipUntil("-->")
                            continue
                        }
                        if (startsWith("<![CDATA[")) {
                            pos += 9
                            val end = input.indexOf("]]>", pos)
                            if (end >= 0) {
                                textBuf.append(input, pos, end)
                                pos = end + 3
                            } else {
                                pos = len
                            }
                            continue
                        }
                        if (startsWith("</")) {
                            pos += 2
                            val closeTag = readName()
                            skipUntil(">")
                            if (closeTag.equals(rawTagName, ignoreCase = true) || closeTag.isEmpty()) {
                                break
                            }
                            continue
                        }
                        val child = parseElement(depth + 1)
                        if (child != null) {
                            element.appendChild(child)
                        }
                    } else {
                        val nextLt = input.indexOf('<', pos)
                        val chunkEnd = if (nextLt >= 0) nextLt else len
                        textBuf.append(decodeEntities(input.substring(pos, chunkEnd)))
                        pos = chunkEnd
                    }
                }
                val text = textBuf.toString()
                if (element.children.isEmpty() && text.isNotEmpty()) {
                    element.textContent = text
                }
            }
            return element
        }

        private fun skipDangerousSubtree(tagNameLower: String) {
            var nesting = 1
            while (pos < len && nesting > 0) {
                val nextLt = input.indexOf('<', pos)
                if (nextLt < 0) {
                    pos = len
                    return
                }
                pos = nextLt
                if (startsWith("<!--")) {
                    skipUntil("-->")
                    continue
                }
                if (startsWith("</")) {
                    pos += 2
                    val closeName = readName().lowercase()
                    skipUntil(">")
                    if (closeName == tagNameLower) {
                        nesting--
                    }
                    continue
                }
                pos++
                val openName = readName().lowercase()
                readAttributes()
                skipWhitespace()
                val selfClose = pos < len && input[pos] == '/'
                skipUntil(">")
                if (!selfClose && openName == tagNameLower) {
                    nesting++
                }
            }
        }

        private fun readAttributes(): List<Pair<String, String>> {
            val attrs = mutableListOf<Pair<String, String>>()
            while (pos < len) {
                skipWhitespace()
                if (pos >= len || input[pos] == '>' || input[pos] == '/') break
                val name = readName()
                if (name.isEmpty()) {
                    pos++
                    continue
                }
                skipWhitespace()
                var value = ""
                if (pos < len && input[pos] == '=') {
                    pos++
                    skipWhitespace()
                    value = if (pos < len && (input[pos] == '"' || input[pos] == '\'')) {
                        val quote = input[pos++]
                        val start = pos
                        val close = input.indexOf(quote, pos)
                        if (close >= 0) {
                            pos = close + 1
                            decodeEntities(input.substring(start, close))
                        } else {
                            pos = len
                            decodeEntities(input.substring(start))
                        }
                    } else {
                        val start = pos
                        while (pos < len && !input[pos].isWhitespace() && input[pos] != '>' && input[pos] != '/') {
                            pos++
                        }
                        decodeEntities(input.substring(start, pos))
                    }
                }
                attrs.add(name to value)
            }
            return attrs
        }

        private fun applySanitizedAttributes(element: WebDomElement, attrs: List<Pair<String, String>>) {
            for ((rawName, rawVal) in attrs) {
                val lowerName = rawName.lowercase()
                if (lowerName.startsWith("on")) continue
                if (lowerName in URL_ATTRS && !isSafeSvgReference(lowerName, rawVal)) continue
                if (lowerName == "id") {
                    element.id = rawVal
                    continue
                }
                if (lowerName == "class") {
                    element.addClass(rawVal)
                    continue
                }
                if (lowerName == "style") {
                    for (decl in rawVal.split(';')) {
                        val colon = decl.indexOf(':')
                        if (colon <= 0) continue
                        val prop = decl.substring(0, colon).trim()
                        val propVal = decl.substring(colon + 1).trim()
                        if (isSafeInlineStyleDeclaration(prop, propVal)) {
                            element.style[prop] = propVal
                        }
                    }
                    continue
                }
                val normalizedVal = if (tintToTheme && (lowerName == "fill" || lowerName == "stroke") &&
                    rawVal.trim().lowercase() in TINTABLE_BLACK_OR_WHITE
                ) {
                    "currentColor"
                } else {
                    rawVal
                }
                element.setAttribute(rawName, normalizedVal)
            }
        }

        private fun readName(): String {
            val start = pos
            while (pos < len) {
                val ch = input[pos]
                if (ch.isLetterOrDigit() || ch == '_' || ch == '-' || ch == ':' || ch == '.') {
                    pos++
                } else {
                    break
                }
            }
            return input.substring(start, pos)
        }

        private fun skipWhitespace() {
            while (pos < len && input[pos].isWhitespace()) pos++
        }

        private fun startsWith(prefix: String): Boolean =
            input.regionMatches(pos, prefix, 0, prefix.length, ignoreCase = false)

        private fun skipUntil(marker: String) {
            val idx = input.indexOf(marker, pos)
            pos = if (idx >= 0) idx + marker.length else len
        }

        private fun skipDoctypeOrCdata() {
            var depth = 0
            while (pos < len) {
                val ch = input[pos++]
                if (ch == '<') depth++
                else if (ch == '>') {
                    depth--
                    if (depth <= 0) return
                }
            }
        }

        private fun decodeEntities(raw: String): String {
            if ('&' !in raw) return raw
            val sb = StringBuilder(raw.length)
            var i = 0
            while (i < raw.length) {
                val ch = raw[i]
                if (ch == '&') {
                    val semi = raw.indexOf(';', i + 1)
                    if (semi > i + 1 && semi - i <= 10) {
                        val entity = raw.substring(i + 1, semi)
                        val decoded = when {
                            entity == "amp" -> "&"
                            entity == "lt" -> "<"
                            entity == "gt" -> ">"
                            entity == "quot" -> "\""
                            entity == "apos" -> "'"
                            entity.startsWith("#x", ignoreCase = true) -> {
                                entity.substring(2).toIntOrNull(16)?.takeIf { it in 1..0x10FFFF }?.let {
                                    Char(it).toString()
                                }
                            }
                            entity.startsWith("#") -> {
                                entity.substring(1).toIntOrNull(10)?.takeIf { it in 1..0x10FFFF }?.let {
                                    Char(it).toString()
                                }
                            }
                            else -> null
                        }
                        if (decoded != null) {
                            sb.append(decoded)
                            i = semi + 1
                            continue
                        }
                    }
                }
                sb.append(ch)
                i++
            }
            return sb.toString()
        }
    }
}
