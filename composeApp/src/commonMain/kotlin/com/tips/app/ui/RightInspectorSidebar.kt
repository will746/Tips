package com.tips.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tips.app.model.GitCommitInfo
import com.tips.app.model.GitHistoryResult
import com.tips.app.model.GitHistoryStatus
import com.tips.app.model.WorkingTreeChange
import com.tips.app.model.WorkingTreeStatus
import com.tips.app.platform.PlatformBridge
import com.tips.app.state.RightSidebarTab
import com.tips.app.state.TipsStateHolder
import com.tips.app.theme.LocalObsidianColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun RightInspectorSidebar(
    state: TipsStateHolder,
    onNavigate: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val tab = state.rightSidebarTab
    var cachedHistoryPath by remember { mutableStateOf<String?>(null) }
    var cachedHistoryRevision by remember { mutableStateOf(-1) }
    var cachedHistory by remember { mutableStateOf<GitHistoryResult?>(null) }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .background(c.sidebar)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isMobile) 54.dp else 46.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(if (isMobile) 36.dp else 32.dp)
                    .clip(RoundedCornerShape(50))
                    .background(c.surfaceContainer)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InspectorPillTab("大纲", tab == RightSidebarTab.OUTLINE, Modifier.weight(1f)) {
                    state.updateRightSidebarTab(RightSidebarTab.OUTLINE)
                }
                InspectorPillTab("反链", tab == RightSidebarTab.BACKLINKS, Modifier.weight(1f)) {
                    state.updateRightSidebarTab(RightSidebarTab.BACKLINKS)
                }
                InspectorPillTab("历史", tab == RightSidebarTab.HISTORY, Modifier.weight(1f)) {
                    state.updateRightSidebarTab(RightSidebarTab.HISTORY)
                }
            }
            if (onClose != null) {
                Spacer(Modifier.width(if (isMobile) 8.dp else 6.dp))
                ToolbarIconButton(
                    icon = ObsidianIcons.Close,
                    contentDescription = "关闭",
                    size = if (isMobile) 36.dp else 32.dp,
                    iconSize = if (isMobile) 18.dp else 16.dp,
                    tonalBackground = true,
                    onClick = onClose,
                )
            }
        }

        Crossfade(
            targetState = tab,
            animationSpec = tween(durationMillis = 150),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "inspectorTab",
        ) { currentTab ->
            when (currentTab) {
                RightSidebarTab.OUTLINE -> OutlinePane(state, onNavigate)
                RightSidebarTab.BACKLINKS -> BacklinksPane(state, onNavigate)
                RightSidebarTab.HISTORY -> JGitHistoryPane(
                    state = state,
                    cachedPath = cachedHistoryPath,
                    cachedRevision = cachedHistoryRevision,
                    cachedHistory = cachedHistory,
                    onHistoryLoaded = { path, rev, res ->
                        cachedHistoryPath = path
                        cachedHistoryRevision = rev
                        cachedHistory = res
                    },
                )
            }
        }
    }
}

@Composable
private fun InspectorPillTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val fontSize = if (isMobile) 13.sp else 12.sp
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (selected) c.activePill else c.activePill.copy(alpha = 0f), tween(140), label = "inspTabBg")
    val fg by animateColorAsState(if (selected) c.onSecondaryContainer else c.textPrimary.copy(alpha = 0.72f), tween(140), label = "inspTabFg")

    Box(
        modifier = modifier
            .fillMaxHeight()
            .springPressScale(interactionSource, pressedScale = 0.94f)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
        )
    }
}

@Composable
private fun OutlinePane(state: TipsStateHolder, onNavigate: (() -> Unit)? = null) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    if (state.activeNote == null) {
        Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
            Text("未打开笔记", fontSize = if (isMobile) 14.sp else 12.sp, color = c.textMuted)
        }
        return
    }
    if (state.outline.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), contentAlignment = Alignment.TopStart) {
            Text(
                "暂无标题（使用 # 生成大纲）",
                fontSize = if (isMobile) 14.sp else 12.sp,
                color = c.textMuted,
            )
        }
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 12.dp)) {
        itemsIndexed(state.outline) { index, item ->
            val interactionSource = remember { MutableInteractionSource() }
            val isHovered by interactionSource.collectIsHoveredAsState()
            val rowBg by animateColorAsState(
                targetValue = if (isHovered) c.surfaceHigh.copy(alpha = 0.72f) else c.surfaceHigh.copy(alpha = 0f),
                animationSpec = tween(120),
                label = "outlineHoverBg",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .springPressScale(interactionSource, pressedScale = 0.97f)
                    .clip(RoundedCornerShape(50))
                    .background(rowBg)
                    .hoverable(interactionSource)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                    ) {
                        state.jumpToOutline(index, item)
                        onNavigate?.invoke()
                    }
                    .padding(
                        start = ((item.level - 1) * 12 + 8).dp,
                        end = 8.dp,
                        top = if (isMobile) 8.dp else 6.dp,
                        bottom = if (isMobile) 8.dp else 6.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "H${item.level}",
                    fontSize = if (isMobile) 11.5.sp else 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.accent.copy(alpha = 0.8f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    item.title,
                    fontSize = if (isMobile) 14.5.sp else 12.5.sp,
                    fontWeight = if (item.level <= 2) FontWeight.Medium else FontWeight.Normal,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BacklinksPane(state: TipsStateHolder, onNavigate: (() -> Unit)?) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    if (state.activeNote == null) {
        Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
            Text("未打开笔记", fontSize = if (isMobile) 14.sp else 12.sp, color = c.textMuted)
        }
        return
    }
    if (state.backlinks.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), contentAlignment = Alignment.TopStart) {
            Text(
                "暂无其他笔记链接到此文档。",
                fontSize = if (isMobile) 14.sp else 12.sp,
                color = c.textMuted,
            )
        }
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 12.dp)) {
        items(state.backlinks, key = { it.path }) { link ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (isMobile) 8.dp else 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.canvas)
                    .clickable {
                        state.openNoteByPath(link.path)
                        onNavigate?.invoke()
                    }
                    .padding(if (isMobile) 13.dp else 11.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(ObsidianIcons.Link, contentDescription = null, tint = c.accent, modifier = Modifier.size(if (isMobile) 16.dp else 14.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        link.title,
                        fontSize = if (isMobile) 14.5.sp else 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(link.relativePath, fontSize = if (isMobile) 12.5.sp else 11.sp, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun JGitHistoryPane(
    state: TipsStateHolder,
    cachedPath: String?,
    cachedRevision: Int,
    cachedHistory: GitHistoryResult?,
    onHistoryLoaded: (String, Int, GitHistoryResult) -> Unit,
) {
    val c = LocalObsidianColors.current
    val scope = rememberCoroutineScope()
    val notePath = state.activeNote?.path
    val hasValidCache = notePath != null && notePath == cachedPath && cachedHistory != null

    var loading by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(if (hasValidCache) cachedHistory else null) }
    var lastLoadedPath by remember { mutableStateOf(if (hasValidCache) cachedPath else null) }
    var refreshTick by remember { mutableStateOf(0) }
    var committing by remember { mutableStateOf(false) }
    var commitError by remember { mutableStateOf<String?>(null) }

    var detailCommit by remember { mutableStateOf<GitCommitInfo?>(null) }
    var detailContent by remember { mutableStateOf<String?>(null) }
    var detailDiff by remember { mutableStateOf<String?>(null) }
    var showWorkingDetail by remember { mutableStateOf(false) }

    LaunchedEffect(notePath) {
        if (notePath != lastLoadedPath) {
            if (notePath == cachedPath && cachedHistory != null) {
                history = cachedHistory
                lastLoadedPath = cachedPath
            } else {
                history = null
            }
            commitError = null
            detailCommit = null
            showWorkingDetail = false
        }
    }

    LaunchedEffect(notePath, state.gitHistoryRevision, refreshTick) {
        if (notePath == null) {
            history = null
            lastLoadedPath = null
            return@LaunchedEffect
        }
        val cacheUpToDate = notePath == cachedPath &&
            cachedRevision == state.gitHistoryRevision &&
            cachedHistory != null &&
            refreshTick == 0
        if (cacheUpToDate) {
            history = cachedHistory
            lastLoadedPath = notePath
            return@LaunchedEffect
        }
        val switchingNote = notePath != lastLoadedPath && history == null
        if (switchingNote) {
            loading = true
        } else {
            refreshing = true
        }
        try {
            if (refreshTick > 0) {
                state.saveCurrentNoteImmediate()
            }
            val result = state.loadGitHistoryForActiveNote()
            history = result
            lastLoadedPath = notePath
            onHistoryLoaded(notePath, state.gitHistoryRevision, result)
        } finally {
            loading = false
            refreshing = false
        }
    }

    fun triggerSnapshotCommit(onSuccess: () -> Unit = {}) {
        if (committing) return
        scope.launch {
            committing = true
            commitError = null
            try {
                state.commitActiveNoteSnapshot()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                commitError = "提交失败：${e.message}"
            } finally {
                committing = false
            }
        }
    }

    if (loading && history == null) {
        Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(strokeWidth = 2.dp, color = c.accent, modifier = Modifier.size(22.dp))
        }
        return
    }

    val res = history
    if (res == null) {
        Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
            Text("未打开笔记", fontSize = 12.sp, color = c.textMuted)
        }
        return
    }

    if (res.status != GitHistoryStatus.AVAILABLE) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(res.message ?: "无法读取 Git 历史。", fontSize = 12.sp, color = c.textMuted, lineHeight = 18.sp)
            Spacer(Modifier.height(8.dp))
            TextButton(enabled = !refreshing, onClick = { refreshTick++ }) {
                if (refreshing) {
                    CircularProgressIndicator(strokeWidth = 1.8.dp, color = c.accent, modifier = Modifier.size(13.dp))
                } else {
                    Icon(ObsidianIcons.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                }
                Spacer(Modifier.width(4.dp))
                Text(if (refreshing) "检测中…" else "重新检测", fontSize = 12.sp)
            }
        }
        return
    }

    val workingChange = res.workingChange
    if (res.commits.isEmpty() && workingChange == null) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(res.message ?: "暂无变动记录。", fontSize = 12.sp, color = c.textMuted, lineHeight = 18.sp)
            if (!res.hasHeadCommit) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (committing) c.surfaceHover else c.accent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = !committing,
                            onClick = { triggerSnapshotCommit() },
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (committing) "提交中…" else "创建初始快照",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (committing) c.textMuted else Color.White,
                    )
                }
            }
            commitError?.let { err ->
                Spacer(Modifier.height(6.dp))
                Text(err, fontSize = 11.sp, color = Color(0xFFDC2626), lineHeight = 15.sp)
            }
            Spacer(Modifier.height(8.dp))
            TextButton(enabled = !refreshing, onClick = { refreshTick++ }) {
                if (refreshing) {
                    CircularProgressIndicator(strokeWidth = 1.8.dp, color = c.accent, modifier = Modifier.size(13.dp))
                } else {
                    Icon(ObsidianIcons.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                }
                Spacer(Modifier.width(4.dp))
                Text(if (refreshing) "检测中…" else "重新检测", fontSize = 12.sp)
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        val isMobile = PlatformBridge.isAndroid
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = if (isMobile) 10.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (res.commits.isEmpty()) "尚未提交" else "${res.commits.size} 条提交",
                fontSize = if (isMobile) 13.sp else 11.sp,
                color = c.textMuted,
            )
            Spacer(Modifier.weight(1f))
            if (workingChange != null) {
                Box(
                    modifier = Modifier
                        .height(if (isMobile) 30.dp else 24.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (committing) c.surfaceHover else c.accent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = !committing,
                            onClick = { triggerSnapshotCommit() },
                        )
                        .padding(horizontal = if (isMobile) 12.dp else 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = when {
                            committing -> "提交中…"
                            !res.hasHeadCommit -> "初始提交"
                            else -> "记录快照"
                        },
                        fontSize = if (isMobile) 12.5.sp else 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (committing) c.textMuted else Color.White,
                    )
                }
                Spacer(Modifier.width(6.dp))
            }
            if (refreshing) {
                Box(modifier = Modifier.size(if (isMobile) 34.dp else 24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(strokeWidth = 1.8.dp, color = c.accent, modifier = Modifier.size(if (isMobile) 16.dp else 13.dp))
                }
            } else {
                ToolbarIconButton(
                    icon = ObsidianIcons.Refresh,
                    contentDescription = "刷新",
                    size = if (isMobile) 34.dp else 24.dp,
                    iconSize = if (isMobile) 18.dp else 14.dp,
                    onClick = { refreshTick++ },
                )
            }
        }
        commitError?.let { err ->
            Text(
                text = err,
                fontSize = 11.sp,
                color = Color(0xFFDC2626),
                lineHeight = 15.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
            )
        }
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp)) {
            if (workingChange != null) {
                item(key = "__working_tree__") {
                    WorkingTreeChangeCard(
                        change = workingChange,
                        onClick = { showWorkingDetail = true },
                    )
                }
            }
            items(res.commits, key = { it.hash }) { commit ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isMobile) 8.dp else 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.canvas)
                        .clickable {
                            scope.launch {
                                detailContent = state.loadCommitContent(commit.hash)
                                detailDiff = state.loadCommitDiff(commit.hash)
                                detailCommit = commit
                            }
                        }
                        .padding(if (isMobile) 12.dp else 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            commit.shortHash,
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (isMobile) 12.sp else 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            commit.author,
                            fontSize = if (isMobile) 12.sp else 10.5.sp,
                            color = c.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        commit.message,
                        fontSize = if (isMobile) 14.sp else 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(commit.date, fontSize = if (isMobile) 12.sp else 10.5.sp, color = c.textMuted)
                }
            }
        }
    }

    if (showWorkingDetail && workingChange != null) {
        CommitDetailDialog(
            badge = "工作区",
            title = if (workingChange.status == WorkingTreeStatus.UNTRACKED) "新文件（未提交）" else "未提交变更",
            contentTabLabel = "当前内容",
            content = state.editorValue.text,
            diff = workingChange.diff,
            onDismiss = { showWorkingDetail = false },
        )
    }

    detailCommit?.let { commit ->
        CommitDetailDialog(
            badge = commit.shortHash,
            title = commit.message,
            contentTabLabel = "历史内容",
            content = detailContent,
            diff = detailDiff,
            onDismiss = { detailCommit = null },
        )
    }
}

@Composable
private fun WorkingTreeChangeCard(
    change: WorkingTreeChange,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isUntracked = change.status == WorkingTreeStatus.UNTRACKED
    val badgeColor = if (isUntracked) {
        if (c.isDark) Color(0xFF34D399) else Color(0xFF059669)
    } else {
        if (c.isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    }
    val addedColor = if (c.isDark) Color(0xFF86EFAC) else Color(0xFF166534)
    val removedColor = if (c.isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.primaryContainer.copy(alpha = if (c.isDark) 0.42f else 0.55f))
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = if (isUntracked) "新文件" else "未提交修改",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeColor,
                )
            }
            Spacer(Modifier.weight(1f))
            if (change.addedLines > 0) {
                Text(
                    text = "+${change.addedLines}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = addedColor,
                )
            }
            if (change.removedLines > 0) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "-${change.removedLines}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = removedColor,
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = if (isUntracked) "尚未提交到 Git，点击查看内容" else "与上次提交的变动差异，点击对照",
            fontSize = 11.5.sp,
            color = c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CommitDetailDialog(
    badge: String,
    title: String,
    contentTabLabel: String,
    content: String?,
    diff: String?,
    onDismiss: () -> Unit,
) {
    val c = LocalObsidianColors.current
    var showDiff by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .widthIn(max = 860.dp)
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 780.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(28.dp))
                .background(c.surfaceHigh),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(badge, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = c.accent)
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.SemiBold, color = c.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                ToolbarIconButton(
                    icon = ObsidianIcons.Close,
                    contentDescription = "关闭",
                    size = 28.dp,
                    iconSize = 15.dp,
                    onClick = onDismiss,
                )
            }
            HorizontalDivider(color = c.border)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = { showDiff = false }) {
                    Text(contentTabLabel, color = if (!showDiff) c.accent else c.textSecondary, fontWeight = if (!showDiff) FontWeight.Bold else FontWeight.Normal)
                }
                TextButton(onClick = { showDiff = true }) {
                    Text("变更 Diff", color = if (showDiff) c.accent else c.textSecondary, fontWeight = if (showDiff) FontWeight.Bold else FontWeight.Normal)
                }
            }
            HorizontalDivider(color = c.border)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(c.canvas)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
            ) {
                Crossfade(targetState = showDiff, animationSpec = tween(160), label = "diffToggle") { diffMode ->
                    if (!diffMode) {
                        Text(
                            content ?: "无法读取历史内容",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                            lineHeight = 20.sp,
                            color = c.textPrimary,
                        )
                    } else {
                        Column {
                            (diff.orEmpty().ifBlank { "无文本差异" }).lines().forEach { line ->
                                val bg = when {
                                    line.startsWith("+") && !line.startsWith("+++") ->
                                        if (c.isDark) Color(0xFF143521) else Color(0xFFE6F6EA)
                                    line.startsWith("-") && !line.startsWith("---") ->
                                        if (c.isDark) Color(0xFF3F1A1D) else Color(0xFFFDECEC)
                                    else -> Color.Transparent
                                }
                                val fg = when {
                                    line.startsWith("+") && !line.startsWith("+++") ->
                                        if (c.isDark) Color(0xFF86EFAC) else Color(0xFF166534)
                                    line.startsWith("-") && !line.startsWith("---") ->
                                        if (c.isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)
                                    line.startsWith("@@") -> c.accent
                                    else -> c.textPrimary
                                }
                                Text(
                                    text = line,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = fg,
                                    modifier = Modifier.fillMaxWidth().background(bg).padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
