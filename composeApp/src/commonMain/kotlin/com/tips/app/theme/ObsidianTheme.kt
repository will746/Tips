package com.tips.app.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppThemeStyle(
    val displayName: String,
    val swatchLight: Color,
    val swatchDark: Color,
) {
    NEUTRAL("默认灰白", Color(0xFF52525B), Color(0xFFD4D4D8)),
    VIOLET("紫罗兰", Color(0xFF5E4CE6), Color(0xFF9B8CFA)),
    FOREST("森林绿", Color(0xFF2E6F4E), Color(0xFF6DD4A0)),
    OCEAN("海盐蓝", Color(0xFF2563EB), Color(0xFF74B0FF)),
    WARM("暖纸棕", Color(0xFFA85D2A), Color(0xFFE6A672)),
}

@Immutable
data class ObsidianColors(
    val ribbon: Color,
    val sidebar: Color,
    val canvas: Color,
    val tabInactive: Color,
    val surfaceHover: Color,
    val activePill: Color,
    val border: Color,
    val popupSurface: Color,
    val popupBorder: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val codeBackground: Color,
    val tableHeader: Color,
    val statusBar: Color,
    val isDark: Boolean,
    val surfaceContainer: Color = sidebar,
    val surfaceHigh: Color = popupSurface,
    val primaryContainer: Color = activePill,
    val onPrimaryContainer: Color = accent,
    val onSecondaryContainer: Color = textPrimary,
)

val NeutralDarkPalette = ObsidianColors(
    ribbon = Color(0xFF161618),
    sidebar = Color(0xFF1A1A1D),
    canvas = Color(0xFF121214),
    tabInactive = Color(0xFF232327),
    surfaceHover = Color(0xFF2E2E34),
    activePill = Color(0xFF3A3A42),
    border = Color(0xFF34343B),
    popupSurface = Color(0xFF26262B),
    popupBorder = Color(0xFF3E3E46),
    accent = Color(0xFFD4D4D8),
    textPrimary = Color(0xFFF4F4F5),
    textSecondary = Color(0xFFB4B4BC),
    textMuted = Color(0xFF8A8A94),
    codeBackground = Color(0xFF1E1E22),
    tableHeader = Color(0xFF1E1E22),
    statusBar = Color(0xFF161618),
    isDark = true,
    surfaceContainer = Color(0xFF232327),
    surfaceHigh = Color(0xFF26262B),
    primaryContainer = Color(0xFF3F3F46),
    onPrimaryContainer = Color(0xFFF4F4F5),
    onSecondaryContainer = Color(0xFFF4F4F5),
)

val NeutralLightPalette = ObsidianColors(
    ribbon = Color(0xFFEFEFF2),
    sidebar = Color(0xFFF5F5F7),
    canvas = Color(0xFFFFFFFF),
    tabInactive = Color(0xFFEFEFF2),
    surfaceHover = Color(0xFFE4E4E9),
    activePill = Color(0xFFE2E2E7),
    border = Color(0xFFD4D4D8),
    popupSurface = Color(0xFFF2F2F5),
    popupBorder = Color(0xFFD4D4D8),
    accent = Color(0xFF27272A),
    textPrimary = Color(0xFF18181B),
    textSecondary = Color(0xFF52525B),
    textMuted = Color(0xFF71717A),
    codeBackground = Color(0xFFF2F2F4),
    tableHeader = Color(0xFFEFEFF2),
    statusBar = Color(0xFFEFEFF2),
    isDark = false,
    surfaceContainer = Color(0xFFEAEAEE),
    surfaceHigh = Color(0xFFF2F2F5),
    primaryContainer = Color(0xFFE5E5EA),
    onPrimaryContainer = Color(0xFF18181B),
    onSecondaryContainer = Color(0xFF18181B),
)

val ObsidianDarkPalette = ObsidianColors(
    ribbon = Color(0xFF141218),
    sidebar = Color(0xFF1B1921),
    canvas = Color(0xFF100E14),
    tabInactive = Color(0xFF211F26),
    surfaceHover = Color(0xFF2B2930),
    activePill = Color(0xFF4A4458),
    border = Color(0xFF36343B),
    popupSurface = Color(0xFF2B2930),
    popupBorder = Color(0xFF49454F),
    accent = Color(0xFFD0BCFF),
    textPrimary = Color(0xFFE6E0E9),
    textSecondary = Color(0xFFCAC4D0),
    textMuted = Color(0xFF938F99),
    codeBackground = Color(0xFF211F26),
    tableHeader = Color(0xFF211F26),
    statusBar = Color(0xFF141218),
    isDark = true,
    surfaceContainer = Color(0xFF211F26),
    surfaceHigh = Color(0xFF2B2930),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    onSecondaryContainer = Color(0xFFE8DEF8),
)

val ObsidianLightPalette = ObsidianColors(
    ribbon = Color(0xFFF3EDF7),
    sidebar = Color(0xFFF7F2FA),
    canvas = Color(0xFFFFFFFF),
    tabInactive = Color(0xFFF3EDF7),
    surfaceHover = Color(0xFFECE6F0),
    activePill = Color(0xFFE8DEF8),
    border = Color(0xFFCAC4D0),
    popupSurface = Color(0xFFECE6F0),
    popupBorder = Color(0xFFC4BECD),
    accent = Color(0xFF6750A4),
    textPrimary = Color(0xFF1D1B20),
    textSecondary = Color(0xFF49454F),
    textMuted = Color(0xFF79747E),
    codeBackground = Color(0xFFF3EDF7),
    tableHeader = Color(0xFFF3EDF7),
    statusBar = Color(0xFFF3EDF7),
    isDark = false,
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceHigh = Color(0xFFECE6F0),
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    onSecondaryContainer = Color(0xFF1D192B),
)

private val ForestDarkPalette = ObsidianColors(
    ribbon = Color(0xFF11140E),
    sidebar = Color(0xFF181C15),
    canvas = Color(0xFF0D100A),
    tabInactive = Color(0xFF1D211A),
    surfaceHover = Color(0xFF272B24),
    activePill = Color(0xFF3E4A36),
    border = Color(0xFF32362E),
    popupSurface = Color(0xFF272B24),
    popupBorder = Color(0xFF43483E),
    accent = Color(0xFF9CD67E),
    textPrimary = Color(0xFFE1E4DA),
    textSecondary = Color(0xFFC3C8BB),
    textMuted = Color(0xFF8D9386),
    codeBackground = Color(0xFF1D211A),
    tableHeader = Color(0xFF1D211A),
    statusBar = Color(0xFF11140E),
    isDark = true,
    surfaceContainer = Color(0xFF1D211A),
    surfaceHigh = Color(0xFF272B24),
    primaryContainer = Color(0xFF205107),
    onPrimaryContainer = Color(0xFFB7F397),
    onSecondaryContainer = Color(0xFFD9E7CB),
)

private val ForestLightPalette = ObsidianColors(
    ribbon = Color(0xFFEBEFE6),
    sidebar = Color(0xFFF1F5EB),
    canvas = Color(0xFFFFFFFF),
    tabInactive = Color(0xFFEBEFE6),
    surfaceHover = Color(0xFFE5EAE0),
    activePill = Color(0xFFD9E7CB),
    border = Color(0xFFC3C8BB),
    popupSurface = Color(0xFFE5EAE0),
    popupBorder = Color(0xFFB8BEB0),
    accent = Color(0xFF386A20),
    textPrimary = Color(0xFF191D16),
    textSecondary = Color(0xFF43483E),
    textMuted = Color(0xFF74796D),
    codeBackground = Color(0xFFEBEFE6),
    tableHeader = Color(0xFFEBEFE6),
    statusBar = Color(0xFFEBEFE6),
    isDark = false,
    surfaceContainer = Color(0xFFEBEFE6),
    surfaceHigh = Color(0xFFE5EAE0),
    primaryContainer = Color(0xFFB7F397),
    onPrimaryContainer = Color(0xFF082100),
    onSecondaryContainer = Color(0xFF131F0D),
)

private val OceanDarkPalette = ObsidianColors(
    ribbon = Color(0xFF111418),
    sidebar = Color(0xFF181C22),
    canvas = Color(0xFF0D1014),
    tabInactive = Color(0xFF1D2024),
    surfaceHover = Color(0xFF272A2F),
    activePill = Color(0xFF3B4858),
    border = Color(0xFF32353A),
    popupSurface = Color(0xFF272A2F),
    popupBorder = Color(0xFF43474E),
    accent = Color(0xFF9ECAFF),
    textPrimary = Color(0xFFE1E2E8),
    textSecondary = Color(0xFFC3C7CF),
    textMuted = Color(0xFF8D9199),
    codeBackground = Color(0xFF1D2024),
    tableHeader = Color(0xFF1D2024),
    statusBar = Color(0xFF111418),
    isDark = true,
    surfaceContainer = Color(0xFF1D2024),
    surfaceHigh = Color(0xFF272A2F),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    onSecondaryContainer = Color(0xFFD7E3F7),
)

private val OceanLightPalette = ObsidianColors(
    ribbon = Color(0xFFECEDF4),
    sidebar = Color(0xFFF2F3FA),
    canvas = Color(0xFFFFFFFF),
    tabInactive = Color(0xFFECEDF4),
    surfaceHover = Color(0xFFE6E8EE),
    activePill = Color(0xFFD7E3F7),
    border = Color(0xFFC3C7CF),
    popupSurface = Color(0xFFE6E8EE),
    popupBorder = Color(0xFFB7BDC7),
    accent = Color(0xFF0061A4),
    textPrimary = Color(0xFF191C20),
    textSecondary = Color(0xFF43474E),
    textMuted = Color(0xFF73777F),
    codeBackground = Color(0xFFECEDF4),
    tableHeader = Color(0xFFECEDF4),
    statusBar = Color(0xFFECEDF4),
    isDark = false,
    surfaceContainer = Color(0xFFECEDF4),
    surfaceHigh = Color(0xFFE6E8EE),
    primaryContainer = Color(0xFFD1E4FF),
    onPrimaryContainer = Color(0xFF001D36),
    onSecondaryContainer = Color(0xFF101C2B),
)

private val WarmDarkPalette = ObsidianColors(
    ribbon = Color(0xFF1A1110),
    sidebar = Color(0xFF221917),
    canvas = Color(0xFF140D0C),
    tabInactive = Color(0xFF271D1B),
    surfaceHover = Color(0xFF322826),
    activePill = Color(0xFF5D3F3B),
    border = Color(0xFF3D3230),
    popupSurface = Color(0xFF322826),
    popupBorder = Color(0xFF534341),
    accent = Color(0xFFFFB4AB),
    textPrimary = Color(0xFFF1DFDC),
    textSecondary = Color(0xFFD8C2BF),
    textMuted = Color(0xFFA08C89),
    codeBackground = Color(0xFF271D1B),
    tableHeader = Color(0xFF271D1B),
    statusBar = Color(0xFF1A1110),
    isDark = true,
    surfaceContainer = Color(0xFF271D1B),
    surfaceHigh = Color(0xFF322826),
    primaryContainer = Color(0xFF7E2A27),
    onPrimaryContainer = Color(0xFFFFDAD6),
    onSecondaryContainer = Color(0xFFF5DDD9),
)

private val WarmLightPalette = ObsidianColors(
    ribbon = Color(0xFFF6EBE8),
    sidebar = Color(0xFFFCF1EE),
    canvas = Color(0xFFFFFFFF),
    tabInactive = Color(0xFFF6EBE8),
    surfaceHover = Color(0xFFF0E5E2),
    activePill = Color(0xFFF5DDD9),
    border = Color(0xFFD8C2BF),
    popupSurface = Color(0xFFF0E5E2),
    popupBorder = Color(0xFFCCB4B0),
    accent = Color(0xFF9C413C),
    textPrimary = Color(0xFF231917),
    textSecondary = Color(0xFF534341),
    textMuted = Color(0xFF857370),
    codeBackground = Color(0xFFF6EBE8),
    tableHeader = Color(0xFFF6EBE8),
    statusBar = Color(0xFFF6EBE8),
    isDark = false,
    surfaceContainer = Color(0xFFF6EBE8),
    surfaceHigh = Color(0xFFF0E5E2),
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF410002),
    onSecondaryContainer = Color(0xFF2C1512),
)

fun obsidianPalette(style: AppThemeStyle, darkTheme: Boolean): ObsidianColors = when (style) {
    AppThemeStyle.NEUTRAL -> if (darkTheme) NeutralDarkPalette else NeutralLightPalette
    AppThemeStyle.VIOLET -> if (darkTheme) ObsidianDarkPalette else ObsidianLightPalette
    AppThemeStyle.FOREST -> if (darkTheme) ForestDarkPalette else ForestLightPalette
    AppThemeStyle.OCEAN -> if (darkTheme) OceanDarkPalette else OceanLightPalette
    AppThemeStyle.WARM -> if (darkTheme) WarmDarkPalette else WarmLightPalette
}

val LocalObsidianColors = staticCompositionLocalOf { NeutralDarkPalette }

@Composable
fun TipsTheme(
    darkTheme: Boolean,
    style: AppThemeStyle = AppThemeStyle.NEUTRAL,
    content: @Composable () -> Unit,
) {
    val target = obsidianPalette(style, darkTheme)
    val animSpec = tween<Color>(durationMillis = 220)

    val ribbon by animateColorAsState(target.ribbon, animSpec, label = "ribbon")
    val sidebar by animateColorAsState(target.sidebar, animSpec, label = "sidebar")
    val canvas by animateColorAsState(target.canvas, animSpec, label = "canvas")
    val tabInactive by animateColorAsState(target.tabInactive, animSpec, label = "tabInactive")
    val surfaceHover by animateColorAsState(target.surfaceHover, animSpec, label = "surfaceHover")
    val activePill by animateColorAsState(target.activePill, animSpec, label = "activePill")
    val border by animateColorAsState(target.border, animSpec, label = "border")
    val popupSurface by animateColorAsState(target.popupSurface, animSpec, label = "popupSurface")
    val popupBorder by animateColorAsState(target.popupBorder, animSpec, label = "popupBorder")
    val accent by animateColorAsState(target.accent, animSpec, label = "accent")
    val textPrimary by animateColorAsState(target.textPrimary, animSpec, label = "textPrimary")
    val textSecondary by animateColorAsState(target.textSecondary, animSpec, label = "textSecondary")
    val textMuted by animateColorAsState(target.textMuted, animSpec, label = "textMuted")
    val codeBackground by animateColorAsState(target.codeBackground, animSpec, label = "codeBackground")
    val tableHeader by animateColorAsState(target.tableHeader, animSpec, label = "tableHeader")
    val statusBar by animateColorAsState(target.statusBar, animSpec, label = "statusBar")
    val surfaceContainer by animateColorAsState(target.surfaceContainer, animSpec, label = "surfaceContainer")
    val surfaceHigh by animateColorAsState(target.surfaceHigh, animSpec, label = "surfaceHigh")
    val primaryContainer by animateColorAsState(target.primaryContainer, animSpec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, animSpec, label = "onPrimaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, animSpec, label = "onSecondaryContainer")

    val palette = ObsidianColors(
        ribbon = ribbon,
        sidebar = sidebar,
        canvas = canvas,
        tabInactive = tabInactive,
        surfaceHover = surfaceHover,
        activePill = activePill,
        border = border,
        popupSurface = popupSurface,
        popupBorder = popupBorder,
        accent = accent,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        codeBackground = codeBackground,
        tableHeader = tableHeader,
        statusBar = statusBar,
        isDark = darkTheme,
        surfaceContainer = surfaceContainer,
        surfaceHigh = surfaceHigh,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        onSecondaryContainer = onSecondaryContainer,
    )

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.canvas,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            background = palette.sidebar,
            onBackground = palette.textPrimary,
            surface = palette.canvas,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceContainer,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.canvas,
            surfaceContainerLow = palette.sidebar,
            surfaceContainer = palette.surfaceContainer,
            surfaceContainerHigh = palette.surfaceHigh,
            surfaceContainerHighest = palette.surfaceHover,
            surfaceTint = Color.Transparent,
            secondaryContainer = palette.activePill,
            onSecondaryContainer = palette.onSecondaryContainer,
            outline = palette.textMuted.copy(alpha = 0.6f),
            outlineVariant = palette.border.copy(alpha = 0.45f),
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            background = palette.sidebar,
            onBackground = palette.textPrimary,
            surface = palette.canvas,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceContainer,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.canvas,
            surfaceContainerLow = palette.sidebar,
            surfaceContainer = palette.surfaceContainer,
            surfaceContainerHigh = palette.surfaceHigh,
            surfaceContainerHighest = palette.surfaceHover,
            surfaceTint = Color.Transparent,
            secondaryContainer = palette.activePill,
            onSecondaryContainer = palette.onSecondaryContainer,
            outline = palette.textMuted.copy(alpha = 0.6f),
            outlineVariant = palette.border.copy(alpha = 0.45f),
        )
    }

    CompositionLocalProvider(LocalObsidianColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
        ) {
            CompositionLocalProvider(LocalContentColor provides palette.textPrimary) {
                content()
            }
        }
    }
}
