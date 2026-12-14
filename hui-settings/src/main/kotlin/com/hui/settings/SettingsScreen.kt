package com.hui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hui.systemui.*
import com.hui.tokens.components.HuiWavyLinearProgress
import com.hui.tokens.dimen.SpaSettingsDimens
import com.hui.tokens.type.HuiSymbol
import kotlin.math.roundToInt

data class SettingsCategory(val id: String, val title: String, val subtitle: String, val symbol: String)
object SettingsCategories {
    val all = listOf(
        SettingsCategory("network", "Network & internet", "Wi-Fi, mobile, data usage, hotspot", "wifi"),
        SettingsCategory("devices", "Connected devices", "Bluetooth, pairing", "devices"),
        SettingsCategory("apps", "Apps", "Default apps, permissions", "apps"),
        SettingsCategory("notifications", "Notifications", "Conversations, notification settings", "notifications"),
        SettingsCategory("battery", "Battery", "Usage, Battery Saver", "battery_full"),
        SettingsCategory("storage", "Storage", "Device space", "storage"),
        SettingsCategory("sound", "Sound & vibration", "Volume, Do Not Disturb", "volume_up"),
        SettingsCategory("display", "Display", "Brightness, dark theme, rotation", "brightness_6"),
        SettingsCategory("wallpaper", "Wallpaper & style", "Colors, grid, themed icons", "palette"),
        SettingsCategory("accessibility", "Accessibility", "Display, motion, navigation", "accessibility_new"),
        SettingsCategory("security", "Security & privacy", "Screen lock, privacy", "shield"),
        SettingsCategory("location", "Location", "Location access", "location_on"),
        SettingsCategory("passwords", "Passwords & accounts", "Local preview accounts", "key"),
        SettingsCategory("system", "System", "Languages, gestures, developer options", "settings_system_daydream"),
        SettingsCategory("about", "About phone", "Pixel 10 preview", "phone_android"),
    )
}

class SettingsState {
    val stack = mutableStateListOf<String>()
    var query by mutableStateOf("")
    val page get() = stack.lastOrNull() ?: "home"
    fun open(id: String) { stack.add(id); query = "" }
    fun back(): Boolean = if (stack.isNotEmpty()) { stack.removeAt(stack.lastIndex); true } else if (query.isNotEmpty()) { query = ""; true } else false
}

@Composable
fun SettingsScreen(state: SettingsState, system: SystemUiState, onBack: () -> Unit, onWallpaper: () -> Unit, embedded: Boolean = false) {
    val page = state.page
    val title = SettingsCategories.all.firstOrNull { it.id == page }?.title ?: when (page) {
        "home" -> "Settings"; "developer" -> "Developer options"; "navigation" -> "Navigation mode"; else -> "Settings"
    }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(top = if (embedded) 0.dp else 40.dp, bottom = if (embedded) 0.dp else 36.dp)) {
            if (page != "home") Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (!state.back()) onBack() }) { HuiSymbol("arrow_back") }
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (page == "home") {
                    Text("Settings", Modifier.padding(start = 24.dp, top = 24.dp, bottom = 24.dp), style = MaterialTheme.typography.displaySmall)
                    OutlinedTextField(state.query, { state.query = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        singleLine = true, leadingIcon = { HuiSymbol("search") }, placeholder = { Text("Search settings") })
                    Spacer(Modifier.height(16.dp))
                    val results = SettingsCategories.all.filter { (it.title + " " + it.subtitle).contains(state.query, ignoreCase = true) }
                    if (results.isEmpty()) Text("No settings found", Modifier.padding(24.dp))
                    results.forEach { category -> PreferenceRow(category.title, category.subtitle, category.symbol) {
                        if (category.id == "wallpaper") onWallpaper() else state.open(category.id)
                    } }
                } else when (page) {
                    "network" -> {
                        SettingGroup("Connectivity") {
                            SystemToggle("Airplane mode", system.airplane) { system.airplane = it }
                            SystemToggle("Wi-Fi", system.wifi) { system.wifi = it }
                            if (system.wifi) PreferenceRow("Home Wi-Fi", "Connected · Local preview network", "wifi") { system.detailTile = "internet" }
                            SystemToggle("Mobile data", system.mobileData && !system.airplane, enabled = !system.airplane) { system.mobileData = it }
                            SystemToggle("Hotspot", system.hotspot) { system.hotspot = it }
                        }
                    }
                    "devices" -> SettingGroup("Connection preferences") {
                        SystemToggle("Use Bluetooth", system.bluetooth) { system.bluetooth = it }
                        Text(if (system.bluetooth) "Preview headphones · Available to pair" else "Turn on Bluetooth to see available preview devices", Modifier.padding(vertical = 20.dp))
                    }
                    "apps" -> {
                        listOf("Camera", "Clock", "Contacts", "Files", "Messages", "Phone", "Settings").forEach {
                            PreferenceRow(it, "Installed in the preview", "apps") { system.toast = "$it is a local preview app" }
                        }
                    }
                    "notifications" -> SettingGroup("Notification controls") {
                        SystemToggle("Do Not Disturb", system.dnd) { system.dnd = it }
                        SystemToggle("Show sensitive content on lock screen", system.showNotificationContent) { system.showNotificationContent = it }
                        PreferenceRow("Notification history", "${system.notifications.size} current notifications", "history") { system.openShade(ShadePanel.NOTIFICATIONS) }
                    }
                    "battery" -> SettingGroup("${system.batteryPercent}% battery") {
                        LinearProgressIndicator(progress = { system.batteryPercent / 100f }, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
                        SystemToggle("Battery Saver", system.batterySaver) { system.batterySaver = it }
                        SystemToggle("Simulate charging", system.charging) { system.charging = it }
                        Text("Battery values are simulated for the desktop preview", style = MaterialTheme.typography.bodySmall)
                    }
                    "storage" -> SettingGroup("64 GB total · Preview data") {
                        Text("18 GB used", style = MaterialTheme.typography.headlineMedium)
                        HuiWavyLinearProgress(progress = { .28125f }, modifier = Modifier.fillMaxWidth().padding(vertical = SpaSettingsDimens.PaddingExtraLarge))
                        listOf("Apps" to "6.2 GB", "Images" to "1.8 GB", "System" to "10 GB").forEach { (label, value) -> PreferenceRow(label, value, "folder") {} }
                    }
                    "sound" -> SettingGroup("Volume") {
                        LabeledSlider("Media", system.mediaVolume) { system.mediaVolume = it }
                        LabeledSlider("Ring", system.ringVolume) { system.ringVolume = it }
                        LabeledSlider("Alarm", system.alarmVolume) { system.alarmVolume = it }
                        SystemToggle("Do Not Disturb", system.dnd) { system.dnd = it }
                        Choice("Ringer mode", listOf("Ring", "Vibrate", "Silent"), system.ringerMode) { system.ringerMode = it }
                    }
                    "display" -> SettingGroup("Appearance") {
                        BrightnessControl(system)
                        SystemToggle("Adaptive brightness", system.adaptiveBrightness) { system.adaptiveBrightness = it }
                        SystemToggle("Dark theme", system.darkTheme) { system.darkTheme = it }
                        SystemToggle("Auto-rotate screen", system.autoRotate) { system.autoRotate = it }
                        SystemToggle("Always-on display", system.alwaysOn) { system.alwaysOn = it }
                        Choice("Lock screen clock", listOf("Stacked", "Wide"), if (system.clockStyle == 0) "Stacked" else "Wide") { system.clockStyle = if (it == "Stacked") 0 else 1 }
                        PreferenceRow("Display size and text", "Font scale, display scale", "format_size") { state.open("accessibility") }
                    }
                    "accessibility" -> SettingGroup("Display and interaction") {
                        Text("Font size: ${system.fontScale}×", style = MaterialTheme.typography.titleMedium)
                        Slider(system.fontScale, { system.fontScale = (it * 10).roundToInt() / 10f }, valueRange = 1f..2f, steps = 9)
                        Text("Display size: ${system.displayScale}×", style = MaterialTheme.typography.titleMedium)
                        Slider(system.displayScale, { system.displayScale = (it * 20).roundToInt() / 20f }, valueRange = .85f..1.25f, steps = 7)
                        SystemToggle("Remove animations", system.removeAnimations) { system.removeAnimations = it }
                        SystemToggle("High contrast text", system.highContrast) { system.highContrast = it }
                        SystemToggle("Force right-to-left layout", system.rtl) { system.rtl = it }
                        PreferenceRow("Navigation mode", if (system.gestureNavigation) "Gesture navigation" else "3-button navigation", "swipe") { state.open("navigation") }
                    }
                    "security" -> SettingGroup("Screen lock") {
                        Text("Preview credentials: PIN 1234, password android, pattern 1–2–3–6–9. These protect only this simulated screen.", style = MaterialTheme.typography.bodyMedium)
                        SecurityMode.entries.forEach { mode -> Row(Modifier.fillMaxWidth().clickable { system.securityMode = mode }.heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(system.securityMode == mode, { system.securityMode = mode })
                            Text(mode.name.lowercase().replaceFirstChar { it.uppercase() })
                        } }
                        Button(onClick = { system.lock() }) { Text("Lock now") }
                    }
                    "location" -> SettingGroup("Location access") {
                        SystemToggle("Use location", system.location) { system.location = it }
                        Text("Preview location: Ho Chi Minh City. Desktop location is never queried.", Modifier.padding(vertical = 16.dp))
                    }
                    "passwords" -> SettingGroup("Accounts") { Text("No accounts added to this preview. Account sign-in is not connected.") }
                    "system" -> {
                        PreferenceRow("Languages", "English (United States)", "language") { system.toast = "Preview locale: en-US" }
                        PreferenceRow("Gestures", "Navigation mode", "swipe") { state.open("navigation") }
                        if (system.developerOptions) PreferenceRow("Developer options", "Animation scales, diagnostics", "developer_mode") { state.open("developer") }
                        PreferenceRow("Lock screen", "Screen lock settings", "lock") { state.open("security") }
                    }
                    "navigation" -> SettingGroup("System navigation") {
                        SystemToggle("Gesture navigation", system.gestureNavigation) { system.gestureNavigation = it }
                        Text(if (system.gestureNavigation) "Swipe up for Home. Hold the pill for Overview. Swipe horizontally along the pill to switch apps. Swipe from an edge to go back." else "Back, Home and Overview buttons appear along the bottom.", Modifier.padding(vertical = 16.dp))
                    }
                    "about" -> {
                        PreferenceRow("Device name", "Pixel 10 (hatOS preview)", "phone_android") {}
                        PreferenceRow("Android version", "17 QPR2 target · SDK 37.2", "android") {}
                        PreferenceRow("Build number", "CP4A.261205.010 · Tap seven times for developer options", "code") { system.tapBuild() }
                        PreferenceRow("Port status", "See PROGRESS.md and FIDELITY.md in the project", "info") {}
                    }
                    "developer" -> SettingGroup("Developer options") {
                        SystemToggle("USB debugging", system.usbDebugging) { system.usbDebugging = it }
                        SystemToggle("Show layout bounds", system.layoutBounds) { system.layoutBounds = it }
                        SystemToggle("Pointer location", system.pointerLocation) { system.pointerLocation = it }
                        Text("Animator duration scale", style = MaterialTheme.typography.titleMedium)
                        listOf(0f, .5f, 1f, 1.5f, 2f, 5f).forEach { scale -> Row(Modifier.fillMaxWidth().clickable { system.animationScale = scale }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(system.animationScale == scale, { system.animationScale = scale }); Text(if (scale == 0f) "Animation off" else "$scale×")
                        } }
                        Choice("USB configuration", listOf("No data transfer", "File transfer", "USB tethering"), system.usbMode) { system.usbMode = it }
                        Text("Running services · 2.4 GB of 12 GB used (sample)", Modifier.padding(vertical = 16.dp))
                        HuiWavyLinearProgress(progress = { .2f }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = SpaSettingsDimens.PaddingExtraLarge, vertical = SpaSettingsDimens.PaddingLarge)) {
        Text(title, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(SpaSettingsDimens.PaddingLarge)); content()
    }
}

@Composable
fun PreferenceRow(title: String, subtitle: String, symbol: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = SpaSettingsDimens.PreferenceMinHeight).clickable(onClick = onClick).padding(horizontal = SpaSettingsDimens.PaddingExtraLarge, vertical = SpaSettingsDimens.PaddingLarge), verticalAlignment = Alignment.CenterVertically) {
        HuiSymbol(symbol, size = SpaSettingsDimens.ItemIconSize, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f).padding(start = SpaSettingsDimens.PaddingExtraLarge)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LabeledSlider(title: String, value: Float, change: (Float) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    Slider(value, change, modifier = Modifier.semantics { contentDescription = "$title volume" })
}

@Composable
private fun Choice(title: String, options: List<String>, selected: String, onChange: (String) -> Unit) {
    Text(title, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
    options.forEach { option -> Row(Modifier.fillMaxWidth().clickable { onChange(option) }, verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected == option, { onChange(option) }); Text(option)
    } }
}
