package com.tips.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tips.app.platform.PlatformBridge
import com.tips.app.theme.LocalObsidianColors

/** 17 Markdown formatting styles dynamically ordered by user usage frequency after pinned H1–H4. */
internal enum class MdFormatTool(val id: String, val label: String) {
    BOLD("bold", "B"),
    ITALIC("italic", "I"),
    STRIKE("strike", "S"),
    BOLD_ITALIC("bold_italic", "BI"),
    BULLET("bullet", "• 列表"),
    ORDERED("ordered", "1. 编号"),
    TODO("todo", "☐ 待办"),
    QUOTE("quote", "> 引用"),
    INLINE_CODE("inline_code", "`行内`"),
    CODE_BLOCK("code_block", "代码块"),
    TABLE("table", "表格"),
    LINK("link", "链接"),
    WIKILINK("wikilink", "[[]]"),
    IMAGE("image", "插图"),
    TAG("tag", "#标签"),
    CALLOUT("callout", "提示框"),
    HR("hr", "分割线"),
}

internal object MdToolbarFreqStore {
    const val PREF_KEY = "md_toolbar_freq"

    fun encodeFrequencies(counts: Map<String, Int>): String =
        counts.entries
            .filter { it.key.isNotBlank() && it.value > 0 }
            .sortedByDescending { it.value }
            .joinToString(",") { "${it.key}:${it.value}" }

    private val validIds: Set<String> = MdFormatTool.entries.map { it.id }.toSet()

    fun decodeFrequencies(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        val result = linkedMapOf<String, Int>()
        for (entry in raw.split(',')) {
            val parts = entry.split(':')
            if (parts.size != 2) continue
            val id = parts[0].trim()
            val count = parts[1].trim().toIntOrNull() ?: continue
            if (id in validIds && count > 0) {
                result[id] = count
            }
        }
        return result
    }

    fun sortToolsByFrequency(counts: Map<String, Int>): List<MdFormatTool> =
        MdFormatTool.entries.sortedWith(
            compareByDescending<MdFormatTool> { counts[it.id] ?: 0 }
                .thenBy { it.ordinal },
        )

    fun load(): Map<String, Int> = decodeFrequencies(PlatformBridge.loadPref(PREF_KEY, ""))

    fun save(counts: Map<String, Int>) {
        PlatformBridge.savePref(PREF_KEY, encodeFrequencies(counts))
    }
}

private val existingHeadingPrefixRegex = Regex("^(#{1,6})\\s+")
private val orderedListPrefixRegex = Regex("^\\s*(\\d+)\\.\\s+")

internal fun applyHeadingPrefix(
    text: String,
    selection: TextRange,
    level: Int,
): Pair<String, TextRange> {
    val safeLevel = level.coerceIn(1, 6)
    val cursor = selection.start.coerceIn(0, text.length)
    val lineStart = if (cursor == 0) 0 else text.lastIndexOf('\n', cursor - 1) + 1
    val nextNl = text.indexOf('\n', lineStart)
    val lineEnd = if (nextNl < 0) text.length else nextNl
    val line = text.substring(lineStart, lineEnd)

    val newPrefix = "#".repeat(safeLevel) + " "
    val match = existingHeadingPrefixRegex.find(line)
    return if (match != null) {
        val existingLen = match.value.length
        val existingLevel = match.groupValues[1].length
        if (existingLevel == safeLevel) {
            // Same heading level: toggle off
            val updated = text.removeRange(lineStart, lineStart + existingLen)
            val newCursor = (cursor - existingLen).coerceIn(lineStart, updated.length)
            updated to TextRange(newCursor)
        } else {
            // Different heading level: replace cleanly instead of stacking
            val updated = text.replaceRange(lineStart, lineStart + existingLen, newPrefix)
            val delta = newPrefix.length - existingLen
            val newCursor = (cursor + delta).coerceIn(lineStart + newPrefix.length, updated.length)
            updated to TextRange(newCursor)
        }
    } else {
        val updated = text.replaceRange(lineStart, lineStart, newPrefix)
        updated to TextRange((cursor + newPrefix.length).coerceAtMost(updated.length))
    }
}

internal fun toggleLinePrefix(
    text: String,
    selection: TextRange,
    prefix: String,
): Pair<String, TextRange> {
    val cursor = selection.start.coerceIn(0, text.length)
    val lineStart = if (cursor == 0) 0 else text.lastIndexOf('\n', cursor - 1) + 1
    val nextNl = text.indexOf('\n', lineStart)
    val lineEnd = if (nextNl < 0) text.length else nextNl
    val line = text.substring(lineStart, lineEnd)
    return if (line.startsWith(prefix)) {
        val updated = text.removeRange(lineStart, lineStart + prefix.length)
        val newCursor = (cursor - prefix.length).coerceIn(lineStart, updated.length)
        updated to TextRange(newCursor)
    } else {
        val updated = text.replaceRange(lineStart, lineStart, prefix)
        updated to TextRange((cursor + prefix.length).coerceAtMost(updated.length))
    }
}

internal fun applyOrderedListPrefix(
    text: String,
    selection: TextRange,
): Pair<String, TextRange> {
    val cursor = selection.start.coerceIn(0, text.length)
    val lineStart = if (cursor == 0) 0 else text.lastIndexOf('\n', cursor - 1) + 1
    var number = 1
    if (lineStart > 0) {
        val prevEnd = lineStart - 1
        val prevStart = if (prevEnd == 0) 0 else text.lastIndexOf('\n', prevEnd - 1) + 1
        val prevLine = text.substring(prevStart, prevEnd)
        orderedListPrefixRegex.find(prevLine)?.groupValues?.get(1)?.toIntOrNull()?.let { prevNum ->
            number = prevNum + 1
        }
    }
    val prefix = "$number. "
    val updated = text.replaceRange(lineStart, lineStart, prefix)
    return updated to TextRange((cursor + prefix.length).coerceAtMost(updated.length))
}

internal fun applyMarkdownTool(
    tool: MdFormatTool,
    text: String,
    selection: TextRange,
): Pair<String, TextRange> {
    fun wrap(prefix: String, suffix: String, placeholder: String = ""): Pair<String, TextRange> {
        val start = selection.start.coerceIn(0, text.length)
        val end = selection.end.coerceIn(start, text.length)
        val inner = text.substring(start, end).ifEmpty { placeholder }
        val replacement = "$prefix$inner$suffix"
        val updated = text.replaceRange(start, end, replacement)
        val nextSel = if (start == end && placeholder.isNotEmpty()) {
            TextRange(start + prefix.length, start + prefix.length + inner.length)
        } else {
            TextRange(start + replacement.length)
        }
        return updated to nextSel
    }

    fun insertBlock(block: String, selectPlaceholder: String? = null): Pair<String, TextRange> {
        val start = selection.start.coerceIn(0, text.length)
        val end = selection.end.coerceIn(start, text.length)
        val leading = if (start > 0 && text[start - 1] != '\n') "\n\n" else if (start > 1 && text[start - 2] != '\n') "\n" else ""
        val trailing = if (end < text.length && text[end] != '\n') "\n\n" else "\n"
        val full = "$leading$block$trailing"
        val updated = text.replaceRange(start, end, full)
        val nextSel = if (selectPlaceholder != null) {
            val phIdx = block.indexOf(selectPlaceholder)
            if (phIdx >= 0) {
                val phStart = start + leading.length + phIdx
                TextRange(phStart, phStart + selectPlaceholder.length)
            } else {
                TextRange(start + full.length)
            }
        } else {
            TextRange(start + full.length)
        }
        return updated to nextSel
    }

    return when (tool) {
        MdFormatTool.BOLD -> wrap("**", "**", "粗体")
        MdFormatTool.ITALIC -> wrap("*", "*", "斜体")
        MdFormatTool.STRIKE -> wrap("~~", "~~", "删除线")
        MdFormatTool.BOLD_ITALIC -> wrap("***", "***", "粗斜体")
        MdFormatTool.BULLET -> toggleLinePrefix(text, selection, "- ")
        MdFormatTool.ORDERED -> applyOrderedListPrefix(text, selection)
        MdFormatTool.TODO -> toggleLinePrefix(text, selection, "- [ ] ")
        MdFormatTool.QUOTE -> toggleLinePrefix(text, selection, "> ")
        MdFormatTool.INLINE_CODE -> wrap("`", "`", "code")
        MdFormatTool.CODE_BLOCK -> insertBlock("```\n// code\n```", "// code")
        MdFormatTool.TABLE -> insertBlock(
            "| 列1 | 列2 | 列3 |\n| --- | --- | --- |\n| 内容 | 内容 | 内容 |",
            "列1",
        )
        MdFormatTool.LINK -> {
            val start = selection.start.coerceIn(0, text.length)
            val end = selection.end.coerceIn(start, text.length)
            if (start < end) {
                val selected = text.substring(start, end)
                val replacement = "[$selected](https://)"
                val updated = text.replaceRange(start, end, replacement)
                val urlStart = start + selected.length + 3
                updated to TextRange(urlStart, urlStart + "https://".length)
            } else {
                val replacement = "[链接文本](https://)"
                val updated = text.replaceRange(start, end, replacement)
                updated to TextRange(start + 1, start + 1 + "链接文本".length)
            }
        }
        MdFormatTool.WIKILINK -> wrap("[[", "]]", "笔记名")
        MdFormatTool.IMAGE -> wrap("![[", "]]", "图片.png")
        MdFormatTool.TAG -> wrap("#", " ", "标签")
        MdFormatTool.CALLOUT -> insertBlock("> [!NOTE]\n> 提示内容", "提示内容")
        MdFormatTool.HR -> insertBlock("---")
    }
}

@Composable
fun MarkdownToolbar(
    currentText: String,
    selection: TextRange,
    onApply: (String, TextRange) -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    var freqMap by remember { mutableStateOf(MdToolbarFreqStore.load()) }
    val sortedTools = remember(freqMap) { MdToolbarFreqStore.sortToolsByFrequency(freqMap) }

    val barHeight = if (isMobile) 48.dp else 40.dp
    val spacing = if (isMobile) 6.dp else 4.dp

    HorizontalDivider(
        thickness = 1.dp,
        color = c.border.copy(alpha = if (c.isDark) 0.45f else 0.55f),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.sidebar)
            .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .padding(horizontal = if (isMobile) 10.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Fixed H1–H4 headings pinned at the front (never reordered)
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (level in 1..4) {
                    ToolbarPillChip(
                        label = "H$level",
                        isMobile = isMobile,
                        pinned = true,
                        textStyle = TextStyle(
                            fontSize = if (isMobile) 13.sp else 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.onSecondaryContainer,
                        ),
                        onClick = {
                            val (updated, nextSel) = applyHeadingPrefix(currentText, selection, level)
                            onApply(updated, nextSel)
                        },
                    )
                }
            }

            // Subtle vertical hairline separating pinned headings from frequency-sorted styles
            Box(
                modifier = Modifier
                    .padding(horizontal = if (isMobile) 8.dp else 7.dp)
                    .width(1.dp)
                    .height(18.dp)
                    .background(c.border.copy(alpha = 0.6f)),
            )

            // Frequency-sorted scrollable style tools
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(end = 6.dp),
            ) {
                items(sortedTools, key = { it.id }) { tool ->
                    val style = when (tool) {
                        MdFormatTool.BOLD -> TextStyle(
                            fontSize = if (isMobile) 14.sp else 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = c.textPrimary,
                        )
                        MdFormatTool.ITALIC -> TextStyle(
                            fontSize = if (isMobile) 14.sp else 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontStyle = FontStyle.Italic,
                            color = c.textPrimary,
                        )
                        MdFormatTool.STRIKE -> TextStyle(
                            fontSize = if (isMobile) 14.sp else 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            textDecoration = TextDecoration.LineThrough,
                            color = c.textPrimary,
                        )
                        MdFormatTool.BOLD_ITALIC -> TextStyle(
                            fontSize = if (isMobile) 13.5.sp else 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontStyle = FontStyle.Italic,
                            color = c.textPrimary,
                        )
                        MdFormatTool.INLINE_CODE -> TextStyle(
                            fontSize = if (isMobile) 12.5.sp else 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            color = c.accent,
                        )
                        else -> TextStyle(
                            fontSize = if (isMobile) 13.sp else 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = c.textPrimary,
                        )
                    }

                    ToolbarPillChip(
                        label = tool.label,
                        isMobile = isMobile,
                        pinned = false,
                        textStyle = style,
                        modifier = Modifier.animateItem(),
                        onClick = {
                            val (updated, nextSel) = applyMarkdownTool(tool, currentText, selection)
                            onApply(updated, nextSel)
                            val nextCounts = freqMap.toMutableMap().apply {
                                this[tool.id] = (this[tool.id] ?: 0) + 1
                            }
                            freqMap = nextCounts
                            MdToolbarFreqStore.save(nextCounts)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolbarPillChip(
    label: String,
    isMobile: Boolean,
    pinned: Boolean,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bg by animateColorAsState(
        targetValue = when {
            hovered -> c.surfaceHigh
            pinned -> c.surfaceContainer
            else -> c.surfaceContainer.copy(alpha = 0.58f)
        },
        animationSpec = tween(120),
        label = "toolbarChipBg",
    )

    Box(
        modifier = modifier
            .widthIn(min = if (isMobile) 38.dp else 30.dp)
            .height(if (isMobile) 34.dp else 28.dp)
            .springPressScale(interactionSource, pressedScale = 0.92f)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = if (isMobile) 10.dp else 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = textStyle,
            maxLines = 1,
        )
    }
}
