package com.tips.app.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import java.io.File
import java.lang.ref.WeakReference

actual object PlatformBridge {
    private var appContext: Context? = null
    private var activityRef: WeakReference<ComponentActivity>? = null
    private var folderPickerLauncher: ((onResult: (String?) -> Unit) -> Unit)? = null

    fun attachActivity(
        activity: ComponentActivity,
        launchFolderPicker: (onResult: (String?) -> Unit) -> Unit,
    ) {
        appContext = activity.applicationContext
        activityRef = WeakReference(activity)
        folderPickerLauncher = launchFolderPicker
    }

    actual val isAndroid: Boolean = true

    actual fun defaultSampleVaultRoot(): File {
        val ctx = appContext
        val base = ctx?.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: ctx?.filesDir
            ?: File("/data/local/tmp")
        return File(base, "TipsVault")
    }

    actual fun pickFolder(onResult: (String?) -> Unit) {
        val activity = activityRef?.get()
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            !Environment.isExternalStorageManager()
        ) {
            Toast.makeText(
                activity,
                "请先授予「所有文件访问权限」，返回后再点击打开仓库。",
                Toast.LENGTH_LONG,
            ).show()
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${activity.packageName}"),
                )
                activity.startActivity(intent)
            } catch (_: Exception) {
                try {
                    activity.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                } catch (_: Exception) {
                    // Ignore if settings cannot open.
                }
            }
            onResult(null)
            return
        }
        val launcher = folderPickerLauncher
        if (launcher != null) {
            launcher(onResult)
        } else {
            onResult(null)
        }
    }

    actual fun setLandscapePreview(enabled: Boolean) {
        val activity = activityRef?.get() ?: return
        activity.runOnUiThread {
            activity.requestedOrientation = if (enabled) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    actual fun openExternalUrl(url: String) {
        val ctx = activityRef?.get() ?: appContext ?: return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
        } catch (_: Exception) {
            // Ignore unresolvable external URLs.
        }
    }

    actual fun decodeImageBitmap(file: File): ImageBitmap? = runCatching {
        if (!file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / sample > 2560) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
    }.getOrNull()

    actual fun loadPref(key: String, defaultValue: String): String {
        val ctx = appContext ?: return defaultValue
        return ctx.getSharedPreferences("tips_prefs", Context.MODE_PRIVATE)
            .getString(key, defaultValue) ?: defaultValue
    }

    actual fun savePref(key: String, value: String) {
        val ctx = appContext ?: return
        ctx.getSharedPreferences("tips_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString(key, value)
            .apply()
    }

    actual fun copyToClipboard(text: String) {
        runCatching {
            val ctx = activityRef?.get() ?: appContext ?: return
            val manager = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            manager.setPrimaryClip(ClipData.newPlainText("tips", text))
        }
    }

    actual fun readFromClipboard(): String? = runCatching {
        val ctx = activityRef?.get() ?: appContext ?: return null
        val manager = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        manager.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
    }.getOrNull()
}

@Suppress("DEPRECATION")
@Composable
actual fun FullScreenImmersiveDialog(
    onDismissRequest: () -> Unit,
    lightSystemBarIcons: Boolean,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        SideEffect {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
            dialogWindow.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            dialogWindow.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            dialogWindow.setDimAmount(0f)
            dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            dialogWindow.statusBarColor = AndroidColor.TRANSPARENT
            dialogWindow.navigationBarColor = AndroidColor.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                dialogWindow.attributes = dialogWindow.attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                dialogWindow.isStatusBarContrastEnforced = false
                dialogWindow.isNavigationBarContrastEnforced = false
            }
            val controller = WindowCompat.getInsetsController(dialogWindow, dialogWindow.decorView)
            controller.isAppearanceLightStatusBars = !lightSystemBarIcons
            controller.isAppearanceLightNavigationBars = !lightSystemBarIcons
        }
        content()
    }
}

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(enabled = enabled, onBack = onBack)
}
