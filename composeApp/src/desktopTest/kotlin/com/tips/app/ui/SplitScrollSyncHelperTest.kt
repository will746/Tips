package com.tips.app.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SplitScrollSyncHelperTest {

    @Test
    fun proportionalMappingWithoutAnchors() {
        assertEquals(0, SplitScrollSyncHelper.mapScrollPosition(0, 1000, 2000))
        assertEquals(500, SplitScrollSyncHelper.mapScrollPosition(250, 1000, 2000))
        assertEquals(1000, SplitScrollSyncHelper.mapScrollPosition(500, 1000, 2000))
        assertEquals(2000, SplitScrollSyncHelper.mapScrollPosition(1000, 1000, 2000))
        assertEquals(0, SplitScrollSyncHelper.mapScrollPosition(-50, 1000, 2000))
        assertEquals(2000, SplitScrollSyncHelper.mapScrollPosition(1500, 1000, 2000))
    }

    @Test
    fun anchorInterpolatedMappingHandlesMismatchedSectionHeights() {
        val editorToPreview = listOf(200f to 700f)
        // Exact anchor hit
        assertEquals(700, SplitScrollSyncHelper.mapScrollPosition(200, 1000, 1000, editorToPreview))
        // Midpoint before anchor: 100 / 200 * 700 = 350
        assertEquals(350, SplitScrollSyncHelper.mapScrollPosition(100, 1000, 1000, editorToPreview))
        // Midpoint after anchor: 700 + (600 - 200) / (1000 - 200) * (1000 - 700) = 850
        assertEquals(850, SplitScrollSyncHelper.mapScrollPosition(600, 1000, 1000, editorToPreview))

        // Symmetric inverse mapping
        val previewToEditor = editorToPreview.map { (e, p) -> p to e }
        assertEquals(200, SplitScrollSyncHelper.mapScrollPosition(700, 1000, 1000, previewToEditor))
        assertEquals(100, SplitScrollSyncHelper.mapScrollPosition(350, 1000, 1000, previewToEditor))
        assertEquals(600, SplitScrollSyncHelper.mapScrollPosition(850, 1000, 1000, previewToEditor))
    }

    @Test
    fun nonMonotonicAndOutOfRangeAnchorsAreFiltered() {
        val noisyAnchors = listOf(
            -10f to 50f,
            300f to 400f,
            250f to 500f, // non-monotonic source
            600f to 350f, // non-monotonic target
            800f to 1200f, // target out of bounds
            1000f to 900f, // source at max
        )
        var prev = -1
        for (s in 0..1000 step 50) {
            val mapped = SplitScrollSyncHelper.mapScrollPosition(s, 1000, 1000, noisyAnchors)
            assertTrue(mapped >= prev, "Mapping must be monotonic: at s=$s got $mapped < $prev")
            prev = mapped
        }
        assertEquals(400, SplitScrollSyncHelper.mapScrollPosition(300, 1000, 1000, noisyAnchors))
        assertEquals(1000, SplitScrollSyncHelper.mapScrollPosition(1000, 1000, 1000, noisyAnchors))
    }

    @Test
    fun zeroMaxScrollReturnsZero() {
        assertEquals(0, SplitScrollSyncHelper.mapScrollPosition(100, 0, 1000))
        assertEquals(0, SplitScrollSyncHelper.mapScrollPosition(100, 1000, 0))
        assertEquals(0, SplitScrollSyncHelper.mapScrollPosition(0, 0, 0))
    }

    @Test
    fun computeSyncedPaneOffsetsWhenPreviewIsTaller() {
        val anchors = listOf(200f to 700f)
        // Preview is taller (1200 > 800), so preview moves 1:1 with masterScroll
        assertEquals(0 to 0, SplitScrollSyncHelper.computeSyncedPaneOffsets(0, 1200, 800, 1200, anchors))
        assertEquals(200 to 700, SplitScrollSyncHelper.computeSyncedPaneOffsets(700, 1200, 800, 1200, anchors))
        assertEquals(100 to 350, SplitScrollSyncHelper.computeSyncedPaneOffsets(350, 1200, 800, 1200, anchors))
        assertEquals(800 to 1200, SplitScrollSyncHelper.computeSyncedPaneOffsets(1200, 1200, 800, 1200, anchors))
    }

    @Test
    fun computeSyncedPaneOffsetsWhenEditorIsTaller() {
        val anchors = listOf(600f to 250f)
        // Editor is taller (1200 > 700), so editor moves 1:1 with masterScroll
        assertEquals(0 to 0, SplitScrollSyncHelper.computeSyncedPaneOffsets(0, 1200, 1200, 700, anchors))
        assertEquals(600 to 250, SplitScrollSyncHelper.computeSyncedPaneOffsets(600, 1200, 1200, 700, anchors))
        assertEquals(300 to 125, SplitScrollSyncHelper.computeSyncedPaneOffsets(300, 1200, 1200, 700, anchors))
        assertEquals(1200 to 700, SplitScrollSyncHelper.computeSyncedPaneOffsets(1200, 1200, 1200, 700, anchors))
    }

    @Test
    fun computeSyncedPaneOffsetsWhenOnePaneDoesNotOverflow() {
        assertEquals(0 to 0, SplitScrollSyncHelper.computeSyncedPaneOffsets(0, 500, 0, 500))
        assertEquals(0 to 250, SplitScrollSyncHelper.computeSyncedPaneOffsets(250, 500, 0, 500))
        assertEquals(0 to 500, SplitScrollSyncHelper.computeSyncedPaneOffsets(500, 500, 0, 500))

        assertEquals(250 to 0, SplitScrollSyncHelper.computeSyncedPaneOffsets(250, 500, 500, 0))
    }

    @Test
    fun mapEditorYToMasterScrollRoundTripsWithComputeSyncedPaneOffsets() {
        val anchors = listOf(200f to 700f, 500f to 950f)
        val editorMax = 800
        val previewMax = 1200
        val masterMax = 1200
        for (targetEditorY in listOf(0, 100, 200, 350, 500, 650, 800)) {
            val master = SplitScrollSyncHelper.mapEditorYToMasterScroll(
                editorY = targetEditorY,
                editorMax = editorMax,
                previewMax = previewMax,
                masterMax = masterMax,
                editorToPreviewAnchors = anchors,
            )
            val (actualEditorY, _) = SplitScrollSyncHelper.computeSyncedPaneOffsets(
                masterScroll = master,
                masterMax = masterMax,
                editorMax = editorMax,
                previewMax = previewMax,
                editorToPreviewAnchors = anchors,
            )
            assertTrue(
                kotlin.math.abs(actualEditorY - targetEditorY) <= 1,
                "Expected round-trip near $targetEditorY via master=$master, got $actualEditorY",
            )
        }
    }

    @Test
    fun matchHeadingAnchorsPairsExactTitlesAndIgnoresHashesWhitespaceCase() {
        val editor = listOf(
            "Overview" to 100f,
            "API  Details" to 420f,
            "FAQ" to 800f,
        )
        val preview = listOf(
            "# overview" to 120f,
            "##  api details  ##" to 680f,
            "### faq" to 1100f,
        )
        assertEquals(
            listOf(100f to 120f, 420f to 680f, 800f to 1100f),
            SplitScrollSyncHelper.matchHeadingAnchors(editor, preview),
        )
    }

    @Test
    fun matchHeadingAnchorsSkipsMissingOrExtraHeadingsWithoutSkewingLaterAnchors() {
        val editor = listOf(
            "Intro" to 80f,
            "Extra Editor Only" to 220f,
            "Details" to 400f,
            "Summary" to 760f,
        )
        val preview = listOf(
            "# Intro" to 90f,
            "## Extra Preview Only" to 250f,
            "## Details" to 600f,
            "## Summary" to 980f,
        )
        assertEquals(
            listOf(80f to 90f, 400f to 600f, 760f to 980f),
            SplitScrollSyncHelper.matchHeadingAnchors(editor, preview),
        )
    }

    @Test
    fun matchHeadingAnchorsPreservesDuplicateHeadingOrder() {
        val editor = listOf(
            "Notes" to 100f,
            "Body" to 300f,
            "Notes" to 600f,
        )
        val preview = listOf(
            "## Notes" to 150f,
            "## Body" to 450f,
            "## Notes" to 900f,
        )
        assertEquals(
            listOf(100f to 150f, 300f to 450f, 600f to 900f),
            SplitScrollSyncHelper.matchHeadingAnchors(editor, preview),
        )
    }
}
