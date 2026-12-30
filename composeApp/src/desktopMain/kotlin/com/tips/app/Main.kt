package com.tips.app

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.tips.app.state.TipsStateHolder
import com.tips.app.theme.obsidianPalette
import com.tips.app.ui.TipsApp
import kotlinx.coroutines.runBlocking
import java.awt.Color

fun main() {
    System.setProperty("apple.awt.application.appearance", "system")
    val isMac = System.getProperty("os.name").lowercase().contains("mac")

    application {
        val stateHolder = remember { TipsStateHolder().also { it.initialize() } }
        Window(
            onCloseRequest = {
                runBlocking { stateHolder.saveCurrentNoteImmediate() }
                stateHolder.dispose()
                exitApplication()
            },
            title = if (isMac) "" else "Tips",
            state = rememberWindowState(width = 1240.dp, height = 820.dp),
        ) {
            SideEffect {
                if (isMac) {
                    window.rootPane.putClientProperty("apple.awt.fullWindowContent", true)
                    window.rootPane.putClientProperty("apple.awt.transparentTitleBar", true)
                    window.rootPane.putClientProperty("apple.awt.windowTitleVisible", false)
                }
                val canvas = obsidianPalette(stateHolder.themeStyle, stateHolder.isDarkTheme).canvas
                window.background = Color(canvas.red, canvas.green, canvas.blue)
            }

            TipsApp(
                state = stateHolder,
                isMacImmersive = isMac,
                windowDragWrapper = { content ->
                    WindowDraggableArea { content() }
                },
            )
        }
    }
}
