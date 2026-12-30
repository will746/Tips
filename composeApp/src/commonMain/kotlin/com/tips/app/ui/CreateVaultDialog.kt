package com.tips.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tips.app.platform.PlatformBridge
import com.tips.app.state.TipsStateHolder
import com.tips.app.theme.LocalObsidianColors
import java.io.File

@Composable
fun CreateVaultDialog(
    state: TipsStateHolder,
    onDismiss: () -> Unit,
) {
    val c = LocalObsidianColors.current
    var name by remember { mutableStateOf("我的笔记") }
    var parentDir by remember {
        mutableStateOf(
            state.vaultPath?.let { File(it).parent }
                ?: PlatformBridge.defaultSampleVaultRoot().parent
                ?: System.getProperty("user.home"),
        )
    }
    val trimmedName = name.trim()
    val canCreate = trimmedName.isNotEmpty() && parentDir.isNotBlank()

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(c.surfaceHigh)
                .padding(bottom = 18.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "新建仓库",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                ToolbarIconButton(
                    icon = ObsidianIcons.Close,
                    contentDescription = "关闭",
                    size = 28.dp,
                    iconSize = 15.dp,
                    onClick = onDismiss,
                )
            }
            HorizontalDivider(thickness = 1.dp, color = c.border.copy(alpha = 0.65f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("仓库名称", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("保存位置", fontSize = 12.sp, color = c.textMuted)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.canvas)
                            .border(1.dp, c.border, RoundedCornerShape(10.dp))
                            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = parentDir,
                            fontSize = 12.sp,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(c.sidebar)
                                .border(1.dp, c.border, RoundedCornerShape(7.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    PlatformBridge.pickFolder { selected ->
                                        if (!selected.isNullOrBlank()) parentDir = selected
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text("选择位置…", fontSize = 11.5.sp, color = c.textPrimary)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (canCreate) c.accent else c.surfaceHover)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = canCreate,
                        ) {
                            state.createNewVault(parentDir, trimmedName)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "创建",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (canCreate) Color.White else c.textMuted,
                    )
                }
            }
        }
    }
}
