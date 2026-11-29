package com.nexustools.genericui.web.style

import com.nexustools.genericui.enums.css.CssPointerEvents
import com.nexustools.genericui.style.bootstrap.ComponentBootstrap
import com.nexustools.genericui.style.css.ComponentStyle
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.CssProperty

/**
 * Translates strongly-typed [ComponentStyle], [ComputedStyle], and [ComponentBootstrap] models
 * into standard W3C CSS inline declarations (`style="..."`) and Bootstrap 5 CSS class sets for `:web`
 * exclusively via [WebCssValueSerializer].
 */
object WebCssStyleTranslator {

    /**
     * Translates all strongly-typed properties on [componentStyle] (and fallback properties on [style])
     * into a map of `cssPropertyName -> (cssValueString to isImportant)`.
     */
    fun toInlineCssDeclarations(
        style: ComputedStyle,
        componentStyle: ComponentStyle
    ): Map<String, Pair<String, Boolean>> {
        val out = linkedMapOf<String, Pair<String, Boolean>>()

        if (!componentStyle.isEmpty()) {
            for (prop in CssProperty.entries) {
                val cssValue = getComponentStylePropertyCssString(componentStyle, style, prop)
                if (cssValue != null) {
                    val isImp = componentStyle.isImportant(prop) || style.isImportant(prop)
                    out[prop.cssName] = cssValue to isImp
                }
            }
            for ((customKey, customVal) in componentStyle.customProperties) {
                out[customKey] = WebCssValueSerializer.serializeCustomPropertyValue(customVal) to false
            }
        }

        if (style != ComputedStyle.EMPTY) {
            appendComputedStyleFallbacks(style, componentStyle, out)
        }

        return out
    }

    /**
     * Translates all strongly-typed properties on [componentStyle] into a map of
     * `cssPropertyName -> (cssValueString to isImportant)`.
     */
    fun toInlineCssDeclarations(componentStyle: ComponentStyle): Map<String, Pair<String, Boolean>> =
        toInlineCssDeclarations(ComputedStyle.EMPTY, componentStyle)

    /**
     * Formats [style] and [componentStyle] as a standard inline CSS string (`prop: value [!important]; ...`).
     */
    fun toInlineCssString(style: ComputedStyle, componentStyle: ComponentStyle): String =
        toInlineCssDeclarations(style, componentStyle).entries.joinToString("; ") { (prop, pair) ->
            val (value, isImp) = pair
            if (isImp) "$prop: $value !important" else "$prop: $value"
        }

    /**
     * Formats [componentStyle] as a standard inline CSS string (`prop: value [!important]; ...`).
     */
    fun toInlineCssString(componentStyle: ComponentStyle): String =
        toInlineCssString(ComputedStyle.EMPTY, componentStyle)

    /**
     * Translates [bootstrap] into its canonical set of Bootstrap 5 CSS class tokens.
     */
    fun toBootstrapClassSet(bootstrap: ComponentBootstrap): Set<String> =
        bootstrap.toEnumClassSet()

    /**
     * Translates [bootstrap] into its canonical set of Bootstrap 5 CSS class tokens using [componentPrefix].
     */
    fun toBootstrapClassSet(bootstrap: ComponentBootstrap, componentPrefix: String): Set<String> =
        bootstrap.toEnumClassSet(componentPrefix)

    private fun getComponentStylePropertyCssString(
        componentStyle: ComponentStyle,
        style: ComputedStyle,
        prop: CssProperty
    ): String? = when (prop) {
        CssProperty.BACKGROUND -> if (componentStyle.hasProperty(CssProperty.BACKGROUND)) {
            componentStyle.backgroundImage?.let(WebCssValueSerializer::serializeBackgroundImage)
                ?: componentStyle.backgroundColor?.let(WebCssValueSerializer::serializeColor)
        } else null
        CssProperty.BACKGROUND_COLOR -> componentStyle.backgroundColor?.let(WebCssValueSerializer::serializeColor)
        CssProperty.BACKGROUND_IMAGE -> componentStyle.backgroundImage?.let(WebCssValueSerializer::serializeBackgroundImage)
        CssProperty.BACKGROUND_SIZE -> componentStyle.backgroundSize?.let(WebCssValueSerializer::serializeBackgroundSize)
        CssProperty.BACKGROUND_POSITION -> componentStyle.backgroundPosition?.let(WebCssValueSerializer::serializeBackgroundPosition)
        CssProperty.BACKGROUND_REPEAT -> componentStyle.backgroundRepeat?.let(WebCssValueSerializer::serializeBackgroundRepeat)
        CssProperty.BACKGROUND_ATTACHMENT -> componentStyle.backgroundAttachment?.let(WebCssValueSerializer::serializeBackgroundAttachment)
        CssProperty.BACKGROUND_CLIP -> componentStyle.backgroundClip?.let(WebCssValueSerializer::serializeBackgroundClip)
        CssProperty.BACKGROUND_ORIGIN -> componentStyle.backgroundOrigin?.let(WebCssValueSerializer::serializeBackgroundOrigin)
        CssProperty.COLOR -> componentStyle.color?.let(WebCssValueSerializer::serializeColor)
        CssProperty.ACCENT_COLOR -> componentStyle.accentColor?.let(WebCssValueSerializer::serializeColor)
        CssProperty.OPACITY -> componentStyle.opacity?.let(WebCssValueSerializer::formatFloat)
        CssProperty.DISPLAY -> componentStyle.display?.let(WebCssValueSerializer::serializeDisplay)
        CssProperty.VISIBILITY -> componentStyle.visibility?.let(WebCssValueSerializer::serializeVisibility)
        CssProperty.POSITION -> componentStyle.position?.let(WebCssValueSerializer::serializePosition)
        CssProperty.TOP -> componentStyle.top?.let(WebCssValueSerializer::serializeLength)
        CssProperty.RIGHT -> componentStyle.right?.let(WebCssValueSerializer::serializeLength)
        CssProperty.BOTTOM -> componentStyle.bottom?.let(WebCssValueSerializer::serializeLength)
        CssProperty.LEFT -> componentStyle.left?.let(WebCssValueSerializer::serializeLength)
        CssProperty.WIDTH -> componentStyle.width?.let(WebCssValueSerializer::serializeLength)
        CssProperty.HEIGHT -> componentStyle.height?.let(WebCssValueSerializer::serializeLength)
        CssProperty.MIN_WIDTH -> componentStyle.minWidth?.let(WebCssValueSerializer::serializeLength)
        CssProperty.MIN_HEIGHT -> componentStyle.minHeight?.let(WebCssValueSerializer::serializeLength)
        CssProperty.MAX_WIDTH -> componentStyle.maxWidth?.let(WebCssValueSerializer::serializeLength)
        CssProperty.MAX_HEIGHT -> componentStyle.maxHeight?.let(WebCssValueSerializer::serializeLength)
        CssProperty.MARGIN -> componentStyle.margin?.let(WebCssValueSerializer::serializeEdgeLengths)
        CssProperty.MARGIN_TOP -> componentStyle.marginTop?.let(WebCssValueSerializer::serializeLength)
        CssProperty.MARGIN_RIGHT -> componentStyle.marginRight?.let(WebCssValueSerializer::serializeLength)
        CssProperty.MARGIN_BOTTOM -> componentStyle.marginBottom?.let(WebCssValueSerializer::serializeLength)
        CssProperty.MARGIN_LEFT -> componentStyle.marginLeft?.let(WebCssValueSerializer::serializeLength)
        CssProperty.PADDING -> componentStyle.padding?.let(WebCssValueSerializer::serializeEdgeLengths)
        CssProperty.PADDING_TOP -> componentStyle.paddingTop?.let(WebCssValueSerializer::serializeLength)
        CssProperty.PADDING_RIGHT -> componentStyle.paddingRight?.let(WebCssValueSerializer::serializeLength)
        CssProperty.PADDING_BOTTOM -> componentStyle.paddingBottom?.let(WebCssValueSerializer::serializeLength)
        CssProperty.PADDING_LEFT -> componentStyle.paddingLeft?.let(WebCssValueSerializer::serializeLength)
        CssProperty.BOX_SIZING -> componentStyle.boxSizing?.let(WebCssValueSerializer::serializeBoxSizing)
        CssProperty.FLOAT -> componentStyle.floatSide?.let(WebCssValueSerializer::serializeFloat)
        CssProperty.CLEAR -> componentStyle.clearSide?.let(WebCssValueSerializer::serializeClear)
        CssProperty.BORDER -> if (componentStyle.hasProperty(CssProperty.BORDER)) {
            val w = componentStyle.borderWidth?.let(WebCssValueSerializer::serializeEdgeLengths)
            val s = componentStyle.borderStyle?.let(WebCssValueSerializer::serializeBorderStyle)
            val c = componentStyle.borderColor?.let(WebCssValueSerializer::serializeColor)
            listOfNotNull(w, s, c).takeIf { it.isNotEmpty() }?.joinToString(" ")
        } else null
        CssProperty.BORDER_TOP -> if (componentStyle.hasProperty(CssProperty.BORDER_TOP)) {
            val w = componentStyle.borderTopWidth?.let(WebCssValueSerializer::serializeLength)
            val s = componentStyle.borderTopStyle?.let(WebCssValueSerializer::serializeBorderStyle)
            val c = componentStyle.borderTopColor?.let(WebCssValueSerializer::serializeColor)
            listOfNotNull(w, s, c).takeIf { it.isNotEmpty() }?.joinToString(" ")
        } else null
        CssProperty.BORDER_RIGHT -> if (componentStyle.hasProperty(CssProperty.BORDER_RIGHT)) {
            val w = componentStyle.borderRightWidth?.let(WebCssValueSerializer::serializeLength)
            val s = componentStyle.borderRightStyle?.let(WebCssValueSerializer::serializeBorderStyle)
            val c = componentStyle.borderRightColor?.let(WebCssValueSerializer::serializeColor)
            listOfNotNull(w, s, c).takeIf { it.isNotEmpty() }?.joinToString(" ")
        } else null
        CssProperty.BORDER_BOTTOM -> if (componentStyle.hasProperty(CssProperty.BORDER_BOTTOM)) {
            val w = componentStyle.borderBottomWidth?.let(WebCssValueSerializer::serializeLength)
            val s = componentStyle.borderBottomStyle?.let(WebCssValueSerializer::serializeBorderStyle)
            val c = componentStyle.borderBottomColor?.let(WebCssValueSerializer::serializeColor)
            listOfNotNull(w, s, c).takeIf { it.isNotEmpty() }?.joinToString(" ")
        } else null
        CssProperty.BORDER_LEFT -> if (componentStyle.hasProperty(CssProperty.BORDER_LEFT)) {
            val w = componentStyle.borderLeftWidth?.let(WebCssValueSerializer::serializeLength)
            val s = componentStyle.borderLeftStyle?.let(WebCssValueSerializer::serializeBorderStyle)
            val c = componentStyle.borderLeftColor?.let(WebCssValueSerializer::serializeColor)
            listOfNotNull(w, s, c).takeIf { it.isNotEmpty() }?.joinToString(" ")
        } else null
        CssProperty.BORDER_WIDTH -> componentStyle.borderWidth?.let(WebCssValueSerializer::serializeEdgeLengths)
        CssProperty.BORDER_TOP_WIDTH -> componentStyle.borderTopWidth?.let(WebCssValueSerializer::serializeLength)
        CssProperty.BORDER_RIGHT_WIDTH -> componentStyle.borderRightWidth?.let(WebCssValueSerializer::serializeLength)
        CssProperty.BORDER_BOTTOM_WIDTH -> componentStyle.borderBottomWidth?.let(WebCssValueSerializer::serializeLength)
        CssProperty.BORDER_LEFT_WIDTH -> componentStyle.borderLeftWidth?.let(WebCssValueSerializer::serializeLength)
        CssProperty.BORDER_STYLE -> componentStyle.borderStyle?.let(WebCssValueSerializer::serializeBorderStyle)
        CssProperty.BORDER_TOP_STYLE -> componentStyle.borderTopStyle?.let(WebCssValueSerializer::serializeBorderStyle)
        CssProperty.BORDER_RIGHT_STYLE -> componentStyle.borderRightStyle?.let(WebCssValueSerializer::serializeBorderStyle)
        CssProperty.BORDER_BOTTOM_STYLE -> componentStyle.borderBottomStyle?.let(WebCssValueSerializer::serializeBorderStyle)
        CssProperty.BORDER_LEFT_STYLE -> componentStyle.borderLeftStyle?.let(WebCssValueSerializer::serializeBorderStyle)
        CssProperty.BORDER_COLOR -> componentStyle.borderColor?.let(WebCssValueSerializer::serializeColor)
        CssProperty.BORDER_TOP_COLOR -> componentStyle.borderTopColor?.let(WebCssValueSerializer::serializeColor)
        CssProperty.BORDER_RIGHT_COLOR -> componentStyle.borderRightColor?.let(WebCssValueSerializer::serializeColor)
        CssProperty.BORDER_BOTTOM_COLOR -> componentStyle.borderBottomColor?.let(WebCssValueSerializer::serializeColor)
        CssProperty.BORDER_LEFT_COLOR -> componentStyle.borderLeftColor?.let(WebCssValueSerializer::serializeColor)
        CssProperty.BORDER_RADIUS -> componentStyle.borderRadius?.let(WebCssValueSerializer::serializeCornerRadii)
        CssProperty.OUTLINE -> if (componentStyle.hasProperty(CssProperty.OUTLINE)) {
            val w = (componentStyle.outlineWidth ?: componentStyle.focusRingWidth ?: style.outlineWidth ?: style.focusRingWidth)
                ?.let(WebCssValueSerializer::serializeLength)
            val s = (componentStyle.outlineStyle ?: style.outlineStyle)?.let(WebCssValueSerializer::serializeBorderStyle)
            val c = (componentStyle.outlineColor ?: componentStyle.focusRingColor ?: style.outlineColor ?: style.focusRingColor)
                ?.let(WebCssValueSerializer::serializeColor)
            listOfNotNull(w, s, c).takeIf { it.isNotEmpty() }?.joinToString(" ")
        } else null
        CssProperty.OUTLINE_WIDTH -> (componentStyle.outlineWidth ?: componentStyle.focusRingWidth ?: style.outlineWidth ?: style.focusRingWidth)
            ?.let(WebCssValueSerializer::serializeLength)
        CssProperty.OUTLINE_STYLE -> (componentStyle.outlineStyle ?: style.outlineStyle)
            ?.let(WebCssValueSerializer::serializeBorderStyle)
        CssProperty.OUTLINE_COLOR -> (componentStyle.outlineColor ?: componentStyle.focusRingColor ?: style.outlineColor ?: style.focusRingColor)
            ?.let(WebCssValueSerializer::serializeColor)
        CssProperty.OUTLINE_OFFSET -> (componentStyle.outlineOffset ?: style.outlineOffset)
            ?.let(WebCssValueSerializer::serializeLength)
        CssProperty.BOX_SHADOW -> componentStyle.boxShadow?.let(WebCssValueSerializer::serializeShadowList)
        CssProperty.TEXT_SHADOW -> componentStyle.textShadow?.let(WebCssValueSerializer::serializeShadowList)
        CssProperty.FONT_FAMILY -> componentStyle.fontFamily?.let(WebCssValueSerializer::serializeFontFamily)
        CssProperty.FONT_SIZE -> componentStyle.fontSize?.let(WebCssValueSerializer::serializeLength)
        CssProperty.FONT_WEIGHT -> (componentStyle.fontWeightNumeric ?: componentStyle.fontWeight?.numericWeight)?.toString()
        CssProperty.FONT_STYLE -> componentStyle.fontStyle?.let(WebCssValueSerializer::serializeFontStyle)
        CssProperty.LINE_HEIGHT -> componentStyle.lineHeight?.let(WebCssValueSerializer::serializeLength)
        CssProperty.LETTER_SPACING -> componentStyle.letterSpacing?.let(WebCssValueSerializer::serializeLength)
        CssProperty.TEXT_ALIGN -> componentStyle.textAlign?.let(WebCssValueSerializer::serializeTextAlign)
        CssProperty.TEXT_DECORATION -> componentStyle.textDecoration?.let(WebCssValueSerializer::serializeTextDecoration)
        CssProperty.TEXT_TRANSFORM -> componentStyle.textTransform?.let(WebCssValueSerializer::serializeTextTransform)
        CssProperty.TEXT_OVERFLOW -> componentStyle.textOverflow?.let(WebCssValueSerializer::serializeTextOverflow)
        CssProperty.WHITE_SPACE -> componentStyle.whiteSpace?.let(WebCssValueSerializer::serializeWhiteSpace)
        CssProperty.WORD_BREAK -> componentStyle.wordBreak?.let(WebCssValueSerializer::serializeWordBreak)
        CssProperty.VERTICAL_ALIGN -> componentStyle.verticalAlign?.let(WebCssValueSerializer::serializeVerticalAlign)
        CssProperty.TEXT_INDENT -> componentStyle.textIndent?.let(WebCssValueSerializer::serializeLength)
        CssProperty.FLEX_DIRECTION -> componentStyle.flexDirection?.let(WebCssValueSerializer::serializeFlexDirection)
        CssProperty.FLEX_WRAP -> componentStyle.flexWrap?.let(WebCssValueSerializer::serializeFlexWrap)
        CssProperty.JUSTIFY_CONTENT -> componentStyle.justifyContent?.let(WebCssValueSerializer::serializeJustifyContent)
        CssProperty.ALIGN_ITEMS -> componentStyle.alignItems?.let(WebCssValueSerializer::serializeAlignItems)
        CssProperty.ALIGN_SELF -> componentStyle.alignSelf?.let(WebCssValueSerializer::serializeAlignSelf)
        CssProperty.ALIGN_CONTENT -> componentStyle.alignContent?.let(WebCssValueSerializer::serializeAlignContent)
        CssProperty.FLEX_GROW -> componentStyle.flexGrow?.let(WebCssValueSerializer::formatFloat)
        CssProperty.FLEX_SHRINK -> componentStyle.flexShrink?.let(WebCssValueSerializer::formatFloat)
        CssProperty.FLEX_BASIS -> componentStyle.flexBasis?.let(WebCssValueSerializer::serializeLength)
        CssProperty.ORDER -> (componentStyle.order ?: style.order)?.toString()
        CssProperty.GAP -> componentStyle.gap?.let(WebCssValueSerializer::serializeLength)
        CssProperty.ROW_GAP -> componentStyle.rowGap?.let(WebCssValueSerializer::serializeLength)
        CssProperty.COLUMN_GAP -> componentStyle.columnGap?.let(WebCssValueSerializer::serializeLength)
        CssProperty.GRID_TEMPLATE_COLUMNS -> componentStyle.gridTemplateColumns?.let(WebCssValueSerializer::serializeGridTrackList)
        CssProperty.GRID_TEMPLATE_ROWS -> componentStyle.gridTemplateRows?.let(WebCssValueSerializer::serializeGridTrackList)
        CssProperty.GRID_TEMPLATE_AREAS -> componentStyle.gridTemplateAreas?.let(WebCssValueSerializer::serializeGridTemplateAreas)
        CssProperty.GRID_AREA -> componentStyle.gridArea?.let(WebCssValueSerializer::serializeGridArea)
        CssProperty.GRID_COLUMN -> componentStyle.gridColumn?.let(WebCssValueSerializer::serializeGridPlacement)
        CssProperty.GRID_COLUMN_START -> componentStyle.gridColumnStart?.let(WebCssValueSerializer::serializeGridLine)
        CssProperty.GRID_COLUMN_END -> componentStyle.gridColumnEnd?.let(WebCssValueSerializer::serializeGridLine)
        CssProperty.GRID_ROW -> componentStyle.gridRow?.let(WebCssValueSerializer::serializeGridPlacement)
        CssProperty.GRID_ROW_START -> componentStyle.gridRowStart?.let(WebCssValueSerializer::serializeGridLine)
        CssProperty.GRID_ROW_END -> componentStyle.gridRowEnd?.let(WebCssValueSerializer::serializeGridLine)
        CssProperty.GRID_AUTO_FLOW -> componentStyle.gridAutoFlow?.let(WebCssValueSerializer::serializeGridAutoFlow)
        CssProperty.GRID_AUTO_ROWS -> componentStyle.gridAutoRows?.let(WebCssValueSerializer::serializeGridTrackList)
        CssProperty.GRID_AUTO_COLUMNS -> componentStyle.gridAutoColumns?.let(WebCssValueSerializer::serializeGridTrackList)
        CssProperty.JUSTIFY_ITEMS -> componentStyle.justifyItems?.let(WebCssValueSerializer::serializeJustifyItems)
        CssProperty.JUSTIFY_SELF -> componentStyle.justifySelf?.let(WebCssValueSerializer::serializeJustifySelf)
        CssProperty.OVERFLOW -> componentStyle.overflow?.let(WebCssValueSerializer::serializeOverflow)
        CssProperty.OVERFLOW_X -> componentStyle.overflowX?.let(WebCssValueSerializer::serializeOverflow)
        CssProperty.OVERFLOW_Y -> componentStyle.overflowY?.let(WebCssValueSerializer::serializeOverflow)
        CssProperty.CURSOR -> componentStyle.cursor?.let(WebCssValueSerializer::serializeCursor)
        CssProperty.POINTER_EVENTS -> componentStyle.pointerEvents?.let(WebCssValueSerializer::serializePointerEvents)
        CssProperty.USER_SELECT -> componentStyle.userSelect?.let(WebCssValueSerializer::serializeUserSelect)
        CssProperty.OBJECT_FIT -> componentStyle.objectFit?.let(WebCssValueSerializer::serializeObjectFit)
        CssProperty.ASPECT_RATIO -> componentStyle.aspectRatio?.let(WebCssValueSerializer::serializeAspectRatio)
        CssProperty.Z_INDEX -> componentStyle.zIndex?.toString()
        CssProperty.TRANSFORM -> componentStyle.transform?.let(WebCssValueSerializer::serializeTransform)
        CssProperty.TRANSFORM_ORIGIN -> componentStyle.transformOrigin?.let(WebCssValueSerializer::serializeBackgroundPosition)
        CssProperty.TRANSITION -> componentStyle.transitions?.takeIf { it.isNotEmpty() }
            ?.let(WebCssValueSerializer::serializeTransitionList)
        CssProperty.TRANSITION_PROPERTY -> componentStyle.transitionProperties?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeTransitionProperty)
        CssProperty.TRANSITION_DURATION -> componentStyle.transitionDurations?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeLength)
        CssProperty.TRANSITION_TIMING_FUNCTION -> componentStyle.transitionTimingFunctions?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeTimingFunction)
        CssProperty.TRANSITION_DELAY -> componentStyle.transitionDelays?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeLength)
        CssProperty.ANIMATION -> componentStyle.animations?.takeIf { it.isNotEmpty() }
            ?.let(WebCssValueSerializer::serializeAnimationList)
        CssProperty.ANIMATION_NAME -> componentStyle.animationNames?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ")
        CssProperty.ANIMATION_DURATION -> componentStyle.animationDurations?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeLength)
        CssProperty.ANIMATION_TIMING_FUNCTION -> componentStyle.animationTimingFunctions?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeTimingFunction)
        CssProperty.ANIMATION_DELAY -> componentStyle.animationDelays?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeLength)
        CssProperty.ANIMATION_ITERATION_COUNT -> componentStyle.animationIterationCounts?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeIterationCount)
        CssProperty.ANIMATION_DIRECTION -> componentStyle.animationDirections?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeAnimationDirection)
        CssProperty.ANIMATION_FILL_MODE -> componentStyle.animationFillModes?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeAnimationFillMode)
        CssProperty.ANIMATION_PLAY_STATE -> componentStyle.animationPlayStates?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ", transform = WebCssValueSerializer::serializeAnimationPlayState)
        CssProperty.FILTER -> componentStyle.filter?.let(WebCssValueSerializer::serializeFilter)
        CssProperty.BACKDROP_FILTER -> componentStyle.backdropFilter?.let(WebCssValueSerializer::serializeFilter)
        CssProperty.LIST_STYLE_TYPE -> componentStyle.listStyleType?.let(WebCssValueSerializer::serializeListStyleType)
        CssProperty.CONTENT -> componentStyle.content?.let(WebCssValueSerializer::serializeContentValue)
        CssProperty.BORDER_COLLAPSE -> componentStyle.borderCollapse?.let(WebCssValueSerializer::serializeBorderCollapse)
        CssProperty.BORDER_SPACING -> componentStyle.borderSpacing?.let(WebCssValueSerializer::serializeLength)
        CssProperty.PLACE_ITEMS,
        CssProperty.PLACE_SELF,
        CssProperty.PLACE_CONTENT -> null
    }

    private fun appendComputedStyleFallbacks(
        style: ComputedStyle,
        componentStyle: ComponentStyle,
        out: MutableMap<String, Pair<String, Boolean>>
    ) {
        fun putIfAbsent(prop: CssProperty, value: String?) {
            if (value != null && prop.cssName !in out) {
                val isImp = componentStyle.isImportant(prop) || style.isImportant(prop)
                out[prop.cssName] = value to isImp
            }
        }

        putIfAbsent(CssProperty.BACKGROUND_COLOR, style.backgroundColor?.let(WebCssValueSerializer::serializeColor))
        putIfAbsent(CssProperty.BACKGROUND_IMAGE, style.backgroundImage?.let(WebCssValueSerializer::serializeBackgroundImage))
        putIfAbsent(CssProperty.BACKGROUND_SIZE, style.backgroundSize?.let(WebCssValueSerializer::serializeBackgroundSize))
        putIfAbsent(CssProperty.BACKGROUND_POSITION, style.backgroundPosition?.let(WebCssValueSerializer::serializeBackgroundPosition))
        putIfAbsent(CssProperty.BACKGROUND_REPEAT, style.backgroundRepeat?.let(WebCssValueSerializer::serializeBackgroundRepeat))
        putIfAbsent(CssProperty.BACKGROUND_ATTACHMENT, style.backgroundAttachment?.let(WebCssValueSerializer::serializeBackgroundAttachment))
        putIfAbsent(CssProperty.BACKGROUND_CLIP, style.backgroundClip?.let(WebCssValueSerializer::serializeBackgroundClip))
        putIfAbsent(CssProperty.BACKGROUND_ORIGIN, style.backgroundOrigin?.let(WebCssValueSerializer::serializeBackgroundOrigin))
        putIfAbsent(CssProperty.COLOR, style.textColor?.let(WebCssValueSerializer::serializeColor))
        putIfAbsent(CssProperty.ACCENT_COLOR, style.accentColor?.let(WebCssValueSerializer::serializeColor))
        if (style.opacity != 1.0f || style.hasProperty(CssProperty.OPACITY)) {
            putIfAbsent(CssProperty.OPACITY, WebCssValueSerializer.formatFloat(style.opacity))
        }
        putIfAbsent(CssProperty.DISPLAY, style.display?.let(WebCssValueSerializer::serializeDisplay))
        putIfAbsent(CssProperty.VISIBILITY, style.visibility?.let(WebCssValueSerializer::serializeVisibility))
        putIfAbsent(CssProperty.POSITION, style.position?.let(WebCssValueSerializer::serializePosition))
        putIfAbsent(CssProperty.TOP, style.top?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.RIGHT, style.right?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.BOTTOM, style.bottom?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.LEFT, style.left?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.WIDTH, style.width?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.HEIGHT, style.height?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.MIN_WIDTH, style.minWidth?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.MIN_HEIGHT, style.minHeight?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.MAX_WIDTH, style.maxWidth?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.MAX_HEIGHT, style.maxHeight?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.MARGIN, style.margin?.let(WebCssValueSerializer::serializeEdgeLengths))
        putIfAbsent(CssProperty.MARGIN_TOP, style.marginTop?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.MARGIN_RIGHT, style.marginRight?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.MARGIN_BOTTOM, style.marginBottom?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.MARGIN_LEFT, style.marginLeft?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.PADDING, style.padding?.let(WebCssValueSerializer::serializeEdgeLengths))
        putIfAbsent(CssProperty.PADDING_TOP, style.paddingTop?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.PADDING_RIGHT, style.paddingRight?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.PADDING_BOTTOM, style.paddingBottom?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.PADDING_LEFT, style.paddingLeft?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.BOX_SIZING, style.boxSizing?.let(WebCssValueSerializer::serializeBoxSizing))
        putIfAbsent(CssProperty.FLOAT, style.floatSide?.let(WebCssValueSerializer::serializeFloat))
        putIfAbsent(CssProperty.CLEAR, style.clearSide?.let(WebCssValueSerializer::serializeClear))
        putIfAbsent(CssProperty.BORDER_WIDTH, style.borderWidth?.let(WebCssValueSerializer::serializeEdgeLengths))
        putIfAbsent(CssProperty.BORDER_TOP_WIDTH, style.borderTopWidth?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.BORDER_RIGHT_WIDTH, style.borderRightWidth?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.BORDER_BOTTOM_WIDTH, style.borderBottomWidth?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.BORDER_LEFT_WIDTH, style.borderLeftWidth?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.BORDER_STYLE, style.borderStyle?.let(WebCssValueSerializer::serializeBorderStyle))
        putIfAbsent(CssProperty.BORDER_TOP_STYLE, style.borderTopStyle?.let(WebCssValueSerializer::serializeBorderStyle))
        putIfAbsent(CssProperty.BORDER_RIGHT_STYLE, style.borderRightStyle?.let(WebCssValueSerializer::serializeBorderStyle))
        putIfAbsent(CssProperty.BORDER_BOTTOM_STYLE, style.borderBottomStyle?.let(WebCssValueSerializer::serializeBorderStyle))
        putIfAbsent(CssProperty.BORDER_LEFT_STYLE, style.borderLeftStyle?.let(WebCssValueSerializer::serializeBorderStyle))
        putIfAbsent(CssProperty.BORDER_COLOR, style.borderColor?.let(WebCssValueSerializer::serializeColor))
        putIfAbsent(CssProperty.BORDER_TOP_COLOR, style.borderTopColor?.let(WebCssValueSerializer::serializeColor))
        putIfAbsent(CssProperty.BORDER_RIGHT_COLOR, style.borderRightColor?.let(WebCssValueSerializer::serializeColor))
        putIfAbsent(CssProperty.BORDER_BOTTOM_COLOR, style.borderBottomColor?.let(WebCssValueSerializer::serializeColor))
        putIfAbsent(CssProperty.BORDER_LEFT_COLOR, style.borderLeftColor?.let(WebCssValueSerializer::serializeColor))
        putIfAbsent(CssProperty.BORDER_RADIUS, style.borderRadius?.let(WebCssValueSerializer::serializeCornerRadii))
        putIfAbsent(CssProperty.OUTLINE_WIDTH, (style.outlineWidth ?: style.focusRingWidth)?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.OUTLINE_STYLE, style.outlineStyle?.let(WebCssValueSerializer::serializeBorderStyle))
        putIfAbsent(CssProperty.OUTLINE_COLOR, (style.outlineColor ?: style.focusRingColor)?.let(WebCssValueSerializer::serializeColor))
        putIfAbsent(CssProperty.OUTLINE_OFFSET, style.outlineOffset?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.BOX_SHADOW, style.boxShadow?.let(WebCssValueSerializer::serializeShadowList))
        putIfAbsent(CssProperty.TEXT_SHADOW, style.textShadow?.let(WebCssValueSerializer::serializeShadowList))
        putIfAbsent(CssProperty.FONT_FAMILY, style.fontFamily?.let(WebCssValueSerializer::serializeFontFamily))
        putIfAbsent(CssProperty.FONT_SIZE, style.fontSize?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.FONT_WEIGHT, (style.fontWeightNumeric ?: style.fontWeight?.numericWeight)?.toString())
        putIfAbsent(CssProperty.FONT_STYLE, style.fontStyle?.let(WebCssValueSerializer::serializeFontStyle))
        putIfAbsent(CssProperty.LINE_HEIGHT, style.lineHeight?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.LETTER_SPACING, style.letterSpacing?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.TEXT_ALIGN, style.textAlign?.let(WebCssValueSerializer::serializeTextAlign))
        putIfAbsent(CssProperty.TEXT_DECORATION, style.textDecoration?.let(WebCssValueSerializer::serializeTextDecoration))
        putIfAbsent(CssProperty.TEXT_TRANSFORM, style.textTransform?.let(WebCssValueSerializer::serializeTextTransform))
        putIfAbsent(CssProperty.TEXT_OVERFLOW, style.textOverflow?.let(WebCssValueSerializer::serializeTextOverflow))
        putIfAbsent(CssProperty.WHITE_SPACE, style.whiteSpace?.let(WebCssValueSerializer::serializeWhiteSpace))
        putIfAbsent(CssProperty.WORD_BREAK, style.wordBreak?.let(WebCssValueSerializer::serializeWordBreak))
        putIfAbsent(CssProperty.VERTICAL_ALIGN, style.verticalAlign?.let(WebCssValueSerializer::serializeVerticalAlign))
        putIfAbsent(CssProperty.TEXT_INDENT, style.textIndent?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.FLEX_DIRECTION, style.flexDirection?.let(WebCssValueSerializer::serializeFlexDirection))
        putIfAbsent(CssProperty.FLEX_WRAP, style.flexWrap?.let(WebCssValueSerializer::serializeFlexWrap))
        putIfAbsent(CssProperty.JUSTIFY_CONTENT, style.justifyContent?.let(WebCssValueSerializer::serializeJustifyContent))
        putIfAbsent(CssProperty.ALIGN_ITEMS, style.alignItems?.let(WebCssValueSerializer::serializeAlignItems))
        putIfAbsent(CssProperty.ALIGN_SELF, style.alignSelf?.let(WebCssValueSerializer::serializeAlignSelf))
        putIfAbsent(CssProperty.ALIGN_CONTENT, style.alignContent?.let(WebCssValueSerializer::serializeAlignContent))
        putIfAbsent(CssProperty.FLEX_GROW, style.flexGrow?.let(WebCssValueSerializer::formatFloat))
        putIfAbsent(CssProperty.FLEX_SHRINK, style.flexShrink?.let(WebCssValueSerializer::formatFloat))
        putIfAbsent(CssProperty.FLEX_BASIS, style.flexBasis?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.ORDER, style.order?.toString())
        putIfAbsent(CssProperty.GAP, style.gap?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.ROW_GAP, style.rowGap?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.COLUMN_GAP, style.columnGap?.let(WebCssValueSerializer::serializeLength))
        putIfAbsent(CssProperty.GRID_TEMPLATE_COLUMNS, style.gridTemplateColumns?.let(WebCssValueSerializer::serializeGridTrackList))
        putIfAbsent(CssProperty.GRID_TEMPLATE_ROWS, style.gridTemplateRows?.let(WebCssValueSerializer::serializeGridTrackList))
        putIfAbsent(CssProperty.GRID_TEMPLATE_AREAS, style.gridTemplateAreas?.let(WebCssValueSerializer::serializeGridTemplateAreas))
        putIfAbsent(CssProperty.GRID_AREA, style.gridArea?.let(WebCssValueSerializer::serializeGridArea))
        putIfAbsent(CssProperty.GRID_COLUMN, style.gridColumn?.let(WebCssValueSerializer::serializeGridPlacement))
        putIfAbsent(CssProperty.GRID_COLUMN_START, style.gridColumnStart?.let(WebCssValueSerializer::serializeGridLine))
        putIfAbsent(CssProperty.GRID_COLUMN_END, style.gridColumnEnd?.let(WebCssValueSerializer::serializeGridLine))
        putIfAbsent(CssProperty.GRID_ROW, style.gridRow?.let(WebCssValueSerializer::serializeGridPlacement))
        putIfAbsent(CssProperty.GRID_ROW_START, style.gridRowStart?.let(WebCssValueSerializer::serializeGridLine))
        putIfAbsent(CssProperty.GRID_ROW_END, style.gridRowEnd?.let(WebCssValueSerializer::serializeGridLine))
        putIfAbsent(CssProperty.GRID_AUTO_FLOW, style.gridAutoFlow?.let(WebCssValueSerializer::serializeGridAutoFlow))
        putIfAbsent(CssProperty.GRID_AUTO_ROWS, style.gridAutoRows?.let(WebCssValueSerializer::serializeGridTrackList))
        putIfAbsent(CssProperty.GRID_AUTO_COLUMNS, style.gridAutoColumns?.let(WebCssValueSerializer::serializeGridTrackList))
        putIfAbsent(CssProperty.JUSTIFY_ITEMS, style.justifyItems?.let(WebCssValueSerializer::serializeJustifyItems))
        putIfAbsent(CssProperty.JUSTIFY_SELF, style.justifySelf?.let(WebCssValueSerializer::serializeJustifySelf))
        putIfAbsent(CssProperty.OVERFLOW, style.overflow?.let(WebCssValueSerializer::serializeOverflow))
        putIfAbsent(CssProperty.OVERFLOW_X, style.overflowX?.let(WebCssValueSerializer::serializeOverflow))
        putIfAbsent(CssProperty.OVERFLOW_Y, style.overflowY?.let(WebCssValueSerializer::serializeOverflow))
        putIfAbsent(CssProperty.CURSOR, style.cursor?.let(WebCssValueSerializer::serializeCursor))
        if (style.pointerEvents != null || style.hasProperty(CssProperty.POINTER_EVENTS)) {
            val pe = style.pointerEvents ?: CssPointerEvents.AUTO
            putIfAbsent(CssProperty.POINTER_EVENTS, WebCssValueSerializer.serializePointerEvents(pe))
        }
        putIfAbsent(CssProperty.USER_SELECT, style.userSelect?.let(WebCssValueSerializer::serializeUserSelect))
        putIfAbsent(CssProperty.OBJECT_FIT, style.objectFit?.let(WebCssValueSerializer::serializeObjectFit))
        putIfAbsent(CssProperty.ASPECT_RATIO, style.aspectRatio?.let(WebCssValueSerializer::serializeAspectRatio))
        putIfAbsent(CssProperty.Z_INDEX, style.zIndex?.toString())
        putIfAbsent(CssProperty.TRANSFORM, style.transform?.let(WebCssValueSerializer::serializeTransform))
        putIfAbsent(CssProperty.TRANSFORM_ORIGIN, style.transformOrigin?.let(WebCssValueSerializer::serializeBackgroundPosition))
        putIfAbsent(
            CssProperty.TRANSITION,
            style.transitions?.takeIf { it.isNotEmpty() }?.let(WebCssValueSerializer::serializeTransitionList)
        )
        putIfAbsent(
            CssProperty.TRANSITION_PROPERTY,
            style.transitionProperties?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeTransitionProperty)
        )
        putIfAbsent(
            CssProperty.TRANSITION_DURATION,
            style.transitionDurations?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeLength)
        )
        putIfAbsent(
            CssProperty.TRANSITION_TIMING_FUNCTION,
            style.transitionTimingFunctions?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeTimingFunction)
        )
        putIfAbsent(
            CssProperty.TRANSITION_DELAY,
            style.transitionDelays?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeLength)
        )
        putIfAbsent(
            CssProperty.ANIMATION,
            style.animations?.takeIf { it.isNotEmpty() }?.let(WebCssValueSerializer::serializeAnimationList)
        )
        putIfAbsent(CssProperty.ANIMATION_NAME, style.animationNames?.takeIf { it.isNotEmpty() }?.joinToString(", "))
        putIfAbsent(
            CssProperty.ANIMATION_DURATION,
            style.animationDurations?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeLength)
        )
        putIfAbsent(
            CssProperty.ANIMATION_TIMING_FUNCTION,
            style.animationTimingFunctions?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeTimingFunction)
        )
        putIfAbsent(
            CssProperty.ANIMATION_DELAY,
            style.animationDelays?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeLength)
        )
        putIfAbsent(
            CssProperty.ANIMATION_ITERATION_COUNT,
            style.animationIterationCounts?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeIterationCount)
        )
        putIfAbsent(
            CssProperty.ANIMATION_DIRECTION,
            style.animationDirections?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeAnimationDirection)
        )
        putIfAbsent(
            CssProperty.ANIMATION_FILL_MODE,
            style.animationFillModes?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeAnimationFillMode)
        )
        putIfAbsent(
            CssProperty.ANIMATION_PLAY_STATE,
            style.animationPlayStates?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = WebCssValueSerializer::serializeAnimationPlayState)
        )
        putIfAbsent(CssProperty.FILTER, style.filter?.let(WebCssValueSerializer::serializeFilter))
        putIfAbsent(CssProperty.BACKDROP_FILTER, style.backdropFilter?.let(WebCssValueSerializer::serializeFilter))
        putIfAbsent(CssProperty.LIST_STYLE_TYPE, style.listStyleType?.let(WebCssValueSerializer::serializeListStyleType))
        putIfAbsent(CssProperty.CONTENT, style.content?.let(WebCssValueSerializer::serializeContentValue))
        putIfAbsent(CssProperty.BORDER_COLLAPSE, style.borderCollapse?.let(WebCssValueSerializer::serializeBorderCollapse))
        putIfAbsent(CssProperty.BORDER_SPACING, style.borderSpacing?.let(WebCssValueSerializer::serializeLength))

        for ((customKey, customVal) in style.customProperties) {
            if (customKey !in out) {
                out[customKey] = WebCssValueSerializer.serializeCustomPropertyValue(customVal) to false
            }
        }
    }
}
