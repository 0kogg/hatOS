/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Modified for hatOS: Compose port of the pinned AOSP Android 17 QPR2
 * Settings app (packages/apps/Settings @ b4105a769c098f3a9e80f4f97487cde1118c9ffd,
 * frameworks/base SettingsLib @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451).
 * Layout values live in com.hui.settings.tokens.SettingsTokens; strings cited
 * inline are from packages/apps/Settings res/values/strings.xml at that revision.
 * Hardware-backed pages (network scan, SIM, accounts) show clearly labeled
 * local preview data per the hatOS service boundary.
 */
package com.hui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.launcher.LauncherApps
import com.hui.settings.tokens.SettingsCorner
import com.hui.settings.tokens.SettingsDimens
import com.hui.settings.tokens.SettingsPalette
import com.hui.systemui.BrightnessControl
import com.hui.systemui.SecurityMode
import com.hui.systemui.SystemUiState
import com.hui.tokens.components.HuiWavyLinearProgress
import com.hui.tokens.type.HuiSymbol
import kotlin.math.roundToInt

data class SettingsCategory(
    val id: String, val title: String, val subtitle: String, val symbol: String,
    val bucket: SettingsPalette.Bucket = SettingsPalette.Bucket.System,
)

/** Homepage order from `top_level_settings_expressive.xml` (AOSP baseline; Pixel overlay pending). */
object SettingsCategories {
    val all = listOf(
        SettingsCategory("network", "Network & internet", "", "wifi", SettingsPalette.Bucket.Network),
        SettingsCategory("devices", "Connected devices", "", "devices", SettingsPalette.Bucket.ConnectedDevice),
        SettingsCategory("apps", "Apps", "", "apps", SettingsPalette.Bucket.Apps),
        SettingsCategory("notifications", "Notifications", "", "notifications", SettingsPalette.Bucket.Notifications),
        SettingsCategory("sound", "Sound & vibration", "", "volume_up", SettingsPalette.Bucket.Sound),
        SettingsCategory("modes", "Modes", "", "do_not_disturb_on", SettingsPalette.Bucket.Modes),
        SettingsCategory("hubMode", "Communal", "", "hub", SettingsPalette.Bucket.HubMode),
        SettingsCategory("display", "Display", "", "brightness_6", SettingsPalette.Bucket.Display),
        // AOSP `wallpaper_settings_title` = "Wallpaper"; Pixel overlay calls it "Wallpaper & style".
        SettingsCategory("wallpaper", "Wallpaper", "", "palette", SettingsPalette.Bucket.Wallpaper),
        SettingsCategory("storage", "Storage", "", "storage", SettingsPalette.Bucket.Storage),
        SettingsCategory("battery", "Battery", "", "battery_full", SettingsPalette.Bucket.Battery),
        SettingsCategory("system", "System", "", "settings_system_daydream", SettingsPalette.Bucket.System),
        SettingsCategory("about", "About phone", "", "phone_android", SettingsPalette.Bucket.About),
        SettingsCategory("safety", "Security & privacy", "", "shield", SettingsPalette.Bucket.Safety),
        SettingsCategory("security", "Security", "", "shield", SettingsPalette.Bucket.Security),
        SettingsCategory("privacy", "Privacy", "", "privacy_tip", SettingsPalette.Bucket.Privacy),
        SettingsCategory("location", "Location", "", "location_on", SettingsPalette.Bucket.Location),
        SettingsCategory("passwords", "Passwords & accounts", "", "key", SettingsPalette.Bucket.Accounts),
        SettingsCategory("accountsBackup", "Accounts and backup", "", "cloud_sync", SettingsPalette.Bucket.Accounts),
        SettingsCategory("supervision", "Supervision", "", "shield", SettingsPalette.Bucket.PersonalContext),
        SettingsCategory("personalContext", "Personal context", "", "person", SettingsPalette.Bucket.PersonalContext),
        SettingsCategory("emergency", "Emergency", "", "emergency", SettingsPalette.Bucket.Emergency),
        SettingsCategory("accessibility", "Accessibility", "", "accessibility_new", SettingsPalette.Bucket.Accessibility),
        SettingsCategory("support", "Support", "", "support_agent", SettingsPalette.Bucket.Support),
    )
    fun byId(id: String): SettingsCategory? = all.firstOrNull { it.id == id }
}

/** Homepage groups in `top_level_settings_expressive.xml` category order. */
private val homepageGroups = listOf(
    listOf("network", "devices"),
    listOf("apps", "notifications", "sound", "modes", "hubMode", "display", "wallpaper"),
    listOf("storage", "battery", "system", "about"),
    listOf("safety", "security", "privacy", "location", "passwords", "accountsBackup", "supervision", "personalContext", "emergency"),
    listOf("accessibility", "support"),
)

data class SearchEntry(val title: String, val keywords: String, val page: String, val highlightKey: String?, val symbol: String, val bucket: SettingsPalette.Bucket)

private val searchIndex: List<SearchEntry> = buildList {
    SettingsCategories.all.forEach { c -> add(SearchEntry(c.title, c.subtitle, c.id, null, c.symbol, c.bucket)) }
    fun e(title: String, keywords: String, page: String, key: String?, symbol: String, bucket: SettingsPalette.Bucket) =
        add(SearchEntry(title, keywords, page, key, symbol, bucket))
    e("Wi-Fi", "wifi wireless network", "network", "wifi", "wifi", SettingsPalette.Bucket.Network)
    e("Airplane mode", "flight airplane", "network", "airplane", "airplanemode_active", SettingsPalette.Bucket.Network)
    e("Mobile data", "cellular mobile data plan", "network", "mobile", "signal_cellular_alt", SettingsPalette.Bucket.Network)
    e("Hotspot", "tethering hotspot portable", "network", "hotspot", "wifi", SettingsPalette.Bucket.Network)
    e("Bluetooth", "bluetooth pairing devices", "devices", "bluetooth", "bluetooth", SettingsPalette.Bucket.ConnectedDevice)
    e("Dark theme", "dark mode theme night", "display", "dark", "dark_mode", SettingsPalette.Bucket.Display)
    e("Adaptive brightness", "brightness automatic", "display", "adaptive", "brightness_6", SettingsPalette.Bucket.Display)
    e("Brightness level", "brightness level slider screen brightness", "brightnessLevel", null, "brightness_6", SettingsPalette.Bucket.Display)
    e("Auto-rotate screen", "rotation rotate orientation", "display", "rotate", "screen_rotation", SettingsPalette.Bucket.Display)
    e("Display size and text", "font size display size text", "displaySizeText", null, "format_size", SettingsPalette.Bucket.Display)
    e("Font size", "font text size letters", "displaySizeText", "font", "text_fields", SettingsPalette.Bucket.Display)
    e("Display size", "display size zoom screen size", "displaySizeText", "size", "fullscreen", SettingsPalette.Bucket.Display)
    e("Battery Saver", "battery saver power save", "battery", "saver", "battery_saver", SettingsPalette.Bucket.Battery)
    e("Do Not Disturb", "dnd do not disturb silence", "sound", "dnd", "do_not_disturb_on", SettingsPalette.Bucket.Sound)
    e("Notification history", "notification history previous notifications", "notificationHistory", null, "history", SettingsPalette.Bucket.Notifications)
    e("Screen lock", "screen lock pin pattern password security", "security", "lock", "lock", SettingsPalette.Bucket.Security)
    e("Developer options", "developer options usb debugging", "developer", null, "developer_mode", SettingsPalette.Bucket.System)
    e("Build number", "build number developer", "about", "build", "code", SettingsPalette.Bucket.About)
    e("Running services", "running services memory processes", "runningServices", null, "memory", SettingsPalette.Bucket.System)
    e("USB debugging", "usb debugging developer", "developer", "usb", "usb", SettingsPalette.Bucket.System)
    e("Animation scale", "window transition animator duration scale animation", "developer", "animator", "animation", SettingsPalette.Bucket.System)
    e("Navigation mode", "gesture navigation buttons swipe", "navigation", "gesture", "swipe", SettingsPalette.Bucket.System)
    e("Remove animations", "remove animations motion accessibility", "colorMotion", "removeAnim", "animation", SettingsPalette.Bucket.Accessibility)
    e("High contrast text", "high contrast text accessibility", "colorMotion", "contrast", "contrast", SettingsPalette.Bucket.Accessibility)
    e("Location", "location access permission gps", "location", "use", "location_on", SettingsPalette.Bucket.Location)
    e("Brightness", "brightness screen light", "display", "brightness", "brightness_6", SettingsPalette.Bucket.Display)
    e("Default apps", "default apps browser phone messages camera defaults", "defaultApps", null, "apps", SettingsPalette.Bucket.Apps)
    e("Permission manager", "permission manager permissions privacy", "permissionManager", null, "privacy_tip", SettingsPalette.Bucket.Apps)
    e("Special app access", "special access usage battery optimization", "specialAccess", null, "apps", SettingsPalette.Bucket.Apps)
    e("App info", "app info force stop storage permissions version", "apps", null, "apps", SettingsPalette.Bucket.Apps)
    e("All apps", "all apps list applications manage apps", "allApps", null, "apps", SettingsPalette.Bucket.Apps)
    e("Contacts storage", "contacts storage save contacts account sync", "contactsStorage", null, "person", SettingsPalette.Bucket.Apps)
    e("Unused apps", "unused apps hibernate inactive apps", "unusedApps", null, "hourglass_empty", SettingsPalette.Bucket.Apps)
    e("App battery usage", "app battery usage battery per app", "appBatteryUsage", null, "battery_full", SettingsPalette.Bucket.Apps)
    e("Cloned Apps", "cloned apps clone duplicate apps", "clonedApps", null, "content_copy", SettingsPalette.Bucket.Apps)
    e("Aspect ratio", "aspect ratio fullscreen app size fit display", "aspectRatio", null, "aspect_ratio", SettingsPalette.Bucket.Apps)
    e("Modes", "modes do not disturb schedules zen", "modes", null, "do_not_disturb_on", SettingsPalette.Bucket.Modes)
    e("Privacy", "privacy permissions dashboard", "privacy", null, "privacy_tip", SettingsPalette.Bucket.Privacy)
    e("Security & privacy", "safety center security privacy lock", "safety", null, "shield", SettingsPalette.Bucket.Safety)
}

/**
 * Per-app preview package state. The desktop host has no PackageManager, so
 * versions, sizes and permission sets are labeled local preview data; every
 * toggle below mutates this catalog state for the running preview session.
 */
class AppInfoState(
    val id: String, val label: String, val symbol: String, val version: String,
    appSizeMb: Double, dataSizeMb: Double, cacheSizeMb: Double,
    requestedPermissions: List<String>,
) {
    var appSizeMb by mutableStateOf(appSizeMb)
    var dataSizeMb by mutableStateOf(dataSizeMb)
    var cacheSizeMb by mutableStateOf(cacheSizeMb)
    var notificationsEnabled by mutableStateOf(true)
    var forceStopped by mutableStateOf(false)
    var disabled by mutableStateOf(false)
    val requestedPermissions: List<String> = requestedPermissions
    val grantedPermissions = mutableStateListOf<String>().apply { addAll(requestedPermissions) }
    val specialAccess = mutableStateListOf<String>()
    var appPromoted by mutableStateOf(false)
    var appFsi by mutableStateOf(false)
    var appBadge by mutableStateOf(true)
    var appBubbles by mutableStateOf(false)
    var openByDefault by mutableStateOf(false)
    var hibernation by mutableStateOf(false)
    var isCloned by mutableStateOf(false)
    var pipAllowed by mutableStateOf(false)
    var alarmsAllowed by mutableStateOf(true)
    var longBgTasks by mutableStateOf(false)
    var appLanguage by mutableStateOf("System default")
    var timeSpentMinutes by mutableStateOf(0)
    var lastOpenedMinutesAgo by mutableStateOf(0)
    var mobileDataMb by mutableStateOf(0.0)
    var wifiDataMb by mutableStateOf(0.0)
    var batteryUsagePct by mutableStateOf(0)
    val channels = mutableStateListOf<NotifChannelState>()
    val totalSizeMb: Double get() = appSizeMb + dataSizeMb + cacheSizeMb
}

class AppCatalogState {
    val apps: List<AppInfoState> = LauncherApps.all.map { app ->
        val sizes = previewSizes[app.id] ?: Triple(24.0, 8.0, 2.0)
        AppInfoState(
            id = app.id, label = app.label, symbol = app.symbol,
            version = previewVersions[app.id] ?: "1.0",
            appSizeMb = sizes.first, dataSizeMb = sizes.second, cacheSizeMb = sizes.third,
            requestedPermissions = previewPermissions[app.id] ?: emptyList(),
        ).also { info ->
            (previewChannels[app.id] ?: listOf("General")).forEach { info.channels.add(NotifChannelState(it)) }
            info.mobileDataMb = sizes.second * 0.8
            info.wifiDataMb = sizes.second * 0.45
            info.batteryUsagePct = ((sizes.first / 12.0).toInt()).coerceIn(1, 18)
            info.isCloned = app.id in previewCloned
            info.timeSpentMinutes = ((sizes.first * 2).toInt() % 300)
            info.lastOpenedMinutesAgo = previewLastOpened[app.id] ?: 240
        }
    }
    fun byId(id: String?): AppInfoState? = apps.firstOrNull { it.id == id }

    /** Reset app preferences: disabled apps/notifications, defaults, restrictions (no app data loss). */
    fun resetAppPreferences() {
        apps.forEach { app ->
            val sizes = previewSizes[app.id] ?: Triple(24.0, 8.0, 2.0)
            app.appSizeMb = sizes.first; app.dataSizeMb = sizes.second; app.cacheSizeMb = sizes.third
            app.notificationsEnabled = true
            app.forceStopped = false
            app.disabled = false
            app.appPromoted = false; app.appFsi = false; app.appBadge = true; app.appBubbles = false
            app.openByDefault = false
            app.hibernation = false; app.pipAllowed = false; app.alarmsAllowed = true
            app.longBgTasks = false; app.appLanguage = "System default"
            app.mobileDataMb = sizes.second * 0.8; app.wifiDataMb = sizes.second * 0.45
            app.batteryUsagePct = ((sizes.first / 12.0).toInt()).coerceIn(1, 18)
            app.isCloned = app.id in previewCloned
            app.timeSpentMinutes = ((sizes.first * 2).toInt() % 300)
            app.lastOpenedMinutesAgo = previewLastOpened[app.id] ?: 240
            app.channels.forEach { ch ->
                ch.importance = "Default"; ch.soundEnabled = true; ch.bypassDnd = false
                ch.lockscreenVisibility = "Show all content"
            }
            app.grantedPermissions.clear(); app.grantedPermissions.addAll(app.requestedPermissions)
            app.specialAccess.clear()
        }
        defaultApps.clear()
        defaultApps.putAll(mapOf("browser" to "browser", "phone" to "phone", "messages" to "messages", "camera" to "camera"))
    }
    /** Role -> app id, mirroring Android's default-app preferences table. */
    val defaultApps = mutableStateMapOf(
        "browser" to "browser", "phone" to "phone", "messages" to "messages", "camera" to "camera",
    )

    companion object {
        // Local preview package metadata (no PackageManager on this host).
        private val previewSizes = mapOf(
            "calculator" to Triple(18.0, 1.0, 0.4), "calendar" to Triple(32.0, 4.0, 1.2),
            "camera" to Triple(96.0, 12.0, 3.0), "clock" to Triple(28.0, 2.0, 0.8),
            "contacts" to Triple(26.0, 6.0, 1.0), "files" to Triple(22.0, 9.0, 2.0),
            "mail" to Triple(58.0, 21.0, 5.0), "maps" to Triple(84.0, 31.0, 9.0),
            "messages" to Triple(44.0, 14.0, 3.4), "phone" to Triple(38.0, 5.0, 1.6),
            "photos" to Triple(72.0, 18.0, 6.0), "browser" to Triple(121.0, 46.0, 14.0),
            "settings" to Triple(64.0, 3.0, 1.0),
        )
        // Preview recency seeds for the Apps dashboard "Recently opened apps" category
        // (pinned apps.xml recent_apps_category); relative order only.
        private val previewLastOpened = mapOf(
            "clock" to 0, "files" to 45, "photos" to 120, "mail" to 180,
            "calculator" to 900, "maps" to 720,
        )
        // Preview clone seeds for the Cloned Apps dashboard count/list.
        private val previewCloned = setOf("calculator", "browser")
        private val previewVersions = mapOf(
            "calculator" to "1.0", "calendar" to "1.0", "camera" to "1.0", "clock" to "1.0",
            "contacts" to "1.0", "files" to "1.0", "mail" to "1.0", "maps" to "1.0",
            "messages" to "1.0", "phone" to "1.0", "photos" to "1.0", "browser" to "1.0",
            "settings" to "17.2.0",
        )
        private val previewChannels = mapOf(
            "messages" to listOf("Chat messages", "Other notifications"),
            "phone" to listOf("Incoming calls", "Voicemail"),
            "clock" to listOf("Alarm clock"),
            "calendar" to listOf("Events"),
            "mail" to listOf("Inbox", "Sent mail"),
        )
        private val previewPermissions = mapOf(
            "calendar" to listOf("Calendar", "Notifications"),
            "camera" to listOf("Camera", "Location", "Microphone"),
            "clock" to listOf("Notifications"),
            "contacts" to listOf("Contacts", "Phone"),
            "files" to listOf("Storage"),
            "mail" to listOf("Contacts", "Notifications"),
            "maps" to listOf("Location", "Contacts"),
            "messages" to listOf("SMS", "Contacts", "Phone", "Notifications"),
            "phone" to listOf("Phone", "Contacts", "Microphone", "Call log"),
            "photos" to listOf("Storage", "Camera"),
            "browser" to listOf("Location", "Notifications"),
        )
    }
}

/** One preview Wi-Fi network. Scan results are labeled local data (no host radios). */
class WifiNetworkState(val ssid: String, val security: String, val signal: Int, savedIn: Boolean) {
    var saved by mutableStateOf(savedIn)
    var password by mutableStateOf<String?>(null)
    // Advanced WifiConfigController fields (wifi_network_config.xml).
    var hiddenNetwork by mutableStateOf(false)
    var metered by mutableStateOf("Detect automatically")
    var proxy by mutableStateOf("None")
    var proxyPacUrl by mutableStateOf("")
    var proxyHost by mutableStateOf("")
    var proxyPort by mutableStateOf("")
    var proxyBypass by mutableStateOf("")
    var ipSettings by mutableStateOf("DHCP")
    var staticIp by mutableStateOf("")
    var gateway by mutableStateOf("")
    var prefixLength by mutableStateOf("")
    var dns1 by mutableStateOf("")
    var dns2 by mutableStateOf("")
    var privacy by mutableStateOf("Use randomized MAC")
    var dhcpSendName by mutableStateOf(true)
    var eapMethod by mutableStateOf("PEAP")
    var eapIdentity by mutableStateOf("")
    var eapAnonymous by mutableStateOf("")
    var eapDomain by mutableStateOf("")
    var eapCaCert by mutableStateOf("Use system certificates")
}

/** One Bluetooth device in the preview catalog (labeled dummy data, no host radio). */
class BtDeviceState(
    val name: String, val kind: String, val symbol: String, pairedIn: Boolean,
) {
    var paired by mutableStateOf(pairedIn)
    var connected by mutableStateOf(false)
    var rename by mutableStateOf<String?>(null)
    val displayName: String get() = rename ?: name
    val addressPreview: String = run {
        var h = 0
        for (c in name) h = h * 31 + c.code
        val hex = "%012X".format(h.toLong() and 0xFFFFFFFFFFFFL)
        hex.chunked(2).joinToString(":")
    }
}

class ApnEntryState(nameIn: String, apnIn: String, mccIn: String, mncIn: String) {
    var name by mutableStateOf(nameIn)
    var apn by mutableStateOf(apnIn)
    var mcc by mutableStateOf(mccIn)
    var mnc by mutableStateOf(mncIn)
}

class VpnEntryState(nameIn: String, serverIn: String, typeIn: String) {
    var name by mutableStateOf(nameIn)
    var server by mutableStateOf(serverIn)
    var type by mutableStateOf(typeIn)
    var connected by mutableStateOf(false)
}

/**
 * Network preview state (S2.1). Radio on/off itself lives in shared
 * `SystemUiState` (Wi-Fi/mobile/hotspot/airplane); this holds the
 * Settings-owned catalogs and choices. Session-scoped like the app catalog.
 */
class NetworkState {
    val networks = mutableStateListOf<WifiNetworkState>().apply { addAll(defaultNetworks()) }
    var connectedSsid by mutableStateOf<String?>("Home Wi-Fi")
    var dataSaver by mutableStateOf(false)
    var adaptiveConnectivity by mutableStateOf(true)
    var adaptiveAutoSwitch by mutableStateOf(true)
    var adaptiveOptimize by mutableStateOf(true)
    val dataSaverAllowlist = mutableStateListOf<String>()
    var roaming by mutableStateOf(false)
    var preferredNetworkType by mutableStateOf("5G/4G/3G/2G (Auto)")
    var simName by mutableStateOf("Preview Mobile")
    val apns = mutableStateListOf<ApnEntryState>().apply { addAll(defaultApns()) }
    var privateDnsMode by mutableStateOf("Automatic")
    var privateDnsHost by mutableStateOf("")
    val vpns = mutableStateListOf<VpnEntryState>()
    val bluetoothDevices = mutableStateListOf(
        BtDeviceState("Preview headphones", "Headphones", "headphones", pairedIn = true),
        BtDeviceState("Pixel Watch", "Watch", "watch", pairedIn = true),
        BtDeviceState("Living room speaker", "Speaker", "speaker", pairedIn = true),
        BtDeviceState("Pixel Buds Pro", "Earbuds", "headphones", pairedIn = false),
        BtDeviceState("Keychron Keyboard", "Keyboard", "keyboard", pairedIn = false),
        BtDeviceState("Fitness Band 6", "Wearable", "watch", pairedIn = false),
    )
    var wifiAutoConnect by mutableStateOf(true)
    var wifiNotifyOpen by mutableStateOf(false)
    var btScanning by mutableStateOf(false)
    var hotspotName by mutableStateOf("Pixel Hotspot")
    var hotspotPassword by mutableStateOf("preview1234")
    var hotspotBand by mutableStateOf("2.4 GHz")
    var hotspotAutoOff by mutableStateOf(false)

    fun entry(ssid: String?): WifiNetworkState? = networks.firstOrNull { it.ssid == ssid }
    fun connect(ssid: String, password: String? = null) {
        val target = entry(ssid) ?: return
        target.password = password
        target.saved = true
        connectedSsid = ssid
    }
    fun connectFirstSaved() {
        val first = networks.firstOrNull { it.saved } ?: return
        connectedSsid = first.ssid
    }
    fun disconnect() { connectedSsid = null }
    fun forget(ssid: String) {
        val target = entry(ssid) ?: return
        target.saved = false
        target.password = null
        if (connectedSsid == ssid) connectedSsid = null
    }
    /** Reset Bluetooth & Wi‑Fi settings (catalog + connection, saved passwords). */
    fun resetWifiBluetooth() {
        networks.clear()
        networks.addAll(defaultNetworks())
        connectedSsid = "Home Wi-Fi"
        hotspotName = "Pixel Hotspot"
        hotspotPassword = "preview1234"
        hotspotBand = "2.4 GHz"
        hotspotAutoOff = false
        btScanning = false
        wifiAutoConnect = true
        wifiNotifyOpen = false
        bluetoothDevices.forEachIndexed { index, device ->
            device.paired = index < 3
            device.connected = false
            device.rename = null
        }
    }
    /** Reset mobile network settings (SIM naming, roaming, preferred type, APNs). */
    fun resetMobile() {
        roaming = false
        preferredNetworkType = "5G/4G/3G/2G (Auto)"
        simName = "Preview Mobile"
        apns.clear()
        apns.addAll(defaultApns())
    }
    fun resetAll() {
        resetWifiBluetooth()
        resetMobile()
        dataSaver = false
        dataSaverAllowlist.clear()
        privateDnsMode = "Automatic"
        privateDnsHost = ""
        vpns.clear()
    }
    companion object {
        fun defaultNetworks() = listOf(
            WifiNetworkState("Home Wi-Fi", "WPA2-Personal", 4, savedIn = true),
            WifiNetworkState("OfficeNet", "WPA2-Personal", 3, savedIn = true),
            WifiNetworkState("Cafe_Guest", "Open", 3, savedIn = false),
            WifiNetworkState("Neighbor_5G", "WPA2-Personal", 2, savedIn = false),
            WifiNetworkState("CoffeeShop", "WPA2-Personal", 1, savedIn = false),
        )
        fun defaultApns() = listOf(
            ApnEntryState("Preview Mobile Internet", "internet.preview", "310", "260"),
            ApnEntryState("Preview MMS", "mms.preview", "310", "260"),
        )
    }
}

/** System page state (date & time, backup, language). Session-scoped preview preference. */
class SystemSettingsState {
    var autoTime by mutableStateOf(true)
    var autoTimeZone by mutableStateOf(true)
    var timeZoneId by mutableStateOf("Asia/Ho_Chi_Minh")
    var use24Hour by mutableStateOf(false)
    var backupEnabled by mutableStateOf(true)
    var language by mutableStateOf("English (United States)")
    var batterySaverSchedule by mutableStateOf("Never")
    var adaptiveBattery by mutableStateOf(true)
    var adaptiveCharging by mutableStateOf(false)
    var nfcEnabled by mutableStateOf(true)
    var nearbyShare by mutableStateOf(false)
    var quickWallet by mutableStateOf(false)
    var flipCamera by mutableStateOf(false)
    var swipeToSplit by mutableStateOf(true)
    var powerButtonLongPress by mutableStateOf("Assistant")
    var wallpaperType by mutableStateOf("Home and lock screen")
    var hubMode by mutableStateOf(false)
    var hubClockStyle by mutableStateOf("Analog")
    var supervision by mutableStateOf(false)
    var personalContext by mutableStateOf(false)
    var emergencySos by mutableStateOf(false)
    var searchGesture by mutableStateOf(true)
    var statusBarBatteryPercent by mutableStateOf(true)
    var statusBarNotificationIcons by mutableStateOf(true)

    fun reset() {
        autoTime = true; autoTimeZone = true; timeZoneId = "Asia/Ho_Chi_Minh"
        use24Hour = false; backupEnabled = true; language = "English (United States)"
        batterySaverSchedule = "Never"; adaptiveBattery = true; adaptiveCharging = false
        nfcEnabled = true; nearbyShare = false; quickWallet = false; flipCamera = false
        swipeToSplit = true; powerButtonLongPress = "Assistant"; wallpaperType = "Home and lock screen"
        hubMode = false; hubClockStyle = "Analog"; supervision = false; personalContext = false; emergencySos = false
        searchGesture = true; statusBarBatteryPercent = true; statusBarNotificationIcons = true
    }
}

data class RadioPicker(val title: String, val options: List<String>, val selected: () -> String, val onSelect: (String) -> Unit)
data class TextEditor(val title: String, val initial: String, val onSave: (String) -> Unit)

/** Display-page state from `display_settings.xml` rows without shared-state fields. Session-scoped. */
class DisplayState {
    var hdrBrightness by mutableStateOf(false)
    var screenTimeout by mutableStateOf("30 seconds")
    var nightLight by mutableStateOf(false)
    var colorMode by mutableStateOf("Adaptive")
    var whiteBalance by mutableStateOf(false)
    var peakRefreshRate by mutableStateOf(true)
    var showOperatorName by mutableStateOf(true)
    var cameraGesture by mutableStateOf(true)
    var liftToWake by mutableStateOf(true)
    var tapToWake by mutableStateOf(false)
    var darkSchedule by mutableStateOf("Never")
    var darkStart by mutableStateOf("19:00")
    var darkEnd by mutableStateOf("07:00")
    var dreamWhen by mutableStateOf("While charging")
    var screenResolution by mutableStateOf("1080 × 2424")

    fun reset() {
        hdrBrightness = false; screenTimeout = "30 seconds"; nightLight = false; colorMode = "Adaptive"
        whiteBalance = false; peakRefreshRate = true; showOperatorName = true; cameraGesture = true
        liftToWake = true; tapToWake = false; darkSchedule = "Never"; darkStart = "19:00"; darkEnd = "07:00"
        dreamWhen = "While charging"; screenResolution = "1080 × 2424"
    }
}

/** Sound-page state from `sound_settings.xml` rows without shared-state fields. Session-scoped. */
class SoundState {
    var mediaOutput by mutableStateOf("Phone speaker")
    var takeCallOn by mutableStateOf("Automatic")
    var separateRingVolume by mutableStateOf(true)
    var vibrationMaster by mutableStateOf(true)
    var callVibration by mutableStateOf(true)
    var touchVibration by mutableStateOf(true)
    var ringtone by mutableStateOf("Pixel Sound (preview)")
    var notificationSound by mutableStateOf("Pixel Sound (preview)")
    var alarmSound by mutableStateOf("Pixel Sound (preview)")
    var spatialAudio by mutableStateOf(false)
    var showMediaPlayer by mutableStateOf(true)
    var preventRinging by mutableStateOf(false)
    var notificationSoundsEnabled by mutableStateOf(true)
    var dialPadTones by mutableStateOf(true)
    var lockSounds by mutableStateOf(true)
    var chargingSounds by mutableStateOf(true)
    var dockSounds by mutableStateOf(false)
    var touchSounds by mutableStateOf(true)
    var vibrateIcon by mutableStateOf(false)
    var dockAudioMedia by mutableStateOf("Media")
    var bootSounds by mutableStateOf(false)
    var emergencyTone by mutableStateOf("Tone (preview)")

    fun reset() {
        mediaOutput = "Phone speaker"; takeCallOn = "Automatic"; separateRingVolume = true
        vibrationMaster = true; callVibration = true; touchVibration = true
        ringtone = "Pixel Sound (preview)"; notificationSound = "Pixel Sound (preview)"; alarmSound = "Pixel Sound (preview)"
        spatialAudio = false; showMediaPlayer = true; preventRinging = false
        notificationSoundsEnabled = true; dialPadTones = true; lockSounds = true; chargingSounds = true
        dockSounds = false; touchSounds = true; vibrateIcon = false; dockAudioMedia = "Media"
        bootSounds = false; emergencyTone = "Tone (preview)"
    }
}

class NotifChannelState(nameIn: String) {
    var name by mutableStateOf(nameIn)
    var importance by mutableStateOf("Default")
    var soundEnabled by mutableStateOf(true)
    var bypassDnd by mutableStateOf(false)
    var lockscreenVisibility by mutableStateOf("Show all content")
}

class DndScheduleState(nameIn: String) {
    var name by mutableStateOf(nameIn)
    var enabled by mutableStateOf(true)
    var start by mutableStateOf("22:00")
    var end by mutableStateOf("07:00")
    val days = mutableStateListOf(1, 2, 3, 4, 5) // Mon..Sun as 1..7
}

/** Notifications-page state from `configure_notification_settings.xml`. Session-scoped. */
class NotificationsState {
    var bubblesEnabled by mutableStateOf(true)
    var intelligence by mutableStateOf(true)
    var summarization by mutableStateOf(false)
    var bundle by mutableStateOf(false)
    var polite by mutableStateOf(false)
    var minimalism by mutableStateOf(false)
    var unseenOnly by mutableStateOf(false)
    var lockscreenBypass by mutableStateOf(false)
    var redactWork by mutableStateOf(true)
    var flashCamera by mutableStateOf(false)
    var flashScreen by mutableStateOf(false)
    var silentStatusIcons by mutableStateOf(false)
    var snoozeOptions by mutableStateOf(true)
    var badging by mutableStateOf(true)
    var pulse by mutableStateOf(false)
    var enhancedAssistant by mutableStateOf(true)
    var showConversations by mutableStateOf(true)
    var lockscreenMode by mutableStateOf("Show all notification content")
    val dndSchedules = mutableStateListOf(DndScheduleState("Weeknights"))
    var dndAlarms by mutableStateOf(true)
    var dndMedia by mutableStateOf(true)
    var dndTouchSounds by mutableStateOf(false)

    fun reset() {
        bubblesEnabled = true; intelligence = true; summarization = false; bundle = false
        polite = false; minimalism = false; unseenOnly = false; lockscreenBypass = false
        redactWork = true; flashCamera = false; flashScreen = false; silentStatusIcons = false
        snoozeOptions = true; badging = true; pulse = false; enhancedAssistant = true
        showConversations = true; lockscreenMode = "Show all notification content"
        dndSchedules.clear(); dndSchedules.add(DndScheduleState("Weeknights"))
        dndAlarms = true; dndMedia = true; dndTouchSounds = false
    }
}

/** Accessibility-page state from `accessibility_settings.xml`. Session-scoped recorded preferences. */
class AccessibilityState {
    var talkback by mutableStateOf(false)
    var voiceAccess by mutableStateOf(false)
    var reduceBrightColors by mutableStateOf(false)
    var colorCorrection by mutableStateOf(false)
    var colorCorrectionMode by mutableStateOf("Deuteranomaly (red-green)")
    var magnification by mutableStateOf(false)
    var touchHoldDelay by mutableStateOf("Medium (500 ms)")
    var pointerSpeed by mutableStateOf(0.5f)
    var stickyKeys by mutableStateOf(false)
    var bounceKeys by mutableStateOf(false)
    var liveCaption by mutableStateOf(false)
    var showCaptions by mutableStateOf(false)
    var rttMode by mutableStateOf("Off")
    var audioDescription by mutableStateOf(false)
    var monoAudio by mutableStateOf(false)
    var audioBalance by mutableStateOf(0f)
    var shortcutVolumeKeys by mutableStateOf(false)
    var shortcutButton by mutableStateOf(false)
    var ttsEngine by mutableStateOf("Speech Services (preview)")

    fun reset() {
        talkback = false; voiceAccess = false
        reduceBrightColors = false; colorCorrection = false; colorCorrectionMode = "Deuteranomaly (red-green)"
        magnification = false; touchHoldDelay = "Medium (500 ms)"; pointerSpeed = 0.5f
        stickyKeys = false; bounceKeys = false; liveCaption = false; showCaptions = false
        rttMode = "Off"; audioDescription = false; monoAudio = false; audioBalance = 0f
        shortcutVolumeKeys = false; shortcutButton = false; ttsEngine = "Speech Services (preview)"
    }
}

class LocationState {
    var wifiScanning by mutableStateOf(true)
    var bluetoothScanning by mutableStateOf(false)
    fun reset() { wifiScanning = true; bluetoothScanning = false }
}

class SecurityState {
    var findMyDevice by mutableStateOf(false)
    fun reset() { findMyDevice = false }
}

class SettingsState {
    val stack = mutableStateListOf<String>()
    var query by mutableStateOf("")
    var highlightKey by mutableStateOf<String?>(null)
    val appCatalog = AppCatalogState()
    val network = NetworkState()
    val display = DisplayState()
    val sound = SoundState()
    val notificationsState = NotificationsState()
    val accessibilityState = AccessibilityState()
    val locationState = LocationState()
    val securityState = SecurityState()
    var selectedBluetoothDevice by mutableStateOf<String?>(null)
    var appsTab by mutableStateOf("All apps")
    // Contacts storage target (pinned ContactsStorageSettings account selection).
    var contactsStorageTarget by mutableStateOf("Device only")
    // Per-app user aspect ratio (pinned UserAspectRatioAppsPageProvider options);
    // absent = "App default". Browser seeded as the one changed app.
    val appAspectRatios = mutableStateMapOf("browser" to "16:9")
    fun aspectOf(appId: String): String = appAspectRatios[appId] ?: "App default"
    // The preview device is already provisioned (reference captures show no
    // "Finish setting up" card); factory reset restores it (see resetSettings).
    var showSuggestions by mutableStateOf(false)
    val searchRecents = mutableStateListOf<String>()
    fun recordSearch(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        searchRecents.remove(q)
        searchRecents.add(0, q)
        while (searchRecents.size > 5) searchRecents.removeAt(searchRecents.lastIndex)
    }
    var selectedChannelIndex by mutableStateOf<Int?>(null)
    var selectedAiKind by mutableStateOf<String?>(null)
    var selectedScheduleIndex by mutableStateOf<Int?>(null)
    val systemSettings = SystemSettingsState()
    var selectedSsid by mutableStateOf<String?>(null)
    var selectedApnIndex by mutableStateOf<Int?>(null)
    var selectedVpnIndex by mutableStateOf<Int?>(null)
    var selectedAppId by mutableStateOf<String?>(null)
    var specialCategory by mutableStateOf<String?>(null)
    var permGroup by mutableStateOf<String?>(null)
    val page get() = stack.lastOrNull() ?: "home"
    fun open(id: String) {
        if (page != id) stack.add(id)
        query = ""
        highlightKey = null
    }
    fun openSearch(page: String, key: String?) {
        if (this.page != page) stack.add(page)
        query = ""
        highlightKey = key
    }
    fun back(): Boolean {
        highlightKey = null
        return if (stack.isNotEmpty()) { stack.removeAt(stack.lastIndex); true }
        else if (query.isNotEmpty()) { query = ""; true } else false
    }
}

private fun pageTitle(page: String, state: SettingsState): String = when (page) {
    "home" -> "Settings"
    "developer" -> "Developer options"
    "navigation" -> "Navigation mode"
    "notificationHistory" -> "Notification history"
    "displaySizeText" -> "Display size and text"
    "brightnessLevel" -> "Brightness level"
    "runningServices" -> "Running services"
    "simStatus" -> "SIM status"
    "regulatory" -> "Regulatory information"
    "batteryUsage" -> "Battery usage"
    "batterySaverPage" -> "Battery Saver"
    "smartBattery" -> "Battery Manager"
    "connectedDevices" -> "Connected devices"
    "bluetooth" -> "Bluetooth"
    "wallpaperSettings" -> "Choose wallpaper from"
    "gestures" -> "Gestures"
    "wifiPrefs" -> "Wi\u2011Fi preferences"
    "legal" -> "Legal information"
    "safetyRegulatory" -> "Safety & regulatory manual"
    "hardwareInfo" -> "Model"
    "firmware" -> "Aurora version"
    "batteryInfo" -> "Battery information"
    "manual" -> "Manual"
    "talkback" -> "Talkback"
    "voiceAccess" -> "Voice Access"
    "search" -> "Search settings"
    "allServices" -> "All services"
    "timeSpent" -> "Time spent in app"
    "btDevice" -> state.network.bluetoothDevices.firstOrNull { it.name == state.selectedBluetoothDevice }?.displayName ?: "Bluetooth device"
    "openByDefault" -> "Open by default"
    "dataUsage" -> "Mobile data & Wi\u2011Fi usage"
    "appBattery" -> "Battery"
    "hubMode" -> "Communal"
    "support" -> "Support"
    "supervision" -> "Supervision"
    "personalContext" -> "Personal context"
    "emergency" -> "Emergency"
    "modes" -> "Modes"
    "dndSchedule" -> "Schedule"
    "notificationApps" -> "App notifications"
    "appNotifications" -> state.appCatalog.byId(state.selectedAppId)?.label ?: "Notifications"
    "channel" -> state.appCatalog.byId(state.selectedAppId)?.channels?.getOrNull(state.selectedChannelIndex ?: -1)?.name ?: "Notification category"
    "aiNotif" -> when (state.selectedAiKind) {
        "summarization" -> "Notification summaries"
        "bundle" -> "Notification organizer"
        else -> "Notification intelligence"
    }
    "bubbles" -> "Bubbles"
    "polite" -> "Notification cooldown"
    "flash" -> "Flash notifications"
    "conversationsNotif" -> "Conversations"
    "privacy" -> "Privacy"
    "safety" -> "Security & privacy"
    "lockSettings" -> "Screen lock"
    "colorMotion" -> "Color & motion"
    "magnification" -> "Magnification"
    "tapAssistance" -> "Timing controls"
    "systemControls" -> "System controls"
    "pointer" -> "Cursor & touchpad accessibility"
    "keyboardA11y" -> "Physical keyboard accessibility"
    "liveCaption" -> "Live Caption"
    "captions" -> "Caption preferences"
    "rtt" -> "RTT"
    "audioAdjustment" -> "Audio adjustment"
    "hearingDevices" -> "Hearing devices"
    "shortcuts" -> "Accessibility shortcuts"
    "tts" -> "Text-to-speech output"
    "locationServices" -> "Location services"
    "darkTheme" -> "Dark theme"
    "vibration" -> "Vibration & haptics"
    "spatialAudio" -> "Spatial Audio"
    "mediaControls" -> "Media"
    "preventRinging" -> "Shortcut to prevent ringing"
    "dream" -> "Screen saver"
    "resolution" -> "Screen resolution"
    "users" -> "Users"
    "statusBar" -> "Status bar"
    "diagnostics" -> "Device diagnostics"
    "dateTime" -> "Date & time"
    "backup" -> "Backup & restore"
    "resetOpts" -> "Reset options"
    "languages" -> "Languages"
    "wifi" -> "Wi-Fi"
    "mobile" -> "Mobile"
    "apnList" -> "Access Point Names"
    "apnEdit" -> "Edit access point"
    "hotspot" -> "Hotspot"
    "vpn" -> "VPN"
    "vpnEdit" -> "Edit VPN"
    "privateDns" -> "Private DNS"
    "dataSaver" -> "Data Saver"
    "adaptiveConnectivity" -> "Adaptive connectivity"
    "networkDetail" -> state.network.entry(state.selectedSsid)?.ssid ?: "Network details"
    "appInfo" -> state.appCatalog.byId(state.selectedAppId)?.label ?: "App info"
    "allApps" -> "All apps"
    "contactsStorage" -> "Contacts storage"
    "unusedApps" -> "Unused apps"
    "appBatteryUsage" -> "App battery usage"
    "clonedApps" -> "Cloned Apps"
    "aspectRatio" -> "Aspect ratio"
    "appStorage" -> "Storage & cache"
    "appPermissions" -> "Permissions"
    "defaultApps" -> "Default apps"
    "specialAccess" -> "Special app access"
    "specialDetail" -> state.specialCategory ?: "Special app access"
    "permissionManager" -> "Permission manager"
    "permTargets" -> state.permGroup ?: "Permissions"
    else -> SettingsCategories.byId(page)?.title ?: "Settings"
}

/** Live homepage summaries. AOSP strings cited from `strings.xml` (`*_dashboard_summary`). */
private fun liveSummary(id: String, state: SettingsState, system: SystemUiState): String = when (id) {
    "network" -> when {
        system.airplane -> "Airplane mode on"
        system.wifi && state.network.connectedSsid != null -> state.network.connectedSsid!!
        system.wifi -> "Wi-Fi on"
        system.mobileData -> "Mobile data on"
        else -> "Not connected"
    }
    "devices" -> if (system.bluetooth) "Preview headphones" else "Bluetooth, pairing"
    "apps" -> "Recent apps, default apps" // app_and_notification_dashboard_summary
    "notifications" -> "Notification history, conversations" // notification_dashboard_summary
    "sound" -> "Volume and vibration" // sound_dashboard_summary
    "display" -> "Dark theme, font size, brightness" // display_dashboard_summary
    "wallpaper" -> "Home, lock screen" // wallpaper_dashboard_summary
    "storage" -> "${formatGb(storageUsedGb)} GB used of $storageTotalGb GB"
    "battery" -> "${system.batteryPercent}%" + if (system.charging) " · Charging" else ""
    "system" -> "Languages, gestures, time" // system_dashboard_summary
    "about" -> system.deviceName
    "security" -> "Screen lock, Find My Device, app security" // security_dashboard_summary
    "location" -> if (system.location) "On" else "Off"
    "passwords" -> "Local preview accounts"
    "modes" -> if (system.dnd) "Do Not Disturb on" else "Do Not Disturb, Bedtime"
    "hubMode" -> if (state.systemSettings.hubMode) "On" else "Off"
    "supervision" -> if (state.systemSettings.supervision) "On" else "Off"
    "personalContext" -> if (state.systemSettings.personalContext) "On" else "Off"
    "emergency" -> "Emergency SOS, medical info, alerts" // emergency_dashboard_summary
    "support" -> "Get help with your device"
    "privacy" -> "Permissions, account activity, personal data" // privacy_dashboard_summary
    "safety" -> "App security, device lock, permissions" // safety_center_summary
    "accountsBackup" -> "Back up data, copy data from another device" // accounts_and_backup_summary
    "accessibility" -> "Display, interaction, audio" // accessibility_settings_summary
    else -> SettingsCategories.byId(id)?.subtitle ?: ""
}

private fun formatGb(v: Double): String = if (v == v.toInt().toDouble()) v.toInt().toString() else v.toString()

private fun formatMb(v: Double): String {
    // Round to 1 decimal place first: derived usage values (size * factor) otherwise
    // leak binary floating-point noise like 36.800000000000004 into the UI.
    val rounded = kotlin.math.round(v * 10.0) / 10.0
    return if (rounded >= 1024.0) "${formatGb(rounded / 1024.0)} GB" else "${formatGb(rounded)} MB"
}

/** Default-app roles -> capable catalog apps (single-app host catalog; roles mirror DefaultAppSettings). */
private val defaultAppRoles = mapOf(
    "browser" to "Browser app", "phone" to "Phone app", "messages" to "SMS app", "camera" to "Camera app",
)
private val defaultAppCandidates = mapOf(
    "browser" to listOf("browser"), "phone" to listOf("phone"),
    "messages" to listOf("messages"), "camera" to listOf("camera"),
)

/** Special-access categories shown on the Special app access page (`usage_access` = "App usage data"). */
private val specialAccessCategories = listOf(
    "App usage data", "Display over other apps", "Install unknown apps",
    "Ignore battery optimizations", "Modify system settings", "Device admin apps",
)

/** Permission groups shown by the permission manager (Android permission-group labels). */
private val permissionGroups = listOf(
    "Location", "Camera", "Microphone", "Contacts", "Phone", "SMS", "Calendar", "Notifications", "Call log", "Storage",
)

private const val storageTotalGb = 64
private val storageRows = listOf("Apps" to 6.2, "Photos & videos" to 1.8, "Audio" to 0.4, "System" to 9.6)
private val storageUsedGb: Double get() = storageRows.sumOf { it.second }

private val wifiSecurityTypes = listOf("None", "WEP", "WPA/WPA2-Personal", "WPA3-Personal", "WPA2/WPA3-Enterprise")

/** Draft for `wifi_network_config.xml` fields, shared by Add-network and Connect dialogs. */
class WifiConfigDraft {
    var ssid by mutableStateOf("")
    var security by mutableStateOf("WPA/WPA2-Personal")
    var password by mutableStateOf("")
    var showPassword by mutableStateOf(false)
    var advancedExpanded by mutableStateOf(false)
    var eapMethod by mutableStateOf("PEAP")
    var eapCaCert by mutableStateOf("Use system certificates")
    var eapIdentity by mutableStateOf("")
    var eapAnonymous by mutableStateOf("")
    var eapDomain by mutableStateOf("")
    var hiddenNetwork by mutableStateOf(false)
    var metered by mutableStateOf("Detect automatically")
    var proxy by mutableStateOf("None")
    var proxyPacUrl by mutableStateOf("")
    var proxyHost by mutableStateOf("")
    var proxyPort by mutableStateOf("")
    var proxyBypass by mutableStateOf("")
    var ipSettings by mutableStateOf("DHCP")
    var staticIp by mutableStateOf("")
    var gateway by mutableStateOf("")
    var prefixLength by mutableStateOf("")
    var dns1 by mutableStateOf("")
    var dns2 by mutableStateOf("")
    var privacy by mutableStateOf("Use randomized MAC")
    var dhcpSendName by mutableStateOf(true)

    val secured: Boolean get() = security != "None"
    val enterprise: Boolean get() = security == "WPA2/WPA3-Enterprise"
    val valid: Boolean get() = ssid.trim().length in 1..32 && (!secured || password.isNotEmpty())

    fun storedSecurity(): String = when (security) {
        "None" -> "Open"
        "WPA/WPA2-Personal" -> "WPA2-Personal"
        else -> security
    }

    fun fromEntry(entry: WifiNetworkState?) {
        if (entry == null) return
        ssid = entry.ssid
        security = when (entry.security) {
            "Open" -> "None"
            "WPA2-Personal" -> "WPA/WPA2-Personal"
            else -> entry.security
        }
        password = entry.password ?: ""
        hiddenNetwork = entry.hiddenNetwork
        metered = entry.metered
        proxy = entry.proxy
        proxyPacUrl = entry.proxyPacUrl
        proxyHost = entry.proxyHost
        proxyPort = entry.proxyPort
        proxyBypass = entry.proxyBypass
        ipSettings = entry.ipSettings
        staticIp = entry.staticIp
        gateway = entry.gateway
        prefixLength = entry.prefixLength
        dns1 = entry.dns1
        dns2 = entry.dns2
        privacy = entry.privacy
        dhcpSendName = entry.dhcpSendName
        eapMethod = entry.eapMethod
        eapIdentity = entry.eapIdentity
        eapAnonymous = entry.eapAnonymous
        eapDomain = entry.eapDomain
        eapCaCert = entry.eapCaCert
    }

    fun applyTo(entry: WifiNetworkState) {
        entry.password = password.takeIf { secured }
        entry.hiddenNetwork = hiddenNetwork
        entry.metered = metered
        entry.proxy = proxy
        entry.proxyPacUrl = proxyPacUrl
        entry.proxyHost = proxyHost
        entry.proxyPort = proxyPort
        entry.proxyBypass = proxyBypass
        entry.ipSettings = ipSettings
        entry.staticIp = staticIp
        entry.gateway = gateway
        entry.prefixLength = prefixLength
        entry.dns1 = dns1
        entry.dns2 = dns2
        entry.privacy = privacy
        entry.dhcpSendName = dhcpSendName
        entry.eapMethod = eapMethod
        entry.eapIdentity = eapIdentity
        entry.eapAnonymous = eapAnonymous
        entry.eapDomain = eapDomain
        entry.eapCaCert = eapCaCert
    }
}

@Composable
private fun WifiChipRow(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(selected = selected == option, onClick = { onSelect(option) }, label = { Text(option, maxLines = 1) })
            }
        }
    }
}

@Composable
private fun WifiConfigContent(
    draft: WifiConfigDraft, ssidEditable: Boolean, securityEditable: Boolean,
    onScanQr: () -> Unit, onPickSecurity: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (draft.security == "WEP") {
            Text("WEP is not secure and is not recommended.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                draft.ssid, { draft.ssid = it }, singleLine = true, enabled = ssidEditable,
                label = { Text("Network name*") },
                supportingText = { if (draft.ssid.isEmpty()) Text("*required") },
                trailingIcon = if (draft.ssid.isNotEmpty() && ssidEditable) {
                    {
                        IconButton(onClick = { draft.ssid = "" }) { HuiSymbol("close", size = 20.dp) }
                    }
                } else null,
                modifier = Modifier.weight(1f).semantics { contentDescription = "Network name" },
            )
            IconButton(onClick = onScanQr, modifier = Modifier.semantics { contentDescription = "Scan QR code" }) {
                HuiSymbol("qr_code_scanner")
            }
        }
        if (draft.ssid.length > 32) {
            Text("Network name is too long.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Column {
            Text("Security", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(enabled = securityEditable) { onPickSecurity() }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .semantics { contentDescription = "Security" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(draft.security, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                if (securityEditable) HuiSymbol("arrow_drop_down", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (draft.enterprise) {
            WifiChipRow("EAP method", listOf("PEAP", "TTLS", "TLS"), draft.eapMethod) { draft.eapMethod = it }
            WifiChipRow("CA certificate", listOf("Use system certificates", "None"), draft.eapCaCert) { draft.eapCaCert = it }
            OutlinedTextField(draft.eapIdentity, { draft.eapIdentity = it }, singleLine = true, label = { Text("Identity") },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Identity" })
            OutlinedTextField(draft.eapAnonymous, { draft.eapAnonymous = it }, singleLine = true, label = { Text("Anonymous identity") },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Anonymous identity" })
            OutlinedTextField(draft.eapDomain, { draft.eapDomain = it }, singleLine = true, label = { Text("Domain") },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Domain" })
        }
        if (draft.secured) {
            OutlinedTextField(
                draft.password, { draft.password = it }, singleLine = true,
                label = { Text("Password*") },
                supportingText = { if (draft.password.isEmpty()) Text("*required") },
                visualTransformation = if (draft.showPassword) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { draft.showPassword = !draft.showPassword },
                        modifier = Modifier.semantics { contentDescription = "Show password" }) {
                        HuiSymbol(if (draft.showPassword) "visibility_off" else "visibility")
                    }
                },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Password" },
            )
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { draft.advancedExpanded = !draft.advancedExpanded }
                .padding(16.dp)
                .semantics { contentDescription = "Drop down list Advanced Options" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Advanced options", Modifier.weight(1f), style = MaterialTheme.typography.titleMediumEmphasized)
            HuiSymbol(if (draft.advancedExpanded) "expand_less" else "expand_more", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (draft.advancedExpanded) {
            WifiChipRow("Hidden network", listOf("No", "Yes"), if (draft.hiddenNetwork) "Yes" else "No") { draft.hiddenNetwork = it == "Yes" }
            WifiChipRow("Metered", listOf("Detect automatically", "Treat as metered", "Treat as unmetered"), draft.metered) { draft.metered = it }
            WifiChipRow("Proxy", listOf("None", "Manual", "Proxy Auto-Config"), draft.proxy) { draft.proxy = it }
            when (draft.proxy) {
                "Manual" -> {
                    OutlinedTextField(draft.proxyHost, { draft.proxyHost = it }, singleLine = true, label = { Text("Proxy host name") },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Proxy host name" })
                    OutlinedTextField(draft.proxyPort, { draft.proxyPort = it.filter(Char::isDigit) }, singleLine = true, label = { Text("Proxy port") },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Proxy port" })
                    OutlinedTextField(draft.proxyBypass, { draft.proxyBypass = it }, singleLine = true, label = { Text("Bypass proxy for") },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Bypass proxy for" })
                }
                "Proxy Auto-Config" -> {
                    OutlinedTextField(draft.proxyPacUrl, { draft.proxyPacUrl = it }, singleLine = true, label = { Text("Proxy PAC URL") },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Proxy PAC URL" })
                }
            }
            WifiChipRow("IP settings", listOf("DHCP", "Static"), draft.ipSettings) { draft.ipSettings = it }
            if (draft.ipSettings == "Static") {
                OutlinedTextField(draft.staticIp, { draft.staticIp = it }, singleLine = true, label = { Text("IP address") },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "IP address" })
                OutlinedTextField(draft.gateway, { draft.gateway = it }, singleLine = true, label = { Text("Gateway") },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Gateway" })
                OutlinedTextField(draft.prefixLength, { draft.prefixLength = it.filter(Char::isDigit) }, singleLine = true, label = { Text("Network prefix length") },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Network prefix length" })
                OutlinedTextField(draft.dns1, { draft.dns1 = it }, singleLine = true, label = { Text("DNS 1") },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "DNS 1" })
                OutlinedTextField(draft.dns2, { draft.dns2 = it }, singleLine = true, label = { Text("DNS 2") },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "DNS 2" })
            }
            WifiChipRow("Privacy", listOf("Use randomized MAC", "Use device MAC"), draft.privacy) { draft.privacy = it }
            WifiChipRow("DHCP", listOf("Send device name to network", "Don't send device name to network"),
                if (draft.dhcpSendName) "Send device name to network" else "Don't send device name to network") { draft.dhcpSendName = it.startsWith("Send") }
        }
    }
}

@Composable
fun SettingsScreen(state: SettingsState, system: SystemUiState, onBack: () -> Unit, onWallpaper: () -> Unit, embedded: Boolean = false) {
    val page = state.page
    var pendingLockMode by remember { mutableStateOf<SecurityMode?>(null) }
    var showUsbDialog by remember { mutableStateOf(false) }
    var editingDeviceName by remember { mutableStateOf(false) }
    var forceStopAppId by remember { mutableStateOf<String?>(null) }
    var clearStorageAppId by remember { mutableStateOf<String?>(null) }
    var defaultPickerRole by remember { mutableStateOf<String?>(null) }
    var showAddNetwork by remember { mutableStateOf(false) }
    var connectPasswordSsid by remember { mutableStateOf<String?>(null) }
    var forgetSsid by remember { mutableStateOf<String?>(null) }
    var radioPicker by remember { mutableStateOf<RadioPicker?>(null) }
    var textEditor by remember { mutableStateOf<TextEditor?>(null) }
    var resetKind by remember { mutableStateOf<String?>(null) }
    var showDateDialog by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }

    // Shared-radio sync: turning Wi-Fi off drops the connection; turning it on
    // auto-connects the first saved network (Android Wi-Fi service behavior).
    LaunchedEffect(system.wifi) {
        if (!system.wifi) state.network.disconnect()
        else if (state.network.connectedSsid == null && state.network.wifiAutoConnect) state.network.connectFirstSaved()
    }

    // Page ground is surfaceContainer with surfaceBright group cards on top
    // (reference Settings pages: lavender-grey ground, near-white cards; with
    // the default surface ground the cards are invisible in light theme).
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(top = if (embedded) 0.dp else 40.dp)
        ) {
            if (page == "home") {
                SettingsSearchBar(state)
            } else {
                // Collapsing toolbar is inside the scroll content below (needs list offset);
                // the bar itself is rendered over the list in SettingsPageScaffold.
            }
            SettingsPageScaffold(
                state = state, system = system, page = page,
                onBack = { if (!state.back()) onBack() },
                onWallpaper = onWallpaper,
                onLockMode = { pendingLockMode = it },
                onUsbConfig = { showUsbDialog = true },
                onEditDeviceName = { editingDeviceName = true },
                onForceStop = { forceStopAppId = it },
                onClearStorage = { clearStorageAppId = it },
                onPickDefault = { defaultPickerRole = it },
                onAddNetwork = { showAddNetwork = true },
                onConnectSecured = { connectPasswordSsid = it },
                onForget = { forgetSsid = it },
                onRadioPicker = { radioPicker = it },
                onTextEditor = { textEditor = it },
                onReset = { resetKind = it },
                onShowDate = { showDateDialog = true },
                onShowTime = { showTimeDialog = true },
                modifier = Modifier.weight(1f),
            )
        }
    }

    pendingLockMode?.let { mode ->
        AlertDialog(
            onDismissRequest = { pendingLockMode = null },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text("Screen lock") },
            text = { Text("Set screen lock to ${mode.name.lowercase().replaceFirstChar { it.uppercase() }}? The current preview credential stays the same until changed on the lock screen.") },
            confirmButton = {
                TextButton(onClick = {
                    system.securityMode = mode
                    system.toast = "Screen lock changed"
                    pendingLockMode = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pendingLockMode = null }) { Text("Cancel") } },
        )
    }
    if (showUsbDialog) {
        val options = listOf("No data transfer", "File transfer", "USB tethering", "PTP", "MIDI")
        AlertDialog(
            onDismissRequest = { showUsbDialog = false },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text("USB configuration") },
            text = {
                Column {
                    options.forEach { option ->
                        Row(Modifier.fillMaxWidth().clickable { system.usbMode = option }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(system.usbMode == option, { system.usbMode = option })
                            Text(option, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showUsbDialog = false }) { Text("OK") } },
        )
    }
    if (editingDeviceName) {
        var text by remember(system.deviceName) { mutableStateOf(system.deviceName) }
        AlertDialog(
            onDismissRequest = { editingDeviceName = false },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text("Device name") },
            text = {
                OutlinedTextField(text, { text = it.take(64) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Device name" })
            },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) system.deviceName = text.trim()
                    editingDeviceName = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { editingDeviceName = false }) { Text("Cancel") } },
        )
    }
    // AppInfoBase force-stop confirmation (`force_stop_dlg_title/text` in strings.xml).
    forceStopAppId?.let { appId ->
        val app = state.appCatalog.byId(appId)
        if (app != null) {
            AlertDialog(
                onDismissRequest = { forceStopAppId = null },
                shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
                title = { Text("Force stop?") },
                text = { Text("If you force stop an app, it may misbehave.") },
                confirmButton = {
                    TextButton(onClick = { app.forceStopped = true; forceStopAppId = null }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { forceStopAppId = null }) { Text("Cancel") } },
            )
        }
    }
    clearStorageAppId?.let { appId ->
        val app = state.appCatalog.byId(appId)
        if (app != null) {
            AlertDialog(
                onDismissRequest = { clearStorageAppId = null },
                shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
                title = { Text("Clear storage?") },
                text = { Text("Delete all stored data for ${app.label} in this preview?") },
                confirmButton = {
                    TextButton(onClick = { app.dataSizeMb = 0.0; app.cacheSizeMb = 0.0; clearStorageAppId = null }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { clearStorageAppId = null }) { Text("Cancel") } },
            )
        }
    }
    defaultPickerRole?.let { role ->
        val candidates = defaultAppCandidates[role] ?: emptyList()
        val roleTitle = defaultAppRoles[role] ?: role
        AlertDialog(
            onDismissRequest = { defaultPickerRole = null },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text(roleTitle) },
            text = {
                Column {
                    candidates.forEach { appId ->
                        val app = state.appCatalog.byId(appId)
                        if (app != null) {
                            Row(Modifier.fillMaxWidth().clickable { state.appCatalog.defaultApps[role] = appId }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(state.appCatalog.defaultApps[role] == appId, { state.appCatalog.defaultApps[role] = appId })
                                Text(app.label, Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { defaultPickerRole = null }) { Text("OK") } },
        )
    }
    // Wi-Fi config dialogs (`wifi_network_config.xml` via `wifi_dialog.xml`):
    // SSID TextInputLayout + QR scan button, Security spinner, EAP/password
    // security fields, collapsible Advanced (hidden/metered/proxy/IP/privacy).
    connectPasswordSsid?.let { ssid ->
        val entry = state.network.entry(ssid)
        val draft = remember(ssid) { WifiConfigDraft().also { it.fromEntry(entry) } }
        AlertDialog(
            onDismissRequest = { connectPasswordSsid = null },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text(ssid) },
            text = { WifiConfigContent(draft, ssidEditable = false, securityEditable = false, onScanQr = { system.toast = "QR scanning is unavailable in this preview" }, onPickSecurity = {}) },
            confirmButton = {
                TextButton(enabled = draft.valid, onClick = {
                    entry?.let { draft.applyTo(it) }
                    state.network.connect(ssid, draft.password.takeIf { draft.secured })
                    connectPasswordSsid = null
                }) { Text("Connect") }
            },
            dismissButton = { TextButton(onClick = { connectPasswordSsid = null }) { Text("Cancel") } },
        )
    }
    // Forget confirmation (`wifi_forget_dialog_title` = "Forget network?").
    forgetSsid?.let { ssid ->
        AlertDialog(
            onDismissRequest = { forgetSsid = null },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text("Forget network?") },
            text = { Text("Forget $ssid?") },
            confirmButton = {
                TextButton(onClick = {
                    state.network.forget(ssid)
                    system.toast = "Network forgotten"
                    forgetSsid = null
                    if (state.page == "networkDetail") state.back()
                }) { Text("Forget") }
            },
            dismissButton = { TextButton(onClick = { forgetSsid = null }) { Text("Cancel") } },
        )
    }
    // Add network dialog (`wifi_add_network` = "Add network").
    if (showAddNetwork) {
        val draft = remember { WifiConfigDraft() }
        AlertDialog(
            onDismissRequest = { showAddNetwork = false },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text("Add network") },
            text = {
                WifiConfigContent(draft, ssidEditable = true, securityEditable = true,
                    onScanQr = { system.toast = "QR scanning is unavailable in this preview" },
                    onPickSecurity = {
                        radioPicker = RadioPicker("Security", wifiSecurityTypes, { draft.security }) { draft.security = it }
                    })
            },
            confirmButton = {
                TextButton(enabled = draft.valid, onClick = {
                    val name = draft.ssid.trim()
                    val existing = state.network.entry(name)
                    if (existing == null) {
                        val created = WifiNetworkState(name, draft.storedSecurity(), 3, savedIn = true)
                        draft.applyTo(created)
                        state.network.networks.add(created)
                    } else {
                        draft.applyTo(existing)
                    }
                    if (system.wifi) state.network.connect(name, draft.password.takeIf { draft.secured })
                    showAddNetwork = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddNetwork = false }) { Text("Cancel") } },
        )
    }
    // Generic single-choice picker (preferred network type, hotspot band, Private DNS mode).
    radioPicker?.let { picker ->
        AlertDialog(
            onDismissRequest = { radioPicker = null },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text(picker.title) },
            text = {
                Column {
                    picker.options.forEach { option ->
                        Row(Modifier.fillMaxWidth().clickable { picker.onSelect(option) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(picker.selected() == option, { picker.onSelect(option) })
                            Text(option, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { radioPicker = null }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { radioPicker = null }) { Text("Cancel") } },
        )
    }
    // Generic text-input editor (SIM name, hotspot name/password, Private DNS hostname).
    textEditor?.let { editor ->
        var text by remember(editor.title, editor.initial) { mutableStateOf(editor.initial) }
        AlertDialog(
            onDismissRequest = { textEditor = null },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text(editor.title) },
            text = {
                OutlinedTextField(text, { text = it.take(64) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = editor.title })
            },
            confirmButton = {
                TextButton(onClick = { editor.onSave(text.trim()); textEditor = null }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { textEditor = null }) { Text("Cancel") } },
        )
    }
    // Reset confirmations (strings `reset_*` in pinned strings.xml; factory text is local-preview functional).
    resetKind?.let { kind ->
        val (title, body, button) = when (kind) {
            "wifi" -> Triple("Reset?", "Reset all network settings? You can\u2019t undo this action.", "Reset settings")
            "mobile" -> Triple("Reset Mobile Network Settings?", "This will reset all mobile network settings", "Reset settings")
            "apps" -> Triple("Reset app preferences?",
                "This will reset all preferences for disabled apps, disabled app notifications, default applications for actions, background data restrictions for apps, any permission restrictions, and battery usage settings. You will not lose any app data.",
                "Reset apps")
            else -> Triple("Erase all data?", "This will erase all preview data and reset this preview to its initial state. This can\u2019t be undone.", "Erase all data")
        }
        AlertDialog(
            onDismissRequest = { resetKind = null },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                TextButton(onClick = {
                    when (kind) {
                        "wifi" -> {
                            state.network.resetWifiBluetooth()
                            system.bluetooth = false
                            system.hotspot = false
                            if (!system.wifi) system.wifi = true
                            system.toast = "Bluetooth & Wi\u2011Fi have been reset"
                        }
                        "mobile" -> {
                            state.network.resetMobile()
                            system.mobileData = true
                            system.toast = "Network settings have been reset"
                        }
                        "apps" -> {
                            state.appCatalog.resetAppPreferences()
                            state.network.dataSaverAllowlist.clear()
                            system.toast = "App preferences reset"
                        }
                        else -> resetAllPreview(state, system)
                    }
                    resetKind = null
                }) { Text(button) }
            },
            dismissButton = { TextButton(onClick = { resetKind = null }) { Text("Cancel") } },
        )
    }
    // Date & time dialogs (`date_time_set_date_title` = "Date", `date_time_set_time_title` = "Time").
    if (showDateDialog) {
        val base = system.effectiveNow(java.time.LocalDateTime.now(java.time.ZoneId.of(state.systemSettings.timeZoneId)))
        var year by remember { mutableStateOf(base.year.toString()) }
        var month by remember { mutableStateOf(base.monthValue.toString()) }
        var day by remember { mutableStateOf(base.dayOfMonth.toString()) }
        val parsed = remember(year, month, day) {
            runCatching { java.time.LocalDate.of(year.toInt(), month.toInt(), day.toInt()) }.getOrNull()
        }
        AlertDialog(
            onDismissRequest = { showDateDialog = false },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text("Date") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(year, { year = it.filter(Char::isDigit).take(4) }, singleLine = true, label = { Text("Year") },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Year" })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(month, { month = it.filter(Char::isDigit).take(2) }, singleLine = true, label = { Text("Month") },
                            modifier = Modifier.weight(1f).semantics { contentDescription = "Month" })
                        OutlinedTextField(day, { day = it.filter(Char::isDigit).take(2) }, singleLine = true, label = { Text("Day") },
                            modifier = Modifier.weight(1f).semantics { contentDescription = "Day" })
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = parsed != null, onClick = {
                    val date = parsed!!
                    val current = system.effectiveNow(java.time.LocalDateTime.now(java.time.ZoneId.of(state.systemSettings.timeZoneId)))
                    if (state.systemSettings.autoTime) state.systemSettings.autoTime = false
                    system.setManualClock(current.with(date))
                    showDateDialog = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDateDialog = false }) { Text("Cancel") } },
        )
    }
    if (showTimeDialog) {
        val base = system.effectiveNow(java.time.LocalDateTime.now(java.time.ZoneId.of(state.systemSettings.timeZoneId)))
        var hour by remember { mutableStateOf(base.hour.toString()) }
        var minute by remember { mutableStateOf(base.minute.toString().padStart(2, '0')) }
        val valid = (hour.toIntOrNull() ?: -1) in 0..23 && (minute.toIntOrNull() ?: -1) in 0..59
        AlertDialog(
            onDismissRequest = { showTimeDialog = false },
            shape = RoundedCornerShape(SettingsDimens.dialogCornerRadius),
            title = { Text("Time") },
            text = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(hour, { hour = it.filter(Char::isDigit).take(2) }, singleLine = true, label = { Text("Hour") },
                        modifier = Modifier.weight(1f).semantics { contentDescription = "Hour" })
                    OutlinedTextField(minute, { minute = it.filter(Char::isDigit).take(2) }, singleLine = true, label = { Text("Minute") },
                        modifier = Modifier.weight(1f).semantics { contentDescription = "Minute" })
                }
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = {
                    val current = system.effectiveNow(java.time.LocalDateTime.now(java.time.ZoneId.of(state.systemSettings.timeZoneId)))
                    if (state.systemSettings.autoTime) state.systemSettings.autoTime = false
                    system.setManualClock(current.withHour(hour.toInt()).withMinute(minute.toInt()).withSecond(0).withNano(0))
                    showTimeDialog = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimeDialog = false }) { Text("Cancel") } },
        )
    }
}

private fun resetAllPreview(state: SettingsState, system: SystemUiState) {
    system.clearManualClock()
    state.systemSettings.reset()
    state.display.reset()
    state.sound.reset()
    state.notificationsState.reset()
    state.accessibilityState.reset()
    state.locationState.reset()
    state.securityState.reset()
    state.network.resetAll()
    state.appCatalog.resetAppPreferences()
    state.stack.clear()
    state.contactsStorageTarget = "Device only"
    state.appAspectRatios.clear(); state.appAspectRatios["browser"] = "16:9"
    state.showSuggestions = true
    state.query = ""
    state.highlightKey = null
    state.selectedAppId = null
    state.selectedSsid = null
    state.selectedApnIndex = null
    state.selectedVpnIndex = null
    system.wifi = true; system.mobileData = true; system.bluetooth = false; system.airplane = false
    system.hotspot = false; system.dnd = false; system.batterySaver = false; system.autoRotate = false
    system.location = true; system.flashlight = false; system.screenRecording = false
    system.brightness = .72f; system.adaptiveBrightness = false
    system.mediaVolume = .6f; system.ringVolume = .75f; system.notificationVolume = .75f
    system.callVolume = .7f; system.assistantVolume = .6f; system.alarmVolume = .8f; system.ringerMode = "Ring"
    system.darkTheme = false; system.fontScale = 1f; system.displayScale = 1f
    system.animationScale = 1f; system.windowAnimationScale = 1f; system.transitionAnimationScale = 1f
    system.removeAnimations = false; system.highContrast = false; system.rtl = false
    system.gestureNavigation = true; system.showNotificationContent = true
    system.usbDebugging = false; system.oemUnlocking = false; system.keepScreenOn = false
    system.wirelessDebugging = false; system.showTaps = false
    system.developerOptions = false; system.buildTaps = 0
    system.usbMode = "No data transfer"; system.layoutBounds = false; system.pointerLocation = false
    system.clockStyle = 0; system.alwaysOn = false; system.deviceName = "Pixel 10"
    system.showBatteryPercentage = false
    system.notificationHistoryEnabled = true; system.securityMode = SecurityMode.SWIPE
    system.tiles.clear()
    system.tiles.addAll(listOf("internet", "bluetooth", "flashlight", "dnd", "airplane", "battery", "dark", "rotate"))
    system.compactTiles.clear()
    system.notifications.clear()
    system.toast = "Preview reset to initial state"
}

/**
 * Homepage search bar (`search_bar.xml` SearchBarStyle_v2): a button that opens
 * the SettingsIntelligence search activity (dedicated search page here).
 */
@Composable
private fun SettingsSearchBar(state: SettingsState) {
    Box(Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.searchBarHorizontalPadding,
        vertical = SettingsDimens.searchBarContainerTopPadding)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = SettingsDimens.searchBarMinHeight)
                .clip(RoundedCornerShape(SettingsDimens.searchBarCornerRadius))
                // Reference capture (API 36 emulator, Settings home): search bar fill is white.
                .background(MaterialTheme.colorScheme.surfaceBright)
                .border(SettingsDimens.searchBarStrokeWidth, MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(SettingsDimens.searchBarCornerRadius))
                .clickable { state.open("search") }
                .padding(horizontal = SettingsDimens.searchBarInnerPadding)
                .semantics { contentDescription = "Search settings" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HuiSymbol("search", size = SettingsDimens.searchBarIconSize, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Search Settings", maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(start = SettingsDimens.searchBarTitleMarginStart),
                style = TextStyle(fontSize = SettingsDimens.searchBarTextSize, lineHeight = SettingsDimens.searchBarTextSize * 1.4f))
        }
    }
}

private fun rankedSearchEntries(query: String): List<SearchEntry> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    return searchIndex.mapNotNull { entry ->
        val score = when {
            entry.title.startsWith(q, ignoreCase = true) -> 0
            entry.title.contains(q, ignoreCase = true) -> 1
            entry.keywords.contains(q, ignoreCase = true) -> 2
            else -> -1
        }
        if (score >= 0) entry to score else null
    }.sortedBy { it.second }.map { it.first }
}

@Composable
private fun SettingsPageScaffold(
    state: SettingsState, system: SystemUiState, page: String, onBack: () -> Unit,
    onWallpaper: () -> Unit, onLockMode: (SecurityMode) -> Unit, onUsbConfig: () -> Unit,
    onEditDeviceName: () -> Unit, onForceStop: (String) -> Unit, onClearStorage: (String) -> Unit,
    onPickDefault: (String) -> Unit, onAddNetwork: () -> Unit, onConnectSecured: (String) -> Unit,
    onForget: (String) -> Unit, onRadioPicker: (RadioPicker) -> Unit, onTextEditor: (TextEditor) -> Unit,
    onReset: (String) -> Unit, onShowDate: () -> Unit, onShowTime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Per-page list states retained across navigation (AOSP keeps a RecyclerView per fragment).
    val listStates = remember { mutableMapOf<String, LazyListState>() }
    fun listStateFor(p: String): LazyListState = listStates.getOrPut(p) { LazyListState() }
    // Header fraction/snap lives inside PageList so the toolbar slides with its
    // page during transitions (AOSP: toolbar is part of the transitioning activity).
    // Page transitions from frameworks/base activity anims, driven manually so the
    // incoming page is opaque and on top (AnimatedContent draws the exiting page
    // over it, garbling both during the slide): incoming slides 96dp over 450ms
    // fast_out_extra_slow_in and fades in (50ms delay, 83ms, linear); outgoing
    // slides the opposite way and fades out on the close spec (35ms delay, 83ms).
    // Durations scale with the shared animation scale.
    val animScale = system.effectiveAnimationScale
    val slidePx = with(LocalDensity.current) { 96.dp.toPx() }
    val stackSize = state.stack.size
    var lastStackSize by remember { mutableIntStateOf(stackSize) }
    val forward = stackSize >= lastStackSize
    SideEffect { lastStackSize = stackSize }
    fun scaled(ms: Int): Int = (ms * animScale).toInt()
    var displayedPage by remember { mutableStateOf(page) }
    var previousPage by remember { mutableStateOf<String?>(null) }
    var transitionForward by remember { mutableStateOf(true) }
    val slideProgress = remember { androidx.compose.animation.core.Animatable(1f) }
    val fadeInProgress = remember { androidx.compose.animation.core.Animatable(1f) }
    val fadeOutProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(page) {
        if (page != displayedPage) {
            transitionForward = forward
            previousPage = displayedPage
            displayedPage = page
            slideProgress.snapTo(0f)
            fadeInProgress.snapTo(0f)
            fadeOutProgress.snapTo(0f)
            kotlinx.coroutines.coroutineScope {
                launch { slideProgress.animateTo(1f, tween(scaled(450), easing = com.hui.tokens.motion.AospInterpolators.FastOutExtraSlowIn)) }
                launch { fadeInProgress.animateTo(1f, tween(scaled(83), delayMillis = scaled(50), easing = androidx.compose.animation.core.LinearEasing)) }
                launch { fadeOutProgress.animateTo(1f, tween(scaled(83), delayMillis = scaled(35), easing = androidx.compose.animation.core.LinearEasing)) }
                launch {
                    kotlinx.coroutines.delay(scaled(450).toLong())
                    previousPage = null
                }
            }
        }
    }

    @Composable
    fun PageList(targetPage: String) {
        val targetListState = listStateFor(targetPage)
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = targetListState,
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(
                    top = if (targetPage == "home") 0.dp else SettingsDimens.toolbarCollapsedHeight,
                    bottom = SettingsDimens.listBottomPadding,
                ),
            ) {
                if (targetPage != "home") {
                    item(key = "toolbarExpanded") {
                        Spacer(Modifier.height(SettingsDimens.toolbarExpandedHeight - SettingsDimens.toolbarCollapsedHeight))
                    }
                }
                settingsContent(state, system, targetPage, onWallpaper, onLockMode, onUsbConfig, onEditDeviceName, onForceStop, onClearStorage, onPickDefault, onAddNetwork, onConnectSecured, onForget, onRadioPicker, onTextEditor, onReset, onShowDate, onShowTime)
            }
            if (targetPage != "home") {
                val collapsePx = with(LocalDensity.current) { 137.dp.toPx() } // settingslib_scrim_visible_height_trigger
                val liveFraction by remember(targetListState, collapsePx) {
                    derivedStateOf {
                        if (targetListState.firstVisibleItemIndex > 0) 1f
                        else (targetListState.firstVisibleItemScrollOffset / collapsePx).coerceIn(0f, 1f)
                    }
                }
                var pinnedFraction by remember(targetListState) { mutableStateOf<Float?>(null) }
                LaunchedEffect(targetListState.isScrollInProgress) {
                    pinnedFraction = if (targetListState.isScrollInProgress) null else if (liveFraction > 0.5f) 1f else 0f
                }
                val headerFraction by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = pinnedFraction ?: liveFraction,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = if (pinnedFraction != null) (180 * system.effectiveAnimationScale).toInt() else 0,
                        easing = com.hui.tokens.motion.AospInterpolators.Emphasized,
                    ),
                    label = "toolbarCollapseSnap",
                )
                CollapsingHeader(pageTitle(targetPage, state), headerFraction, onBack)
            }
        }
    }

    Box(modifier.fillMaxSize().clipToBounds()) {
        previousPage?.let { prev ->
            val dirSign = if (transitionForward) -1f else 1f
            Box(
                Modifier.fillMaxSize()
                    .offset { androidx.compose.ui.unit.IntOffset((dirSign * slidePx * slideProgress.value).toInt(), 0) }
                    .alpha(1f - fadeOutProgress.value)
                    .zIndex(0f),
            ) {
                PageList(prev)
            }
        }
        val inDirSign = if (transitionForward) 1f else -1f
        Box(
            Modifier.fillMaxSize()
                .offset { androidx.compose.ui.unit.IntOffset((inDirSign * slidePx * (1f - slideProgress.value)).toInt(), 0) }
                .alpha(fadeInProgress.value)
                .zIndex(1f),
        ) {
            PageList(displayedPage)
        }
    }
}

@Composable
private fun CollapsingHeader(title: String, fraction: Float, onBack: () -> Unit) {
    val expandedExtra = SettingsDimens.toolbarExpandedHeight - SettingsDimens.toolbarCollapsedHeight
    Box(
        Modifier.fillMaxWidth()
            .height(SettingsDimens.toolbarCollapsedHeight + expandedExtra * (1f - fraction))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = fraction)),
    ) {
        Row(Modifier.fillMaxWidth().height(SettingsDimens.toolbarCollapsedHeight), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(SettingsDimens.toolbarBackButtonSize)) {
                HuiSymbol("arrow_back", size = SettingsDimens.toolbarBackIconSize)
            }
            Text(title, maxLines = 1, modifier = Modifier.alpha(fraction).padding(end = SettingsDimens.toolbarTitlePaddingEnd),
                style = MaterialTheme.typography.titleLargeEmphasized)
        }
        if (fraction < 1f) {
            Text(title, maxLines = 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).alpha(1f - fraction)
                    .padding(start = SettingsDimens.toolbarExpandedTitleMarginStart,
                        end = SettingsDimens.toolbarExpandedTitleMarginEnd,
                        bottom = SettingsDimens.toolbarExpandedTitleMarginBottom),
                style = MaterialTheme.typography.displaySmallEmphasized)
        }
    }
}

/* ---------------------------------- rows ---------------------------------- */

private fun shapeFor(index: Int, count: Int): Shape = when {
    count == 1 -> RoundedCornerShape(SettingsCorner.preference)
    index == 0 -> RoundedCornerShape(topStart = SettingsCorner.preference, topEnd = SettingsCorner.preference,
        bottomStart = SettingsCorner.extraSmall2, bottomEnd = SettingsCorner.extraSmall2)
    index == count - 1 -> RoundedCornerShape(topStart = SettingsCorner.extraSmall2, topEnd = SettingsCorner.extraSmall2,
        bottomStart = SettingsCorner.preference, bottomEnd = SettingsCorner.preference)
    else -> RoundedCornerShape(SettingsCorner.extraSmall2)
}

@Composable
private fun GroupCard(rows: List<@Composable (Shape) -> Unit>) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.groupCardMarginHorizontal),
        verticalArrangement = Arrangement.spacedBy(SettingsDimens.groupItemSpacing),
    ) {
        rows.forEachIndexed { index, row -> row(shapeFor(index, rows.size)) }
    }
}

/** Homepage `ic_homepage_*` layered tile: 40dp adaptive-shape bg + 24dp glyph (dashboard_tile dimens). */
@Composable
private fun HomepageIconTile(symbol: String, bucket: SettingsPalette.Bucket) {
    val dark = MaterialTheme.colorScheme.background.luminanceIsDark()
    Box(Modifier.size(SettingsDimens.iconFrameSize).clip(RoundedCornerShape(SettingsCorner.medium))
        .background(SettingsPalette.background(bucket, dark)), contentAlignment = Alignment.Center) {
        HuiSymbol(symbol, size = SettingsDimens.searchBarIconSize, tint = SettingsPalette.foreground(bucket))
    }
}

private fun Color.luminanceIsDark(): Boolean {
    val lum = 0.299f * red + 0.587f * green + 0.114f * blue
    return lum < 0.5f
}

/**
 * Expressive preference row, framed per `styles_preference_expressive.xml` (v36):
 * root minHeight 72dp with 16dp start/end (`listPreferredItemPadding`), icon frame
 * 40dp min with 12dp end margin and plain glyph tint (subpages), text frame
 * 16dp vertical / 16dp end padding, title `textAppearanceListItem` (16sp regular,
 * maxLines 2; homepage singleLine) and summary list-item-secondary (14sp, maxLines 10;
 * homepage 4). Homepage rows instead use the palette tile + 16dp frame start padding
 * per `homepage_preference_expressive.xml`.
 */
@Composable
private fun PrefRow(
    shape: Shape, title: String, subtitle: String? = null, symbol: String? = null,
    bucket: SettingsPalette.Bucket? = null, enabled: Boolean = true, highlighted: Boolean = false,
    homepage: Boolean = false,
    trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit,
) {
    val bg = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceBright
    Row(
        Modifier.fillMaxWidth().heightIn(min = SettingsDimens.preferenceMinHeight)
            .clip(shape).background(bg)
            .clickable(enabled = enabled) { onClick() }
            .padding(start = SettingsDimens.listPreferredItemPadding, end = SettingsDimens.listPreferredItemPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (symbol != null) {
            if (homepage && bucket != null) {
                Box(Modifier.padding(start = SettingsDimens.homepageIconFramePaddingStart)) {
                    HomepageIconTile(symbol, bucket)
                }
            } else {
                Box(Modifier.size(SettingsDimens.iconFrameSize), contentAlignment = Alignment.Center) {
                    HuiSymbol(symbol, size = SettingsDimens.searchBarIconSize, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(SettingsDimens.iconFrameMarginEnd))
            }
        }
        Column(
            Modifier.weight(1f).heightIn(min = SettingsDimens.textFrameMinHeight).padding(
                start = if (homepage && symbol != null) SettingsDimens.homepageTextPaddingStart else 0.dp,
                end = 16.dp, top = SettingsDimens.textFramePaddingVertical, bottom = SettingsDimens.textFramePaddingVertical,
            ),
        ) {
            Text(title, maxLines = if (homepage) 1 else 2, overflow = TextOverflow.Ellipsis,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (homepage) 4 else 10, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (trailing != null) Box(Modifier.widthIn(min = SettingsDimens.widgetFrameMinWidth)) { trailing() }
    }
}

/**
 * Titled preference-category header (`ExpressivePreferenceCategory*Style`):
 * root top padding 16dp + relative top/bottom 8dp, text inset 16+8=24dp from
 * the list edge, DeviceDefault.Medium (≈ titleSmall) title.
 */
@Composable
private fun CategoryHeader(title: String) {
    Text(title, Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun SwitchRow(shape: Shape, title: String, checked: Boolean, enabled: Boolean = true, highlighted: Boolean = false, summary: String? = null, onChange: (Boolean) -> Unit) {
    PrefRow(shape, title, subtitle = summary, symbol = null, enabled = enabled, highlighted = highlighted, onClick = { onChange(!checked) },
        trailing = { Switch(checked, onChange, enabled = enabled, modifier = Modifier.semantics { contentDescription = title }) })
}

@Composable
fun PreferenceRow(title: String, subtitle: String, symbol: String, onClick: () -> Unit) {
    PrefRow(RoundedCornerShape(SettingsCorner.extraSmall2), title, subtitle, symbol, null, onClick = onClick)
}

@Composable
private fun RadioRow(shape: Shape, title: String, selected: Boolean, highlighted: Boolean = false, onClick: () -> Unit) {
    PrefRow(shape, title, symbol = null, highlighted = highlighted, onClick = onClick,
        trailing = { RadioButton(selected, onClick) })
}

@Composable
private fun FooterText(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.groupCardMarginHorizontal, vertical = 8.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun LabeledSliderRow(shape: Shape, title: String, value: Float, highlighted: Boolean = false, symbol: String? = null, change: (Float) -> Unit) {
    val bg = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceBright
    Row(
        Modifier.fillMaxWidth().clip(shape).background(bg)
            .padding(start = SettingsDimens.listPreferredItemPadding, end = SettingsDimens.listPreferredItemPadding, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (symbol != null) {
            Box(Modifier.size(SettingsDimens.iconFrameSize), contentAlignment = Alignment.Center) {
                HuiSymbol(symbol, size = SettingsDimens.searchBarIconSize, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(SettingsDimens.iconFrameMarginEnd))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Slider(value, change, modifier = Modifier.semantics { contentDescription = "$title slider" })
        }
    }
}

/* --------------------------------- content --------------------------------- */

private fun androidx.compose.foundation.lazy.LazyListScope.settingsContent(
    state: SettingsState, system: SystemUiState, page: String,
    onWallpaper: () -> Unit, onLockMode: (SecurityMode) -> Unit,
    onUsbConfig: () -> Unit, onEditDeviceName: () -> Unit,
    onForceStop: (String) -> Unit, onClearStorage: (String) -> Unit, onPickDefault: (String) -> Unit,
    onAddNetwork: () -> Unit, onConnectSecured: (String) -> Unit, onForget: (String) -> Unit,
    onRadioPicker: (RadioPicker) -> Unit, onTextEditor: (TextEditor) -> Unit,
    onReset: (String) -> Unit, onShowDate: () -> Unit, onShowTime: () -> Unit,
) {
    when (page) {
        "home" -> homeContent(state, system, onWallpaper)
        "network" -> networkContent(state, system)
        "wifi" -> wifiContent(state, system, onAddNetwork, onConnectSecured)
        "networkDetail" -> networkDetailContent(state, system, onForget)
        "mobile" -> mobileContent(state, system, onRadioPicker, onTextEditor)
        "apnList" -> apnListContent(state, system)
        "apnEdit" -> apnEditContent(state, system)
        "hotspot" -> hotspotContent(state, system, onRadioPicker, onTextEditor)
        "vpn" -> vpnContent(state, system)
        "vpnEdit" -> vpnEditContent(state, system)
        "privateDns" -> privateDnsContent(state, system, onRadioPicker, onTextEditor)
        "dataSaver" -> dataSaverContent(state, system)
        "adaptiveConnectivity" -> adaptiveConnectivityContent(state, system)
        "devices" -> connectedDevicesContent(state, system, onUsbConfig)
        "bluetooth" -> bluetoothContent(state, system)
        "btDevice" -> btDeviceContent(state, system, onTextEditor)
        "apps" -> appsContent(state, system)
        "allApps" -> allAppsContent(state, system)
        "contactsStorage" -> contactsStorageContent(state, system)
        "unusedApps" -> unusedAppsContent(state, system)
        "appBatteryUsage" -> appBatteryUsageContent(state, system)
        "clonedApps" -> clonedAppsContent(state, system)
        "aspectRatio" -> aspectRatioContent(state, system, onRadioPicker)
        "appInfo" -> appInfoContent(state, system, onForceStop, onRadioPicker)
        "search" -> searchContent(state, system)
        "allServices" -> allServicesContent(state, system)
        "timeSpent" -> timeSpentContent(state, system)
        "appStorage" -> appStorageContent(state, system, onClearStorage)
        "openByDefault" -> openByDefaultContent(state, system)
        "dataUsage" -> dataUsageContent(state, system)
        "appBattery" -> appBatteryContent(state, system)
        "hubMode" -> hubContent(state, system, onRadioPicker)
        "support" -> supportContent(state, system)
        "supervision" -> supervisionContent(state, system)
        "personalContext" -> personalContextContent(state, system)
        "emergency" -> emergencyContent(state, system)
        "appPermissions" -> appPermissionsContent(state, system)
        "defaultApps" -> defaultAppsContent(state, system, onPickDefault)
        "specialAccess" -> specialAccessContent(state, system)
        "specialDetail" -> specialDetailContent(state, system)
        "permissionManager" -> permissionManagerContent(state, system)
        "permTargets" -> permTargetsContent(state, system)
        "notifications" -> notificationsContent(state, system, onRadioPicker)
        "notificationApps" -> notificationAppsContent(state, system)
        "appNotifications" -> appNotificationsContent(state, system)
        "channel" -> channelContent(state, system, onRadioPicker)
        "aiNotif" -> aiNotifContent(state, system)
        "bubbles" -> bubblesContent(state, system)
        "polite" -> politeContent(state, system)
        "flash" -> flashContent(state, system)
        "conversationsNotif" -> conversationsNotifContent(state, system)
        "modes" -> modesContent(state, system, onTextEditor)
        "dndSchedule" -> dndScheduleContent(state, system, onTextEditor)
        "notificationHistory" -> {
            item(key = "historyToggle") {
                GroupCard(listOf(
                    { shape -> SwitchRow(shape, "Use notification history", system.notificationHistoryEnabled) { system.notificationHistoryEnabled = it } },
                ))
            }
            if (system.notificationHistoryEnabled) {
                if (system.notifications.isEmpty()) {
                    item(key = "historyEmpty") { FooterText("No notification history yet.") }
                } else {
                    item(key = "historyList") {
                        GroupCard(system.notifications.map { n ->
                            { shape: Shape -> PrefRow(shape, n.title, "${n.appName} · ${n.body}", n.symbol, SettingsPalette.Bucket.Notifications) { system.toast = n.title } }
                        })
                    }
                }
            } else {
                item(key = "historyOff") { FooterText("Notification history is off. New notifications will not be kept here.") }
            }
        }
        "battery" -> batteryContent(state, system, onRadioPicker)
        "batteryUsage" -> batteryUsageContent(state, system)
        "batterySaverPage" -> batterySaverContent(state, system, onRadioPicker)
        "smartBattery" -> smartBatteryContent(state, system)
        "storage" -> {
            item(key = "storage") {
                Column(Modifier.padding(horizontal = SettingsDimens.groupCardMarginHorizontal)) {
                    Text("${formatGb(storageUsedGb)} GB used", style = MaterialTheme.typography.headlineMedium)
                    Text("of $storageTotalGb GB total", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    HuiWavyLinearProgress(progress = { (storageUsedGb / storageTotalGb).toFloat() }, modifier = Modifier.fillMaxWidth())
                }
            }
            item(key = "storageRows") {
                Spacer(Modifier.height(SettingsDimens.groupSpacing))
                GroupCard(storageRows.map { (label, gb) ->
                    { shape: Shape ->
                        PrefRow(shape, label, "${formatGb(gb)} GB", "folder", SettingsPalette.Bucket.Storage) {
                            if (label == "Apps") state.open("apps") else system.toast = "$label uses ${formatGb(gb)} GB in this preview"
                        }
                    }
                })
            }
            item(key = "storageFreeUp") {
                Spacer(Modifier.height(SettingsDimens.groupSpacing))
                GroupCard(listOf(
                    { shape: Shape -> PrefRow(shape, "Free up space", "Go to Files app to manage and free up space", "folder", SettingsPalette.Bucket.Storage) { system.toast = "Open Files from the launcher to free up space" } },
                ))
            }
        }
        "sound" -> soundContent(state, system, onRadioPicker)
        "display" -> displayContent(state, system, onWallpaper, onRadioPicker, onTextEditor)
        "brightnessLevel" -> brightnessLevelContent(system)
        "displaySizeText" -> {
            item(key = "textPreview") {
                Column(Modifier.padding(horizontal = SettingsDimens.groupCardMarginHorizontal)) {
                    Text("The quick brown fox jumps over the lazy dog", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Font size ${system.fontScale}× · Display size ${system.displayScale}×",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            }
            item(key = "textSliders") {
                Spacer(Modifier.height(SettingsDimens.groupSpacing))
                GroupCard(listOf(
                    { shape: Shape -> LabeledSliderRow(shape, "Font size: ${system.fontScale}×", system.fontScale, highlighted = state.highlightKey == "font") { system.fontScale = (it * 10).roundToInt() / 10f } },
                    { shape: Shape -> LabeledSliderRow(shape, "Display size: ${system.displayScale}×", system.displayScale, highlighted = state.highlightKey == "size") { system.displayScale = (it * 20).roundToInt() / 20f } },
                ))
            }
            item(key = "textFooter") { FooterText("Changes apply immediately across the preview (font scale and display scale are shared state).") }
        }
        "accessibility" -> accessibilityContent(state, system)
        "colorMotion" -> colorMotionContent(state, system, onRadioPicker)
        "magnification" -> magnificationContent(state, system)
        "tapAssistance" -> tapAssistanceContent(state, system, onRadioPicker)
        "systemControls" -> systemControlsContent(state, system)
        "pointer" -> pointerContent(state, system)
        "keyboardA11y" -> keyboardA11yContent(state, system)
        "liveCaption" -> liveCaptionContent(state, system)
        "captions" -> captionsContent(state, system)
        "rtt" -> rttContent(state, system, onRadioPicker)
        "audioAdjustment" -> audioAdjustmentContent(state, system)
        "hearingDevices" -> hearingDevicesContent(state, system)
        "shortcuts" -> shortcutsContent(state, system)
        "tts" -> ttsContent(state, system, onRadioPicker)
        "security" -> securityContent(state, system)
        "lockSettings" -> lockSettingsContent(state, system, onLockMode)
        "privacy" -> privacyContent(state, system)
        "safety" -> safetyContent(state, system)
        "location" -> locationContent(state, system)
        "locationServices" -> locationServicesContent(state, system)
        "passwords" -> {
            item(key = "passwords") {
                GroupCard(listOf(
                    { shape: Shape -> PrefRow(shape, "No accounts added", "Account sign-in is not connected in this preview", "key", SettingsPalette.Bucket.Accounts) {} },
                ))
            }
        }
        "system" -> systemContent(state, system)
        "darkTheme" -> darkThemeContent(state, system, onTextEditor)
        "vibration" -> vibrationContent(state, system)
        "spatialAudio" -> spatialAudioContent(state, system)
        "mediaControls" -> mediaControlsContent(state, system)
        "preventRinging" -> preventRingingContent(state, system)
        "dream" -> dreamContent(state, system, onRadioPicker)
        "resolution" -> resolutionContent(state, system, onRadioPicker)
        "users" -> usersContent(state, system)
        "statusBar" -> statusBarContent(state, system)
        "diagnostics" -> diagnosticsContent(state, system)
        "gestures" -> gesturesContent(state, system, onRadioPicker)
        "wallpaperSettings" -> wallpaperSettingsContent(state, system, onWallpaper)
        "wifiPrefs" -> wifiPrefsContent(state, system)
        "talkback" -> talkbackContent(state, system)
        "voiceAccess" -> voiceAccessContent(state, system)
        "dateTime" -> dateTimeContent(state, system, onRadioPicker, onShowDate, onShowTime)
        "backup" -> backupContent(state, system)
        "resetOpts" -> resetContent(state, system, onReset)
        "languages" -> languagesContent(state, system, onRadioPicker)
        "navigation" -> {
            item(key = "navigationMode") {
                GroupCard(listOf(
                    { shape -> SwitchRow(shape, "Gesture navigation", system.gestureNavigation, highlighted = state.highlightKey == "gesture") { system.gestureNavigation = it } },
                ))
            }
            item(key = "navigationFooter") { FooterText(if (system.gestureNavigation) "Swipe up for Home. Hold the pill for Overview. Swipe horizontally along the pill to switch apps. Swipe from an edge to go back." else "Back, Home and Overview buttons appear along the bottom.") }
        }
        "about" -> aboutContent(state, system, onEditDeviceName)
        "legal" -> legalContent(state, system)
        "safetyRegulatory" -> safetyRegulatoryContent(state, system)
        "hardwareInfo" -> hardwareInfoContent(state, system)
        "firmware" -> firmwareContent(state, system)
        "batteryInfo" -> batteryInfoContent(state, system)
        "manual" -> manualContent(state, system)
        "simStatus" -> {
            item(key = "simRows") {
                GroupCard(listOf(
                    { shape -> PrefRow(shape, "Carrier", "Preview Mobile (local test data)", "sim_card", SettingsPalette.Bucket.About) {} },
                    { shape -> PrefRow(shape, "Phone number", "+1 555-0100 (local test data)", "phone_android", SettingsPalette.Bucket.About) {} },
                    { shape -> PrefRow(shape, "Signal", if (system.airplane) "Airplane mode" else "Good (local preview)", "signal_cellular_alt", SettingsPalette.Bucket.About) {} },
                ))
            }
            item(key = "simFooter") { FooterText("SIM data is labeled local test data; this preview has no telephony service.") }
        }
        "regulatory" -> {
            item(key = "regulatoryText") {
                GroupCard(listOf(
                    { shape: Shape ->
                        Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp)) {
                            Text("Aurora preview device", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Text("This is a local desktop preview with no radio hardware and no regulatory certification. Source code is available under the Apache License 2.0 (see LICENSE).",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                    },
                ))
            }
        }
        "developer" -> developerContent(state, system, onUsbConfig, onRadioPicker)
        "runningServices" -> runningServicesContent(system)
        else -> {
            item(key = "unknown") { FooterText("This page is not available in the preview.") }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.runningServicesContent(system: SystemUiState) {
    val all = listOf(
        Triple("System UI", "412 MB", false),
        Triple("Launcher", "388 MB", false),
        Triple("Settings", "214 MB", false),
        Triple("Messages", "96 MB", false),
        Triple("Cached: Calendar", "61 MB", true),
        Triple("Cached: Files", "54 MB", true),
    )
    item(key = "servicesBar") {
        Column(Modifier.padding(horizontal = SettingsDimens.groupCardMarginHorizontal)) {
            Text("2.4 GB of 12 GB used (local preview)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            HuiWavyLinearProgress(progress = { .2f }, modifier = Modifier.fillMaxWidth())
        }
    }
    item(key = "servicesToggle") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        var showCached by remember { mutableStateOf(false) }
        // Toggle row lives outside GroupCard because GroupCard rows are static lambdas;
        // the switch below flips local page state and re-filters the list item.
        GroupCard(listOf(
            { shape -> SwitchRow(shape, "Show cached processes", showCached) { showCached = it } },
        ))
        val visible = all.filter { showCached || !it.third }
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(visible.map { (name, mem, cached) ->
            { shape: Shape -> PrefRow(shape, name, if (cached) "$mem · Cached" else mem, "memory", SettingsPalette.Bucket.System) { system.toast = "$name stopped (preview only)" } }
        })
        FooterText("Local preview process table; stopping a row only dismisses it from this preview list.")
    }
}

private fun signalWord(level: Int): String = when (level) {
    4 -> "Excellent"; 3 -> "Good"; 2 -> "Fair"; 1 -> "Weak"; else -> "None"
}

private fun androidx.compose.foundation.lazy.LazyListScope.networkContent(state: SettingsState, system: SystemUiState) {
    item(key = "networkMain") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Internet", liveSummary("network", state, system), "wifi", SettingsPalette.Bucket.Network) { state.open("wifi") } },
            { shape: Shape ->
                PrefRow(shape, "Mobile data", "${state.network.simName} · ${if (system.mobileData && !system.airplane) "On" else "Off"}",
                    "signal_cellular_alt", SettingsPalette.Bucket.Network, highlighted = state.highlightKey == "mobile") { state.open("mobile") }
            },
            { shape: Shape ->
                PrefRow(shape, "Airplane mode", null, "airplanemode_active", SettingsPalette.Bucket.Network,
                    highlighted = state.highlightKey == "airplane",
                    onClick = { system.airplane = !system.airplane },
                    trailing = { Switch(system.airplane, { system.airplane = it }, modifier = Modifier.semantics { contentDescription = "Airplane mode" }) })
            },
            { shape: Shape ->
                PrefRow(shape, "Hotspot", if (system.hotspot) "On" else "Off", "wifi_tethering", SettingsPalette.Bucket.Network, highlighted = state.highlightKey == "hotspot") { state.open("hotspot") }
            },
        ))
    }
    item(key = "networkLinks") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        val connectedVpn = state.network.vpns.firstOrNull { it.connected }
        // Reference order: Data Saver, VPN, Private DNS, Adaptive connectivity.
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Data Saver", if (state.network.dataSaver) "On" else "Off", "save", SettingsPalette.Bucket.Network) { state.open("dataSaver") } },
            { shape: Shape -> PrefRow(shape, "VPN", connectedVpn?.name ?: "None", "vpn_key", SettingsPalette.Bucket.Network) { state.open("vpn") } },
            { shape: Shape ->
                PrefRow(shape, "Private DNS",
                    if (state.network.privateDnsMode == "Custom" && state.network.privateDnsHost.isNotBlank()) state.network.privateDnsHost
                    else state.network.privateDnsMode,
                    "dns", SettingsPalette.Bucket.Network) { state.open("privateDns") }
            },
            { shape: Shape -> PrefRow(shape, "Adaptive connectivity", if (state.network.adaptiveConnectivity) "On" else "Off", "battery_saver", SettingsPalette.Bucket.Network) { state.open("adaptiveConnectivity") } },
        ))
    }
    item(key = "networkFooter") { FooterText("Local preview radios: no Wi-Fi scanning or telephony on this host. Airplane mode gating of radios is owned by the bug-team state model (BUG-004).") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.wifiContent(
    state: SettingsState, system: SystemUiState, onAddNetwork: () -> Unit, onConnectSecured: (String) -> Unit,
) {
    item(key = "wifiSwitch") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Use Wi\u2011Fi", system.wifi, highlighted = state.highlightKey == "wifi") { system.wifi = it } },
        ))
    }
    if (system.wifi) {
        val saved = state.network.networks.filter { it.saved }
        if (saved.isNotEmpty()) {
            item(key = "wifiSavedLabel") { CategoryHeader("Saved networks") }
            item(key = "wifiSaved") {
                GroupCard(saved.map { entry ->
                    { shape: Shape ->
                        val subtitle = if (state.network.connectedSsid == entry.ssid) "Connected" else "Saved · ${entry.security}"
                        PrefRow(shape, entry.ssid, subtitle, "wifi", SettingsPalette.Bucket.Network) {
                            state.selectedSsid = entry.ssid
                            state.open("networkDetail")
                        }
                    }
                })
            }
        }
        val available = state.network.networks.filter { !it.saved }
        if (available.isNotEmpty()) {
            item(key = "wifiOtherLabel") { CategoryHeader("Other networks") }
            item(key = "wifiAvailable") {
                GroupCard(available.map { entry ->
                    { shape: Shape ->
                        PrefRow(shape, entry.ssid, "${entry.security} · Signal ${signalWord(entry.signal)}", "wifi", SettingsPalette.Bucket.Network) {
                            if (entry.security == "Open") state.network.connect(entry.ssid)
                            else onConnectSecured(entry.ssid)
                        }
                    }
                })
            }
        }
    } else {
        item(key = "wifiOff") { FooterText("Wi-Fi is off.") }
    }
    item(key = "wifiAdd") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Add network", null, "add", SettingsPalette.Bucket.Network) { onAddNetwork() } },
            { shape: Shape -> PrefRow(shape, "Wi\u2011Fi preferences", null, "tune", SettingsPalette.Bucket.Network) { state.open("wifiPrefs") } },
        ))
    }
    item(key = "wifiFooter") { FooterText("Available networks are labeled local preview scan results; no host Wi-Fi is used.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.networkDetailContent(state: SettingsState, system: SystemUiState, onForget: (String) -> Unit) {
    val entry = state.network.entry(state.selectedSsid) ?: state.network.entry(state.network.connectedSsid)
    if (entry == null) {
        item(key = "networkDetailMissing") { FooterText("No network selected.") }
        return
    }
    val connected = state.network.connectedSsid == entry.ssid && system.wifi
    item(key = "networkDetailInfo") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "SSID", entry.ssid, "wifi", SettingsPalette.Bucket.Network) {} },
            { shape: Shape -> PrefRow(shape, "Security", entry.security, "lock", SettingsPalette.Bucket.Network) {} },
            { shape: Shape -> PrefRow(shape, "Signal strength", signalWord(entry.signal), "signal_wifi_4_bar", SettingsPalette.Bucket.Network) {} },
            { shape: Shape -> PrefRow(shape, "IP address", if (connected) "192.0.2.42 (local test data)" else "—", "dns", SettingsPalette.Bucket.Network) {} },
            { shape: Shape -> PrefRow(shape, "Type", "Wi-Fi", "wifi", SettingsPalette.Bucket.Network) {} },
        ))
    }
    item(key = "networkDetailActions") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        val rows = mutableListOf<@Composable (Shape) -> Unit>()
        if (connected) {
            rows.add { shape: Shape -> PrefRow(shape, "Disconnect", null, "wifi_off", SettingsPalette.Bucket.Network) { state.network.disconnect() } }
        }
        if (entry.saved) {
            rows.add { shape: Shape -> PrefRow(shape, "Forget", null, "delete", SettingsPalette.Bucket.Network) { onForget(entry.ssid) } }
        }
        if (rows.isNotEmpty()) GroupCard(rows)
    }
    item(key = "networkDetailFooter") { FooterText("Network details are labeled local preview data for this host.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.mobileContent(
    state: SettingsState, system: SystemUiState,
    onRadioPicker: (RadioPicker) -> Unit, onTextEditor: (TextEditor) -> Unit,
) {
    item(key = "mobileMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Mobile data", system.mobileData && !system.airplane, enabled = !system.airplane, highlighted = state.highlightKey == "mobile") { system.mobileData = it } },
            { shape: Shape ->
                PrefRow(shape, "SIM name", state.network.simName, "sim_card", SettingsPalette.Bucket.Network) {
                    onTextEditor(TextEditor("SIM name", state.network.simName) { if (it.isNotBlank()) state.network.simName = it })
                }
            },
        ))
    }
    item(key = "mobilePrefs") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        val networkTypes = listOf("5G/4G/3G/2G (Auto)", "5G only", "4G/3G/2G (Auto)", "4G only", "3G only", "2G only")
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Roaming", state.network.roaming) { state.network.roaming = it } },
            { shape: Shape ->
                PrefRow(shape, "Preferred network type", state.network.preferredNetworkType, "signal_cellular_alt", SettingsPalette.Bucket.Network) {
                    onRadioPicker(RadioPicker("Preferred network type", networkTypes, { state.network.preferredNetworkType }) { state.network.preferredNetworkType = it })
                }
            },
            { shape: Shape -> PrefRow(shape, "Access Point Names", "${state.network.apns.size} APNs", "dns", SettingsPalette.Bucket.Network) { state.open("apnList") } },
        ))
    }
    item(key = "mobileFooter") {
        FooterText(if (system.airplane) "Mobile data is unavailable while Airplane mode is on. Local preview radio state; no telephony on this host."
        else "Local preview radio state; no telephony on this host.")
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.apnListContent(state: SettingsState, system: SystemUiState) {
    item(key = "apnEntries") {
        GroupCard(state.network.apns.mapIndexed { index, entry ->
            { shape: Shape ->
                PrefRow(shape, entry.name, entry.apn, "dns", SettingsPalette.Bucket.Network) {
                    state.selectedApnIndex = index
                    state.open("apnEdit")
                }
            }
        })
    }
    item(key = "apnAdd") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Add access point", null, "add", SettingsPalette.Bucket.Network) {
                    state.network.apns.add(ApnEntryState("New APN", "new.apn", "310", "260"))
                    state.selectedApnIndex = state.network.apns.lastIndex
                    state.open("apnEdit")
                }
            },
        ))
    }
    item(key = "apnFooter") { FooterText("APN entries are labeled local preview data; no telephony service applies them.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.apnEditContent(state: SettingsState, system: SystemUiState) {
    val entry = state.network.apns.getOrNull(state.selectedApnIndex ?: -1)
    if (entry == null) {
        item(key = "apnMissing") { FooterText("No access point selected.") }
        return
    }
    item(key = "apnFields") {
        var name by remember(entry) { mutableStateOf(entry.name) }
        var apn by remember(entry) { mutableStateOf(entry.apn) }
        var mcc by remember(entry) { mutableStateOf(entry.mcc) }
        var mnc by remember(entry) { mutableStateOf(entry.mnc) }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.groupCardMarginHorizontal)
                .clip(RoundedCornerShape(SettingsCorner.preference))
                .background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Name") },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Name" })
            OutlinedTextField(apn, { apn = it }, singleLine = true, label = { Text("APN") },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "APN" })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(mcc, { mcc = it.take(3) }, singleLine = true, label = { Text("MCC") },
                    modifier = Modifier.weight(1f).semantics { contentDescription = "MCC" })
                OutlinedTextField(mnc, { mnc = it.take(3) }, singleLine = true, label = { Text("MNC") },
                    modifier = Modifier.weight(1f).semantics { contentDescription = "MNC" })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(enabled = state.network.apns.size > 1, onClick = {
                    state.network.apns.remove(entry)
                    state.back()
                }) { Text("Delete") }
                TextButton(enabled = name.isNotBlank() && apn.isNotBlank(), onClick = {
                    entry.name = name.trim(); entry.apn = apn.trim(); entry.mcc = mcc.trim(); entry.mnc = mnc.trim()
                    system.toast = "Access point saved"
                    state.back()
                }) { Text("Save") }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.hotspotContent(
    state: SettingsState, system: SystemUiState,
    onRadioPicker: (RadioPicker) -> Unit, onTextEditor: (TextEditor) -> Unit,
) {
    item(key = "hotspotMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Hotspot", system.hotspot, highlighted = state.highlightKey == "hotspot") { system.hotspot = it } },
        ))
    }
    item(key = "hotspotSettings") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Hotspot name", state.network.hotspotName, "wifi_tethering", SettingsPalette.Bucket.Network) {
                    onTextEditor(TextEditor("Hotspot name", state.network.hotspotName) { if (it.isNotBlank()) state.network.hotspotName = it })
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Hotspot password", "••••••••", "lock", SettingsPalette.Bucket.Network) {
                    onTextEditor(TextEditor("Hotspot password", state.network.hotspotPassword) { if (it.isNotBlank()) state.network.hotspotPassword = it })
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Speed & compatibility", state.network.hotspotBand, "wifi", SettingsPalette.Bucket.Network) {
                    onRadioPicker(RadioPicker("Speed & compatibility", listOf("2.4 GHz", "5 GHz", "6 GHz"), { state.network.hotspotBand }) { state.network.hotspotBand = it })
                }
            },
            { shape: Shape -> SwitchRow(shape, "Turn off hotspot automatically", state.network.hotspotAutoOff) { state.network.hotspotAutoOff = it } },
            { shape: Shape ->
                val source = when {
                    system.airplane -> "None"
                    system.mobileData -> "Mobile data"
                    system.wifi -> state.network.connectedSsid ?: "None"
                    else -> "None"
                }
                PrefRow(shape, "Internet source", source, "dns", SettingsPalette.Bucket.Network) {}
            },
        ))
    }
    item(key = "hotspotFooter") { FooterText("Hotspot on/off is shared with the Quick Settings tile; no host radio is started by this preview.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.vpnContent(state: SettingsState, system: SystemUiState) {
    if (state.network.vpns.isEmpty()) {
        item(key = "vpnEmpty") {
            GroupCard(listOf(
                { shape: Shape -> PrefRow(shape, "No VPN profiles", "Add a VPN profile to connect", "vpn_key", SettingsPalette.Bucket.Network) {} },
            ))
        }
    } else {
        item(key = "vpnList") {
            GroupCard(state.network.vpns.mapIndexed { index, entry ->
                { shape: Shape ->
                    PrefRow(shape, entry.name, "${entry.server} · ${entry.type}" + if (entry.connected) " · Connected" else "",
                        "vpn_key", SettingsPalette.Bucket.Network,
                        trailing = {
                            Switch(entry.connected, { on ->
                                if (on) state.network.vpns.forEach { it.connected = false }
                                entry.connected = on
                            }, modifier = Modifier.semantics { contentDescription = entry.name })
                        }) {
                        state.selectedVpnIndex = index
                        state.open("vpnEdit")
                    }
                }
            })
        }
    }
    item(key = "vpnAdd") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Add VPN", null, "add", SettingsPalette.Bucket.Network) {
                    state.network.vpns.add(VpnEntryState("New VPN", "", "IPSec"))
                    state.selectedVpnIndex = state.network.vpns.lastIndex
                    state.open("vpnEdit")
                }
            },
        ))
    }
    item(key = "vpnFooter") { FooterText("VPN profiles and connection state are labeled local preview data; the status-bar VPN indicator is not driven by this preview state yet.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.vpnEditContent(state: SettingsState, system: SystemUiState) {
    val entry = state.network.vpns.getOrNull(state.selectedVpnIndex ?: -1)
    if (entry == null) {
        item(key = "vpnMissing") { FooterText("No VPN profile selected.") }
        return
    }
    item(key = "vpnFields") {
        var name by remember(entry) { mutableStateOf(entry.name) }
        var server by remember(entry) { mutableStateOf(entry.server) }
        var type by remember(entry) { mutableStateOf(entry.type) }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.groupCardMarginHorizontal)
                .clip(RoundedCornerShape(SettingsCorner.preference))
                .background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Name") },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Name" })
            OutlinedTextField(server, { server = it }, singleLine = true, label = { Text("Server") },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Server" })
            Text("Type", style = MaterialTheme.typography.titleMedium)
            listOf("IPSec", "L2TP/IPSec", "OpenVPN").forEach { option ->
                Row(Modifier.fillMaxWidth().clickable { type = option }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(type == option, { type = option })
                    Text(option, Modifier.padding(start = 8.dp))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    entry.connected = false
                    state.network.vpns.remove(entry)
                    state.back()
                }) { Text("Delete") }
                TextButton(enabled = name.isNotBlank(), onClick = {
                    entry.name = name.trim(); entry.server = server.trim(); entry.type = type
                    system.toast = "VPN saved"
                    state.back()
                }) { Text("Save") }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.privateDnsContent(
    state: SettingsState, system: SystemUiState,
    onRadioPicker: (RadioPicker) -> Unit, onTextEditor: (TextEditor) -> Unit,
) {
    item(key = "privateDnsModes") {
        GroupCard(listOf(
            { shape: Shape -> RadioRow(shape, "Off", state.network.privateDnsMode == "Off") { state.network.privateDnsMode = "Off" } },
            { shape: Shape -> RadioRow(shape, "Automatic", state.network.privateDnsMode == "Automatic") { state.network.privateDnsMode = "Automatic" } },
            { shape: Shape ->
                RadioRow(shape, "Private DNS provider hostname", state.network.privateDnsMode == "Custom") {
                    if (state.network.privateDnsHost.isNotBlank()) {
                        state.network.privateDnsMode = "Custom"
                    } else {
                        onTextEditor(TextEditor("Hostname", state.network.privateDnsHost) { host ->
                            if (host.isNotBlank()) {
                                state.network.privateDnsHost = host
                                state.network.privateDnsMode = "Custom"
                            }
                        })
                    }
                }
            },
        ))
    }
    item(key = "privateDnsHost") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Hostname", state.network.privateDnsHost.ifBlank { "Not set" }, "dns", SettingsPalette.Bucket.Network) {
                    onTextEditor(TextEditor("Hostname", state.network.privateDnsHost) { if (it.isNotBlank()) state.network.privateDnsHost = it })
                }
            },
        ))
    }
    item(key = "privateDnsFooter") { FooterText("Learn more about Private DNS features. Mode and hostname are recorded in preview state only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.dataSaverContent(state: SettingsState, system: SystemUiState) {
    item(key = "dataSaverSwitch") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Data Saver", state.network.dataSaver) { state.network.dataSaver = it } },
        ))
    }
    if (state.network.dataSaver) {
        item(key = "dataSaverAllowLabel") { CategoryHeader("Unrestricted data access") }
        item(key = "dataSaverApps") {
            GroupCard(state.appCatalog.apps.map { app ->
                { shape: Shape ->
                    val allowed = app.id in state.network.dataSaverAllowlist
                    SwitchRow(shape, app.label, allowed) { on ->
                        if (on) { if (app.id !in state.network.dataSaverAllowlist) state.network.dataSaverAllowlist.add(app.id) }
                        else state.network.dataSaverAllowlist.remove(app.id)
                    }
                }
            })
        }
    } else {
        item(key = "dataSaverOff") { FooterText("When Data Saver is on, apps may be restricted from sending or receiving data in the background. Allow an app below to let it use data without restriction.") }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.adaptiveConnectivityContent(state: SettingsState, system: SystemUiState) {
    // Strings from pinned Settings res/values/strings.xml (adaptive_connectivity_*).
    item(key = "adaptiveMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Use adaptive connectivity", state.network.adaptiveConnectivity) { state.network.adaptiveConnectivity = it } },
        ))
    }
    if (state.network.adaptiveConnectivity) {
        item(key = "adaptiveWifi") {
            Spacer(Modifier.height(SettingsDimens.groupSpacing))
            GroupCard(listOf(
                { shape: Shape ->
                    SwitchRow(shape, "Auto\u2011switch to mobile network", state.network.adaptiveAutoSwitch,
                        summary = "Ensures connectivity when Wi\u2011Fi is poor or unavailable. Data charges may apply.") { state.network.adaptiveAutoSwitch = it }
                },
            ))
        }
        item(key = "adaptiveOptimize") {
            Spacer(Modifier.height(SettingsDimens.groupSpacing))
            GroupCard(listOf(
                { shape: Shape ->
                    SwitchRow(shape, "Optimize network for battery life", state.network.adaptiveOptimize,
                        summary = "Automatically selects the best network connection to extend your battery life") { state.network.adaptiveOptimize = it }
                },
            ))
        }
    }
    item(key = "adaptiveFooter") {
        FooterText("Extends battery life and improves device performance by automatically managing your network connections")
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.dateTimeContent(
    state: SettingsState, system: SystemUiState,
    onRadioPicker: (RadioPicker) -> Unit, onShowDate: () -> Unit, onShowTime: () -> Unit,
) {
    val sys = state.systemSettings
    val zone = java.time.ZoneId.of(sys.timeZoneId)
    val effective = system.effectiveNow(java.time.LocalDateTime.now(zone))
    item(key = "dateTimeAuto") {
        GroupCard(listOf(
            { shape: Shape ->
                SwitchRow(shape, "Automatic date and time", sys.autoTime) { on ->
                    sys.autoTime = on
                    if (on) system.clearManualClock()
                    else system.setManualClock(system.effectiveNow(java.time.LocalDateTime.now(zone)))
                }
            },
        ))
    }
    item(key = "dateTimeAutoSummary") { FooterText("Set automatically using your network and wireless signals") }
    item(key = "dateTimeZoneAuto") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Automatic time zone", sys.autoTimeZone) { sys.autoTimeZone = it } },
        ))
    }
    item(key = "dateTimeManual") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        val dateLabel = effective.format(java.time.format.DateTimeFormatter.ofPattern("MMMM d, yyyy", java.util.Locale.US))
        val timeLabel = effective.format(java.time.format.DateTimeFormatter.ofPattern(if (sys.use24Hour) "HH:mm" else "h:mm a", java.util.Locale.US))
        val offset = zone.rules.getOffset(effective.atZone(zone).toInstant())
        val zoneLabel = "${sys.timeZoneId.replace('_', ' ')} (GMT$offset)"
        val zoneIds = listOf("Asia/Ho_Chi_Minh", "UTC", "Europe/London", "Europe/Paris", "America/New_York", "America/Los_Angeles", "Asia/Tokyo", "Australia/Sydney")
        val zoneLabels = zoneIds.map { it.replace('_', ' ') }
        val labelToId = zoneIds.zip(zoneLabels).toMap()
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Date", dateLabel, "calendar_month", SettingsPalette.Bucket.System, enabled = !sys.autoTime) { onShowDate() } },
            { shape: Shape -> PrefRow(shape, "Time", timeLabel, "schedule", SettingsPalette.Bucket.System, enabled = !sys.autoTime) { onShowTime() } },
            { shape: Shape ->
                PrefRow(shape, "Time zone", zoneLabel, "language", SettingsPalette.Bucket.System, enabled = !sys.autoTimeZone) {
                    onRadioPicker(RadioPicker("Time zone", zoneLabels, { sys.timeZoneId.replace('_', ' ') }) { picked ->
                        val newId = labelToId[picked] ?: return@RadioPicker
                        if (system.manualClockActive) {
                            val converted = system.effectiveNow(java.time.LocalDateTime.now(zone))
                                .atZone(zone).withZoneSameInstant(java.time.ZoneId.of(newId)).toLocalDateTime()
                            system.setManualClock(converted)
                        }
                        sys.timeZoneId = newId
                    })
                }
            },
            { shape: Shape -> SwitchRow(shape, "Use 24-hour format", sys.use24Hour) { sys.use24Hour = it } },
        ))
    }
    item(key = "dateTimeFooter") {
        FooterText(if (system.manualClockActive) "Manual date & time drives the shared preview clock (status bar, lock screen, widgets, Clock app)."
        else "Automatic date & time uses the preview host clock. Turn off Automatic date and time to set it manually.")
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.backupContent(state: SettingsState, system: SystemUiState) {
    val sys = state.systemSettings
    item(key = "backupToggle") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Back up my data", sys.backupEnabled) { sys.backupEnabled = it } },
        ))
    }
    item(key = "backupSummary") { FooterText("Back up app data, Wi\u2011Fi passwords, and other settings to Google servers") }
    item(key = "backupAccount") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Backup account", "No account is currently storing backed up data", "person", SettingsPalette.Bucket.System) {
                    system.toast = "No backup account connected in this preview"
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Manage backup account", if (sys.backupEnabled) "Backup is on" else "Backup service isn\u2019t active", "cloud_sync", SettingsPalette.Bucket.System) {
                    system.toast = if (sys.backupEnabled) "Backup is on (preview preference only)" else "Backup service isn\u2019t active"
                }
            },
        ))
    }
    item(key = "backupFooter") { FooterText("Backup is recorded as preview preference state only; nothing is uploaded or stored on this host.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.languagesContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val sys = state.systemSettings
    item(key = "languageRow") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "System language", sys.language, "language", SettingsPalette.Bucket.System) {
                    val options = listOf("English (United States)", "Tiếng Việt", "Deutsch", "Français", "日本語")
                    onRadioPicker(RadioPicker("Languages", options, { sys.language }) { sys.language = it })
                }
            },
            { shape: Shape -> PrefRow(shape, "Keyboard", "Gboard (preview)", "keyboard", SettingsPalette.Bucket.System) { system.toast = "No keyboard service in this preview" } },
        ))
    }
    item(key = "languagesFooter") { FooterText("Language choice is recorded as preview preference state; this build's UI strings are English-only, so screens do not re-localize yet.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.resetContent(state: SettingsState, system: SystemUiState, onReset: (String) -> Unit) {
    item(key = "resetNetwork") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Reset Bluetooth & Wi\u2011Fi", "This will reset all Wi\u2011Fi & Bluetooth settings. You can\u2019t undo this action.", "wifi", SettingsPalette.Bucket.System) { onReset("wifi") } },
            { shape: Shape -> PrefRow(shape, "Reset Mobile Network Settings", "This will reset all mobile network settings", "signal_cellular_alt", SettingsPalette.Bucket.System) { onReset("mobile") } },
        ))
    }
    item(key = "resetApps") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Reset app preferences", "Disabled apps, notifications, defaults, restrictions", "apps", SettingsPalette.Bucket.System) { onReset("apps") } },
        ))
    }
    item(key = "resetFactory") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Erase all data (factory reset)", "Reset this preview to its initial state", "restart_alt", SettingsPalette.Bucket.System) { onReset("factory") } },
        ))
    }
    item(key = "resetFooter") { FooterText("Reset actions affect this preview's state only; no host data is touched.") }
}

/** BrightnessLevelFragment page: the level slider (shared with QS state). */
private fun androidx.compose.foundation.lazy.LazyListScope.brightnessLevelContent(system: SystemUiState) {
    item(key = "brightnessLevelCard") {
        GroupCard(listOf(
            { shape: Shape ->
                Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright)
                    .padding(start = SettingsDimens.listPreferredItemPadding, end = SettingsDimens.listPreferredItemPadding, top = 8.dp, bottom = 8.dp)) {
                    Text("Brightness level", style = MaterialTheme.typography.bodyLarge)
                    BrightnessControl(system)
                }
            },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.displayContent(
    state: SettingsState, system: SystemUiState, onWallpaper: () -> Unit,
    onRadioPicker: (RadioPicker) -> Unit, onTextEditor: (TextEditor) -> Unit,
) {
    val d = state.display
    item(key = "displayCatBrightness") { CategoryHeader("Brightness") }
    item(key = "displayBrightness") {
        GroupCard(listOf(
            // Pinned display_settings.xml: brightness level is a RestrictedPreference
            // navigation row (summary = current percent); the slider lives on the
            // BrightnessLevelFragment page, not inline.
            { shape: Shape ->
                PrefRow(shape, "Brightness level", "${(system.brightness * 100).roundToInt()}%") {
                    state.open("brightnessLevel")
                }
            },
            { shape: Shape -> SwitchRow(shape, "Adaptive brightness", system.adaptiveBrightness, highlighted = state.highlightKey == "adaptive") { system.adaptiveBrightness = it } },
            { shape: Shape -> SwitchRow(shape, "Enhanced HDR brightness", d.hdrBrightness) { d.hdrBrightness = it } },
        ))
    }
    item(key = "displayCatLock") { CategoryHeader("Lock display") }
    item(key = "displayLock") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(
                    shape, "Lock screen",
                    if (system.showNotificationContent) "Show all notification content" else "Hide sensitive content",
                    "lock", SettingsPalette.Bucket.Display,
                ) { state.open("security") }
            },
            { shape: Shape ->
                PrefRow(shape, "Always-on display", "Increased battery usage", "brightness_6", SettingsPalette.Bucket.Display, onClick = { system.alwaysOn = !system.alwaysOn },
                    trailing = { Switch(system.alwaysOn, { system.alwaysOn = it }) })
            },
            { shape: Shape ->
                PrefRow(shape, "Screen timeout", d.screenTimeout, "schedule", SettingsPalette.Bucket.Display) {
                    val entries = listOf("15 seconds", "30 seconds", "1 minute", "2 minutes", "5 minutes", "10 minutes", "30 minutes")
                    onRadioPicker(RadioPicker("Screen timeout", entries, { d.screenTimeout }) { d.screenTimeout = it })
                }
            },
        ))
    }
    item(key = "displayCatAppearance") { CategoryHeader("Appearance") }
    item(key = "displayAppearance") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(
                    shape, "Dark theme",
                    if (d.darkSchedule == "Never") "Will never turn off automatically" else d.darkSchedule,
                    "dark_mode", SettingsPalette.Bucket.Display, highlighted = state.highlightKey == "dark",
                ) { state.open("darkTheme") }
            },
            { shape: Shape -> PrefRow(shape, "Display size & text", "Font size ${system.fontScale}× · Display size ${system.displayScale}×", "format_size", SettingsPalette.Bucket.Display) { state.open("displaySizeText") } },
        ))
    }
    item(key = "displayCatColor") { CategoryHeader("Color") }
    item(key = "displayColor") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Night Light", d.nightLight) { d.nightLight = it } },
            { shape: Shape ->
                PrefRow(shape, "Colors", d.colorMode, "palette", SettingsPalette.Bucket.Display) {
                    onRadioPicker(RadioPicker("Colors", listOf("Adaptive", "Natural", "Boosted"), { d.colorMode }) { d.colorMode = it })
                }
            },
            { shape: Shape ->
                // Pinned destination is the accessibility ColorContrastFragment;
                // the host surface for it is Color & motion (contrast row highlighted).
                PrefRow(shape, "Color contrast", null, "contrast", SettingsPalette.Bucket.Display) {
                    state.openSearch("colorMotion", "contrast")
                }
            },
        ))
    }
    item(key = "displayCatOther") { CategoryHeader("Other display controls") }
    item(key = "displayOther") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Auto-rotate screen", system.autoRotate, highlighted = state.highlightKey == "rotate") { system.autoRotate = it } },
            { shape: Shape -> PrefRow(shape, "Screen resolution", d.screenResolution, "fullscreen", SettingsPalette.Bucket.Display) { state.open("resolution") } },
            { shape: Shape -> SwitchRow(shape, "Display white balance", d.whiteBalance) { d.whiteBalance = it } },
            { shape: Shape ->
                PrefRow(shape, "Smooth display", "Automatically raises the refresh rate up to 120 Hz", "animation", SettingsPalette.Bucket.Display, onClick = { d.peakRefreshRate = !d.peakRefreshRate },
                    trailing = { Switch(d.peakRefreshRate, { d.peakRefreshRate = it }) })
            },
            { shape: Shape -> SwitchRow(shape, "Network name", d.showOperatorName) { d.showOperatorName = it } },
            { shape: Shape -> PrefRow(shape, "Screen saver", null, "bedtime", SettingsPalette.Bucket.Display) { state.open("dream") } },
            { shape: Shape -> SwitchRow(shape, "Double twist for camera", d.cameraGesture) { d.cameraGesture = it } },
            { shape: Shape -> SwitchRow(shape, "Lift to wake", d.liftToWake) { d.liftToWake = it } },
            { shape: Shape ->
                PrefRow(shape, "Tap to wake", "Double-tap anywhere on the screen to wake device", "touch_app", SettingsPalette.Bucket.Display, onClick = { d.tapToWake = !d.tapToWake },
                    trailing = { Switch(d.tapToWake, { d.tapToWake = it }) })
            },
            { shape: Shape -> PrefRow(shape, "Device theme", null, "palette", SettingsPalette.Bucket.Display) { onWallpaper() } },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.darkThemeContent(
    state: SettingsState, system: SystemUiState, onTextEditor: (TextEditor) -> Unit,
) {
    val d = state.display
    item(key = "darkThemeSwitch") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Dark theme", system.darkTheme, highlighted = state.highlightKey == "dark") { system.darkTheme = it } },
        ))
    }
    item(key = "darkThemeSchedule") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf("Never", "At sunset", "Custom").map { option ->
            { shape: Shape -> RadioRow(shape, option, d.darkSchedule == option) { d.darkSchedule = option } }
        })
    }
    item(key = "darkThemeTimes") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Custom start", d.darkStart, "schedule", SettingsPalette.Bucket.Display, enabled = d.darkSchedule == "Custom") {
                    onTextEditor(TextEditor("Custom start", d.darkStart) { value ->
                        if (runCatching { java.time.LocalTime.parse(value) }.isSuccess) d.darkStart = value
                        else system.toast = "Enter time as HH:MM (24-hour)"
                    })
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Custom end", d.darkEnd, "schedule", SettingsPalette.Bucket.Display, enabled = d.darkSchedule == "Custom") {
                    onTextEditor(TextEditor("Custom end", d.darkEnd) { value ->
                        if (runCatching { java.time.LocalTime.parse(value) }.isSuccess) d.darkEnd = value
                        else system.toast = "Enter time as HH:MM (24-hour)"
                    })
                }
            },
        ))
    }
    item(key = "darkThemeFooter") { FooterText("Schedule is recorded in preview state; the host theme follows the Dark theme switch above.") }
}

private val ringtoneOptions = listOf("Pixel Sound (preview)", "Chime (preview)", "Marimba (preview)", "Silent")

private fun androidx.compose.foundation.lazy.LazyListScope.soundContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val s = state.sound
    item(key = "soundVolumes") {
        val rows = mutableListOf<@Composable (Shape) -> Unit>()
        rows.add { shape: Shape ->
            PrefRow(shape, "Play media to", s.mediaOutput, "volume_up", SettingsPalette.Bucket.Sound) {
                onRadioPicker(RadioPicker("Play media to", listOf("Phone speaker", "Preview headphones", "USB-C headset"), { s.mediaOutput }) { s.mediaOutput = it })
            }
        }
        rows.add { shape: Shape -> LabeledSliderRow(shape, "Media volume", system.mediaVolume, symbol = "volume_up") { system.mediaVolume = it } }
        rows.add { shape: Shape -> LabeledSliderRow(shape, "Call volume", system.callVolume, symbol = "call") { system.callVolume = it } }
        rows.add { shape: Shape ->
            PrefRow(shape, "Take call on", s.takeCallOn, "call", SettingsPalette.Bucket.Sound) {
                onRadioPicker(RadioPicker("Take call on", listOf("Automatic", "Speaker", "Wired headset", "Bluetooth headset"), { s.takeCallOn }) { s.takeCallOn = it })
            }
        }
        // Pinned sound_settings.xml order: separate_ring_volume sits before notification_volume;
        // there is no standalone ring-volume row in the 17 XML.
        rows.add { shape: Shape -> SwitchRow(shape, "Separate ring & notification volumes", s.separateRingVolume) { s.separateRingVolume = it } }
        if (s.separateRingVolume) {
            if (system.ringVolume > 0f) {
                rows.add { shape: Shape -> LabeledSliderRow(shape, "Notification volume", system.notificationVolume, symbol = "notifications") { system.notificationVolume = it } }
            } else {
                rows.add { shape: Shape -> PrefRow(shape, "Notification volume", "Unavailable because ring is muted", "notifications", SettingsPalette.Bucket.Sound, enabled = false) {} }
            }
        }
        rows.add { shape: Shape -> LabeledSliderRow(shape, "Alarm volume", system.alarmVolume, symbol = "alarm") { system.alarmVolume = it } }
        rows.add { shape: Shape -> LabeledSliderRow(shape, "Assistant volume", system.assistantVolume, symbol = "mic") { system.assistantVolume = it } }
        GroupCard(rows)
    }
    item(key = "soundVibration") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Vibration & haptics", if (s.vibrationMaster) "On" else "Off", "vibration", SettingsPalette.Bucket.Sound) { state.open("vibration") } },
        ))
    }
    item(key = "soundPatternsLabel") { CategoryHeader("Sound patterns") }
    item(key = "soundPatterns") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Phone ringtone", s.ringtone, "ring_volume", SettingsPalette.Bucket.Sound) {
                    onRadioPicker(RadioPicker("Phone ringtone", ringtoneOptions, { s.ringtone }) { s.ringtone = it })
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Default notification sound", s.notificationSound, "notifications", SettingsPalette.Bucket.Sound) {
                    onRadioPicker(RadioPicker("Default notification sound", ringtoneOptions, { s.notificationSound }) { s.notificationSound = it })
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Default alarm sound", s.alarmSound, "alarm", SettingsPalette.Bucket.Sound) {
                    onRadioPicker(RadioPicker("Default alarm sound", ringtoneOptions, { s.alarmSound }) { s.alarmSound = it })
                }
            },
        ))
    }
    item(key = "soundAudioLabel") { CategoryHeader("Audio") }
    item(key = "soundAudio") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Spatial Audio", if (s.spatialAudio) "On" else "Off", "surround_sound", SettingsPalette.Bucket.Sound) { state.open("spatialAudio") } },
            { shape: Shape -> PrefRow(shape, "Media", if (s.showMediaPlayer) "On" else "Off", "music_note", SettingsPalette.Bucket.Sound) { state.open("mediaControls") } },
            { shape: Shape -> PrefRow(shape, "Shortcut to prevent ringing", if (s.preventRinging) "On" else "Off", "gesture", SettingsPalette.Bucket.Sound) { state.open("preventRinging") } },
        ))
    }
    item(key = "soundSystemLabel") { CategoryHeader("System sounds & vibrations") }
    item(key = "soundSystem") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Notification sounds", s.notificationSoundsEnabled) { s.notificationSoundsEnabled = it } },
            { shape: Shape -> SwitchRow(shape, "Dial pad tones", s.dialPadTones) { s.dialPadTones = it } },
            { shape: Shape -> SwitchRow(shape, "Screen locking sound", s.lockSounds) { s.lockSounds = it } },
            { shape: Shape -> SwitchRow(shape, "Charging sounds and vibration", s.chargingSounds) { s.chargingSounds = it } },
            { shape: Shape -> SwitchRow(shape, "Docking sounds", s.dockSounds) { s.dockSounds = it } },
            { shape: Shape -> SwitchRow(shape, "Tap & click sounds", s.touchSounds) { s.touchSounds = it } },
            { shape: Shape -> SwitchRow(shape, "Always show icon when in vibrate mode", s.vibrateIcon) { s.vibrateIcon = it } },
            { shape: Shape ->
                PrefRow(shape, "Dock speaker plays", s.dockAudioMedia, "speaker", SettingsPalette.Bucket.Sound) {
                    onRadioPicker(RadioPicker("Dock speaker plays", listOf("Media", "Alarms", "Notifications"), { s.dockAudioMedia }) { s.dockAudioMedia = it })
                }
            },
            { shape: Shape -> SwitchRow(shape, "Power on sounds", s.bootSounds) { s.bootSounds = it } },
            { shape: Shape ->
                PrefRow(shape, "Emergency dialing signal", s.emergencyTone, "sos", SettingsPalette.Bucket.Sound) {
                    onRadioPicker(RadioPicker("Emergency dialing signal", listOf("Tone (preview)", "Silent"), { s.emergencyTone }) { s.emergencyTone = it })
                }
            },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.vibrationContent(state: SettingsState, system: SystemUiState) {
    val s = state.sound
    item(key = "vibrationRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Vibration & haptics", s.vibrationMaster) { s.vibrationMaster = it } },
            { shape: Shape -> SwitchRow(shape, "Call vibration", s.callVibration && s.vibrationMaster, enabled = s.vibrationMaster) { s.callVibration = it } },
            { shape: Shape -> SwitchRow(shape, "Touch vibration", s.touchVibration && s.vibrationMaster, enabled = s.vibrationMaster) { s.touchVibration = it } },
        ))
    }
    item(key = "vibrationFooter") { FooterText("Intensity is not exposed by this host; these toggles record preview preference state (including call vibration haptics).") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.spatialAudioContent(state: SettingsState, system: SystemUiState) {
    item(key = "spatialRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Spatial Audio", state.sound.spatialAudio) { state.sound.spatialAudio = it } },
        ))
    }
    item(key = "spatialFooter") { FooterText("No spatial-audio renderer exists on this host; the preference is recorded only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.mediaControlsContent(state: SettingsState, system: SystemUiState) {
    item(key = "mediaControlsRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Show media controls", state.sound.showMediaPlayer) { state.sound.showMediaPlayer = it } },
        ))
    }
    item(key = "mediaControlsFooter") { FooterText("Preference recorded only; media controls are rendered by SystemUI (out of scope here).") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.preventRingingContent(state: SettingsState, system: SystemUiState) {
    item(key = "preventRingingRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Press power + volume up", state.sound.preventRinging) { state.sound.preventRinging = it } },
        ))
    }
    item(key = "preventRingingFooter") { FooterText("Preference recorded only in this preview; incoming-call behavior is unchanged.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.systemContent(state: SettingsState, system: SystemUiState) {
    item(key = "sysUpdateLabel") { CategoryHeader("Update device") }
    item(key = "sysUpdate") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "System updates", "Preview: no update service", "system_update", SettingsPalette.Bucket.System) { system.toast = "No system update service in this preview" } },
        ))
    }
    item(key = "sysLangLabel") { CategoryHeader("Languages & input") }
    item(key = "sysLang") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Language & region", "System languages, app languages, regional preferences, speech", "language", SettingsPalette.Bucket.System) { state.open("languages") } },
            { shape: Shape -> PrefRow(shape, "Keyboard", null, "keyboard", SettingsPalette.Bucket.System) { state.open("languages") } },
        ))
    }
    item(key = "sysInteractionLabel") { CategoryHeader("Interaction") }
    item(key = "sysInteraction") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Gestures", null, "swipe", SettingsPalette.Bucket.System) { state.open("gestures") } },
            { shape: Shape ->
                PrefRow(shape, "Circle to Search", "Touch and hold the Home button or the navigation handle to search using the content on your screen.",
                    "gesture", SettingsPalette.Bucket.System, onClick = { state.systemSettings.searchGesture = !state.systemSettings.searchGesture },
                    trailing = { Switch(state.systemSettings.searchGesture, { state.systemSettings.searchGesture = it }) })
            },
        ))
    }
    item(key = "sysMgmtLabel") { CategoryHeader("System management") }
    item(key = "sysMgmt") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Date & time", "${system.dateText} · ${system.timeText}", "schedule", SettingsPalette.Bucket.System) { state.open("dateTime") } },
            { shape: Shape -> PrefRow(shape, "Users", null, "person", SettingsPalette.Bucket.System) { state.open("users") } },
            { shape: Shape -> PrefRow(shape, "Status bar", null, "tune", SettingsPalette.Bucket.System) { state.open("statusBar") } },
        ))
    }
    if (system.developerOptions) {
        item(key = "sysAdvLabel") { CategoryHeader("Advanced") }
        item(key = "sysAdv") {
            GroupCard(listOf(
                { shape: Shape -> PrefRow(shape, "Developer options", "Animation scales, diagnostics", "developer_mode", SettingsPalette.Bucket.System) { state.open("developer") } },
            ))
        }
    }
    item(key = "sysDataLabel") { CategoryHeader("Manage data") }
    item(key = "sysData") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Device diagnostics", null, "info", SettingsPalette.Bucket.System) { state.open("diagnostics") } },
            { shape: Shape -> PrefRow(shape, "Reset options", null, "restart_alt", SettingsPalette.Bucket.System) { state.open("resetOpts") } },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.usersContent(state: SettingsState, system: SystemUiState) {
    item(key = "usersRows") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Owner", "Current user", "person", SettingsPalette.Bucket.System) { system.toast = "Signed in as the preview owner" } },
            { shape: Shape -> PrefRow(shape, "Add user", "Not available in this preview", "person_add", SettingsPalette.Bucket.System) { system.toast = "Multi-user is not supported by this host session" } },
        ))
    }
    item(key = "usersFooter") { FooterText("This preview runs a single owner session; user switching has no host analogue.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.statusBarContent(state: SettingsState, system: SystemUiState) {
    val sys = state.systemSettings
    item(key = "statusBarRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Show battery percentage", sys.statusBarBatteryPercent) { sys.statusBarBatteryPercent = it } },
            { shape: Shape -> SwitchRow(shape, "Show notification icons", sys.statusBarNotificationIcons) { sys.statusBarNotificationIcons = it } },
        ))
    }
    item(key = "statusBarFooter") { FooterText("Status bar rendering is owned by SystemUI (out of scope here); these toggles record preview preference state.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.diagnosticsContent(state: SettingsState, system: SystemUiState) {
    item(key = "diagnosticsRows") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Model", "Pixel 10", "phone_android", SettingsPalette.Bucket.System) {} },
            { shape: Shape -> PrefRow(shape, "Aurora version", "17 QPR2 · SDK 37.2", "android", SettingsPalette.Bucket.System) {} },
            { shape: Shape -> PrefRow(shape, "Build number", "CP4A.261205.010", "code", SettingsPalette.Bucket.System) {} },
        ))
    }
    item(key = "diagnosticsFooter") { FooterText("Hardware diagnostics (radio, sensors, battery health) are unavailable in this desktop preview.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.dreamContent(state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit) {
    val d = state.display
    item(key = "dreamRows") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "When to dream", d.dreamWhen, "bedtime", SettingsPalette.Bucket.Display) {
                    onRadioPicker(RadioPicker("When to dream", listOf("While charging", "While docked", "While charging or docked", "Never"), { d.dreamWhen }) { d.dreamWhen = it })
                }
            },
            { shape: Shape -> PrefRow(shape, "Start now", null, "play_arrow", SettingsPalette.Bucket.Display) { system.toast = "Screen saver is not started by this host" } },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.resolutionContent(state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit) {
    val d = state.display
    item(key = "resolutionRows") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Screen resolution", d.screenResolution, "fullscreen", SettingsPalette.Bucket.Display) {
                    onRadioPicker(RadioPicker("Screen resolution", listOf("1080 × 2424"), { d.screenResolution }) { d.screenResolution = it })
                }
            },
        ))
    }
    item(key = "resolutionFooter") { FooterText("Resolution is fixed by the preview device profile (Pixel 10 primary).") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.notificationsContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val n = state.notificationsState
    item(key = "notifManageLabel") { CategoryHeader("Manage") }
    item(key = "notifManage") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "App notifications", "Control notifications from individual apps", "notifications", SettingsPalette.Bucket.Notifications) { state.open("notificationApps") } },
            { shape: Shape -> PrefRow(shape, "Notification history", "Show recent and snoozed notifications", "history", SettingsPalette.Bucket.Notifications, highlighted = state.highlightKey == "history") { state.open("notificationHistory") } },
            { shape: Shape ->
                PrefRow(shape, "Notification intelligence", null, "psychology", SettingsPalette.Bucket.Notifications) {
                    state.selectedAiKind = "intelligence"; state.open("aiNotif")
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Notification summaries", null, "summarize", SettingsPalette.Bucket.Notifications) {
                    state.selectedAiKind = "summarization"; state.open("aiNotif")
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Notification organizer", null, "folder", SettingsPalette.Bucket.Notifications) {
                    state.selectedAiKind = "bundle"; state.open("aiNotif")
                }
            },
        ))
    }
    item(key = "notifConvLabel") { CategoryHeader("Conversation") }
    item(key = "notifConv") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Conversations", null, "chat_bubble", SettingsPalette.Bucket.Notifications) { state.open("conversationsNotif") } },
            { shape: Shape ->
                PrefRow(shape, "Bubbles", if (n.bubblesEnabled) "On / Conversations can appear as floating icons" else "Off", "chat_bubble", SettingsPalette.Bucket.Notifications) { state.open("bubbles") }
            },
        ))
    }
    item(key = "notifLockLabel") { CategoryHeader("Privacy") }
    item(key = "notifLock") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Notification read, reply & control", "Control which apps and devices can read notifications", "notifications", SettingsPalette.Bucket.Notifications) {
                    state.specialCategory = "Notification access"
                    state.open("specialDetail")
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Notifications on lock screen", n.lockscreenMode, "lock", SettingsPalette.Bucket.Notifications) {
                    val options = listOf("Show all notification content", "Hide sensitive content", "Don't show notifications at all")
                    onRadioPicker(RadioPicker("Notifications on lock screen", options, { n.lockscreenMode }) { picked ->
                        n.lockscreenMode = picked
                        system.showNotificationContent = picked == "Show all notification content"
                    })
                }
            },
            { shape: Shape -> SwitchRow(shape, "Sensitive notifications", system.showNotificationContent) { system.showNotificationContent = it } },
            { shape: Shape -> SwitchRow(shape, "Sensitive work profile notifications", n.redactWork) { n.redactWork = it } },
            { shape: Shape -> SwitchRow(shape, "Skip lock screen", n.lockscreenBypass) { n.lockscreenBypass = it } },
        ))
    }
    item(key = "notifGeneralLabel") { CategoryHeader("General") }
    item(key = "notifGeneral") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Notification cooldown", null, "notifications", SettingsPalette.Bucket.Notifications) { state.open("polite") } },
            { shape: Shape -> SwitchRow(shape, "Lock screen notification minimalism", n.minimalism) { n.minimalism = it } },
            { shape: Shape -> SwitchRow(shape, "Show only new notifications on lock screen", n.unseenOnly) { n.unseenOnly = it } },
            { shape: Shape -> PrefRow(shape, "Flash notifications", null, "flash_on", SettingsPalette.Bucket.Notifications) { state.open("flash") } },
            { shape: Shape -> PrefRow(shape, "Status bar", null, "tune", SettingsPalette.Bucket.Notifications) { state.open("statusBar") } },
            { shape: Shape -> PrefRow(shape, "Wireless emergency alerts", null, "sos", SettingsPalette.Bucket.Notifications) { system.toast = "Wireless emergency alerts are handled by the telephony stack (unavailable on this host)" } },
            { shape: Shape -> PrefRow(shape, "Notifications & Quick Settings", null, "tune", SettingsPalette.Bucket.Notifications) { system.toast = "Shade panels are rendered by SystemUI (out of scope here)" } },
            { shape: Shape -> SwitchRow(shape, "Hide silent notifications in status bar", n.silentStatusIcons) { n.silentStatusIcons = it } },
            { shape: Shape -> SwitchRow(shape, "Allow notification snoozing", n.snoozeOptions) { n.snoozeOptions = it } },
            { shape: Shape -> SwitchRow(shape, "Notification dot on app icon", n.badging) { n.badging = it } },
            { shape: Shape -> SwitchRow(shape, "Blink light", n.pulse) { n.pulse = it } },
            { shape: Shape -> SwitchRow(shape, "Enhanced notifications", n.enhancedAssistant) { n.enhancedAssistant = it } },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.notificationAppsContent(state: SettingsState, system: SystemUiState) {
    item(key = "notifAppsList") {
        GroupCard(state.appCatalog.apps.map { app ->
            { shape: Shape ->
                PrefRow(shape, app.label, if (app.notificationsEnabled) "On" else "Off", app.symbol, SettingsPalette.Bucket.Notifications) {
                    state.selectedAppId = app.id
                    state.open("appNotifications")
                }
            }
        })
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.appNotificationsContent(state: SettingsState, system: SystemUiState) {
    val app = state.appCatalog.byId(state.selectedAppId)
    if (app == null) {
        item(key = "appNotifMissing") { FooterText("No app selected.") }
        return
    }
    item(key = "appNotifHeader") {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(SettingsCorner.medium))
                .background(SettingsPalette.background(SettingsPalette.Bucket.Notifications, MaterialTheme.colorScheme.surfaceBright.luminanceIsDark())),
                contentAlignment = Alignment.Center) {
                HuiSymbol(app.symbol, size = 40.dp, tint = SettingsPalette.foreground(SettingsPalette.Bucket.Notifications))
            }
            Spacer(Modifier.height(16.dp))
            Text(app.label, style = MaterialTheme.typography.titleLargeEmphasized)
        }
    }
    item(key = "appNotifMaster") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Notifications", app.notificationsEnabled) { app.notificationsEnabled = it } },
        ))
    }
    item(key = "appNotifChannelsLabel") { CategoryHeader("Notification categories") }
    item(key = "appNotifChannels") {
        GroupCard(app.channels.mapIndexed { index, channel ->
            { shape: Shape ->
                PrefRow(shape, channel.name, "${channel.importance} · ${if (channel.soundEnabled) "Sound on" else "Sound off"}", "notifications", SettingsPalette.Bucket.Notifications) {
                    state.selectedChannelIndex = index
                    state.open("channel")
                }
            }
        })
    }
    item(key = "appNotifWide") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Live updates", app.appPromoted) { app.appPromoted = it } },
            { shape: Shape -> PrefRow(shape, "Bubbles", if (app.appBubbles) "On" else "Off", "chat_bubble", SettingsPalette.Bucket.Notifications) { state.open("bubbles") } },
            { shape: Shape -> SwitchRow(shape, "Allow full-screen notifications", app.appFsi) { app.appFsi = it } },
            { shape: Shape -> SwitchRow(shape, "Allow notification dot", app.appBadge) { app.appBadge = it } },
            { shape: Shape -> PrefRow(shape, "Additional settings in the app", null, "open_in_new", SettingsPalette.Bucket.Notifications) { system.toast = "Additional settings live inside ${app.label} itself" } },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.channelContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val app = state.appCatalog.byId(state.selectedAppId)
    val channel = app?.channels?.getOrNull(state.selectedChannelIndex ?: -1)
    if (app == null || channel == null) {
        item(key = "channelMissing") { FooterText("No notification category selected.") }
        return
    }
    item(key = "channelMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Allow interruptions", channel.soundEnabled) { channel.soundEnabled = it } },
            { shape: Shape ->
                PrefRow(shape, "Importance", channel.importance, "notifications", SettingsPalette.Bucket.Notifications) {
                    onRadioPicker(RadioPicker("Importance", listOf("Silent", "Low", "Default", "High"), { channel.importance }) { channel.importance = it })
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Lock screen", channel.lockscreenVisibility, "lock", SettingsPalette.Bucket.Notifications) {
                    val options = listOf("Show all content", "Hide sensitive content", "Don't show")
                    onRadioPicker(RadioPicker("Lock screen", options, { channel.lockscreenVisibility }) { channel.lockscreenVisibility = it })
                }
            },
            { shape: Shape -> SwitchRow(shape, "Override Do Not Disturb", channel.bypassDnd) { channel.bypassDnd = it } },
        ))
    }
    item(key = "channelFooter") { FooterText("Category settings apply to this preview's catalog state for ${app.label} only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.aiNotifContent(state: SettingsState, system: SystemUiState) {
    val n = state.notificationsState
    val (title, checked, onChange) = when (state.selectedAiKind) {
        "summarization" -> Triple("Notification summaries", n.summarization) { v: Boolean -> n.summarization = v }
        "bundle" -> Triple("Notification organizer", n.bundle) { v: Boolean -> n.bundle = v }
        else -> Triple("Notification intelligence", n.intelligence) { v: Boolean -> n.intelligence = v }
    }
    item(key = "aiNotifSwitch") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, title, checked, onChange = onChange) },
        ))
    }
    item(key = "aiNotifFooter") { FooterText("On-device notification intelligence is unavailable on this host; the preference is recorded only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.bubblesContent(state: SettingsState, system: SystemUiState) {
    val n = state.notificationsState
    item(key = "bubblesGlobal") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Bubbles", n.bubblesEnabled) { n.bubblesEnabled = it } },
        ))
    }
    item(key = "bubblesApps") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(state.appCatalog.apps.map { app ->
            { shape: Shape -> SwitchRow(shape, app.label, app.appBubbles, enabled = n.bubblesEnabled) { app.appBubbles = it } }
        })
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.politeContent(state: SettingsState, system: SystemUiState) {
    item(key = "politeRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Notification cooldown", state.notificationsState.polite) { state.notificationsState.polite = it } },
        ))
    }
    item(key = "politeFooter") { FooterText("Cooldown groups repeated notifications from the same app. Recorded in preview state only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.flashContent(state: SettingsState, system: SystemUiState) {
    val n = state.notificationsState
    item(key = "flashRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Camera flash", n.flashCamera) { n.flashCamera = it } },
            { shape: Shape -> SwitchRow(shape, "Screen flash", n.flashScreen) { n.flashScreen = it } },
        ))
    }
    item(key = "flashFooter") { FooterText("Flash preferences are recorded only; this host has no camera flash actuator.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.conversationsNotifContent(state: SettingsState, system: SystemUiState) {
    item(key = "convRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Show conversations in the notification shade", state.notificationsState.showConversations) { state.notificationsState.showConversations = it } },
        ))
    }
    item(key = "convFooter") { FooterText("Conversation notifications follow the Messages preview threads.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.modesContent(state: SettingsState, system: SystemUiState, onTextEditor: (TextEditor) -> Unit) {
    val n = state.notificationsState
    item(key = "modesDnd") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Do Not Disturb", system.dnd) { system.dnd = it } },
        ))
    }
    item(key = "modesSchedulesLabel") { CategoryHeader("Schedules") }
    item(key = "modesSchedules") {
        GroupCard(n.dndSchedules.mapIndexed { index, schedule ->
            { shape: Shape ->
                val daysLabel = schedule.days.sorted().joinToString("") { d -> listOf("M", "T", "W", "T", "F", "S", "S")[d - 1] }
                PrefRow(shape, schedule.name, "$daysLabel · ${schedule.start}–${schedule.end}", "schedule", SettingsPalette.Bucket.Modes,
                    trailing = { Switch(schedule.enabled, { schedule.enabled = it }) }) {
                    state.selectedScheduleIndex = index
                    state.open("dndSchedule")
                }
            }
        })
    }
    item(key = "modesAddSchedule") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Add schedule", null, "add", SettingsPalette.Bucket.Modes) {
                    n.dndSchedules.add(DndScheduleState("New schedule"))
                    state.selectedScheduleIndex = n.dndSchedules.lastIndex
                    state.open("dndSchedule")
                }
            },
        ))
    }
    item(key = "modesExceptionsLabel") { CategoryHeader("Exceptions") }
    item(key = "modesExceptions") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Alarms", n.dndAlarms) { n.dndAlarms = it } },
            { shape: Shape -> SwitchRow(shape, "Media", n.dndMedia) { n.dndMedia = it } },
            { shape: Shape -> SwitchRow(shape, "Touch sounds", n.dndTouchSounds) { n.dndTouchSounds = it } },
        ))
    }
    item(key = "modesFooter") { FooterText("Schedules and exceptions are recorded in preview state; the Do Not Disturb switch above is shared with Quick Settings and notification delivery.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.dndScheduleContent(
    state: SettingsState, system: SystemUiState, onTextEditor: (TextEditor) -> Unit,
) {
    val schedule = state.notificationsState.dndSchedules.getOrNull(state.selectedScheduleIndex ?: -1)
    if (schedule == null) {
        item(key = "scheduleMissing") { FooterText("No schedule selected.") }
        return
    }
    item(key = "scheduleMain") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Name", schedule.name, "edit", SettingsPalette.Bucket.Modes) {
                    onTextEditor(TextEditor("Name", schedule.name) { if (it.isNotBlank()) schedule.name = it })
                }
            },
            { shape: Shape -> SwitchRow(shape, "Enabled", schedule.enabled) { schedule.enabled = it } },
            { shape: Shape ->
                PrefRow(shape, "Start time", schedule.start, "schedule", SettingsPalette.Bucket.Modes) {
                    onTextEditor(TextEditor("Start time", schedule.start) { v ->
                        if (runCatching { java.time.LocalTime.parse(v) }.isSuccess) schedule.start = v else system.toast = "Enter time as HH:MM (24-hour)"
                    })
                }
            },
            { shape: Shape ->
                PrefRow(shape, "End time", schedule.end, "schedule", SettingsPalette.Bucket.Modes) {
                    onTextEditor(TextEditor("End time", schedule.end) { v ->
                        if (runCatching { java.time.LocalTime.parse(v) }.isSuccess) schedule.end = v else system.toast = "Enter time as HH:MM (24-hour)"
                    })
                }
            },
        ))
    }
    item(key = "scheduleDays") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                Row(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright)
                    .padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { idx, label ->
                        val day = idx + 1
                        val selected = day in schedule.days
                        FilterChip(selected, {
                            if (selected) schedule.days.remove(day) else schedule.days.add(day)
                        }, label = { Text(label) })
                    }
                }
            },
        ))
    }
    item(key = "scheduleDelete") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Delete schedule", null, "delete", SettingsPalette.Bucket.Modes, enabled = state.notificationsState.dndSchedules.size > 1) {
                    state.notificationsState.dndSchedules.remove(schedule)
                    state.back()
                }
            },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.accessibilityContent(state: SettingsState, system: SystemUiState) {
    item(key = "a11yDownloadedLabel") { CategoryHeader("Downloaded apps") }
    item(key = "a11yDownloaded") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "No downloaded services", "No accessibility services are installed in this preview", "apps", SettingsPalette.Bucket.Accessibility) {} },
        ))
    }
    item(key = "a11yScreenReaderLabel") { CategoryHeader("Screen reader") }
    item(key = "a11yScreenReader") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Talkback", if (state.accessibilityState.talkback) "On" else "Off", "record_voice_over", SettingsPalette.Bucket.Accessibility) { state.open("talkback") } },
        ))
    }
    item(key = "a11yVisionLabel") { CategoryHeader("Vision assistance") }
    item(key = "a11yVision") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Lookout", "Unavailable in this preview", "visibility", SettingsPalette.Bucket.Accessibility) { system.toast = "Lookout is unavailable in this preview" } },
        ))
    }
    item(key = "a11yDisplayLabel") { CategoryHeader("Display") }
    item(key = "a11yDisplay") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Display size & text", "Font size ${system.fontScale}× · Display size ${system.displayScale}×", "text_fields", SettingsPalette.Bucket.Accessibility) { state.open("displaySizeText") } },
            { shape: Shape -> PrefRow(shape, "Color & motion", "Dark theme, color correction, remove animations", "contrast", SettingsPalette.Bucket.Accessibility) { state.open("colorMotion") } },
            { shape: Shape ->
                PrefRow(shape, "Extra dim", null, "brightness_6", SettingsPalette.Bucket.Accessibility, onClick = { state.accessibilityState.reduceBrightColors = !state.accessibilityState.reduceBrightColors },
                    trailing = { Switch(state.accessibilityState.reduceBrightColors, { state.accessibilityState.reduceBrightColors = it }) })
            },
            { shape: Shape -> PrefRow(shape, "Magnification", null, "zoom_in", SettingsPalette.Bucket.Accessibility) { state.open("magnification") } },
        ))
    }
    item(key = "a11yInteractionLabel") { CategoryHeader("Interaction controls") }
    item(key = "a11yInteraction") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Timing controls", "Touch & hold delay, time to take action", "timer", SettingsPalette.Bucket.Accessibility) { state.open("tapAssistance") } },
            { shape: Shape -> PrefRow(shape, "System controls", null, "tune", SettingsPalette.Bucket.Accessibility) { state.open("systemControls") } },
            { shape: Shape -> PrefRow(shape, "Vibration & haptics", if (state.sound.vibrationMaster) "On" else "Off", "vibration", SettingsPalette.Bucket.Accessibility) { state.open("vibration") } },
            { shape: Shape -> PrefRow(shape, "Cursor & touchpad accessibility", "Size, color, type", "mouse", SettingsPalette.Bucket.Accessibility) { state.open("pointer") } },
            { shape: Shape -> PrefRow(shape, "Physical keyboard accessibility", "Sticky keys, Bounce keys, Mouse keys", "keyboard", SettingsPalette.Bucket.Accessibility) { state.open("keyboardA11y") } },
        ))
    }
    item(key = "a11yCaptionsLabel") { CategoryHeader("Captions") }
    item(key = "a11yCaptions") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Live Caption", null, "closed_caption", SettingsPalette.Bucket.Accessibility) { state.open("liveCaption") } },
            { shape: Shape -> PrefRow(shape, "Caption preferences", null, "closed_caption", SettingsPalette.Bucket.Accessibility) { state.open("captions") } },
            { shape: Shape -> PrefRow(shape, "RTT", "Use text to communicate during a call", "call", SettingsPalette.Bucket.Accessibility) { state.open("rtt") } },
        ))
    }
    item(key = "a11yAudioLabel") { CategoryHeader("Audio") }
    item(key = "a11yAudio") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Audio description", "Hear a description of what\u2019s happening on screen in supported movies and shows", "audio_description", SettingsPalette.Bucket.Accessibility, onClick = { state.accessibilityState.audioDescription = !state.accessibilityState.audioDescription },
                    trailing = { Switch(state.accessibilityState.audioDescription, { state.accessibilityState.audioDescription = it }) })
            },
            { shape: Shape -> PrefRow(shape, "Flash notifications", null, "flash_on", SettingsPalette.Bucket.Accessibility) { state.open("flash") } },
            { shape: Shape -> PrefRow(shape, "Hearing devices", "Set up and manage hearing aids and other amplification devices", "hearing", SettingsPalette.Bucket.Accessibility) { state.open("hearingDevices") } },
            { shape: Shape -> PrefRow(shape, "Audio adjustment", "Mono audio, audio balance", "tune", SettingsPalette.Bucket.Accessibility) { state.open("audioAdjustment") } },
        ))
    }
    item(key = "a11ySpeechLabel") { CategoryHeader("Speech") }
    item(key = "a11ySpeech") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Voice Access", if (state.accessibilityState.voiceAccess) "On" else "Off", "mic", SettingsPalette.Bucket.Accessibility) { state.open("voiceAccess") } },
        ))
    }
    item(key = "a11yGeneralLabel") { CategoryHeader("General") }
    item(key = "a11yGeneral") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Accessibility shortcuts", "Accessibility button, volume keys shortcut", "accessibility_new", SettingsPalette.Bucket.Accessibility) { state.open("shortcuts") } },
            { shape: Shape -> PrefRow(shape, "Text-to-speech output", "Adjust speech rate and pitch", "record_voice_over", SettingsPalette.Bucket.Accessibility) { state.open("tts") } },
        ))
    }
    item(key = "a11ySupport") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Disability support", null, "support_agent", SettingsPalette.Bucket.Accessibility) { system.toast = "Disability support is handled outside this preview" } },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.colorMotionContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val a = state.accessibilityState
    item(key = "colorMotionRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Color correction", a.colorCorrection) { a.colorCorrection = it } },
            { shape: Shape ->
                PrefRow(shape, "Correction mode", a.colorCorrectionMode, "contrast", SettingsPalette.Bucket.Accessibility, enabled = a.colorCorrection) {
                    val options = listOf("Deuteranomaly (red-green)", "Protanomaly (red-green)", "Tritanomaly (blue-yellow)", "Achromatomaly", "Achromatopsia")
                    onRadioPicker(RadioPicker("Correction mode", options, { a.colorCorrectionMode }) { a.colorCorrectionMode = it })
                }
            },
            { shape: Shape -> SwitchRow(shape, "High contrast text", system.highContrast, highlighted = state.highlightKey == "contrast") { system.highContrast = it } },
            { shape: Shape -> SwitchRow(shape, "Remove animations", system.removeAnimations, highlighted = state.highlightKey == "removeAnim") { system.removeAnimations = it } },
        ))
    }
    item(key = "colorMotionFooter") { FooterText("Color correction is recorded in preview state; this host has no color-correction rendering pipeline. High contrast text and Remove animations apply immediately.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.magnificationContent(state: SettingsState, system: SystemUiState) {
    item(key = "magRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Magnification", state.accessibilityState.magnification) { state.accessibilityState.magnification = it } },
        ))
    }
    item(key = "magFooter") { FooterText("Magnification gestures are not processed by this host rendering pipeline; the preference is recorded only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.tapAssistanceContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val a = state.accessibilityState
    item(key = "tapRows") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Touch & hold delay", a.touchHoldDelay, "timer", SettingsPalette.Bucket.Accessibility) {
                    val options = listOf("Short (100 ms)", "Medium (500 ms)", "Long (1000 ms)")
                    onRadioPicker(RadioPicker("Touch & hold delay", options, { a.touchHoldDelay }) { a.touchHoldDelay = it })
                }
            },
        ))
    }
    item(key = "tapFooter") { FooterText("Timing preference recorded only; host input timing is unchanged.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.systemControlsContent(state: SettingsState, system: SystemUiState) {
    item(key = "sysControlsRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Remove animations", system.removeAnimations) { system.removeAnimations = it } },
            { shape: Shape -> SwitchRow(shape, "Force right-to-left layout", system.rtl) { system.rtl = it } },
        ))
    }
    item(key = "sysControlsFooter") { FooterText("Both preferences apply immediately across the preview.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.pointerContent(state: SettingsState, system: SystemUiState) {
    item(key = "pointerRows") {
        GroupCard(listOf(
            { shape: Shape -> LabeledSliderRow(shape, "Pointer speed", state.accessibilityState.pointerSpeed, symbol = "mouse") { state.accessibilityState.pointerSpeed = it } },
        ))
    }
    item(key = "pointerFooter") { FooterText("Pointer speed is recorded in preview state; host pointer rendering is unchanged.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.keyboardA11yContent(state: SettingsState, system: SystemUiState) {
    val a = state.accessibilityState
    item(key = "kbdRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Sticky keys", a.stickyKeys) { a.stickyKeys = it } },
            { shape: Shape -> SwitchRow(shape, "Bounce keys", a.bounceKeys) { a.bounceKeys = it } },
        ))
    }
    item(key = "kbdFooter") { FooterText("Physical-keyboard accessibility preferences are recorded only on this host.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.liveCaptionContent(state: SettingsState, system: SystemUiState) {
    item(key = "liveCaptionRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Live Caption", state.accessibilityState.liveCaption) { state.accessibilityState.liveCaption = it } },
        ))
    }
    item(key = "liveCaptionFooter") { FooterText("On-device captioning is unavailable on this host; the preference is recorded only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.captionsContent(state: SettingsState, system: SystemUiState) {
    item(key = "captionsRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Show captions", state.accessibilityState.showCaptions) { state.accessibilityState.showCaptions = it } },
        ))
    }
    item(key = "captionsFooter") { FooterText("Caption appearance preferences are recorded only on this host.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.rttContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val a = state.accessibilityState
    item(key = "rttRows") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "RTT mode", a.rttMode, "call", SettingsPalette.Bucket.Accessibility) {
                    onRadioPicker(RadioPicker("RTT mode", listOf("Off", "Always", "When available"), { a.rttMode }) { a.rttMode = it })
                }
            },
        ))
    }
    item(key = "rttFooter") { FooterText("Use text to communicate during a call. RTT calling is unavailable on this host; the preference is recorded only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.audioAdjustmentContent(state: SettingsState, system: SystemUiState) {
    val a = state.accessibilityState
    item(key = "audioAdjRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Mono audio", a.monoAudio) { a.monoAudio = it } },
            { shape: Shape -> LabeledSliderRow(shape, "Audio balance", a.audioBalance + 0.5f, symbol = "tune") { a.audioBalance = it - 0.5f } },
        ))
    }
    item(key = "audioAdjFooter") { FooterText("Audio adjustment is recorded in preview state; this host does not route audio.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.hearingDevicesContent(state: SettingsState, system: SystemUiState) {
    item(key = "hearingRows") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Hearing devices", "Set up and manage hearing aids and other amplification devices", "hearing", SettingsPalette.Bucket.Accessibility) { system.toast = "No hearing devices paired in this preview" } },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.shortcutsContent(state: SettingsState, system: SystemUiState) {
    val a = state.accessibilityState
    item(key = "shortcutRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Volume keys shortcut", a.shortcutVolumeKeys) { a.shortcutVolumeKeys = it } },
            { shape: Shape -> SwitchRow(shape, "Accessibility button", a.shortcutButton) { a.shortcutButton = it } },
        ))
    }
    item(key = "shortcutFooter") { FooterText("Shortcut assignments are recorded in preview state only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.ttsContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val a = state.accessibilityState
    item(key = "ttsRows") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Preferred engine", a.ttsEngine, "record_voice_over", SettingsPalette.Bucket.Accessibility) {
                    onRadioPicker(RadioPicker("Preferred engine", listOf("Speech Services (preview)", "eSpeak (preview)"), { a.ttsEngine }) { a.ttsEngine = it })
                }
            },
        ))
    }
    item(key = "ttsFooter") { FooterText("Adjust speech rate and pitch. No text-to-speech engine exists on this host; the engine choice is recorded only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.securityContent(state: SettingsState, system: SystemUiState) {
    item(key = "securityMain") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Screen lock", when (system.securityMode) { SecurityMode.SWIPE -> "Swipe"; SecurityMode.PIN -> "PIN"; SecurityMode.PATTERN -> "Pattern"; SecurityMode.PASSWORD -> "Password" }, "lock", SettingsPalette.Bucket.Security, highlighted = state.highlightKey == "lock") { state.open("lockSettings") }
            },
            { shape: Shape -> PrefRow(shape, "Fingerprint", "Not enrolled (preview)", "fingerprint", SettingsPalette.Bucket.Security) { system.toast = "Fingerprint enrollment is unavailable in this preview" } },
            { shape: Shape -> PrefRow(shape, "Face unlock", "Not enrolled (preview)", "face", SettingsPalette.Bucket.Security) { system.toast = "Face enrollment is unavailable in this preview" } },
            { shape: Shape ->
                PrefRow(shape, "Device admin apps", null, "admin_panel_settings", SettingsPalette.Bucket.Security) {
                    state.specialCategory = "Device admin apps"
                    state.open("specialDetail")
                }
            },
        ))
    }
    item(key = "securityFind") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Find My Device", state.securityState.findMyDevice) { state.securityState.findMyDevice = it } },
        ))
    }
    item(key = "securityFooter") { FooterText("Biometric enrollment and device-admin enforcement need host services that do not exist here; the preview bouncer uses its documented test credentials.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.lockSettingsContent(state: SettingsState, system: SystemUiState, onLockMode: (SecurityMode) -> Unit) {
    item(key = "lockSettingsModes") {
        val rows = mutableListOf<@Composable (Shape) -> Unit>()
        SecurityMode.entries.forEach { mode ->
            rows.add { shape ->
                RadioRow(shape, mode.name.lowercase().replaceFirstChar { it.uppercase() }, system.securityMode == mode, highlighted = state.highlightKey == "lock") { onLockMode(mode) }
            }
        }
        rows.add { shape -> PrefRow(shape, "Lock now", null, "lock", SettingsPalette.Bucket.Security) { system.lock() } }
        GroupCard(rows)
    }
    item(key = "lockSettingsFooter") { FooterText("Preview credentials: PIN 1234, password android, pattern 1–2–3–6–9. These protect only this simulated screen. Choosing a type asks for confirmation first; cancelling keeps the current lock.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.privacyContent(state: SettingsState, system: SystemUiState) {
    item(key = "privacyMain") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Permission manager", null, "privacy_tip", SettingsPalette.Bucket.Privacy) { state.open("permissionManager") } },
        ))
    }
    item(key = "privacyPermLabel") { CategoryHeader("App permissions") }
    item(key = "privacyPerms") {
        GroupCard(listOf("Location", "Camera", "Microphone", "Contacts").map { group ->
            { shape: Shape ->
                val requesting = state.appCatalog.apps.count { group in it.requestedPermissions }
                val allowed = state.appCatalog.apps.count { group in it.grantedPermissions }
                PrefRow(shape, group, "$allowed of $requesting apps allowed", permissionGroupSymbols[group] ?: "privacy_tip", SettingsPalette.Bucket.Privacy) {
                    state.permGroup = group
                    state.open("permTargets")
                }
            }
        })
    }
    item(key = "privacyFooter") { FooterText("Permissions, account activity, personal data. Account activity needs Google services that do not exist on this host; permission state here is the preview catalog.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.safetyContent(state: SettingsState, system: SystemUiState) {
    item(key = "safetyMain") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Screen lock", when (system.securityMode) { SecurityMode.SWIPE -> "Swipe"; SecurityMode.PIN -> "PIN"; SecurityMode.PATTERN -> "Pattern"; SecurityMode.PASSWORD -> "Password" }, "lock", SettingsPalette.Bucket.Safety) { state.open("security") }
            },
            { shape: Shape -> PrefRow(shape, "Location", if (system.location) "On" else "Off", "location_on", SettingsPalette.Bucket.Safety) { state.open("location") } },
            { shape: Shape ->
                PrefRow(shape, "App security", "Permissions, screen lock, device admin", "shield", SettingsPalette.Bucket.Safety) { state.open("permissionManager") }
            },
            { shape: Shape -> SwitchRow(shape, "Find My Device", state.securityState.findMyDevice) { state.securityState.findMyDevice = it } },
        ))
    }
    item(key = "safetyFooter") { FooterText("Safety Center content is summarized from shared preview state; this host has no Play Protect or account services.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.locationContent(state: SettingsState, system: SystemUiState) {
    item(key = "locationSwitch") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Use location", system.location, highlighted = state.highlightKey == "use") { system.location = it } },
        ))
    }
    val recent = state.appCatalog.apps.filter { "Location" in it.requestedPermissions && "Location" in it.grantedPermissions }
    if (recent.isNotEmpty()) {
        item(key = "locationRecentLabel") { CategoryHeader("Recent access") }
        item(key = "locationRecent") {
            GroupCard(recent.map { app ->
                { shape: Shape ->
                    PrefRow(shape, app.label, "Allowed · preview access record", app.symbol, SettingsPalette.Bucket.Location) {
                        state.selectedAppId = app.id
                        state.open("appPermissions")
                    }
                }
            })
        }
    }
    item(key = "locationSeeAll") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "See all", null, "chevron_right", SettingsPalette.Bucket.Location) {
                    state.permGroup = "Location"
                    state.open("permTargets")
                }
            },
            { shape: Shape ->
                PrefRow(shape, "App location permissions", null, "location_on", SettingsPalette.Bucket.Location) {
                    state.permGroup = "Location"
                    state.open("permTargets")
                }
            },
            { shape: Shape -> PrefRow(shape, "Location services", null, "location_on", SettingsPalette.Bucket.Location) { state.open("locationServices") } },
        ))
    }
    item(key = "locationFooterText") { FooterText("Apps with the nearby devices permission can determine the relative position of connected devices.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.locationServicesContent(state: SettingsState, system: SystemUiState) {
    val l = state.locationState
    item(key = "locSvcRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Wi\u2011Fi scanning", l.wifiScanning) { l.wifiScanning = it } },
            { shape: Shape -> SwitchRow(shape, "Bluetooth scanning", l.bluetoothScanning) { l.bluetoothScanning = it } },
        ))
    }
    item(key = "locSvcFooter") { FooterText("Scanning preferences are recorded only; no host scanning occurs. Preview location: Ho Chi Minh City. Desktop location is never queried.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.batteryContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    item(key = "batteryHeader") {
        // Reference header: large light percent, thick level bar, status below.
        Column(Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.groupCardMarginHorizontal)) {
            // Percent sign is a smaller baseline-aligned span in the reference
            // header (glyph ~86px tall vs 121px digits at 420dpi).
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 64.sp, fontWeight = FontWeight.Light)) {
                        append(system.batteryPercent.toString())
                    }
                    withStyle(SpanStyle(fontSize = 40.sp, fontWeight = FontWeight.Light)) {
                        append("%")
                    }
                },
                lineHeight = 68.sp,
            )
            Box(
                Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Box(
                    Modifier.fillMaxHeight().fillMaxWidth((system.batteryPercent / 100f).coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurface),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    system.charging -> "Charging…"
                    system.batteryPercent >= 100 -> "Charged"
                    else -> "Not charging"
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    item(key = "batteryMain") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Battery usage", "View usage since last full charge", "battery_full", SettingsPalette.Bucket.Battery) { state.open("batteryUsage") } },
            { shape: Shape -> PrefRow(shape, "Battery Saver", if (system.batterySaver) "On" else "Off", "battery_saver", SettingsPalette.Bucket.Battery) { state.open("batterySaverPage") } },
            { shape: Shape -> PrefRow(shape, "Battery Manager", null, "battery_full", SettingsPalette.Bucket.Battery) { state.open("smartBattery") } },
        ))
    }
    item(key = "batteryPercentRow") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Battery percentage", "Show battery percentage in status bar", "battery_full", SettingsPalette.Bucket.Battery,
                    onClick = { system.showBatteryPercentage = !system.showBatteryPercentage },
                    trailing = { Switch(system.showBatteryPercentage, { system.showBatteryPercentage = it }) })
            },
        ))
    }
    item(key = "batteryFooter") {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.groupCardMarginHorizontal, vertical = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            HuiSymbol("info", size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(
                "Remaining battery life is approximate and can change based on usage",
                Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.batteryUsageContent(state: SettingsState, system: SystemUiState) {
    item(key = "batteryUsageRows") {
        GroupCard(listOf("Screen" to 38, "Apps" to 27, "System" to 12, "Idle" to 23).map { (label, pct) ->
            { shape: Shape ->
                Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp)) {
                    Text("$label · $pct%", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    HuiWavyLinearProgress(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth())
                }
            }
        })
    }
    item(key = "batteryUsageFooter") { FooterText("Usage breakdown is labeled local preview data since the last full charge.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.batterySaverContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val sys = state.systemSettings
    item(key = "batterySaverMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Battery Saver", system.batterySaver, highlighted = state.highlightKey == "saver") { system.batterySaver = it } },
            { shape: Shape ->
                PrefRow(shape, "Turn on automatically", sys.batterySaverSchedule, "schedule", SettingsPalette.Bucket.Battery) {
                    onRadioPicker(RadioPicker("Turn on automatically", listOf("Never", "At 5% battery", "At 15% battery"), { sys.batterySaverSchedule }) { sys.batterySaverSchedule = it })
                }
            },
        ))
    }
    item(key = "batterySaverFooter") { FooterText("Automatic trigger levels are recorded preview preferences; the saver switch itself is shared state.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.smartBatteryContent(state: SettingsState, system: SystemUiState) {
    val sys = state.systemSettings
    item(key = "smartBatteryRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Adaptive Battery", sys.adaptiveBattery) { sys.adaptiveBattery = it } },
            { shape: Shape -> SwitchRow(shape, "Adaptive charging", sys.adaptiveCharging) { sys.adaptiveCharging = it } },
        ))
    }
    item(key = "smartBatteryFooter") { FooterText("Adaptive preferences are recorded only; this host has no battery-learning service.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.aboutContent(
    state: SettingsState, system: SystemUiState, onEditDeviceName: () -> Unit,
) {
    item(key = "aboutBasicLabel") { CategoryHeader("Basic info") }
    item(key = "aboutBasic") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Device name", system.deviceName, "phone_android", SettingsPalette.Bucket.About) { onEditDeviceName() } },
            { shape: Shape -> PrefRow(shape, "Account", "preview@example.com (local preview account)", "person", SettingsPalette.Bucket.About) { system.toast = "Google account sign-in is unavailable in this preview" } },
            { shape: Shape -> PrefRow(shape, "Phone number", "+1 555-0100 (local test data)", "call", SettingsPalette.Bucket.About) { system.toast = "Phone number copied (preview)" } },
        ))
    }
    item(key = "aboutLegalLabel") { CategoryHeader("Legal & regulatory") }
    item(key = "aboutLegal") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Legal information", null, "gavel", SettingsPalette.Bucket.About) { state.open("legal") } },
            { shape: Shape -> PrefRow(shape, "Regulatory labels", null, "label", SettingsPalette.Bucket.About) { state.open("regulatory") } },
            { shape: Shape -> PrefRow(shape, "Safety & regulatory manual", null, "menu_book", SettingsPalette.Bucket.About) { state.open("safetyRegulatory") } },
        ))
    }
    item(key = "aboutDetailsLabel") { CategoryHeader("Device details") }
    item(key = "aboutDetails") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "SIM status", state.network.simName, "sim_card", SettingsPalette.Bucket.About) { state.open("simStatus") } },
            { shape: Shape -> PrefRow(shape, "Model", "Pixel 10", "phone_android", SettingsPalette.Bucket.About) { state.open("hardwareInfo") } },
            { shape: Shape -> PrefRow(shape, "E\u200BID", "Not available (preview)", "sim_card", SettingsPalette.Bucket.About) { system.toast = "EID is not available in this preview" } },
            { shape: Shape -> PrefRow(shape, "IMEI", "35-209700-000001-2 (local test data)", "info", SettingsPalette.Bucket.About) { system.toast = "IMEI copied (preview)" } },
            { shape: Shape -> PrefRow(shape, "Aurora version", "17", "android", SettingsPalette.Bucket.About) { state.open("firmware") } },
            { shape: Shape -> PrefRow(shape, "Build number", "CP4A.261205.010 · Tap seven times for developer options", "code", SettingsPalette.Bucket.About, enabled = !system.developerOptions, highlighted = state.highlightKey == "build") { system.tapBuild() } },
            { shape: Shape -> PrefRow(shape, "Uptime", "—", "schedule", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Battery information", "${system.batteryPercent}%", "battery_full", SettingsPalette.Bucket.About) { state.open("batteryInfo") } },
        ))
    }
    item(key = "aboutIdentifiersLabel") { CategoryHeader("Device identifiers") }
    item(key = "aboutIdentifiers") {
        GroupCard(listOf(
            { shape: Shape ->
                val ip = if (system.wifi && state.network.connectedSsid != null) "192.0.2.42 (local test data)" else "—"
                PrefRow(shape, "IP address", ip, "dns", SettingsPalette.Bucket.About) {}
            },
            { shape: Shape -> PrefRow(shape, "Wi\u2011Fi MAC address", "To view, choose saved network", "wifi", SettingsPalette.Bucket.About) { state.open("wifi") } },
            { shape: Shape -> PrefRow(shape, "Device Wi\u2011Fi MAC address", "02:00:00:00:00:00 (local test data)", "wifi", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Bluetooth address", if (system.bluetooth) "02:00:00:00:00:01 (local test data)" else "—", "bluetooth", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Manual", null, "menu_book", SettingsPalette.Bucket.About) { state.open("manual") } },
            { shape: Shape -> PrefRow(shape, "Send feedback", null, "feedback", SettingsPalette.Bucket.About) { system.toast = "Feedback is unavailable in this preview" } },
            { shape: Shape -> PrefRow(shape, "Equipment ID", "Not available (preview)", "info", SettingsPalette.Bucket.About) {} },
        ))
    }
    if (system.developerOptions) {
        item(key = "aboutDevRow") {
            Spacer(Modifier.height(SettingsDimens.groupSpacing))
            GroupCard(listOf(
                { shape: Shape -> PrefRow(shape, "Developer options", "Animation scales, diagnostics", "developer_mode", SettingsPalette.Bucket.About) { state.open("developer") } },
            ))
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.legalContent(state: SettingsState, system: SystemUiState) {
    item(key = "legalRows") {
        GroupCard(listOf(
            { shape: Shape ->
                Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp)) {
                    Text("Licenses", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Aurora source code is available under the Apache License 2.0. See the LICENSE file in the repository. Third-party components retain their upstream licenses (see NOTICE).",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            },
            { shape: Shape -> PrefRow(shape, "Privacy policy", "Unavailable in this preview", "privacy_tip", SettingsPalette.Bucket.About) { system.toast = "Privacy policy is unavailable in this preview" } },
            { shape: Shape -> PrefRow(shape, "Terms of service", "Unavailable in this preview", "gavel", SettingsPalette.Bucket.About) { system.toast = "Terms of service are unavailable in this preview" } },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.safetyRegulatoryContent(state: SettingsState, system: SystemUiState) {
    item(key = "safetyRegRows") {
        GroupCard(listOf(
            { shape: Shape ->
                Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp)) {
                    Text("Safety & regulatory manual", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("This preview device is a local desktop simulation with no radio hardware and no regulatory certification. It is not for sale or use as a radio device.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.hardwareInfoContent(state: SettingsState, system: SystemUiState) {
    item(key = "hardwareRows") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Model", "Pixel 10", "phone_android", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Serial number", "PREVIEW-SN-0001 (local test data)", "info", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Device codename", "tokay (preview)", "info", SettingsPalette.Bucket.About) {} },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.firmwareContent(state: SettingsState, system: SystemUiState) {
    item(key = "firmwareRows") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Aurora version", "17", "android", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Aurora SDK", "37.2", "code", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Aurora security update", "December 5, 2026 (derived from build CP4A.261205.010)", "shield", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Baseband version", "Not available (preview)", "cell_tower", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Kernel version", "Not available (preview)", "terminal", SettingsPalette.Bucket.About) {} },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.batteryInfoContent(state: SettingsState, system: SystemUiState) {
    item(key = "batteryInfoRows") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Battery level", "${system.batteryPercent}%", "battery_full", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Status", if (system.charging) "Charging" else "Not charging", "bolt", SettingsPalette.Bucket.About) {} },
            { shape: Shape -> PrefRow(shape, "Capacity", "4,870 mAh (preview device profile)", "battery_full", SettingsPalette.Bucket.About) {} },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.manualContent(state: SettingsState, system: SystemUiState) {
    item(key = "manualText") {
        GroupCard(listOf(
            { shape: Shape ->
                Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp)) {
                    Text("Manual", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("The full user manual for this preview build ships with the Aurora repository (README.md). No network connection is required or available for manual content in this preview.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.connectedDevicesContent(
    state: SettingsState, system: SystemUiState, onUsbConfig: () -> Unit,
) {
    val sys = state.systemSettings
    val connectedBt = state.network.bluetoothDevices.firstOrNull { it.connected }
    item(key = "connDevMain") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Bluetooth", when {
                    !system.bluetooth -> "Off"
                    connectedBt != null -> connectedBt.displayName
                    else -> "On"
                }, "bluetooth", SettingsPalette.Bucket.ConnectedDevice, highlighted = state.highlightKey == "bluetooth") { state.open("bluetooth") }
            },
            { shape: Shape -> SwitchRow(shape, "NFC", sys.nfcEnabled) { sys.nfcEnabled = it } },
            { shape: Shape -> PrefRow(shape, "Cast", "No devices (preview)", "cast", SettingsPalette.Bucket.ConnectedDevice) { system.toast = "Casting is unavailable in this preview" } },
            { shape: Shape -> PrefRow(shape, "USB", system.usbMode, "usb", SettingsPalette.Bucket.ConnectedDevice) { onUsbConfig() } },
            { shape: Shape -> PrefRow(shape, "Printing", "No printers available (preview)", "print", SettingsPalette.Bucket.ConnectedDevice) { system.toast = "Printing is unavailable in this preview" } },
            { shape: Shape -> SwitchRow(shape, "Nearby Share", sys.nearbyShare) { sys.nearbyShare = it } },
        ))
    }
    item(key = "connDevFooter") { FooterText("Connected devices are labeled local preview data; no host radios, cast sessions or printers are used.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.wallpaperSettingsContent(state: SettingsState, system: SystemUiState, onWallpaper: () -> Unit) {
    val sys = state.systemSettings
    item(key = "wallpaperType") {
        GroupCard(listOf("Home screen", "Lock screen", "Home and lock screen").map { option ->
            { shape: Shape -> RadioRow(shape, option, sys.wallpaperType == option) { sys.wallpaperType = option } }
        })
    }
    item(key = "wallpaperOpenStyle") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Wallpaper & style", null, "palette", SettingsPalette.Bucket.Wallpaper) { onWallpaper() } },
        ))
    }
    item(key = "wallpaperFooter") { FooterText("Wallpaper selection is rendered by the launcher surface (out of scope here); the apply-to choice is recorded as preview preference state.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.gesturesContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val sys = state.systemSettings
    item(key = "gesturesMain") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "System navigation", if (system.gestureNavigation) "Gesture navigation" else "3-button navigation", "swipe", SettingsPalette.Bucket.System) { state.open("navigation") }
            },
            { shape: Shape -> SwitchRow(shape, "Quick wallet", sys.quickWallet) { sys.quickWallet = it } },
            { shape: Shape -> SwitchRow(shape, "Flip camera for selfie", sys.flipCamera) { sys.flipCamera = it } },
            { shape: Shape -> SwitchRow(shape, "Swipe to split", sys.swipeToSplit) { sys.swipeToSplit = it } },
            { shape: Shape ->
                PrefRow(shape, "Power button long-press", sys.powerButtonLongPress, "power_settings_new", SettingsPalette.Bucket.System) {
                    onRadioPicker(RadioPicker("Power button long-press", listOf("Assistant", "Power menu"), { sys.powerButtonLongPress }) { sys.powerButtonLongPress = it })
                }
            },
            { shape: Shape -> PrefRow(shape, "Shortcut to prevent ringing", if (state.sound.preventRinging) "On" else "Off", "gesture", SettingsPalette.Bucket.System) { state.open("preventRinging") } },
        ))
    }
    item(key = "gesturesFooter") { FooterText("Gesture toggles are recorded preview preferences; system navigation mode itself is live shared state. Double-twist camera, lift-to-wake and tap-to-wake live on the Display page.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.wifiPrefsContent(state: SettingsState, system: SystemUiState) {
    val n = state.network
    item(key = "wifiPrefsMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Auto\u2011connect", n.wifiAutoConnect) { n.wifiAutoConnect = it } },
            { shape: Shape -> SwitchRow(shape, "Notify me about open networks", n.wifiNotifyOpen) { n.wifiNotifyOpen = it } },
            { shape: Shape -> PrefRow(shape, "Install certificates", null, "verified_user", SettingsPalette.Bucket.Network) { system.toast = "Certificate installation is unavailable in this preview" } },
        ))
    }
    item(key = "wifiPrefsFooter") { FooterText("Preferences apply to this preview's saved-network auto-connect behavior only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.talkbackContent(state: SettingsState, system: SystemUiState) {
    item(key = "talkbackRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Talkback", state.accessibilityState.talkback) { state.accessibilityState.talkback = it } },
        ))
    }
    item(key = "talkbackFooter") { FooterText("No screen-reader or text-to-speech engine exists on this host; the preference is recorded only. Semantic labels on controls are provided throughout the preview.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.voiceAccessContent(state: SettingsState, system: SystemUiState) {
    item(key = "voiceAccessRows") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Voice Access", state.accessibilityState.voiceAccess) { state.accessibilityState.voiceAccess = it } },
        ))
    }
    item(key = "voiceAccessFooter") { FooterText("Voice control needs on-device speech services that do not exist on this host; the preference is recorded only.") }
}

/**
 * Developer options restructured from pinned `development_settings.xml`
 * (category order/keys verbatim). Wired rows (USB debugging/config, scales,
 * layout bounds, pointer location, force RTL) bind shared state; the rest are
 * recorded toggles/lists in `SystemUiState.devToggles/devLists` (persisted).
 * Per user direction this page is exempt from the strict 1:1 bar.
 */
private fun androidx.compose.foundation.lazy.LazyListScope.developerContent(
    state: SettingsState, system: SystemUiState,
    onUsbConfig: () -> Unit, onRadioPicker: (RadioPicker) -> Unit,
) {
    fun devToggleRow(key: String, title: String, default: Boolean = false): @Composable (Shape) -> Unit =
        { shape: Shape ->
            val checked = system.devToggles[key] ?: default
            SwitchRow(shape, title, checked) { system.devToggles[key] = it }
        }
    fun devLinkRow(title: String, action: () -> Unit): @Composable (Shape) -> Unit =
        { shape: Shape -> PrefRow(shape, title, null, null, null) { action() } }
    fun devListRow(key: String, title: String, options: List<String>, def: String): @Composable (Shape) -> Unit =
        { shape: Shape ->
            PrefRow(shape, title, system.devLists[key] ?: def, null, null) {
                onRadioPicker(RadioPicker(title, options, { system.devLists[key] ?: def }) { system.devLists[key] = it })
            }
        }
    fun toast(title: String): () -> Unit = { system.toast = "$title is unavailable in this preview" }

    // debug_misc_category (untitled in XML)
    item(key = "devMisc") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Memory", "2.4 GB of 12 GB used (local preview)", "memory", SettingsPalette.Bucket.System) { state.open("runningServices") } },
            devLinkRow("Bug report", toast("Bug report")),
            devLinkRow("Bug report handler", toast("Bug report handler")),
            devToggleRow("system_server_heap_dump", "Capture system heap dump"),
            devLinkRow("Memory Tagging Extension", toast("Memory Tagging Extension")),
            devLinkRow("Local backup password", toast("Local backup password")),
            { shape: Shape -> SwitchRow(shape, "Keep screen on", system.keepScreenOn) { system.keepScreenOn = it } },
            devToggleRow("hdcp_checking", "HDCP checking"),
            { shape: Shape -> SwitchRow(shape, "OEM unlocking", system.oemUnlocking) { system.oemUnlocking = it } },
            devToggleRow("enable_16k_pages", "Boot with 16 KB page size"),
            devToggleRow("disable_userspace_aoa", "Disable Userspace AOA"),
            { shape: Shape -> PrefRow(shape, "Running services", "2.4 GB of 12 GB used (local preview)", "memory", SettingsPalette.Bucket.System) { state.open("runningServices") } },
            devLinkRow("Picture color mode", toast("Picture color mode")),
            devLinkRow("Select WebView provider", toast("WebView provider selection")),
            devLinkRow("WebView launch devtools", toast("WebView launch devtools")),
            devToggleRow("color_temperature", "Cool color temperature"),
            devToggleRow("ota_disable_automatic_update", "Automatic system updates", default = true),
            devLinkRow("DSU Loader", toast("DSU Loader")),
            devLinkRow("System UI demo mode", toast("System UI demo mode")),
            devLinkRow("Quick settings developer tiles", toast("Quick settings developer tiles")),
            devLinkRow("Grammatical gender", toast("Grammatical gender")),
        ))
    }
    item(key = "devDebuggingLabel") { CategoryHeader("Debugging") }
    item(key = "devDebugging") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "USB debugging", system.usbDebugging, highlighted = state.highlightKey == "usb") { system.usbDebugging = it } },
            { shape: Shape -> SwitchRow(shape, "Wireless debugging", system.wirelessDebugging) { system.wirelessDebugging = it } },
            devLinkRow("Revoke USB debugging authorizations", toast("USB debugging authorization revocation")),
            devToggleRow("adb_authorization_timeout", "Disable adb authorization timeout"),
            devToggleRow("enable_terminal", "Enable terminal"),
            devToggleRow("linux_terminal", "Enable Linux terminal"),
            devToggleRow("bugreport_in_power", "Bug report shortcut in power menu"),
            devToggleRow("enable_verbose_vendor_logging", "Enable verbose vendor logging"),
            devToggleRow("verbose_printer_logging", "Verbose print logging"),
            devToggleRow("automatic_system_server_heap_dumps", "Automatically capture system heap dumps"),
            devToggleRow("debug_view_attributes", "Debug view attributes"),
            devLinkRow("Select debug app", toast("Debug app selection")),
            devToggleRow("wait_for_debugger", "Wait for debugger"),
            devToggleRow("verify_apps_over_usb", "Verify apps over USB"),
            devToggleRow("art_verifier_for_debuggable", "Verify bytecode of debuggable apps"),
            devListRow("select_logd_size", "Logger buffer sizes", listOf("2 MB", "4 MB", "8 MB", "16 MB"), "4 MB"),
            devListRow("select_logpersist", "Log persist", listOf("Off", "On", "Errors"), "Off"),
            devToggleRow("camera_laser_sensor_switch", "Camera Laser Sensor"),
            devLinkRow("Feature flags", toast("Feature flags")),
            devToggleRow("enable_gpu_debug_layers", "Enable GPU debug layers"),
            devToggleRow("enable_angle_as_system_driver", "Experimental: Enable ANGLE"),
            devToggleRow("disable_game_default_frame_rate", "Disable default frame rate for games"),
            devLinkRow("Graphics Driver Preferences", toast("Graphics Driver Preferences")),
            devLinkRow("App Compatibility Changes", toast("App Compatibility Changes")),
            devToggleRow("show_refresh_rate", "Show refresh rate"),
            devToggleRow("show_hdr_sdr_ratio", "Show HDR/SDR ratio"),
            devToggleRow("overlay_settings", "Allow screen overlays on Settings"),
            devToggleRow("pref_key_peak_refresh_rate", "Force peak refresh rate"),
            devToggleRow("allow_mock_modem", "Allow Mock Modem"),
        ))
    }
    item(key = "devNetworkingLabel") { CategoryHeader("Networking") }
    item(key = "devNetworking") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Bluetooth", null, "bluetooth", SettingsPalette.Bucket.System) { state.open("bluetooth") } },
            devToggleRow("wifi_display_certification", "Wi\u2011Fi display certification"),
            devToggleRow("wifi_verbose_logging", "Wi\u2011Fi verbose logging"),
            devToggleRow("wifi_scan_throttling", "Wi\u2011Fi scan throttling"),
            devToggleRow("wifi_non_persistent_mac_randomization", "Wi\u2011Fi non-persistent MAC randomization"),
            devToggleRow("mobile_data_always_on", "Mobile data always on"),
            devToggleRow("tethering_hardware_offload", "Tethering hardware acceleration"),
            devListRow("ingress_rate_limit", "Network download rate limit", listOf("Off", "1 Mbps", "10 Mbps"), "Off"),
            { shape: Shape -> PrefRow(shape, "Default USB configuration", system.usbMode, "usb", SettingsPalette.Bucket.System) { onUsbConfig() } },
            devToggleRow("nfc_verbose_vendor_log", "NFC verbose vendor debug log"),
            devToggleRow("nfc_snoop_log", "NFC NCI unfiltered log"),
        ))
    }
    item(key = "devInputLabel") { CategoryHeader("Input") }
    item(key = "devInput") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Show taps", system.showTaps) { system.showTaps = it } },
            { shape: Shape -> SwitchRow(shape, "Pointer location", system.pointerLocation) { system.pointerLocation = it } },
            devToggleRow("show_key_presses", "Show key presses"),
            devToggleRow("touchpad_visualizer", "Touchpad visualizer"),
        ))
    }
    item(key = "devDrawingLabel") { CategoryHeader("Drawing") }
    item(key = "devDrawing") {
        GroupCard(listOf(
            devToggleRow("show_screen_updates", "Show surface updates"),
            { shape: Shape -> SwitchRow(shape, "Show layout bounds", system.layoutBounds) { system.layoutBounds = it } },
            { shape: Shape -> SwitchRow(shape, "Force RTL layout direction", system.rtl) { system.rtl = it } },
        ))
    }
    val scales = listOf(0f, .5f, 1f, 1.5f, 2f, 5f, 10f)
    fun scaleLabel(v: Float) = if (v == 0f) "Animation off" else "${v}×"
    item(key = "developerWindowScale") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        Text("Window animation scale", Modifier.padding(horizontal = SettingsDimens.groupCardMarginHorizontal, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
        GroupCard(scales.map { scale ->
            { shape: Shape -> RadioRow(shape, scaleLabel(scale), system.windowAnimationScale == scale) { system.windowAnimationScale = scale } }
        })
    }
    item(key = "developerTransitionScale") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        Text("Transition animation scale", Modifier.padding(horizontal = SettingsDimens.groupCardMarginHorizontal, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
        GroupCard(scales.map { scale ->
            { shape: Shape -> RadioRow(shape, scaleLabel(scale), system.transitionAnimationScale == scale) { system.transitionAnimationScale = scale } }
        })
    }
    item(key = "developerAnimatorScale") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        Text("Animator duration scale", Modifier.padding(horizontal = SettingsDimens.groupCardMarginHorizontal, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
        GroupCard(scales.map { scale ->
            { shape: Shape -> RadioRow(shape, scaleLabel(scale), system.animationScale == scale, highlighted = state.highlightKey == "animator" && scale == system.animationScale) { system.animationScale = scale } }
        })
    }
    item(key = "devDrawingRest") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            devListRow("overlay_display_devices", "Overlay display devices", listOf("None", "720p", "1080p", "1440p"), "None"),
            devToggleRow("shade_display_awareness", "Shade display awareness"),
            devListRow("density", "Smallest width", listOf("320dp", "360dp", "400dp", "411dp", "440dp"), "411dp"),
            devListRow("display_cutout_emulation", "Display cutout", listOf("None", "Waterfall", "Tall", "Double"), "None"),
            devToggleRow("transparent_navigation_bar", "Transparent navigation bar"),
        ))
    }
    item(key = "devHwLabel") { CategoryHeader("Hardware-accelerated rendering") }
    item(key = "devHw") {
        GroupCard(listOf(
            devToggleRow("show_hw_screen_updates", "Show HW screen updates"),
            devToggleRow("show_hw_layers_updates", "Show HW layers updates"),
            devToggleRow("debug_hw_overdraw", "Profile GPU rendering"),
            devToggleRow("show_non_rect_clip", "Show non-rectangular clip region"),
            devToggleRow("hwui_force_dark", "Override force-dark"),
            devToggleRow("force_msaa", "Force 4x MSAA"),
            devToggleRow("disable_overlays", "Disable HW overlays"),
            devListRow("simulate_color_space", "Simulate color space", listOf("Off", "sRGB", "Display P3", "NTSC 1953", "BT.709"), "Off"),
        ))
    }
    item(key = "devMediaLabel") { CategoryHeader("Media") }
    item(key = "devMedia") {
        GroupCard(listOf(
            devToggleRow("usb_audio", "Disable USB audio routing"),
            devLinkRow("Transcode settings", toast("Transcode settings")),
            devLinkRow("Media DRM settings", toast("Media DRM settings")),
        ))
    }
    item(key = "devMonitoringLabel") { CategoryHeader("Monitoring") }
    item(key = "devMonitoring") {
        GroupCard(listOf(
            devToggleRow("strict_mode", "Strict mode"),
            devToggleRow("track_frame_time", "Profile GPU rendering (frames)"),
        ))
    }
    item(key = "devAppsLabel") { CategoryHeader("Apps") }
    item(key = "devApps") {
        GroupCard(listOf(
            devToggleRow("immediately_destroy_activities", "Don't keep activities"),
            devListRow("app_process_limit", "Background process limit",
                listOf("Standard", "At most 1 process", "At most 2 processes", "At most 3 processes", "At most 4 processes", "No background processes"), "Standard"),
            devToggleRow("background_check", "Background check"),
            devToggleRow("show_first_crash_dialog", "Always show crash dialog"),
            devToggleRow("show_all_anrs", "Show all ANRs"),
            devToggleRow("cached_apps_freezer", "Suspend execution for cached apps"),
            devToggleRow("show_notification_channel_warnings", "Show notification channel warnings"),
            devToggleRow("disable_screen_share_protections_for_apps_and_notifications", "Disable screen share protections"),
            devLinkRow("Reset notification importance", toast("Notification importance reset")),
            devLinkRow("Inactive apps", toast("Inactive apps")),
            devToggleRow("force_allow_on_external", "Force allow apps on external storage"),
            devLinkRow("Reset ShortcutManager rate-limiting", toast("ShortcutManager reset")),
            devToggleRow("disable_phantom_process_monitor", "Disable child process restrictions"),
            devToggleRow("force_enable_notes_role", "Force enable Notes role"),
            devToggleRow("enable_webapp_minter", "Enable Web App Installer Service"),
        ))
    }
    item(key = "devWindowLabel") { CategoryHeader("Window management") }
    item(key = "devWindow") {
        GroupCard(listOf(
            devToggleRow("force_resizable_activities", "Force activities to be resizable"),
            devToggleRow("enable_non_resizable_multi_window", "Enable non-resizable in multi window"),
            devToggleRow("override_desktop_mode_features", "Override desktop mode features"),
            devToggleRow("enable_freeform_support", "Enable freeform windows"),
            devToggleRow("force_desktop_mode_on_external_displays", "Force desktop mode on external displays"),
        ))
    }
    item(key = "devAutofillLabel") { CategoryHeader("Autofill") }
    item(key = "devAutofill") {
        GroupCard(listOf(
            devListRow("autofill_logging_level", "Logging level", listOf("Verbose", "Warnings only", "Errors only"), "Warnings only"),
            devListRow("autofill_max_partitions", "Max requests per session", listOf("4", "8", "16", "32"), "8"),
            devListRow("autofill_visible_datasets", "Max visible datasets", listOf("2", "4", "6", "8"), "4"),
            devLinkRow("Reset to default values", toast("Autofill reset")),
        ))
    }
    item(key = "devStorageLabel") { CategoryHeader("Storage") }
    item(key = "devStorage") {
        GroupCard(listOf(
            devLinkRow("Shared data", toast("Shared data")),
        ))
    }
    item(key = "devLocationLabel") { CategoryHeader("Location") }
    item(key = "devLocation") {
        GroupCard(listOf(
            devLinkRow("Select mock location app", toast("Mock location app selection")),
            devToggleRow("enable_gnss_raw_meas_full_tracking", "Force full GNSS measurements"),
        ))
    }
    item(key = "devInputMethodLabel") { CategoryHeader("Input Method") }
    item(key = "devInputMethod") {
        GroupCard(listOf(
            devLinkRow("Stylus handwriting", toast("Stylus handwriting")),
        ))
    }
    item(key = "devFooter") { FooterText("Developer options are recorded preview preferences; only animation scales, layout bounds, pointer location and force RTL change this preview live.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.searchContent(state: SettingsState, system: SystemUiState) {
    item(key = "searchBarRow") {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { state.back() }, modifier = Modifier.semantics { contentDescription = "Back" }) {
                HuiSymbol("arrow_back")
            }
            Row(
                Modifier.weight(1f).heightIn(min = SettingsDimens.searchBarMinHeight)
                    .clip(RoundedCornerShape(SettingsDimens.searchBarCornerRadius))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(SettingsDimens.searchBarStrokeWidth, MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(SettingsDimens.searchBarCornerRadius))
                    .padding(horizontal = SettingsDimens.searchBarInnerPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HuiSymbol("search", size = SettingsDimens.searchBarIconSize, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                BasicTextField(
                    value = state.query, onValueChange = { state.query = it }, singleLine = true,
                    textStyle = TextStyle(fontSize = SettingsDimens.searchBarTextSize, lineHeight = SettingsDimens.searchBarTextSize * 1.4f,
                        color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f).padding(start = SettingsDimens.searchBarTitleMarginStart)
                        .semantics { contentDescription = "Search settings" },
                )
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { state.query = "" }) { HuiSymbol("close") }
                }
            }
        }
    }
    if (state.query.isEmpty()) {
        if (state.searchRecents.isNotEmpty()) {
            item(key = "searchRecentsLabel") { CategoryHeader("Recent searches") }
            item(key = "searchRecents") {
                GroupCard(state.searchRecents.map { recent ->
                    { shape: Shape -> PrefRow(shape, recent, null, "history", SettingsPalette.Bucket.System) { state.query = recent } }
                })
            }
            item(key = "searchClearRecents") {
                TextButton(onClick = { state.searchRecents.clear() }, modifier = Modifier.padding(horizontal = 16.dp)) { Text("Clear searches") }
            }
        }
        item(key = "searchTopLabel") { CategoryHeader("Top settings") }
        item(key = "searchTop") {
            GroupCard(SettingsCategories.all.take(6).map { category ->
                { shape: Shape ->
                    PrefRow(shape, category.title, liveSummary(category.id, state, system), category.symbol, category.bucket, homepage = true) {
                        if (category.id == "wallpaper") state.open("wallpaperSettings")
                        else if (category.id == "accountsBackup") state.open("backup")
                        else state.open(category.id)
                    }
                }
            })
        }
    } else {
        val ranked = rankedSearchEntries(state.query)
        if (ranked.isEmpty()) {
            item(key = "searchEmpty") {
                Text("No settings found", Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            ranked.forEachIndexed { index, entry ->
                item(key = "searchResult_${entry.page}_${entry.title}") {
                    Column(Modifier.padding(horizontal = SettingsDimens.groupCardMarginHorizontal)) {
                        if (index == 0) Spacer(Modifier.height(4.dp))
                        PrefRow(
                            RoundedCornerShape(SettingsCorner.preference), entry.title,
                            SettingsCategories.byId(entry.page)?.title ?: pageTitle(entry.page, state),
                            entry.symbol, entry.bucket, homepage = true,
                        ) {
                            state.recordSearch(state.query)
                            state.openSearch(if (entry.page == "accountsBackup") "backup" else entry.page, entry.highlightKey)
                        }
                        if (index < ranked.lastIndex) Spacer(Modifier.height(SettingsDimens.groupItemSpacing))
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.allServicesContent(state: SettingsState, system: SystemUiState) {
    val app = state.appCatalog.byId(state.selectedAppId)
    item(key = "allServicesRows") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "No services declared", "This preview catalog declares no background services for ${app?.label ?: "this app"}", "apps", SettingsPalette.Bucket.Apps) {} },
        ))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.timeSpentContent(state: SettingsState, system: SystemUiState) {
    val app = state.appCatalog.byId(state.selectedAppId)
    if (app == null) {
        item(key = "timeSpentMissing") { FooterText("No app selected.") }
        return
    }
    item(key = "timeSpentRows") {
        GroupCard(listOf(
            { shape: Shape ->
                Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp)) {
                    Text("Time spent in app", style = MaterialTheme.typography.titleMedium)
                    Text("${app.timeSpentMinutes / 60} h ${app.timeSpentMinutes % 60} m today (preview)", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    HuiWavyLinearProgress(progress = { (app.timeSpentMinutes / 480f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
            },
        ))
    }
    item(key = "timeSpentFooter") { FooterText("Usage time is labeled local preview data derived from the catalog entry.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.bluetoothContent(state: SettingsState, system: SystemUiState) {
    val scanning = state.network.btScanning
    item(key = "btSwitch") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Use Bluetooth", system.bluetooth, highlighted = state.highlightKey == "bluetooth") { system.bluetooth = it } },
        ))
    }
    if (system.bluetooth) {
        val paired = state.network.bluetoothDevices.filter { it.paired }
        if (paired.isNotEmpty()) {
            item(key = "btYourDevicesLabel") { CategoryHeader("Your devices") }
            item(key = "btPaired") {
                GroupCard(paired.map { device ->
                    { shape: Shape ->
                        PrefRow(shape, device.displayName, if (device.connected) "Connected" else "Paired", device.symbol, SettingsPalette.Bucket.ConnectedDevice,
                            trailing = {
                                IconButton(onClick = {
                                    state.selectedBluetoothDevice = device.name
                                    state.open("btDevice")
                                }, modifier = Modifier.semantics { contentDescription = "Settings for ${device.displayName}" }) {
                                    HuiSymbol("settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }) {
                            if (device.connected) {
                                device.connected = false
                            } else {
                                state.network.bluetoothDevices.forEach { if (it.kind == device.kind) it.connected = false }
                                device.connected = true
                            }
                        }
                    }
                })
            }
        }
        item(key = "btAvailableLabel") { CategoryHeader("Available devices") }
        item(key = "btScan") {
            LaunchedEffect(scanning) {
                if (scanning) {
                    kotlinx.coroutines.delay(2000)
                    state.network.btScanning = false
                }
            }
            GroupCard(listOf(
                { shape: Shape ->
                    PrefRow(shape, if (scanning) "Scanning…" else "Scan for devices", "Local preview scan results", "bluetooth_searching", SettingsPalette.Bucket.ConnectedDevice) {
                        state.network.btScanning = true
                    }
                },
            ))
        }
        val available = state.network.bluetoothDevices.filter { !it.paired }
        if (available.isNotEmpty()) {
            item(key = "btAvailable") {
                Spacer(Modifier.height(SettingsDimens.groupSpacing))
                GroupCard(available.map { device ->
                    { shape: Shape ->
                        PrefRow(shape, device.displayName, "Tap to pair", device.symbol, SettingsPalette.Bucket.ConnectedDevice) {
                            device.paired = true
                            system.toast = "Paired with ${device.displayName} (preview)"
                        }
                    }
                })
            }
        }
    }
    item(key = "btFooter") { FooterText(if (system.bluetooth) "Devices are labeled local preview data; no host Bluetooth is used." else "Turn on Bluetooth to see available preview devices.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.btDeviceContent(
    state: SettingsState, system: SystemUiState, onTextEditor: (TextEditor) -> Unit,
) {
    val device = state.network.bluetoothDevices.firstOrNull { it.name == state.selectedBluetoothDevice }
    if (device == null) {
        item(key = "btDeviceMissing") { FooterText("No device selected.") }
        return
    }
    item(key = "btDeviceHeader") {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(SettingsCorner.medium))
                .background(SettingsPalette.background(SettingsPalette.Bucket.ConnectedDevice, MaterialTheme.colorScheme.surfaceBright.luminanceIsDark())),
                contentAlignment = Alignment.Center) {
                HuiSymbol(device.symbol, size = 40.dp, tint = SettingsPalette.foreground(SettingsPalette.Bucket.ConnectedDevice))
            }
            Spacer(Modifier.height(16.dp))
            Text(device.displayName, style = MaterialTheme.typography.titleLargeEmphasized)
            Text(device.kind, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
    item(key = "btDeviceMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Connected", device.connected && device.paired, enabled = device.paired) { on -> if (on) device.connected = true else device.connected = false } },
            { shape: Shape ->
                PrefRow(shape, "Device name", device.displayName, "edit", SettingsPalette.Bucket.ConnectedDevice) {
                    onTextEditor(TextEditor("Device name", device.displayName) { if (it.isNotBlank()) device.rename = it })
                }
            },
            { shape: Shape -> PrefRow(shape, "Address", device.addressPreview, "bluetooth", SettingsPalette.Bucket.ConnectedDevice) {} },
        ))
    }
    item(key = "btDeviceUnpair") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Unpair", null, "close", SettingsPalette.Bucket.ConnectedDevice) {
                    device.paired = false
                    device.connected = false
                    system.toast = "${device.displayName} unpaired (preview)"
                    state.back()
                }
            },
        ))
    }
    item(key = "btDeviceFooter") { FooterText("Pairing, connection and renaming apply to this preview's device catalog only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.openByDefaultContent(state: SettingsState, system: SystemUiState) {
    val app = state.appCatalog.byId(state.selectedAppId)
    if (app == null) {
        item(key = "openDefaultMissing") { FooterText("No app selected.") }
        return
    }
    item(key = "openDefaultMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Open by default", app.openByDefault) { app.openByDefault = it } },
            { shape: Shape ->
                PrefRow(shape, "Clear defaults", null, "delete", SettingsPalette.Bucket.Apps, enabled = app.openByDefault) {
                    app.openByDefault = false
                    system.toast = "Defaults cleared for ${app.label}"
                }
            },
        ))
    }
    item(key = "openDefaultFooter") { FooterText("Default-link state is recorded in this preview's catalog for ${app.label} only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.dataUsageContent(state: SettingsState, system: SystemUiState) {
    val app = state.appCatalog.byId(state.selectedAppId)
    if (app == null) {
        item(key = "dataUsageMissing") { FooterText("No app selected.") }
        return
    }
    item(key = "dataUsageRows") {
        GroupCard(listOf(
            { shape: Shape ->
                Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp)) {
                    Text("Mobile data", style = MaterialTheme.typography.titleMedium)
                    Text(formatMb(app.mobileDataMb), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    HuiWavyLinearProgress(progress = { (app.mobileDataMb / 512.0).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
            },
            { shape: Shape ->
                Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp)) {
                    Text("Wi\u2011Fi data", style = MaterialTheme.typography.titleMedium)
                    Text(formatMb(app.wifiDataMb), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    HuiWavyLinearProgress(progress = { (app.wifiDataMb / 512.0).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
            },
        ))
    }
    item(key = "dataUsageFooter") { FooterText("Usage amounts are labeled local preview data derived from the catalog storage entry.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.appBatteryContent(state: SettingsState, system: SystemUiState) {
    val app = state.appCatalog.byId(state.selectedAppId)
    if (app == null) {
        item(key = "appBatteryMissing") { FooterText("No app selected.") }
        return
    }
    item(key = "appBatteryRows") {
        GroupCard(listOf(
            { shape: Shape ->
                Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceBright).padding(16.dp)) {
                    Text("Battery usage", style = MaterialTheme.typography.titleMedium)
                    Text("${app.batteryUsagePct}% since last full charge (preview)", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    HuiWavyLinearProgress(progress = { app.batteryUsagePct / 100f }, modifier = Modifier.fillMaxWidth())
                }
            },
        ))
    }
    item(key = "appBatteryFooter") { FooterText("Per-app battery usage is labeled local preview data.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.hubContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    val sys = state.systemSettings
    item(key = "hubMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Hub mode", sys.hubMode) { sys.hubMode = it } },
            { shape: Shape ->
                PrefRow(shape, "Clock style", sys.hubClockStyle, "schedule", SettingsPalette.Bucket.HubMode) {
                    onRadioPicker(RadioPicker("Clock style", listOf("Analog", "Digital"), { sys.hubClockStyle }) { sys.hubClockStyle = it })
                }
            },
        ))
    }
    item(key = "hubFooter") { FooterText("Hub mode needs a dock/hub display service that does not exist on this host; preferences are recorded only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.supportContent(state: SettingsState, system: SystemUiState) {
    item(key = "supportMain") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Help & feedback", null, "help", SettingsPalette.Bucket.Support) { system.toast = "Support services are unavailable in this preview" } },
            { shape: Shape -> PrefRow(shape, "About phone", null, "phone_android", SettingsPalette.Bucket.Support) { state.open("about") } },
            { shape: Shape -> PrefRow(shape, "Device diagnostics", null, "info", SettingsPalette.Bucket.Support) { state.open("diagnostics") } },
        ))
    }
    item(key = "supportFooter") { FooterText("Support content needs Google support services that do not exist on this host.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.supervisionContent(state: SettingsState, system: SystemUiState) {
    item(key = "supervisionMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Supervision", state.systemSettings.supervision) { state.systemSettings.supervision = it } },
        ))
    }
    item(key = "supervisionFooter") { FooterText("Supervision needs a supervised Google account service that does not exist on this host; the preference is recorded only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.personalContextContent(state: SettingsState, system: SystemUiState) {
    item(key = "personalContextMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Personal context", state.systemSettings.personalContext) { state.systemSettings.personalContext = it } },
        ))
    }
    item(key = "personalContextFooter") { FooterText("On-device personal-context intelligence is unavailable on this host; the preference is recorded only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.emergencyContent(state: SettingsState, system: SystemUiState) {
    item(key = "emergencyMain") {
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Emergency SOS", state.systemSettings.emergencySos) { state.systemSettings.emergencySos = it } },
            { shape: Shape -> PrefRow(shape, "Medical information", null, "medical_information", SettingsPalette.Bucket.Emergency) { system.toast = "Medical info editing is unavailable in this preview" } },
            { shape: Shape -> PrefRow(shape, "Emergency contacts", "None added (preview)", "person", SettingsPalette.Bucket.Emergency) { system.toast = "Emergency contacts are unavailable in this preview" } },
        ))
    }
    item(key = "emergencyFooter") { FooterText("Emergency SOS, medical info and alerts need telephony/account services that do not exist on this host.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.appsContent(state: SettingsState, system: SystemUiState) {
    // Pinned res/xml/apps.xml structure: recent_apps_category (placeholder recent list +
    // see_all_apps -> ManageApplications), then the General category (Default apps,
    // Cloned Apps, Contacts storage, Unused apps, App battery usage, Special app
    // access) and the Advanced category (Aspect ratio), all in pinned XML order.
    // Permission manager lives on the Privacy page.
    item(key = "appsRecentHeader") { CategoryHeader("Recently opened apps") }
    item(key = "appsRecent") {
        val recent = state.appCatalog.apps.sortedBy { it.lastOpenedMinutesAgo }.take(4)
        val rows = mutableListOf<@Composable (Shape) -> Unit>()
        recent.forEach { app ->
            rows.add { shape: Shape ->
                val ago = app.lastOpenedMinutesAgo
                val summary = when {
                    ago <= 0 -> "0 minutes ago"
                    ago == 1 -> "1 minute ago"
                    else -> "$ago minutes ago"
                }
                PrefRow(shape, app.label, summary, app.symbol, SettingsPalette.Bucket.Apps) {
                    state.selectedAppId = app.id
                    state.open("appInfo")
                }
            }
        }
        rows.add { shape: Shape ->
            PrefRow(shape, "See all apps", null, "chevron_right", SettingsPalette.Bucket.Apps) { state.open("allApps") }
        }
        GroupCard(rows)
    }
    item(key = "appsGeneralHeader") { CategoryHeader("General") }
    item(key = "appsGeneral") {
        val defaults = state.appCatalog.defaultApps
        fun roleLabel(role: String) = state.appCatalog.byId(defaults[role])?.label ?: role
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Default apps", "${roleLabel("browser")}, ${roleLabel("phone")}, and ${roleLabel("messages")}", "apps", SettingsPalette.Bucket.Apps) { state.open("defaultApps") } },
            { shape: Shape ->
                val clonedCount = state.appCatalog.apps.count { it.isCloned }
                val availableCount = state.appCatalog.apps.size - clonedCount
                PrefRow(shape, "Cloned Apps", "$clonedCount cloned, $availableCount available to clone", "content_copy", SettingsPalette.Bucket.Apps) { state.open("clonedApps") }
            },
            { shape: Shape -> PrefRow(shape, "Contacts storage", state.contactsStorageTarget, "person", SettingsPalette.Bucket.Apps) { state.open("contactsStorage") } },
            { shape: Shape ->
                val unusedCount = state.appCatalog.apps.count { isUnusedPreviewApp(it) }
                val unusedSummary = if (unusedCount == 1) "1 unused app" else "$unusedCount unused apps"
                PrefRow(shape, "Unused apps", unusedSummary, "hourglass_empty", SettingsPalette.Bucket.Apps) { state.open("unusedApps") }
            },
            { shape: Shape -> PrefRow(shape, "App battery usage", "Set battery usage for apps", "battery_full", SettingsPalette.Bucket.Apps) { state.open("appBatteryUsage") } },
            { shape: Shape -> PrefRow(shape, "Special app access", null, "apps", SettingsPalette.Bucket.Apps) { state.open("specialAccess") } },
        ))
    }
    item(key = "appsAdvancedHeader") { CategoryHeader("Advanced") }
    item(key = "appsAdvanced") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "Aspect ratio", "Try a new aspect ratio to view an app if it hasn't been designed to fit your ${system.deviceName}", "aspect_ratio", SettingsPalette.Bucket.Apps) { state.open("aspectRatio") } },
        ))
    }
    item(key = "appsFooter") { FooterText("Local preview package data: this host has no PackageManager, so versions, sizes, recency and permission sets are catalog state for this preview session.") }
}

/** Manage-applications list (pinned `ManageApplications` fragment), reached via "See all apps". */
private fun androidx.compose.foundation.lazy.LazyListScope.allAppsContent(state: SettingsState, system: SystemUiState) {
    item(key = "appsTabs") {
        Row(Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.groupCardMarginHorizontal, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All apps", "Disabled").forEach { tab ->
                FilterChip(state.appsTab == tab, { state.appsTab = tab }, label = { Text(tab) })
            }
        }
    }
    item(key = "appsList") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        val visibleApps = if (state.appsTab == "Disabled") state.appCatalog.apps.filter { it.disabled } else state.appCatalog.apps
        if (visibleApps.isEmpty()) {
            FooterText("No disabled apps")
        }
        GroupCard(visibleApps.map { app ->
            { shape: Shape ->
                val stateSuffix = when {
                    app.disabled -> " · Disabled"
                    app.forceStopped -> " · Force stopped"
                    else -> ""
                }
                PrefRow(shape, app.label, "Version ${app.version} · ${formatMb(app.totalSizeMb)}$stateSuffix", app.symbol, SettingsPalette.Bucket.Apps) {
                    state.selectedAppId = app.id
                    state.open("appInfo")
                }
            }
        })
    }
    item(key = "appsFooter") { FooterText("Local preview package data: this host has no PackageManager, so versions, sizes and permission sets are catalog state for this preview session.") }
}

/** Preview "unused" threshold: catalog apps without a seeded recency (see `previewLastOpened` default). */
private fun isUnusedPreviewApp(app: AppInfoState): Boolean = app.lastOpenedMinutesAgo >= 480

private fun androidx.compose.foundation.lazy.LazyListScope.contactsStorageContent(state: SettingsState, system: SystemUiState) {
    // Pinned contacts_storage_settings.xml: TopIntro message + account category
    // (account radios populated by ContactsStorageSettings, then Device only).
    item(key = "contactsStorageIntro") {
        Text(
            "Contacts will be saved to your device and synced to your account by default",
            Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.groupCardMarginHorizontal, vertical = 8.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    item(key = "contactsStorageHeader") { CategoryHeader("Where to save contacts") }
    item(key = "contactsStorageTargets") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "preview@example.com", null, "person", SettingsPalette.Bucket.Apps,
                    onClick = { state.contactsStorageTarget = "preview@example.com" },
                    trailing = { RadioButton(state.contactsStorageTarget == "preview@example.com", { state.contactsStorageTarget = "preview@example.com" }) })
            },
            { shape: Shape ->
                PrefRow(shape, "Device only", "Contacts may not sync or be available on your other devices", "cloud_off", SettingsPalette.Bucket.Apps,
                    onClick = { state.contactsStorageTarget = "Device only" },
                    trailing = { RadioButton(state.contactsStorageTarget == "Device only", { state.contactsStorageTarget = "Device only" }) })
            },
        ))
    }
    item(key = "contactsStorageFooter") { FooterText("Local preview account: the contacts save location is catalog state for this preview session.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.unusedAppsContent(state: SettingsState, system: SystemUiState) {
    // Pinned: ACTION_MANAGE_UNUSED_APPS opens the ManageApplications hibernation-filtered list.
    item(key = "unusedAppsList") {
        val unused = state.appCatalog.apps.filter { isUnusedPreviewApp(it) }.sortedByDescending { it.lastOpenedMinutesAgo }
        if (unused.isEmpty()) {
            FooterText("No unused apps")
        } else {
            GroupCard(unused.map { app ->
                { shape: Shape ->
                    PrefRow(shape, app.label, if (app.hibernation) "Hibernated" else "Unused", app.symbol, SettingsPalette.Bucket.Apps) {
                        state.selectedAppId = app.id
                        state.open("appInfo")
                    }
                }
            })
        }
    }
    item(key = "unusedAppsFooter") { FooterText("Apps that are not used for a while are hibernated automatically. Set App hibernation per app in App info. Local preview catalog state.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.appBatteryUsageContent(state: SettingsState, system: SystemUiState) {
    // Pinned: AppBatteryUsageActivity is ManageApplications with the battery-usage
    // filter; the reference list is alphabetical with name-only rows (no % summaries).
    item(key = "appBatteryUsageList") {
        val sorted = state.appCatalog.apps.sortedBy { it.label }
        GroupCard(sorted.map { app ->
            { shape: Shape ->
                PrefRow(shape, app.label, null, app.symbol, SettingsPalette.Bucket.Apps) {
                    state.selectedAppId = app.id
                    state.open("appInfo")
                }
            }
        })
    }
    item(key = "appBatteryUsageFooter") { FooterText("Battery usage since last full charge. Local preview catalog data.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.clonedAppsContent(state: SettingsState, system: SystemUiState) {
    // Pinned: ManageApplications cloned-apps list (Settings$ClonedAppsListActivity);
    // the dashboard summary counts clones vs apps available to clone.
    item(key = "clonedAppsList") {
        val sorted = state.appCatalog.apps.sortedBy { it.label }
        GroupCard(sorted.map { app ->
            { shape: Shape ->
                PrefRow(shape, app.label, if (app.isCloned) "Cloned" else "Available to clone", app.symbol, SettingsPalette.Bucket.Apps,
                    onClick = {
                        state.selectedAppId = app.id
                        state.open("appInfo")
                    },
                    trailing = {
                        Switch(app.isCloned, { app.isCloned = it }, modifier = Modifier.semantics { contentDescription = "Clone ${app.label}" })
                    })
            }
        })
    }
    item(key = "clonedAppsFooter") { FooterText("Cloned apps run as separate copies with their own data. Local preview catalog state.") }
}

private val aspectRatioOptions = listOf(
    "App default", "Full screen", "Half screen", "Device aspect ratio", "16:9", "3:2", "4:3",
)

private fun androidx.compose.foundation.lazy.LazyListScope.aspectRatioContent(
    state: SettingsState, system: SystemUiState, onRadioPicker: (RadioPicker) -> Unit,
) {
    // Pinned UserAspectRatioAppsPageProvider: intro + Suggested apps / Changed apps
    // sections; per-app options are the pinned user_aspect_ratio_* labels.
    item(key = "aspectRatioIntro") {
        Text(
            "Try a new aspect ratio to view an app if it hasn't been designed to fit your ${system.deviceName}. Some apps may not be optimized for certain aspect ratios.",
            Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.groupCardMarginHorizontal, vertical = 8.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    val suggested = state.appCatalog.apps.filter { state.aspectOf(it.id) == "App default" }.sortedBy { it.label }
    val changed = state.appCatalog.apps.filter { state.aspectOf(it.id) != "App default" }.sortedBy { it.label }
    item(key = "aspectSuggestedHeader") { CategoryHeader("Suggested apps") }
    item(key = "aspectSuggested") {
        if (suggested.isEmpty()) {
            FooterText("No suggested apps")
        } else {
            GroupCard(suggested.map { app ->
                { shape: Shape ->
                    PrefRow(shape, app.label, state.aspectOf(app.id), app.symbol, SettingsPalette.Bucket.Apps) {
                        onRadioPicker(RadioPicker("Aspect ratio", aspectRatioOptions, { state.aspectOf(app.id) }) { state.appAspectRatios[app.id] = it })
                    }
                }
            })
        }
    }
    item(key = "aspectChangedHeader") { CategoryHeader("Changed apps") }
    item(key = "aspectChanged") {
        if (changed.isEmpty()) {
            FooterText("No changed apps")
        } else {
            GroupCard(changed.map { app ->
                { shape: Shape ->
                    PrefRow(shape, app.label, state.aspectOf(app.id), app.symbol, SettingsPalette.Bucket.Apps) {
                        onRadioPicker(RadioPicker("Aspect ratio", aspectRatioOptions, { state.aspectOf(app.id) }) { state.appAspectRatios[app.id] = it })
                    }
                }
            })
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.appInfoContent(state: SettingsState, system: SystemUiState, onForceStop: (String) -> Unit, onRadioPicker: (RadioPicker) -> Unit) {
    val app = state.appCatalog.byId(state.selectedAppId)
    if (app == null) {
        item(key = "appInfoMissing") { FooterText("No app selected.") }
        return
    }
    item(key = "appInfoHeader") {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // SettingsLibEntityHeaderIcon: settingslib_expressive_space_large3 (72dp) tile.
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(SettingsCorner.medium))
                .background(SettingsPalette.background(SettingsPalette.Bucket.Apps, MaterialTheme.colorScheme.surfaceBright.luminanceIsDark())),
                contentAlignment = Alignment.Center) {
                HuiSymbol(app.symbol, size = 40.dp, tint = SettingsPalette.foreground(SettingsPalette.Bucket.Apps))
            }
            Spacer(Modifier.height(16.dp))
            Text(app.label, style = MaterialTheme.typography.titleLargeEmphasized)
            Text("Version ${app.version}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
    // Order follows app_info_settings.xml slices + AppInfoDashboardFragment controllers.
    item(key = "appInfoActions") {
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Force stop", if (app.forceStopped) "Force stopped" else null, "stop_circle", SettingsPalette.Bucket.Apps,
                    enabled = !app.forceStopped && !app.disabled) { onForceStop(app.id) }
            },
            { shape: Shape ->
                PrefRow(shape, if (app.disabled) "Enable" else "Disable", if (app.disabled) "Disabled" else null, "power_settings_new", SettingsPalette.Bucket.Apps) {
                    app.disabled = !app.disabled
                    if (app.disabled) app.forceStopped = true
                }
            },
            { shape: Shape -> PrefRow(shape, "Additional settings in the app", null, "open_in_new", SettingsPalette.Bucket.Apps) { system.toast = "Additional settings live inside ${app.label} itself" } },
        ))
    }
    item(key = "appInfoServices") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "All services", "No services declared (preview)", "apps", SettingsPalette.Bucket.Apps) { state.open("allServices") } },
        ))
    }
    item(key = "appInfoNotifications") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "Notifications", app.notificationsEnabled, enabled = !app.disabled) { app.notificationsEnabled = it } },
        ))
    }
    item(key = "appInfoSubpages") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Permissions",
                    if (app.requestedPermissions.isEmpty()) "No permissions requested"
                    else "${app.grantedPermissions.size} of ${app.requestedPermissions.size} allowed",
                    "privacy_tip", SettingsPalette.Bucket.Apps) { state.open("appPermissions") }
            },
            { shape: Shape -> PrefRow(shape, "Storage & cache", formatMb(app.totalSizeMb), "storage", SettingsPalette.Bucket.Apps) { state.open("appStorage") } },
            { shape: Shape -> PrefRow(shape, "Mobile data & Wi\u2011Fi usage", "${formatMb(app.mobileDataMb + app.wifiDataMb)} total (preview)", "dns", SettingsPalette.Bucket.Apps) { state.open("dataUsage") } },
            { shape: Shape -> PrefRow(shape, "Time spent in app", "${app.timeSpentMinutes / 60} h ${app.timeSpentMinutes % 60} m (preview)", "schedule", SettingsPalette.Bucket.Apps) { state.open("timeSpent") } },
            { shape: Shape -> PrefRow(shape, "Battery", "${app.batteryUsagePct}% (preview)", "battery_full", SettingsPalette.Bucket.Apps) { state.open("appBattery") } },
            { shape: Shape ->
                PrefRow(shape, "App language", app.appLanguage, "language", SettingsPalette.Bucket.Apps) {
                    val options = listOf("System default", "English (United States)", "Tiếng Việt", "Deutsch")
                    onRadioPicker(RadioPicker("App language", options, { app.appLanguage }) { app.appLanguage = it })
                }
            },
            { shape: Shape -> PrefRow(shape, "Open by default", if (app.openByDefault) "On" else "Off", "open_in_new", SettingsPalette.Bucket.Apps) { state.open("openByDefault") } },
            { shape: Shape -> PrefRow(shape, "Memory", "2.4 GB of 12 GB used (local preview)", "memory", SettingsPalette.Bucket.Apps) { state.open("runningServices") } },
        ))
    }
    val defaultRoles = defaultAppRoles.entries.filter { state.appCatalog.defaultApps[it.key] == app.id }
    if (defaultRoles.isNotEmpty()) {
        item(key = "appInfoDefaults") {
            Spacer(Modifier.height(SettingsDimens.groupSpacing))
            GroupCard(defaultRoles.map { (role, title) ->
                { shape: Shape -> PrefRow(shape, title, "Default app", app.symbol, SettingsPalette.Bucket.Apps) { system.toast = "${app.label} is the default for $title in this preview" } }
            })
        }
    }
    item(key = "appInfoAdvanced") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape -> SwitchRow(shape, "App hibernation", app.hibernation) { app.hibernation = it } },
            { shape: Shape -> PrefRow(shape, "App installer", "Preview installer", "android", SettingsPalette.Bucket.Apps) { system.toast = "Installed by the preview catalog" } },
            { shape: Shape ->
                PrefRow(shape, "Modify system settings", if ("Modify system settings" in app.specialAccess) "Allowed" else "Not allowed", "settings", SettingsPalette.Bucket.Apps) {
                    state.specialCategory = "Modify system settings"
                    state.open("specialDetail")
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Display over other apps", if ("Display over other apps" in app.specialAccess) "Allowed" else "Not allowed", "layers", SettingsPalette.Bucket.Apps) {
                    state.specialCategory = "Display over other apps"
                    state.open("specialDetail")
                }
            },
            { shape: Shape -> SwitchRow(shape, "Picture-in-picture", app.pipAllowed) { app.pipAllowed = it } },
            { shape: Shape ->
                PrefRow(shape, "Install unknown apps", if ("Install unknown apps" in app.specialAccess) "Allowed" else "Not allowed", "download", SettingsPalette.Bucket.Apps) {
                    state.specialCategory = "Install unknown apps"
                    state.open("specialDetail")
                }
            },
            { shape: Shape -> SwitchRow(shape, "Alarms & reminders", app.alarmsAllowed) { app.alarmsAllowed = it } },
            { shape: Shape -> SwitchRow(shape, "Long-running background tasks", app.longBgTasks) { app.longBgTasks = it } },
        ))
    }
    item(key = "appInfoFooter") { FooterText("Catalog apps are system images in this preview, so they can be disabled but not uninstalled. Force stop and disable take effect on this preview's app state.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.appStorageContent(state: SettingsState, system: SystemUiState, onClearStorage: (String) -> Unit) {
    val app = state.appCatalog.byId(state.selectedAppId)
    if (app == null) {
        item(key = "appStorageMissing") { FooterText("No app selected.") }
        return
    }
    item(key = "appStorageSizes") {
        GroupCard(listOf(
            { shape: Shape -> PrefRow(shape, "App size", formatMb(app.appSizeMb), "apps", SettingsPalette.Bucket.Apps) { system.toast = "${app.label} app size is ${formatMb(app.appSizeMb)} (preview)" } },
            { shape: Shape -> PrefRow(shape, "User data", formatMb(app.dataSizeMb), "dns", SettingsPalette.Bucket.Apps) { system.toast = "User data is ${formatMb(app.dataSizeMb)} (preview)" } },
            { shape: Shape -> PrefRow(shape, "Cache", formatMb(app.cacheSizeMb), "history", SettingsPalette.Bucket.Apps) { system.toast = "Cache is ${formatMb(app.cacheSizeMb)} (preview)" } },
        ))
    }
    item(key = "appStorageActions") {
        Spacer(Modifier.height(SettingsDimens.groupSpacing))
        GroupCard(listOf(
            { shape: Shape ->
                PrefRow(shape, "Clear cache", formatMb(app.cacheSizeMb), "delete", SettingsPalette.Bucket.Apps, enabled = app.cacheSizeMb > 0.0) {
                    app.cacheSizeMb = 0.0
                    system.toast = "Cache cleared"
                }
            },
            { shape: Shape ->
                PrefRow(shape, "Clear storage", null, "delete", SettingsPalette.Bucket.Apps, enabled = app.dataSizeMb + app.cacheSizeMb > 0.0) { onClearStorage(app.id) }
            },
        ))
    }
    item(key = "appStorageFooter") { FooterText("Sizes are labeled local preview package data; clearing resets this preview's catalog values.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.appPermissionsContent(state: SettingsState, system: SystemUiState) {
    val app = state.appCatalog.byId(state.selectedAppId)
    if (app == null) {
        item(key = "appPermsMissing") { FooterText("No app selected.") }
        return
    }
    if (app.requestedPermissions.isEmpty()) {
        item(key = "appPermsEmpty") { FooterText("This app requests no permissions in the preview catalog.") }
        return
    }
    item(key = "appPermsList") {
        GroupCard(app.requestedPermissions.map { perm ->
            { shape: Shape ->
                val granted = perm in app.grantedPermissions
                SwitchRow(shape, perm, granted) { on ->
                    if (on) { if (perm !in app.grantedPermissions) app.grantedPermissions.add(perm) }
                    else app.grantedPermissions.remove(perm)
                }
            }
        })
    }
    item(key = "appPermsFooter") { FooterText("Permission changes apply to this preview's catalog state only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.defaultAppsContent(state: SettingsState, system: SystemUiState, onPickDefault: (String) -> Unit) {
    item(key = "defaultAppsList") {
        GroupCard(defaultAppRoles.keys.map { role ->
            { shape: Shape ->
                val current = state.appCatalog.byId(state.appCatalog.defaultApps[role])
                PrefRow(shape, defaultAppRoles.getValue(role), current?.label ?: "None", current?.symbol ?: "apps", SettingsPalette.Bucket.Apps) { onPickDefault(role) }
            }
        })
    }
    item(key = "defaultAppsFooter") { FooterText("Defaults are recorded in this preview's preference state; the host catalog provides one app per role.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.specialAccessContent(state: SettingsState, system: SystemUiState) {
    item(key = "specialList") {
        GroupCard(specialAccessCategories.map { category ->
            { shape: Shape ->
                val count = state.appCatalog.apps.count { category in it.specialAccess }
                PrefRow(shape, category, if (count == 0) "None" else "$count allowed", "apps", SettingsPalette.Bucket.Apps) {
                    state.specialCategory = category
                    state.open("specialDetail")
                }
            }
        })
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.specialDetailContent(state: SettingsState, system: SystemUiState) {
    val category = state.specialCategory
    if (category == null) {
        item(key = "specialMissing") { FooterText("No category selected.") }
        return
    }
    item(key = "specialApps") {
        GroupCard(state.appCatalog.apps.map { app ->
            { shape: Shape ->
                val granted = category in app.specialAccess
                SwitchRow(shape, app.label, granted) { on ->
                    if (on) { if (category !in app.specialAccess) app.specialAccess.add(category) }
                    else app.specialAccess.remove(category)
                }
            }
        })
    }
    item(key = "specialFooter") { FooterText("Allowances apply to this preview's catalog state only.") }
}

private val permissionGroupSymbols = mapOf(
    "Location" to "location_on", "Camera" to "photo_camera", "Microphone" to "mic",
    "Contacts" to "person", "Phone" to "call", "SMS" to "chat_bubble",
    "Calendar" to "calendar_month", "Notifications" to "notifications",
    "Call log" to "history", "Storage" to "folder",
)

private fun androidx.compose.foundation.lazy.LazyListScope.permissionManagerContent(state: SettingsState, system: SystemUiState) {
    item(key = "permGroups") {
        GroupCard(permissionGroups.map { group ->
            { shape: Shape ->
                val requesting = state.appCatalog.apps.count { group in it.requestedPermissions }
                val allowed = state.appCatalog.apps.count { group in it.grantedPermissions }
                PrefRow(shape, group, "$allowed of $requesting apps allowed", permissionGroupSymbols[group] ?: "privacy_tip", SettingsPalette.Bucket.Apps) {
                    state.permGroup = group
                    state.open("permTargets")
                }
            }
        })
    }
    item(key = "permManagerFooter") { FooterText("Permission manager applies to this preview's catalog state only.") }
}

private fun androidx.compose.foundation.lazy.LazyListScope.permTargetsContent(state: SettingsState, system: SystemUiState) {
    val group = state.permGroup
    if (group == null) {
        item(key = "permMissing") { FooterText("No permission selected.") }
        return
    }
    val targets = state.appCatalog.apps.filter { group in it.requestedPermissions }
    if (targets.isEmpty()) {
        item(key = "permNone") { FooterText("No apps request this permission in the preview catalog.") }
        return
    }
    item(key = "permApps") {
        GroupCard(targets.map { app ->
            { shape: Shape ->
                val granted = group in app.grantedPermissions
                SwitchRow(shape, app.label, granted) { on ->
                    if (on) { if (group !in app.grantedPermissions) app.grantedPermissions.add(group) }
                    else app.grantedPermissions.remove(group)
                }
            }
        })
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.homeContent(
    state: SettingsState, system: SystemUiState, onWallpaper: () -> Unit,
) {
    if (state.query.isNotEmpty()) {
        val q = state.query.trim()
        val ranked = searchIndex.mapNotNull { entry ->
            val score = when {
                entry.title.startsWith(q, ignoreCase = true) -> 0
                entry.title.contains(q, ignoreCase = true) -> 1
                entry.keywords.contains(q, ignoreCase = true) -> 2
                else -> -1
            }
            if (score >= 0) entry to score else null
        }.sortedBy { it.second }.map { it.first }
        if (ranked.isEmpty()) {
            item(key = "searchEmpty") {
                Text("No settings found", Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            ranked.forEachIndexed { index, entry ->
                item(key = "search_${entry.page}_${entry.title}") {
                    Column(Modifier.padding(horizontal = SettingsDimens.groupCardMarginHorizontal)) {
                        if (index == 0) Spacer(Modifier.height(4.dp))
                        PrefRow(
                            RoundedCornerShape(SettingsCorner.preference), entry.title,
                            SettingsCategories.byId(entry.page)?.title ?: pageTitle(entry.page, state),
                            entry.symbol, entry.bucket, homepage = true,
                        ) { state.openSearch(if (entry.page == "accountsBackup") "backup" else entry.page, entry.highlightKey) }
                        if (index < ranked.lastIndex) Spacer(Modifier.height(SettingsDimens.groupItemSpacing))
                    }
                }
            }
        }
        return
    }
    item(key = "homeAccount") {
        // No account is signed in on the desktop host: render the empty account
        // card (reference capture: blank card, no avatar/text) instead of a fake account.
        GroupCard(listOf(
            { shape: Shape ->
                Box(
                    Modifier.fillMaxWidth().height(72.dp).clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceBright)
                        .clickable { state.open("passwords") },
                )
            },
        ))
    }
    if (state.showSuggestions && system.securityMode == SecurityMode.SWIPE) {
        item(key = "homeSuggestions") {
            Spacer(Modifier.height(SettingsDimens.groupSpacing))
            Column(Modifier.fillMaxWidth().padding(horizontal = SettingsDimens.groupCardMarginHorizontal)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Finish setting up", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { state.showSuggestions = false },
                        modifier = Modifier.semantics { contentDescription = "Dismiss suggestions" }) {
                        HuiSymbol("close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            GroupCard(listOf(
                { shape: Shape -> PrefRow(shape, "Set a screen lock", "Protect this device with a PIN, pattern or password", "lock", SettingsPalette.Bucket.Safety) { state.open("security") } },
            ))
        }
    }
    homepageGroups.forEachIndexed { groupIndex, ids ->
        item(key = "homeGroup_$groupIndex") {
            if (groupIndex > 0) Spacer(Modifier.height(SettingsDimens.groupSpacing))
            GroupCard(ids.mapNotNull { id -> SettingsCategories.byId(id) }.map { category ->
                { shape: Shape ->
                    PrefRow(shape, category.title, liveSummary(category.id, state, system), category.symbol, category.bucket, homepage = true) {
                        when (category.id) {
                            "wallpaper" -> state.open("wallpaperSettings")
                            "accountsBackup" -> state.open("backup")
                            else -> state.open(category.id)
                        }
                    }
                }
            })
        }
    }
}
