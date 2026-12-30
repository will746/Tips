package com.tips.app.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InNoteFindHelperTest {

    @Test
    fun findMatchesCaseInsensitiveAcrossLines() {
        val content = "Hello Tips\nSecond line with tips and TIPS\nNo match here"
        val matches = InNoteFindHelper.findMatches(content, "tips")
        assertEquals(3, matches.size)

        assertEquals(0, matches[0].lineIndex)
        assertEquals("Tips", content.substring(matches[0].start, matches[0].end))
        assertEquals("Hello Tips", matches[0].lineText)

        assertEquals(1, matches[1].lineIndex)
        assertEquals("tips", content.substring(matches[1].start, matches[1].end))

        assertEquals(1, matches[2].lineIndex)
        assertEquals("TIPS", content.substring(matches[2].start, matches[2].end))
    }

    @Test
    fun findMatchesEmptyOrBlankQueryReturnsEmpty() {
        assertTrue(InNoteFindHelper.findMatches("some text", "").isEmpty())
        assertTrue(InNoteFindHelper.findMatches("", "abc").isEmpty())
    }

    @Test
    fun stepIndexWrapsAroundBothDirections() {
        assertEquals(0, InNoteFindHelper.stepIndex(0, 0, 1))
        assertEquals(0, InNoteFindHelper.stepIndex(2, 3, 1))
        assertEquals(2, InNoteFindHelper.stepIndex(0, 3, -1))
        assertEquals(1, InNoteFindHelper.stepIndex(0, 3, 1))
    }
}
