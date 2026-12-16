package com.hui.os.preview

import androidx.compose.ui.unit.DpSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.hui.apps.CalculatorPreferences
import com.hui.apps.CallLogPreferences
import com.hui.apps.ClockPreferences
import com.hui.apps.ContactsPreferences
import com.hui.apps.FilesPreferences
import com.hui.apps.MessagesPreferences
import com.hui.apps.CameraPreferences
import com.hui.apps.PhotosPreferences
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
        runCatching { ClockPreferences.load(File("local-data/clock.properties"), it.apps) }.onFailure { failure ->
            System.err.println("Could not load clock preferences: ${failure.message}")
        }
        runCatching { CalculatorPreferences.load(File("local-data/calculator.properties"), it.apps.calculator) }.onFailure { failure ->
            System.err.println("Could not load calculator preferences: ${failure.message}")
        }
        runCatching { CallLogPreferences.load(File("local-data/calllog.properties"), it.apps) }.onFailure { failure ->
            System.err.println("Could not load call log preferences: ${failure.message}")
        }
        runCatching { ContactsPreferences.load(File("local-data/contacts.properties"), it.apps) }.onFailure { failure ->
            System.err.println("Could not load contacts preferences: ${failure.message}")
        }
        runCatching { MessagesPreferences.load(File("local-data/messages.properties"), it.apps) }.onFailure { failure ->
            System.err.println("Could not load messages preferences: ${failure.message}")
        }
        runCatching { FilesPreferences.load(File("local-data/files.properties"), it.apps) }.onFailure { failure ->
            System.err.println("Could not load files preferences: ${failure.message}")
        }
        runCatching { PhotosPreferences.load(File("local-data/photos.properties"), it.apps) }.onFailure { failure ->
            System.err.println("Could not load photos preferences: ${failure.message}")
        }
        runCatching { CameraPreferences.load(File("local-data/camera.properties"), it.apps) }.onFailure { failure ->
            System.err.println("Could not load camera preferences: ${failure.message}")
        }
    } }
    LaunchedEffect(phone) {
        snapshotFlow { SystemPreferences.snapshot(phone.system) }.collect { preferences -> withContext(Dispatchers.IO) {
            runCatching { SystemPreferences.save(File("local-data/system.properties"), preferences) }.onFailure {
                System.err.println("Could not save system preferences: ${it.message}")
            }
        } }
    }
    LaunchedEffect(phone) {
        snapshotFlow { ClockPreferences.snapshot(phone.apps) }.collect { preferences -> withContext(Dispatchers.IO) {
            runCatching { ClockPreferences.save(File("local-data/clock.properties"), preferences) }.onFailure {
                System.err.println("Could not save clock preferences: ${it.message}")
            }
        } }
    }
    LaunchedEffect(phone) {
        snapshotFlow { CalculatorPreferences.snapshot(phone.apps.calculator) }.collect { preferences -> withContext(Dispatchers.IO) {
            runCatching { CalculatorPreferences.save(File("local-data/calculator.properties"), preferences) }.onFailure {
                System.err.println("Could not save calculator preferences: ${it.message}")
            }
        } }
    }
    LaunchedEffect(phone) {
        snapshotFlow { CallLogPreferences.snapshot(phone.apps) }.collect { preferences -> withContext(Dispatchers.IO) {
            runCatching { CallLogPreferences.save(File("local-data/calllog.properties"), preferences) }.onFailure {
                System.err.println("Could not save call log preferences: ${it.message}")
            }
        } }
    }
    LaunchedEffect(phone) {
        snapshotFlow { ContactsPreferences.snapshot(phone.apps) }.collect { preferences -> withContext(Dispatchers.IO) {
            runCatching { ContactsPreferences.save(File("local-data/contacts.properties"), preferences) }.onFailure {
                System.err.println("Could not save contacts preferences: ${it.message}")
            }
        } }
    }
    LaunchedEffect(phone) {
        snapshotFlow { MessagesPreferences.snapshot(phone.apps) }.collect { preferences -> withContext(Dispatchers.IO) {
            runCatching { MessagesPreferences.save(File("local-data/messages.properties"), preferences) }.onFailure {
                System.err.println("Could not save messages preferences: ${it.message}")
            }
        } }
    }
    LaunchedEffect(phone) {
        snapshotFlow { FilesPreferences.snapshot(phone.apps) }.collect { preferences -> withContext(Dispatchers.IO) {
            runCatching { FilesPreferences.save(File("local-data/files.properties"), preferences) }.onFailure {
                System.err.println("Could not save files preferences: ${it.message}")
            }
        } }
    }
    LaunchedEffect(phone) {
        snapshotFlow { PhotosPreferences.snapshot(phone.apps) }.collect { preferences -> withContext(Dispatchers.IO) {
            runCatching { PhotosPreferences.save(File("local-data/photos.properties"), preferences) }.onFailure {
                System.err.println("Could not save photos preferences: ${it.message}")
            }
        } }
    }
    LaunchedEffect(phone) {
        snapshotFlow { CameraPreferences.snapshot(phone.apps) }.collect { preferences -> withContext(Dispatchers.IO) {
            runCatching { CameraPreferences.save(File("local-data/camera.properties"), preferences) }.onFailure {
                System.err.println("Could not save camera preferences: ${it.message}")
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
        title = "Aurora",
        state = rememberWindowState(size = DpSize(440.dp, 940.dp)),
    ) {
        LaunchedEffect(Unit) { window.minimumSize = java.awt.Dimension(300, 320) }
        HuiPhoneRoot(config = UiConfiguration.Pixel10Primary, state = phone)
    }
}
