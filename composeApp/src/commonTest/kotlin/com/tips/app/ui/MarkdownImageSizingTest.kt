package com.tips.app.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class MarkdownImageSizingTest {

    @Test
    fun inlineImagePlaceholderNeverExceedsContainerOnHighDpiAndroid() {
        val density = Density(density = 3.0f, fontScale = 1.2f)
        val containerSize = Size(972f, 2000f)
        val intrinsicImageSize = Size(1280f, 1706f)

        val spSize = computePlaceholderSizeSp(
            density = density,
            containerSize = containerSize,
            intrinsicImageSize = intrinsicImageSize,
            isMobile = true,
        )

        val renderedWidthPx = with(density) { spSize.width.sp.toPx() }
        val renderedHeightPx = with(density) { spSize.height.sp.toPx() }
        val maxHeightPx = with(density) { 520.dp.toPx() }

        assertTrue(renderedWidthPx <= containerSize.width + 0.5f, "renderedWidthPx=$renderedWidthPx > container=${containerSize.width}")
        assertTrue(renderedHeightPx <= maxHeightPx + 0.5f, "renderedHeightPx=$renderedHeightPx > maxHeightPx=$maxHeightPx")

        val expectedAspect = intrinsicImageSize.width / intrinsicImageSize.height
        val actualAspect = renderedWidthPx / renderedHeightPx
        assertTrue(abs(expectedAspect - actualAspect) < 0.01f, "expectedAspect=$expectedAspect, actualAspect=$actualAspect")
    }
}
