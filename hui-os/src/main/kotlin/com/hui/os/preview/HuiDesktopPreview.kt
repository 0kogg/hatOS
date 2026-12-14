package com.hui.os.preview

import androidx.compose.ui.unit.DpSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.hui.os.ui.HuiPhoneRoot
import com.hui.os.ui.PhoneState
import com.hui.systemui.SystemPreferences
import com.hui.launcher.LauncherState
import com.hui.launcher.LauncherPreferences
import com.hui.launcher.LauncherPreferencesStore
import com.hui.tokens.dimen.UiConfiguration
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun main() = application {
    val preferencesFile = remember { File("local-data/launcher.properties") }
    val launcherState = remember {
        runCatching { LauncherPreferencesStore.load(preferencesFile) }.getOrElse {
            System.err.println("Could not load launcher preferences: ${it.message}")
            LauncherState()
        }
    }
    val phone = remember { PhoneState(launcherState).also {
        runCatching { SystemPreferences.load(File("local-data/system.properties"), it.system) }.onFailure { failure ->
            System.err.println("Could not load system preferences: ${failure.message}")
        }
    } }
    LaunchedEffect(phone) {
        snapshotFlow { SystemPreferences.snapshot(phone.system) }.collect { preferences -> withContext(Dispatchers.IO) {
            runCatching { SystemPreferences.save(File("local-data/system.properties"), preferences) }.onFailure {
                System.err.println("Could not save system preferences: ${it.message}")
            }
        } }
    }
    LaunchedEffect(launcherState) {
        snapshotFlow { LauncherPreferences.from(launcherState) }.collect { preferences ->
            withContext(Dispatchers.IO) {
                runCatching { LauncherPreferencesStore.save(preferencesFile, preferences) }.onFailure {
                    System.err.println("Could not save launcher preferences: ${it.message}")
                }
            }
        }
    }
    Window(
        onCloseRequest = ::exitApplication,
        title = "HUI OS · Android 17 QPR2 (Pixel 10)",
        state = rememberWindowState(size = DpSize(440.dp, 940.dp)),
    ) {
        LaunchedEffect(Unit) { window.minimumSize = java.awt.Dimension(300, 320) }
        HuiPhoneRoot(config = UiConfiguration.Pixel10Primary, state = phone)
    }
}
