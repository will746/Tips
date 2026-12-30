package com.tips.app.ui

import androidx.compose.ui.text.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MarkdownToolbarTest {

    @Test
    fun headingPrefixAddsSwitchesAndTogglesOffWithoutStacking() {
        val (added, addedSel) = applyHeadingPrefix("标题内容", TextRange(4), 2)
        assertEquals("## 标题内容", added)
        assertEquals(TextRange(7), addedSel)

        val (switched, switchedSel) = applyHeadingPrefix(added, addedSel, 3)
        assertEquals("### 标题内容", switched)
        assertEquals(TextRange(8), switchedSel)

        val (toggledOff, offSel) = applyHeadingPrefix(switched, switchedSel, 3)
        assertEquals("标题内容", toggledOff)
        assertEquals(TextRange(4), offSel)
    }

    @Test
    fun frequencyStoreEncodesDecodesAndSortsByUsage() {
        val raw = "table:5,bad_entry,hr:0,link:2,image:-1,bold:5,unknown:9"
        val decoded = MdToolbarFreqStore.decodeFrequencies(raw)
        assertEquals(mapOf("table" to 5, "link" to 2, "bold" to 5), decoded)

        val encoded = MdToolbarFreqStore.encodeFrequencies(decoded)
        assertEquals(decoded, MdToolbarFreqStore.decodeFrequencies(encoded))

        val sorted = MdToolbarFreqStore.sortToolsByFrequency(decoded)
        // Tied highest counts preserve default ordinal order: BOLD before TABLE, then LINK
        assertEquals(MdFormatTool.BOLD, sorted[0])
        assertEquals(MdFormatTool.TABLE, sorted[1])
        assertEquals(MdFormatTool.LINK, sorted[2])
        assertEquals(MdFormatTool.ITALIC, sorted[3])
    }

    @Test
    fun orderedListStartsAtOneAndAutoIncrements() {
        val (first, _) = applyOrderedListPrefix("第一项", TextRange(3))
        assertEquals("1. 第一项", first)

        val text = "1. 第一项\n第二项"
        val (second, sel) = applyOrderedListPrefix(text, TextRange(text.length))
        assertEquals("1. 第一项\n2. 第二项", second)
        assertEquals(TextRange("1. 第一项\n2. 第二项".length), sel)
    }

    @Test
    fun tableAndLinkToolsInsertAndSelectExpectedPlaceholders() {
        val (tableText, tableSel) = applyMarkdownTool(MdFormatTool.TABLE, "前文", TextRange(2))
        assertTrue(tableText.contains("| 列1 | 列2 | 列3 |"))
        assertTrue(tableText.contains("| --- | --- | --- |"))
        assertEquals("列1", tableText.substring(tableSel.start, tableSel.end))

        val (emptyLink, emptyLinkSel) = applyMarkdownTool(MdFormatTool.LINK, "", TextRange(0))
        assertEquals("[链接文本](https://)", emptyLink)
        assertEquals("链接文本", emptyLink.substring(emptyLinkSel.start, emptyLinkSel.end))

        val (wrappedLink, wrappedLinkSel) = applyMarkdownTool(MdFormatTool.LINK, "官网", TextRange(0, 2))
        assertEquals("[官网](https://)", wrappedLink)
        assertEquals("https://", wrappedLink.substring(wrappedLinkSel.start, wrappedLinkSel.end))
    }
}
