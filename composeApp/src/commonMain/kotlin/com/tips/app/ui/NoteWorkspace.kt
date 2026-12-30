package com.tips.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mikepenz.markdown.compose.LocalBulletListHandler
import com.mikepenz.markdown.compose.LocalOrderedListHandler
import com.mikepenz.markdown.compose.components.CurrentComponentsBridge
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownOrderedList
import com.mikepenz.markdown.compose.elements.listDepth
import com.mikepenz.markdown.compose.extendedspans.ExtendedSpans
import com.mikepenz.markdown.compose.extendedspans.RoundedCornerSpanPainter
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.BulletHandler
import com.mikepenz.markdown.model.markdownDimens
import com.mikepenz.markdown.model.markdownExtendedSpans
import com.mikepenz.markdown.model.markdownPadding
import com.tips.app.model.VaultNode
import com.tips.app.platform.PlatformBridge
import com.tips.app.service.MarkdownParserHelper
import com.tips.app.state.NoteViewMode
import com.tips.app.state.TipsStateHolder
import com.tips.app.theme.LocalObsidianColors
import kotlinx.coroutines.delay
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun NoteWorkspace(
    state: TipsStateHolder,
    isWide: Boolean,
    onOpenLeftDrawer: (() -> Unit)? = null,
    onOpenRightDrawer: (() -> Unit)? = null,
    isMacImmersive: Boolean = false,
    windowDragWrapper: @Composable (@Composable () -> Unit) -> Unit = { it() },
) {
    val c = LocalObsidianColors.current
    val effectiveMode = if (!isWide && state.viewMode == NoteViewMode.SPLIT) NoteViewMode.EDIT else state.viewMode
    var missingWikilink by remember { mutableStateOf<String?>(null) }
    var renamingNote by remember { mutableStateOf<VaultNode?>(null) }
    var copiedToastVisible by remember { mutableStateOf(false) }

    var findQuery by remember { mutableStateOf("") }
    var activeMatchIdx by remember { mutableStateOf(0) }
    var findJumpNonce by remember { mutableStateOf(0L) }

    val noteText = state.editorValue.text
    val activeNotePath = state.activeNote?.path
    val findMatches = remember(noteText, findQuery, state.showInNoteFind) {
        if (!state.showInNoteFind) emptyList() else InNoteFindHelper.findMatches(noteText, findQuery)
    }
    val safeMatchIdx = if (findMatches.isEmpty()) 0 else activeMatchIdx.coerceIn(0, findMatches.lastIndex)
    val activeMatch = findMatches.getOrNull(safeMatchIdx)

    LaunchedEffect(activeNotePath, state.showInNoteFind) {
        if (!state.showInNoteFind) {
            findQuery = ""
            activeMatchIdx = 0
        }
    }
    LaunchedEffect(findQuery) {
        activeMatchIdx = 0
        if (findQuery.isNotEmpty()) {
            findJumpNonce++
        }
    }
    LaunchedEffect(copiedToastVisible) {
        if (copiedToastVisible) {
            delay(1600)
            copiedToastVisible = false
        }
    }

    val customUriHandler = remember(state.allFiles) {
        object : UriHandler {
            override fun openUri(uri: String) {
                if (uri.startsWith("wikilink://")) {
                    val raw = uri.removePrefix("wikilink://")
                    val target = runCatching {
                        URLDecoder.decode(raw, StandardCharsets.UTF_8.name())
                    }.getOrDefault(raw)
                    if (!state.openWikilink(target)) {
                        missingWikilink = target
                    }
                } else {
                    PlatformBridge.openExternalUrl(uri)
                }
            }
        }
    }

    val sheetShape = RoundedCornerShape(14.dp)

    Column(modifier = Modifier.fillMaxSize().background(if (isWide) c.sidebar else c.canvas)) {
        // Row 1 — Seamless Browser-Style Tab Bar (Wide) / Clean Single Mobile Bar (Narrow)
        WorkspaceTabBar(
            state = state,
            isWide = isWide,
            effectiveMode = effectiveMode,
            isMacImmersive = isMacImmersive,
            windowDragWrapper = windowDragWrapper,
            onOpenLeftDrawer = onOpenLeftDrawer,
            onOpenRightDrawer = onOpenRightDrawer,
            onTitleClick = { state.activeNote?.let { renamingNote = it } },
            onFindInNote = { state.showInNoteFind = true },
            onCopyFullText = {
                PlatformBridge.copyToClipboard(state.editorValue.text)
                copiedToastVisible = true
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (isWide) Modifier.clip(sheetShape).background(c.canvas)
                    else Modifier.background(c.canvas),
                ),
        ) {
            AnimatedVisibility(
                visible = state.showInNoteFind && state.activeNote != null,
                enter = expandVertically(tween(170, easing = FastOutSlowInEasing)) + fadeIn(tween(140)),
                exit = shrinkVertically(tween(140, easing = FastOutSlowInEasing)) + fadeOut(tween(110)),
            ) {
                InNoteFindBar(
                    query = findQuery,
                    matchCount = findMatches.size,
                    activeIndex = safeMatchIdx,
                    activeMatch = activeMatch,
                    showPreviewSnippet = effectiveMode == NoteViewMode.PREVIEW,
                    onQueryChange = { findQuery = it },
                    onPrev = {
                        if (findMatches.isNotEmpty()) {
                            activeMatchIdx = InNoteFindHelper.stepIndex(safeMatchIdx, findMatches.size, -1)
                            findJumpNonce++
                        }
                    },
                    onNext = {
                        if (findMatches.isNotEmpty()) {
                            activeMatchIdx = InNoteFindHelper.stepIndex(safeMatchIdx, findMatches.size, 1)
                            findJumpNonce++
                        }
                    },
                    onClose = { state.showInNoteFind = false },
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding(),
            ) {
                val containerMaxWidth = maxWidth
                val containerMaxHeight = maxHeight

                if (state.activeNote == null) {
                    EmptyWorkspaceState()
                } else {
                    Crossfade(
                        targetState = effectiveMode,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "viewModeCrossfade",
                    ) { mode ->
                        when (mode) {
                            NoteViewMode.PREVIEW -> PreviewPane(
                                state = state,
                                isWide = isWide,
                                isSplit = false,
                                uriHandler = customUriHandler,
                                activeMatch = activeMatch,
                                findJumpNonce = findJumpNonce,
                            )
                            NoteViewMode.EDIT -> EditPane(
                                state = state,
                                showToolbar = state.showFormattingBar,
                                isSplit = false,
                                findQuery = if (state.showInNoteFind) findQuery else "",
                                activeMatch = activeMatch,
                                findJumpNonce = findJumpNonce,
                            )
                            NoteViewMode.SPLIT -> {
                                val splitState = remember { SplitScrollState() }
                                SplitSyncedViewport(
                                    activeNotePath = activeNotePath,
                                    splitState = splitState,
                                    dividerColor = c.sidebar,
                                    editorPane = { viewportHeight ->
                                        EditPane(
                                            state = state,
                                            showToolbar = false,
                                            isSplit = true,
                                            findQuery = if (state.showInNoteFind) findQuery else "",
                                            activeMatch = activeMatch,
                                            findJumpNonce = findJumpNonce,
                                            externalViewportHeight = viewportHeight,
                                            onScrollToEditorY = { targetY -> splitState.animateToEditorY(targetY) },
                                            onEditorHeadingsUpdated = { splitState.updateEditorHeadings(it) },
                                        )
                                    },
                                    previewPane = { viewportHeight ->
                                        PreviewPane(
                                            state = state,
                                            isWide = isWide,
                                            isSplit = true,
                                            uriHandler = customUriHandler,
                                            activeMatch = activeMatch,
                                            findJumpNonce = findJumpNonce,
                                            externalViewportHeight = viewportHeight,
                                            onPreviewHeadingsUpdated = { splitState.updatePreviewHeadings(it) },
                                        )
                                    },
                                )
                            }
                        }
                    }

                    // Brief floating toast confirming clipboard copy
                    androidx.compose.animation.AnimatedVisibility(
                        visible = copiedToastVisible,
                        enter = fadeIn(tween(140)) + expandVertically(tween(140)),
                        exit = fadeOut(tween(160)) + shrinkVertically(tween(140)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .shadow(6.dp, RoundedCornerShape(50))
                                .clip(RoundedCornerShape(50))
                                .background(c.surfaceHigh)
                                .padding(horizontal = 16.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = "已复制全文",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = c.textPrimary,
                            )
                        }
                    }

                    // Bottom-right quiet plain word count (no background box)
                    val barVisible = effectiveMode == NoteViewMode.EDIT && state.showFormattingBar
                    val pillBottomPad by animateDpAsState(
                        targetValue = if (barVisible) 48.dp else 10.dp,
                        animationSpec = tween(160, easing = FastOutSlowInEasing),
                        label = "wordCountPad",
                    )
                    Text(
                        text = "${state.activeWordCount} 字",
                        fontSize = 11.sp,
                        color = c.textMuted.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                            .padding(end = 16.dp, bottom = pillBottomPad),
                    )

                    // Floating draggable landscape/portrait preview toggle button on Android
                    if (PlatformBridge.isAndroid && effectiveMode == NoteViewMode.PREVIEW) {
                        DraggableLandscapeButton(
                            isLandscape = state.isLandscapePreview,
                            containerMaxWidth = containerMaxWidth,
                            containerMaxHeight = containerMaxHeight,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime)),
                            onClick = { state.toggleLandscapePreview() },
                        )
                    }
                }
            }
        }
    }

    missingWikilink?.let { target ->
        AlertDialog(
            onDismissRequest = { missingWikilink = null },
            title = { Text("笔记不存在") },
            text = { Text("未找到「$target」，是否立即创建这篇新笔记？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.createNote(target)
                        missingWikilink = null
                    },
                ) { Text("创建并打开") }
            },
            dismissButton = {
                TextButton(onClick = { missingWikilink = null }) { Text("取消") }
            },
        )
    }

    renamingNote?.let { target ->
        RenameNoteDialog(
            note = target,
            onDismiss = { renamingNote = null },
            onConfirm = { newName ->
                state.renameNode(target, newName)
                renamingNote = null
            },
        )
    }
}

@Composable
private fun WorkspaceTabBar(
    state: TipsStateHolder,
    isWide: Boolean,
    effectiveMode: NoteViewMode,
    isMacImmersive: Boolean,
    windowDragWrapper: @Composable (@Composable () -> Unit) -> Unit,
    onOpenLeftDrawer: (() -> Unit)?,
    onOpenRightDrawer: (() -> Unit)?,
    onTitleClick: () -> Unit,
    onFindInNote: () -> Unit,
    onCopyFullText: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val leftPad = if (isMacImmersive && isWide && !state.sidebarVisible) 76.dp else 8.dp
    var moreMenuOpen by remember { mutableStateOf(false) }

    windowDragWrapper {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.sidebar)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isWide) 46.dp else if (isMobile) 58.dp else 54.dp)
                    .padding(
                        start = if (isWide && !state.sidebarVisible) leftPad else if (isWide) 6.dp else leftPad,
                        end = if (isWide) 10.dp else 8.dp,
                        top = if (isWide) 0.dp else 6.dp,
                        bottom = if (isWide) 0.dp else 6.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isWide && onOpenLeftDrawer != null) {
                    ToolbarIconButton(
                        icon = ObsidianIcons.Menu,
                        contentDescription = "目录",
                        size = if (isMobile) 40.dp else 32.dp,
                        iconSize = if (isMobile) 22.dp else 18.dp,
                        tonalBackground = true,
                        onClick = onOpenLeftDrawer,
                    )
                    Spacer(Modifier.width(4.dp))
                } else if (isWide && !state.sidebarVisible) {
                    ToolbarIconButton(
                        icon = ObsidianIcons.PanelLeft,
                        contentDescription = "展开侧栏",
                        size = 32.dp,
                        iconSize = 18.dp,
                        tonalBackground = true,
                        onClick = { state.toggleSidebar() },
                    )
                    Spacer(Modifier.width(8.dp))
                }

                if (isWide) {
                    val activeNote = state.activeNote
                    val folderPrefix = remember(activeNote?.path, activeNote?.relativePath) {
                        if (activeNote == null) {
                            ""
                        } else {
                            val parts = activeNote.relativePath.replace('\\', '/').split('/').filter { it.isNotEmpty() }
                            val folderSegments = parts.dropLast(1)
                            if (folderSegments.isEmpty()) "" else "${folderSegments.joinToString(" / ")} / "
                        }
                    }
                    val desktopTitleStyle = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ToolbarIconButton(
                            icon = ObsidianIcons.ArrowLeft,
                            contentDescription = "后退",
                            size = 30.dp,
                            iconSize = 16.dp,
                            enabled = state.canGoBack,
                            onClick = { state.goBack() },
                        )
                        ToolbarIconButton(
                            icon = ObsidianIcons.ArrowRight,
                            contentDescription = "前进",
                            size = 30.dp,
                            iconSize = 16.dp,
                            enabled = state.canGoForward,
                            onClick = { state.goForward() },
                        )
                        Spacer(Modifier.width(6.dp))
                        if (activeNote == null) {
                            Text(
                                text = state.vaultName,
                                fontSize = 13.sp,
                                lineHeight = 13.sp,
                                color = c.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            if (folderPrefix.isNotEmpty()) {
                                Text(
                                    text = folderPrefix,
                                    fontSize = 13.sp,
                                    lineHeight = 13.sp,
                                    color = c.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val titleInteraction = remember { MutableInteractionSource() }
                            val titleHovered by titleInteraction.collectIsHoveredAsState()
                            val titleBg by animateColorAsState(
                                targetValue = if (titleHovered) c.surfaceContainer.copy(alpha = 0.78f) else c.surfaceContainer.copy(alpha = 0f),
                                animationSpec = tween(120),
                                label = "titleHoverBg",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .springPressScale(titleInteraction, pressedScale = 0.96f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(titleBg)
                                    .hoverable(titleInteraction)
                                    .clickable(
                                        interactionSource = titleInteraction,
                                        indication = null,
                                        onClick = onTitleClick,
                                    )
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = activeNote.nameWithoutExtension,
                                    style = desktopTitleStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            AnimatedVisibility(
                                visible = state.isDirty,
                                enter = fadeIn(tween(120)),
                                exit = fadeOut(tween(120)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(c.accent),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                } else {
                    val activeNote = state.activeNote
                    val titleStyle = TextStyle(
                        fontSize = if (isMobile) 16.5.sp else 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val mobileTitleInteraction = remember { MutableInteractionSource() }
                        Text(
                            text = activeNote?.nameWithoutExtension ?: state.vaultName,
                            style = titleStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .then(
                                    if (activeNote != null) {
                                        Modifier
                                            .springPressScale(mobileTitleInteraction, pressedScale = 0.96f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(
                                                interactionSource = mobileTitleInteraction,
                                                indication = null,
                                                onClick = onTitleClick,
                                            )
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                        AnimatedVisibility(
                            visible = state.isDirty,
                            enter = fadeIn(tween(120)),
                            exit = fadeOut(tween(120)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .size(if (isMobile) 6.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(c.accent),
                            )
                        }
                    }

                    if (state.activeNote != null) {
                        Spacer(Modifier.width(8.dp))
                        Row(
                            modifier = Modifier
                                .height(if (isMobile) 36.dp else 32.dp)
                                .clip(RoundedCornerShape(50))
                                .background(c.surfaceContainer)
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ModePillItem(
                                label = "预览",
                                icon = ObsidianIcons.Eye,
                                selected = effectiveMode == NoteViewMode.PREVIEW,
                                horizontalPadding = if (isMobile) 10.dp else 9.dp,
                                fontSize = if (isMobile) 13.sp else 12.sp,
                                iconSize = if (isMobile) 15.5.dp else 14.dp,
                                activeBackground = c.activePill,
                            ) {
                                state.updateViewMode(NoteViewMode.PREVIEW)
                            }
                            ModePillItem(
                                label = "编辑",
                                icon = ObsidianIcons.Pencil,
                                selected = effectiveMode == NoteViewMode.EDIT,
                                horizontalPadding = if (isMobile) 10.dp else 9.dp,
                                fontSize = if (isMobile) 13.sp else 12.sp,
                                iconSize = if (isMobile) 15.5.dp else 14.dp,
                                activeBackground = c.activePill,
                            ) {
                                state.updateViewMode(NoteViewMode.EDIT)
                            }
                        }
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AnimatedVisibility(
                            visible = state.activeNote != null && effectiveMode == NoteViewMode.EDIT,
                            enter = fadeIn(tween(130)),
                            exit = fadeOut(tween(100)),
                        ) {
                            val aaBg by animateColorAsState(
                                targetValue = if (state.showFormattingBar) c.activePill else c.surfaceContainer,
                                animationSpec = tween(130),
                                label = "aaBg",
                            )
                            val aaFg by animateColorAsState(
                                targetValue = if (state.showFormattingBar) c.onSecondaryContainer else c.textSecondary,
                                animationSpec = tween(130),
                                label = "aaFg",
                            )
                            val aaInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .springPressScale(aaInteraction, pressedScale = 0.94f)
                                    .clip(RoundedCornerShape(50))
                                    .background(aaBg)
                                    .clickable(
                                        interactionSource = aaInteraction,
                                        indication = null,
                                    ) { state.toggleFormattingBar() }
                                    .padding(horizontal = 11.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Aa",
                                    fontSize = 12.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = aaFg,
                                )
                            }
                        }

                        if (state.activeNote != null) {
                            Row(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(c.surfaceContainer)
                                    .padding(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ModePillItem(
                                    label = "预览",
                                    icon = ObsidianIcons.Eye,
                                    selected = effectiveMode == NoteViewMode.PREVIEW,
                                    horizontalPadding = 10.dp,
                                    fontSize = 12.sp,
                                    iconSize = 14.dp,
                                ) {
                                    state.updateViewMode(NoteViewMode.PREVIEW)
                                }
                                ModePillItem(
                                    label = "分屏",
                                    icon = ObsidianIcons.Columns,
                                    selected = effectiveMode == NoteViewMode.SPLIT,
                                    horizontalPadding = 10.dp,
                                    fontSize = 12.sp,
                                    iconSize = 14.dp,
                                ) {
                                    state.updateViewMode(NoteViewMode.SPLIT)
                                }
                                ModePillItem(
                                    label = "编辑",
                                    icon = ObsidianIcons.Pencil,
                                    selected = effectiveMode == NoteViewMode.EDIT,
                                    horizontalPadding = 10.dp,
                                    fontSize = 12.sp,
                                    iconSize = 14.dp,
                                ) {
                                    state.updateViewMode(NoteViewMode.EDIT)
                                }
                            }
                        }

                        state.activeNote?.let { activeNote ->
                            NoteMoreMenuButton(
                                note = activeNote,
                                isPinned = activeNote.path in state.pinnedPaths,
                                isWide = true,
                                isFullWidth = state.isFullWidthPreview,
                                expanded = moreMenuOpen,
                                onExpandedChange = { moreMenuOpen = it },
                                onFindInNote = onFindInNote,
                                onRename = onTitleClick,
                                onCopyFullText = onCopyFullText,
                                onTogglePin = { state.togglePin(activeNote) },
                                onToggleFullWidth = { state.toggleFullWidthPreview() },
                                onDelete = { state.deleteNode(activeNote) },
                            )
                        }

                        ToolbarIconButton(
                            icon = ObsidianIcons.PanelRight,
                            contentDescription = "大纲/反链/历史",
                            size = 32.dp,
                            iconSize = 18.dp,
                            tonalBackground = true,
                            active = state.rightSidebarVisible,
                            onClick = { state.toggleRightSidebar() },
                        )
                    }
                } else if (onOpenRightDrawer != null) {
                    state.activeNote?.let { activeNote ->
                        Spacer(Modifier.width(4.dp))
                        NoteMoreMenuButton(
                            note = activeNote,
                            isPinned = activeNote.path in state.pinnedPaths,
                            isWide = false,
                            isFullWidth = state.isFullWidthPreview,
                            expanded = moreMenuOpen,
                            onExpandedChange = { moreMenuOpen = it },
                            onFindInNote = onFindInNote,
                            onRename = onTitleClick,
                            onCopyFullText = onCopyFullText,
                            onTogglePin = { state.togglePin(activeNote) },
                            onToggleFullWidth = { state.toggleFullWidthPreview() },
                            onDelete = { state.deleteNode(activeNote) },
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    ToolbarIconButton(
                        icon = ObsidianIcons.PanelRight,
                        contentDescription = "大纲/反链/历史",
                        size = if (isMobile) 40.dp else 32.dp,
                        iconSize = if (isMobile) 22.dp else 18.dp,
                        tonalBackground = true,
                        onClick = onOpenRightDrawer,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModePillItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    horizontalPadding: Dp = 10.dp,
    fontSize: TextUnit = 12.sp,
    iconSize: Dp = 14.dp,
    activeBackground: Color? = null,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val resolvedActiveBg = activeBackground ?: c.activePill
    val bg by animateColorAsState(
        targetValue = if (selected) resolvedActiveBg else resolvedActiveBg.copy(alpha = 0f),
        animationSpec = tween(140),
        label = "modePillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) c.onSecondaryContainer else c.textPrimary.copy(alpha = 0.72f),
        animationSpec = tween(140),
        label = "modePillFg",
    )

    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .springPressScale(interactionSource, pressedScale = 0.94f)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(iconSize),
        )
        Text(
            text = label,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
        )
    }
}

internal object SplitScrollSyncHelper {
    /**
     * Maps [sourceScroll] in [0, sourceMax] to [0, targetMax] using piecewise linear
     * interpolation across strictly increasing [anchors] (sourceY to targetY).
     * Automatically filters out-of-range or non-monotonic anchors so the mapping is
     * guaranteed continuous, monotonic, and exact at 0 and max.
     */
    fun mapScrollPosition(
        sourceScroll: Int,
        sourceMax: Int,
        targetMax: Int,
        anchors: List<Pair<Float, Float>> = emptyList(),
    ): Int {
        if (sourceMax <= 0 || targetMax <= 0) return 0
        val clampedSource = sourceScroll.coerceIn(0, sourceMax).toFloat()
        if (clampedSource <= 0f) return 0
        if (clampedSource >= sourceMax.toFloat()) return targetMax

        val points = ArrayList<Pair<Float, Float>>(anchors.size + 2)
        points.add(0f to 0f)
        var lastS = 0f
        var lastT = 0f
        val maxS = sourceMax.toFloat()
        val maxT = targetMax.toFloat()
        for ((s, t) in anchors) {
            if (s > lastS && s < maxS && t > lastT && t < maxT) {
                points.add(s to t)
                lastS = s
                lastT = t
            }
        }
        points.add(maxS to maxT)

        for (i in 0 until points.lastIndex) {
            val (s0, t0) = points[i]
            val (s1, t1) = points[i + 1]
            if (clampedSource <= s1) {
                val span = s1 - s0
                val fraction = if (span > 0f) (clampedSource - s0) / span else 0f
                return (t0 + (t1 - t0) * fraction).roundToInt().coerceIn(0, targetMax)
            }
        }
        return targetMax
    }

    /**
     * Given a single [masterScroll] in [0, masterMax] where masterMax = maxOf(editorMax, previewMax),
     * returns the exact same-frame (editorY, previewY) viewport offsets so the taller pane moves 1:1
     * with the scroll gesture while the shorter pane tracks it continuously across heading anchors.
     */
    fun computeSyncedPaneOffsets(
        masterScroll: Int,
        masterMax: Int,
        editorMax: Int,
        previewMax: Int,
        editorToPreviewAnchors: List<Pair<Float, Float>> = emptyList(),
    ): Pair<Int, Int> {
        if (masterMax <= 0) return 0 to 0
        val clamped = masterScroll.coerceIn(0, masterMax)
        return if (previewMax >= editorMax) {
            val previewY = clamped.coerceIn(0, previewMax)
            val editorY = if (editorMax <= 0) {
                0
            } else {
                mapScrollPosition(
                    sourceScroll = previewY,
                    sourceMax = previewMax,
                    targetMax = editorMax,
                    anchors = editorToPreviewAnchors.map { (e, p) -> p to e },
                )
            }
            editorY to previewY
        } else {
            val editorY = clamped.coerceIn(0, editorMax)
            val previewY = if (previewMax <= 0) {
                0
            } else {
                mapScrollPosition(
                    sourceScroll = editorY,
                    sourceMax = editorMax,
                    targetMax = previewMax,
                    anchors = editorToPreviewAnchors,
                )
            }
            editorY to previewY
        }
    }

    /**
     * Inverse mapping for jumping to a specific [editorY] (e.g. outline click or in-note find)
     * in single-axis split mode.
     */
    fun mapEditorYToMasterScroll(
        editorY: Int,
        editorMax: Int,
        previewMax: Int,
        masterMax: Int,
        editorToPreviewAnchors: List<Pair<Float, Float>> = emptyList(),
    ): Int {
        if (masterMax <= 0 || editorMax <= 0) return 0
        val clampedEditor = editorY.coerceIn(0, editorMax)
        return if (editorMax >= previewMax) {
            clampedEditor.coerceIn(0, masterMax)
        } else {
            mapScrollPosition(
                sourceScroll = clampedEditor,
                sourceMax = editorMax,
                targetMax = previewMax,
                anchors = editorToPreviewAnchors,
            ).coerceIn(0, masterMax)
        }
    }

    fun normalizeHeadingTitle(raw: String): String =
        raw.trim()
            .trimStart('#')
            .trimEnd('#')
            .trim()
            .replace(Regex("\\s+"), " ")
            .lowercase()

    /**
     * Pairs editor and preview headings in document order by normalized title so any
     * extra/missing heading on either side is skipped without skewing later anchors.
     */
    fun matchHeadingAnchors(
        editorHeadings: List<Pair<String, Float>>,
        previewHeadings: List<Pair<String, Float>>,
    ): List<Pair<Float, Float>> {
        if (editorHeadings.isEmpty() || previewHeadings.isEmpty()) return emptyList()
        val normPreview = previewHeadings.map { (title, y) -> normalizeHeadingTitle(title) to y }
        val result = ArrayList<Pair<Float, Float>>()
        var pCursor = 0
        for ((eTitle, eY) in editorHeadings) {
            val normE = normalizeHeadingTitle(eTitle)
            if (normE.isEmpty()) continue
            var foundIdx = -1
            for (j in pCursor until normPreview.size) {
                if (normPreview[j].first == normE) {
                    foundIdx = j
                    break
                }
            }
            if (foundIdx >= 0) {
                result.add(eY to normPreview[foundIdx].second)
                pCursor = foundIdx + 1
            }
        }
        return result
    }
}

private class LayoutCoordsHolder(var coords: LayoutCoordinates? = null)

@Stable
private class SplitScrollState {
    var scrollOffset by mutableFloatStateOf(0f)
    var editorMax: Int = 0
    var previewMax: Int = 0
    var masterMax: Int = 0
    var anchorRevision by mutableIntStateOf(0)
    private var editorHeadings: List<Pair<String, Float>> = emptyList()
    private var previewHeadings: List<Pair<String, Float>> = emptyList()
    private var cachedAnchors: List<Pair<Float, Float>> = emptyList()

    val scrollableState = ScrollableState { delta ->
        val maxF = masterMax.toFloat().coerceAtLeast(0f)
        val old = scrollOffset.coerceIn(0f, maxF)
        val next = (old + delta).coerceIn(0f, maxF)
        scrollOffset = next
        next - old
    }

    fun reset() {
        scrollOffset = 0f
        editorHeadings = emptyList()
        previewHeadings = emptyList()
        cachedAnchors = emptyList()
        anchorRevision++
    }

    fun updateEditorHeadings(newList: List<Pair<String, Float>>) {
        if (headingListsApproxEqual(editorHeadings, newList)) return
        editorHeadings = newList
        cachedAnchors = SplitScrollSyncHelper.matchHeadingAnchors(editorHeadings, previewHeadings)
        anchorRevision++
    }

    fun updatePreviewHeadings(newList: List<Pair<String, Float>>) {
        if (headingListsApproxEqual(previewHeadings, newList)) return
        previewHeadings = newList
        cachedAnchors = SplitScrollSyncHelper.matchHeadingAnchors(editorHeadings, previewHeadings)
        anchorRevision++
    }

    fun currentAnchors(): List<Pair<Float, Float>> = cachedAnchors

    suspend fun animateToEditorY(editorY: Int) {
        val targetMaster = SplitScrollSyncHelper.mapEditorYToMasterScroll(
            editorY = editorY,
            editorMax = editorMax,
            previewMax = previewMax,
            masterMax = masterMax,
            editorToPreviewAnchors = cachedAnchors,
        )
        val delta = targetMaster.toFloat() - scrollOffset
        if (abs(delta) > 0.5f) {
            scrollableState.animateScrollBy(delta)
        }
    }

    private fun headingListsApproxEqual(
        a: List<Pair<String, Float>>,
        b: List<Pair<String, Float>>,
    ): Boolean {
        if (a.size != b.size) return false
        for (i in a.indices) {
            if (a[i].first != b[i].first) return false
            if (abs(a[i].second - b[i].second) > 1f) return false
        }
        return true
    }
}

@Composable
private fun SplitSyncedViewport(
    activeNotePath: String?,
    splitState: SplitScrollState,
    dividerColor: Color,
    editorPane: @Composable (viewportHeight: Dp) -> Unit,
    previewPane: @Composable (viewportHeight: Dp) -> Unit,
) {
    LaunchedEffect(activeNotePath) {
        splitState.reset()
    }
    val layoutDirection = LocalLayoutDirection.current
    val reverseDirection = ScrollableDefaults.reverseDirection(
        layoutDirection = layoutDirection,
        orientation = Orientation.Vertical,
        reverseScrolling = false,
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .scrollable(
                state = splitState.scrollableState,
                orientation = Orientation.Vertical,
                reverseDirection = reverseDirection,
                flingBehavior = ScrollableDefaults.flingBehavior(),
            ),
    ) {
        val viewportHeightDp = maxHeight
        val viewportHeightPx = constraints.maxHeight
        val dividerWidthDp = 6.dp
        val density = LocalDensity.current
        val dividerWidthPx = with(density) { dividerWidthDp.roundToPx() }

        Layout(
            content = {
                editorPane(viewportHeightDp)
                previewPane(viewportHeightDp)
            },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, constraints ->
            val totalWidth = constraints.maxWidth
            val paneWidth = ((totalWidth - dividerWidthPx).coerceAtLeast(0)) / 2
            val rightPaneWidth = (totalWidth - dividerWidthPx - paneWidth).coerceAtLeast(0)
            val editorPlaceable = measurables[0].measure(
                Constraints(
                    minWidth = paneWidth,
                    maxWidth = paneWidth,
                    minHeight = viewportHeightPx,
                    maxHeight = Constraints.Infinity,
                ),
            )
            val previewPlaceable = measurables[1].measure(
                Constraints(
                    minWidth = rightPaneWidth,
                    maxWidth = rightPaneWidth,
                    minHeight = viewportHeightPx,
                    maxHeight = Constraints.Infinity,
                ),
            )
            val totalHeight = maxOf(editorPlaceable.height, previewPlaceable.height, viewportHeightPx)
            val masterMax = (totalHeight - viewportHeightPx).coerceAtLeast(0)
            val editorMax = (editorPlaceable.height - viewportHeightPx).coerceAtLeast(0)
            val previewMax = (previewPlaceable.height - viewportHeightPx).coerceAtLeast(0)
            splitState.editorMax = editorMax
            splitState.previewMax = previewMax
            splitState.masterMax = masterMax

            layout(totalWidth, viewportHeightPx) {
                @Suppress("UNUSED_VARIABLE")
                val rev = splitState.anchorRevision
                val s = splitState.scrollOffset.roundToInt().coerceIn(0, masterMax)
                val (editorY, previewY) = SplitScrollSyncHelper.computeSyncedPaneOffsets(
                    masterScroll = s,
                    masterMax = masterMax,
                    editorMax = editorMax,
                    previewMax = previewMax,
                    editorToPreviewAnchors = splitState.currentAnchors(),
                )
                // Place both panes via independent hardware GraphicsLayers in the exact same frame:
                // zero CPU redraw during scroll, zero parent-layer invalidation, 0-frame lag.
                editorPlaceable.placeRelativeWithLayer(x = 0, y = -editorY)
                previewPlaceable.placeRelativeWithLayer(x = paneWidth + dividerWidthPx, y = -previewY)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(dividerWidthDp)
                .fillMaxHeight()
                .background(dividerColor),
        )
    }
}

@Composable
private fun EditPane(
    state: TipsStateHolder,
    showToolbar: Boolean,
    isSplit: Boolean,
    findQuery: String = "",
    activeMatch: InNoteMatch? = null,
    findJumpNonce: Long = 0L,
    externalViewportHeight: Dp? = null,
    onScrollToEditorY: (suspend (Int) -> Unit)? = null,
    onEditorHeadingsUpdated: ((List<Pair<String, Float>>) -> Unit)? = null,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val scrollState = rememberScrollState()
    val editorFocusRequester = remember { FocusRequester() }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val density = LocalDensity.current
    val currentOnEditorHeadings by rememberUpdatedState(onEditorHeadingsUpdated)
    LaunchedEffect(textLayoutResult, state.outline, state.editorValue.text) {
        val callback = currentOnEditorHeadings ?: return@LaunchedEffect
        val list = ArrayList<Pair<String, Float>>(state.outline.size)
        val layout = textLayoutResult
        val text = state.editorValue.text
        if (layout != null && text.isNotEmpty() && state.outline.isNotEmpty()) {
            val topPadPx = with(density) { 24.dp.toPx() }
            var charOffset = 0
            var lineIdx = 0
            for (item in state.outline) {
                val targetLineIdx = (item.lineNumber - 1).coerceAtLeast(0)
                while (lineIdx < targetLineIdx && charOffset < text.length) {
                    val nl = text.indexOf('\n', charOffset)
                    if (nl < 0) {
                        charOffset = text.length
                        break
                    }
                    charOffset = nl + 1
                    lineIdx++
                }
                val safeOffset = charOffset.coerceIn(0, text.length - 1)
                val y = layout.getLineTop(layout.getLineForOffset(safeOffset)) + topPadPx
                list.add(item.title to y)
            }
        }
        callback(list)
    }
    LaunchedEffect(state.activeNote?.path) {
        if (externalViewportHeight == null) {
            scrollState.scrollTo(0)
        }
        if (!isMobile && !isSplit) {
            runCatching { editorFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(findJumpNonce, activeMatch) {
        if (findJumpNonce == 0L) return@LaunchedEffect
        val match = activeMatch ?: return@LaunchedEffect
        val text = state.editorValue.text
        if (match.start < 0 || match.end > text.length) return@LaunchedEffect
        state.onEditorValueChange(state.editorValue.copy(selection = TextRange(match.start, match.end)))
        val topBufferPx = with(density) { 40.dp.toPx() }
        val layout = textLayoutResult
        val targetY = if (layout != null && text.isNotEmpty()) {
            val safeOffset = match.start.coerceIn(0, text.length - 1)
            layout.getLineTop(layout.getLineForOffset(safeOffset))
        } else {
            val totalLines = text.count { it == '\n' }.coerceAtLeast(1)
            (match.lineIndex.toFloat() / totalLines) * scrollState.maxValue
        }
        val targetPos = (targetY - topBufferPx).roundToInt().coerceAtLeast(0)
        if (onScrollToEditorY != null) {
            onScrollToEditorY(targetPos)
        } else {
            scrollState.animateScrollTo(targetPos.coerceIn(0, scrollState.maxValue))
        }
    }
    LaunchedEffect(state.outlineJumpRequest) {
        val req = state.outlineJumpRequest ?: return@LaunchedEffect
        val text = state.editorValue.text
        val targetLineIdx = (req.item.lineNumber - 1).coerceAtLeast(0)
        var charOffset = 0
        var lineIdx = 0
        while (lineIdx < targetLineIdx && charOffset < text.length) {
            val nl = text.indexOf('\n', charOffset)
            if (nl < 0) {
                charOffset = text.length
                break
            }
            charOffset = nl + 1
            lineIdx++
        }
        state.onEditorValueChange(state.editorValue.copy(selection = TextRange(charOffset)))
        val topBufferPx = with(density) { 12.dp.toPx() }
        val layout = textLayoutResult
        val targetY = if (layout != null && text.isNotEmpty()) {
            val safeOffset = charOffset.coerceIn(0, text.length - 1)
            layout.getLineTop(layout.getLineForOffset(safeOffset))
        } else {
            val totalLines = text.count { it == '\n' }.coerceAtLeast(1)
            (targetLineIdx.toFloat() / totalLines) * scrollState.maxValue
        }
        val targetPos = (targetY - topBufferPx).roundToInt().coerceAtLeast(0)
        if (onScrollToEditorY != null) {
            onScrollToEditorY(targetPos)
        } else {
            scrollState.animateScrollTo(targetPos.coerceIn(0, scrollState.maxValue))
        }
    }
    val editFontSize = if (isMobile) 16.sp else 15.sp
    val editLineHeight = if (isMobile) 28.sp else 26.sp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizPad = if (isSplit) 24.dp else if (isMobile) 18.dp else 28.dp
    val bottomPad = 20.dp + if (showToolbar) 0.dp else navBottom
    val activeRange = activeMatch?.let { it.start until it.end }
    val liveTransformation = remember(c, isMobile, findQuery, activeRange) {
        MarkdownLiveVisualTransformation(c, isMobile, findQuery, activeRange)
    }

    if (externalViewportHeight != null) {
        val minEditorHeight = (externalViewportHeight - 24.dp - bottomPad).coerceAtLeast(240.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = externalViewportHeight)
                .background(c.canvas)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    runCatching { editorFocusRequester.requestFocus() }
                }
                .padding(
                    start = horizPad,
                    end = horizPad,
                    top = 24.dp,
                    bottom = bottomPad,
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()) {
                BasicTextField(
                    value = state.editorValue,
                    onValueChange = { state.onEditorValueChange(it) },
                    onTextLayout = { textLayoutResult = it },
                    visualTransformation = liveTransformation,
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Default,
                        fontSize = editFontSize,
                        lineHeight = editLineHeight,
                        color = c.textPrimary,
                    ),
                    cursorBrush = SolidColor(c.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minEditorHeight)
                        .focusRequester(editorFocusRequester),
                )
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(c.canvas),
        ) {
            val minEditorHeight = (maxHeight - 24.dp - bottomPad).coerceAtLeast(240.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        runCatching { editorFocusRequester.requestFocus() }
                    }
                    .padding(
                        start = horizPad,
                        end = horizPad,
                        top = 24.dp,
                        bottom = bottomPad,
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()) {
                    BasicTextField(
                        value = state.editorValue,
                        onValueChange = { state.onEditorValueChange(it) },
                        onTextLayout = { textLayoutResult = it },
                        visualTransformation = liveTransformation,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Default,
                            fontSize = editFontSize,
                            lineHeight = editLineHeight,
                            color = c.textPrimary,
                        ),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = minEditorHeight)
                            .focusRequester(editorFocusRequester),
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = showToolbar,
            enter = expandVertically(tween(160, easing = FastOutSlowInEasing)) + fadeIn(tween(130)),
            exit = shrinkVertically(tween(130, easing = FastOutSlowInEasing)) + fadeOut(tween(110)),
        ) {
            MarkdownToolbar(
                currentText = state.editorValue.text,
                selection = state.editorValue.selection,
                onApply = { newText, newSel ->
                    state.onEditorValueChange(state.editorValue.copy(text = newText, selection = newSel))
                },
            )
        }
    }
}

@Composable
private fun PreviewPane(
    state: TipsStateHolder,
    isWide: Boolean,
    isSplit: Boolean,
    uriHandler: UriHandler,
    activeMatch: InNoteMatch? = null,
    findJumpNonce: Long = 0L,
    externalViewportHeight: Dp? = null,
    onPreviewHeadingsUpdated: ((List<Pair<String, Float>>) -> Unit)? = null,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val raw = state.editorValue.text

    if (raw.isBlank()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (externalViewportHeight != null) Modifier.height(externalViewportHeight)
                    else Modifier.fillMaxSize(),
                )
                .background(c.canvas),
            contentAlignment = Alignment.Center,
        ) {
            Text("这份笔记还是空的，切换到「编辑」开始书写。", color = c.textMuted, fontSize = if (isMobile) 14.5.sp else 13.5.sp)
        }
        return
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(state.activeNote?.path) {
        if (externalViewportHeight == null) {
            scrollState.scrollTo(0)
        }
    }

    val horizPad = if (isSplit) 24.dp else if (isWide && !state.isFullWidthPreview) 28.dp else if (isMobile) 18.dp else 20.dp
    val wideMode = !isWide || isSplit || state.isFullWidthPreview
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val mdColors = markdownColor(
        codeBackground = c.surfaceContainer.copy(alpha = if (c.isDark) 0.62f else 0.78f),
        inlineCodeBackground = c.surfaceContainer.copy(alpha = if (c.isDark) 0.80f else 0.88f),
        dividerColor = c.border.copy(alpha = if (c.isDark) 0.36f else 0.34f),
        tableBackground = c.canvas,
    )
    val mdTypography = markdownTypography(
        text = TextStyle(
            fontSize = if (isMobile) 16.5.sp else 15.5.sp,
            lineHeight = if (isMobile) 28.sp else 27.sp,
            color = c.textPrimary,
        ),
        paragraph = TextStyle(
            fontSize = if (isMobile) 16.5.sp else 15.5.sp,
            lineHeight = if (isMobile) 28.sp else 27.sp,
            color = c.textPrimary,
        ),
        ordered = TextStyle(
            fontSize = if (isMobile) 16.5.sp else 15.5.sp,
            lineHeight = if (isMobile) 28.sp else 27.sp,
            color = c.textPrimary,
        ),
        bullet = TextStyle(
            fontSize = if (isMobile) 16.5.sp else 15.5.sp,
            lineHeight = if (isMobile) 28.sp else 27.sp,
            color = c.textPrimary,
        ),
        list = TextStyle(
            fontSize = if (isMobile) 16.5.sp else 15.5.sp,
            lineHeight = if (isMobile) 28.sp else 27.sp,
            color = c.textPrimary,
        ),
        table = TextStyle(
            fontSize = if (isMobile) 14.5.sp else 14.sp,
            lineHeight = if (isMobile) 23.sp else 22.sp,
            color = c.textPrimary,
        ),
        h1 = TextStyle(
            fontSize = if (isMobile) 26.sp else 27.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = if (isMobile) 35.sp else 36.sp,
            color = c.textPrimary,
        ),
        h2 = TextStyle(
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 30.sp,
            color = c.textPrimary,
        ),
        h3 = TextStyle(
            fontSize = if (isMobile) 18.sp else 17.5.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 25.sp,
            color = c.textPrimary,
        ),
        h4 = TextStyle(fontSize = if (isMobile) 16.5.sp else 15.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp, color = c.textPrimary),
        h5 = TextStyle(
            fontSize = if (isMobile) 14.5.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 21.sp,
            letterSpacing = 0.1.sp,
            color = c.textPrimary.copy(alpha = 0.88f),
        ),
        h6 = TextStyle(
            fontSize = if (isMobile) 13.sp else 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 19.sp,
            letterSpacing = 0.6.sp,
            color = c.textMuted,
        ),
        code = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = if (isMobile) 13.5.sp else 13.sp,
            lineHeight = if (isMobile) 21.sp else 20.sp,
            color = c.textPrimary.copy(alpha = 0.92f),
        ),
        inlineCode = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = if (isMobile) 14.sp else 13.5.sp,
            color = c.textPrimary.copy(alpha = 0.92f),
        ),
        quote = TextStyle(fontSize = if (isMobile) 15.5.sp else 15.sp, lineHeight = 25.sp, color = c.textSecondary),
        textLink = TextLinkStyles(
            style = SpanStyle(color = c.accent),
            hoveredStyle = SpanStyle(color = c.accent, textDecoration = TextDecoration.Underline),
            pressedStyle = SpanStyle(color = c.accent.copy(alpha = 0.78f), textDecoration = TextDecoration.Underline),
        ),
    )
    val mdDimens = markdownDimens(
        tableCellWidth = 112.dp,
        tableMaxWidth = 2400.dp,
    )
    val mdPadding = markdownPadding(
        block = 12.dp,
        list = 8.dp,
        listItemTop = 5.dp,
        listItemBottom = 8.dp,
        listIndent = 20.dp,
    )

    var lightboxImage by remember { mutableStateOf<Triple<ImageBitmap, String, String>?>(null) }
    val notePath = state.activeNote?.path
    val vaultPath = state.vaultPath
    val density = LocalDensity.current
    val noteImageLinks = remember(raw) { MarkdownParserHelper.extractLocalImageEmbeds(raw) }
    val currentOnPreviewHeadings by rememberUpdatedState(onPreviewHeadingsUpdated)
    val contentRootHolder = remember(notePath, raw) { LayoutCoordsHolder() }
    val headingCoordsByOffset = remember(notePath, raw) { LinkedHashMap<Int, Pair<String, LayoutCoordinates>>() }
    val headingYByOffset = remember(notePath, raw) { LinkedHashMap<Int, Float>() }

    LaunchedEffect(state.outlineJumpRequest) {
        if (isSplit) return@LaunchedEffect
        val req = state.outlineJumpRequest ?: return@LaunchedEffect
        val topBufferPx = with(density) { 12.dp.toPx() }
        val recordedY = headingYByOffset.entries.sortedBy { it.key }.getOrNull(req.outlineIndex)?.value
        val targetY = recordedY ?: run {
            val totalLines = raw.count { it == '\n' }.coerceAtLeast(1)
            ((req.item.lineNumber - 1).coerceAtLeast(0).toFloat() / totalLines) * scrollState.maxValue
        }
        scrollState.animateScrollTo((targetY - topBufferPx).roundToInt().coerceIn(0, scrollState.maxValue))
    }

    LaunchedEffect(findJumpNonce, activeMatch) {
        if (isSplit) return@LaunchedEffect
        if (findJumpNonce == 0L) return@LaunchedEffect
        val match = activeMatch ?: return@LaunchedEffect
        val topBufferPx = with(density) { 36.dp.toPx() }
        val totalLines = raw.count { it == '\n' }.coerceAtLeast(1)
        val sortedYs = headingYByOffset.entries.sortedBy { it.key }.map { it.value }
        val anchors = state.outline.mapIndexedNotNull { idx, item ->
            sortedYs.getOrNull(idx)?.let { y -> (item.lineNumber - 1).coerceAtLeast(0) to y }
        }
        val targetLine = match.lineIndex
        val before = anchors.lastOrNull { it.first <= targetLine }
        val after = anchors.firstOrNull { it.first > targetLine }
        val targetY = when {
            before != null && before.first == targetLine -> before.second
            before != null && after != null && after.first > before.first -> {
                val ratio = (targetLine - before.first).toFloat() / (after.first - before.first).toFloat()
                before.second + (after.second - before.second) * ratio
            }
            before != null && totalLines > before.first -> {
                val ratio = (targetLine - before.first).toFloat() / (totalLines - before.first).coerceAtLeast(1).toFloat()
                before.second + (scrollState.maxValue - before.second) * ratio.coerceIn(0f, 1f)
            }
            after != null && after.first > 0 -> {
                after.second * (targetLine.toFloat() / after.first.toFloat()).coerceIn(0f, 1f)
            }
            else -> (targetLine.toFloat() / totalLines.toFloat()) * scrollState.maxValue
        }
        scrollState.animateScrollTo((targetY - topBufferPx).roundToInt().coerceIn(0, scrollState.maxValue))
    }

    val recomputePreviewHeadings = remember(contentRootHolder, headingCoordsByOffset, headingYByOffset) {
        {
            val root = contentRootHolder.coords
            if (root != null && root.isAttached) {
                var changed = false
                val orderedList = ArrayList<Pair<String, Float>>(headingCoordsByOffset.size)
                for ((offset, entry) in headingCoordsByOffset.entries.sortedBy { it.key }) {
                    val (title, childCoords) = entry
                    if (childCoords.isAttached) {
                        val newY = root.localPositionOf(childCoords, Offset.Zero).y
                        val prev = headingYByOffset[offset]
                        if (prev == null || abs(prev - newY) > 1f) {
                            headingYByOffset[offset] = newY
                            changed = true
                        }
                        orderedList.add(title to (headingYByOffset[offset] ?: newY))
                    }
                }
                if (changed) {
                    currentOnPreviewHeadings?.invoke(orderedList)
                }
            }
        }
    }

    val mdExtendedSpans = markdownExtendedSpans {
        remember {
            ExtendedSpans(
                RoundedCornerSpanPainter(
                    cornerRadius = 4.sp,
                    padding = RoundedCornerSpanPainter.TextPaddingValues(
                        horizontal = 4.sp,
                        vertical = 1.sp,
                    ),
                ),
            )
        }
    }

    val mdComponents = remember(isMobile, notePath, vaultPath, headingCoordsByOffset, recomputePreviewHeadings) {
        markdownComponents(
            heading1 = { model ->
                TrackedMarkdownHeading(1, model, headingCoordsByOffset, recomputePreviewHeadings, CurrentComponentsBridge.heading1)
            },
            heading2 = { model ->
                TrackedMarkdownHeading(2, model, headingCoordsByOffset, recomputePreviewHeadings, CurrentComponentsBridge.heading2)
            },
            heading3 = { model ->
                TrackedMarkdownHeading(3, model, headingCoordsByOffset, recomputePreviewHeadings, CurrentComponentsBridge.heading3)
            },
            heading4 = { model ->
                TrackedMarkdownHeading(4, model, headingCoordsByOffset, recomputePreviewHeadings, CurrentComponentsBridge.heading4)
            },
            heading5 = { model ->
                TrackedMarkdownHeading(5, model, headingCoordsByOffset, recomputePreviewHeadings, CurrentComponentsBridge.heading5)
            },
            heading6 = { model ->
                TrackedMarkdownHeading(6, model, headingCoordsByOffset, recomputePreviewHeadings, CurrentComponentsBridge.heading6)
            },
            codeFence = { model ->
                MarkdownCodeFence(model.content, model.node, model.typography.code) { code, language, style ->
                    TipsMarkdownCodeBlock(code = code, language = language, style = style, isMobile = isMobile)
                }
            },
            codeBlock = { model ->
                MarkdownCodeBlock(model.content, model.node, model.typography.code) { code, language, style ->
                    TipsMarkdownCodeBlock(code = code, language = language, style = style, isMobile = isMobile)
                }
            },
            horizontalRule = {
                val colors = LocalObsidianColors.current
                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    thickness = 1.dp,
                    color = colors.border.copy(alpha = if (colors.isDark) 0.36f else 0.34f),
                )
            },
            blockQuote = { model ->
                TipsMarkdownBlockQuote(
                    content = model.content,
                    node = model.node,
                    style = model.typography.quote,
                )
            },
            unorderedList = { model ->
                TipsMarkdownUnorderedList(
                    content = model.content,
                    node = model.node,
                    style = model.typography.bullet,
                    depth = model.listDepth,
                    isMobile = isMobile,
                )
            },
            checkbox = { model ->
                val s = model.node.startOffset.coerceIn(0, model.content.length)
                val e = model.node.endOffset.coerceIn(s, model.content.length)
                val checked = model.content.substring(s, e).contains('x', ignoreCase = true)
                TipsMarkdownCheckBox(
                    checked = checked,
                    isMobile = isMobile,
                    modifier = Modifier.padding(top = 5.dp),
                )
            },
            orderedList = { model ->
                val colors = LocalObsidianColors.current
                MarkdownOrderedList(
                    content = model.content,
                    node = model.node,
                    style = model.typography.ordered.copy(color = colors.textMuted),
                    depth = model.listDepth,
                    markerModifier = { Modifier.widthIn(min = 22.dp).padding(start = 2.dp, end = 10.dp) },
                )
            },
            table = { TipsMarkdownTable(it.content, it.node, isMobile) },
            image = {
                TipsMarkdownImageNode(
                    content = it.content,
                    node = it.node,
                    activeNotePath = notePath,
                    vaultPath = vaultPath,
                    isMobile = isMobile,
                    onImageClick = { bmp, title, link -> lightboxImage = Triple(bmp, title, link) },
                )
            },
        )
    }
    val imageTransformer = remember(isMobile, notePath, vaultPath, c.border) {
        VaultImageTransformer(
            activeNotePath = notePath,
            vaultPath = vaultPath,
            borderColor = c.border,
            isMobile = isMobile,
            onImageClick = { bmp, title, link -> lightboxImage = Triple(bmp, title, link) },
        )
    }

    val preParsed = state.activeMarkdownState
    val bulletHandler = remember {
        BulletHandler { _, _, _, _, depth ->
            when (depth % 3) {
                0 -> "•"
                1 -> "◦"
                else -> "▪"
            }
        }
    }
    val orderedHandler = remember {
        BulletHandler { _, _, index, listNumber, _ ->
            "${listNumber + index}."
        }
    }

    CompositionLocalProvider(
        LocalUriHandler provides uriHandler,
        LocalBulletListHandler provides bulletHandler,
        LocalOrderedListHandler provides orderedHandler,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (externalViewportHeight != null) {
                        Modifier
                            .heightIn(min = externalViewportHeight)
                            .background(c.canvas)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .background(c.canvas)
                            .verticalScroll(scrollState)
                    },
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .then(
                        if (wideMode) Modifier.fillMaxWidth()
                        else Modifier.widthIn(max = 960.dp).fillMaxWidth(),
                    )
                    .onPlaced { coords ->
                        contentRootHolder.coords = coords
                        recomputePreviewHeadings()
                    }
                    .padding(start = horizPad, end = horizPad, top = 24.dp, bottom = 20.dp + navBottom),
            ) {
                if (preParsed != null) {
                    Markdown(
                        state = preParsed,
                        colors = mdColors,
                        typography = mdTypography,
                        dimens = mdDimens,
                        padding = mdPadding,
                        extendedSpans = mdExtendedSpans,
                        components = mdComponents,
                        imageTransformer = imageTransformer,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    val processed = remember(raw) { MarkdownParserHelper.preprocessWikilinks(raw) }
                    Markdown(
                        content = processed,
                        colors = mdColors,
                        typography = mdTypography,
                        dimens = mdDimens,
                        padding = mdPadding,
                        extendedSpans = mdExtendedSpans,
                        components = mdComponents,
                        imageTransformer = imageTransformer,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    lightboxImage?.let { (bmp, title, link) ->
        ImageLightboxDialog(
            initialBitmap = bmp,
            initialTitle = title,
            initialLink = link,
            allImageLinks = noteImageLinks,
            activeNotePath = notePath,
            vaultPath = vaultPath,
        ) { lightboxImage = null }
    }
}

@Composable
private fun DraggableLandscapeButton(
    isLandscape: Boolean,
    containerMaxWidth: Dp,
    containerMaxHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val density = LocalDensity.current
    val buttonSize = 48.dp
    val marginEnd = 16.dp
    val marginStart = 12.dp
    val marginBottom = 68.dp
    val marginTop = 12.dp

    val minX = with(density) {
        -(containerMaxWidth - buttonSize - marginEnd - marginStart).coerceAtLeast(0.dp).toPx()
    }
    val minY = with(density) {
        -(containerMaxHeight - buttonSize - marginBottom - marginTop).coerceAtLeast(0.dp).toPx()
    }

    var targetOffsetX by remember { mutableStateOf(0f) }
    var targetOffsetY by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(minX, minY) {
        targetOffsetX = targetOffsetX.coerceIn(minX, 0f)
        targetOffsetY = targetOffsetY.coerceIn(minY, 0f)
    }

    val animatedOffsetX by animateFloatAsState(
        targetValue = targetOffsetX,
        animationSpec = if (isDragging) androidx.compose.animation.core.snap() else TipsMotion.BouncySpring,
        label = "fabOffsetX",
    )
    val animatedOffsetY by animateFloatAsState(
        targetValue = targetOffsetY,
        animationSpec = if (isDragging) androidx.compose.animation.core.snap() else TipsMotion.BouncySpring,
        label = "fabOffsetY",
    )

    val fabInteraction = remember { MutableInteractionSource() }
    val bg = if (isLandscape) c.primaryContainer else c.surfaceHigh
    val tint = if (isLandscape) c.onPrimaryContainer else c.textPrimary
    val fabShape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .padding(end = marginEnd, bottom = marginBottom)
            .offset { IntOffset(animatedOffsetX.roundToInt(), animatedOffsetY.roundToInt()) }
            .size(buttonSize)
            .springPressScale(fabInteraction, pressedScale = 0.90f)
            .shadow(6.dp, fabShape, clip = false)
            .clip(fabShape)
            .background(bg)
            .pointerInput(minX, minY) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = {
                        isDragging = false
                        // Magnetically snap to nearest horizontal edge with spring bounce
                        targetOffsetX = if (targetOffsetX < minX / 2f) minX else 0f
                    },
                    onDragCancel = {
                        isDragging = false
                        targetOffsetX = if (targetOffsetX < minX / 2f) minX else 0f
                    },
                ) { change, dragAmount ->
                    change.consume()
                    targetOffsetX = (targetOffsetX + dragAmount.x).coerceIn(minX, 0f)
                    targetOffsetY = (targetOffsetY + dragAmount.y).coerceIn(minY, 0f)
                }
            }
            .clickable(
                interactionSource = fabInteraction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isLandscape) ObsidianIcons.Portrait else ObsidianIcons.RotateLandscape,
            contentDescription = if (isLandscape) "切换竖屏" else "切换横屏",
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun TrackedMarkdownHeading(
    level: Int,
    model: MarkdownComponentModel,
    headingCoordsByOffset: MutableMap<Int, Pair<String, LayoutCoordinates>>,
    onPlacedCallback: () -> Unit,
    delegate: @Composable (MarkdownComponentModel) -> Unit,
) {
    val c = LocalObsidianColors.current
    val isFirstBlock = model.node.startOffset == 0
    val topExtra = if (isFirstBlock) {
        0.dp
    } else {
        when (level) {
            1 -> 16.dp
            2 -> 12.dp
            3 -> 8.dp
            else -> 4.dp
        }
    }
    val bottomExtra = when (level) {
        1 -> 4.dp
        2 -> 2.dp
        else -> 0.dp
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topExtra, bottom = bottomExtra),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onPlaced { coords ->
                    val start = model.node.startOffset.coerceIn(0, model.content.length)
                    val end = model.node.endOffset.coerceIn(start, model.content.length)
                    val rawTitle = model.content.substring(start, end)
                    headingCoordsByOffset[model.node.startOffset] = rawTitle to coords
                    onPlacedCallback()
                },
        ) {
            delegate(model)
        }
        if (level == 1 || level == 2) {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 1.dp,
                color = c.border.copy(alpha = if (c.isDark) 0.38f else 0.34f),
            )
        }
    }
}

@Composable
private fun RenameNoteDialog(
    note: VaultNode,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val originalName = remember(note.path) { note.nameWithoutExtension }
    var value by remember(note.path) {
        mutableStateOf(
            TextFieldValue(
                text = originalName,
                selection = TextRange(0, originalName.length),
            ),
        )
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(note.path) {
        runCatching { focusRequester.requestFocus() }
    }

    val trimmed = value.text.trim()
    val hasInvalidChar = trimmed.any { it == '/' || it == '\\' || it == ':' }
    val errorMsg = when {
        hasInvalidChar -> "名称不能包含 / \\ :"
        else -> null
    }
    val canConfirm = trimmed.isNotEmpty() && !hasInvalidChar && trimmed != originalName

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(c.surfaceHigh)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "重命名笔记",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                ToolbarIconButton(
                    icon = ObsidianIcons.Close,
                    contentDescription = "关闭",
                    size = if (isMobile) 34.dp else 30.dp,
                    iconSize = 15.dp,
                    tonalBackground = true,
                    onClick = onDismiss,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isMobile) 46.dp else 40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surfaceContainer)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.text.isEmpty()) {
                        Text(
                            text = "输入新名称",
                            fontSize = if (isMobile) 14.5.sp else 13.5.sp,
                            color = c.textMuted,
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = { value = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = if (isMobile) 14.5.sp else 13.5.sp,
                            color = c.textPrimary,
                        ),
                        cursorBrush = SolidColor(c.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (canConfirm) onConfirm(trimmed)
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg,
                        fontSize = 12.sp,
                        color = Color(0xFFEF4444),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val cancelInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .height(if (isMobile) 38.dp else 34.dp)
                        .springPressScale(cancelInteraction, pressedScale = 0.94f)
                        .clip(RoundedCornerShape(50))
                        .background(c.surfaceContainer)
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = null,
                            onClick = onDismiss,
                        )
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "取消",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textPrimary,
                    )
                }

                val confirmInteraction = remember { MutableInteractionSource() }
                val confirmBg by animateColorAsState(
                    targetValue = if (canConfirm) c.accent else c.surfaceContainer,
                    animationSpec = tween(140),
                    label = "renameConfirmBg",
                )
                val confirmFg by animateColorAsState(
                    targetValue = if (canConfirm) (if (c.isDark) c.canvas else Color.White) else c.textMuted,
                    animationSpec = tween(140),
                    label = "renameConfirmFg",
                )
                Box(
                    modifier = Modifier
                        .height(if (isMobile) 38.dp else 34.dp)
                        .springPressScale(confirmInteraction, enabled = canConfirm, pressedScale = 0.94f)
                        .clip(RoundedCornerShape(50))
                        .background(confirmBg)
                        .clickable(
                            interactionSource = confirmInteraction,
                            indication = null,
                            enabled = canConfirm,
                            onClick = { onConfirm(trimmed) },
                        )
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "确定",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = confirmFg,
                    )
                }
            }
        }
    }
}

internal data class InNoteMatch(
    val start: Int,
    val end: Int,
    val lineIndex: Int,
    val lineText: String,
    val colStart: Int = 0,
)

internal object InNoteFindHelper {
    fun findMatches(content: String, query: String): List<InNoteMatch> {
        if (content.isEmpty() || query.isEmpty()) return emptyList()
        val matches = mutableListOf<InNoteMatch>()
        var searchFrom = 0
        var lineIndex = 0
        var lineScanPos = 0

        while (searchFrom < content.length) {
            val idx = content.indexOf(query, startIndex = searchFrom, ignoreCase = true)
            if (idx < 0) break
            while (lineScanPos < idx) {
                val nl = content.indexOf('\n', lineScanPos)
                if (nl < 0 || nl >= idx) break
                lineIndex++
                lineScanPos = nl + 1
            }
            val lineStart = if (idx == 0) 0 else content.lastIndexOf('\n', idx - 1) + 1
            val nextNl = content.indexOf('\n', idx)
            val lineEnd = if (nextNl < 0) content.length else nextNl
            matches.add(
                InNoteMatch(
                    start = idx,
                    end = (idx + query.length).coerceAtMost(content.length),
                    lineIndex = lineIndex,
                    lineText = content.substring(lineStart, lineEnd),
                    colStart = (idx - lineStart).coerceAtLeast(0),
                ),
            )
            searchFrom = idx + query.length.coerceAtLeast(1)
        }
        return matches
    }

    fun stepIndex(current: Int, total: Int, delta: Int): Int {
        if (total <= 0) return 0
        return (current + delta).mod(total)
    }
}

@Composable
private fun NoteMoreMenuButton(
    note: VaultNode,
    isPinned: Boolean,
    isWide: Boolean,
    isFullWidth: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onFindInNote: () -> Unit,
    onRename: () -> Unit,
    onCopyFullText: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFullWidth: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid && !isWide

    Box {
        ToolbarIconButton(
            icon = ObsidianIcons.MoreVert,
            contentDescription = "更多操作",
            size = if (isMobile) 40.dp else 32.dp,
            iconSize = if (isMobile) 22.dp else 18.dp,
            tonalBackground = true,
            active = expanded,
            onClick = { onExpandedChange(true) },
        )

        InstantPopover(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            width = if (PlatformBridge.isAndroid) 204.dp else 176.dp,
            preferAbove = false,
            cornerRadius = 14.dp,
        ) {
            NoteMoreMenuRow(
                label = "页内查找",
                icon = ObsidianIcons.Search,
                onClick = {
                    onExpandedChange(false)
                    onFindInNote()
                },
            )
            NoteMoreMenuRow(
                label = "重命名",
                icon = ObsidianIcons.Pencil,
                onClick = {
                    onExpandedChange(false)
                    onRename()
                },
            )
            NoteMoreMenuRow(
                label = "复制全文",
                icon = ObsidianIcons.Copy,
                onClick = {
                    onExpandedChange(false)
                    onCopyFullText()
                },
            )
            NoteMoreMenuRow(
                label = if (isPinned) "取消置顶" else "置顶",
                icon = ObsidianIcons.Pin,
                onClick = {
                    onExpandedChange(false)
                    onTogglePin()
                },
            )
            if (isWide) {
                NoteMoreMenuRow(
                    label = if (isFullWidth) "标准宽度" else "宽屏阅读",
                    icon = ObsidianIcons.Columns,
                    onClick = {
                        onExpandedChange(false)
                        onToggleFullWidth()
                    },
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                thickness = 1.dp,
                color = c.popupBorder.copy(alpha = 0.6f),
            )
            NoteMoreMenuRow(
                label = "删除笔记",
                icon = ObsidianIcons.Trash,
                textColor = MaterialTheme.colorScheme.error,
                onClick = {
                    onExpandedChange(false)
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun NoteMoreMenuRow(
    label: String,
    icon: ImageVector,
    textColor: Color? = null,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bg by animateColorAsState(
        targetValue = if (hovered) c.surfaceHover else c.surfaceHover.copy(alpha = 0f),
        animationSpec = tween(120),
        label = "noteMoreRowBg",
    )
    val fg = textColor ?: if (hovered) c.textPrimary else c.textPrimary.copy(alpha = 0.9f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isMobile) 44.dp else 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = if (isMobile) 10.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor ?: c.textPrimary.copy(alpha = 0.82f),
            modifier = Modifier.size(if (isMobile) 19.dp else 16.dp),
        )
        Spacer(Modifier.width(if (isMobile) 10.dp else 8.dp))
        Text(
            text = label,
            fontSize = if (isMobile) 14.5.sp else 12.5.sp,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InNoteFindBar(
    query: String,
    matchCount: Int,
    activeIndex: Int,
    activeMatch: InNoteMatch?,
    showPreviewSnippet: Boolean,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.canvas)
            .padding(
                start = if (isMobile) 12.dp else 16.dp,
                end = if (isMobile) 12.dp else 16.dp,
                top = 8.dp,
                bottom = 6.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isMobile) 42.dp else 36.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.surfaceContainer)
                .padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = ObsidianIcons.Search,
                contentDescription = null,
                tint = c.textMuted,
                modifier = Modifier.size(if (isMobile) 17.dp else 15.dp),
            )
            Spacer(Modifier.width(4.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "在当前笔记中查找…",
                        fontSize = if (isMobile) 14.sp else 12.5.sp,
                        color = c.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = if (isMobile) 14.sp else 12.5.sp,
                        color = c.textPrimary,
                    ),
                    cursorBrush = SolidColor(c.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onNext() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when {
                                    event.key == Key.Escape -> {
                                        onClose()
                                        true
                                    }
                                    event.key == Key.Enter || event.key == Key.NumPadEnter -> {
                                        if (event.isShiftPressed) onPrev() else onNext()
                                        true
                                    }
                                    else -> false
                                }
                            } else {
                                false
                            }
                        },
                )
            }
            if (query.isNotEmpty()) {
                Text(
                    text = if (matchCount == 0) "无结果" else "${activeIndex + 1}/$matchCount",
                    fontSize = if (isMobile) 12.sp else 11.sp,
                    color = if (matchCount == 0) c.textMuted else c.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            ToolbarIconButton(
                icon = ObsidianIcons.ChevronUp,
                contentDescription = "上一个",
                size = if (isMobile) 32.dp else 26.dp,
                iconSize = if (isMobile) 18.dp else 15.dp,
                enabled = matchCount > 0,
                onClick = onPrev,
            )
            ToolbarIconButton(
                icon = ObsidianIcons.ChevronDown,
                contentDescription = "下一个",
                size = if (isMobile) 32.dp else 26.dp,
                iconSize = if (isMobile) 18.dp else 15.dp,
                enabled = matchCount > 0,
                onClick = onNext,
            )
            ToolbarIconButton(
                icon = ObsidianIcons.Close,
                contentDescription = "关闭查找",
                size = if (isMobile) 32.dp else 26.dp,
                iconSize = if (isMobile) 17.dp else 14.dp,
                onClick = onClose,
            )
        }

        if (showPreviewSnippet && activeMatch != null && query.isNotEmpty()) {
            val snippet = remember(activeMatch, query, c.accent, c.textSecondary) {
                val line = activeMatch.lineText
                val relStart = activeMatch.colStart.coerceIn(0, line.length)
                val relEnd = (relStart + query.length).coerceIn(relStart, line.length)
                buildAnnotatedString {
                    append("L${activeMatch.lineIndex + 1} · ")
                    if (relStart > 0) append(line.substring(0, relStart))
                    pushStyle(SpanStyle(color = c.accent, fontWeight = FontWeight.SemiBold, background = c.accent.copy(alpha = 0.16f)))
                    append(line.substring(relStart, relEnd))
                    pop()
                    if (relEnd < line.length) append(line.substring(relEnd))
                }
            }
            Text(
                text = snippet,
                fontSize = if (isMobile) 12.sp else 11.5.sp,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun EmptyWorkspaceState() {
    val c = LocalObsidianColors.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("从左侧选择一篇笔记开始阅读", fontSize = 13.sp, color = c.textMuted)
    }
}
