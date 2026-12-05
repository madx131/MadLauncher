package com.madlauncher

import android.app.ActivityManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.ui.IconMakerSheet
import com.madlauncher.ui.theme.MadLauncherTheme

/** Shortcut maker as its own task so it shows in Recents, like launcher settings. */
class ShortcutMakerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val label = getString(R.string.icon_maker_title)
        title = label
        @Suppress("DEPRECATION")
        setTaskDescription(ActivityManager.TaskDescription(label))
        setContent {
            val model: LauncherViewModel = viewModel(viewModelStoreOwner = application as MadApp)
            var armed by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                model.hostShortcutMaker()
                armed = true
            }
            LaunchedEffect(model.iconMakerOpen, armed) {
                if (armed && !model.iconMakerOpen) finish()
            }
            MadLauncherTheme(
                appearance = model.displayAppearance,
                refreshKey = model.appearanceEpoch,
                wallpaperPalette = model.wallpaperPalette,
            ) {
                IconMakerSheet(model, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
