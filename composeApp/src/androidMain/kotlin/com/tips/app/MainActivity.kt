package com.tips.app

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowCompat
import com.tips.app.platform.PlatformBridge
import com.tips.app.state.ExternalLaunchAction
import com.tips.app.state.TipsStateHolder
import com.tips.app.ui.TipsApp
import com.tips.app.widget.TipsQuickWidgetProvider
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var stateHolder: TipsStateHolder
    private var pendingFolderCallback: ((String?) -> Unit)? = null

    private val openTreeLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri: Uri? ->
        val callback = pendingFolderCallback
        pendingFolderCallback = null
        if (uri == null) {
            callback?.invoke(null)
            return@registerForActivityResult
        }
        val resolved = resolveTreeUriToPath(uri)
        if (resolved == null) {
            Toast.makeText(
                this,
                "暂不支持外置 SD 卡目录，请选择手机内部存储中的文件夹。",
                Toast.LENGTH_LONG,
            ).show()
        }
        callback?.invoke(resolved)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Attach context BEFORE instantiating TipsStateHolder so SharedPreferences are loaded synchronously.
        PlatformBridge.attachActivity(this) { callback ->
            pendingFolderCallback = callback
            openTreeLauncher.launch(null)
        }
        stateHolder = TipsStateHolder()
        stateHolder.initialize()
        handleWidgetIntent(intent)
        applyImmersiveSystemBars(stateHolder.isDarkTheme)

        setContent {
            LaunchedEffect(stateHolder.isDarkTheme) {
                applyImmersiveSystemBars(stateHolder.isDarkTheme)
            }
            TipsApp(stateHolder)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null || !::stateHolder.isInitialized) return
        when (intent.getStringExtra(TipsQuickWidgetProvider.EXTRA_WIDGET_ACTION)) {
            TipsQuickWidgetProvider.ACTION_NEW_NOTE -> {
                intent.removeExtra(TipsQuickWidgetProvider.EXTRA_WIDGET_ACTION)
                stateHolder.dispatchExternalAction(ExternalLaunchAction.NEW_NOTE)
            }
            TipsQuickWidgetProvider.ACTION_OPEN_DRAWER -> {
                intent.removeExtra(TipsQuickWidgetProvider.EXTRA_WIDGET_ACTION)
                stateHolder.dispatchExternalAction(ExternalLaunchAction.OPEN_DRAWER)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun applyImmersiveSystemBars(isDark: Boolean) {
        val style = if (isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
    }

    override fun onPause() {
        super.onPause()
        if (::stateHolder.isInitialized) {
            stateHolder.saveCurrentNote()
        }
    }

    private fun resolveTreeUriToPath(uri: Uri): String? {
        return try {
            val docId = DocumentsContract.getTreeDocumentId(uri)
            val split = docId.split(':')
            val type = split.getOrNull(0)
            val rel = split.getOrNull(1).orEmpty()
            if (type.equals("primary", ignoreCase = true)) {
                val base = Environment.getExternalStorageDirectory()
                if (rel.isEmpty()) base.absolutePath else File(base, rel).absolutePath
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
