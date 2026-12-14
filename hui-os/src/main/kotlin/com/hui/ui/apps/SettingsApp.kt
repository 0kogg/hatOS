@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.ui.apps

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.api.RadioTech
import com.hui.state.HuiOsState
import com.hui.state.NavBarMode
import com.hui.state.SoundMode
import com.hui.state.WallpaperPreset
import com.hui.theme.ColdStartFontManager
import com.hui.theme.IconMaskShape
import com.hui.theme.LocalHuiAnimScale
import com.hui.theme.M3SeedEngine
import com.hui.theme.MaterialSymbol
import com.hui.theme.MotionFlavor
import com.hui.theme.huiSpringSpec
import com.hui.theme.huiTweenSpec

/**
 * Full AOSP Settings port (top_level_settings_v2.xml + network_provider_internet.xml +
 * my_device_info.xml + development_settings.xml + CollapsingToolbar + MainSwitchBar +
 * Shared-Axis X animated page transitions + FirmwareVersionSettings Android Easter Egg trigger).
 */
@Composable
fun SettingsApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val animScale = LocalHuiAnimScale.current
    val navKey = state.settingsSubPage to state.settingsAppInfoId

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        AnimatedContent(
            targetState = navKey,
            transitionSpec = {
                val forward = (targetState.first != null && initialState.first == null) ||
                    (targetState.second != null && initialState.second == null) ||
                    (targetState.first in setOf("developer", "sims", "internet", "calls_sms", "firmware"))
                val slideSpec = huiTweenSpec<androidx.compose.ui.unit.IntOffset>(280, animScale)
                val fadeSpec = huiTweenSpec<Float>(180, animScale)
                if (forward) {
                    (slideInHorizontally(slideSpec) { it / 3 } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(slideSpec) { -it / 6 } + fadeOut(fadeSpec))
                } else {
                    (slideInHorizontally(slideSpec) { -it / 4 } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(slideSpec) { it / 3 } + fadeOut(fadeSpec))
                }
            },
        ) { (subPage, appInfoId) ->
            when {
                appInfoId != null -> SettingsAppInfoPage(state, appInfoId)
                subPage == null -> SettingsHomePage(state)
                subPage == "network" -> SettingsNetworkPage(state)
                subPage == "internet" -> SettingsInternetDetailPage(state)
                subPage == "calls_sms" -> SettingsCallsSmsPage(state)
                subPage == "sims" -> SettingsSimsDetailPage(state)
                subPage == "connected" -> SettingsConnectedPage(state)
                subPage == "apps" -> SettingsAppsListPage(state)
                subPage == "notifications" -> SettingsNotificationsPage(state)
                subPage == "sound" -> SettingsSoundPage(state)
                subPage == "display" -> SettingsDisplayPage(state)
                subPage == "wallpaper" -> SettingsWallpaperPage(state)
                subPage == "battery" -> SettingsBatteryPage(state)
                subPage == "storage" -> SettingsStoragePage(state)
                subPage == "security" -> SettingsSecurityPage(state)
                subPage == "location" -> SettingsLocationPage(state)
                subPage == "accessibility" -> SettingsAccessibilityPage(state)
                subPage == "system" -> SettingsSystemPage(state)
                subPage == "about" -> SettingsAboutPage(state)
                subPage == "firmware" -> SettingsFirmwareVersionPage(state)
                subPage == "developer" -> SettingsDeveloperPage(state)
                else -> SettingsHomePage(state)
            }
        }
    }
}

private data class SettingsNavEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val badgeBg: Color,
    val onClick: () -> Unit,
)

@Composable
private fun SettingsHomePage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom

    val groups: List<List<SettingsNavEntry>> = listOf(
        listOf(
            SettingsNavEntry("network", "Network and internet", "${telecom.carrier} · ${if (telecom.wifiConnected) telecom.wifiSsid else telecom.tech.displayLabel}", "wifi", Color(0xFF2196F3)) { state.settingsSubPage = "network" },
            SettingsNavEntry("connected", "Connected devices", if (telecom.bluetoothOn) telecom.bluetoothDevice else "Bluetooth off", "devices_other", Color(0xFF72B70F)) { state.settingsSubPage = "connected" },
        ),
        listOf(
            SettingsNavEntry("apps", "Apps", "Assistant, recent apps, default apps", "apps", Color(0xFFFF7E0F)) { state.settingsSubPage = "apps" },
            SettingsNavEntry("notifications", "Notifications", if (state.dndEnabled) "Do Not Disturb is on" else "${state.notifications.size} active notifications", "notifications", Color(0xFFFF7E0F)) { state.settingsSubPage = "notifications" },
            SettingsNavEntry("sound", "Sound and vibration", "${state.soundMode.label} · Ring ${(state.ringVolume * 100).toInt()}%", "volume_up", Color(0xFF01B1AF)) { state.settingsSubPage = "sound" },
            SettingsNavEntry("display", "Display and touch", "${state.refreshRateHz} Hz · ${if (state.darkTheme) "Dark" else "Light"} theme", "light_mode", Color(0xFFFFA727)) { state.settingsSubPage = "display" },
            SettingsNavEntry("wallpaper", "Wallpaper and style", "Colors, themed icons, app grid", "palette", Color(0xFFC14CE6)) { state.settingsSubPage = "wallpaper" },
        ),
        listOf(
            SettingsNavEntry("battery", "Battery", "${state.batteryPct}%${if (state.charging) " · Charging" else " · About 1d 4hr left"}", "battery_full", Color(0xFF258982)) { state.settingsSubPage = "battery" },
            SettingsNavEntry("storage", "Storage", "42% used · 74.2 GB free", "storage", Color(0xFFC14CE6)) { state.settingsSubPage = "storage" },
            SettingsNavEntry("security", "Security and privacy", if (state.rootEnabled) "HelloSU Root active" else "Device protection active", "security", Color(0xFF0F9D58)) { state.settingsSubPage = "security" },
            SettingsNavEntry("location", "Location", if (state.locationEnabled) "On · 3 apps have access" else "Off", "location_on", Color(0xFF2EC7DC)) { state.settingsSubPage = "location" },
            SettingsNavEntry("accessibility", "Accessibility", "Display, interaction, audio", "accessibility_new", Color(0xFF5011C1)) { state.settingsSubPage = "accessibility" },
        ),
        listOf(
            SettingsNavEntry("system", "System", "Languages, gestures, time, backup", "settings", Color(0xFF9E9E9E)) { state.settingsSubPage = "system" },
            SettingsNavEntry("about", "About phone", "HelloPhone K6 · Android 16", "air", Color(0xFF6F86DA)) { state.settingsSubPage = "about" },
        ),
    )

    val q = state.settingsSearchQuery.trim()
    val filteredGroups = if (q.isEmpty()) groups else {
        listOf(groups.flatten().filter { it.title.contains(q, true) || it.subtitle.contains(q, true) })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
                onClick = { state.settingsSubPage = "about" },
                shape = CircleShape,
                color = cs.primaryContainer,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MaterialSymbol("air", filled = true, size = 18.dp, tint = cs.onPrimaryContainer)
                }
            }
        }

        Text(
            text = "Settings",
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 38.sp),
            color = cs.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        TextField(
            value = state.settingsSearchQuery,
            onValueChange = { state.settingsSearchQuery = it },
            singleLine = true,
            placeholder = { Text("Search settings", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant) },
            leadingIcon = { MaterialSymbol("search", size = 19.dp, tint = cs.onSurfaceVariant) },
            trailingIcon = {
                if (state.settingsSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { state.settingsSearchQuery = "" }) {
                        MaterialSymbol("close", size = 18.dp, tint = cs.onSurfaceVariant)
                    }
                }
            },
            shape = RoundedCornerShape(28.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = cs.surfaceBright,
                unfocusedContainerColor = cs.surfaceBright,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        )

        filteredGroups.filter { it.isNotEmpty() }.forEach { group ->
            GroupedCards(items = group, outerCorner = 24.dp, innerCorner = 4.dp, onItemClick = { it.onClick() }) { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(shape = CircleShape, color = entry.badgeBg, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol(entry.icon, filled = true, size = 20.dp, tint = Color.White)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    MaterialSymbol("chevron_right", size = 18.dp, tint = cs.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * Ported AOSP CollapsingToolbarBaseActivity header:
 * Pinned top toolbar fades title in cleanly as scrolled down while expanded headline collapses.
 */
@Composable
private fun AospCollapsingScaffold(
    title: String,
    onBack: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val collapseFraction = (scrollState.value / 110f).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = if (collapseFraction > 0.25f) cs.surfaceContainerHigh else cs.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                    MaterialSymbol("arrow_back", size = 22.dp, tint = cs.onSurface)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alpha(collapseFraction),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 34.sp),
                color = cs.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp).alpha(1f - collapseFraction * 0.85f),
            )
            content()
        }
    }
}

/**
 * Port of AOSP SettingsLib/Spa MainSwitchPreference.kt:
 * - CircleShape (full pill)
 * - primaryContainer (checked) / secondaryContainer (unchecked)
 * - paddingStart = 32.dp, paddingEnd = 20.dp
 */
@Composable
private fun AospMainSwitchBar(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = CircleShape,
        color = if (checked) cs.primaryContainer else cs.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(start = 32.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (checked) cs.onPrimaryContainer else cs.onSecondaryContainer,
                modifier = Modifier.weight(1f).padding(end = 10.dp),
            )
            ExpressiveSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun ExpressiveSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        thumbContent = {
            MaterialSymbol(
                name = if (checked) "check" else "close",
                size = 13.dp,
            )
        },
    )
}

@Composable
private fun CategoryHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp),
    )
}

@Composable
private fun SettingsNetworkPage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom
    AospCollapsingScaffold("Network and internet", onBack = { state.settingsSubPage = null }) {
        GroupedCards(
            items = listOf("internet", "calls", "sims", "airplane", "hotspot", "saver", "dns"),
            outerCorner = 20.dp,
            innerCorner = 4.dp,
            onItemClick = { key ->
                when (key) {
                    "internet" -> state.settingsSubPage = "internet"
                    "calls" -> state.settingsSubPage = "calls_sms"
                    "sims" -> state.settingsSubPage = "sims"
                    "dns" -> {
                        state.privateDnsMode = when (state.privateDnsMode) {
                            "Automatic" -> "dns.google"
                            "dns.google" -> "Off"
                            else -> "Automatic"
                        }
                        state.showSnackbar("Private DNS: ${state.privateDnsMode}")
                    }
                }
            },
        ) { key ->
            when (key) {
                "internet" -> ArrowPrefRow("wifi", "Internet", if (telecom.wifiConnected && !telecom.airplaneMode) "${telecom.wifiSsid} · ${telecom.carrier}" else telecom.effectiveStatusLabel)
                "calls" -> ArrowPrefRow("call", "Calls and SMS", "${telecom.carrier} (SIM 1)")
                "sims" -> ArrowPrefRow("sim_card", "SIMs", "SIM 1 · ${telecom.carrier} · ${telecom.tech.shortBadge}")
                "airplane" -> SwitchPrefRow("Airplane mode", "Disable wireless connections", telecom.airplaneMode) { state.setAirplaneMode(it) }
                "hotspot" -> SwitchPrefRow("Hotspot and tethering", if (state.hotspotOn) "HelloPhone_5G hotspot active" else "Off", state.hotspotOn) { state.hotspotOn = it }
                "saver" -> SwitchPrefRow("Data Saver", if (state.dataSaver) "On · Background data restricted" else "Off", state.dataSaver) { state.dataSaver = it }
                "dns" -> ArrowPrefRow("dns", "Private DNS", state.privateDnsMode)
            }
        }
    }
}

@Composable
private fun SettingsInternetDetailPage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom
    AospCollapsingScaffold("Internet", onBack = { state.settingsSubPage = "network" }) {
        AospMainSwitchBar("Wi-Fi", checked = telecom.wifiConnected) { state.setWifi(it) }
        CategoryHeading("Available networks")
        GroupedCards(
            items = listOf("Spawn_WiFi_6", "HelloTower_Backhaul", "Guest_Municipality_5G"),
            outerCorner = 20.dp,
            innerCorner = 4.dp,
            onItemClick = { ssid ->
                state.setWifi(true, ssid)
                state.showSnackbar("Connected to $ssid")
            },
        ) { ssid ->
            val connected = telecom.wifiConnected && telecom.wifiSsid == ssid
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    MaterialSymbol("wifi", filled = connected, size = 20.dp, tint = if (connected) cs.primary else cs.onSurfaceVariant)
                    Column {
                        Text(ssid, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        Text(if (connected) "Connected · Wi-Fi 6" else "Saved · Tap to connect", style = MaterialTheme.typography.bodySmall, color = if (connected) cs.primary else cs.onSurfaceVariant)
                    }
                }
                if (connected) MaterialSymbol("check", size = 18.dp, tint = cs.primary)
            }
        }
    }
}

@Composable
private fun SettingsCallsSmsPage(state: HuiOsState) {
    AospCollapsingScaffold("Calls and SMS", onBack = { state.settingsSubPage = "network" }) {
        GroupedCards(items = listOf("calls", "sms", "wfc"), outerCorner = 20.dp, innerCorner = 4.dp) { key ->
            when (key) {
                "calls" -> StaticInfoRow("Calls preference", "${state.telecom.carrier} (SIM 1) · Ask every time disabled")
                "sms" -> StaticInfoRow("SMS preference", "${state.telecom.carrier} (SIM 1)")
                "wfc" -> SwitchPrefRow("Wi-Fi calling", "Route calls over ${state.telecom.wifiSsid} when cellular is weak", true) {}
            }
        }
    }
}

@Composable
private fun SettingsSimsDetailPage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom
    AospCollapsingScaffold("SIMs · ${telecom.carrier}", onBack = { state.settingsSubPage = "network" }) {
        Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${telecom.dataUsedMb / 1000f} GB used", style = MaterialTheme.typography.headlineSmall, color = cs.primary)
                Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(cs.secondaryContainer)) {
                    Box(modifier = Modifier.fillMaxWidth((telecom.dataUsedMb.toFloat() / telecom.dataCapMb).coerceIn(0.05f, 1f)).fillMaxHeight().background(cs.primary, CircleShape))
                }
                Text("Of ${telecom.dataCapMb / 1024} GB billing cycle · ${telecom.simNumber}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        GroupedCards(items = listOf("data", "roam", "netmonster"), outerCorner = 20.dp, innerCorner = 4.dp, onItemClick = {
            if (it == "netmonster") state.openApp("netmonster")
        }) { key ->
            when (key) {
                "data" -> SwitchPrefRow("Mobile data", "Access cellular packet data", telecom.mobileDataEnabled) { state.setMobileData(it) }
                "roam" -> SwitchPrefRow("Roaming", "Connect to partner towers while away", telecom.roaming) { state.setRoaming(it) }
                "netmonster" -> ArrowPrefRow("cell_tower", "Open NetMonster RF monitor", "${telecom.servingTower} · ${telecom.computedRsrpDbm()} dBm")
            }
        }
        CategoryHeading("Preferred network type")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(RadioTech.FIVE_G, RadioTech.LTE, RadioTech.THREE_G).forEach { tech ->
                val selected = telecom.preferredTech == tech
                Surface(
                    onClick = { state.setPreferredTech(tech) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) cs.primaryContainer else cs.surfaceBright,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(tech.shortBadge, style = MaterialTheme.typography.labelLarge, color = if (selected) cs.onPrimaryContainer else cs.onSurface, modifier = Modifier.padding(vertical = 11.dp), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun SettingsConnectedPage(state: HuiOsState) {
    AospCollapsingScaffold("Connected devices", onBack = { state.settingsSubPage = null }) {
        AospMainSwitchBar("Use Bluetooth", checked = state.telecom.bluetoothOn) { state.setBluetooth(it) }
        CategoryHeading("Saved devices")
        GroupedCards(items = listOf("buds", "usb", "pair"), outerCorner = 20.dp, innerCorner = 4.dp, onItemClick = {
            if (it == "pair") state.showSnackbar("Scanning nearby Bluetooth devices...")
        }) { key ->
            when (key) {
                "buds" -> StaticInfoRow(state.telecom.bluetoothDevice, if (state.telecom.bluetoothOn) "Active · HD Audio AAC · 88% battery" else "Disconnected")
                "usb" -> StaticInfoRow("USB preferences", if (state.usbDebugging) "File Transfer + ADB ready" else "No data transfer (Charging)")
                "pair" -> ArrowPrefRow("add", "Pair new device", "Visible as HelloPhone K6")
            }
        }
    }
}

@Composable
private fun SettingsAppsListPage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    AospCollapsingScaffold("Apps", onBack = { state.settingsSubPage = null }) {
        CategoryHeading("Installed packages (${state.allApps().size})")
        GroupedCards(
            items = state.allApps(),
            outerCorner = 20.dp,
            innerCorner = 4.dp,
            onItemClick = { state.settingsAppInfoId = it.id },
        ) { app ->
            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = CircleShape, color = if (app.tintColorHex != null) Color(app.tintColorHex) else cs.primaryContainer, modifier = Modifier.size(36.dp)) {
                    Box(contentAlignment = Alignment.Center) { MaterialSymbol(app.iconName, filled = true, size = 18.dp, tint = Color.White) }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.title, style = MaterialTheme.typography.titleSmall)
                    Text("com.hui.app.${app.id}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                MaterialSymbol("chevron_right", size = 18.dp, tint = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SettingsAppInfoPage(state: HuiOsState, appId: String) {
    val cs = MaterialTheme.colorScheme
    val app = state.appSpec(appId)
    AospCollapsingScaffold("App info", onBack = { state.settingsAppInfoId = null }) {
        Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = cs.primaryContainer, modifier = Modifier.size(56.dp)) {
                    Box(contentAlignment = Alignment.Center) { MaterialSymbol(app?.iconName ?: "apps", filled = true, size = 28.dp, tint = cs.onPrimaryContainer) }
                }
                Text(app?.title ?: appId, style = MaterialTheme.typography.headlineSmall)
                Text("Version 16.0-hui-proto · com.hui.app.$appId", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Button(onClick = { state.openApp(appId) }, modifier = Modifier.weight(1f)) { Text("Open") }
                    OutlinedButton(onClick = { state.showSnackbar("Force stopped ${app?.title ?: appId}") }, modifier = Modifier.weight(1f)) { Text("Force stop") }
                }
            }
        }
        GroupedCards(items = listOf("notif", "perm", "cache", "bat"), outerCorner = 20.dp, innerCorner = 4.dp, onItemClick = {
            if (it == "cache") state.showSnackbar("Cleared cache for ${app?.title ?: appId}")
        }) { key ->
            when (key) {
                "notif" -> StaticInfoRow("Notifications", "Allowed")
                "perm" -> StaticInfoRow("Permissions", "Phone, Network, Display")
                "cache" -> StaticInfoRow("Storage & cache", "24.8 MB used · Tap to clear cache")
                "bat" -> StaticInfoRow("App battery usage", "Optimized")
            }
        }
    }
}

@Composable
private fun SettingsNotificationsPage(state: HuiOsState) {
    AospCollapsingScaffold("Notifications", onBack = { state.settingsSubPage = null }) {
        GroupedCards(
            items = listOf("dnd", "history", "test", "clear"),
            outerCorner = 20.dp,
            innerCorner = 4.dp,
            onItemClick = { key ->
                when (key) {
                    "test" -> state.triggerIncomingSms()
                    "clear" -> {
                        state.notifications.clear()
                        state.showSnackbar("Cleared notification history")
                    }
                }
            },
        ) { key ->
            when (key) {
                "dnd" -> SwitchPrefRow("Do Not Disturb", "Mute notification banners & ringer", state.dndEnabled) { state.dndEnabled = it }
                "history" -> SwitchPrefRow("Notification history", "Show recent & snoozed alerts", true) {}
                "test" -> ArrowPrefRow("notifications", "Send sample SMS alert", "Triggers heads-up banner & shade card")
                "clear" -> ArrowPrefRow("delete_sweep", "Clear active notifications", "${state.notifications.size} currently in shade")
            }
        }
    }
}

@Composable
private fun SettingsSoundPage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    AospCollapsingScaffold("Sound and vibration", onBack = { state.settingsSubPage = null }) {
        Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Media volume · ${(state.mediaVolume * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                Slider(value = state.mediaVolume, onValueChange = { state.mediaVolume = it })
                Text("Ring & notification volume · ${(state.ringVolume * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                Slider(value = state.ringVolume, onValueChange = { state.ringVolume = it })
                Text("Alarm volume · ${(state.alarmVolume * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                Slider(value = state.alarmVolume, onValueChange = { state.alarmVolume = it })
            }
        }
        CategoryHeading("Audio mode & haptics")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoundMode.entries.forEach { mode ->
                val active = state.soundMode == mode
                Surface(
                    onClick = { state.soundMode = mode },
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) cs.primaryContainer else cs.surfaceBright,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(mode.label, style = MaterialTheme.typography.labelLarge, color = if (active) cs.onPrimaryContainer else cs.onSurface, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                }
            }
        }
        GroupedCards(items = listOf("haptic"), outerCorner = 20.dp, innerCorner = 4.dp) {
            SwitchPrefRow("Vibration & haptics", "Tactile spring feedback on gestures", state.hapticsEnabled) { state.hapticsEnabled = it }
        }
    }
}

@Composable
private fun SettingsDisplayPage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    AospCollapsingScaffold("Display and touch", onBack = { state.settingsSubPage = null }) {
        Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Brightness level · ${(state.brightness * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                Slider(value = state.brightness, onValueChange = { state.brightness = it.coerceIn(0.15f, 1f) }, valueRange = 0.15f..1f)
            }
        }
        GroupedCards(items = listOf("dark", "hz", "sig", "bat"), outerCorner = 20.dp, innerCorner = 4.dp) { key ->
            when (key) {
                "dark" -> SwitchPrefRow("Dark theme", "Tonal dark surfaces", state.darkTheme) { state.darkTheme = it }
                "hz" -> SwitchPrefRow("Smooth Display (120 Hz)", "Automatically raise refresh rate up to 120 Hz", state.refreshRateHz == 120) {
                    state.refreshRateHz = if (it) 120 else 60
                }
                "sig" -> SwitchPrefRow("AOSP triangle SignalDrawable", "Switch between classic wedge and segmented bars", state.useClassicSignalTriangle) { state.useClassicSignalTriangle = it }
                "bat" -> SwitchPrefRow("Classic upright Battery icon", "Use upright ThemedBatteryDrawable instead of pill", state.useUprightBattery) { state.useUprightBattery = it }
            }
        }
    }
}

@Composable
private fun SettingsWallpaperPage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    AospCollapsingScaffold("Wallpaper and style", onBack = { state.settingsSubPage = null }) {
        CategoryHeading("Curated HelloUI / Pixel wallpapers")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WallpaperPreset.entries.forEach { wp ->
                val selected = state.wallpaperPreset == wp
                Surface(
                    onClick = {
                        state.wallpaperPreset = wp
                        state.seedColor = wp.accent
                        state.darkTheme = wp.darkBase
                        state.showSnackbar("Wallpaper: ${wp.title}")
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = wp.accent,
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .then(if (selected) Modifier.border(3.dp, cs.onSurface, RoundedCornerShape(18.dp)) else Modifier),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        if (selected) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.align(Alignment.TopEnd).size(20.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MaterialSymbol("check", size = 14.dp, tint = Color.Black)
                                }
                            }
                        }
                        Text(
                            text = wp.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart),
                        )
                    }
                }
            }
        }
        CategoryHeading("Material You seed color (CIE LCH)")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            M3SeedEngine.presets.forEach { preset ->
                val selected = state.seedColor == preset.color
                Surface(
                    onClick = {
                        state.seedColor = preset.color
                        state.showSnackbar("Theme: ${preset.name}")
                    },
                    shape = CircleShape,
                    color = preset.color,
                    modifier = Modifier.size(44.dp).then(if (selected) Modifier.border(3.dp, cs.onSurface, CircleShape) else Modifier),
                ) {
                    Box(contentAlignment = Alignment.Center) { if (selected) MaterialSymbol("check", size = 18.dp, tint = Color.White) }
                }
            }
        }
        GroupedCards(items = listOf("dark", "themed", "tint", "motion"), outerCorner = 20.dp, innerCorner = 4.dp) { key ->
            when (key) {
                "dark" -> SwitchPrefRow("Dark theme", "Tonal dark surfaces", state.darkTheme) { state.darkTheme = it }
                "themed" -> SwitchPrefRow("Themed icons", "Monochrome Material You launcher icons", state.themedIcons) { state.themedIcons = it }
                "tint" -> SwitchPrefRow("Carrier tint module", "Harmonize palette with ${state.telecom.carrier}", state.carrierTint) { state.carrierTint = it }
                "motion" -> SwitchPrefRow("Expressive springs", "Material 3 MotionScheme overshoot", state.motionFlavor == MotionFlavor.EXPRESSIVE) {
                    state.motionFlavor = if (it) MotionFlavor.EXPRESSIVE else MotionFlavor.STANDARD
                }
            }
        }
        CategoryHeading("HelloUI icon shape")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconMaskShape.entries.forEach { shapeKind ->
                val active = state.iconShape == shapeKind
                Surface(
                    onClick = { state.iconShape = shapeKind },
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) cs.secondaryContainer else cs.surfaceBright,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(shapeKind.label, style = MaterialTheme.typography.labelMedium, color = if (active) cs.onSecondaryContainer else cs.onSurface, modifier = Modifier.padding(vertical = 10.dp), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun SettingsBatteryPage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    AospCollapsingScaffold("Battery", onBack = { state.settingsSubPage = null }) {
        Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${state.batteryPct}%", style = MaterialTheme.typography.displaySmall, color = cs.primary)
                Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(cs.secondaryContainer)) {
                    Box(modifier = Modifier.fillMaxWidth((state.batteryPct / 100f).coerceIn(0.04f, 1f)).fillMaxHeight().background(if (state.charging) Color(0xFF34A853) else cs.primary, CircleShape))
                }
                Text(if (state.charging) "Fast charging connected · 24W" else "About 1 day, 4 hr left", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        AospMainSwitchBar("Use Battery Saver", checked = state.batterySaver) { state.batterySaver = it }
        GroupedCards(items = listOf("adaptive", "chg", "u1", "u2"), outerCorner = 20.dp, innerCorner = 4.dp) { key ->
            when (key) {
                "adaptive" -> SwitchPrefRow("Adaptive Battery", "Prioritize frequently used apps", state.adaptiveBattery) { state.adaptiveBattery = it }
                "chg" -> SwitchPrefRow("Simulate charger connected", "Toggle battery charging state", state.charging) { state.charging = it }
                "u1" -> StaticInfoRow("HelloUI Launcher & SystemUI", "18% battery used since last full charge")
                "u2" -> StaticInfoRow("Pixel Camera (GCam) & NetMonster", "14% battery used · 32 min active")
            }
        }
    }
}

@Composable
private fun SettingsStoragePage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    AospCollapsingScaffold("Storage", onBack = { state.settingsSubPage = null }) {
        Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("53.8 GB used of 128 GB", style = MaterialTheme.typography.titleLarge)
                Box(modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(cs.secondaryContainer)) {
                    Box(modifier = Modifier.fillMaxWidth(0.42f).fillMaxHeight().background(cs.primary, CircleShape))
                }
                Text("System (HelloUI 16): 14.2 GB · Apps: 22.4 GB · Photos: 8.6 GB · Modules: 8.6 GB", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        GroupedCards(items = listOf("open", "trim"), outerCorner = 20.dp, innerCorner = 4.dp, onItemClick = {
            if (it == "open") state.openApp("files") else state.showSnackbar("Trimmed 1.8 GB temporary ART cache")
        }) { key ->
            if (key == "open") ArrowPrefRow("folder", "Open Files browser", "Inspect /sdcard downloads & GCam configs")
            else ArrowPrefRow("delete_sweep", "Free up space", "Remove 1.8 GB cached build artifacts")
        }
    }
}

@Composable
private fun SettingsSecurityPage(state: HuiOsState) {
    AospCollapsingScaffold("Security and privacy", onBack = { state.settingsSubPage = null }) {
        GroupedCards(items = listOf("vb", "lock", "root", "su"), outerCorner = 20.dp, innerCorner = 4.dp, onItemClick = {
            if (it == "su") state.openApp("root")
        }) { key ->
            when (key) {
                "vb" -> StaticInfoRow("Verified Boot", if (state.bootloaderUnlocked) "Orange state (Bootloader unlocked)" else "Green state (Locked & enforcing)")
                "lock" -> StaticInfoRow("Device unlock", "Fingerprint (UDPS) + Swipe enabled")
                "root" -> StaticInfoRow("Systemless Root (HelloSU)", if (state.rootEnabled) "Active · ${state.modules.count { state.isModuleActive(it.manifest.id) }} active modules" else "Not installed")
                "su" -> ArrowPrefRow("admin_panel_settings", "HelloSU Root & Modules", "Manage superuser grants & safe mode")
            }
        }
    }
}

@Composable
private fun SettingsLocationPage(state: HuiOsState) {
    AospCollapsingScaffold("Location", onBack = { state.settingsSubPage = null }) {
        AospMainSwitchBar("Use location", checked = state.locationEnabled) { state.locationEnabled = it }
        CategoryHeading("Recent location access")
        GroupedCards(items = listOf("NetMonster · 2m ago", "Pixel Camera (GCam) · 14m ago", "Clock · 1 hr ago"), outerCorner = 20.dp, innerCorner = 4.dp) {
            StaticInfoRow(it, "Allowed while in use")
        }
    }
}

@Composable
private fun SettingsAccessibilityPage(state: HuiOsState) {
    AospCollapsingScaffold("Accessibility", onBack = { state.settingsSubPage = null }) {
        GroupedCards(items = listOf("motion", "nav", "haptic"), outerCorner = 20.dp, innerCorner = 4.dp, onItemClick = {
            if (it == "nav") state.navMode = if (state.navMode == NavBarMode.GESTURE) NavBarMode.THREE_BUTTON else NavBarMode.GESTURE
        }) { key ->
            when (key) {
                "motion" -> SwitchPrefRow("Remove animations / Reduce motion", "Switch MotionScheme to Standard damped", state.motionFlavor == MotionFlavor.STANDARD) {
                    state.motionFlavor = if (it) MotionFlavor.STANDARD else MotionFlavor.EXPRESSIVE
                }
                "nav" -> ArrowPrefRow("gesture", "System navigation mode", state.navMode.label)
                "haptic" -> SwitchPrefRow("Touch & vibration feedback", "Haptic response on controls", state.hapticsEnabled) { state.hapticsEnabled = it }
            }
        }
    }
}

@Composable
private fun SettingsSystemPage(state: HuiOsState) {
    AospCollapsingScaffold("System", onBack = { state.settingsSubPage = null }) {
        GroupedCards(
            items = buildList {
                add("lang")
                add("nav")
                add("time")
                add("about")
                if (state.devOptionsUnlocked) add("dev")
            },
            outerCorner = 20.dp,
            innerCorner = 4.dp,
            onItemClick = { key ->
                when (key) {
                    "nav" -> state.navMode = if (state.navMode == NavBarMode.GESTURE) NavBarMode.THREE_BUTTON else NavBarMode.GESTURE
                    "about" -> state.settingsSubPage = "about"
                    "dev" -> state.settingsSubPage = "developer"
                    "time" -> state.openApp("clock")
                }
            },
        ) { key ->
            when (key) {
                "lang" -> StaticInfoRow("Languages", "English (United States)")
                "nav" -> ArrowPrefRow("gesture", "Gestures & navigation mode", state.navMode.label)
                "time" -> ArrowPrefRow("schedule", "Date & time", "Mon, Dec 14 · 11:18 (Automatic)")
                "about" -> ArrowPrefRow("info", "About phone", "Tap Build number 7× for Developer")
                "dev" -> ArrowPrefRow("developer_mode", "Developer options", "OEM unlocking · Layout bounds · Bootloader")
            }
        }
    }
}

@Composable
private fun SettingsAboutPage(state: HuiOsState) {
    val telecom = state.telecom
    val clipboard = LocalClipboardManager.current
    fun copyPref(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        state.showSnackbar("Copied $label: $value")
    }
    val ipAddr = if (telecom.wifiConnected) "192.168.1.42" else "10.144.82.19"
    val wifiMac = "02:1A:7D:9E:44:1B"
    val btMac = "8C:F5:A3:20:91:04"
    val imei = "358240091284910"

    AospCollapsingScaffold("About phone", onBack = { state.settingsSubPage = null }) {
        CategoryHeading("Basic info")
        GroupedCards(
            items = listOf("name", "acct", "num"),
            outerCorner = 20.dp,
            innerCorner = 4.dp,
            onItemClick = { key -> if (key == "num") copyPref("Phone number", telecom.simNumber) },
        ) { key ->
            when (key) {
                "name" -> StaticInfoRow("Device name", "HelloPhone K6")
                "acct" -> StaticInfoRow("Account", "hello@hui-prototype.local")
                "num" -> StaticInfoRow("Phone number", "${telecom.simNumber} · Tap to copy")
            }
        }
        CategoryHeading("Device details")
        GroupedCards(
            items = listOf("sim", "model", "imei", "android", "bat"),
            outerCorner = 20.dp,
            innerCorner = 4.dp,
            onItemClick = { key ->
                when (key) {
                    "android" -> state.settingsSubPage = "firmware"
                    "imei" -> copyPref("IMEI", imei)
                    "model" -> copyPref("Model", "HelloPhone K6 (hello_k6_proto EVT)")
                }
            },
        ) { key ->
            when (key) {
                "sim" -> StaticInfoRow("SIM status", "${telecom.carrier} · ${telecom.tech.shortBadge} · PCI ${telecom.servingPci}")
                "model" -> StaticInfoRow("Model & hardware", "HelloPhone K6 (hello_k6_proto EVT)")
                "imei" -> StaticInfoRow("IMEI (SIM slot 1)", "$imei · Tap to copy")
                "android" -> ArrowPrefRow("air", "Android version", "16 (HUI Prototype) · Tap for info & Easter Egg")
                "bat" -> StaticInfoRow("Battery information", "${state.batteryPct}% · Cycle count 12")
            }
        }
        CategoryHeading("Device identifiers")
        GroupedCards(
            items = listOf("ip", "mac", "bt", "up", "build"),
            outerCorner = 20.dp,
            innerCorner = 4.dp,
            onItemClick = { key ->
                when (key) {
                    "build" -> state.tapBuildNumber()
                    "ip" -> copyPref("IP address", ipAddr)
                    "mac" -> copyPref("Wi-Fi MAC", wifiMac)
                    "bt" -> copyPref("Bluetooth address", btMac)
                }
            },
        ) { key ->
            when (key) {
                "ip" -> StaticInfoRow("IP address", "$ipAddr · Tap to copy")
                "mac" -> StaticInfoRow("Device Wi-Fi MAC address", "$wifiMac · Tap to copy")
                "bt" -> StaticInfoRow("Bluetooth address", "$btMac · Tap to copy")
                "up" -> StaticInfoRow("Up time", "00:16:01")
                "build" -> StaticInfoRow(
                    "Build number",
                    if (state.devOptionsUnlocked) "HUI16.PROTO.261214 (Developer active)" else "HUI16.PROTO.261214 · Tap 7×",
                )
            }
        }
    }
}

@Composable
private fun SettingsFirmwareVersionPage(state: HuiOsState) {
    AospCollapsingScaffold("Android version", onBack = { state.settingsSubPage = "about" }) {
        GroupedCards(
            items = listOf("ver", "sec", "baseband", "kernel", "build"),
            outerCorner = 20.dp,
            innerCorner = 4.dp,
            onItemClick = { key ->
                if (key == "ver") state.tapAndroidVersion()
            },
        ) { key ->
            when (key) {
                "ver" -> ArrowPrefRow("air", "Android version", "16 · Tap 3× to launch Space Easter Egg")
                "sec" -> StaticInfoRow("Android security update", "December 5, 2026")
                "baseband" -> StaticInfoRow("Baseband version", "MOLY.NR16.BREEZE.R1.2612")
                "kernel" -> StaticInfoRow("Kernel version", "6.6.42-hui-gki-k6 #1 Mon Dec 14 2026")
                "build" -> StaticInfoRow("Build number", "HUI16.PROTO.261214 release-keys (prototype)")
            }
        }
    }
}

@Composable
private fun SettingsDeveloperPage(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    AospCollapsingScaffold("Developer options", onBack = { state.settingsSubPage = "system" }) {
        AospMainSwitchBar("Use developer options", checked = state.devOptionsEnabled) {
            state.devOptionsEnabled = it
            if (!it) state.showLayoutBounds = false
        }
        if (state.devOptionsEnabled) {
            CategoryHeading("Bootloader & Debugging")
            GroupedCards(
                items = listOf("oem", "adb", "bounds", "bl", "rec"),
                outerCorner = 20.dp,
                innerCorner = 4.dp,
                onItemClick = { key ->
                    if (key == "bl") state.enterBootloader() else if (key == "rec") state.enterRecovery()
                },
            ) { key ->
                when (key) {
                    "oem" -> SwitchPrefRow("OEM unlocking", "Allow bootloader unlock in Fastboot", state.oemUnlockAllowed) {
                        state.oemUnlockAllowed = it
                        state.showSnackbar(if (it) "OEM unlocking enabled" else "OEM unlocking disabled")
                    }
                    "adb" -> SwitchPrefRow("USB debugging", "Debug bridge over Host JVM / Fabric", state.usbDebugging) { state.usbDebugging = it }
                    "bounds" -> SwitchPrefRow("Show layout bounds", "Show visual Compose screen bounds overlay", state.showLayoutBounds) { state.showLayoutBounds = it }
                    "bl" -> ArrowPrefRow("terminal", "Reboot to Bootloader", "Enter Fastboot mode cleanly")
                    "rec" -> ArrowPrefRow("build", "Reboot to Recovery", "Flash HelloSU root or toggle Safe Mode")
                }
            }

            CategoryHeading("Drawing · Animator duration scale")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0f to "Off", 0.5f to "0.5x", 1f to "1x", 1.5f to "1.5x", 2f to "2x").forEach { (scale, label) ->
                    val selected = state.animationScale == scale
                    Surface(
                        onClick = {
                            state.animationScale = scale
                            state.showSnackbar("Animation scale -> $label")
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) cs.primaryContainer else cs.surfaceBright,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> GroupedCards(
    items: List<T>,
    outerCorner: Dp,
    innerCorner: Dp,
    onItemClick: ((T) -> Unit)? = null,
    rowContent: @Composable (T) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items.forEachIndexed { idx, item ->
            val topR = if (idx == 0) outerCorner else innerCorner
            val botR = if (idx == items.lastIndex) outerCorner else innerCorner
            val shape = RoundedCornerShape(topStart = topR, topEnd = topR, bottomStart = botR, bottomEnd = botR)
            if (onItemClick != null) {
                Surface(onClick = { onItemClick(item) }, shape = shape, color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                    rowContent(item)
                }
            } else {
                Surface(shape = shape, color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                    rowContent(item)
                }
            }
        }
    }
}

@Composable
private fun ArrowPrefRow(icon: String, title: String, subtitle: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MaterialSymbol(icon, filled = true, size = 20.dp, tint = cs.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        MaterialSymbol("chevron_right", size = 18.dp, tint = cs.onSurfaceVariant)
    }
}

@Composable
private fun SwitchPrefRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(onClick = { onCheckedChange(!checked) }, color = Color.Transparent) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            ExpressiveSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun StaticInfoRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
        Text(value, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
    }
}
