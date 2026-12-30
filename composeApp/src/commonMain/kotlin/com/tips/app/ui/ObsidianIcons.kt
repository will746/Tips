package com.tips.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.tips.app.theme.LocalObsidianColors

/** Crisp Lucide-style vector icons with balanced 2.15f stroke weight. */
object ObsidianIcons {
    private val stroke = SolidColor(Color.Black)

    val NewNote: ImageVector by lazy {
        ImageVector.Builder("NewNote", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                horizontalLineTo(5f)
                curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(12f)
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(18.4f, 2.6f)
                curveTo(19.2f, 1.8f, 20.6f, 1.8f, 21.4f, 2.6f)
                curveTo(22.2f, 3.4f, 22.2f, 4.8f, 21.4f, 5.6f)
                lineTo(12f, 15f)
                lineTo(8f, 16f)
                lineTo(9f, 12f)
                close()
            }
        }.build()
    }

    val NewFolder: ImageVector by lazy {
        ImageVector.Builder("NewFolder", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20f, 20f)
                curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
                verticalLineTo(8f)
                curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f)
                horizontalLineTo(12.1f)
                curveTo(11.4f, 6f, 10.8f, 5.7f, 10.4f, 5.1f)
                lineTo(9.6f, 3.9f)
                curveTo(9.2f, 3.3f, 8.6f, 3f, 7.9f, 3f)
                horizontalLineTo(4f)
                curveTo(2.9f, 3f, 2f, 3.9f, 2f, 5f)
                verticalLineTo(18f)
                curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
                close()
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 10f)
                verticalLineTo(16f)
                moveTo(9f, 13f)
                horizontalLineTo(15f)
            }
        }.build()
    }

    val Search: ImageVector by lazy {
        ImageVector.Builder("SearchThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19f, 11f)
                curveTo(19f, 15.42f, 15.42f, 19f, 11f, 19f)
                curveTo(6.58f, 19f, 3f, 15.42f, 3f, 11f)
                curveTo(3f, 6.58f, 6.58f, 3f, 11f, 3f)
                curveTo(15.42f, 3f, 19f, 6.58f, 19f, 11f)
                close()
                moveTo(21f, 21f)
                lineTo(16.65f, 16.65f)
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder("ChevronRightThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.5f, 5.5f)
                lineTo(15.5f, 12f)
                lineTo(8.5f, 18.5f)
            }
        }.build()
    }

    val ChevronDown: ImageVector by lazy {
        ImageVector.Builder("ChevronDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 8.5f)
                lineTo(12f, 15.5f)
                lineTo(18.5f, 8.5f)
            }
        }.build()
    }

    val PanelLeft: ImageVector by lazy {
        ImageVector.Builder("PanelLeft", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 3f)
                horizontalLineTo(19f)
                curveTo(20.1f, 3f, 21f, 3.9f, 21f, 5f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                close()
                moveTo(9f, 3f)
                verticalLineTo(21f)
            }
        }.build()
    }

    val PanelRight: ImageVector by lazy {
        ImageVector.Builder("PanelRight", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 3f)
                horizontalLineTo(19f)
                curveTo(20.1f, 3f, 21f, 3.9f, 21f, 5f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                close()
                moveTo(15f, 3f)
                verticalLineTo(21f)
            }
        }.build()
    }

    val ArrowLeft: ImageVector by lazy {
        ImageVector.Builder("ArrowLeftThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19f, 12f)
                horizontalLineTo(5f)
                moveTo(12f, 19f)
                lineTo(5f, 12f)
                lineTo(12f, 5f)
            }
        }.build()
    }

    val ArrowRight: ImageVector by lazy {
        ImageVector.Builder("ArrowRightThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
                moveTo(12f, 5f)
                lineTo(19f, 12f)
                lineTo(12f, 19f)
            }
        }.build()
    }

    val Sync: ImageVector by lazy {
        ImageVector.Builder("SyncThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.25f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                curveTo(14.5f, 3f, 16.78f, 4.02f, 18.4f, 5.66f)
                lineTo(21f, 8f)
                moveTo(21f, 3f)
                verticalLineTo(8f)
                horizontalLineTo(16f)
                moveTo(21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(9.5f, 21f, 7.22f, 19.98f, 5.6f, 18.34f)
                lineTo(3f, 16f)
                moveTo(3f, 21f)
                verticalLineTo(16f)
                horizontalLineTo(8f)
            }
        }.build()
    }

    val Palette: ImageVector by lazy {
        ImageVector.Builder("Palette", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 21f)
                curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                curveTo(16.97f, 3f, 21f, 6.58f, 21f, 11f)
                curveTo(21f, 13.76f, 18.98f, 15.5f, 16.5f, 15.5f)
                horizontalLineTo(14.8f)
                curveTo(13.8f, 15.5f, 13.2f, 16.2f, 13.2f, 17.1f)
                curveTo(13.2f, 17.6f, 13.4f, 18f, 13.7f, 18.4f)
                curveTo(14f, 18.8f, 14.1f, 19.3f, 13.9f, 19.9f)
                curveTo(13.6f, 20.6f, 12.9f, 21f, 12f, 21f)
                close()
            }
            path(fill = stroke) {
                val r = 1.2f
                val k = r * 0.5523f
                // Dot 1: (8.5, 10)
                moveTo(8.5f, 10f - r)
                curveTo(8.5f + k, 10f - r, 8.5f + r, 10f - k, 8.5f + r, 10f)
                curveTo(8.5f + r, 10f + k, 8.5f + k, 10f + r, 8.5f, 10f + r)
                curveTo(8.5f - k, 10f + r, 8.5f - r, 10f + k, 8.5f - r, 10f)
                curveTo(8.5f - r, 10f - k, 8.5f - k, 10f - r, 8.5f, 10f - r)
                close()
                // Dot 2: (12, 7.5)
                moveTo(12f, 7.5f - r)
                curveTo(12f + k, 7.5f - r, 12f + r, 7.5f - k, 12f + r, 7.5f)
                curveTo(12f + r, 7.5f + k, 12f + k, 7.5f + r, 12f, 7.5f + r)
                curveTo(12f - k, 7.5f + r, 12f - r, 7.5f + k, 12f - r, 7.5f)
                curveTo(12f - r, 7.5f - k, 12f - k, 7.5f - r, 12f, 7.5f - r)
                close()
                // Dot 3: (15.5, 10)
                moveTo(15.5f, 10f - r)
                curveTo(15.5f + k, 10f - r, 15.5f + r, 10f - k, 15.5f + r, 10f)
                curveTo(15.5f + r, 10f + k, 15.5f + k, 10f + r, 15.5f, 10f + r)
                curveTo(15.5f - k, 10f + r, 15.5f - r, 10f + k, 15.5f - r, 10f)
                curveTo(15.5f - r, 10f - k, 15.5f - k, 10f - r, 15.5f, 10f - r)
                close()
            }
        }.build()
    }

    val Eye: ImageVector by lazy {
        ImageVector.Builder("EyeThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(2.06f, 12.35f)
                curveTo(1.98f, 12.12f, 1.98f, 11.88f, 2.06f, 11.65f)
                curveTo(3.43f, 7.72f, 7.35f, 5f, 12f, 5f)
                curveTo(16.65f, 5f, 20.57f, 7.72f, 21.94f, 11.65f)
                curveTo(22.02f, 11.88f, 22.02f, 12.12f, 21.94f, 12.35f)
                curveTo(20.57f, 16.28f, 16.65f, 19f, 12f, 19f)
                curveTo(7.35f, 19f, 3.43f, 16.28f, 2.06f, 12.35f)
                close()
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15f, 12f)
                curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f)
                curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f)
                close()
            }
        }.build()
    }

    val Columns: ImageVector by lazy {
        ImageVector.Builder("ColumnsThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 3f)
                horizontalLineTo(19f)
                curveTo(20.1f, 3f, 21f, 3.9f, 21f, 5f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                close()
                moveTo(12f, 3f)
                verticalLineTo(21f)
            }
        }.build()
    }

    val Pencil: ImageVector by lazy {
        ImageVector.Builder("PencilThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(17f, 3f)
                curveTo(17.8f, 2.2f, 19.2f, 2.2f, 20f, 3f)
                lineTo(21f, 4f)
                curveTo(21.8f, 4.8f, 21.8f, 6.2f, 21f, 7f)
                lineTo(8f, 20f)
                lineTo(3f, 21f)
                lineTo(4f, 16f)
                close()
                moveTo(15f, 5f)
                lineTo(19f, 9f)
            }
        }.build()
    }

    val ChevronsUpDown: ImageVector by lazy {
        ImageVector.Builder("ChevronsUpDownThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7f, 15f)
                lineTo(12f, 20f)
                lineTo(17f, 15f)
                moveTo(7f, 9f)
                lineTo(12f, 4f)
                lineTo(17f, 9f)
            }
        }.build()
    }

    val Check: ImageVector by lazy {
        ImageVector.Builder("CheckThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20f, 6f)
                lineTo(9f, 17f)
                lineTo(4f, 12f)
            }
        }.build()
    }

    val FolderOpen: ImageVector by lazy {
        ImageVector.Builder("FolderOpenThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 14f)
                lineTo(7.5f, 11.1f)
                curveTo(7.8f, 10.4f, 8.5f, 10f, 9.2f, 10f)
                horizontalLineTo(20f)
                curveTo(21.1f, 10f, 22f, 10.9f, 22f, 12f)
                curveTo(22f, 12.3f, 21.9f, 12.6f, 21.8f, 12.9f)
                lineTo(20.1f, 18.6f)
                curveTo(19.8f, 19.4f, 19.1f, 20f, 18.2f, 20f)
                horizontalLineTo(4f)
                curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f)
                verticalLineTo(5f)
                curveTo(2f, 3.9f, 2.9f, 3f, 4f, 3f)
                horizontalLineTo(7.9f)
                curveTo(8.6f, 3f, 9.2f, 3.3f, 9.6f, 3.9f)
                lineTo(10.4f, 5.1f)
                curveTo(10.8f, 5.7f, 11.4f, 6f, 12.1f, 6f)
                horizontalLineTo(18f)
                curveTo(19.1f, 6f, 20f, 6.9f, 20f, 8f)
                verticalLineTo(10f)
            }
        }.build()
    }

    val FileText: ImageVector by lazy {
        ImageVector.Builder("FileText", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(14f, 2f)
                horizontalLineTo(6f)
                curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
                verticalLineTo(20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                verticalLineTo(8f)
                close()
                moveTo(14f, 2f)
                verticalLineTo(8f)
                horizontalLineTo(20f)
                moveTo(16f, 13f)
                horizontalLineTo(8f)
                moveTo(16f, 17f)
                horizontalLineTo(8f)
                moveTo(10f, 9f)
                horizontalLineTo(8f)
            }
        }.build()
    }

    val Link: ImageVector by lazy {
        ImageVector.Builder("Link", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(10f, 13f)
                curveTo(10.43f, 13.57f, 10.98f, 14.05f, 11.61f, 14.39f)
                curveTo(12.24f, 14.74f, 12.93f, 14.94f, 13.65f, 14.99f)
                curveTo(14.36f, 15.04f, 15.08f, 14.94f, 15.75f, 14.68f)
                curveTo(16.42f, 14.43f, 17.02f, 14.03f, 17.53f, 13.53f)
                lineTo(20.53f, 10.53f)
                curveTo(21.44f, 9.59f, 21.95f, 8.32f, 21.94f, 7.01f)
                curveTo(21.92f, 5.7f, 21.4f, 4.44f, 20.47f, 3.52f)
                curveTo(19.55f, 2.59f, 18.29f, 2.07f, 16.98f, 2.06f)
                curveTo(15.67f, 2.05f, 14.4f, 2.55f, 13.46f, 3.46f)
                lineTo(11.75f, 5.17f)
            }
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(14f, 11f)
                curveTo(13.57f, 10.43f, 13.02f, 9.95f, 12.39f, 9.61f)
                curveTo(11.76f, 9.26f, 11.07f, 9.06f, 10.35f, 9.01f)
                curveTo(9.64f, 8.96f, 8.92f, 9.06f, 8.25f, 9.32f)
                curveTo(7.58f, 9.57f, 6.98f, 9.97f, 6.47f, 10.47f)
                lineTo(3.47f, 13.47f)
                curveTo(2.56f, 14.41f, 2.05f, 15.68f, 2.06f, 16.99f)
                curveTo(2.08f, 18.3f, 2.6f, 19.56f, 3.53f, 20.48f)
                curveTo(4.45f, 21.41f, 5.71f, 21.93f, 7.02f, 21.94f)
                curveTo(8.33f, 21.95f, 9.6f, 21.45f, 10.54f, 20.54f)
                lineTo(12.24f, 18.83f)
            }
        }.build()
    }

    val RotateLandscape: ImageVector by lazy {
        ImageVector.Builder("RotateLandscape", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                curveTo(21.1f, 7f, 22f, 7.9f, 22f, 9f)
                verticalLineTo(15f)
                curveTo(22f, 16.1f, 21.1f, 17f, 20f, 17f)
                horizontalLineTo(4f)
                curveTo(2.9f, 17f, 2f, 16.1f, 2f, 15f)
                verticalLineTo(9f)
                curveTo(2f, 7.9f, 2.9f, 7f, 4f, 7f)
                close()
                moveTo(18f, 12f)
                horizontalLineTo(18.01f)
            }
        }.build()
    }

    val Portrait: ImageVector by lazy {
        ImageVector.Builder("Portrait", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7f, 2f)
                horizontalLineTo(17f)
                curveTo(18.1f, 2f, 19f, 2.9f, 19f, 4f)
                verticalLineTo(20f)
                curveTo(19f, 21.1f, 18.1f, 22f, 17f, 22f)
                horizontalLineTo(7f)
                curveTo(5.9f, 22f, 5f, 21.1f, 5f, 20f)
                verticalLineTo(4f)
                curveTo(5f, 2.9f, 5.9f, 2f, 7f, 2f)
                close()
                moveTo(12f, 18f)
                horizontalLineTo(12.01f)
            }
        }.build()
    }

    val Sun: ImageVector by lazy {
        ImageVector.Builder("SunThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.25f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(16f, 12f)
                curveTo(16f, 14.21f, 14.21f, 16f, 12f, 16f)
                curveTo(9.79f, 16f, 8f, 14.21f, 8f, 12f)
                curveTo(8f, 9.79f, 9.79f, 8f, 12f, 8f)
                curveTo(14.21f, 8f, 16f, 9.79f, 16f, 12f)
                close()
                moveTo(12f, 2f)
                verticalLineTo(4f)
                moveTo(12f, 20f)
                verticalLineTo(22f)
                moveTo(4.93f, 4.93f)
                lineTo(6.34f, 6.34f)
                moveTo(17.66f, 17.66f)
                lineTo(19.07f, 19.07f)
                moveTo(2f, 12f)
                horizontalLineTo(4f)
                moveTo(20f, 12f)
                horizontalLineTo(22f)
                moveTo(6.34f, 17.66f)
                lineTo(4.93f, 19.07f)
                moveTo(19.07f, 4.93f)
                lineTo(17.66f, 6.34f)
            }
        }.build()
    }

    val Moon: ImageVector by lazy {
        ImageVector.Builder("MoonThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.25f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(21f, 12.79f)
                curveTo(20.84f, 14.49f, 20.2f, 16.11f, 19.15f, 17.47f)
                curveTo(18.1f, 18.82f, 16.68f, 19.86f, 15.07f, 20.46f)
                curveTo(13.46f, 21.05f, 11.72f, 21.18f, 10.04f, 20.83f)
                curveTo(8.36f, 20.48f, 6.82f, 19.66f, 5.61f, 18.45f)
                curveTo(4.39f, 17.24f, 3.57f, 15.7f, 3.21f, 14.02f)
                curveTo(2.85f, 12.34f, 2.97f, 10.6f, 3.56f, 8.99f)
                curveTo(4.15f, 7.38f, 5.19f, 5.95f, 6.54f, 4.9f)
                curveTo(7.89f, 3.84f, 9.51f, 3.2f, 11.21f, 3.03f)
                curveTo(10.17f, 4.44f, 9.69f, 6.19f, 9.86f, 7.94f)
                curveTo(10.03f, 9.69f, 10.85f, 11.31f, 12.14f, 12.49f)
                curveTo(13.43f, 13.68f, 15.11f, 14.34f, 16.86f, 14.37f)
                curveTo(18.35f, 14.39f, 19.81f, 13.84f, 21f, 12.79f)
                close()
            }
        }.build()
    }

    val Close: ImageVector by lazy {
        ImageVector.Builder("CloseThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(18f, 6f)
                lineTo(6f, 18f)
                moveTo(6f, 6f)
                lineTo(18f, 18f)
            }
        }.build()
    }

    val Plus: ImageVector by lazy {
        ImageVector.Builder("PlusThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }.build()
    }

    val Menu: ImageVector by lazy {
        ImageVector.Builder("MenuThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                moveTo(4f, 12f)
                horizontalLineTo(20f)
                moveTo(4f, 18f)
                horizontalLineTo(20f)
            }
        }.build()
    }

    val MoreHoriz: ImageVector by lazy {
        ImageVector.Builder("MoreHorizThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = stroke) {
                val r = 1.45f
                val k = r * 0.5523f
                // Left dot (5, 12)
                moveTo(5f, 12f - r)
                curveTo(5f + k, 12f - r, 5f + r, 12f - k, 5f + r, 12f)
                curveTo(5f + r, 12f + k, 5f + k, 12f + r, 5f, 12f + r)
                curveTo(5f - k, 12f + r, 5f - r, 12f + k, 5f - r, 12f)
                curveTo(5f - r, 12f - k, 5f - k, 12f - r, 5f, 12f - r)
                close()
                // Center dot (12, 12)
                moveTo(12f, 12f - r)
                curveTo(12f + k, 12f - r, 12f + r, 12f - k, 12f + r, 12f)
                curveTo(12f + r, 12f + k, 12f + k, 12f + r, 12f, 12f + r)
                curveTo(12f - k, 12f + r, 12f - r, 12f + k, 12f - r, 12f)
                curveTo(12f - r, 12f - k, 12f - k, 12f - r, 12f, 12f - r)
                close()
                // Right dot (19, 12)
                moveTo(19f, 12f - r)
                curveTo(19f + k, 12f - r, 19f + r, 12f - k, 19f + r, 12f)
                curveTo(19f + r, 12f + k, 19f + k, 12f + r, 19f, 12f + r)
                curveTo(19f - k, 12f + r, 19f - r, 12f + k, 19f - r, 12f)
                curveTo(19f - r, 12f - k, 19f - k, 12f - r, 19f, 12f - r)
                close()
            }
        }.build()
    }

    val MoreVert: ImageVector by lazy {
        ImageVector.Builder("MoreVertThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = stroke) {
                val r = 1.45f
                val k = r * 0.5523f
                // Top dot (12, 5)
                moveTo(12f, 5f - r)
                curveTo(12f + k, 5f - r, 12f + r, 5f - k, 12f + r, 5f)
                curveTo(12f + r, 5f + k, 12f + k, 5f + r, 12f, 5f + r)
                curveTo(12f - k, 5f + r, 12f - r, 5f + k, 12f - r, 5f)
                curveTo(12f - r, 5f - k, 12f - k, 5f - r, 12f, 5f - r)
                close()
                // Center dot (12, 12)
                moveTo(12f, 12f - r)
                curveTo(12f + k, 12f - r, 12f + r, 12f - k, 12f + r, 12f)
                curveTo(12f + r, 12f + k, 12f + k, 12f + r, 12f, 12f + r)
                curveTo(12f - k, 12f + r, 12f - r, 12f + k, 12f - r, 12f)
                curveTo(12f - r, 12f - k, 12f - k, 12f - r, 12f, 12f - r)
                close()
                // Bottom dot (12, 19)
                moveTo(12f, 19f - r)
                curveTo(12f + k, 19f - r, 12f + r, 19f - k, 12f + r, 19f)
                curveTo(12f + r, 19f + k, 12f + k, 19f + r, 12f, 19f + r)
                curveTo(12f - k, 19f + r, 12f - r, 19f + k, 12f - r, 19f)
                curveTo(12f - r, 19f - k, 12f - k, 19f - r, 12f, 19f - r)
                close()
            }
        }.build()
    }

    val ChevronUp: ImageVector by lazy {
        ImageVector.Builder("ChevronUpThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 15f)
                lineTo(12f, 9f)
                lineTo(18f, 15f)
            }
        }.build()
    }

    val Copy: ImageVector by lazy {
        ImageVector.Builder("CopyThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Front sheet
                moveTo(10f, 9f)
                horizontalLineTo(19f)
                curveTo(20.1f, 9f, 21f, 9.9f, 21f, 11f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(10f)
                curveTo(8.9f, 21f, 8f, 20.1f, 8f, 19f)
                verticalLineTo(11f)
                curveTo(8f, 9.9f, 8.9f, 9f, 10f, 9f)
                close()
                // Back sheet
                moveTo(5f, 15f)
                horizontalLineTo(4.5f)
                curveTo(3.67f, 15f, 3f, 14.33f, 3f, 13.5f)
                verticalLineTo(5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                horizontalLineTo(13.5f)
                curveTo(14.33f, 3f, 15f, 3.67f, 15f, 4.5f)
                verticalLineTo(5.5f)
            }
        }.build()
    }

    val Pin: ImageVector by lazy {
        ImageVector.Builder("Pin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 17f)
                verticalLineTo(22f)
                moveTo(5f, 17f)
                horizontalLineTo(19f)
                verticalLineTo(15.24f)
                curveTo(19f, 14.37f, 18.43f, 13.6f, 17.6f, 13.34f)
                lineTo(17.4f, 13.28f)
                curveTo(16.57f, 13.02f, 16f, 12.25f, 16f, 11.38f)
                verticalLineTo(6f)
                curveTo(17.1f, 6f, 18f, 5.1f, 18f, 4f)
                curveTo(18f, 2.9f, 17.1f, 2f, 16f, 2f)
                horizontalLineTo(8f)
                curveTo(6.9f, 2f, 6f, 2.9f, 6f, 4f)
                curveTo(6f, 5.1f, 6.9f, 6f, 8f, 6f)
                verticalLineTo(11.38f)
                curveTo(8f, 12.25f, 7.43f, 13.02f, 6.6f, 13.28f)
                lineTo(6.4f, 13.34f)
                curveTo(5.57f, 13.6f, 5f, 14.37f, 5f, 15.24f)
                close()
            }
        }.build()
    }

    val Trash: ImageVector by lazy {
        ImageVector.Builder("Trash", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
                moveTo(8f, 6f)
                verticalLineTo(4f)
                curveTo(8f, 2.9f, 8.9f, 2f, 10f, 2f)
                horizontalLineTo(14f)
                curveTo(15.1f, 2f, 16f, 2.9f, 16f, 4f)
                verticalLineTo(6f)
                moveTo(19f, 6f)
                verticalLineTo(20f)
                curveTo(19f, 21.1f, 18.1f, 22f, 17f, 22f)
                horizontalLineTo(7f)
                curveTo(5.9f, 22f, 5f, 21.1f, 5f, 20f)
                verticalLineTo(6f)
                moveTo(10f, 11f)
                verticalLineTo(17f)
                moveTo(14f, 11f)
                verticalLineTo(17f)
            }
        }.build()
    }

    val Refresh: ImageVector by lazy {
        ImageVector.Builder("RefreshThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(9.48f, 21f, 7.21f, 19.96f, 5.58f, 18.29f)
                moveTo(3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                curveTo(14.52f, 3f, 16.79f, 4.04f, 18.42f, 5.71f)
                moveTo(19f, 2.5f)
                verticalLineTo(6.2f)
                horizontalLineTo(15.3f)
                moveTo(5f, 21.5f)
                verticalLineTo(17.8f)
                horizontalLineTo(8.7f)
            }
        }.build()
    }

    val Laptop: ImageVector by lazy {
        ImageVector.Builder("LaptopThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 5f)
                horizontalLineTo(18f)
                curveTo(19.1f, 5f, 20f, 5.9f, 20f, 7f)
                verticalLineTo(14f)
                curveTo(20f, 15.1f, 19.1f, 16f, 18f, 16f)
                horizontalLineTo(6f)
                curveTo(4.9f, 16f, 4f, 15.1f, 4f, 14f)
                verticalLineTo(7f)
                curveTo(4f, 5.9f, 4.9f, 5f, 6f, 5f)
                close()
                moveTo(2f, 19f)
                horizontalLineTo(22f)
            }
        }.build()
    }

    val Smartphone: ImageVector by lazy {
        ImageVector.Builder("SmartphoneThin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8f, 3f)
                horizontalLineTo(16f)
                curveTo(17.1f, 3f, 18f, 3.9f, 18f, 5f)
                verticalLineTo(19f)
                curveTo(18f, 20.1f, 17.1f, 21f, 16f, 21f)
                horizontalLineTo(8f)
                curveTo(6.9f, 21f, 6f, 20.1f, 6f, 19f)
                verticalLineTo(5f)
                curveTo(6f, 3.9f, 6.9f, 3f, 8f, 3f)
                close()
                moveTo(10.5f, 18f)
                horizontalLineTo(13.5f)
            }
        }.build()
    }
}

/**
 * Lightweight, ripple-free toolbar icon button with smooth hover tint.
 * Avoids Material's dark circular ripple and never animates RGB toward black (`Color.Transparent`).
 */
@Composable
fun ToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    iconSize: Dp = 17.dp,
    enabled: Boolean = true,
    active: Boolean = false,
    tonalBackground: Boolean = false,
    tint: Color? = null,
) {
    val c = LocalObsidianColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()

    val targetBg = when {
        active -> c.activePill
        hovered && enabled -> c.surfaceHigh
        tonalBackground && enabled -> c.surfaceContainer
        else -> c.surfaceHigh.copy(alpha = 0f)
    }
    val bg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 120),
        label = "tbBtnBg",
    )

    val resolvedTint = when {
        !enabled -> c.textPrimary.copy(alpha = 0.32f)
        tint != null -> tint
        active -> c.onSecondaryContainer
        hovered -> c.textPrimary
        else -> c.textPrimary.copy(alpha = 0.84f)
    }

    Box(
        modifier = modifier
            .size(size)
            .springPressScale(interactionSource, enabled = enabled, pressedScale = 0.90f)
            .clip(CircleShape)
            .background(bg)
            .hoverable(interactionSource, enabled = enabled)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize),
        )
    }
}

private class SmartPopoverPositionProvider(
    private val offsetX: Int,
    private val preferAbove: Boolean,
    private val gapPx: Int,
    private val marginPx: Int,
    private val shadowPadPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val minX = marginPx - shadowPadPx
        val maxX = (windowSize.width - popupContentSize.width - marginPx + shadowPadPx).coerceAtLeast(minX)
        val rawX = anchorBounds.left + offsetX - shadowPadPx
        val x = rawX.coerceIn(minX, maxX)

        val visibleHeight = (popupContentSize.height - 2 * shadowPadPx).coerceAtLeast(0)
        val spaceAbove = anchorBounds.top - gapPx - marginPx
        val spaceBelow = windowSize.height - anchorBounds.bottom - gapPx - marginPx
        val placeAbove = when {
            preferAbove && spaceAbove >= visibleHeight -> true
            !preferAbove && spaceBelow >= visibleHeight -> false
            else -> spaceAbove > spaceBelow
        }
        val rawY = if (placeAbove) {
            anchorBounds.top - gapPx - popupContentSize.height + shadowPadPx
        } else {
            anchorBounds.bottom + gapPx - shadowPadPx
        }
        val minY = marginPx - shadowPadPx
        val maxY = (windowSize.height - popupContentSize.height - marginPx + shadowPadPx).coerceAtLeast(minY)
        val y = rawY.coerceIn(minY, maxY)
        return IntOffset(x, y)
    }
}

/**
 * Zero-delay cross-platform floating menu popup.
 * Replaces Material 3's slow animated DropdownMenu for instant desktop/mobile response.
 */
@Composable
fun InstantPopover(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    width: Dp,
    preferAbove: Boolean = false,
    offsetX: Int = 0,
    cornerRadius: Dp = 16.dp,
    gap: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val c = LocalObsidianColors.current
    val density = LocalDensity.current
    val shadowPad = 8.dp
    val shadowPadPx = with(density) { shadowPad.roundToPx() }
    val gapPx = with(density) { gap.roundToPx() }
    val marginPx = with(density) { 8.dp.roundToPx() }
    val positionProvider = remember(offsetX, preferAbove, gapPx, marginPx, shadowPadPx) {
        SmartPopoverPositionProvider(
            offsetX = offsetX,
            preferAbove = preferAbove,
            gapPx = gapPx,
            marginPx = marginPx,
            shadowPadPx = shadowPadPx,
        )
    }
    val shape = RoundedCornerShape(cornerRadius)
    val elevation = if (c.isDark) 12.dp else 8.dp
    val shadowAlpha = if (c.isDark) 0.45f else 0.14f

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        var appeared by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { appeared = true }
        val scale by animateFloatAsState(
            targetValue = if (appeared) 1f else 0.94f,
            animationSpec = TipsMotion.PopoverScaleSpring,
            label = "popoverScale",
        )
        val alpha by animateFloatAsState(
            targetValue = if (appeared) 1f else 0.78f,
            animationSpec = tween(durationMillis = 90),
            label = "popoverAlpha",
        )

        Column(
            modifier = Modifier
                .padding(shadowPad)
                .width(width)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                    transformOrigin = TransformOrigin(0.5f, if (preferAbove) 1f else 0f)
                }
                .shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = shadowAlpha),
                    spotColor = Color.Black.copy(alpha = shadowAlpha * 1.1f),
                )
                .clip(shape)
                .background(c.surfaceHigh)
                .then(
                    if (c.isDark) Modifier.border(0.5.dp, c.border.copy(alpha = 0.25f), shape)
                    else Modifier,
                )
                .padding(6.dp),
            content = content,
        )
    }
}
