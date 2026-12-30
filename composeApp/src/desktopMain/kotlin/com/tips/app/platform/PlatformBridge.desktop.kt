package com.tips.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI
import java.util.Properties
import javax.imageio.ImageIO
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

actual object PlatformBridge {
    actual val isAndroid: Boolean = false

    private val prefsFile: File
        get() = File(System.getProperty("user.home"), ".tips/prefs.properties")

    private val prefsLock = Any()
    private var cachedProps: Properties? = null
    private var cachedLastModified: Long = -1L
    private var cachedFilePath: String = ""

    actual fun defaultSampleVaultRoot(): File {
        val docs = File(System.getProperty("user.home"), "Documents")
        return File(if (docs.exists()) docs else File(System.getProperty("user.home")), "TipsVault")
    }

    actual fun pickFolder(onResult: (String?) -> Unit) {
        SwingUtilities.invokeLater {
            try {
                val isMac = System.getProperty("os.name").lowercase().contains("mac")
                if (isMac) {
                    System.setProperty("apple.awt.fileDialogForDirectories", "true")
                    val dialog = FileDialog(null as Frame?, "选择本地 Markdown 仓库文件夹", FileDialog.LOAD)
                    dialog.isVisible = true
                    System.setProperty("apple.awt.fileDialogForDirectories", "false")
                    val dir = dialog.directory
                    val file = dialog.file
                    if (dir != null && file != null) {
                        onResult(File(dir, file).absolutePath)
                    } else {
                        onResult(null)
                    }
                    return@invokeLater
                }

                val chooser = JFileChooser().apply {
                    dialogTitle = "选择本地 Markdown 仓库文件夹"
                    fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                    isAcceptAllFileFilterUsed = false
                }
                val result = chooser.showOpenDialog(null)
                onResult(
                    if (result == JFileChooser.APPROVE_OPTION) chooser.selectedFile.absolutePath else null,
                )
            } catch (_: Exception) {
                onResult(null)
            }
        }
    }

    actual fun setLandscapePreview(enabled: Boolean) {
        // No-op on desktop.
    }

    actual fun openExternalUrl(url: String) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI(url))
            }
        } catch (_: Exception) {
            // Ignore browser launch errors.
        }
    }

    actual fun decodeImageBitmap(file: File): ImageBitmap? = runCatching {
        if (!file.isFile) null else ImageIO.read(file)?.toComposeImageBitmap()
    }.getOrNull()

    actual fun loadPref(key: String, defaultValue: String): String {
        return synchronized(prefsLock) {
            try {
                val file = prefsFile
                if (!file.exists()) {
                    cachedProps = null
                    cachedLastModified = -1L
                    cachedFilePath = file.absolutePath
                    return@synchronized defaultValue
                }
                val mtime = file.lastModified()
                val props = if (
                    cachedProps != null &&
                    cachedFilePath == file.absolutePath &&
                    cachedLastModified == mtime
                ) {
                    cachedProps!!
                } else {
                    Properties().also { p ->
                        file.inputStream().use { p.load(it) }
                        cachedProps = p
                        cachedLastModified = mtime
                        cachedFilePath = file.absolutePath
                    }
                }
                props.getProperty(key, defaultValue)
            } catch (_: Exception) {
                defaultValue
            }
        }
    }

    actual fun savePref(key: String, value: String) {
        synchronized(prefsLock) {
            try {
                val file = prefsFile
                file.parentFile?.mkdirs()
                val mtime = if (file.exists()) file.lastModified() else -1L
                val props = if (
                    cachedProps != null &&
                    cachedFilePath == file.absolutePath &&
                    cachedLastModified == mtime
                ) {
                    Properties().apply { putAll(cachedProps!!) }
                } else {
                    Properties().apply {
                        if (file.exists()) {
                            file.inputStream().use { load(it) }
                        }
                    }
                }
                props.setProperty(key, value)
                file.outputStream().use { props.store(it, "Tips preferences") }
                cachedProps = props
                cachedLastModified = file.lastModified()
                cachedFilePath = file.absolutePath
            } catch (_: Exception) {
                // Ignore preference write failures.
            }
        }
    }

    actual fun copyToClipboard(text: String) {
        runCatching {
            val clipboard = Toolkit.getDefaultToolkit().systemClipboard
            clipboard.setContents(StringSelection(text), null)
        }
    }

    actual fun readFromClipboard(): String? = runCatching {
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        if (clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)) {
            clipboard.getData(DataFlavor.stringFlavor) as? String
        } else {
            null
        }
    }.getOrNull()
}

@Composable
actual fun FullScreenImmersiveDialog(
    onDismissRequest: () -> Unit,
    lightSystemBarIcons: Boolean,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        content = content,
    )
}

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // No-op on desktop.
}
