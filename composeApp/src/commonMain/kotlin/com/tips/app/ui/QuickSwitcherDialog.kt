package com.tips.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tips.app.state.TipsStateHolder
import com.tips.app.theme.LocalObsidianColors

@Composable
fun QuickSwitcherDialog(
    state: TipsStateHolder,
    onDismiss: () -> Unit,
) {
    val c = LocalObsidianColors.current
    var query by remember { mutableStateOf("") }
    var selectedIndex by remember { mutableStateOf(0) }
    val results = remember(query, state.allFiles, state.searchResults) { state.quickSearch(query) }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        appeared = true
        focusRequester.requestFocus()
    }
    LaunchedEffect(results.size) {
        selectedIndex = if (results.isEmpty()) 0 else selectedIndex.coerceIn(0, results.lastIndex)
    }
    LaunchedEffect(selectedIndex) {
        if (results.isNotEmpty() && selectedIndex in results.indices) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    val enterScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.94f,
        animationSpec = TipsMotion.PopoverScaleSpring,
        label = "quickSwitcherScale",
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.72f,
        animationSpec = tween(durationMillis = 100),
        label = "quickSwitcherAlpha",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .graphicsLayer {
                    scaleX = enterScale
                    scaleY = enterScale
                    alpha = enterAlpha
                }
                .clip(RoundedCornerShape(28.dp))
                .background(c.surfaceHigh)
                .padding(16.dp)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Escape -> {
                            onDismiss()
                            true
                        }
                        Key.DirectionDown -> {
                            if (results.isNotEmpty()) {
                                selectedIndex = (selectedIndex + 1).coerceAtMost(results.lastIndex)
                            }
                            true
                        }
                        Key.DirectionUp -> {
                            if (results.isNotEmpty()) {
                                selectedIndex = (selectedIndex - 1).coerceAtLeast(0)
                            }
                            true
                        }
                        Key.Enter, Key.NumPadEnter -> {
                            val chosen = results.getOrNull(selectedIndex)
                            if (chosen != null) {
                                state.openNoteByPath(chosen.notePath)
                                onDismiss()
                            }
                            true
                        }
                        else -> false
                    }
                },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Borderless MD3 tonal search pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(50))
                    .background(c.canvas)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = ObsidianIcons.Search,
                    contentDescription = null,
                    tint = c.textPrimary.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "快速跳转：笔记名、模糊缩写或关键词…",
                            fontSize = 13.5.sp,
                            color = c.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            selectedIndex = 0
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 13.5.sp,
                            color = c.textPrimary,
                        ),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }
                if (query.isNotEmpty()) {
                    ToolbarIconButton(
                        icon = ObsidianIcons.Close,
                        contentDescription = "清除",
                        size = 26.dp,
                        iconSize = 14.dp,
                        onClick = {
                            query = ""
                            selectedIndex = 0
                        },
                    )
                }
            }

            if (results.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "没有找到匹配的笔记",
                        fontSize = 13.sp,
                        color = c.textMuted,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    itemsIndexed(results, key = { _, item -> item.notePath }) { idx, item ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val hovered by interactionSource.collectIsHoveredAsState()
                        val isSelected = idx == selectedIndex
                        val bg by animateColorAsState(
                            targetValue = when {
                                isSelected -> c.activePill
                                hovered -> c.surfaceHover
                                else -> c.activePill.copy(alpha = 0f)
                            },
                            animationSpec = tween(100),
                            label = "qsRowBg",
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .springPressScale(interactionSource, pressedScale = 0.97f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .hoverable(interactionSource)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                ) {
                                    state.openNoteByPath(item.notePath)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = ObsidianIcons.FileText,
                                contentDescription = null,
                                tint = if (isSelected || item.filenameMatched) c.accent else c.textMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isSelected) c.onSecondaryContainer else c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.matches.firstOrNull()?.let { "L${it.lineNumber}: ${it.lineText}" }
                                        ?: item.relativePath,
                                    fontSize = 11.5.sp,
                                    color = c.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
