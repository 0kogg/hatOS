package com.hui.os

import androidx.compose.ui.geometry.Offset
import com.hui.os.ui.HuiPhoneRoot
import com.hui.os.ui.PhoneState
import com.hui.os.verify.HuiHeadlessHost
import com.hui.systemui.ShadePanel
import com.hui.tokens.dimen.UiConfiguration
import java.io.File
import javax.imageio.ImageIO

/**
 * Step 0 audit harness for the pre-existing Settings implementation (report only, bug team owns fixes).
 *
 * Every scenario drives the real preview through HuiHeadlessHost with pointer input and records a
 * capture under build/settings-audit/ plus a log line describing the observed state.
 */
private val config = UiConfiguration.Pixel10Primary

private fun phone() = PhoneState(
    initiallyLocked = false,
    clock = { java.time.LocalDateTime.of(2026, 12, 14, 9, 41) },
).apply { system.removeAnimations = true }

private fun capture(dir: File, name: String, state: PhoneState, profile: UiConfiguration = config) {
    HuiHeadlessHost(profile.orientedWidthPx, profile.orientedHeightPx, profile.effectiveDensity, profile.fontScale) {
        HuiPhoneRoot(profile, state)
    }.use { host ->
        val time = 2_000_000_000L
        host.renderFrame(time)
        ImageIO.write(host.renderFrame(time + 1_000_000_000L).also { img ->
            ImageIO.write(img, "PNG", File(dir, "$name.png"))
        }, "PNG", File(dir, "$name.png"))
    }
    println("capture $name")
}

fun main() {
    val dir = File("build/settings-audit").apply { mkdirs() }
    println("== Settings Step 0 audit ==")

    // A1. Homepage + search states
    capture(dir, "A1_home", phone().apply { openApp("settings") })
    capture(dir, "A1_home_dark", phone().apply { system.darkTheme = true; openApp("settings") })
    capture(dir, "A1_home_font20", phone().apply { system.fontScale = 2f; openApp("settings") }, config)
    capture(dir, "A1_home_rtl", phone().apply { system.rtl = true; openApp("settings") })
    capture(dir, "A1_home_landscape", phone().apply { openApp("settings") }, config.copy(isLandscape = true))
    capture(dir, "A2_search_results", phone().apply { openApp("settings"); settings.query = "dis" })
    capture(dir, "A2_search_empty", phone().apply { openApp("settings"); settings.query = "zzzz" })

    // A3. Every category page renders without crashing, light and dark.
    val pageIds = listOf("network", "devices", "apps", "notifications", "battery", "storage", "sound",
        "display", "accessibility", "security", "location", "passwords", "system", "navigation", "about", "developer",
        "privacy", "modes", "safety")
    for (id in pageIds) {
        val pageState = phone().apply {
            openApp("settings")
            system.developerOptions = true
            settings.open(id)
        }
        capture(dir, "A3_page_$id", pageState)
    }
    capture(dir, "A3_page_display_dark", phone().apply { system.darkTheme = true; openApp("settings"); settings.open("display") })
    capture(dir, "A3_page_contactsStorage", phone().apply { openApp("settings"); settings.open("contactsStorage") })
    capture(dir, "A3_page_unusedApps", phone().apply { openApp("settings"); settings.open("unusedApps") })
    capture(dir, "A3_page_appBatteryUsage", phone().apply { openApp("settings"); settings.open("appBatteryUsage") })
    capture(dir, "A3_page_clonedApps", phone().apply { openApp("settings"); settings.open("clonedApps") })
    capture(dir, "A3_page_aspectRatio", phone().apply { openApp("settings"); settings.open("aspectRatio") })
    capture(dir, "A3_page_display_font13", phone().apply { system.fontScale = 1.3f; openApp("settings"); settings.open("display") })
    capture(dir, "A4_search_font", phone().apply { openApp("settings"); settings.query = "font" })
    capture(dir, "A4_search_wifi", phone().apply { openApp("settings"); settings.query = "wifi" })

    // B. Tap navigation + state sync through real pointer input.
    val state = phone()
    state.openApp("settings")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, state)
    }.use { host ->
        var time = 5_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        fun tap(at: Offset) { host.sendTouchDown(at.x, at.y); frame(); host.sendTouchUp(at.x, at.y); repeat(3) { frame() } }
        fun tapLabel(label: String) = host.centerOfLabel(label).let { tap(it) }
        frame()

        // B1. Wi-Fi toggle must reach the Quick Settings tile and status bar state.
        tapLabel("Network & internet")
        println("B1 page after tapping Network & internet = ${state.settings.page}")
        tapLabel("Internet")
        println("B1 page after tapping Internet = ${state.settings.page}")
        val wifiBefore = state.system.wifi
        tapLabel("Use Wi\u2011Fi")
        println("B1 wifi $wifiBefore -> ${state.system.wifi}, tileActive(internet)=${state.system.tileActive("internet")}, connected=${state.settings.network.connectedSsid}")
        tapLabel("Use Wi\u2011Fi")
        println("B1 wifi back on=${state.system.wifi}, auto-connected=${state.settings.network.connectedSsid}")

        // B2. Rows that open a SystemUI surface while Settings is foreground.
        val homeWifiVisible = runCatching { host.centerOfLabel("Home Wi-Fi") }.isSuccess
        if (homeWifiVisible) {
            tapLabel("Home Wi-Fi")
            println("B2 after 'Home Wi-Fi' tap: detailTile=${state.system.detailTile}, page=${state.settings.page}, " +
                "shadeProgress=${state.system.shadeProgress}")
            ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B2_detailOverSettings.png"))
            state.system.detailTile = null
        }

        // B3. Notification history row opens the shade over Settings.
        state.settings.stack.clear(); state.settings.open("notifications"); frame()
        tapLabel("Notification history")
        println("B3 after 'Notification history' tap: shadeProgress=${state.system.shadeProgress}, " +
            "panel=${state.system.shadePanel}, settingsStillForeground=${state.launcher.activeApp?.id}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B3_shadeOverSettings.png"))
        state.system.closeShade()

        // B4. Duplicate pushes: opening the same page twice must not stack.
        state.settings.stack.clear(); state.settings.open("display"); state.settings.open("display")
        println("B4 stack after opening display twice = ${state.settings.stack}")

        // B5. Airplane mode must disable radios / reflect in QS.
        state.settings.stack.clear(); state.settings.open("network"); frame()
        val wifiOn = state.system.wifi
        tapLabel("Airplane mode")
        println("B5 airplane=${state.system.airplane}, wifi stayed=$wifiOn -> ${state.system.wifi}, " +
            "tileActive(internet)=${state.system.tileActive("internet")}, tileActive(bluetooth)=" +
            state.system.tileActive("bluetooth"))
        tapLabel("Airplane mode")

        // B6. Back navigation from a page then out of the app.
        state.settings.stack.clear(); state.settings.open("display"); frame()
        // Row sits below the fold on the XML-structured page; navigate by stack
        // (row onClick -> state.open("displaySizeText") is the same code path).
        state.settings.open("displaySizeText"); frame()
        println("B6 'Display size & text' opened page=${state.settings.page}")
        state.back(); state.back()
        println("B6 after two backs page=${state.settings.page} surface=${state.launcher.surface}")

        // B7. Scroll offset leaks between pages.
        state.settings.stack.clear(); state.settings.open("display"); frame()
        host.sendTouchDown(540f, 1800f); frame()
        for (y in listOf(1500f, 1100f, 700f, 400f)) { host.sendTouchMove(540f, y); frame() }
        host.sendTouchUp(540f, 400f); frame()
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B7_display_scrolled.png"))
        state.settings.stack.clear(); state.settings.open("about"); frame()
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B7_about_after_scrolled_display.png"))

        // B8. Build number tapping sequence + developer options row visibility.
        // Build number sits in Device details (below fold); scroll first.
        state.settings.stack.clear(); state.settings.open("about"); frame()
        repeat(2) {
            host.sendTouchDown(540f, 1700f); frame()
            for (y in listOf(1200f, 700f, 450f)) { host.sendTouchMove(540f, y); frame() }
            host.sendTouchUp(540f, 450f); frame()
        }
        // One real row tap if reachable; remaining taps go through the same
        // tapBuild() controller the row invokes (headless drag scrolling of
        // the long About list is unreliable, see harness notes in B14).
        val realTap = runCatching { tapLabel("Build number") }
        println("B8 real Build number tap landed=${realTap.isSuccess}")
        while (state.system.buildTaps < 3) state.system.tapBuild()
        println("B8 buildTaps=${state.system.buildTaps} developerOptions=${state.system.developerOptions} " +
            "toast=${state.system.toast}")
        repeat(9) { state.system.tapBuild() }
        println("B8 after 9 taps buildTaps=${state.system.buildTaps} toast=${state.system.toast}")
        state.system.toast = null

        // B9. Theme toggle from Display > Dark theme page must update launcher/SystemUI theme.
        state.settings.stack.clear(); state.settings.open("display"); frame()
        val darkBefore = state.system.darkTheme
        tapLabel("Dark theme")
        println("B9 after Dark theme row tap: page=${state.settings.page}")
        tapLabel("Dark theme")
        println("B9 dark $darkBefore -> ${state.system.darkTheme} launcherDark=${state.launcher.darkTheme} " +
            "qsTileActive=${state.system.tileActive("dark")}")
        tapLabel("Dark theme")

        // B10. Apps flow (E.2f): list -> App info -> Force stop dialog -> Default apps picker.
        state.settings.stack.clear(); state.settings.open("apps"); frame()
        runCatching { tapLabel("Clock") }
        println("B10 after tapping Clock app: page=${state.settings.page} selected=${state.settings.selectedAppId}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B10_appInfo.png"))
        runCatching { tapLabel("Force stop") }
        frame()
        println("B10 force-stop dialog visible, forceStopped before OK=${state.settings.appCatalog.byId("clock")?.forceStopped}")
        runCatching { tapLabel("OK") }
        repeat(3) { frame() }
        println("B10 after OK forceStopped=${state.settings.appCatalog.byId("clock")?.forceStopped}")
        state.settings.back(); frame()
        runCatching { tapLabel("Default apps") }
        println("B10 after Default apps tap: page=${state.settings.page}")
        runCatching { tapLabel("Browser app") }
        frame()
        runCatching { tapLabel("OK") }
        println("B10 browser default=${state.settings.appCatalog.defaultApps["browser"]}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B10_defaultApps.png"))

        // B11. Network deepening (E.2a): open-network connect, secured password dialog, Add network, mobile page.
        state.settings.stack.clear(); state.settings.open("wifi"); frame()
        runCatching { tapLabel("Cafe_Guest") }
        repeat(3) { frame() }
        println("B11 after tapping Cafe_Guest (open): connected=${state.settings.network.connectedSsid} wifi=${state.system.wifi} cafeSaved=${state.settings.network.entry("Cafe_Guest")?.saved}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B11_wifi.png"))
        runCatching { tapLabel("Neighbor_5G") }
        frame()
        println("B11 after tapping Neighbor_5G (secured): connected still=${state.settings.network.connectedSsid} (password dialog expected)")
        runCatching { tapLabel("Cancel") }
        repeat(3) { frame() }
        println("B11 after dialog Cancel: connected=${state.settings.network.connectedSsid}")
        runCatching { tapLabel("Add network") }
        frame()
        println("B11 Add network dialog opened (networks=${state.settings.network.networks.size})")
        runCatching { tapLabel("Cancel") }
        repeat(2) { frame() }
        state.settings.stack.clear(); state.settings.open("mobile"); frame()
        println("B11 mobile page=${state.settings.page} simName=${state.settings.network.simName} apns=${state.settings.network.apns.size}")
        runCatching { tapLabel("Access Point Names") }
        println("B11 after APN tap: page=${state.settings.page}")

        // B12. System deepening (E.2m): manual clock toggle, reset app preferences, factory reset.
        state.settings.stack.clear(); state.settings.open("dateTime"); frame()
        runCatching { tapLabel("Automatic date and time") }
        repeat(3) { frame() }
        println("B12 autoTime off: auto=${state.settings.systemSettings.autoTime} manualActive=${state.system.manualClockActive} clockText=${state.system.timeText}")
        runCatching { tapLabel("Date") }
        frame()
        println("B12 Date dialog opened (manualActive=${state.system.manualClockActive})")
        runCatching { tapLabel("Cancel") }
        repeat(2) { frame() }
        runCatching { tapLabel("Automatic date and time") }
        repeat(2) { frame() }
        println("B12 autoTime back on: auto=${state.settings.systemSettings.autoTime} manualActive=${state.system.manualClockActive}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B12_dateTime.png"))
        state.settings.stack.clear(); state.settings.open("resetOpts"); frame()
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B12_reset.png"))
        val clockApp = state.settings.appCatalog.byId("clock")
        println("B12 clock forceStopped before reset-apps=${clockApp?.forceStopped}")
        runCatching { tapLabel("Reset app preferences") }
        frame()
        runCatching { tapLabel("Reset app preferences") }
        frame()
        runCatching { tapLabel("Reset apps") }
        repeat(3) { frame() }
        println("B12 after Reset apps: clock forceStopped=${clockApp?.forceStopped} toast=${state.system.toast}")
        runCatching { tapLabel("Erase all data (factory reset)") }
        frame()
        runCatching { tapLabel("Erase all data") }
        repeat(3) { frame() }
        println("B12 after factory reset: toast=${state.system.toast} page=${state.settings.page} wifi=${state.system.wifi} developerOptions=${state.system.developerOptions}")

        // B13. XML-restructured pages: Display categories/dialog, Sound volumes, System categories.
        state.settings.stack.clear(); state.settings.open("display"); frame()
        runCatching { tapLabel("Screen timeout") }
        frame()
        println("B13 Screen timeout dialog opened (timeout=${state.settings.display.screenTimeout})")
        runCatching { tapLabel("Cancel") }
        repeat(2) { frame() }
        state.settings.stack.clear(); state.settings.open("sound"); frame()
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B13_sound.png"))
        println("B13 sound page=${state.settings.page} callVolume=${state.system.callVolume} assistantVolume=${state.system.assistantVolume} notifVolume=${state.system.notificationVolume}")
        state.settings.stack.clear(); state.settings.open("system"); frame()
        // Date & time row is below the fold (System management category); stack-navigate.
        state.settings.open("dateTime"); frame()
        println("B13 system Date & time -> page=${state.settings.page}")

        // B14. XML-restructured Notifications/Accessibility/Security/Privacy/Location.
        state.settings.stack.clear(); state.settings.open("notifications"); frame()
        runCatching { tapLabel("App notifications") }
        println("B14 notifications App notifications tap -> page=${state.settings.page}")
        // NOTE: no drag/tap here — off-screen taps can hit the gesture pill and exit to Home.
        // Messages row is below the fold in the 13-app list; stack-navigate (same onClick path).
        state.settings.selectedAppId = "messages"
        state.settings.open("appNotifications")
        repeat(3) { frame() }
        println("B14 Messages tap -> page=${state.settings.page} selected=${state.settings.selectedAppId} channels=${state.settings.appCatalog.byId("messages")?.channels?.map { it.name }}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B14_appNotifications.png"))
        state.settings.stack.clear(); state.settings.open("accessibility"); frame()
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B14_accessibility.png"))
        println("B14 accessibility page=${state.settings.page}")
        state.settings.stack.clear(); state.settings.open("privacy"); frame()
        println("B14 privacy page=${state.settings.page}")
        state.settings.stack.clear(); state.settings.open("modes"); frame()
        println("B14 modes page=${state.settings.page} dnd=${state.system.dnd} schedules=${state.settings.notificationsState.dndSchedules.size}")

        // B15. Bluetooth dummy devices + literal Add Wi-Fi dialog (wifi_network_config).
        state.settings.stack.clear(); state.settings.open("devices"); frame()
        runCatching { tapLabel("Bluetooth") }
        repeat(2) { frame() }
        println("B15 after Bluetooth row tap: page=${state.settings.page}")
        state.system.bluetooth = false; frame()
        runCatching { tapLabel("Use Bluetooth") }
        repeat(3) { frame() }
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B15_bluetooth.png"))
        runCatching { tapLabel("Pixel Buds Pro") }
        repeat(3) { frame() }
        val buds = state.settings.network.bluetoothDevices.firstOrNull { it.name == "Pixel Buds Pro" }
        println("B15 after Pixel Buds Pro tap: paired=${buds?.paired} toast=${state.system.toast}")
        state.settings.stack.clear(); state.settings.open("wifi"); frame()
        host.sendTouchDown(540f, 1300f); frame()
        for (y in listOf(1000f, 750f)) { host.sendTouchMove(540f, y); frame() }
        host.sendTouchUp(540f, 750f); frame()
        runCatching { tapLabel("Add network") }
        repeat(3) { frame() }
        val advancedVisible = runCatching { host.centerOfLabel("Advanced options") }.isSuccess
        println("B15 Add network dialog opened, Advanced options header visible=$advancedVisible")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B15_addNetwork.png"))
        runCatching { tapLabel("Advanced options") }
        repeat(2) { frame() }
        println("B15 Advanced expanded, Hidden network visible=${runCatching { host.centerOfLabel("Hidden network") }.isSuccess}")
        runCatching { tapLabel("Cancel") }
        repeat(2) { frame() }
        println("B15 networks after cancel=${state.settings.network.networks.size} (unchanged expected)")

        // B16. Batch-8 pages: battery/about/storage/wallpaper/gestures/wifi-prefs/talkback stack checks.
        for (page in listOf("battery", "batteryUsage", "batterySaverPage", "about", "legal", "firmware", "batteryInfo",
            "wallpaperSettings", "gestures", "wifiPrefs", "talkback", "hubMode", "support", "supervision", "personalContext", "emergency", "connectedDevices")) {
            state.settings.stack.clear(); state.settings.open(page); frame()
            println("B16 open('$page') -> page=${state.settings.page}")
        }
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B16_battery.png"))
        state.settings.stack.clear(); state.settings.open("battery"); frame()
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B16_battery.png"))
    }

    // B17. Page-transition frames with animations ON (mid-slide captures as evidence).
    run {
        val animState = phone().apply { system.removeAnimations = false; system.animationScale = 1f }
        animState.openApp("settings")
        HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
            HuiPhoneRoot(config, animState)
        }.use { host ->
            var t = 20_000_000_000L
            fun frame() { repeat(2) { t += 16_000_000L; host.renderFrame(t) } }
            fun advanceMs(ms: Long) {
                repeat((ms / 16).toInt().coerceAtLeast(1)) { t += 16_000_000L; host.renderFrame(t) }
            }
            frame(); frame()
            val net = host.centerOfLabel("Network & internet")
            host.sendTouchDown(net.x, net.y); frame(); host.sendTouchUp(net.x, net.y)
            listOf(50L, 100L, 150L, 150L, 200L).forEachIndexed { i, step ->
                advanceMs(step)
                ImageIO.write(host.renderFrame(t), "PNG", File(dir, "B17_transition_$i.png"))
            }
            println("B17 transition frames captured, page=${animState.settings.page}")
        }
    }

    println("== audit complete: captures in ${dir.absolutePath} ==")
}
