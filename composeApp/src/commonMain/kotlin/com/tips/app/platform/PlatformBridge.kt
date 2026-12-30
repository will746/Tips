package com.tips.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import java.io.File

/** Minimal platform bridge separating Android and macOS Desktop hooks. */
expect object PlatformBridge {
    val isAndroid: Boolean
    fun defaultSampleVaultRoot(): File
    fun pickFolder(onResult: (String?) -> Unit)
    fun setLandscapePreview(enabled: Boolean)
    fun openExternalUrl(url: String)
    fun decodeImageBitmap(file: File): ImageBitmap?
    fun loadPref(key: String, defaultValue: String = ""): String
    fun savePref(key: String, value: String)
    fun copyToClipboard(text: String)
    fun readFromClipboard(): String?
}

@Composable
expect fun FullScreenImmersiveDialog(
    onDismissRequest: () -> Unit,
    lightSystemBarIcons: Boolean = true,
    content: @Composable () -> Unit,
)

@Composable
expect fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
)
