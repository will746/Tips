package com.tips.app.ui

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize

/** Shared MD3 Expressive spring-physics motion tokens for Tips. */
object TipsMotion {
    val SnappySpring: SpringSpec<Float> = spring(dampingRatio = 0.72f, stiffness = 700f)
    val BouncySpring: SpringSpec<Float> = spring(dampingRatio = 0.58f, stiffness = 560f)
    val GentleSizeSpring: SpringSpec<IntSize> = spring(dampingRatio = 0.86f, stiffness = 480f)
    val ChevronSpring: SpringSpec<Float> = spring(dampingRatio = 0.68f, stiffness = 540f)
    val PopoverScaleSpring: SpringSpec<Float> = spring(dampingRatio = 0.74f, stiffness = 860f)
}

/** GPU-only elastic press scale modifier — zero layout pass cost. */
fun Modifier.springPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.93f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = TipsMotion.BouncySpring,
        label = "springPressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
