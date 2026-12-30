package com.tips.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs
import kotlin.math.roundToInt
import com.mikepenz.markdown.compose.LocalMarkdownComponents
import com.mikepenz.markdown.compose.LocalMarkdownTypography
import com.mikepenz.markdown.compose.MarkdownElement
import com.mikepenz.markdown.compose.elements.MarkdownBulletList
import com.mikepenz.markdown.compose.elements.MarkdownOrderedList
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.MarkdownTypography
import com.mikepenz.markdown.model.PlaceholderConfig
import com.tips.app.platform.FullScreenImmersiveDialog
import com.tips.app.platform.PlatformBridge
import com.tips.app.theme.LocalObsidianColors
import com.tips.app.theme.ObsidianColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import java.io.File
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

// ---------------------------------------------------------------------------
// 1. Custom Horizontally-Scrollable Multi-Line GFM Table
// ---------------------------------------------------------------------------

@Composable
fun TipsMarkdownTable(
    content: String,
    node: ASTNode,
    isMobile: Boolean,
) {
    val c = LocalObsidianColors.current

    val tableData = remember(content, node) {
        var headerCells: List<String> = emptyList()
        val bodyRows = mutableListOf<List<String>>()
        for (child in node.children) {
            when (child.type) {
                GFMElementTypes.HEADER -> headerCells = extractTableCells(child, content)
                GFMElementTypes.ROW -> bodyRows.add(extractTableCells(child, content))
            }
        }
        val colCount = maxOf(headerCells.size, bodyRows.maxOfOrNull { it.size } ?: 0)
        val alignments = extractTableAlignments(node, content, colCount)
        val (colWidths, minFitWidths) = computeTableColumnWidths(headerCells, bodyRows, colCount, isMobile)
        ParsedTable(headerCells, bodyRows, alignments, colWidths, minFitWidths, colCount)
    }

    if (tableData.colCount == 0) return

    val fontSize = if (isMobile) 14.sp else 13.5.sp
    val lineHeight = if (isMobile) 21.sp else 20.sp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        val dividerDp = 1.dp
        val dividersWidth = dividerDp * maxOf(0, tableData.colCount - 1)
        val availableInnerWidth = (maxWidth - 2.dp).coerceAtLeast(1.dp)
        val naturalSum = tableData.colWidths.fold(0.dp) { acc, w -> acc + w }
        val minFitSum = tableData.minFitWidths.fold(0.dp) { acc, w -> acc + w }
        val avail = (availableInnerWidth - dividersWidth).coerceAtLeast(1.dp)
        val finalColWidths = remember(tableData.colWidths, tableData.minFitWidths, avail) {
            when {
                naturalSum <= 0.dp -> tableData.colWidths
                avail >= naturalSum -> {
                    val scale = avail.value / naturalSum.value
                    tableData.colWidths.map { (it.value * scale).dp }
                }
                avail >= minFitSum && naturalSum > minFitSum -> {
                    val t = (avail.value - minFitSum.value) / (naturalSum.value - minFitSum.value)
                    tableData.colWidths.mapIndexed { idx, nat ->
                        val minW = tableData.minFitWidths[idx]
                        (minW.value + (nat.value - minW.value) * t).dp
                    }
                }
                else -> tableData.minFitWidths
            }
        }
        val totalTableWidth = finalColWidths.fold(0.dp) { acc, w -> acc + w } + dividersWidth
        val hScrollState = rememberScrollState()
        val trackWidth = maxWidth
        val density = LocalDensity.current

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.sidebar)
                    .border(1.dp, c.border.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                    .then(
                        if (!isMobile) {
                            Modifier.pointerInput(hScrollState) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    if (hScrollState.maxValue > 0) {
                                        change.consume()
                                        hScrollState.dispatchRawDelta(-dragAmount)
                                    }
                                }
                            }
                        } else {
                            Modifier
                        },
                    )
                    .horizontalScroll(hScrollState),
            ) {
                TableGridLayout(
                    colWidths = finalColWidths,
                    hasHeader = tableData.header.isNotEmpty(),
                    bodyRowCount = tableData.rows.size,
                    isMobile = isMobile,
                    headerBackground = c.surfaceHigh,
                    rowBackground = c.sidebar.copy(alpha = if (c.isDark) 0.72f else 0.55f),
                    altRowBackground = c.surfaceContainer.copy(alpha = if (c.isDark) 0.85f else 0.82f),
                    headerDividerColor = c.border.copy(alpha = 0.40f),
                    rowDividerColor = c.border.copy(alpha = 0.25f),
                    colDividerColor = c.border.copy(alpha = 0.18f),
                    headerCell = { col ->
                        val raw = tableData.header.getOrElse(col) { "" }
                        val annotated = remember(raw, c) { buildInlineCellText(raw, c, defaultBold = true) }
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = when (tableData.alignments[col]) {
                                TextAlign.Center -> Alignment.Center
                                TextAlign.End -> Alignment.CenterEnd
                                else -> Alignment.CenterStart
                            },
                        ) {
                            Text(
                                text = annotated,
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                textAlign = tableData.alignments[col],
                                maxLines = Int.MAX_VALUE,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    },
                    bodyCell = { rowIdx, col ->
                        val raw = tableData.rows[rowIdx].getOrElse(col) { "" }
                        val annotated = remember(raw, c) { buildInlineCellText(raw, c, defaultBold = false) }
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            contentAlignment = when (tableData.alignments[col]) {
                                TextAlign.Center -> Alignment.Center
                                TextAlign.End -> Alignment.CenterEnd
                                else -> Alignment.CenterStart
                            },
                        ) {
                            Text(
                                text = annotated,
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                                color = c.textPrimary,
                                textAlign = tableData.alignments[col],
                                maxLines = Int.MAX_VALUE,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    },
                )
            }

            if (hScrollState.maxValue > 0) {
                val viewportRatio = (trackWidth.value / totalTableWidth.value.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val thumbWidth = (trackWidth * viewportRatio).coerceAtLeast(40.dp).coerceAtMost(trackWidth)
                val maxThumbOffsetDp = (trackWidth - thumbWidth).coerceAtLeast(0.dp)
                val maxThumbOffsetPx = with(density) { maxThumbOffsetDp.toPx() }.coerceAtLeast(1f)
                val scrollFraction = (hScrollState.value.toFloat() / hScrollState.maxValue.toFloat()).coerceIn(0f, 1f)
                val thumbOffsetPx = (maxThumbOffsetPx * scrollFraction).roundToInt()

                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(c.sidebar),
                ) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(thumbOffsetPx, 0) }
                            .width(thumbWidth)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(c.textMuted.copy(alpha = 0.45f))
                            .pointerInput(hScrollState, maxThumbOffsetPx) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    if (hScrollState.maxValue > 0) {
                                        change.consume()
                                        val deltaScroll = dragAmount * (hScrollState.maxValue.toFloat() / maxThumbOffsetPx)
                                        hScrollState.dispatchRawDelta(deltaScroll)
                                    }
                                }
                            },
                    )
                }
            }
        }
    }
}

private class TableGridGeometry {
    var dividerPx: Int = 1
    var cellWidthsPx: IntArray = IntArray(0)
    var headerHeightPx: Int = 0
    var bodyRowHeightsPx: IntArray = IntArray(0)
    var totalWidthPx: Int = 0
    var totalHeightPx: Int = 0
}

/**
 * Measures header and all body rows in a single layout pass so:
 * - Every cell uses its exact column width with unbounded height (zero clipping).
 * - Body rows share a uniform balanced baseline height (preventing uneven row stepping).
 * - Zebra backgrounds and crisp 1dp grid lines are drawn cleanly in a single drawBehind pass.
 */
@Composable
private fun TableGridLayout(
    colWidths: List<Dp>,
    hasHeader: Boolean,
    bodyRowCount: Int,
    isMobile: Boolean,
    headerBackground: Color,
    rowBackground: Color,
    altRowBackground: Color,
    headerDividerColor: Color,
    rowDividerColor: Color,
    colDividerColor: Color,
    headerCell: @Composable (Int) -> Unit,
    bodyCell: @Composable (row: Int, col: Int) -> Unit,
) {
    val colCount = colWidths.size
    val geometry = remember { TableGridGeometry() }

    Layout(
        modifier = Modifier.drawBehind {
            val divF = geometry.dividerPx.toFloat()
            val widths = geometry.cellWidthsPx
            val totalW = geometry.totalWidthPx.toFloat()
            if (widths.isEmpty() || totalW <= 0f) return@drawBehind

            var y = 0f
            if (hasHeader && geometry.headerHeightPx > 0) {
                val h = geometry.headerHeightPx.toFloat()
                drawRect(color = headerBackground, topLeft = Offset(0f, y), size = Size(totalW, h))
                y += h
                if (bodyRowCount > 0) {
                    drawRect(color = headerDividerColor, topLeft = Offset(0f, y), size = Size(totalW, divF))
                    y += divF
                }
            }

            val rowHeights = geometry.bodyRowHeightsPx
            for (r in rowHeights.indices) {
                val h = rowHeights[r].toFloat()
                val bg = if (r % 2 == 1) altRowBackground else rowBackground
                drawRect(color = bg, topLeft = Offset(0f, y), size = Size(totalW, h))
                y += h
                if (r < rowHeights.lastIndex) {
                    drawRect(color = rowDividerColor, topLeft = Offset(0f, y), size = Size(totalW, divF))
                    y += divF
                }
            }

            val totalH = geometry.totalHeightPx.toFloat()
            var x = 0f
            for (col in 0 until widths.size - 1) {
                x += widths[col].toFloat()
                drawRect(color = colDividerColor, topLeft = Offset(x, 0f), size = Size(divF, totalH))
                x += divF
            }
        },
        content = {
            if (hasHeader) {
                for (col in 0 until colCount) {
                    headerCell(col)
                }
            }
            for (row in 0 until bodyRowCount) {
                for (col in 0 until colCount) {
                    bodyCell(row, col)
                }
            }
        },
    ) { measurables, _ ->
        val dividerPx = 1.dp.roundToPx().coerceAtLeast(1)
        val cellWidthsPx = IntArray(colCount) { colWidths[it].roundToPx().coerceAtLeast(1) }
        val totalWidth = cellWidthsPx.sum() + dividerPx * maxOf(0, colCount - 1)

        var mIdx = 0
        val headerPlaceables = if (hasHeader) ArrayList<androidx.compose.ui.layout.Placeable>(colCount) else null
        var maxHeaderCellH = 0
        if (hasHeader && headerPlaceables != null) {
            for (col in 0 until colCount) {
                val w = cellWidthsPx[col]
                val p = measurables[mIdx++].measure(
                    Constraints(minWidth = w, maxWidth = w, minHeight = 0, maxHeight = Constraints.Infinity),
                )
                headerPlaceables.add(p)
                if (p.height > maxHeaderCellH) maxHeaderCellH = p.height
            }
        }
        val minHeaderPx = (if (isMobile) 44.dp else 42.dp).roundToPx()
        val headerHeightPx = if (hasHeader) maxOf(minHeaderPx, maxHeaderCellH) else 0

        val bodyPlaceables = ArrayList<ArrayList<androidx.compose.ui.layout.Placeable>>(bodyRowCount)
        val naturalRowHeights = IntArray(bodyRowCount)
        for (row in 0 until bodyRowCount) {
            val rowList = ArrayList<androidx.compose.ui.layout.Placeable>(colCount)
            var maxCellH = 0
            for (col in 0 until colCount) {
                val w = cellWidthsPx[col]
                val p = measurables[mIdx++].measure(
                    Constraints(minWidth = w, maxWidth = w, minHeight = 0, maxHeight = Constraints.Infinity),
                )
                rowList.add(p)
                if (p.height > maxCellH) maxCellH = p.height
            }
            bodyPlaceables.add(rowList)
            naturalRowHeights[row] = maxCellH
        }

        val minBodyPx = (if (isMobile) 48.dp else 46.dp).roundToPx()
        val maxUniformCapPx = (if (isMobile) 76.dp else 72.dp).roundToPx()
        val maxNaturalBody = naturalRowHeights.maxOrNull() ?: minBodyPx
        val uniformBaselinePx = if (maxNaturalBody <= maxUniformCapPx) {
            maxOf(minBodyPx, maxNaturalBody)
        } else {
            maxOf(minBodyPx, (if (isMobile) 64.dp else 60.dp).roundToPx())
        }
        val finalRowHeights = IntArray(bodyRowCount) { maxOf(uniformBaselinePx, naturalRowHeights[it]) }

        var totalHeight = 0
        if (hasHeader) {
            totalHeight += headerHeightPx
            if (bodyRowCount > 0) totalHeight += dividerPx
        }
        for (r in 0 until bodyRowCount) {
            totalHeight += finalRowHeights[r]
            if (r < bodyRowCount - 1) totalHeight += dividerPx
        }

        geometry.dividerPx = dividerPx
        geometry.cellWidthsPx = cellWidthsPx
        geometry.headerHeightPx = headerHeightPx
        geometry.bodyRowHeightsPx = finalRowHeights
        geometry.totalWidthPx = totalWidth
        geometry.totalHeightPx = totalHeight

        layout(totalWidth, totalHeight) {
            var y = 0
            if (hasHeader && headerPlaceables != null) {
                var x = 0
                for (col in 0 until colCount) {
                    val p = headerPlaceables[col]
                    p.placeRelative(x = x, y = (headerHeightPx - p.height) / 2)
                    x += cellWidthsPx[col] + if (col < colCount - 1) dividerPx else 0
                }
                y += headerHeightPx
                if (bodyRowCount > 0) y += dividerPx
            }

            for (row in 0 until bodyRowCount) {
                val rowH = finalRowHeights[row]
                val rowList = bodyPlaceables[row]
                var x = 0
                for (col in 0 until colCount) {
                    val p = rowList[col]
                    p.placeRelative(x = x, y = y + (rowH - p.height) / 2)
                    x += cellWidthsPx[col] + if (col < colCount - 1) dividerPx else 0
                }
                y += rowH + if (row < bodyRowCount - 1) dividerPx else 0
            }
        }
    }
}

private data class ParsedTable(
    val header: List<String>,
    val rows: List<List<String>>,
    val alignments: List<TextAlign>,
    val colWidths: List<Dp>,
    val minFitWidths: List<Dp>,
    val colCount: Int,
)

private fun extractTableCells(rowNode: ASTNode, content: String): List<String> {
    val cells = mutableListOf<String>()
    for (child in rowNode.children) {
        if (child.type == GFMTokenTypes.CELL) {
            val s = child.startOffset.coerceIn(0, content.length)
            val e = child.endOffset.coerceIn(s, content.length)
            cells.add(content.substring(s, e).trim())
        }
    }
    return cells
}

private fun extractTableAlignments(tableNode: ASTNode, content: String, colCount: Int): List<TextAlign> {
    val sepNode = tableNode.children.firstOrNull { it.type == GFMTokenTypes.TABLE_SEPARATOR }
        ?: return List(colCount) { TextAlign.Start }
    val s = sepNode.startOffset.coerceIn(0, content.length)
    val e = sepNode.endOffset.coerceIn(s, content.length)
    val tokens = content.substring(s, e)
        .trim()
        .trim('|')
        .split('|')
        .map { it.trim() }
    return List(colCount) { idx ->
        val t = tokens.getOrElse(idx) { "" }
        when {
            t.startsWith(':') && t.endsWith(':') && t.length > 1 -> TextAlign.Center
            t.endsWith(':') -> TextAlign.End
            else -> TextAlign.Start
        }
    }
}

private fun computeTableColumnWidths(
    header: List<String>,
    rows: List<List<String>>,
    colCount: Int,
    isMobile: Boolean,
): Pair<List<Dp>, List<Dp>> {
    val minW = 72.dp
    val maxW = if (isMobile) 240.dp else 320.dp
    val fitMinW = if (isMobile) 70.dp else 72.dp
    val natural = List(colCount) { col ->
        var maxUnits = visualUnits(header.getOrElse(col) { "" })
        for (row in rows) {
            val u = visualUnits(row.getOrElse(col) { "" })
            if (u > maxUnits) maxUnits = u
        }
        (maxUnits * 7.2f + 26f).dp.coerceIn(minW, maxW)
    }
    val minFitWidths = natural.map { (it * 0.78f).coerceAtLeast(fitMinW) }
    return natural to minFitWidths
}

private fun visualUnits(raw: String): Int {
    val stripped = raw
        .replace("**", "")
        .replace("~~", "")
        .replace("`", "")
        .replace("*", "")
    var units = 0
    for (ch in stripped) {
        units += if (ch.code > 0x7F) 2 else 1
    }
    return units
}

private val cellInlinePattern = Regex("\\*\\*(.+?)\\*\\*|~~(.+?)~~|`([^`]+)`|(?<!\\*)\\*([^*]+)\\*(?!\\*)|\\[([^\\]]+)]\\([^)]+\\)")

private fun buildInlineCellText(
    raw: String,
    c: ObsidianColors,
    defaultBold: Boolean,
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in cellInlinePattern.findAll(raw)) {
        if (match.range.first > cursor) {
            append(raw.substring(cursor, match.range.first))
        }
        when {
            match.groups[1] != null -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = c.textPrimary))
                append(match.groupValues[1])
                pop()
            }
            match.groups[2] != null -> {
                pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = c.textSecondary))
                append(match.groupValues[2])
                pop()
            }
            match.groups[3] != null -> {
                pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        color = c.textPrimary.copy(alpha = 0.92f),
                        background = c.surfaceContainer.copy(alpha = if (c.isDark) 0.80f else 0.88f),
                    ),
                )
                append(match.groupValues[3])
                pop()
            }
            match.groups[4] != null -> {
                pushStyle(
                    SpanStyle(
                        fontStyle = FontStyle.Italic,
                        fontWeight = if (defaultBold) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                )
                append(match.groupValues[4])
                pop()
            }
            match.groups[5] != null -> {
                pushStyle(SpanStyle(color = c.accent))
                append(match.groupValues[5])
                pop()
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        append(raw.substring(cursor))
    }
}

// ---------------------------------------------------------------------------
// 1b. Custom BlockQuote with subtle tonal surface & soft left accent bar
// ---------------------------------------------------------------------------

private class QuoteMarkdownTypography(
    private val delegate: MarkdownTypography,
    private val quoteStyle: TextStyle,
) : MarkdownTypography by delegate {
    override val text: TextStyle get() = quoteStyle
    override val paragraph: TextStyle get() = quoteStyle
}

@Composable
fun TipsMarkdownBlockQuote(
    content: String,
    node: ASTNode,
    style: TextStyle,
) {
    val c = LocalObsidianColors.current
    val components = LocalMarkdownComponents.current
    val baseTypography = LocalMarkdownTypography.current
    val quoteTypography = remember(baseTypography, style) {
        QuoteMarkdownTypography(baseTypography, style)
    }
    val bgColor = c.surfaceContainer.copy(alpha = if (c.isDark) 0.56f else 0.72f)
    val barColor = c.textMuted.copy(alpha = if (c.isDark) 0.34f else 0.30f)
    val contentChildren = remember(node) {
        node.children.filter { child ->
            child.type != MarkdownTokenTypes.BLOCK_QUOTE &&
                child.type != MarkdownTokenTypes.WHITE_SPACE &&
                child.type != MarkdownTokenTypes.EOL
        }
    }

    CompositionLocalProvider(LocalMarkdownTypography provides quoteTypography) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
                .drawBehind {
                    val barWidthPx = 3.dp.toPx()
                    drawRect(
                        color = barColor,
                        topLeft = Offset.Zero,
                        size = Size(barWidthPx, size.height),
                    )
                }
                .padding(start = 15.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            contentChildren.forEach { child ->
                MarkdownElement(
                    node = child,
                    components = components,
                    content = content,
                    includeSpacer = false,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 1c. Custom MD3 Tonal Code Block with language badge & one-click copy
// ---------------------------------------------------------------------------

@Composable
fun TipsMarkdownCodeBlock(
    code: String,
    language: String?,
    style: TextStyle,
    isMobile: Boolean,
) {
    val c = LocalObsidianColors.current
    val bgColor = c.surfaceContainer.copy(alpha = if (c.isDark) 0.62f else 0.78f)
    val langLabel = language?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    val hScroll = rememberScrollState()
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1400)
            copied = false
        }
    }

    val codeTextStyle = style.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = if (isMobile) 13.5.sp else 13.sp,
        lineHeight = if (isMobile) 21.sp else 20.sp,
        color = c.textPrimary.copy(alpha = 0.92f),
    )

    val copyChip: @Composable (Modifier) -> Unit = { mod ->
        val interaction = remember { MutableInteractionSource() }
        Row(
            modifier = mod
                .clip(RoundedCornerShape(6.dp))
                .background(c.surfaceHigh.copy(alpha = if (copied) 0.85f else 0.45f))
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                ) {
                    PlatformBridge.copyToClipboard(code)
                    copied = true
                }
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = ObsidianIcons.Copy,
                contentDescription = "复制代码",
                tint = if (copied) c.accent else c.textMuted,
                modifier = Modifier.size(12.dp),
            )
            if (copied) {
                Text(
                    text = "已复制",
                    fontSize = 11.sp,
                    lineHeight = 11.sp,
                    color = c.accent,
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor),
    ) {
        if (langLabel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = langLabel,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textMuted.copy(alpha = 0.85f),
                )
                copyChip(Modifier)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(hScroll)
                    .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 12.dp),
            ) {
                Text(
                    text = code,
                    style = codeTextStyle,
                    softWrap = false,
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(hScroll)
                        .padding(start = 14.dp, end = 44.dp, top = 12.dp, bottom = 12.dp),
                ) {
                    Text(
                        text = code,
                        style = codeTextStyle,
                        softWrap = false,
                    )
                }
                copyChip(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 1d. Custom MD3 Task Checkbox & Task-Aware Unordered List
// ---------------------------------------------------------------------------

@Composable
fun TipsMarkdownCheckBox(
    checked: Boolean,
    isMobile: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = LocalObsidianColors.current
    val boxSize = if (isMobile) 18.dp else 17.dp
    val shape = RoundedCornerShape(5.dp)

    Box(
        modifier = modifier
            .size(boxSize)
            .clip(shape)
            .then(
                if (checked) {
                    Modifier.background(c.accent)
                } else {
                    Modifier
                        .background(c.surfaceContainer.copy(alpha = 0.28f))
                        .border(
                            width = 1.6.dp,
                            color = c.textMuted.copy(alpha = if (c.isDark) 0.55f else 0.50f),
                            shape = shape,
                        )
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            val checkColor = c.canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(w * 0.24f, h * 0.52f)
                    lineTo(w * 0.43f, h * 0.71f)
                    lineTo(w * 0.77f, h * 0.31f)
                }
                drawPath(
                    path = path,
                    color = checkColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

private class CompletedTaskTypography(
    private val delegate: MarkdownTypography,
    private val completedStyle: TextStyle,
) : MarkdownTypography by delegate {
    override val text: TextStyle get() = completedStyle
    override val paragraph: TextStyle get() = completedStyle
    override val list: TextStyle get() = completedStyle
}

@Composable
fun TipsMarkdownUnorderedList(
    content: String,
    node: ASTNode,
    style: TextStyle,
    depth: Int,
    isMobile: Boolean,
) {
    val c = LocalObsidianColors.current
    val hasTaskItem = remember(node) {
        node.children.any { item ->
            item.type == MarkdownElementTypes.LIST_ITEM &&
                item.children.any { ch -> ch.type == GFMTokenTypes.CHECK_BOX }
        }
    }

    if (!hasTaskItem) {
        MarkdownBulletList(
            content = content,
            node = node,
            style = style.copy(
                color = c.textMuted,
                fontWeight = FontWeight.Medium,
            ),
            depth = depth,
            markerModifier = { Modifier.padding(start = 6.dp, end = 14.dp) },
        )
        return
    }

    val components = LocalMarkdownComponents.current
    val baseTypography = LocalMarkdownTypography.current
    val completedStyle = remember(baseTypography.paragraph, c.textMuted) {
        baseTypography.paragraph.copy(
            color = c.textMuted,
            textDecoration = TextDecoration.LineThrough,
        )
    }
    val completedTypography = remember(baseTypography, completedStyle) {
        CompletedTaskTypography(baseTypography, completedStyle)
    }
    val listItems = remember(node) {
        node.children.filter { it.type == MarkdownElementTypes.LIST_ITEM }
    }
    val bulletSymbol = when (depth % 3) {
        0 -> "•"
        1 -> "◦"
        else -> "▪"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (depth > 0) 20.dp else 0.dp),
    ) {
        listItems.forEach { item ->
            val checkboxNode = item.children.firstOrNull { it.type == GFMTokenTypes.CHECK_BOX }
            val isChecked = if (checkboxNode != null) {
                val s = checkboxNode.startOffset.coerceIn(0, content.length)
                val e = checkboxNode.endOffset.coerceIn(s, content.length)
                content.substring(s, e).contains('x', ignoreCase = true)
            } else {
                false
            }
            val bodyChildren = item.children.filter { ch ->
                ch.type != MarkdownTokenTypes.LIST_BULLET &&
                    ch.type != GFMTokenTypes.CHECK_BOX &&
                    ch.type != MarkdownTokenTypes.WHITE_SPACE &&
                    ch.type != MarkdownTokenTypes.EOL
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                if (checkboxNode != null) {
                    TipsMarkdownCheckBox(
                        checked = isChecked,
                        isMobile = isMobile,
                        modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 5.dp),
                    )
                } else {
                    Text(
                        text = bulletSymbol,
                        style = style.copy(
                            color = c.textMuted,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = Modifier.padding(start = 6.dp, end = 14.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    bodyChildren.forEach { child ->
                        when (child.type) {
                            MarkdownElementTypes.UNORDERED_LIST -> {
                                TipsMarkdownUnorderedList(
                                    content = content,
                                    node = child,
                                    style = style,
                                    depth = depth + 1,
                                    isMobile = isMobile,
                                )
                            }
                            MarkdownElementTypes.ORDERED_LIST -> {
                                MarkdownOrderedList(
                                    content = content,
                                    node = child,
                                    style = baseTypography.ordered.copy(color = c.textMuted),
                                    depth = depth + 1,
                                    markerModifier = {
                                        Modifier.widthIn(min = 22.dp).padding(start = 2.dp, end = 10.dp)
                                    },
                                )
                            }
                            else -> {
                                if (isChecked) {
                                    CompositionLocalProvider(LocalMarkdownTypography provides completedTypography) {
                                        MarkdownElement(
                                            node = child,
                                            components = components,
                                            content = content,
                                            includeSpacer = false,
                                        )
                                    }
                                } else {
                                    MarkdownElement(
                                        node = child,
                                        components = components,
                                        content = content,
                                        includeSpacer = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 2. Local Vault Image Resolver, LRU Cache & Components
// ---------------------------------------------------------------------------

private val imageCacheLock = Any()
private val vaultImageCache = object : LinkedHashMap<String, ImageBitmap>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > 16
}

private fun decodeLinkTarget(rawLink: String): String {
    val stripped = if (rawLink.startsWith("vaultimg://")) {
        rawLink.removePrefix("vaultimg://")
    } else {
        rawLink
    }
    return runCatching {
        URLDecoder.decode(stripped, StandardCharsets.UTF_8.name())
    }.getOrDefault(stripped).trim()
}

private fun resolveVaultImageFile(
    rawLink: String,
    activeNotePath: String?,
    vaultPath: String?,
): File? {
    val decoded = decodeLinkTarget(rawLink)
    if (decoded.isEmpty()) return null
    if (decoded.startsWith("http://", ignoreCase = true) ||
        decoded.startsWith("https://", ignoreCase = true)
    ) {
        return null
    }

    val normalizedRel = decoded.replace('\\', '/')
    val directFile = File(normalizedRel)
    if (directFile.isAbsolute && directFile.isFile) return directFile

    activeNotePath?.let { File(it).parentFile }?.let { noteDir ->
        val relToNote = File(noteDir, normalizedRel)
        if (relToNote.isFile) return relToNote
    }

    val root = vaultPath?.let { File(it) }?.takeIf { it.isDirectory } ?: return null
    val relToVault = File(root, normalizedRel)
    if (relToVault.isFile) return relToVault

    val targetFileName = File(normalizedRel).name
    val targetStem = targetFileName.substringBeforeLast('.', targetFileName).lowercase()
    val targetExt = targetFileName.substringAfterLast('.', "").lowercase()
    val targetNameLower = targetFileName.lowercase()

    var prefixMatch: File? = null
    val stack = ArrayDeque<File>()
    stack.addLast(root)
    while (stack.isNotEmpty()) {
        val dir = stack.removeLast()
        val entries = dir.listFiles() ?: continue
        for (entry in entries) {
            if (entry.name.startsWith(".")) continue
            if (entry.isDirectory) {
                stack.addLast(entry)
            } else if (entry.isFile) {
                val lower = entry.name.lowercase()
                if (lower == targetNameLower) return entry
                if (prefixMatch == null && targetExt.isNotEmpty()) {
                    val stem = entry.name.substringBeforeLast('.', entry.name).lowercase()
                    val ext = entry.name.substringAfterLast('.', "").lowercase()
                    if (ext == targetExt && (stem == targetStem || stem.startsWith("${targetStem}_") || stem.startsWith("$targetStem-"))) {
                        prefixMatch = entry
                    }
                }
            }
        }
    }
    return prefixMatch
}

private fun loadCachedImageBitmap(
    rawLink: String,
    activeNotePath: String?,
    vaultPath: String?,
): ImageBitmap? {
    val file = resolveVaultImageFile(rawLink, activeNotePath, vaultPath) ?: return null
    val key = "${file.absolutePath}@${file.lastModified()}"
    synchronized(imageCacheLock) {
        vaultImageCache[key]?.let { return it }
    }
    val decoded = PlatformBridge.decodeImageBitmap(file) ?: return null
    synchronized(imageCacheLock) {
        vaultImageCache[key] = decoded
    }
    return decoded
}

private fun findFirstNodeText(node: ASTNode, targetType: org.intellij.markdown.IElementType, content: String): String? {
    if (node.type == targetType) {
        val s = node.startOffset.coerceIn(0, content.length)
        val e = node.endOffset.coerceIn(s, content.length)
        return content.substring(s, e)
    }
    for (child in node.children) {
        val found = findFirstNodeText(child, targetType, content)
        if (found != null) return found
    }
    return null
}

private fun computeFittedImageSize(
    widthPx: Float,
    heightPx: Float,
    maxWidthPx: Float,
    maxHeightPx: Float,
): Size {
    if (widthPx <= 0f || heightPx <= 0f) {
        return Size(minOf(maxWidthPx, 160f), minOf(maxHeightPx, 120f))
    }
    val aspect = widthPx / heightPx
    var w = minOf(maxWidthPx, widthPx)
    var h = w / aspect
    if (h > maxHeightPx) {
        h = maxHeightPx
        w = h * aspect
    }
    if (w > maxWidthPx) {
        w = maxWidthPx
        h = w / aspect
    }
    return Size(w.coerceAtLeast(24f), h.coerceAtLeast(24f))
}

internal fun computePlaceholderSizeSp(
    density: Density,
    containerSize: Size,
    intrinsicImageSize: Size,
    isMobile: Boolean,
): Size = with(density) {
    val containerW = if (containerSize.width > 0f && containerSize.width.isFinite()) {
        containerSize.width
    } else {
        320.dp.toPx()
    }
    val maxWPx = if (isMobile) {
        containerW
    } else {
        minOf(containerW, 480.dp.toPx())
    }
    val maxHPx = (if (isMobile) 520.dp else 440.dp).toPx()
    val fittedPx = if (
        intrinsicImageSize.isSpecified &&
        intrinsicImageSize.width > 0f &&
        intrinsicImageSize.height > 0f
    ) {
        computeFittedImageSize(intrinsicImageSize.width, intrinsicImageSize.height, maxWPx, maxHPx)
    } else {
        Size(minOf(maxWPx, 120.dp.toPx()), 80.dp.toPx())
    }
    // createImageInlineTextContent interprets PlaceholderConfig.size directly as sp.
    Size(fittedPx.width.toSp().value, fittedPx.height.toSp().value)
}

@Composable
fun TipsMarkdownImageNode(
    content: String,
    node: ASTNode,
    activeNotePath: String?,
    vaultPath: String?,
    isMobile: Boolean = false,
    onImageClick: (ImageBitmap, String, String) -> Unit = { _, _, _ -> },
) {
    val c = LocalObsidianColors.current
    val density = LocalDensity.current
    val link = remember(content, node) {
        findFirstNodeText(node, MarkdownElementTypes.LINK_DESTINATION, content).orEmpty()
    }
    val alt = remember(content, node) {
        findFirstNodeText(node, MarkdownElementTypes.LINK_TEXT, content)
            ?.trim('[', ']')
            .orEmpty()
    }
    val displayName = remember(alt, link) {
        alt.ifBlank { decodeLinkTarget(link).ifBlank { link } }
    }

    val state by produceState<Pair<Boolean, ImageBitmap?>>(
        initialValue = false to null,
        key1 = link,
        key2 = activeNotePath,
        key3 = vaultPath,
    ) {
        val loaded = withContext(Dispatchers.IO) {
            loadCachedImageBitmap(link, activeNotePath, vaultPath)
        }
        value = true to loaded
    }

    val (loaded, bmp) = state
    if (bmp != null) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = if (isMobile) Alignment.Center else Alignment.CenterStart,
        ) {
            val maxWPx = with(density) { minOf(maxWidth, if (isMobile) maxWidth else 480.dp).toPx() }
            val maxHPx = with(density) { (if (isMobile) 520.dp else 440.dp).toPx() }
            val fitted = computeFittedImageSize(bmp.width.toFloat(), bmp.height.toFloat(), maxWPx, maxHPx)
            val displayW = with(density) { fitted.width.toDp() }
            val displayH = with(density) { fitted.height.toDp() }

            Image(
                bitmap = bmp,
                contentDescription = displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(displayW, displayH)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.5.dp, c.border.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onImageClick(bmp, displayName, link) },
            )
        }
    } else if (loaded) {
        Box(
            modifier = Modifier
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(c.sidebar)
                .border(1.dp, c.border, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                text = "未找到图片：$displayName",
                fontSize = 12.sp,
                color = c.textMuted,
            )
        }
    }
}

class VaultImageTransformer(
    private val activeNotePath: String?,
    private val vaultPath: String?,
    private val borderColor: Color = Color.Transparent,
    private val isMobile: Boolean = false,
    private val onImageClick: (ImageBitmap, String, String) -> Unit = { _, _, _ -> },
) : ImageTransformer {
    @Composable
    override fun transform(link: String): ImageData {
        val displayName = remember(link) { decodeLinkTarget(link).ifBlank { link } }
        val bmp by produceState<ImageBitmap?>(
            initialValue = null,
            key1 = link,
            key2 = activeNotePath,
            key3 = vaultPath,
        ) {
            value = withContext(Dispatchers.IO) {
                loadCachedImageBitmap(link, activeNotePath, vaultPath)
            }
        }
        val loaded = bmp
        val painter: Painter = loaded?.let { BitmapPainter(it) } ?: ColorPainter(Color.Transparent)
        val mod = if (loaded != null) {
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .border(0.5.dp, borderColor.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onImageClick(loaded, displayName, link) }
        } else {
            Modifier.size(0.dp)
        }
        return ImageData(
            painter = painter,
            modifier = mod,
            contentDescription = displayName,
            contentScale = ContentScale.Fit,
        )
    }

    @Composable
    override fun intrinsicSize(painter: Painter): Size = painter.intrinsicSize

    override fun placeholderConfig(
        density: Density,
        containerSize: Size,
        intrinsicImageSize: Size,
    ): PlaceholderConfig {
        return PlaceholderConfig(
            computePlaceholderSizeSp(density, containerSize, intrinsicImageSize, isMobile),
        )
    }
}

private data class LightboxImageEntry(
    val link: String,
    val title: String,
    val preloaded: ImageBitmap? = null,
)

@Composable
fun ImageLightboxDialog(
    initialBitmap: ImageBitmap,
    initialTitle: String,
    initialLink: String,
    allImageLinks: List<Pair<String, String>>,
    activeNotePath: String?,
    vaultPath: String?,
    onDismiss: () -> Unit,
) {
    val isMobile = PlatformBridge.isAndroid

    val galleryState = remember(initialLink, allImageLinks, activeNotePath, vaultPath) {
        val initialFile = resolveVaultImageFile(initialLink, activeNotePath, vaultPath)?.absolutePath
        val resolved = mutableListOf<LightboxImageEntry>()
        val seenPaths = mutableSetOf<String>()
        var startIdx = -1

        for ((rawTarget, label) in allImageLinks) {
            val file = resolveVaultImageFile(rawTarget, activeNotePath, vaultPath) ?: continue
            val abs = file.absolutePath
            if (!seenPaths.add(abs)) continue
            val isInitial = abs == initialFile || rawTarget == initialLink || decodeLinkTarget(initialLink) == rawTarget
            if (isInitial) {
                startIdx = resolved.size
                resolved.add(LightboxImageEntry(rawTarget, initialTitle.ifBlank { label }, initialBitmap))
            } else {
                resolved.add(LightboxImageEntry(rawTarget, label, null))
            }
        }

        if (resolved.isEmpty() || startIdx < 0) {
            listOf(LightboxImageEntry(initialLink, initialTitle, initialBitmap)) to 0
        } else {
            resolved to startIdx
        }
    }

    val entries = galleryState.first
    val initialIndex = galleryState.second

    if (isMobile) {
        MobileGalleryLightboxDialog(
            entries = entries,
            initialIndex = initialIndex,
            activeNotePath = activeNotePath,
            vaultPath = vaultPath,
            onDismiss = onDismiss,
        )
    } else {
        DesktopModalLightboxDialog(
            entries = entries,
            initialIndex = initialIndex,
            activeNotePath = activeNotePath,
            vaultPath = vaultPath,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun MobileGalleryLightboxDialog(
    entries: List<LightboxImageEntry>,
    initialIndex: Int,
    activeNotePath: String?,
    vaultPath: String?,
    onDismiss: () -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = initialIndex) { entries.size }
    var currentScale by remember { mutableStateOf(1f) }
    val dismissDragY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 110.dp.toPx() }
    val backdropAlpha = (1f - (dismissDragY.value / (dismissThresholdPx * 2.2f))).coerceIn(0.32f, 1f)
    val chromeAlpha = (1f - (dismissDragY.value / (dismissThresholdPx * 0.9f))).coerceIn(0f, 1f)

    LaunchedEffect(pagerState.currentPage) {
        currentScale = 1f
    }

    FullScreenImmersiveDialog(
        onDismissRequest = onDismiss,
        lightSystemBarIcons = true,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backdropAlpha)),
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = currentScale <= 1.02f && dismissDragY.value <= 1f,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val entry = entries[page]
                val isCurrent = page == pagerState.currentPage
                MobileZoomableGalleryPage(
                    entry = entry,
                    isActivePage = isCurrent,
                    activeNotePath = activeNotePath,
                    vaultPath = vaultPath,
                    dismissDragY = dismissDragY.value,
                    onScaleChanged = { s -> if (isCurrent) currentScale = s },
                    onDismissDrag = { delta ->
                        scope.launch { dismissDragY.snapTo(delta.coerceAtLeast(0f)) }
                    },
                    onDismissDragEnd = {
                        if (dismissDragY.value >= dismissThresholdPx) {
                            onDismiss()
                        } else {
                            scope.launch {
                                dismissDragY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                        }
                    },
                    onSingleTap = onDismiss,
                )
            }

            // Minimal floating top bar with soft gradient scrim
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(chromeAlpha)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0f)),
                        ),
                    )
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = entries[pagerState.currentPage].title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                ToolbarIconButton(
                    icon = ObsidianIcons.Close,
                    contentDescription = "关闭预览",
                    size = 38.dp,
                    iconSize = 20.dp,
                    tint = Color.White,
                    onClick = onDismiss,
                )
            }

            // Subtle bottom page indicator (only for multi-image notes)
            if (entries.size > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .alpha(chromeAlpha)
                        .navigationBarsPadding()
                        .padding(bottom = 18.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.56f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${entries.size}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MobileZoomableGalleryPage(
    entry: LightboxImageEntry,
    isActivePage: Boolean,
    activeNotePath: String?,
    vaultPath: String?,
    dismissDragY: Float,
    onScaleChanged: (Float) -> Unit,
    onDismissDrag: (Float) -> Unit,
    onDismissDragEnd: () -> Unit,
    onSingleTap: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scaleAnim = remember(entry.link) { Animatable(1f) }
    val offsetXAnim = remember(entry.link) { Animatable(0f) }
    val offsetYAnim = remember(entry.link) { Animatable(0f) }

    val bmp by produceState<ImageBitmap?>(
        initialValue = entry.preloaded,
        key1 = entry.link,
        key2 = activeNotePath,
        key3 = vaultPath,
    ) {
        if (entry.preloaded == null) {
            value = withContext(Dispatchers.IO) {
                loadCachedImageBitmap(entry.link, activeNotePath, vaultPath)
            }
        }
    }

    LaunchedEffect(isActivePage) {
        if (!isActivePage && scaleAnim.value > 1.01f) {
            scaleAnim.snapTo(1f)
            offsetXAnim.snapTo(0f)
            offsetYAnim.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        val vpW = constraints.maxWidth.toFloat()
        val vpH = constraints.maxHeight.toFloat()
        val dragScale = (1f - (dismissDragY / (vpH.coerceAtLeast(1f) * 2.2f))).coerceIn(0.86f, 1f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(entry.link, vpW, vpH) {
                    detectTapGestures(
                        onTap = {
                            if (scaleAnim.value <= 1.05f) {
                                onSingleTap()
                            }
                        },
                        onDoubleTap = { tap ->
                            scope.launch {
                                if (scaleAnim.value > 1.25f) {
                                    launch { scaleAnim.animateTo(1f, tween(200)) }
                                    launch { offsetXAnim.animateTo(0f, tween(200)) }
                                    launch { offsetYAnim.animateTo(0f, tween(200)) }
                                    onScaleChanged(1f)
                                } else {
                                    val targetScale = 2.5f
                                    val bx = (vpW * (targetScale - 1f)) / 2f
                                    val by = (vpH * (targetScale - 1f)) / 2f
                                    val tx = ((vpW / 2f - tap.x) * (targetScale - 1f)).coerceIn(-bx, bx)
                                    val ty = ((vpH / 2f - tap.y) * (targetScale - 1f)).coerceIn(-by, by)
                                    launch { scaleAnim.animateTo(targetScale, tween(220)) }
                                    launch { offsetXAnim.animateTo(tx, tween(220)) }
                                    launch { offsetYAnim.animateTo(ty, tween(220)) }
                                    onScaleChanged(targetScale)
                                }
                            }
                        },
                    )
                }
                .pointerInput(entry.link, vpW, vpH) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalX = 0f
                        var totalY = 0f
                        var draggingDown = false
                        var transforming = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break

                            if (pressed.size >= 2 || scaleAnim.value > 1.02f) {
                                transforming = true
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                val nextScale = (scaleAnim.value * zoom).coerceIn(1f, 5f)
                                val bx = (vpW * (nextScale - 1f)) / 2f
                                val by = (vpH * (nextScale - 1f)) / 2f
                                val nextX = if (nextScale <= 1.01f) 0f else (offsetXAnim.value + pan.x).coerceIn(-bx, bx)
                                val nextY = if (nextScale <= 1.01f) 0f else (offsetYAnim.value + pan.y).coerceIn(-by, by)
                                scope.launch {
                                    scaleAnim.snapTo(nextScale)
                                    offsetXAnim.snapTo(nextX)
                                    offsetYAnim.snapTo(nextY)
                                }
                                onScaleChanged(nextScale)
                                event.changes.forEach { it.consume() }
                            } else if (!transforming) {
                                val change = pressed.first()
                                val delta = change.position - change.previousPosition
                                totalX += delta.x
                                totalY += delta.y

                                if (!draggingDown &&
                                    change.id == down.id &&
                                    abs(totalY) > touchSlop &&
                                    abs(totalY) > abs(totalX) * 1.2f &&
                                    totalY > 0f
                                ) {
                                    draggingDown = true
                                }
                                if (draggingDown) {
                                    change.consume()
                                    onDismissDrag(totalY)
                                }
                            }
                        }

                        if (draggingDown) {
                            onDismissDragEnd()
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val loaded = bmp
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = entry.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = scaleAnim.value * dragScale
                            scaleX = s
                            scaleY = s
                            translationX = offsetXAnim.value
                            translationY = offsetYAnim.value + if (isActivePage) dismissDragY else 0f
                        },
                )
            } else {
                Text(
                    text = "加载中…",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.65f),
                )
            }
        }
    }
}

@Composable
private fun DesktopModalLightboxDialog(
    entries: List<LightboxImageEntry>,
    initialIndex: Int,
    activeNotePath: String?,
    vaultPath: String?,
    onDismiss: () -> Unit,
) {
    val c = LocalObsidianColors.current
    var currentIndex by remember { mutableStateOf(initialIndex) }
    val entry = entries[currentIndex]
    var scale by remember(currentIndex) { mutableStateOf(1f) }
    var offset by remember(currentIndex) { mutableStateOf(Offset.Zero) }

    val bmp by produceState<ImageBitmap?>(
        initialValue = entry.preloaded,
        key1 = entry.link,
        key2 = activeNotePath,
        key3 = vaultPath,
    ) {
        if (entry.preloaded == null) {
            value = withContext(Dispatchers.IO) {
                loadCachedImageBitmap(entry.link, activeNotePath, vaultPath)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onDismiss() },
            contentAlignment = Alignment.Center,
        ) {
            val activeBmp = bmp ?: entries[initialIndex].preloaded
            val maxCardW = minOf(maxWidth * 0.84f, 900.dp)
            val maxCardH = minOf(maxHeight * 0.88f, 820.dp)
            val headerH = 44.dp
            val innerPad = 12.dp
            val availImgW = (maxCardW - innerPad * 2).coerceAtLeast(180.dp)
            val availImgH = (maxCardH - headerH - innerPad * 2 - 1.dp).coerceAtLeast(180.dp)
            val imgAspect = if (activeBmp != null && activeBmp.height > 0) {
                activeBmp.width.toFloat() / activeBmp.height.toFloat()
            } else {
                1f
            }

            var fitW = availImgW
            var fitH = fitW / imgAspect
            if (fitH > availImgH) {
                fitH = availImgH
                fitW = fitH * imgAspect
            }
            if (fitW > availImgW) {
                fitW = availImgW
                fitH = fitW / imgAspect
            }
            val cardW = (fitW + innerPad * 2).coerceIn(minOf(maxCardW, 320.dp), maxCardW)
            val cardH = (fitH + headerH + innerPad * 2 + 1.dp).coerceIn(minOf(maxCardH, 260.dp), maxCardH)

            Column(
                modifier = Modifier
                    .width(cardW)
                    .height(cardH)
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.surfaceHigh)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {},
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerH)
                        .padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (entries.size > 1) {
                        Text(
                            text = "${currentIndex + 1} / ${entries.size}",
                            fontSize = 11.5.sp,
                            color = c.textMuted,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                    ToolbarIconButton(
                        icon = ObsidianIcons.Close,
                        contentDescription = "关闭预览",
                        size = 30.dp,
                        iconSize = 15.dp,
                        onClick = onDismiss,
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = c.border.copy(alpha = 0.6f))

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(c.canvas)
                        .padding(innerPad)
                        .clip(RoundedCornerShape(10.dp))
                        .clipToBounds(),
                    contentAlignment = Alignment.Center,
                ) {
                    val vpW = constraints.maxWidth.toFloat()
                    val vpH = constraints.maxHeight.toFloat()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(currentIndex, vpW, vpH) {
                                detectTapGestures(
                                    onDoubleTap = { tap ->
                                        if (scale > 1.2f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            val next = 2.2f
                                            val bx = (vpW * (next - 1f)) / 2f
                                            val by = (vpH * (next - 1f)) / 2f
                                            scale = next
                                            offset = Offset(
                                                x = ((vpW / 2f - tap.x) * (next - 1f)).coerceIn(-bx, bx),
                                                y = ((vpH / 2f - tap.y) * (next - 1f)).coerceIn(-by, by),
                                            )
                                        }
                                    },
                                )
                            }
                            .pointerInput(currentIndex, vpW, vpH) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                    scale = nextScale
                                    if (nextScale <= 1.01f) {
                                        offset = Offset.Zero
                                    } else {
                                        val boundX = (vpW * (nextScale - 1f)) / 2f
                                        val boundY = (vpH * (nextScale - 1f)) / 2f
                                        offset = Offset(
                                            x = (offset.x + pan.x).coerceIn(-boundX, boundX),
                                            y = (offset.y + pan.y).coerceIn(-boundY, boundY),
                                        )
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val loaded = bmp
                        if (loaded != null) {
                            Image(
                                bitmap = loaded,
                                contentDescription = entry.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offset.x
                                        translationY = offset.y
                                    },
                            )
                        } else {
                            Text("加载中…", fontSize = 12.5.sp, color = c.textMuted)
                        }
                    }

                    if (entries.size > 1) {
                        if (currentIndex > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 6.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(c.popupSurface.copy(alpha = 0.85f))
                                    .border(1.dp, c.popupBorder, CircleShape)
                                    .clickable { currentIndex -= 1 },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = ObsidianIcons.ArrowLeft,
                                    contentDescription = "上一张",
                                    tint = c.textPrimary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        if (currentIndex < entries.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 6.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(c.popupSurface.copy(alpha = 0.85f))
                                    .border(1.dp, c.popupBorder, CircleShape)
                                    .clickable { currentIndex += 1 },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = ObsidianIcons.ArrowRight,
                                    contentDescription = "下一张",
                                    tint = c.textPrimary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Live-Styled Document Editor (VisualTransformation with 1:1 OffsetMapping)
// ---------------------------------------------------------------------------

class MarkdownLiveVisualTransformation(
    private val c: ObsidianColors,
    private val isMobile: Boolean,
    private val findQuery: String = "",
    private val activeMatchRange: IntRange? = null,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            text = buildLiveStyledMarkdown(text.text, c, isMobile, findQuery, activeMatchRange),
            offsetMapping = OffsetMapping.Identity,
        )
    }
}

private val liveFencePattern = Regex("^\\s{0,3}(`{3,}|~{3,})")
private val liveHeadingPattern = Regex("^(#{1,6})(\\s+)(.*)$")
private val liveQuotePattern = Regex("^(\\s*>+\\s?)(.*)$")
private val liveHrPattern = Regex("^\\s*(?:---+|\u2014+|\\*\\*\\*+|___+)\\s*$")
private val liveListMarkerPattern = Regex("^(\\s*(?:[-*+]\\s+\\[[ xX]]\\s+|[-*+]\\s+|\\d+\\.\\s+))")
private val liveTableSepPattern = Regex("^\\s*\\|?[\\s:\\-|]+\\|?[\\s:\\-|]*$")
private val liveInlineCodePattern = Regex("(`)([^`]+)(`)")
private val liveBoldItalicPattern = Regex("(\\*\\*\\*)(.+?)(\\*\\*\\*)")
private val liveBoldPattern = Regex("(\\*\\*)(.+?)(\\*\\*)")
private val liveItalicPattern = Regex("(?<!\\*)(\\*)([^*\\n]+)(\\*)(?!\\*)")
private val liveStrikePattern = Regex("(~~)(.+?)(~~)")
private val liveEmbedPattern = Regex("(!\\[\\[)([^\\]|]+)(?:(\\|)([^\\]]+))?(]])")
private val liveWikilinkPattern = Regex("(?<!!)(\\[\\[)([^\\]|]+)(?:(\\|)([^\\]]+))?(]])")
private val liveStdLinkPattern = Regex("(?<!!)(\\[)([^\\]]+)(]\\()([^)]+)(\\))")
private val liveTagPattern = Regex("(?:^|[\\s(\\[{,，。；;])(#([\\p{L}\\p{N}_\\-/]+))")
private val liveDigitsOnly = Regex("^\\d+$")

internal fun buildLiveStyledMarkdown(
    text: String,
    c: ObsidianColors,
    isMobile: Boolean = false,
    findQuery: String = "",
    activeMatchRange: IntRange? = null,
): AnnotatedString = buildAnnotatedString {
    append(text)
    if (text.isEmpty()) return@buildAnnotatedString

    val mutedSyntax = SpanStyle(color = c.textMuted.copy(alpha = 0.40f))
    val codeFontSize = if (isMobile) 14.5.sp else 13.5.sp
    val tableFontSize = if (isMobile) 14.sp else 13.5.sp

    var activeFence: Char? = null
    var lineStart = 0
    val len = text.length

    while (lineStart <= len) {
        val nextNl = text.indexOf('\n', lineStart)
        val lineEnd = if (nextNl < 0) len else nextNl
        val line = text.substring(lineStart, lineEnd)

        val fenceMatch = liveFencePattern.find(line)
        if (fenceMatch != null) {
            val marker = fenceMatch.groupValues[1][0]
            activeFence = when {
                activeFence == null -> marker
                activeFence == marker -> null
                else -> activeFence
            }
            addStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = codeFontSize,
                    color = c.textMuted.copy(alpha = 0.65f),
                ),
                lineStart,
                lineEnd,
            )
        } else if (activeFence != null) {
            addStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = codeFontSize,
                    color = c.textSecondary,
                ),
                lineStart,
                lineEnd,
            )
        } else if (liveHrPattern.matches(line)) {
            addStyle(mutedSyntax, lineStart, lineEnd)
        } else {
            val heading = liveHeadingPattern.find(line)
            val isTableLine = line.trimStart().startsWith('|') && line.count { it == '|' } >= 2
            when {
                heading != null -> {
                    val level = heading.groupValues[1].length
                    val markerLen = heading.groupValues[1].length + heading.groupValues[2].length
                    val headingSize = when (level) {
                        1 -> if (isMobile) 25.sp else 26.sp
                        2 -> 20.5.sp
                        3 -> if (isMobile) 18.sp else 17.5.sp
                        4 -> 16.sp
                        5 -> 15.sp
                        else -> 14.sp
                    }
                    addStyle(
                        SpanStyle(
                            fontSize = 13.sp,
                            color = c.textMuted.copy(alpha = 0.40f),
                            fontWeight = FontWeight.Normal,
                        ),
                        lineStart,
                        lineStart + markerLen,
                    )
                    addStyle(
                        SpanStyle(
                            fontSize = headingSize,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary,
                        ),
                        lineStart + markerLen,
                        lineEnd,
                    )
                    applyInlineStyles(line, lineStart + markerLen, c, markerLen)
                }
                isTableLine -> {
                    val isSep = liveTableSepPattern.matches(line)
                    addStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = tableFontSize,
                            color = if (isSep) c.textMuted.copy(alpha = 0.55f) else c.textPrimary,
                        ),
                        lineStart,
                        lineEnd,
                    )
                    if (!isSep) {
                        for (i in line.indices) {
                            if (line[i] == '|') {
                                addStyle(
                                    SpanStyle(color = c.textMuted.copy(alpha = 0.5f)),
                                    lineStart + i,
                                    lineStart + i + 1,
                                )
                            }
                        }
                        applyInlineStyles(line, lineStart, c, 0)
                    }
                }
                else -> {
                    val quote = liveQuotePattern.find(line)
                    if (quote != null) {
                        val prefixLen = quote.groupValues[1].length
                        addStyle(
                            SpanStyle(
                                color = c.accent.copy(alpha = 0.65f),
                                fontWeight = FontWeight.Bold,
                            ),
                            lineStart,
                            lineStart + prefixLen,
                        )
                        addStyle(
                            SpanStyle(color = c.textSecondary),
                            lineStart + prefixLen,
                            lineEnd,
                        )
                    }
                    val listMatch = liveListMarkerPattern.find(line)
                    if (listMatch != null) {
                        addStyle(
                            SpanStyle(
                                color = c.accent,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            lineStart,
                            lineStart + listMatch.value.length,
                        )
                    }
                    applyInlineStyles(line, lineStart, c, 0)
                }
            }
        }

        if (nextNl < 0) break
        lineStart = nextNl + 1
    }

    if (findQuery.isNotEmpty()) {
        val needle = findQuery
        var searchFrom = 0
        while (searchFrom < len) {
            val idx = text.indexOf(needle, startIndex = searchFrom, ignoreCase = true)
            if (idx < 0) break
            val matchEnd = (idx + needle.length).coerceAtMost(len)
            addStyle(
                SpanStyle(background = c.accent.copy(alpha = 0.22f)),
                idx,
                matchEnd,
            )
            searchFrom = idx + needle.length.coerceAtLeast(1)
        }
        if (activeMatchRange != null) {
            val s = activeMatchRange.first.coerceIn(0, len)
            val e = (activeMatchRange.last + 1).coerceIn(s, len)
            if (e > s) {
                addStyle(
                    SpanStyle(
                        background = c.accent.copy(alpha = 0.48f),
                        fontWeight = FontWeight.SemiBold,
                    ),
                    s,
                    e,
                )
            }
        }
    }
}

private fun AnnotatedString.Builder.applyInlineStyles(
    line: String,
    baseOffset: Int,
    c: ObsidianColors,
    fromIdx: Int,
) {
    val muted = SpanStyle(color = c.textMuted.copy(alpha = 0.38f))
    val sub = if (fromIdx == 0) line else line.substring(fromIdx)

    val codeRanges = mutableListOf<IntRange>()
    for (m in liveInlineCodePattern.findAll(sub)) {
        codeRanges.add(m.range)
        val s = baseOffset + m.range.first
        val e = baseOffset + m.range.last + 1
        addStyle(
            SpanStyle(
                fontFamily = FontFamily.Monospace,
                color = c.accent,
                background = c.codeBackground,
            ),
            s,
            e,
        )
        addStyle(muted, s, s + 1)
        addStyle(muted, e - 1, e)
    }

    fun overlapsCode(range: IntRange): Boolean =
        codeRanges.any { it.first <= range.last && range.first <= it.last }

    val boldItalicRanges = mutableListOf<IntRange>()
    for (m in liveBoldItalicPattern.findAll(sub)) {
        if (overlapsCode(m.range)) continue
        boldItalicRanges.add(m.range)
        val s = baseOffset + m.range.first
        val e = baseOffset + m.range.last + 1
        addStyle(muted, s, s + 3)
        addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic), s + 3, e - 3)
        addStyle(muted, e - 3, e)
    }

    fun overlapsBoldItalic(range: IntRange): Boolean =
        boldItalicRanges.any { it.first <= range.last && range.first <= it.last }

    for (m in liveBoldPattern.findAll(sub)) {
        if (overlapsCode(m.range) || overlapsBoldItalic(m.range)) continue
        val s = baseOffset + m.range.first
        val e = baseOffset + m.range.last + 1
        addStyle(muted, s, s + 2)
        addStyle(SpanStyle(fontWeight = FontWeight.Bold), s + 2, e - 2)
        addStyle(muted, e - 2, e)
    }

    for (m in liveItalicPattern.findAll(sub)) {
        if (overlapsCode(m.range) || overlapsBoldItalic(m.range)) continue
        val s = baseOffset + m.range.first
        val e = baseOffset + m.range.last + 1
        addStyle(muted, s, s + 1)
        addStyle(SpanStyle(fontStyle = FontStyle.Italic), s + 1, e - 1)
        addStyle(muted, e - 1, e)
    }

    for (m in liveStrikePattern.findAll(sub)) {
        if (overlapsCode(m.range)) continue
        val s = baseOffset + m.range.first
        val e = baseOffset + m.range.last + 1
        addStyle(muted, s, s + 2)
        addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = c.textSecondary), s + 2, e - 2)
        addStyle(muted, e - 2, e)
    }

    for (m in liveEmbedPattern.findAll(sub)) {
        if (overlapsCode(m.range)) continue
        val s = baseOffset + m.range.first
        val e = baseOffset + m.range.last + 1
        addStyle(muted, s, s + 3)
        addStyle(SpanStyle(color = c.accent), s + 3, e - 2)
        addStyle(muted, e - 2, e)
    }

    for (m in liveWikilinkPattern.findAll(sub)) {
        if (overlapsCode(m.range)) continue
        val s = baseOffset + m.range.first
        val e = baseOffset + m.range.last + 1
        addStyle(muted, s, s + 2)
        addStyle(SpanStyle(color = c.accent), s + 2, e - 2)
        addStyle(muted, e - 2, e)
    }

    for (m in liveStdLinkPattern.findAll(sub)) {
        if (overlapsCode(m.range)) continue
        val gBracket = m.groups[1]!!
        val gLabel = m.groups[2]!!
        val gMid = m.groups[3]!!
        val gEnd = m.groups[5]!!
        val linkMuted = SpanStyle(color = c.textMuted.copy(alpha = 0.45f))
        addStyle(linkMuted, baseOffset + gBracket.range.first, baseOffset + gBracket.range.last + 1)
        addStyle(
            SpanStyle(color = c.accent, textDecoration = TextDecoration.Underline),
            baseOffset + gLabel.range.first,
            baseOffset + gLabel.range.last + 1,
        )
        addStyle(linkMuted, baseOffset + gMid.range.first, baseOffset + gEnd.range.last + 1)
    }

    if (fromIdx == 0) {
        for (m in liveTagPattern.findAll(sub)) {
            val tagGroup = m.groups[1] ?: continue
            val tagName = m.groups[2]?.value ?: continue
            if (liveDigitsOnly.matches(tagName) || overlapsCode(tagGroup.range)) continue
            addStyle(
                SpanStyle(color = c.accent),
                baseOffset + tagGroup.range.first,
                baseOffset + tagGroup.range.last + 1,
            )
        }
    }
}
