package com.madlauncher

import android.app.ActivityManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.ui.settings.SettingsOverlay
import com.madlauncher.ui.settings.SettingsRoute
import com.madlauncher.ui.theme.MadLauncherTheme
import java.io.File

/** Launcher settings as its own task so it shows in Recents. */
class LauncherSettingsActivity : ComponentActivity() {
    private var vm: LauncherViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val label = getString(R.string.action_box_kind_launcher_settings)
        title = label
        @Suppress("DEPRECATION")
        setTaskDescription(ActivityManager.TaskDescription(label))
        setContent {
            val model: LauncherViewModel = viewModel(viewModelStoreOwner = application as MadApp)
            vm = model
            var armed by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                model.hostLauncherSettings()
                armed = true
            }
            LaunchedEffect(model.settingsRoute, armed) {
                if (armed && model.settingsRoute == null) finish()
            }
            val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                uri?.let { picked ->
                    runCatching {
                        val name = "font_${System.currentTimeMillis()}.ttf"
                        val out = File(model.getApplication<android.app.Application>().filesDir, name)
                        contentResolver.openInputStream(picked)?.use { input ->
                            out.outputStream().use { output -> input.copyTo(output) }
                        }
                        model.setCustomFont(out.absolutePath)
                    }
                }
            }
            MadLauncherTheme(
                appearance = model.displayAppearance,
                refreshKey = model.appearanceEpoch,
                wallpaperPalette = model.wallpaperPalette,
            ) {
                SettingsOverlay(
                    vm = model,
                    onPickFont = { fontPicker.launch(arrayOf("font/*", "application/octet-stream")) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The settings tree is recreated when appearance changes, so a Compose
        // observer would see that rebuild as a return from Accessibility.
        vm?.onNavShortcutA11yResume(this)
    }

    override fun onDestroy() {
        if (isFinishing) vm?.closeSettings()
        super.onDestroy()
    }
}
