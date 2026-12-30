package com.tips.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tips.app.model.AdbDevice
import com.tips.app.model.GitSyncStatus
import com.tips.app.model.SyncActionType
import com.tips.app.model.SyncDirection
import com.tips.app.model.SyncPlanItem
import com.tips.app.model.SyncProgress
import com.tips.app.model.VaultNode
import com.tips.app.platform.PlatformBridge
import com.tips.app.service.LanSyncService
import com.tips.app.service.SyncMergeEngine
import com.tips.app.state.TipsStateHolder
import com.tips.app.theme.LocalObsidianColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val SyncAddColor = Color(0xFF10B981)
private val SyncUpdateColor = Color(0xFFEF4444)

private enum class SyncTab(val label: String) {
    USB("USB"),
    LAN("局域网"),
    GIT("Git"),
}

@Composable
fun SyncDialog(
    state: TipsStateHolder,
    onDismiss: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val tabs = remember {
        if (isMobile) listOf(SyncTab.LAN, SyncTab.GIT)
        else listOf(SyncTab.USB, SyncTab.LAN, SyncTab.GIT)
    }
    var selectedTab by remember { mutableStateOf(tabs.first()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .height(if (isMobile) 550.dp else 520.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(c.surfaceHigh),
        ) {
            // Single-line Header — Close pinned flush right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "同步",
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(50))
                            .background(c.surfaceContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = state.vaultName,
                            fontSize = 11.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                ToolbarIconButton(
                    icon = ObsidianIcons.Close,
                    contentDescription = "关闭",
                    size = if (isMobile) 36.dp else 32.dp,
                    iconSize = 16.dp,
                    tonalBackground = true,
                    onClick = onDismiss,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(if (isMobile) 42.dp else 40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(c.canvas)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    SyncModeTab(tab.label, selectedTab == tab, Modifier.weight(1f)) {
                        selectedTab = tab
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Crossfade(
                    targetState = selectedTab,
                    animationSpec = tween(150),
                    modifier = Modifier.fillMaxSize(),
                    label = "syncModeContent",
                ) { tab ->
                    when (tab) {
                        SyncTab.USB -> AdbSyncPane(state)
                        SyncTab.LAN -> LanSyncPane(state)
                        SyncTab.GIT -> GitSyncPane(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncModeTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val fontSize = if (isMobile) 13.5.sp else 12.5.sp
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (selected) c.activePill else c.activePill.copy(alpha = 0f),
        animationSpec = tween(140),
        label = "syncTabBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) c.onSecondaryContainer else c.textSecondary,
        animationSpec = tween(140),
        label = "syncTabFg",
    )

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
private fun SyncSectionCard(
    modifier: Modifier = Modifier,
    verticalSpacing: androidx.compose.ui.unit.Dp = 10.dp,
    padding: androidx.compose.ui.unit.Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalObsidianColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.canvas)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content,
    )
}

@Composable
private fun SyncTransferStage(
    headerLabel: String,
    isSynced: Boolean,
    leftIcon: ImageVector,
    leftName: String,
    rightIcon: ImageVector,
    rightName: String,
    isPush: Boolean,
    connected: Boolean,
    scanning: Boolean,
    syncing: Boolean,
    progress: SyncProgress?,
    showConnectionDot: Boolean = false,
    onRefresh: () -> Unit,
    onUnbind: (() -> Unit)? = null,
    onToggleDirection: () -> Unit,
    onRightOrbClick: (() -> Unit)? = null,
    rightOrbOverlay: @Composable () -> Unit = {},
) {
    val c = LocalObsidianColors.current
    val busy = scanning || syncing
    val orbSize = 56.dp
    val iconSize = 24.dp

    val leftOrbBg by animateColorAsState(
        targetValue = if (isPush) c.activePill else c.surfaceContainer,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "leftOrbBg",
    )
    val leftOrbTint by animateColorAsState(
        targetValue = if (isPush) c.onSecondaryContainer else c.textSecondary,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "leftOrbTint",
    )
    val rightOrbBg by animateColorAsState(
        targetValue = if (!isPush) c.activePill else c.surfaceContainer,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "rightOrbBg",
    )
    val rightOrbTint by animateColorAsState(
        targetValue = if (!isPush) c.onSecondaryContainer else c.textSecondary,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "rightOrbTint",
    )

    val flipInteraction = remember { MutableInteractionSource() }
    val flipHovered by flipInteraction.collectIsHoveredAsState()

    val shouldAnimate = connected || busy
    val cycle = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "fileTransferCycle")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (busy) 1250 else 2400,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "transferCycle",
        )
        value
    } else {
        -1f
    }

    // Synchronized Sender Emit (0.00..0.24) & Receiver Absorption Pulse (0.66..1.00)
    fun senderEmitWave(phase: Float): Float {
        if (phase < 0f || phase > 0.24f) return 0f
        return kotlin.math.sin((phase / 0.24f) * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
    }

    fun receiverPulseWave(phase: Float): Float {
        if (phase < 0.66f) return 0f
        val local = ((phase - 0.66f) / 0.34f).coerceIn(0f, 1f)
        return kotlin.math.sin(local * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
    }

    fun rippleProgressList(phase: Float): List<Float> {
        if (phase < 0f) return emptyList()
        val list = mutableListOf<Float>()
        if (phase in 0.66f..1.0f) {
            list.add(((phase - 0.66f) / 0.34f).coerceIn(0f, 1f))
        }
        if (syncing) {
            val second = (phase + 0.5f) % 1f
            if (second in 0.66f..1.0f) {
                list.add(((second - 0.66f) / 0.34f).coerceIn(0f, 1f))
            }
        }
        return list
    }

    val emitBoost = if (syncing) {
        maxOf(senderEmitWave(cycle), senderEmitWave((cycle + 0.5f) % 1f))
    } else {
        senderEmitWave(cycle)
    }
    val receiveBoost = if (syncing) {
        maxOf(receiverPulseWave(cycle), receiverPulseWave((cycle + 0.5f) % 1f))
    } else {
        receiverPulseWave(cycle)
    }
    val receiverRipples = rippleProgressList(cycle)

    val leftScale = if (isPush) 1f + 0.035f * emitBoost else 1f + 0.055f * receiveBoost
    val rightScale = if (!isPush) 1f + 0.035f * emitBoost else 1f + 0.055f * receiveBoost

    val accentColor = c.accent
    val receiveColor = if (busy || flipHovered) accentColor else SyncAddColor.copy(alpha = 0.72f)
    val trackMidColor = when {
        busy || flipHovered -> accentColor.copy(alpha = if (c.isDark) 0.42f else 0.32f)
        connected -> c.textMuted.copy(alpha = if (c.isDark) 0.34f else 0.38f)
        else -> c.textMuted.copy(alpha = if (c.isDark) 0.22f else 0.26f)
    }
    val packetTint = when {
        busy || flipHovered -> accentColor
        connected -> c.textPrimary.copy(alpha = 0.88f)
        else -> c.textMuted.copy(alpha = 0.68f)
    }
    val packetFill = if (c.isDark) c.surfaceHigh else Color.White

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Dedicated Hero Top Control Row — zero overlap with orbs or connection dot
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Crossfade(
                    targetState = headerLabel,
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    modifier = Modifier.weight(1f, fill = false),
                    label = "headerLabelFade",
                ) { text ->
                    Text(
                        text = text,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isSynced && !busy) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(SyncAddColor.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "✓ 已一致",
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SyncAddColor,
                            maxLines = 1,
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolbarIconButton(
                    icon = ObsidianIcons.Refresh,
                    contentDescription = "刷新",
                    size = 28.dp,
                    iconSize = 14.dp,
                    tonalBackground = true,
                    enabled = !busy,
                    onClick = onRefresh,
                )
                if (onUnbind != null) {
                    ToolbarIconButton(
                        icon = ObsidianIcons.Close,
                        contentDescription = "断开",
                        size = 28.dp,
                        iconSize = 14.dp,
                        tonalBackground = true,
                        enabled = !busy,
                        onClick = onUnbind,
                    )
                }
            }
        }

        // Holistic A -> B File-Transfer Stage (sender emit, flying mini doc, receiver ripple)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Orb
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !busy,
                        onClick = onToggleDirection,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier.size(orbSize + 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Sender emit glow or Receiver arrival ripple behind orb
                    if (shouldAnimate) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val baseR = orbSize.toPx() / 2f
                            if (isPush) {
                                if (emitBoost > 0.01f) {
                                    val r = baseR + 9.dp.toPx() * emitBoost
                                    drawCircle(
                                        color = accentColor.copy(alpha = 0.22f * emitBoost),
                                        radius = r,
                                        center = center,
                                        style = Stroke(width = 1.6.dp.toPx()),
                                    )
                                }
                            } else {
                                receiverRipples.forEach { rp ->
                                    val eased = 1f - (1f - rp) * (1f - rp) * (1f - rp)
                                    val r = baseR + 14.dp.toPx() * eased
                                    val alpha = 0.55f * (1f - eased)
                                    drawCircle(
                                        color = receiveColor.copy(alpha = alpha),
                                        radius = r,
                                        center = center,
                                        style = Stroke(width = 2.dp.toPx() * (1f - 0.35f * eased)),
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(orbSize)
                            .graphicsLayer {
                                scaleX = leftScale
                                scaleY = leftScale
                            }
                            .clip(CircleShape)
                            .background(leftOrbBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = leftIcon,
                            contentDescription = leftName,
                            tint = leftOrbTint,
                            modifier = Modifier.size(iconSize),
                        )
                    }
                }
                Text(
                    text = leftName,
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }

            // Center Flying Document Packet Track (Alpha Crossfade on Direction Switch — Zero Spinning!)
            Column(
                modifier = Modifier
                    .width(124.dp)
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .springPressScale(flipInteraction, enabled = !busy, pressedScale = 0.92f)
                        .hoverable(flipInteraction, enabled = !busy)
                        .clickable(
                            interactionSource = flipInteraction,
                            indication = null,
                            enabled = !busy,
                            onClick = onToggleDirection,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(
                        targetState = isPush,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "transferDirectionFade",
                    ) { pushDir ->
                        Canvas(
                            modifier = Modifier
                                .width(116.dp)
                                .height(38.dp),
                        ) {
                            val cy = size.height * 0.62f
                            // Subtle horizontal track connecting A & B
                            val trackBrush = Brush.horizontalGradient(
                                0.0f to trackMidColor.copy(alpha = 0f),
                                0.16f to trackMidColor,
                                0.84f to trackMidColor,
                                1.0f to trackMidColor.copy(alpha = 0f),
                            )
                            drawLine(
                                brush = trackBrush,
                                start = Offset(2.dp.toPx(), cy),
                                end = Offset(size.width - 2.dp.toPx(), cy),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round,
                            )

                            if (cycle < 0f) {
                                // Calm static directional chevron when disconnected
                                val midX = size.width / 2f
                                val dir = if (pushDir) 1f else -1f
                                val arrowW = 6.dp.toPx()
                                val arrowH = 4.5.dp.toPx()
                                val path = Path().apply {
                                    moveTo(midX + dir * arrowW * 0.5f, cy)
                                    lineTo(midX - dir * arrowW * 0.5f, cy - arrowH)
                                    lineTo(midX - dir * arrowW * 0.5f, cy + arrowH)
                                    close()
                                }
                                drawPath(path = path, color = packetTint)
                                return@Canvas
                            }

                            val docW = 16.dp.toPx()
                            val docH = 20.dp.toPx()
                            val cornerR = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                            val fold = 4.5.dp.toPx()
                            val borderStroke = Stroke(width = 1.25.dp.toPx())
                            val phases = if (syncing) listOf(cycle, (cycle + 0.5f) % 1f) else listOf(cycle)

                            for (ph in phases) {
                                if (ph < 0.08f || ph > 0.78f) continue
                                val rawT = ((ph - 0.08f) / 0.70f).coerceIn(0f, 1f)
                                val easedT = FastOutSlowInEasing.transform(rawT)
                                val travelX = if (pushDir) easedT else 1f - easedT
                                val cx = 10.dp.toPx() + (size.width - 20.dp.toPx()) * travelX
                                val arcY = -kotlin.math.sin(rawT * kotlin.math.PI).toFloat() * 7.dp.toPx()
                                val py = cy + arcY

                                val alpha = when {
                                    rawT < 0.16f -> (rawT / 0.16f).coerceIn(0f, 1f)
                                    rawT > 0.84f -> ((1f - rawT) / 0.16f).coerceIn(0f, 1f)
                                    else -> 1f
                                }
                                val scale = when {
                                    rawT < 0.16f -> 0.76f + 0.24f * (rawT / 0.16f)
                                    rawT > 0.84f -> 0.80f + 0.20f * ((1f - rawT) / 0.16f)
                                    else -> 1f
                                }

                                // Soft luminous wake trailing behind the flying document
                                val tailLen = 30.dp.toPx()
                                val wakeStartX = if (pushDir) (cx - tailLen).coerceAtLeast(0f) else cx
                                val wakeEndX = if (pushDir) cx else (cx + tailLen).coerceAtMost(size.width)
                                val wakeBrush = Brush.horizontalGradient(
                                    colors = if (pushDir) {
                                        listOf(packetTint.copy(alpha = 0f), packetTint.copy(alpha = 0.34f * alpha))
                                    } else {
                                        listOf(packetTint.copy(alpha = 0.34f * alpha), packetTint.copy(alpha = 0f))
                                    },
                                    startX = wakeStartX,
                                    endX = wakeEndX,
                                )
                                drawLine(
                                    brush = wakeBrush,
                                    start = Offset(wakeStartX, py),
                                    end = Offset(wakeEndX, py),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )

                                // Mini MD3 document packet card with folded top-right dog-ear
                                val w = docW * scale
                                val h = docH * scale
                                val left = cx - w / 2f
                                val top = py - h / 2f
                                val f = fold * scale

                                drawRoundRect(
                                    color = packetFill.copy(alpha = 0.96f * alpha),
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    cornerRadius = cornerR,
                                )
                                drawRoundRect(
                                    color = packetTint.copy(alpha = alpha),
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    cornerRadius = cornerR,
                                    style = borderStroke,
                                )
                                val foldPath = Path().apply {
                                    moveTo(left + w - f, top)
                                    lineTo(left + w - f, top + f)
                                    lineTo(left + w, top + f)
                                }
                                drawPath(
                                    path = foldPath,
                                    color = packetTint.copy(alpha = 0.72f * alpha),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                                // Two crisp mini text lines inside the document card
                                val padX = 3.2.dp.toPx() * scale
                                val lineStroke = 1.2.dp.toPx() * scale
                                drawLine(
                                    color = packetTint.copy(alpha = 0.75f * alpha),
                                    start = Offset(left + padX, top + h * 0.48f),
                                    end = Offset(left + w - padX * 1.15f, top + h * 0.48f),
                                    strokeWidth = lineStroke,
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = packetTint.copy(alpha = 0.50f * alpha),
                                    start = Offset(left + padX, top + h * 0.70f),
                                    end = Offset(left + w - padX * 1.9f, top + h * 0.70f),
                                    strokeWidth = lineStroke,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }

                if (syncing && progress != null && progress.totalFiles > 0) {
                    Canvas(
                        modifier = Modifier
                            .width(96.dp)
                            .height(4.dp),
                    ) {
                        val corner = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(
                            color = c.surfaceContainer,
                            size = size,
                            cornerRadius = corner,
                        )
                        val fillW = size.width * progress.fraction.coerceIn(0f, 1f)
                        if (fillW > 0f) {
                            val startX = if (isPush) 0f else size.width - fillW
                            drawRoundRect(
                                color = accentColor,
                                topLeft = Offset(startX, 0f),
                                size = Size(fillW, size.height),
                                cornerRadius = corner,
                            )
                        }
                    }
                    Text(
                        text = "${(progress.fraction * 100f).roundToInt()}% · ${progress.completedFiles}/${progress.totalFiles}",
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.accent,
                        maxLines = 1,
                    )
                } else if (scanning) {
                    Text(
                        text = "比对中…",
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        color = c.accent,
                        maxLines = 1,
                    )
                }
            }

            // Right Orb (BottomEnd connection dot with crisp 2.dp canvas cutout ring)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !busy,
                        onClick = { onRightOrbClick?.invoke() ?: onToggleDirection() },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier.size(orbSize + 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Sender emit glow or Receiver arrival ripple behind orb
                    if (shouldAnimate) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val baseR = orbSize.toPx() / 2f
                            if (!isPush) {
                                if (emitBoost > 0.01f) {
                                    val r = baseR + 9.dp.toPx() * emitBoost
                                    drawCircle(
                                        color = accentColor.copy(alpha = 0.22f * emitBoost),
                                        radius = r,
                                        center = center,
                                        style = Stroke(width = 1.6.dp.toPx()),
                                    )
                                }
                            } else {
                                receiverRipples.forEach { rp ->
                                    val eased = 1f - (1f - rp) * (1f - rp) * (1f - rp)
                                    val r = baseR + 14.dp.toPx() * eased
                                    val alpha = 0.55f * (1f - eased)
                                    drawCircle(
                                        color = receiveColor.copy(alpha = alpha),
                                        radius = r,
                                        center = center,
                                        style = Stroke(width = 2.dp.toPx() * (1f - 0.35f * eased)),
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(orbSize)
                            .graphicsLayer {
                                scaleX = rightScale
                                scaleY = rightScale
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(rightOrbBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = rightIcon,
                                contentDescription = rightName,
                                tint = rightOrbTint,
                                modifier = Modifier.size(iconSize),
                            )
                        }
                        if (showConnectionDot) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(c.canvas)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(if (connected) SyncAddColor else c.textMuted.copy(alpha = 0.5f)),
                            )
                        }
                    }
                    rightOrbOverlay()
                }
                Text(
                    text = rightName,
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private class DiffTreeNode(
    val name: String,
    val children: LinkedHashMap<String, DiffTreeNode> = linkedMapOf(),
    val files: MutableList<Pair<String, SyncPlanItem>> = mutableListOf(),
    var addCount: Int = 0,
    var updateCount: Int = 0,
)

private fun buildDiffTree(items: List<SyncPlanItem>): DiffTreeNode {
    val root = DiffTreeNode("")
    for (item in items) {
        val parts = item.relativePath.replace('\\', '/').split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) continue
        val isAdd = item.action == SyncActionType.PUSH_TO_REMOTE || item.action == SyncActionType.PULL_TO_LOCAL
        var current = root
        if (isAdd) current.addCount++ else current.updateCount++
        for (folder in parts.dropLast(1)) {
            val next = current.children.getOrPut(folder) { DiffTreeNode(folder) }
            if (isAdd) next.addCount++ else next.updateCount++
            current = next
        }
        current.files.add(parts.last() to item)
    }
    return root
}

@Composable
private fun SyncTreeDiffView(plan: List<SyncPlanItem>) {
    val c = LocalObsidianColors.current
    val changed = remember(plan) { plan.filter { it.action != SyncActionType.IDENTICAL } }

    if (changed.isEmpty()) return

    val diffTree = remember(changed) { buildDiffTree(changed) }
    val addTotal = diffTree.addCount
    val updateTotal = diffTree.updateCount
    val totalBytes = remember(changed) { changed.sumOf { it.transferBytes } }
    val guideColor = if (c.isDark) c.textMuted.copy(alpha = 0.42f) else c.border.copy(alpha = 0.65f)

    SyncSectionCard(verticalSpacing = 8.dp, padding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (addTotal > 0) {
                Text(
                    text = "+$addTotal 新增",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SyncAddColor,
                )
            }
            if (updateTotal > 0) {
                Text(
                    text = "~$updateTotal 更新",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SyncUpdateColor,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = SyncMergeEngine.formatBytes(totalBytes),
                fontSize = 11.sp,
                color = c.textMuted,
            )
        }

        val renderedCount = remember { intArrayOf(0) }
        renderedCount[0] = 0
        DiffTreeBranch(
            node = diffTree,
            isRoot = true,
            guideColor = guideColor,
            renderedCounter = renderedCount,
            maxLeaves = 40,
        )
        if (changed.size > 40) {
            Text(
                text = "+ 其余 ${changed.size - 40} 项",
                fontSize = 11.sp,
                color = c.textMuted,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

@Composable
private fun DiffTreeBranch(
    node: DiffTreeNode,
    isRoot: Boolean,
    guideColor: Color,
    renderedCounter: IntArray,
    maxLeaves: Int,
) {
    val c = LocalObsidianColors.current
    Column(
        modifier = if (isRoot) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val x = 7.dp.toPx()
                    drawLine(
                        color = guideColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                .padding(start = 16.dp)
        },
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        node.children.values.forEach { child ->
            if (renderedCounter[0] >= maxLeaves) return@forEach
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = ObsidianIcons.FolderOpen,
                    contentDescription = null,
                    tint = c.textSecondary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = child.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (child.addCount > 0) {
                    Text(
                        text = "+${child.addCount}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SyncAddColor,
                    )
                }
                if (child.updateCount > 0) {
                    Text(
                        text = "~${child.updateCount}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SyncUpdateColor,
                    )
                }
            }
            DiffTreeBranch(child, isRoot = false, guideColor, renderedCounter, maxLeaves)
        }

        node.files.forEach { (fileName, item) ->
            if (renderedCounter[0] >= maxLeaves) return@forEach
            renderedCounter[0]++
            val isAdd = item.action == SyncActionType.PUSH_TO_REMOTE || item.action == SyncActionType.PULL_TO_LOCAL
            val tint = if (isAdd) SyncAddColor else SyncUpdateColor
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 1.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    text = if (isAdd) "+" else "●",
                    fontSize = if (isAdd) 12.sp else 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = tint,
                    modifier = Modifier.width(12.dp),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = fileName,
                    fontSize = 12.sp,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = SyncMergeEngine.formatBytes(item.transferBytes),
                    fontSize = 10.5.sp,
                    color = c.textMuted,
                )
            }
        }
    }
}

@Composable
private fun SyncTonalField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    var focused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (focused) c.accent else c.textMuted,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isMobile) 44.dp else 38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.surfaceContainer)
                .then(
                    if (focused) Modifier.border(1.dp, c.accent, RoundedCornerShape(12.dp))
                    else Modifier,
                )
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = if (isMobile) 13.sp else 12.5.sp,
                    color = c.textMuted.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = if (isMobile) 13.sp else 12.5.sp,
                    color = c.textPrimary,
                ),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
    }
}

@Composable
private fun SmallTonalPill(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (highlighted) SyncAddColor.copy(alpha = 0.16f) else c.surfaceContainer,
        animationSpec = tween(140),
        label = "smallPillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (highlighted) SyncAddColor else c.textPrimary,
        animationSpec = tween(140),
        label = "smallPillFg",
    )

    Box(
        modifier = Modifier
            .height(34.dp)
            .springPressScale(interactionSource, pressedScale = 0.93f)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
        )
    }
}

@Composable
private fun SyncStatusPill(
    text: String,
    dotColor: Color? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
) {
    val c = LocalObsidianColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor ?: c.surfaceContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        Text(
            text = text,
            fontSize = 11.5.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor ?: c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SyncScopeSelectorRow(
    scopeSubdir: String,
    folderScopes: List<String>,
    onScopeChange: (String) -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    var scopeMenuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "范围",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = c.textMuted,
        )
        Spacer(Modifier.weight(1f))
        Box {
            val scopeInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .height(if (isMobile) 34.dp else 30.dp)
                    .springPressScale(scopeInteraction, pressedScale = 0.95f)
                    .clip(RoundedCornerShape(50))
                    .background(c.surfaceContainer)
                    .clickable(
                        interactionSource = scopeInteraction,
                        indication = null,
                    ) { scopeMenuOpen = true }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = if (scopeSubdir.isEmpty()) "全部" else scopeSubdir,
                    fontSize = 12.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = ObsidianIcons.ChevronDown,
                    contentDescription = "选择范围",
                    tint = c.textSecondary,
                    modifier = Modifier.size(14.dp),
                )
            }

            InstantPopover(
                expanded = scopeMenuOpen,
                onDismissRequest = { scopeMenuOpen = false },
                width = 240.dp,
                preferAbove = false,
                cornerRadius = 12.dp,
            ) {
                val options = listOf("" to "全部") + folderScopes.map { it to it }
                options.forEach { (value, label) ->
                    val selected = scopeSubdir == value
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) c.activePill else c.activePill.copy(alpha = 0f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                onScopeChange(value)
                                scopeMenuOpen = false
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            color = if (selected) c.onSecondaryContainer else c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdbSyncPane(state: TipsStateHolder) {
    val c = LocalObsidianColors.current
    val scope = rememberCoroutineScope()

    if (PlatformBridge.isAndroid) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            SyncSectionCard {
                Text("请使用「局域网」无线同步。", fontSize = 13.sp, color = c.textSecondary)
            }
        }
        return
    }

    var devices by remember { mutableStateOf<List<AdbDevice>>(emptyList()) }
    var selected by remember { mutableStateOf<AdbDevice?>(null) }
    var remoteDir by remember { mutableStateOf(state.adbRemotePath) }
    var direction by remember { mutableStateOf(SyncDirection.PUSH_ONLY) }
    var scopeSubdir by remember { mutableStateOf("") }
    val folderScopes = remember(state.tree) { collectFolderScopes(state.tree) }
    var plan by remember { mutableStateOf<List<SyncPlanItem>?>(null) }
    var checkingDevices by remember { mutableStateOf(true) }
    var scanning by remember { mutableStateOf(false) }
    var syncing by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<SyncProgress?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var doneText by remember { mutableStateOf<String?>(null) }
    var scanTrigger by remember { mutableStateOf(0) }
    var deviceMenuExpanded by remember { mutableStateOf(false) }

    val busy = scanning || syncing

    fun refreshDevicesAndScan() {
        if (syncing) return
        scope.launch {
            checkingDevices = true
            errorText = null
            doneText = null
            plan = null
            try {
                val list = withContext(Dispatchers.IO) { state.adbSyncService.listDevices() }
                devices = list
                val next = list.firstOrNull { it.serial == selected?.serial } ?: list.firstOrNull()
                selected = next
                if (next != null) {
                    // Keep scanning=true before clearing checkingDevices to avoid any button label flash
                    scanning = true
                    checkingDevices = false
                    scanTrigger++
                } else {
                    scanning = false
                    checkingDevices = false
                }
            } catch (e: CancellationException) {
                checkingDevices = false
                throw e
            } catch (e: Exception) {
                scanning = false
                checkingDevices = false
                errorText = e.message
            }
        }
    }

    LaunchedEffect(Unit) { refreshDevicesAndScan() }

    LaunchedEffect(selected?.serial, direction, scopeSubdir, remoteDir, scanTrigger) {
        val dev = selected ?: return@LaunchedEffect
        val vault = state.vaultPath ?: return@LaunchedEffect
        if (syncing) return@LaunchedEffect

        if (scanTrigger == 0) delay(450)
        scanning = true
        errorText = null
        doneText = null
        try {
            state.saveCurrentNoteImmediate()
            val scanned = withContext(Dispatchers.IO) {
                state.adbSyncService.previewSync(
                    vault,
                    dev.serial,
                    remoteDir,
                    scopeSubdir = scopeSubdir,
                    direction = direction,
                )
            }
            plan = scanned
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            plan = null
            errorText = e.message
        } finally {
            scanning = false
        }
    }

    val isPush = direction == SyncDirection.PUSH_ONLY
    val changedCount = plan?.count { it.action != SyncActionType.IDENTICAL } ?: 0
    val phoneName = selected?.let { it.model.ifBlank { it.serial } } ?: "手机"

    fun startOneClickSync() {
        val dev = selected ?: return
        val vault = state.vaultPath ?: return
        if (busy) return
        state.saveAdbRemotePath(remoteDir)

        scope.launch {
            syncing = true
            errorText = null
            doneText = null
            try {
                val activePlan = plan ?: run {
                    scanning = true
                    state.saveCurrentNoteImmediate()
                    val scanned = withContext(Dispatchers.IO) {
                        state.adbSyncService.previewSync(
                            vault,
                            dev.serial,
                            remoteDir,
                            scopeSubdir = scopeSubdir,
                            direction = direction,
                        )
                    }
                    scanning = false
                    plan = scanned
                    scanned
                }
                val toSync = activePlan.filter { it.action != SyncActionType.IDENTICAL }
                if (toSync.isEmpty()) {
                    doneText = "✓ 已一致"
                    return@launch
                }
                progress = SyncProgress(0, toSync.size, 0L, toSync.sumOf { it.transferBytes }, toSync.first().relativePath)
                val report = withContext(Dispatchers.IO) {
                    state.adbSyncService.executeSync(
                        vault,
                        dev.serial,
                        remoteDir,
                        activePlan,
                        true,
                    ) { p ->
                        scope.launch { progress = p }
                    }
                }
                state.refreshVault()
                val summary = "USB: ${report.toSummaryString()}"
                state.recordSyncSummary(summary)
                plan = null
                if (report.hasErrors) {
                    errorText = report.errors.first()
                } else {
                    doneText = "✓ 完成 · ${report.toSummaryString()}"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorText = e.message
            } finally {
                scanning = false
                syncing = false
                progress = null
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Card 1 — Two-Orb Animated Transfer Stage
            SyncSectionCard(verticalSpacing = 10.dp) {
                SyncTransferStage(
                    headerLabel = if (isPush) "Mac → 手机" else "手机 → Mac",
                    isSynced = selected != null && plan != null && changedCount == 0,
                    leftIcon = ObsidianIcons.Laptop,
                    leftName = "Mac",
                    rightIcon = ObsidianIcons.Smartphone,
                    rightName = phoneName,
                    isPush = isPush,
                    connected = selected != null,
                    scanning = scanning,
                    syncing = syncing,
                    progress = progress,
                    showConnectionDot = true,
                    onRefresh = { refreshDevicesAndScan() },
                    onToggleDirection = {
                        direction = if (isPush) SyncDirection.PULL_ONLY else SyncDirection.PUSH_ONLY
                        plan = null
                        errorText = null
                        doneText = null
                        scanTrigger++
                    },
                    onRightOrbClick = if (devices.size > 1) {
                        { deviceMenuExpanded = true }
                    } else {
                        null
                    },
                    rightOrbOverlay = {
                        InstantPopover(
                            expanded = deviceMenuExpanded,
                            onDismissRequest = { deviceMenuExpanded = false },
                            width = 220.dp,
                            preferAbove = false,
                            cornerRadius = 12.dp,
                        ) {
                            devices.forEach { dev ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (dev == selected) c.activePill else c.activePill.copy(alpha = 0f))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            selected = dev
                                            plan = null
                                            deviceMenuExpanded = false
                                            scanTrigger++
                                        }
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = dev.displayName,
                                        fontSize = 12.5.sp,
                                        color = if (dev == selected) c.accent else c.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    },
                )

                val compactNotice = when {
                    errorText != null -> errorText!! to SyncUpdateColor
                    doneText != null && doneText != "✓ 已一致" -> doneText!! to SyncAddColor
                    selected == null -> "未连接 · 请开启 USB 调试" to c.textMuted
                    else -> null
                }
                if (compactNotice != null) {
                    Text(
                        text = compactNotice.first,
                        fontSize = 11.5.sp,
                        color = compactNotice.second,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Card 2 — Directory & Scope
            SyncSectionCard(verticalSpacing = 10.dp, padding = 12.dp) {
                SyncTonalField(
                    label = "手机目录",
                    value = remoteDir,
                    onValueChange = {
                        remoteDir = it
                        plan = null
                        scanTrigger = 0
                    },
                    placeholder = "/sdcard/Documents/TipsVault",
                )
                SyncScopeSelectorRow(
                    scopeSubdir = scopeSubdir,
                    folderScopes = folderScopes,
                    onScopeChange = {
                        scopeSubdir = it
                        plan = null
                        errorText = null
                        doneText = null
                        scanTrigger++
                    },
                )
            }

            // Card 3 — Tree Diff View
            plan?.let { SyncTreeDiffView(it) }
        }

        // Pinned One-Click Footer (zero flash between initial check and resolved diff)
        val currentProgress = progress
        val isChecking = checkingDevices || scanning || (selected != null && plan == null && errorText == null && doneText == null)
        val buttonLabel = when {
            syncing && currentProgress != null && currentProgress.totalFiles > 0 ->
                "同步中 ${currentProgress.completedFiles}/${currentProgress.totalFiles}"
            checkingDevices -> "检测中…"
            isChecking -> "比对中…"
            selected == null -> "未连接设备"
            errorText != null && plan == null -> "重新比对"
            plan != null && changedCount == 0 -> "已一致"
            else -> "一键同步"
        }
        val canSubmit = !busy && !isChecking && selected != null && state.vaultPath != null &&
            ((plan != null && changedCount > 0) || (plan == null && errorText != null))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 20.dp),
        ) {
            PrimaryPillButton(
                label = buttonLabel,
                enabled = canSubmit,
                busy = busy || isChecking,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (plan == null && errorText != null) {
                        errorText = null
                        scanTrigger++
                    } else {
                        startOneClickSync()
                    }
                },
            )
        }
    }
}

@Composable
private fun LanSyncPane(state: TipsStateHolder) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val scope = rememberCoroutineScope()

    val localDeviceName = if (isMobile) "手机" else "Mac"
    val remoteDeviceName = if (isMobile) "Mac" else "手机"
    val localIcon = if (isMobile) ObsidianIcons.Smartphone else ObsidianIcons.Laptop
    val remoteIcon = if (isMobile) ObsidianIcons.Laptop else ObsidianIcons.Smartphone

    // Auto-start local LAN server seamlessly (zero "本机等待/连接对方" sub-tabs!)
    var serverInfo by remember { mutableStateOf(state.lanSyncService.serverInfo) }
    LaunchedEffect(state.vaultPath) {
        val vault = state.vaultPath ?: return@LaunchedEffect
        if (!state.lanSyncService.isServerRunning) {
            runCatching {
                withContext(Dispatchers.IO) {
                    state.lanSyncService.startServer(vault, state.lanPort)
                }
            }.onSuccess { serverInfo = it }
        } else {
            serverInfo = state.lanSyncService.serverInfo
        }
    }

    val myCode = serverInfo?.let { info ->
        LanSyncService.formatPairCode(info.ips.first(), info.port, info.pin)
    }.orEmpty()

    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    var pairInput by remember {
        mutableStateOf(
            if (state.lanHost.isNotBlank() && state.lanPin.length >= 4) {
                LanSyncService.formatPairCode(state.lanHost, state.lanPort, state.lanPin)
            } else {
                ""
            },
        )
    }
    var paired by remember {
        mutableStateOf(
            if (state.lanHost.isNotBlank() && state.lanPin.length >= 4) {
                com.tips.app.service.LanPairEndpoint(state.lanHost, state.lanPort, state.lanPin)
            } else {
                null
            },
        )
    }
    var direction by remember { mutableStateOf(SyncDirection.PUSH_ONLY) }
    var scopeSubdir by remember { mutableStateOf("") }
    val folderScopes = remember(state.tree) { collectFolderScopes(state.tree) }
    var plan by remember { mutableStateOf<List<SyncPlanItem>?>(null) }
    var scanning by remember { mutableStateOf(paired != null) }
    var syncing by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<SyncProgress?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var doneText by remember { mutableStateOf<String?>(null) }
    var scanTrigger by remember { mutableStateOf(0) }

    val busy = scanning || syncing
    val isPush = direction == SyncDirection.PUSH_ONLY

    fun bindEndpoint(raw: String): Boolean {
        val ep = LanSyncService.parsePairCode(raw) ?: return false
        val info = serverInfo
        val isSelf = info != null &&
            ep.port == info.port &&
            ep.pin == info.pin &&
            (ep.host in info.ips || ep.host == "127.0.0.1" || ep.host == "localhost")
        if (isSelf) {
            errorText = "这是本机地址，请在另一台设备粘贴"
            return false
        }
        paired = ep
        pairInput = LanSyncService.formatPairCode(ep.host, ep.port, ep.pin)
        state.saveLanEndpoint(ep.host, ep.port)
        state.lanPin = ep.pin
        plan = null
        errorText = null
        doneText = null
        scanTrigger++
        return true
    }

    // Auto-bind as soon as a valid pair code is typed or pasted into the field
    LaunchedEffect(pairInput) {
        if (paired != null) return@LaunchedEffect
        if (pairInput.isBlank()) return@LaunchedEffect
        delay(280)
        bindEndpoint(pairInput)
    }

    // Auto-scan diff whenever paired endpoint, direction, or scope changes
    LaunchedEffect(paired, direction, scopeSubdir, scanTrigger) {
        val ep = paired ?: return@LaunchedEffect
        val vault = state.vaultPath ?: return@LaunchedEffect
        if (syncing) return@LaunchedEffect

        scanning = true
        errorText = null
        doneText = null
        try {
            state.saveCurrentNoteImmediate()
            val scanned = withContext(Dispatchers.IO) {
                state.lanSyncService.previewLanSync(
                    vault,
                    ep.host,
                    ep.port,
                    ep.pin,
                    scopeSubdir = scopeSubdir,
                    direction = direction,
                )
            }
            plan = scanned
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            plan = null
            errorText = e.message
        } finally {
            scanning = false
        }
    }

    val changedCount = plan?.count { it.action != SyncActionType.IDENTICAL } ?: 0

    fun startOneClickLanSync() {
        val ep = paired ?: run {
            if (!bindEndpoint(pairInput)) {
                errorText = "请粘贴对方连接码"
            }
            return
        }
        val vault = state.vaultPath ?: return
        if (busy) return

        scope.launch {
            syncing = true
            errorText = null
            doneText = null
            try {
                val activePlan = plan ?: run {
                    scanning = true
                    state.saveCurrentNoteImmediate()
                    val scanned = withContext(Dispatchers.IO) {
                        state.lanSyncService.previewLanSync(
                            vault,
                            ep.host,
                            ep.port,
                            ep.pin,
                            scopeSubdir = scopeSubdir,
                            direction = direction,
                        )
                    }
                    scanning = false
                    plan = scanned
                    scanned
                }
                val toSync = activePlan.filter { it.action != SyncActionType.IDENTICAL }
                if (toSync.isEmpty()) {
                    doneText = "✓ 已一致"
                    return@launch
                }
                progress = SyncProgress(0, toSync.size, 0L, toSync.sumOf { it.transferBytes }, toSync.first().relativePath)
                val report = withContext(Dispatchers.IO) {
                    state.lanSyncService.executeLanSync(
                        vault,
                        ep.host,
                        ep.port,
                        ep.pin,
                        activePlan,
                        true,
                    ) { p ->
                        scope.launch { progress = p }
                    }
                }
                state.refreshVault()
                val summary = "Wi-Fi: ${report.toSummaryString()}"
                state.recordSyncSummary(summary)
                plan = null
                if (report.hasErrors) {
                    errorText = report.errors.first()
                } else {
                    doneText = "✓ 完成 · ${report.toSummaryString()}"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorText = e.message
            } finally {
                scanning = false
                syncing = false
                progress = null
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Card 1 — My Address (One-Click Copy) + Unbound Paste Auto-Bind
            SyncSectionCard(verticalSpacing = 10.dp, padding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "本机",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textMuted,
                    )
                    Text(
                        text = myCode.ifEmpty { "启动中…" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    SmallTonalPill(
                        label = if (copied) "已复制" else "复制",
                        highlighted = copied,
                        onClick = {
                            if (myCode.isNotEmpty()) {
                                PlatformBridge.copyToClipboard(myCode)
                                copied = true
                            }
                        },
                    )
                }

                if (paired == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SyncTonalField(
                            label = "",
                            value = pairInput,
                            onValueChange = {
                                pairInput = it
                                errorText = null
                            },
                            placeholder = "粘贴对方连接码（自动绑定）",
                            modifier = Modifier.weight(1f),
                        )
                        SmallTonalPill(
                            label = "粘贴",
                            onClick = {
                                val clip = PlatformBridge.readFromClipboard().orEmpty()
                                pairInput = clip.trim()
                                errorText = null
                                if (!bindEndpoint(clip) && errorText == null) {
                                    errorText = "连接码格式无效"
                                }
                            },
                        )
                    }
                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            fontSize = 11.5.sp,
                            color = SyncUpdateColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Once Bound: Transfer Stage + Scope + Tree Diff
            val activePeer = paired
            if (activePeer != null) {
                SyncSectionCard(verticalSpacing = 10.dp) {
                    SyncTransferStage(
                        headerLabel = activePeer.host,
                        isSynced = errorText == null && plan != null && changedCount == 0,
                        leftIcon = localIcon,
                        leftName = localDeviceName,
                        rightIcon = remoteIcon,
                        rightName = remoteDeviceName,
                        isPush = isPush,
                        connected = errorText == null,
                        scanning = scanning,
                        syncing = syncing,
                        progress = progress,
                        showConnectionDot = true,
                        onRefresh = { scanTrigger++ },
                        onUnbind = {
                            paired = null
                            pairInput = ""
                            state.lanPin = ""
                            plan = null
                            errorText = null
                            doneText = null
                        },
                        onToggleDirection = {
                            direction = if (isPush) SyncDirection.PULL_ONLY else SyncDirection.PUSH_ONLY
                            plan = null
                            errorText = null
                            doneText = null
                            scanTrigger++
                        },
                    )

                    val notice = when {
                        errorText != null -> errorText!! to SyncUpdateColor
                        doneText != null && doneText != "✓ 已一致" -> doneText!! to SyncAddColor
                        else -> null
                    }
                    if (notice != null) {
                        Text(
                            text = notice.first,
                            fontSize = 11.5.sp,
                            color = notice.second,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    SyncScopeSelectorRow(
                        scopeSubdir = scopeSubdir,
                        folderScopes = folderScopes,
                        onScopeChange = {
                            scopeSubdir = it
                            plan = null
                            errorText = null
                            doneText = null
                            scanTrigger++
                        },
                    )
                }

                plan?.let { SyncTreeDiffView(it) }
            }
        }

        // Pinned One-Click Footer (zero flash between initial check and resolved diff)
        val currentProgress = progress
        val isChecking = scanning || (paired != null && plan == null && errorText == null && doneText == null)
        val buttonLabel = when {
            paired == null -> "请先粘贴绑定"
            syncing && currentProgress != null && currentProgress.totalFiles > 0 ->
                "同步中 ${currentProgress.completedFiles}/${currentProgress.totalFiles}"
            isChecking -> "比对中…"
            errorText != null && plan == null -> "重试连接"
            plan != null && changedCount == 0 -> "已一致"
            else -> "一键同步"
        }
        val canSubmit = paired != null && !busy && !isChecking && state.vaultPath != null &&
            ((plan != null && changedCount > 0) || (plan == null && errorText != null))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 20.dp),
        ) {
            PrimaryPillButton(
                label = buttonLabel,
                enabled = canSubmit,
                busy = busy || isChecking,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (plan == null && errorText != null) {
                        errorText = null
                        scanTrigger++
                    } else {
                        startOneClickLanSync()
                    }
                },
            )
        }
    }
}

@Composable
private fun GitSyncPane(state: TipsStateHolder) {
    val c = LocalObsidianColors.current
    val scope = rememberCoroutineScope()
    // Instant 0ms render from background-warmed status cache
    var status by remember { mutableStateOf<GitSyncStatus?>(state.cachedGitSyncStatus) }
    var commitMsg by remember { mutableStateOf("docs: sync notes from Tips") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        scope.launch {
            if (status == null) busy = true
            try {
                status = state.getGitSyncStatus()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "读取失败：${e.message}"
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val s = status

            SyncSectionCard(verticalSpacing = 10.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "仓库状态",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textMuted,
                        modifier = Modifier.weight(1f),
                    )
                    ToolbarIconButton(
                        icon = ObsidianIcons.Refresh,
                        contentDescription = "刷新",
                        size = 26.dp,
                        iconSize = 13.dp,
                        tonalBackground = true,
                        enabled = !busy,
                        onClick = { refresh() },
                    )
                }

                if (s == null) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = c.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else if (s.message != null) {
                    Text(
                        text = s.message,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = c.textSecondary,
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SyncStatusPill(
                            text = s.branch.ifEmpty { "main" },
                            containerColor = c.activePill,
                            contentColor = c.onSecondaryContainer,
                        )
                        SyncStatusPill(text = if (s.hasRemote) "远端" else "本地")
                        SyncStatusPill(
                            text = "${s.changedFilesCount} 处变更",
                            dotColor = if (s.changedFilesCount > 0) SyncUpdateColor else SyncAddColor,
                        )
                    }
                }
            }

            if (s?.isRepo == true) {
                SyncSectionCard(padding = 12.dp) {
                    SyncTonalField(
                        label = "提交说明",
                        value = commitMsg,
                        onValueChange = { commitMsg = it },
                        placeholder = "docs: sync notes from Tips",
                    )
                }
            }

            message?.let {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.canvas)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(it, fontSize = 12.sp, color = c.textSecondary, lineHeight = 17.sp)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 20.dp),
        ) {
            PrimaryPillButton(
                label = if (busy) "同步中…" else "一键提交同步",
                enabled = !busy && status?.isRepo == true,
                busy = busy,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {
                        busy = true
                        message = null
                        try {
                            val summary = state.syncVaultWithGit(commitMsg)
                            status = state.getGitSyncStatus()
                            message = "✓ $summary"
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            message = "失败：${e.message}"
                        } finally {
                            busy = false
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun PrimaryPillButton(
    label: String,
    enabled: Boolean,
    busy: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = LocalObsidianColors.current
    val isMobile = PlatformBridge.isAndroid
    val bg by animateColorAsState(
        targetValue = if (enabled) c.accent else c.surfaceContainer,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "primaryBtnBg",
    )
    val fg by animateColorAsState(
        targetValue = if (enabled) (if (c.isDark) c.canvas else Color.White) else c.textMuted,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "primaryBtnFg",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .height(if (isMobile) 46.dp else 44.dp)
            .springPressScale(interactionSource, enabled = enabled, pressedScale = 0.95f)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = fg,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            fontSize = if (isMobile) 14.sp else 13.5.sp,
            lineHeight = if (isMobile) 14.sp else 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

private fun collectFolderScopes(tree: List<VaultNode>): List<String> {
    val result = mutableListOf<String>()
    fun walk(nodes: List<VaultNode>) {
        for (node in nodes) {
            if (node.isDirectory) {
                result.add(node.relativePath.replace('\\', '/'))
                walk(node.children)
            }
        }
    }
    walk(tree)
    return result.sorted()
}
