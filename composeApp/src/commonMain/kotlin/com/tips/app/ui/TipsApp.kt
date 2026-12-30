package com.tips.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tips.app.platform.PlatformBackHandler
import com.tips.app.platform.PlatformBridge
import com.tips.app.state.ExternalLaunchAction
import com.tips.app.state.NoteViewMode
import com.tips.app.state.TipsStateHolder
import com.tips.app.theme.LocalObsidianColors
import com.tips.app.theme.TipsTheme
import kotlinx.coroutines.launch

@Composable
fun TipsApp(
    state: TipsStateHolder = remember { TipsStateHolder() },
    isMacImmersive: Boolean = false,
    windowDragWrapper: @Composable (@Composable () -> Unit) -> Unit = { it() },
) {
    LaunchedEffect(Unit) { state.initialize() }
    DisposableEffect(Unit) { onDispose { state.dispose() } }

    TipsTheme(darkTheme = state.isDarkTheme, style = state.themeStyle) {
        val c = LocalObsidianColors.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(c.sidebar)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val mod = event.isMetaPressed || event.isCtrlPressed
                    if (!mod) return@onPreviewKeyEvent false
                    when {
                        event.key == Key.K -> {
                            state.showQuickSwitcher = true
                            true
                        }
                        event.key == Key.F && state.activeNote != null -> {
                            state.showInNoteFind = true
                            true
                        }
                        event.key == Key.S && event.isShiftPressed -> {
                            state.showSyncDialog = true
                            true
                        }
                        event.key == Key.S -> {
                            state.saveCurrentNote()
                            true
                        }
                        event.key == Key.E -> {
                            state.cycleViewMode(isWide = true)
                            true
                        }
                        event.key == Key.N -> {
                            state.createUntitledNote()
                            true
                        }
                        event.key == Key.W -> {
                            state.activeNote?.let { state.closeTab(it) }
                            true
                        }
                        event.key == Key.Backslash -> {
                            state.toggleSidebar()
                            true
                        }
                        else -> false
                    }
                },
        ) {
            val isWide = !state.isLandscapePreview &&
                (if (PlatformBridge.isAndroid) maxWidth >= 960.dp else maxWidth >= 860.dp)

            Crossfade(
                targetState = state.vaultPath == null,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                label = "appShellSwitch",
            ) { showWelcome ->
                if (showWelcome) {
                    WelcomeView(
                        state = state,
                        isMacImmersive = isMacImmersive,
                        windowDragWrapper = windowDragWrapper,
                    )
                } else if (isWide) {
                    val focusManager = LocalFocusManager.current
                    val keyboardController = LocalSoftwareKeyboardController.current
                    PlatformBackHandler(
                        enabled = PlatformBridge.isAndroid &&
                            (state.showInNoteFind || (state.activeNote != null && state.viewMode == NoteViewMode.EDIT)),
                    ) {
                        if (state.showInNoteFind) {
                            state.showInNoteFind = false
                        } else {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            state.saveCurrentNote()
                            state.updateViewMode(NoteViewMode.PREVIEW)
                        }
                    }

                    LaunchedEffect(state.pendingExternalAction, state.vaultPath, state.isLoading) {
                        if (state.pendingExternalAction == null || state.vaultPath == null || state.isLoading) {
                            return@LaunchedEffect
                        }
                        when (state.consumeExternalAction()) {
                            ExternalLaunchAction.NEW_NOTE -> {
                                state.showQuickSwitcher = false
                                state.showSyncDialog = false
                                state.createUntitledNote()
                            }
                            ExternalLaunchAction.OPEN_DRAWER -> {
                                state.showQuickSwitcher = false
                                state.showSyncDialog = false
                                if (!state.sidebarVisible) state.toggleSidebar()
                            }
                            null -> Unit
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(c.sidebar),
                    ) {
                        AnimatedVisibility(
                            visible = state.sidebarVisible,
                            enter = expandHorizontally(
                                animationSpec = TipsMotion.GentleSizeSpring,
                                expandFrom = Alignment.Start,
                            ) + fadeIn(tween(180)),
                            exit = shrinkHorizontally(
                                animationSpec = TipsMotion.GentleSizeSpring,
                                shrinkTowards = Alignment.Start,
                            ) + fadeOut(tween(140)),
                        ) {
                            Box(modifier = Modifier.width(256.dp).fillMaxHeight()) {
                                VaultSidebar(
                                    state = state,
                                    onToggleSidebar = { state.toggleSidebar() },
                                    isMacImmersive = isMacImmersive,
                                    windowDragWrapper = windowDragWrapper,
                                )
                            }
                        }

                        // Seamless browser-tab workspace wrapper (top bar stays on c.sidebar, sheet below uses c.canvas)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(
                                    top = 0.dp,
                                    bottom = 8.dp,
                                    start = if (state.sidebarVisible) 0.dp else 8.dp,
                                    end = if (state.rightSidebarVisible) 0.dp else 8.dp,
                                ),
                        ) {
                            NoteWorkspace(
                                state = state,
                                isWide = true,
                                isMacImmersive = isMacImmersive,
                                windowDragWrapper = windowDragWrapper,
                            )
                        }

                        AnimatedVisibility(
                            visible = state.rightSidebarVisible,
                            enter = expandHorizontally(
                                animationSpec = TipsMotion.GentleSizeSpring,
                                expandFrom = Alignment.End,
                            ) + fadeIn(tween(180)),
                            exit = shrinkHorizontally(
                                animationSpec = TipsMotion.GentleSizeSpring,
                                shrinkTowards = Alignment.End,
                            ) + fadeOut(tween(140)),
                        ) {
                            Box(modifier = Modifier.width(248.dp).fillMaxHeight()) {
                                RightInspectorSidebar(
                                    state = state,
                                    onClose = { state.toggleRightSidebar() },
                                )
                            }
                        }
                    }
                } else {
                    val leftDrawer = rememberDrawerState(DrawerValue.Closed)
                    val rightDrawer = rememberDrawerState(DrawerValue.Closed)
                    val scope = rememberCoroutineScope()
                    val focusManager = LocalFocusManager.current
                    val keyboardController = LocalSoftwareKeyboardController.current

                    // Clear editor focus & hide cursor handle/keyboard whenever a drawer opens (both tap and swipe).
                    val drawerOpeningOrOpen = leftDrawer.targetValue == DrawerValue.Open ||
                        rightDrawer.targetValue == DrawerValue.Open ||
                        leftDrawer.isOpen ||
                        rightDrawer.isOpen
                    LaunchedEffect(drawerOpeningOrOpen) {
                        if (drawerOpeningOrOpen) {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        }
                    }

                    val isEditingActiveNote = state.activeNote != null && state.viewMode == NoteViewMode.EDIT
                    val shouldHandleBack = drawerOpeningOrOpen || state.showInNoteFind || isEditingActiveNote || state.isLandscapePreview

                    PlatformBackHandler(enabled = shouldHandleBack) {
                        when {
                            rightDrawer.isOpen || rightDrawer.targetValue == DrawerValue.Open -> {
                                scope.launch { rightDrawer.close() }
                            }
                            leftDrawer.isOpen || leftDrawer.targetValue == DrawerValue.Open -> {
                                scope.launch { leftDrawer.close() }
                            }
                            state.showInNoteFind -> {
                                state.showInNoteFind = false
                            }
                            isEditingActiveNote -> {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                state.saveCurrentNote()
                                state.updateViewMode(NoteViewMode.PREVIEW)
                            }
                            state.isLandscapePreview -> {
                                state.toggleLandscapePreview()
                            }
                        }
                    }

                    LaunchedEffect(state.pendingExternalAction, state.vaultPath, state.isLoading) {
                        if (state.pendingExternalAction == null || state.vaultPath == null || state.isLoading) {
                            return@LaunchedEffect
                        }
                        when (state.consumeExternalAction()) {
                            ExternalLaunchAction.NEW_NOTE -> {
                                state.showQuickSwitcher = false
                                state.showSyncDialog = false
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                scope.launch {
                                    if (leftDrawer.isOpen) leftDrawer.close()
                                    if (rightDrawer.isOpen) rightDrawer.close()
                                }
                                state.createUntitledNote()
                            }
                            ExternalLaunchAction.OPEN_DRAWER -> {
                                state.showQuickSwitcher = false
                                state.showSyncDialog = false
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                scope.launch {
                                    if (rightDrawer.isOpen) rightDrawer.close()
                                    leftDrawer.open()
                                }
                            }
                            null -> Unit
                        }
                    }

                    ModalNavigationDrawer(
                        drawerState = leftDrawer,
                        drawerContent = {
                            ModalDrawerSheet(
                                modifier = Modifier.width(if (PlatformBridge.isAndroid) 312.dp else 292.dp),
                                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                                drawerContainerColor = c.sidebar,
                                windowInsets = WindowInsets(0),
                            ) {
                                VaultSidebar(
                                    state = state,
                                    onNoteSelected = { scope.launch { leftDrawer.close() } },
                                )
                            }
                        },
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            ModalNavigationDrawer(
                                drawerState = rightDrawer,
                                drawerContent = {
                                    ModalDrawerSheet(
                                        modifier = Modifier.width(if (PlatformBridge.isAndroid) 300.dp else 276.dp),
                                        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                                        drawerContainerColor = c.sidebar,
                                        windowInsets = WindowInsets(0),
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            RightInspectorSidebar(
                                                state = state,
                                                onNavigate = { scope.launch { rightDrawer.close() } },
                                                onClose = { scope.launch { rightDrawer.close() } },
                                            )
                                        }
                                    }
                                },
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    NoteWorkspace(
                                        state = state,
                                        isWide = false,
                                        onOpenLeftDrawer = {
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                            scope.launch { leftDrawer.open() }
                                        },
                                        onOpenRightDrawer = {
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                            scope.launch { rightDrawer.open() }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = state.vaultPath != null && state.statusMessage != null,
                enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140)),
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
            ) {
                state.statusMessage?.let { msg ->
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = msg,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        ToolbarIconButton(
                            icon = ObsidianIcons.Close,
                            contentDescription = "关闭",
                            size = 28.dp,
                            iconSize = 14.dp,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            onClick = { state.clearStatusMessage() },
                        )
                    }
                }
            }

            if (state.showQuickSwitcher) {
                QuickSwitcherDialog(state) { state.showQuickSwitcher = false }
            }
            if (state.showSyncDialog) {
                SyncDialog(state) { state.showSyncDialog = false }
            }
        }
    }
}
