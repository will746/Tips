package com.tips.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tips.app.platform.PlatformBridge
import com.tips.app.resources.Res
import com.tips.app.resources.tips_icon
import com.tips.app.state.TipsStateHolder
import com.tips.app.theme.LocalObsidianColors
import org.jetbrains.compose.resources.painterResource

@Composable
fun WelcomeView(
    state: TipsStateHolder,
    isMacImmersive: Boolean = false,
    windowDragWrapper: @Composable (@Composable () -> Unit) -> Unit = { it() },
) {
    val c = LocalObsidianColors.current
    var showCreateVault by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas),
    ) {
        if (isMacImmersive) {
            windowDragWrapper {
                Box(modifier = Modifier.fillMaxWidth().height(38.dp))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 380.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(Res.drawable.tips_icon),
                contentDescription = "Tips",
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(18.dp)),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Tips",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "本地 Markdown 笔记",
                fontSize = 13.sp,
                color = c.textMuted,
            )
            Spacer(Modifier.height(30.dp))
            Button(
                onClick = {
                    PlatformBridge.pickFolder { selected ->
                        if (!selected.isNullOrBlank()) state.openVault(selected)
                    }
                },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
                Icon(ObsidianIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("打开本地仓库（文件夹）")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showCreateVault = true },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
                Icon(ObsidianIcons.NewFolder, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("新建本地仓库")
            }
            if (state.isLoading) {
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            state.statusMessage?.let { msg ->
                Spacer(Modifier.height(14.dp))
                Text(
                    text = msg,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = if (PlatformBridge.isAndroid) {
                    "本地 .md 仓库 · 支持 Git 历史与局域网同步"
                } else {
                    "本地 .md 仓库 · 支持 Git 历史、ADB 与局域网同步"
                },
                fontSize = 11.5.sp,
                color = c.textMuted.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
        }
    }

    if (showCreateVault) {
        CreateVaultDialog(state) { showCreateVault = false }
    }
}
