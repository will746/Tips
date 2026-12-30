package com.tips.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tips.app.model.NoteSearchResult
import com.tips.app.model.VaultNode
import com.tips.app.platform.PlatformBridge
import com.tips.app.state.TipsStateHolder
import com.tips.app.theme.AppThemeStyle
import com.tips.app.theme.LocalObsidianColors
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

@Composable
fun VaultSidebar(
    state: TipsStateHolder,
    onNoteSelected: (() -> Unit)? = null,
    onToggleSidebar: (() -> Unit)? = null,
    isMacImmersive: Boolean = false,
    windowDragWrapper: @Composable (@Composable () -> Unit) -> Unit = { it() },
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val expandedDirs = remember { mutableStateListOf<String>() }

    var searchExpanded by remember { mutableStateOf(false) }
    var renamingPath by remember { mutableStateOf<String?>(null) }
    var vaultMenuOpen by remember { mutableStateOf(false) }
    var showCreateVaultDialog by remember { mutableStateOf(false) }
    var themeMenuOpen by remember { mutableStateOf(false) }

    val isSearching = state.searchQuery.isNotBlank() || state.selectedTag != null

    // Auto-expand ancestor directories whenever an active child file is selected or being renamed.
    LaunchedEffect(state.activeNote?.path, state.vaultPath, renamingPath) {
        val root = state.vaultPath?.let { File(it).absolutePath } ?: return@LaunchedEffect
        val targets = listOfNotNull(state.activeNote?.path, renamingPath).distinct()
        for (target in targets) {
            var parent = File(target).parentFile
            while (parent != null) {
                val p = parent.absolutePath
                if (p == root || !p.startsWith(root)) break
                if (p !in expandedDirs) expandedDirs.add(p)
                parent = parent.parentFile
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .background(c.sidebar)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Minimal top bar: New Note, New Folder, Search (larger icons & spacing on both desktop & mobile)
        windowDragWrapper {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isMobile) 56.dp else 46.dp)
                    .padding(
                        start = if (isMacImmersive) 76.dp else if (isMobile) 14.dp else 10.dp,
                        end = if (isMobile) 12.dp else 8.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isMobile) 10.dp else 6.dp),
            ) {
                ToolbarIconButton(
                    icon = ObsidianIcons.NewNote,
                    contentDescription = "新建笔记",
                    size = if (isMobile) 40.dp else 32.dp,
                    iconSize = if (isMobile) 22.dp else 18.dp,
                    tonalBackground = true,
                    onClick = {
                        state.createUntitledNote { createdPath ->
                            if (onNoteSelected == null) renamingPath = createdPath
                        }
                        onNoteSelected?.invoke()
                    },
                )
                ToolbarIconButton(
                    icon = ObsidianIcons.NewFolder,
                    contentDescription = "新建目录",
                    size = if (isMobile) 40.dp else 32.dp,
                    iconSize = if (isMobile) 22.dp else 18.dp,
                    tonalBackground = true,
                    onClick = {
                        state.createUntitledFolder { createdPath ->
                            renamingPath = createdPath
                        }
                    },
                )
                ToolbarIconButton(
                    icon = ObsidianIcons.Search,
                    contentDescription = "搜索",
                    size = if (isMobile) 40.dp else 32.dp,
                    iconSize = if (isMobile) 22.dp else 18.dp,
                    tonalBackground = true,
                    active = searchExpanded || isSearching,
                    onClick = {
                        if (searchExpanded && isSearching) {
                            state.clearSearchFilters()
                        }
                        searchExpanded = !searchExpanded
                    },
                )
                Spacer(Modifier.weight(1f))
                if (onToggleSidebar != null) {
                    ToolbarIconButton(
                        icon = ObsidianIcons.PanelLeft,
                        contentDescription = "收起侧栏",
                        size = 32.dp,
                        iconSize = 18.dp,
                        tonalBackground = true,
                        onClick = onToggleSidebar,
                    )
                }
            }
        }

        // Collapsible pill search box
        AnimatedVisibility(
            visible = searchExpanded || isSearching,
            enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(120)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = if (isMobile) 6.dp else 4.dp)
                        .height(if (isMobile) 42.dp else 36.dp)
                        .clip(RoundedCornerShape(50))
                        .background(c.surfaceHigh)
                        .padding(horizontal = if (isMobile) 14.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        ObsidianIcons.Search,
                        contentDescription = null,
                        tint = c.textPrimary.copy(alpha = 0.68f),
                        modifier = Modifier.size(if (isMobile) 18.dp else 15.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (state.searchQuery.isEmpty()) {
                            Text("搜索笔记...", fontSize = if (isMobile) 14.5.sp else 12.5.sp, color = c.textMuted)
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = { state.updateSearchQuery(it) },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = if (isMobile) 14.5.sp else 12.5.sp, color = c.textPrimary),
                            cursorBrush = SolidColor(c.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (isSearching) {
                        ToolbarIconButton(
                            icon = ObsidianIcons.Close,
                            contentDescription = "清除",
                            size = if (isMobile) 28.dp else 20.dp,
                            iconSize = if (isMobile) 16.dp else 13.dp,
                            tint = c.textPrimary.copy(alpha = 0.68f),
                            onClick = { state.clearSearchFilters() },
                        )
                    }
                }

                if (state.allTags.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = if (isMobile) 6.dp else 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isMobile) 8.dp else 6.dp),
                    ) {
                        state.allTags.forEach { (tag, count) ->
                            val active = state.selectedTag == tag
                            val chipBg by animateColorAsState(
                                targetValue = if (active) c.activePill else c.surfaceHover.copy(alpha = 0.7f),
                                animationSpec = tween(150),
                                label = "tagBg",
                            )
                            val chipFg by animateColorAsState(
                                targetValue = if (active) c.accent else c.textSecondary,
                                animationSpec = tween(150),
                                label = "tagFg",
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(chipBg)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) { state.toggleTagFilter(tag) }
                                    .padding(
                                        horizontal = if (isMobile) 10.dp else 8.dp,
                                        vertical = if (isMobile) 5.dp else 3.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "#$tag",
                                    fontSize = if (isMobile) 13.sp else 11.sp,
                                    color = chipFg,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("$count", fontSize = if (isMobile) 11.5.sp else 10.sp, color = chipFg.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }

        // Crossfade between File Tree and Search Results
        Crossfade(
            targetState = isSearching,
            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "sidebarContent",
        ) { searching ->
            if (searching) {
                SearchResultsList(state = state, onNoteSelected = onNoteSelected)
            } else {
                AnimatedFileTree(
                    nodes = state.tree,
                    vaultPath = state.vaultPath,
                    activePath = state.activeNote?.path,
                    pinnedPaths = state.pinnedPaths,
                    renamingPath = renamingPath,
                    expandedDirs = expandedDirs,
                    onSelectNote = { node ->
                        state.openNote(node)
                        onNoteSelected?.invoke()
                    },
                    onNewNote = { parent ->
                        state.createUntitledNote(parentDir = parent) { createdPath ->
                            if (parent !in expandedDirs) expandedDirs.add(parent)
                            if (onNoteSelected == null) renamingPath = createdPath
                        }
                        if (onNoteSelected != null) {
                            if (parent !in expandedDirs) expandedDirs.add(parent)
                            onNoteSelected.invoke()
                        }
                    },
                    onNewFolder = { parent ->
                        state.createUntitledFolder(parentDir = parent) { createdPath ->
                            if (parent !in expandedDirs) expandedDirs.add(parent)
                            renamingPath = createdPath
                        }
                    },
                    onTogglePin = { node -> state.togglePin(node) },
                    onStartRename = { node -> renamingPath = node.path },
                    onCommitRename = { node, newName ->
                        renamingPath = null
                        val trimmed = newName.trim()
                        val original = if (node.isDirectory) node.name else node.nameWithoutExtension
                        if (trimmed.isNotEmpty() && trimmed != original) {
                            state.renameNode(node, trimmed) { oldPath, newPath ->
                                val oldPrefix = "$oldPath/"
                                for (i in expandedDirs.indices) {
                                    val p = expandedDirs[i]
                                    if (p == oldPath) expandedDirs[i] = newPath
                                    else if (p.startsWith(oldPrefix)) expandedDirs[i] = "$newPath/${p.removePrefix(oldPrefix)}"
                                }
                            }
                        }
                    },
                    onCancelRename = { renamingPath = null },
                    onDelete = { node -> state.deleteNode(node) },
                    onReorderOrMoveNode = { node, targetDir, insertIndex ->
                        state.reorderOrMoveNode(node, targetDir, insertIndex) { oldPath, newPath ->
                            val oldPrefix = "$oldPath/"
                            for (i in expandedDirs.indices) {
                                val p = expandedDirs[i]
                                if (p == oldPath) expandedDirs[i] = newPath
                                else if (p.startsWith(oldPrefix)) expandedDirs[i] = "$newPath/${p.removePrefix(oldPrefix)}"
                            }
                            if (targetDir != state.vaultPath && targetDir !in expandedDirs) {
                                expandedDirs.add(targetDir)
                            }
                        }
                    },
                )
            }
        }

        // Two-row borderless MD3 tonal footer
        val vaultInteraction = remember { MutableInteractionSource() }
        val vaultHovered by vaultInteraction.collectIsHoveredAsState()
        val vaultBg by animateColorAsState(
            targetValue = when {
                vaultMenuOpen || vaultHovered -> c.surfaceHigh
                else -> c.surfaceContainer
            },
            animationSpec = tween(120),
            label = "vaultBtnBg",
        )
        val vaultList = remember(state.recentVaults, state.vaultPath) {
            state.recentVaults.ifEmpty { listOfNotNull(state.vaultPath) }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Row 1: Vault switcher (popover aligns flush with button width)
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isMobile) 42.dp else 36.dp)
                        .springPressScale(vaultInteraction, pressedScale = 0.96f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(vaultBg)
                        .hoverable(vaultInteraction)
                        .clickable(
                            interactionSource = vaultInteraction,
                            indication = null,
                        ) { vaultMenuOpen = true }
                        .padding(horizontal = if (isMobile) 12.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        ObsidianIcons.ChevronsUpDown,
                        contentDescription = "切换仓库",
                        tint = c.textPrimary.copy(alpha = 0.72f),
                        modifier = Modifier.size(if (isMobile) 17.dp else 15.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = state.vaultName,
                        fontSize = if (isMobile) 14.5.sp else 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                InstantPopover(
                    expanded = vaultMenuOpen,
                    onDismissRequest = { vaultMenuOpen = false },
                    width = if (isMobile) 292.dp else 236.dp,
                    preferAbove = true,
                    cornerRadius = 16.dp,
                    gap = 6.dp,
                ) {
                    Text(
                        text = "仓库",
                        fontSize = if (isMobile) 12.sp else 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    vaultList.forEach { path ->
                        val active = path == state.vaultPath
                        PopoverVaultRow(
                            name = File(path).name.ifEmpty { path },
                            path = path,
                            active = active,
                            onSelect = {
                                vaultMenuOpen = false
                                if (!active) state.openVault(path)
                            },
                            onRemove = {
                                vaultMenuOpen = false
                                state.removeVault(path, removeGit = true)
                            },
                        )
                    }
                    if (vaultList.isNotEmpty()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            thickness = 1.dp,
                            color = c.popupBorder.copy(alpha = 0.65f),
                        )
                    }
                    PopoverActionRow(
                        label = "打开已有仓库…",
                        icon = ObsidianIcons.FolderOpen,
                        onClick = {
                            vaultMenuOpen = false
                            PlatformBridge.pickFolder { selected ->
                                if (!selected.isNullOrBlank()) state.openVault(selected)
                            }
                        },
                    )
                    PopoverActionRow(
                        label = "新建仓库…",
                        icon = ObsidianIcons.NewFolder,
                        onClick = {
                            vaultMenuOpen = false
                            showCreateVaultDialog = true
                        },
                    )
                }
            }

            // Row 2: 3 equal-width action chips (Sync / Theme / Dark-Light)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FooterActionChip(
                    icon = ObsidianIcons.Sync,
                    label = "同步",
                    showBadgeDot = state.lastSyncSummary != null,
                    modifier = Modifier.weight(1f),
                    onClick = { state.showSyncDialog = true },
                )

                Box(modifier = Modifier.weight(1f)) {
                    FooterActionChip(
                        icon = ObsidianIcons.Palette,
                        label = "配色",
                        active = themeMenuOpen,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { themeMenuOpen = true },
                    )

                    InstantPopover(
                        expanded = themeMenuOpen,
                        onDismissRequest = { themeMenuOpen = false },
                        width = if (isMobile) 200.dp else 168.dp,
                        preferAbove = true,
                        cornerRadius = 12.dp,
                        gap = 6.dp,
                    ) {
                        Text(
                            text = "配色主题",
                            fontSize = if (isMobile) 12.sp else 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = c.textMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                        AppThemeStyle.entries.forEach { style ->
                            val selected = style == state.themeStyle
                            val rowInteraction = remember { MutableInteractionSource() }
                            val rowHovered by rowInteraction.collectIsHoveredAsState()
                            val rowBg by animateColorAsState(
                                targetValue = when {
                                    selected -> c.activePill
                                    rowHovered -> c.surfaceHover
                                    else -> c.surfaceHover.copy(alpha = 0f)
                                },
                                animationSpec = tween(120),
                                label = "themeRowBg",
                            )
                            val dotColor = if (state.isDarkTheme) style.swatchDark else style.swatchLight
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isMobile) 42.dp else 32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(rowBg)
                                    .hoverable(rowInteraction)
                                    .clickable(
                                        interactionSource = rowInteraction,
                                        indication = null,
                                    ) {
                                        state.updateThemeStyle(style)
                                        themeMenuOpen = false
                                    }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isMobile) 12.dp else 10.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = style.displayName,
                                    fontSize = if (isMobile) 14.5.sp else 12.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) c.accent else c.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Icon(
                                        ObsidianIcons.Check,
                                        contentDescription = null,
                                        tint = c.accent,
                                        modifier = Modifier.size(if (isMobile) 16.dp else 13.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                FooterActionChip(
                    icon = if (state.isDarkTheme) ObsidianIcons.Sun else ObsidianIcons.Moon,
                    label = if (state.isDarkTheme) "浅色" else "深色",
                    modifier = Modifier.weight(1f),
                    onClick = { state.toggleTheme() },
                )
            }
        }
    }

    if (showCreateVaultDialog) {
        CreateVaultDialog(state) { showCreateVaultDialog = false }
    }
}

private sealed interface TreeDropTarget {
    data class InsertLine(
        val parentDir: String,
        val anchorPath: String,
        val placeBefore: Boolean,
        val insertIndex: Int,
    ) : TreeDropTarget

    data class IntoFolder(
        val folderPath: String,
        val folderName: String,
    ) : TreeDropTarget

    data class ToRoot(val rootPath: String) : TreeDropTarget
}

private data class SiblingMeta(
    val parentDir: String,
    val index: Int,
)

@Composable
private fun AnimatedFileTree(
    nodes: List<VaultNode>,
    vaultPath: String?,
    activePath: String?,
    pinnedPaths: Set<String>,
    renamingPath: String?,
    expandedDirs: MutableList<String>,
    onSelectNote: (VaultNode) -> Unit,
    onNewNote: (String) -> Unit,
    onNewFolder: (String) -> Unit,
    onTogglePin: (VaultNode) -> Unit,
    onStartRename: (VaultNode) -> Unit,
    onCommitRename: (VaultNode, String) -> Unit,
    onCancelRename: () -> Unit,
    onDelete: (VaultNode) -> Unit,
    onReorderOrMoveNode: (VaultNode, String, Int?) -> Unit,
) {
    val c = LocalObsidianColors.current
    val density = LocalDensity.current
    val isMobile = PlatformBridge.isAndroid
    if (nodes.isEmpty()) {
        Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("暂无笔记", fontSize = 12.sp, color = c.textMuted)
        }
        return
    }

    var treeCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Plain non-observable maps prevent recomposition/layout storms during drag & scroll.
    val rowCoordsMap = remember { HashMap<String, LayoutCoordinates>() }
    val nodeLookup = remember { HashMap<String, VaultNode>() }
    val siblingMetaMap = remember { HashMap<String, SiblingMeta>() }

    var draggingNode by remember { mutableStateOf<VaultNode?>(null) }
    var dragPointerInRoot by remember { mutableStateOf(Offset.Zero) }
    var dropTarget by remember { mutableStateOf<TreeDropTarget?>(null) }

    val rootAbs = remember(vaultPath) { vaultPath?.let { File(it).absolutePath } }
    val currentNodes by rememberUpdatedState(nodes)
    val currentOnReorderOrMoveNode by rememberUpdatedState(onReorderOrMoveNode)
    val gapTolerancePx = with(density) { 8.dp.toPx() }

    fun isDescendantOrSelf(dragged: VaultNode, candidateDir: String): Boolean =
        dragged.isDirectory && (candidateDir == dragged.path || candidateDir.startsWith("${dragged.path}/"))

    fun isNoOpInsert(dragged: VaultNode, parentDir: String, insertIndex: Int): Boolean {
        val currentParent = File(dragged.path).parentFile?.absolutePath
        if (currentParent != parentDir) return false
        val selfMeta = siblingMetaMap[dragged.path] ?: return false
        return insertIndex == selfMeta.index || insertIndex == selfMeta.index + 1
    }

    fun resolveDropTarget(dragged: VaultNode, pointerInRoot: Offset): TreeDropTarget? {
        val root = rootAbs ?: return null

        var hovered: VaultNode? = null
        var hoveredRect: androidx.compose.ui.geometry.Rect? = null
        var smallestArea = Float.MAX_VALUE

        for ((path, coords) in rowCoordsMap) {
            if (!coords.isAttached) continue
            val rect = coords.boundsInRoot()
            if (rect.contains(pointerInRoot)) {
                val n = nodeLookup[path] ?: continue
                val area = rect.width * rect.height
                if (area < smallestArea) {
                    smallestArea = area
                    hovered = n
                    hoveredRect = rect
                }
            }
        }

        // Tolerance pass for the small vertical gap between adjacent rows
        if (hovered == null) {
            val tCoords = treeCoords
            val inTreeX = tCoords == null || !tCoords.isAttached ||
                pointerInRoot.x in tCoords.boundsInRoot().left..tCoords.boundsInRoot().right
            if (inTreeX) {
                var bestDist = gapTolerancePx
                for ((path, coords) in rowCoordsMap) {
                    if (!coords.isAttached) continue
                    val rect = coords.boundsInRoot()
                    val dy = when {
                        pointerInRoot.y < rect.top -> rect.top - pointerInRoot.y
                        pointerInRoot.y > rect.bottom -> pointerInRoot.y - rect.bottom
                        else -> 0f
                    }
                    if (dy <= bestDist) {
                        val n = nodeLookup[path] ?: continue
                        bestDist = dy
                        hovered = n
                        hoveredRect = rect
                    }
                }
            }
        }

        if (hovered != null && hoveredRect != null) {
            if (hovered.path == dragged.path || isDescendantOrSelf(dragged, hovered.path)) {
                return null
            }
            val meta = siblingMetaMap[hovered.path] ?: return null
            val relY = ((pointerInRoot.y - hoveredRect.top) / hoveredRect.height.coerceAtLeast(1f)).coerceIn(0f, 1f)

            return if (hovered.isDirectory) {
                when {
                    relY < 0.26f -> {
                        if (isDescendantOrSelf(dragged, meta.parentDir) || isNoOpInsert(dragged, meta.parentDir, meta.index)) {
                            null
                        } else {
                            TreeDropTarget.InsertLine(
                                parentDir = meta.parentDir,
                                anchorPath = hovered.path,
                                placeBefore = true,
                                insertIndex = meta.index,
                            )
                        }
                    }
                    relY > 0.74f -> {
                        if (hovered.path in expandedDirs && hovered.children.isNotEmpty()) {
                            val firstChild = hovered.children.first()
                            if (isDescendantOrSelf(dragged, hovered.path) || isNoOpInsert(dragged, hovered.path, 0)) {
                                null
                            } else {
                                TreeDropTarget.InsertLine(
                                    parentDir = hovered.path,
                                    anchorPath = firstChild.path,
                                    placeBefore = true,
                                    insertIndex = 0,
                                )
                            }
                        } else {
                            val idx = meta.index + 1
                            if (isDescendantOrSelf(dragged, meta.parentDir) || isNoOpInsert(dragged, meta.parentDir, idx)) {
                                null
                            } else {
                                TreeDropTarget.InsertLine(
                                    parentDir = meta.parentDir,
                                    anchorPath = hovered.path,
                                    placeBefore = false,
                                    insertIndex = idx,
                                )
                            }
                        }
                    }
                    else -> {
                        val currentParent = File(dragged.path).parentFile?.absolutePath
                        if (currentParent == hovered.path || isDescendantOrSelf(dragged, hovered.path)) {
                            null
                        } else {
                            TreeDropTarget.IntoFolder(hovered.path, hovered.name)
                        }
                    }
                }
            } else {
                val before = relY < 0.5f
                val idx = if (before) meta.index else meta.index + 1
                if (isDescendantOrSelf(dragged, meta.parentDir) || isNoOpInsert(dragged, meta.parentDir, idx)) {
                    null
                } else {
                    TreeDropTarget.InsertLine(
                        parentDir = meta.parentDir,
                        anchorPath = hovered.path,
                        placeBefore = before,
                        insertIndex = idx,
                    )
                }
            }
        }

        // Empty area below rows in the tree
        val currentParent = File(dragged.path).parentFile?.absolutePath
        return if (currentParent == root) {
            val rootNodes = currentNodes
            if (rootNodes.isNotEmpty() && rootNodes.last().path != dragged.path) {
                TreeDropTarget.InsertLine(
                    parentDir = root,
                    anchorPath = rootNodes.last().path,
                    placeBefore = false,
                    insertIndex = rootNodes.size,
                )
            } else {
                null
            }
        } else {
            TreeDropTarget.ToRoot(root)
        }
    }

    // Auto-expand collapsed folder after hovering over its middle zone for 500ms during drag
    LaunchedEffect(dropTarget, draggingNode) {
        val target = (dropTarget as? TreeDropTarget.IntoFolder)?.folderPath ?: return@LaunchedEffect
        val dragged = draggingNode ?: return@LaunchedEffect
        if (target == dragged.path || target in expandedDirs) return@LaunchedEffect
        delay(500)
        if ((dropTarget as? TreeDropTarget.IntoFolder)?.folderPath == target &&
            draggingNode != null &&
            target !in expandedDirs
        ) {
            expandedDirs.add(target)
        }
    }

    val dragCallbacks = remember(rootAbs) {
        TreeDragCallbacks(
            registerMeta = { node, parentDir, index ->
                nodeLookup[node.path] = node
                siblingMetaMap[node.path] = SiblingMeta(parentDir, index)
            },
            registerRow = { node, parentDir, index, coords ->
                nodeLookup[node.path] = node
                siblingMetaMap[node.path] = SiblingMeta(parentDir, index)
                rowCoordsMap[node.path] = coords
            },
            unregisterRow = { path ->
                rowCoordsMap.remove(path)
                nodeLookup.remove(path)
                siblingMetaMap.remove(path)
            },
            onDragStart = { node, pointerInRoot ->
                draggingNode = node
                dragPointerInRoot = pointerInRoot
                dropTarget = resolveDropTarget(node, pointerInRoot)
            },
            onDragMove = { node, pointerInRoot ->
                dragPointerInRoot = pointerInRoot
                dropTarget = resolveDropTarget(node, pointerInRoot)
            },
            onDragEnd = {
                val dragged = draggingNode
                val target = dropTarget
                draggingNode = null
                dropTarget = null
                if (dragged != null && target != null) {
                    when (target) {
                        is TreeDropTarget.InsertLine -> {
                            currentOnReorderOrMoveNode(dragged, target.parentDir, target.insertIndex)
                        }
                        is TreeDropTarget.IntoFolder -> {
                            currentOnReorderOrMoveNode(dragged, target.folderPath, null)
                        }
                        is TreeDropTarget.ToRoot -> {
                            currentOnReorderOrMoveNode(dragged, target.rootPath, null)
                        }
                    }
                }
            },
            onDragCancel = {
                draggingNode = null
                dropTarget = null
            },
        )
    }

    val rootDropHighlighted = draggingNode != null && dropTarget is TreeDropTarget.ToRoot

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .onGloballyPositioned { coords -> treeCoords = coords }
            .then(
                if (rootDropHighlighted) {
                    Modifier.border(1.5.dp, c.accent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            val rootDir = rootAbs.orEmpty()
            nodes.forEachIndexed { idx, node ->
                key(node.path) {
                    TreeNodeRow(
                        node = node,
                        parentDir = rootDir,
                        indexInParent = idx,
                        activePath = activePath,
                        pinnedPaths = pinnedPaths,
                        renamingPath = renamingPath,
                        expandedDirs = expandedDirs,
                        draggingPath = draggingNode?.path,
                        dropTarget = dropTarget,
                        dragCallbacks = dragCallbacks,
                        onSelectNote = onSelectNote,
                        onNewNote = onNewNote,
                        onNewFolder = onNewFolder,
                        onTogglePin = onTogglePin,
                        onStartRename = onStartRename,
                        onCommitRename = onCommitRename,
                        onCancelRename = onCancelRename,
                        onDelete = onDelete,
                    )
                }
            }
        }

        // Live floating full-width lifted row preview (zero tree shift, placement-phase offset)
        draggingNode?.let { dragged ->
            val ghostHeightDp = if (isMobile) 44.dp else 32.dp
            val ghostHeightPx = with(density) { ghostHeightDp.toPx() }
            val fallbackWidthPx = ((treeCoords?.size?.width ?: 0) - with(density) { 16.dp.toPx() }).coerceAtLeast(with(density) { 140.dp.toPx() })
            val draggedRowCoords = rowCoordsMap[dragged.path]
            val ghostWidthPx = if (draggedRowCoords != null && draggedRowCoords.isAttached && draggedRowCoords.size.width > 0) {
                draggedRowCoords.size.width.toFloat()
            } else {
                fallbackWidthPx
            }
            val ghostWidthDp = with(density) { ghostWidthPx.toDp() }
            val minPadXPx = with(density) { 8.dp.toPx() }

            val draggedParent = File(dragged.path).parentFile?.absolutePath
            val targetLabel = when (val t = dropTarget) {
                is TreeDropTarget.InsertLine -> when {
                    t.parentDir == draggedParent -> "调整顺序"
                    t.parentDir == rootAbs -> "移至根目录"
                    else -> "移入「${File(t.parentDir).name}」"
                }
                is TreeDropTarget.IntoFolder -> "移入「${t.folderName}」"
                is TreeDropTarget.ToRoot -> "移至根目录"
                null -> null
            }

            var ghostAppeared by remember(dragged.path) { mutableStateOf(false) }
            LaunchedEffect(dragged.path) { ghostAppeared = true }
            val ghostScale by animateFloatAsState(
                targetValue = if (ghostAppeared) 1.03f else 0.97f,
                animationSpec = TipsMotion.BouncySpring,
                label = "dragGhostScale",
            )

            Row(
                modifier = Modifier
                    .offset {
                        val rootC = treeCoords
                        val localY = if (rootC != null && rootC.isAttached) {
                            dragPointerInRoot.y - rootC.positionInRoot().y
                        } else {
                            0f
                        }
                        val rowLocalX = if (rootC != null && rootC.isAttached && draggedRowCoords != null && draggedRowCoords.isAttached) {
                            (draggedRowCoords.positionInRoot().x - rootC.positionInRoot().x).coerceAtLeast(minPadXPx)
                        } else {
                            minPadXPx
                        }
                        IntOffset(
                            x = rowLocalX.roundToInt(),
                            y = (localY - ghostHeightPx / 2f).roundToInt(),
                        )
                    }
                    .width(ghostWidthDp)
                    .height(ghostHeightDp)
                    .graphicsLayer {
                        scaleX = ghostScale
                        scaleY = ghostScale
                    }
                    .shadow(10.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(c.surfaceHigh.copy(alpha = 0.96f))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (dragged.isDirectory) ObsidianIcons.FolderOpen else ObsidianIcons.FileText,
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(if (isMobile) 17.dp else 15.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (dragged.isDirectory) dragged.name else dragged.nameWithoutExtension,
                    fontSize = if (isMobile) 14.5.sp else 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (targetLabel != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(c.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = targetLabel,
                            fontSize = if (isMobile) 11.sp else 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = c.onPrimaryContainer,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private class TreeDragCallbacks(
    val registerMeta: (VaultNode, String, Int) -> Unit,
    val registerRow: (VaultNode, String, Int, LayoutCoordinates) -> Unit,
    val unregisterRow: (String) -> Unit,
    val onDragStart: (VaultNode, Offset) -> Unit,
    val onDragMove: (VaultNode, Offset) -> Unit,
    val onDragEnd: () -> Unit,
    val onDragCancel: () -> Unit,
)

@Composable
private fun TreeNodeRow(
    node: VaultNode,
    parentDir: String,
    indexInParent: Int,
    activePath: String?,
    pinnedPaths: Set<String>,
    renamingPath: String?,
    expandedDirs: MutableList<String>,
    draggingPath: String?,
    dropTarget: TreeDropTarget?,
    dragCallbacks: TreeDragCallbacks,
    onSelectNote: (VaultNode) -> Unit,
    onNewNote: (String) -> Unit,
    onNewFolder: (String) -> Unit,
    onTogglePin: (VaultNode) -> Unit,
    onStartRename: (VaultNode) -> Unit,
    onCommitRename: (VaultNode, String) -> Unit,
    onCancelRename: () -> Unit,
    onDelete: (VaultNode) -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isExpanded = node.path in expandedDirs
    val isSelected = !node.isDirectory && node.path == activePath
    val isPinned = node.path in pinnedPaths
    val isRenaming = node.path == renamingPath
    val isDragging = node.path == draggingPath
    val isDropTarget = (dropTarget as? TreeDropTarget.IntoFolder)?.folderPath == node.path && !isDragging
    val insertLine = dropTarget as? TreeDropTarget.InsertLine
    val showInsertBefore = insertLine != null && insertLine.anchorPath == node.path && insertLine.placeBefore
    val showInsertAfter = insertLine != null && insertLine.anchorPath == node.path && !insertLine.placeBefore
    var menuOpen by remember { mutableStateOf(false) }
    var menuOffsetX by remember { mutableStateOf(0) }
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    SideEffect {
        dragCallbacks.registerMeta(node, parentDir, indexInParent)
    }

    DisposableEffect(node.path) {
        onDispose { dragCallbacks.unregisterRow(node.path) }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val handleInteraction = remember { MutableInteractionSource() }
    val handleHovered by handleInteraction.collectIsHoveredAsState()

    val targetRowBg = when {
        isDropTarget -> c.primaryContainer
        isSelected -> c.activePill
        isHovered && !isRenaming -> c.surfaceHigh.copy(alpha = 0.75f)
        else -> c.activePill.copy(alpha = 0f)
    }
    val rowBg by animateColorAsState(
        targetValue = targetRowBg,
        animationSpec = tween(120),
        label = "rowBg",
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isDropTarget -> c.onPrimaryContainer
            isSelected -> c.onSecondaryContainer
            node.isDirectory -> c.textSecondary
            else -> c.textPrimary.copy(alpha = 0.88f)
        },
        animationSpec = tween(120),
        label = "rowFg",
    )
    val chevronAngle by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = TipsMotion.ChevronSpring,
        label = "chevron",
    )
    val guideLineColor = if (c.isDark) c.textMuted.copy(alpha = 0.45f) else c.border.copy(alpha = 0.72f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isMobile) 46.dp else 34.dp)
                .padding(vertical = 1.dp)
                .alpha(if (isDragging) 0.28f else 1f)
                .clip(RoundedCornerShape(50))
                .background(rowBg)
                .drawWithContent {
                    drawContent()
                    if (showInsertBefore || showInsertAfter) {
                        val y = if (showInsertBefore) 1.dp.toPx() else size.height - 1.dp.toPx()
                        val r = 3.dp.toPx()
                        val startX = 6.dp.toPx()
                        drawCircle(color = c.accent, radius = r, center = Offset(startX, y))
                        drawLine(
                            color = c.accent,
                            start = Offset(startX + r, y),
                            end = Offset(size.width - 4.dp.toPx(), y),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                }
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        dragCallbacks.registerRow(node, parentDir, indexInParent, coords)
                    }
                }
                .hoverable(interactionSource)
                .pointerInput(node.path, isRenaming) {
                    if (isRenaming) return@pointerInput
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                val pos = event.changes.firstOrNull()?.position
                                event.changes.forEach { it.consume() }
                                if (pos != null) {
                                    menuOffsetX = pos.x.toInt()
                                }
                                menuOpen = true
                            }
                        }
                    }
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = !isRenaming,
                ) {
                    if (node.isDirectory) {
                        if (isExpanded) expandedDirs.remove(node.path) else expandedDirs.add(node.path)
                    } else {
                        onSelectNote(node)
                    }
                }
                .padding(
                    start = if (isMobile) 8.dp else 6.dp,
                    end = if (isMobile) 4.dp else 4.dp,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (node.isDirectory) {
                    Icon(
                        ObsidianIcons.ChevronRight,
                        contentDescription = null,
                        tint = c.textPrimary.copy(alpha = 0.86f),
                        modifier = Modifier.size(if (isMobile) 20.dp else 16.dp).rotate(chevronAngle),
                    )
                    Spacer(Modifier.width(if (isMobile) 6.dp else 5.dp))
                } else {
                    Spacer(Modifier.width(if (isMobile) 26.dp else 21.dp))
                }

                if (isRenaming) {
                    InlineRenameField(
                        initialName = if (node.isDirectory) node.name else node.nameWithoutExtension,
                        modifier = Modifier.weight(1f),
                        onCommit = { newName -> onCommitRename(node, newName) },
                        onCancel = onCancelRename,
                    )
                } else {
                    Text(
                        text = if (node.isDirectory) node.name else node.nameWithoutExtension,
                        fontSize = if (isMobile) 15.5.sp else 13.sp,
                        fontWeight = if (isSelected || isDropTarget) FontWeight.Medium else FontWeight.Normal,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isPinned) {
                        Icon(
                            ObsidianIcons.Pin,
                            contentDescription = "已置顶",
                            tint = c.accent,
                            modifier = Modifier.padding(end = 3.dp).size(if (isMobile) 14.dp else 11.5.dp),
                        )
                    }
                    // Permanent right "..." handle: tap for menu, long-press to drag (zero row click/drag conflict)
                    Box(
                        modifier = Modifier
                            .size(if (isMobile) 36.dp else 26.dp)
                            .clip(CircleShape)
                            .background(if (handleHovered || menuOpen) c.surfaceHover else c.surfaceHover.copy(alpha = 0f))
                            .onGloballyPositioned { handleCoords = it }
                            .hoverable(handleInteraction)
                            .pointerInput(node.path, isRenaming) {
                                if (isRenaming) return@pointerInput
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { localOffset ->
                                        val coords = handleCoords
                                        if (coords != null && coords.isAttached) {
                                            menuOpen = false
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragCallbacks.onDragStart(node, coords.localToRoot(localOffset))
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val coords = handleCoords
                                        if (coords != null && coords.isAttached) {
                                            dragCallbacks.onDragMove(node, coords.localToRoot(change.position))
                                        }
                                    },
                                    onDragEnd = { dragCallbacks.onDragEnd() },
                                    onDragCancel = { dragCallbacks.onDragCancel() },
                                )
                            }
                            .clickable(
                                interactionSource = handleInteraction,
                                indication = null,
                            ) {
                                if (!isDragging && draggingPath == null) {
                                    menuOffsetX = with(density) { (if (isMobile) 100.dp else 140.dp).roundToPx() }
                                    menuOpen = true
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ObsidianIcons.MoreHoriz,
                            contentDescription = "操作或长按拖动",
                            tint = when {
                                menuOpen || handleHovered || isHovered -> c.textPrimary.copy(alpha = 0.85f)
                                else -> c.textMuted.copy(alpha = if (isMobile) 0.55f else 0.36f)
                            },
                            modifier = Modifier.size(if (isMobile) 17.dp else 15.dp),
                        )
                    }
                }
            }

            // Single unified instant context menu (zero M3 animation delay)
            InstantPopover(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                width = if (isMobile) 200.dp else 164.dp,
                preferAbove = false,
                offsetX = menuOffsetX,
                cornerRadius = 12.dp,
            ) {
                if (node.isDirectory) {
                    PopoverActionRow(
                        label = "新建笔记",
                        icon = ObsidianIcons.NewNote,
                        onClick = { menuOpen = false; onNewNote(node.path) },
                    )
                    PopoverActionRow(
                        label = "新建子文件夹",
                        icon = ObsidianIcons.NewFolder,
                        onClick = { menuOpen = false; onNewFolder(node.path) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        thickness = 1.dp,
                        color = c.popupBorder.copy(alpha = 0.65f),
                    )
                }
                PopoverActionRow(
                    label = if (isPinned) "取消置顶" else "置顶",
                    icon = ObsidianIcons.Pin,
                    onClick = { menuOpen = false; onTogglePin(node) },
                )
                PopoverActionRow(
                    label = "重命名",
                    icon = ObsidianIcons.Pencil,
                    onClick = { menuOpen = false; onStartRename(node) },
                )
                PopoverActionRow(
                    label = "删除",
                    icon = ObsidianIcons.Trash,
                    textColor = MaterialTheme.colorScheme.error,
                    onClick = { menuOpen = false; onDelete(node) },
                )
            }
        }

        if (node.isDirectory) {
            AnimatedVisibility(
                visible = isExpanded && node.children.isNotEmpty(),
                enter = expandVertically(TipsMotion.GentleSizeSpring) + fadeIn(tween(140)),
                exit = shrinkVertically(TipsMotion.GentleSizeSpring) + fadeOut(tween(110)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            val lineX = (if (isMobile) 17.dp else 14.dp).toPx()
                            drawLine(
                                color = guideLineColor,
                                start = Offset(lineX, 0f),
                                end = Offset(lineX, size.height),
                                strokeWidth = 1.2.dp.toPx(),
                            )
                        }
                        .padding(start = if (isMobile) 20.dp else 15.dp),
                ) {
                    node.children.forEachIndexed { childIdx, child ->
                        key(child.path) {
                            TreeNodeRow(
                                node = child,
                                parentDir = node.path,
                                indexInParent = childIdx,
                                activePath = activePath,
                                pinnedPaths = pinnedPaths,
                                renamingPath = renamingPath,
                                expandedDirs = expandedDirs,
                                draggingPath = draggingPath,
                                dropTarget = dropTarget,
                                dragCallbacks = dragCallbacks,
                                onSelectNote = onSelectNote,
                                onNewNote = onNewNote,
                                onNewFolder = onNewFolder,
                                onTogglePin = onTogglePin,
                                onStartRename = onStartRename,
                                onCommitRename = onCommitRename,
                                onCancelRename = onCancelRename,
                                onDelete = onDelete,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FooterActionChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    iconTint: Color? = null,
    active: Boolean = false,
    showBadgeDot: Boolean = false,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val targetBg = when {
        active -> c.activePill
        hovered -> c.surfaceHigh
        else -> c.surfaceContainer
    }
    val bg by animateColorAsState(targetBg, tween(120), label = "footerChipBg")
    val resolvedIconTint = iconTint ?: if (active) c.onSecondaryContainer else c.textPrimary.copy(alpha = 0.85f)
    val resolvedTextColor = if (active) c.onSecondaryContainer else c.textPrimary.copy(alpha = 0.85f)

    Box(
        modifier = modifier
            .height(if (isMobile) 38.dp else 32.dp)
            .springPressScale(interactionSource, pressedScale = 0.94f)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = resolvedIconTint,
                    modifier = Modifier.size(if (isMobile) 17.dp else 14.5.dp),
                )
                if (showBadgeDot) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(c.accent),
                    )
                }
            }
            Text(
                text = label,
                fontSize = if (isMobile) 12.5.sp else 11.5.sp,
                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                color = resolvedTextColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PopoverVaultRow(
    name: String,
    path: String,
    active: Boolean,
    onSelect: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val targetBg = when {
        active -> c.activePill
        hovered -> c.surfaceHover
        else -> c.surfaceHover.copy(alpha = 0f)
    }
    val bg by animateColorAsState(targetBg, tween(120), label = "popVaultBg")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onSelect,
            )
            .padding(horizontal = if (isMobile) 10.dp else 10.dp, vertical = if (isMobile) 10.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                fontSize = if (isMobile) 15.sp else 13.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                color = if (active) c.onSecondaryContainer else c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = path,
                fontSize = if (isMobile) 12.sp else 10.5.sp,
                color = c.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (active) {
            Spacer(Modifier.width(6.dp))
            Icon(
                ObsidianIcons.Check,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(if (isMobile) 17.dp else 14.dp),
            )
        }
        if (hovered || active || isMobile) {
            Spacer(Modifier.width(6.dp))
            ToolbarIconButton(
                icon = ObsidianIcons.Close,
                contentDescription = "移除仓库",
                size = if (isMobile) 32.dp else 22.dp,
                iconSize = if (isMobile) 16.dp else 12.5.dp,
                tint = c.textPrimary.copy(alpha = 0.65f),
                onClick = onRemove,
            )
        }
    }
}

@Composable
private fun PopoverActionRow(
    label: String,
    icon: ImageVector? = null,
    textColor: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bg by animateColorAsState(
        targetValue = if (hovered) c.surfaceHover else c.surfaceHover.copy(alpha = 0f),
        animationSpec = tween(120),
        label = "popActBg",
    )
    val resolvedFg = textColor ?: if (hovered) c.textPrimary else c.textPrimary.copy(alpha = 0.9f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isMobile) 44.dp else 36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = if (isMobile) 10.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor ?: c.textPrimary.copy(alpha = 0.82f),
                modifier = Modifier.size(if (isMobile) 20.dp else 16.dp),
            )
            Spacer(Modifier.width(if (isMobile) 10.dp else 8.dp))
        }
        Text(
            text = label,
            fontSize = if (isMobile) 15.sp else 12.5.sp,
            color = resolvedFg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InlineRenameField(
    initialName: String,
    modifier: Modifier = Modifier,
    onCommit: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val focusRequester = remember { FocusRequester() }
    var textValue by remember(initialName) {
        mutableStateOf(
            TextFieldValue(
                text = initialName,
                selection = TextRange(0, initialName.length),
            ),
        )
    }
    var gainedFocus by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    fun finishCommit() {
        if (!finished) {
            finished = true
            onCommit(textValue.text)
        }
    }

    fun finishCancel() {
        if (!finished) {
            finished = true
            onCancel()
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    BasicTextField(
        value = textValue,
        onValueChange = { textValue = it },
        singleLine = true,
        textStyle = TextStyle(
            fontSize = if (PlatformBridge.isAndroid) 15.sp else 13.sp,
            color = c.textPrimary,
            fontWeight = FontWeight.Normal,
        ),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { finishCommit() }),
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(c.canvas)
            .border(1.dp, c.accent, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = if (PlatformBridge.isAndroid) 4.dp else 2.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    gainedFocus = true
                } else if (gainedFocus) {
                    finishCommit()
                }
            }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter -> {
                            finishCommit()
                            true
                        }
                        Key.Escape -> {
                            finishCancel()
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

@Composable
private fun SearchResultsList(
    state: TipsStateHolder,
    onNoteSelected: (() -> Unit)?,
) {
    val c = LocalObsidianColors.current
    if (state.searchResults.isEmpty()) {
        Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("无匹配笔记", fontSize = 12.sp, color = c.textMuted)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxHeight().fillMaxWidth().padding(horizontal = 10.dp),
    ) {
        items(state.searchResults, key = { it.notePath }) { result ->
            SearchResultTile(result) {
                state.openNoteByPath(result.notePath)
                onNoteSelected?.invoke()
            }
        }
    }
}

@Composable
private fun SearchResultTile(result: NoteSearchResult, onClick: () -> Unit) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (isMobile) 8.dp else 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(c.canvas)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = if (isMobile) 12.dp else 11.dp, vertical = if (isMobile) 12.dp else 9.dp),
    ) {
        Text(
            text = result.title,
            fontSize = if (isMobile) 15.sp else 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (result.filenameMatched) c.accent else c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        result.matches.take(2).forEach { m ->
            Spacer(Modifier.height(3.dp))
            Text(
                text = "L${m.lineNumber}: ${m.lineText}",
                fontSize = if (isMobile) 13.sp else 11.5.sp,
                color = c.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
