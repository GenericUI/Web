package com.nexustools.genericui.web.style

import com.nexustools.genericui.web.WebBrowserDomBridge

import com.nexustools.genericui.enums.bootstrap.AlignItems
import com.nexustools.genericui.enums.bootstrap.AlignSelf
import com.nexustools.genericui.enums.bootstrap.FlexDirection
import com.nexustools.genericui.enums.bootstrap.FlexWrap
import com.nexustools.genericui.enums.bootstrap.JustifyContent
import com.nexustools.genericui.enums.bootstrap.OverflowBehavior
import com.nexustools.genericui.enums.bootstrap.TextAlignment
import com.nexustools.genericui.enums.bootstrap.TextOverflow
import com.nexustools.genericui.enums.bootstrap.TextTransform
import com.nexustools.genericui.enums.css.CalcFunctionKind
import com.nexustools.genericui.enums.css.CalcOperator
import com.nexustools.genericui.enums.css.CssAlignContent
import com.nexustools.genericui.enums.css.CssAnimationDirection
import com.nexustools.genericui.enums.css.CssAnimationFillMode
import com.nexustools.genericui.enums.css.CssAnimationPlayState
import com.nexustools.genericui.enums.css.CssBackgroundAttachment
import com.nexustools.genericui.enums.css.CssBackgroundClip
import com.nexustools.genericui.enums.css.CssBackgroundOrigin
import com.nexustools.genericui.enums.css.CssBackgroundRepeat
import com.nexustools.genericui.enums.css.CssBorderCollapse
import com.nexustools.genericui.enums.css.CssBorderStyle
import com.nexustools.genericui.enums.css.CssBoxSizing
import com.nexustools.genericui.enums.css.CssClear
import com.nexustools.genericui.enums.css.CssCursor
import com.nexustools.genericui.enums.css.CssDisplay
import com.nexustools.genericui.enums.css.CssFloat
import com.nexustools.genericui.enums.css.CssFontStyle
import com.nexustools.genericui.enums.css.CssGridAutoFlow
import com.nexustools.genericui.enums.css.CssJustifyItems
import com.nexustools.genericui.enums.css.CssJustifySelf
import com.nexustools.genericui.enums.css.CssListStyleType
import com.nexustools.genericui.enums.css.CssPointerEvents
import com.nexustools.genericui.enums.css.CssPosition
import com.nexustools.genericui.enums.css.CssTextDecoration
import com.nexustools.genericui.enums.css.CssUnit
import com.nexustools.genericui.enums.css.CssUserSelect
import com.nexustools.genericui.enums.css.CssVerticalAlign
import com.nexustools.genericui.enums.css.CssVisibility
import com.nexustools.genericui.enums.css.CssWhiteSpace
import com.nexustools.genericui.enums.css.CssWordBreak
import com.nexustools.genericui.enums.ui.ObjectFit
import com.nexustools.genericui.res.DataUrlCodec
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CalcExpression
import com.nexustools.genericui.style.css.CssAnimationSpec
import com.nexustools.genericui.style.css.CssAspectRatio
import com.nexustools.genericui.style.css.CssBackgroundImage
import com.nexustools.genericui.style.css.CssBackgroundPosition
import com.nexustools.genericui.style.css.CssBackgroundSize
import com.nexustools.genericui.style.css.CssContentValue
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.style.css.CssCursorValue
import com.nexustools.genericui.style.css.CssCustomCursor
import com.nexustools.genericui.style.css.CssCustomPropertyValue
import com.nexustools.genericui.style.css.CssEdgeLengths
import com.nexustools.genericui.style.css.CssFilter
import com.nexustools.genericui.style.css.CssFontFamily
import com.nexustools.genericui.style.css.CssGridArea
import com.nexustools.genericui.style.css.CssGridLine
import com.nexustools.genericui.style.css.CssGridPlacement
import com.nexustools.genericui.style.css.CssGridRepeatCount
import com.nexustools.genericui.style.css.CssGridTemplateAreas
import com.nexustools.genericui.style.css.CssGridTrackList
import com.nexustools.genericui.style.css.CssGridTrackSize
import com.nexustools.genericui.style.css.CssIterationCount
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.style.css.CssShadow
import com.nexustools.genericui.style.css.CssShadowList
import com.nexustools.genericui.style.css.CssTransform
import com.nexustools.genericui.style.css.CssTransformOp
import com.nexustools.genericui.style.css.CssTransitionProperty
import com.nexustools.genericui.style.gradient.Gradient.Gradient
import com.nexustools.genericui.style.gradient.Gradient.GradientStop
import com.nexustools.genericui.style.gradient.Gradient.LinearGradient
import com.nexustools.genericui.style.gradient.Gradient.RadialGradient
import com.nexustools.genericui.style.transition.CssTimingFunction
import com.nexustools.genericui.style.transition.CssTransitionSpec
import com.nexustools.genericui.web.WebResourceResolverImpl
import kotlin.math.roundToInt

/**
 * Lossless W3C CSS value serializer for the `:web` backend.
 *
 * Converts strongly-typed `:common` CSS models ([CssLength], [CssUnit], [CalcExpression],
 * [CssTransform], [CssEdgeLengths], [CssCornerRadii], [CssShadowList], [CssFilter],
 * [CssAnimationSpec], [CssTransitionSpec], Grid track/placement types, [CssBackgroundImage],
 * [CssFontFamily], etc.) into standard W3C CSS strings strictly inside `:web`.
 */
object WebCssValueSerializer {

    /**
     * Formats a finite [Float] cleanly without spurious `.0` suffixes.
     */
    fun formatFloat(value: Float): String {
        if (!value.isFinite() || value == 0f) return "0"
        if (value >= -2_000_000_000f && value <= 2_000_000_000f) {
            val asInt = value.toInt()
            if (asInt.toFloat() == value) return asInt.toString()
        }
        val text = value.toString()
        return if (text.endsWith(".0")) text.dropLast(2) else text
    }

    /**
     * Serializes a [CssLength] (including `dp -> px`, `sp -> calc(...rem * var(--genericui-font-scale, 1))`,
     * all physical/viewport/grid/angle/time/keyword units, and [CalcExpression] ASTs).
     */
    fun serializeLength(length: CssLength): String {
        val calcExpr = length.calc
        if (calcExpr != null) {
            return serializeRootCalc(calcExpr)
        }
        return serializeSimpleLength(length, insideCalc = false)
    }

    private fun serializeSimpleLength(length: CssLength, insideCalc: Boolean): String {
        val v = length.value
        return when (length.unit) {
            CssUnit.PX, CssUnit.DP -> "${formatFloat(v)}px"
            CssUnit.SP -> {
                val remExpr = "${formatFloat(v / 16f)}rem * var(--genericui-font-scale, 1)"
                if (insideCalc) "($remExpr)" else "calc($remExpr)"
            }
            CssUnit.NUMBER -> formatFloat(v)
            CssUnit.AUTO,
            CssUnit.NONE,
            CssUnit.NORMAL,
            CssUnit.MIN_CONTENT,
            CssUnit.MAX_CONTENT,
            CssUnit.FIT_CONTENT -> length.unit.symbol
            else -> "${formatFloat(v)}${length.unit.symbol}"
        }
    }

    private fun serializeRootCalc(expr: CalcExpression): String = when (expr) {
        is CalcExpression.Func -> serializeCalcFunction(expr)
        is CalcExpression.BinaryOp -> "calc(${serializeCalcNode(expr, parentPrecedence = 0, isRightChild = false)})"
        is CalcExpression.Literal -> {
            val len = expr.length
            if (len.calc != null) {
                serializeRootCalc(len.calc!!)
            } else if (len.unit == CssUnit.SP) {
                serializeSimpleLength(len, insideCalc = false)
            } else {
                "calc(${serializeSimpleLength(len, insideCalc = true)})"
            }
        }
    }

    private fun serializeCalcFunction(func: CalcExpression.Func): String {
        val fnName = when (func.fn) {
            CalcFunctionKind.MIN -> "min"
            CalcFunctionKind.MAX -> "max"
            CalcFunctionKind.CLAMP -> "clamp"
        }
        val renderedArgs = func.args.joinToString(", ") { arg ->
            if (arg is CalcExpression.Literal && arg.length.calc == null && arg.length.unit == CssUnit.SP) {
                serializeSimpleLength(arg.length, insideCalc = false)
            } else {
                serializeCalcNode(arg, parentPrecedence = 0, isRightChild = false)
            }
        }
        return "$fnName($renderedArgs)"
    }

    private fun serializeCalcNode(
        expr: CalcExpression,
        parentPrecedence: Int,
        isRightChild: Boolean
    ): String = when (expr) {
        is CalcExpression.Literal -> {
            val len = expr.length
            val nested = len.calc
            if (nested != null) {
                serializeCalcNode(nested, parentPrecedence, isRightChild)
            } else {
                serializeSimpleLength(len, insideCalc = true)
            }
        }
        is CalcExpression.Func -> serializeCalcFunction(expr)
        is CalcExpression.BinaryOp -> {
            val prec = when (expr.op) {
                CalcOperator.ADD, CalcOperator.SUBTRACT -> 1
                CalcOperator.MULTIPLY, CalcOperator.DIVIDE -> 2
            }
            val opStr = when (expr.op) {
                CalcOperator.ADD -> " + "
                CalcOperator.SUBTRACT -> " - "
                CalcOperator.MULTIPLY -> " * "
                CalcOperator.DIVIDE -> " / "
            }
            val leftStr = serializeCalcNode(expr.left, prec, isRightChild = false)
            val rightNeedsParen = when (expr.op) {
                CalcOperator.SUBTRACT -> expr.right is CalcExpression.BinaryOp &&
                    (expr.right.op == CalcOperator.ADD || expr.right.op == CalcOperator.SUBTRACT)
                CalcOperator.DIVIDE -> expr.right is CalcExpression.BinaryOp
                else -> false
            }
            val rightRaw = serializeCalcNode(expr.right, prec, isRightChild = true)
            val rightStr = if (rightNeedsParen && !(rightRaw.startsWith("(") && rightRaw.endsWith(")"))) {
                "($rightRaw)"
            } else {
                rightRaw
            }
            val combined = "$leftStr$opStr$rightStr"
            val needsWrap = prec < parentPrecedence || (isRightChild && prec == parentPrecedence && parentPrecedence > 0)
            if (needsWrap) "($combined)" else combined
        }
    }

    fun serializeCalcExpression(expr: CalcExpression): String = serializeRootCalc(expr)

    fun serializeColor(color: RgbaColor): String = color.toCssRgbaString()

    fun serializeGradientStop(stop: GradientStop): String {
        val colorCss = serializeColor(stop.color)
        val pos = stop.position ?: return colorCss
        val pct = if (pos > 1.0f) pos.coerceIn(0f, 100f) else (pos * 100f).coerceIn(0f, 100f)
        val rounded = (pct * 10f).roundToInt() / 10f
        return "$colorCss ${formatFloat(rounded)}%"
    }

    fun serializeGradient(gradient: Gradient): String = when (gradient) {
        is LinearGradient -> {
            val fn = if (gradient.repeating) "repeating-linear-gradient" else "linear-gradient"
            val roundedAngle = (gradient.angleDegrees * 10f).roundToInt() / 10f
            val stopsStr = gradient.stops.joinToString(", ") { serializeGradientStop(it) }
            "$fn(${formatFloat(roundedAngle)}deg, $stopsStr)"
        }
        is RadialGradient -> {
            val fn = if (gradient.repeating) "repeating-radial-gradient" else "radial-gradient"
            val cxPct = (gradient.centerX * 100f).roundToInt()
            val cyPct = (gradient.centerY * 100f).roundToInt()
            val stopsStr = gradient.stops.joinToString(", ") { serializeGradientStop(it) }
            "$fn(${gradient.shape.cssKeyword} at $cxPct% $cyPct%, $stopsStr)"
        }
        else -> ""
    }

    fun serializeEdgeLengths(edges: CssEdgeLengths): String {
        val t = serializeLength(edges.top)
        val r = serializeLength(edges.right)
        val b = serializeLength(edges.bottom)
        val l = serializeLength(edges.left)
        return when {
            t == r && r == b && b == l -> t
            t == b && r == l -> "$t $r"
            r == l -> "$t $r $b"
            else -> "$t $r $b $l"
        }
    }

    fun serializeCornerRadii(radii: CssCornerRadii): String {
        val tl = serializeLength(radii.topLeft)
        val tr = serializeLength(radii.topRight)
        val br = serializeLength(radii.bottomRight)
        val bl = serializeLength(radii.bottomLeft)
        return when {
            tl == tr && tr == br && br == bl -> tl
            tl == br && tr == bl -> "$tl $tr"
            tr == bl -> "$tl $tr $br"
            else -> "$tl $tr $br $bl"
        }
    }

    fun serializeShadow(shadow: CssShadow): String = buildList {
        if (shadow.inset) add("inset")
        add(serializeLength(shadow.offsetX))
        add(serializeLength(shadow.offsetY))
        if (!shadow.blurRadius.isZero || !shadow.spreadRadius.isZero) {
            add(serializeLength(shadow.blurRadius))
        }
        if (!shadow.spreadRadius.isZero) {
            add(serializeLength(shadow.spreadRadius))
        }
        add(serializeColor(shadow.color))
    }.joinToString(" ")

    fun serializeShadowList(list: CssShadowList): String {
        if (list.isNone || list.shadows.isEmpty()) return "none"
        return list.shadows.joinToString(", ") { serializeShadow(it) }
    }

    fun serializeTransformOp(op: CssTransformOp): String = when (op) {
        is CssTransformOp.Translate -> "translate(${serializeLength(op.x)}, ${serializeLength(op.y)})"
        is CssTransformOp.Scale -> "scale(${formatFloat(op.x)}, ${formatFloat(op.y)})"
        is CssTransformOp.Rotate -> "rotate(${serializeLength(op.angle)})"
        is CssTransformOp.Skew -> if (op.y.isZero) {
            "skew(${serializeLength(op.x)})"
        } else {
            "skew(${serializeLength(op.x)}, ${serializeLength(op.y)})"
        }
        is CssTransformOp.Matrix -> "matrix(${formatFloat(op.a)}, ${formatFloat(op.b)}, ${formatFloat(op.c)}, ${formatFloat(op.d)}, ${formatFloat(op.e)}, ${formatFloat(op.f)})"
    }

    fun serializeTransform(transform: CssTransform): String {
        if (transform.operations.isEmpty()) return "none"
        return transform.operations.joinToString(" ") { serializeTransformOp(it) }
    }

    fun serializeFilter(filter: CssFilter): String {
        if (filter.isNone) return "none"
        val ops = buildList {
            filter.blur?.let { add("blur(${serializeLength(it)})") }
            filter.brightness?.let { add("brightness(${formatFloat(it)})") }
            filter.contrast?.let { add("contrast(${formatFloat(it)})") }
            filter.grayscale?.let { add("grayscale(${formatFloat(it)})") }
            filter.hueRotate?.let { add("hue-rotate(${serializeLength(it)})") }
            filter.invert?.let { add("invert(${formatFloat(it)})") }
            filter.opacity?.let { add("opacity(${formatFloat(it)})") }
            filter.saturate?.let { add("saturate(${formatFloat(it)})") }
            filter.sepia?.let { add("sepia(${formatFloat(it)})") }
            filter.dropShadow?.let { add("drop-shadow(${serializeShadow(it)})") }
        }
        return if (ops.isEmpty()) "none" else ops.joinToString(" ")
    }

    fun serializeTimingFunction(timing: CssTimingFunction): String = when {
        timing.isLinear || timing == CssTimingFunction.LINEAR -> "linear"
        timing == CssTimingFunction.EASE -> "ease"
        timing == CssTimingFunction.EASE_IN -> "ease-in"
        timing == CssTimingFunction.EASE_OUT -> "ease-out"
        timing == CssTimingFunction.EASE_IN_OUT -> "ease-in-out"
        else -> "cubic-bezier(${formatFloat(timing.x1)}, ${formatFloat(timing.y1)}, ${formatFloat(timing.x2)}, ${formatFloat(timing.y2)})"
    }

    fun serializeTransitionProperty(property: CssTransitionProperty): String = when (property) {
        is CssTransitionProperty.All -> "all"
        is CssTransitionProperty.None -> "none"
        is CssTransitionProperty.Property -> property.property.cssName
    }

    fun serializeTransitionSpec(spec: CssTransitionSpec): String = buildList {
        add(serializeTransitionProperty(spec.property))
        add(serializeLength(spec.duration))
        add(serializeTimingFunction(spec.timingFunction))
        if (!spec.delay.isZero) {
            add(serializeLength(spec.delay))
        }
    }.joinToString(" ")

    fun serializeTransitionList(specs: List<CssTransitionSpec>): String =
        if (specs.isEmpty()) "none" else specs.joinToString(", ") { serializeTransitionSpec(it) }

    fun serializeIterationCount(count: CssIterationCount): String = when (count) {
        is CssIterationCount.Infinite -> "infinite"
        is CssIterationCount.Finite -> formatFloat(count.count)
    }

    fun serializeAnimationSpec(spec: CssAnimationSpec): String = buildList {
        add(spec.name)
        add(serializeLength(spec.duration))
        add(serializeTimingFunction(spec.timingFunction))
        if (!spec.delay.isZero) {
            add(serializeLength(spec.delay))
        }
        if (spec.iterationCount != CssIterationCount.ONCE) {
            add(serializeIterationCount(spec.iterationCount))
        }
        if (spec.direction != CssAnimationDirection.NORMAL) {
            add(spec.direction.cssValue)
        }
        if (spec.fillMode != CssAnimationFillMode.NONE) {
            add(spec.fillMode.cssValue)
        }
        if (spec.playState != CssAnimationPlayState.RUNNING) {
            add(spec.playState.cssValue)
        }
    }.joinToString(" ")

    fun serializeAnimationList(specs: List<CssAnimationSpec>): String =
        if (specs.isEmpty()) "none" else specs.joinToString(", ") { serializeAnimationSpec(it) }

    fun serializeGridRepeatCount(count: CssGridRepeatCount): String = when (count) {
        is CssGridRepeatCount.Fixed -> count.count.toString()
        is CssGridRepeatCount.AutoFill -> "auto-fill"
        is CssGridRepeatCount.AutoFit -> "auto-fit"
    }

    fun serializeGridTrackSize(track: CssGridTrackSize): String = when (track) {
        is CssGridTrackSize.Fixed -> serializeLength(track.length)
        is CssGridTrackSize.MinMax -> "minmax(${serializeLength(track.min)}, ${serializeLength(track.max)})"
        is CssGridTrackSize.FitContent -> "fit-content(${serializeLength(track.limit)})"
        is CssGridTrackSize.Repeat -> {
            val inner = track.tracks.joinToString(" ") { serializeGridTrackSize(it) }
            "repeat(${serializeGridRepeatCount(track.count)}, $inner)"
        }
    }

    fun serializeGridTrackList(list: CssGridTrackList): String {
        if (list.isNone || list.tracks.isEmpty()) return "none"
        return list.tracks.joinToString(" ") { serializeGridTrackSize(it) }
    }

    fun serializeGridTemplateAreas(areas: CssGridTemplateAreas): String {
        if (areas.isNone || areas.rows.isEmpty()) return "none"
        return areas.rows.joinToString(" ") { row ->
            "\"${row.joinToString(" ") { it ?: "." }}\""
        }
    }

    fun serializeGridLine(line: CssGridLine): String = when (line) {
        is CssGridLine.Auto -> "auto"
        is CssGridLine.Index -> line.line.toString()
        is CssGridLine.Span -> buildList {
            add("span")
            if (line.count != 1 || line.name == null) {
                add(line.count.toString())
            }
            if (line.name != null) {
                add(line.name!!)
            }
        }.joinToString(" ")
        is CssGridLine.Named -> if (line.index != null) "${line.name} ${line.index}" else line.name
    }

    fun serializeGridPlacement(placement: CssGridPlacement): String =
        if (placement.end != null) {
            "${serializeGridLine(placement.start)} / ${serializeGridLine(placement.end!!)}"
        } else {
            serializeGridLine(placement.start)
        }

    fun serializeGridArea(area: CssGridArea): String = when (area) {
        is CssGridArea.Named -> area.name
        is CssGridArea.Lines -> listOfNotNull(
            area.rowStart,
            area.columnStart,
            area.rowEnd,
            area.columnEnd
        ).joinToString(" / ") { serializeGridLine(it) }
    }

    fun serializeBackgroundImage(bg: CssBackgroundImage): String? {
        if (bg.isNone) return "none"
        if (bg.layers.isNotEmpty()) {
            val serialized = bg.layers.mapNotNull(::serializeBackgroundImage)
            return serialized.takeIf { it.isNotEmpty() }?.joinToString(", ")
        }
        bg.gradient?.let { return serializeGradient(it) }
        val url = bg.urlOrPath?.trim()
        if (!url.isNullOrEmpty()) {
            val resolved = if (url.startsWith("res://", ignoreCase = true)) {
                com.nexustools.genericui.res.Resources.activeTable.findResourceId(url)
                    ?.let { WebResourceResolverImpl.resolveResourceUrl(it).trim() }
                    ?: WebBrowserDomBridge.getPreloadedImageUrl(url)
                    ?: WebBrowserDomBridge.getPreloadedResourceUrl(url)
                    ?: WebBrowserDomBridge.getPreloadedResourceDataUrl(url)
                    ?: url
            } else {
                url
            }
            return if (resolved.startsWith("url(", ignoreCase = true)) resolved else "url(\"$resolved\")"
        }
        bg.resourceId?.let { resId ->
            val resolved = WebResourceResolverImpl.resolveResourceUrl(resId).trim()
            if (resolved.isNotEmpty()) {
                return if (resolved.startsWith("url(", ignoreCase = true)) resolved else "url(\"$resolved\")"
            }
        }
        bg.imageBuffer?.toDataUrl("image/png")?.let { dataUrl ->
            return "url(\"$dataUrl\")"
        }
        return null
    }

    fun serializeBackgroundPosition(pos: CssBackgroundPosition): String {
        val ox = pos.offsetX
        val oy = pos.offsetY
        if (ox == null && oy == null) {
            return "${pos.horizontalEdge.cssValue} ${pos.verticalEdge.cssValue}"
        }
        if (pos.horizontalEdge == com.nexustools.genericui.enums.css.CssPositionEdge.LEFT &&
            pos.verticalEdge == com.nexustools.genericui.enums.css.CssPositionEdge.TOP &&
            ox != null && oy != null
        ) {
            return "${serializeLength(ox)} ${serializeLength(oy)}"
        }
        val hPart = if (ox != null) "${pos.horizontalEdge.cssValue} ${serializeLength(ox)}" else pos.horizontalEdge.cssValue
        val vPart = if (oy != null) "${pos.verticalEdge.cssValue} ${serializeLength(oy)}" else pos.verticalEdge.cssValue
        return "$hPart $vPart"
    }

    fun serializeBackgroundSize(size: CssBackgroundSize): String {
        size.keyword?.let { return it.cssValue }
        return listOfNotNull(
            size.width?.let(::serializeLength),
            size.height?.let(::serializeLength)
        ).joinToString(" ").ifEmpty { "auto" }
    }

    fun serializeFontFamily(font: CssFontFamily): String? {
        val primary = when {
            font.resourceId != null -> font.resolvedPrimaryName()
            !font.familyName.isNullOrBlank() -> font.familyName!!.trim()
            font.genericFamily != null -> font.genericFamily!!.cssValue
            else -> null
        }
        val tokens = buildList {
            if (!primary.isNullOrBlank()) {
                val formatted = if (font.genericFamily != null && font.resourceId == null && font.familyName.isNullOrBlank()) {
                    primary
                } else if (' ' in primary && !primary.startsWith("\"") && !primary.startsWith("'")) {
                    "\"$primary\""
                } else {
                    primary
                }
                add(formatted)
            }
            for (fb in font.fallbacks) {
                add(fb.cssValue)
            }
        }
        return tokens.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    fun serializeAspectRatio(ratio: CssAspectRatio): String = when {
        ratio.isAuto -> "auto"
        ratio.heightRatio == 1f -> formatFloat(ratio.widthRatio)
        else -> "${formatFloat(ratio.widthRatio)} / ${formatFloat(ratio.heightRatio)}"
    }

    fun serializeCursor(cursor: CssCursorValue): String = when (cursor) {
        is CssCursor -> cursor.cssValue
        is CssCustomCursor -> {
            val url = when {
                !cursor.urlOrPath.isNullOrBlank() -> {
                    val rawUrl = cursor.urlOrPath!!.trim()
                    if (rawUrl.startsWith("res://", ignoreCase = true)) {
                        com.nexustools.genericui.res.Resources.activeTable.findResourceId(rawUrl)
                            ?.let { WebResourceResolverImpl.resolveResourceUrl(it).trim() }
                            ?: WebBrowserDomBridge.getPreloadedImageUrl(rawUrl)
                            ?: WebBrowserDomBridge.getPreloadedResourceUrl(rawUrl)
                            ?: WebBrowserDomBridge.getPreloadedResourceDataUrl(rawUrl)
                            ?: rawUrl
                    } else {
                        rawUrl
                    }
                }
                cursor.resourceId != null -> WebResourceResolverImpl.resolveResourceUrl(cursor.resourceId!!).trim()
                !cursor.svgMarkup.isNullOrBlank() -> DataUrlCodec.encodeUtf8Text(cursor.svgMarkup!!, "image/svg+xml")
                cursor.imageBuffer != null -> cursor.imageBuffer!!.toDataUrl("image/png").orEmpty()
                else -> ""
            }
            if (url.isNotEmpty()) {
                "url('$url') ${cursor.hotspotX} ${cursor.hotspotY}, ${cursor.fallback.cssValue}"
            } else {
                cursor.fallback.cssValue
            }
        }
        else -> "auto"
    }

    fun serializeContentValue(content: CssContentValue): String = when (content) {
        is CssContentValue.Normal -> "normal"
        is CssContentValue.None -> "none"
        is CssContentValue.Text -> "\"${content.text.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        is CssContentValue.Attr -> "attr(${content.attributeName})"
        is CssContentValue.Counter -> if (content.style != null) {
            "counter(${content.counterName}, ${content.style!!.cssValue})"
        } else {
            "counter(${content.counterName})"
        }
    }

    fun serializeCustomPropertyValue(value: CssCustomPropertyValue): String = when (value) {
        is CssCustomPropertyValue.Color -> serializeColor(value.color)
        is CssCustomPropertyValue.Number -> serializeLength(value.length)
        is CssCustomPropertyValue.GradientVal -> serializeGradient(value.gradient)
        is CssCustomPropertyValue.FontFamily -> serializeFontFamily(value.fontFamily).orEmpty()
        is CssCustomPropertyValue.Shadow -> serializeShadowList(value.shadow)
        is CssCustomPropertyValue.RawTokens -> value.raw
    }

    fun serializeTextAlign(align: TextAlignment): String = when (align) {
        TextAlignment.START -> "start"
        TextAlignment.CENTER -> "center"
        TextAlignment.END -> "end"
        TextAlignment.JUSTIFY -> "justify"
    }

    fun serializeTextTransform(transform: TextTransform): String = when (transform) {
        TextTransform.NONE -> "none"
        TextTransform.LOWERCASE -> "lowercase"
        TextTransform.UPPERCASE -> "uppercase"
        TextTransform.CAPITALIZE -> "capitalize"
    }

    fun serializeTextOverflow(overflow: TextOverflow): String = when (overflow) {
        TextOverflow.ELLIPSIS -> "ellipsis"
        TextOverflow.NOWRAP, TextOverflow.WRAP -> "clip"
    }

    fun serializeFlexDirection(direction: FlexDirection): String = when (direction) {
        FlexDirection.ROW -> "row"
        FlexDirection.ROW_REVERSE -> "row-reverse"
        FlexDirection.COLUMN -> "column"
        FlexDirection.COLUMN_REVERSE -> "column-reverse"
    }

    fun serializeFlexWrap(wrap: FlexWrap): String = when (wrap) {
        FlexWrap.NOWRAP -> "nowrap"
        FlexWrap.WRAP -> "wrap"
        FlexWrap.WRAP_REVERSE -> "wrap-reverse"
    }

    fun serializeJustifyContent(justify: JustifyContent): String = when (justify) {
        JustifyContent.START -> "flex-start"
        JustifyContent.END -> "flex-end"
        JustifyContent.CENTER -> "center"
        JustifyContent.BETWEEN -> "space-between"
        JustifyContent.AROUND -> "space-around"
        JustifyContent.EVENLY -> "space-evenly"
    }

    fun serializeAlignItems(align: AlignItems): String = when (align) {
        AlignItems.START -> "flex-start"
        AlignItems.END -> "flex-end"
        AlignItems.CENTER -> "center"
        AlignItems.BASELINE -> "baseline"
        AlignItems.STRETCH -> "stretch"
    }

    fun serializeAlignSelf(align: AlignSelf): String = when (align) {
        AlignSelf.AUTO -> "auto"
        AlignSelf.START -> "flex-start"
        AlignSelf.END -> "flex-end"
        AlignSelf.CENTER -> "center"
        AlignSelf.BASELINE -> "baseline"
        AlignSelf.STRETCH -> "stretch"
    }

    fun serializeOverflow(overflow: OverflowBehavior): String = when (overflow) {
        OverflowBehavior.AUTO -> "auto"
        OverflowBehavior.HIDDEN -> "hidden"
        OverflowBehavior.VISIBLE -> "visible"
        OverflowBehavior.SCROLL -> "scroll"
        OverflowBehavior.CLIP -> "clip"
    }

    fun serializeObjectFit(fit: ObjectFit): String = when (fit) {
        ObjectFit.CONTAIN -> "contain"
        ObjectFit.COVER -> "cover"
        ObjectFit.FILL -> "fill"
        ObjectFit.SCALE_DOWN -> "scale-down"
        ObjectFit.NONE -> "none"
    }

    fun serializeDisplay(display: CssDisplay): String = display.cssValue
    fun serializeVisibility(visibility: CssVisibility): String = visibility.cssValue
    fun serializePosition(position: CssPosition): String = position.cssValue
    fun serializeBoxSizing(boxSizing: CssBoxSizing): String = boxSizing.cssValue
    fun serializeFloat(floatSide: CssFloat): String = floatSide.cssValue
    fun serializeClear(clearSide: CssClear): String = clearSide.cssValue
    fun serializeBorderStyle(borderStyle: CssBorderStyle): String = borderStyle.cssValue
    fun serializeFontStyle(fontStyle: CssFontStyle): String = fontStyle.cssValue
    fun serializeTextDecoration(decoration: CssTextDecoration): String = decoration.cssValue
    fun serializeWhiteSpace(whiteSpace: CssWhiteSpace): String = whiteSpace.cssValue
    fun serializeWordBreak(wordBreak: CssWordBreak): String = wordBreak.cssValue
    fun serializeVerticalAlign(verticalAlign: CssVerticalAlign): String = verticalAlign.cssValue
    fun serializeAlignContent(alignContent: CssAlignContent): String = alignContent.cssValue
    fun serializePointerEvents(pointerEvents: CssPointerEvents): String = pointerEvents.cssValue
    fun serializeUserSelect(userSelect: CssUserSelect): String = userSelect.cssValue
    fun serializeBackgroundRepeat(repeat: CssBackgroundRepeat): String = repeat.cssValue
    fun serializeBackgroundAttachment(attachment: CssBackgroundAttachment): String = attachment.cssValue
    fun serializeBackgroundClip(clip: CssBackgroundClip): String = clip.cssValue
    fun serializeBackgroundOrigin(origin: CssBackgroundOrigin): String = origin.cssValue
    fun serializeGridAutoFlow(flow: CssGridAutoFlow): String = flow.cssValue
    fun serializeJustifyItems(justify: CssJustifyItems): String = justify.cssValue
    fun serializeJustifySelf(justify: CssJustifySelf): String = justify.cssValue
    fun serializeListStyleType(listStyle: CssListStyleType): String = listStyle.cssValue
    fun serializeBorderCollapse(collapse: CssBorderCollapse): String = collapse.cssValue
    fun serializeAnimationDirection(dir: CssAnimationDirection): String = dir.cssValue
    fun serializeAnimationFillMode(fill: CssAnimationFillMode): String = fill.cssValue
    fun serializeAnimationPlayState(state: CssAnimationPlayState): String = state.cssValue
}
