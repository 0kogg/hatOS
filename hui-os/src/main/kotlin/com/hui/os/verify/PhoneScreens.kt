package com.hui.os.verify

import com.hui.os.ui.*
import com.hui.systemui.*
import com.hui.tokens.dimen.UiConfiguration
import java.io.File
import javax.imageio.ImageIO
import com.hui.launcher.WidgetKind
import com.hui.launcher.LauncherSurface
import com.hui.launcher.SplitPair
import com.hui.launcher.profile.LauncherProfile
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import com.hui.tokens.type.AndroidDensity
import com.hui.tokens.type.HuiTypefaces

fun verifyPhoneScreens(outDir: File) {
    val config = UiConfiguration.Pixel10Primary
    HuiHeadlessHost(400, 400, 2f, 2f) {
        val measurer = rememberTextMeasurer()
        val style = TextStyle(fontSize = 30.sp, fontFamily = HuiTypefaces.plain)
        val nonlinear = measurer.measure("Android", style = style, density = AndroidDensity(2f, 2f))
        val linear = measurer.measure("Android", style = style, density = Density(2f, 2f))
        println("Font30sp at scale2: Android=${nonlinear.size.height}px linear=${linear.size.height}px")
    }.use { it.renderFrame(1_000_000_000L) }
    fun phone(locked: Boolean = false) = PhoneState(initiallyLocked = locked, clock = { java.time.LocalDateTime.of(2026, 12, 14, 9, 41) }).apply { system.removeAnimations = true }
    fun capture(name: String, state: PhoneState, profile: UiConfiguration = config) {
        HuiHeadlessHost(profile.orientedWidthPx, profile.orientedHeightPx, profile.effectiveDensity, profile.fontScale) {
            HuiPhoneRoot(profile, state)
        }.use { host ->
            repeat(3) { host.renderFrame(1_000_000_000L + it * 100_000_000L) }
            val frame = host.renderFrame(2_000_000_000L)
            val dest = File(outDir, "$name.png")
            check(ImageIO.write(frame, "PNG", dest))
            println("Captured ${dest.name} (${frame.width}x${frame.height})")
        }
    }
    fun pairedPhone() = phone().apply {
        openApp("messages")
        apps.openConversation("alex")
        openApp("calculator")
        apps.calculator.press("7")
        launcher.show(LauncherSurface.OVERVIEW)
    }
    capture("B17_live_recent_tasks", pairedPhone())
    capture("B18_split_picker", pairedPhone().apply { launcher.beginSplit("calculator") })
    capture("B19_split_portrait", pairedPhone().apply { launcher.beginSplit("calculator"); launcher.completeSplit("messages") })
    capture("B20_split_landscape", pairedPhone().apply { launcher.beginSplit("calculator"); launcher.completeSplit("messages") },
        config.copy(isLandscape = true))
    capture("B21_workspace_edit", phone().apply { launcher.editingWorkspace = true })
    val predictive = phone().apply { system.removeAnimations = false; openApp("calculator") }
    HuiHeadlessHost(config.widthPx, config.heightPx, config.density) { HuiPhoneRoot(config, predictive) }.use { host ->
        var tick = 2_000_000_000L
        fun frame() = host.renderFrame(tick.also { tick += 60_000_000 })
        repeat(4) { frame() }
        val before = frame()
        host.sendTouchDown(12f, 1000f); frame()
        host.sendTouchMove(62f, 1000f); frame()
        host.sendTouchMove(118f, 1000f); frame()
        val during = frame()
        check(during.getRGB(20, 940) != before.getRGB(20, 940)) { "Edge swipe did not preview the shrinking app" }
        ImageIO.write(during, "PNG", File(outDir, "G04_back_preview.png"))
        // BackPanelController: reversing the drag by the 32dp deactivation threshold (84px at 2.625) cancels the back on release.
        host.sendTouchMove(30f, 1000f); frame()
        host.sendTouchUp(30f, 1000f); frame()
        check(predictive.launcher.surface == LauncherSurface.APP) { "Reversed edge swipe left the app" }
        host.sendTouchDown(12f, 1000f); frame()
        for (x in listOf(72f, 160f, 260f)) { host.sendTouchMove(x, 1000f); frame() }
        host.sendTouchUp(260f, 1000f); frame()
        check(predictive.launcher.surface == LauncherSurface.HOME)
        println("PASS phone touch: back preview, cancellation and commit")
    }

    val tasks = pairedPhone()
    HuiHeadlessHost(config.widthPx, config.heightPx, config.density) { HuiPhoneRoot(config, tasks) }.use { host ->
        var time = 2_000_000_000L
        fun frame() = host.renderFrame(time.also { time += 50_000_000 })
        fun tap(x: Float, y: Float) { host.sendTouchDown(x, y); frame(); host.sendTouchUp(x, y); repeat(3) { frame() } }
        fun tapLabel(label: String) = host.centerOfLabel(label).let { tap(it.x, it.y) }
        frame()
        val before = frame()
        tasks.apps.calculator.press("+")
        tasks.apps.calculator.press("8")
        tasks.apps.calculator.press("=")
        frame()
        val after = frame()
        check((600 until 1900 step 4).any { y -> (250 until 850 step 4).any { x -> before.getRGB(x, y) != after.getRGB(x, y) } }) {
            "The visible task card did not update when its app model changed"
        }
        tapLabel("Open Calculator task")
        check(tasks.launcher.surface == LauncherSurface.APP && tasks.apps.calculator.result == "15" &&
            tasks.apps.calculator.expression == "7+8") { "Tapping the live card should open the app without pressing its keypad" }
        tasks.launcher.show(LauncherSurface.OVERVIEW); repeat(3) { frame() }
        tapLabel("Split screen")
        check(tasks.launcher.splitCandidate == "calculator") { "Recent task Split screen action did not open the picker" }
        tapLabel("Messages")
        check(tasks.launcher.surface == LauncherSurface.SPLIT && tasks.launcher.splitPair == SplitPair("calculator", "messages")) {
            "Picking Messages did not open it alongside Calculator"
        }
        val divider = host.centerOfLabel("Split screen divider")
        host.sendTouchDown(divider.x, divider.y); frame()
        for (offset in listOf(40f, 110f, 200f, 300f)) { host.sendTouchMove(divider.x, divider.y + offset); frame() }
        host.sendTouchUp(divider.x, divider.y + 300f); frame()
        check(tasks.launcher.splitFraction > .6f) { "Dragging the divider did not resize both panes" }
        // Expression is "7+8": AOSP shows del (not clr) for non-empty input; clear it char by char.
        repeat(3) { runCatching { tapLabel("Calculator del") } }
        check(tasks.apps.calculator.expression.isEmpty() && tasks.launcher.focusedPane == "calculator") {
            "Calculator did not receive input or pane focus"
        }
        val fraction = tasks.launcher.splitFraction
        tasks.launcher.home()
        tasks.launcher.show(LauncherSurface.OVERVIEW)
        repeat(3) { frame() }
        tapLabel("Resume split")
        check(tasks.launcher.surface == LauncherSurface.SPLIT && tasks.launcher.splitFraction == fraction &&
            tasks.apps.conversationId == "alex") { "Resuming the pair lost its divider or app state" }
        tapLabel("Expand Calculator")
        check(tasks.launcher.surface == LauncherSurface.APP && tasks.launcher.activeApp?.id == "calculator" &&
            tasks.launcher.splitPair == null) { "Expand did not return Calculator to full screen" }
        tasks.apps.calculator.press("5")
        tasks.launcher.show(LauncherSurface.OVERVIEW)
        repeat(3) { frame() }
        // Screenshot/Select are direct actions under the focused card now
        // (reference layout); the long-press menu is exercised below for Bubble.
        tapLabel("Screenshot")
        repeat(5) { frame() }
        host.centerOfLabel("Calculator screenshot")
        check(tasks.launcher.overviewActionsOpen)
        tapLabel("Done")
        tapLabel("Select")
        host.centerOfLabel("5")
        tapLabel("Done")
        tapLabel("Task actions for Calculator")
        tapLabel("Bubble")
        check("calculator" in tasks.launcher.bubbledApps && tasks.launcher.expandedBubbleApp == "calculator")
        host.centerOfLabel("Floating bubble bar")
        tapLabel("Close bubble Calculator")
        check("calculator" !in tasks.launcher.bubbledApps && tasks.launcher.expandedBubbleApp == null)
        println("PASS phone touch: live task updates, card tap, split selection, divider drag, resume and pane expansion")
        println("PASS phone touch: Overview rendered screenshot, selectable app text & app bubble bar")
    }
    val editing = phone().apply { launcher.homeMenu = true }
    HuiHeadlessHost(config.widthPx, config.heightPx, config.density) { HuiPhoneRoot(config, editing) }.use { host ->
        var time = 2_000_000_000L
        fun frame() { repeat(2) { time += 50_000_000; host.renderFrame(time) } }
        fun tap(label: String) {
            val point = host.centerOfLabel(label)
            host.sendTouchDown(point.x, point.y); frame()
            host.sendTouchUp(point.x, point.y); frame()
        }
        fun drag(from: androidx.compose.ui.geometry.Offset, to: androidx.compose.ui.geometry.Offset) {
            host.sendTouchDown(from.x, from.y); frame()
            for (step in 1..8) {
                val point = from + (to - from) * (step / 8f)
                host.sendTouchMove(point.x, point.y); frame()
            }
            host.sendTouchUp(to.x, to.y); frame()
        }
        frame()
        tap("Edit layout")
        check(editing.launcher.editingWorkspace)
        drag(host.centerOfLabel("Open Photos"), host.centerOfLabel("Open Mail"))
        check(editing.launcher.pinnedApps.first() == "photos") { "Workspace dragging did not reorder the pin" }
        drag(host.centerOfLabel("Open Photos"), host.centerOfLabel("Open Google folder"))
        check("photos" in editing.launcher.folderApps && "photos" !in editing.launcher.pinnedApps)
        tap("Open Google folder")
        tap("Move Photos to Home")
        check("photos" in editing.launcher.pinnedApps && "photos" !in editing.launcher.folderApps)
        tap("Done")
        drag(host.centerOfLabel("Open Photos"), host.centerOfLabel("Drop to remove"))
        check("photos" !in editing.launcher.pinnedApps)
        tap("Done editing")
        tap("Home screen page 2 of 2")
        check(editing.launcher.page == 1) { "Page indicator dot 2 did not switch workspace page" }
        tap("Home screen page 1 of 2")
        check(editing.launcher.page == 0) { "Page indicator dot 1 did not return to workspace page 0" }
        editing.launcher.shortcutsFor = "phone"; frame()
        val addPt = host.centerOfLabel("Add to Home screen")
        tap("Add to Home screen")
        check("phone" in editing.launcher.pinnedApps && editing.launcher.shortcutsFor == null) {
            "PopupContainerWithArrow 'Add to Home screen' action failed (pt=$addPt page=${editing.launcher.page} pins=${editing.launcher.pinnedApps} sc=${editing.launcher.shortcutsFor})"
        }
        editing.launcher.show(LauncherSurface.ALL_APPS); frame()
        tap("Work")
        check(editing.launcher.appProfile == com.hui.launcher.AppProfile.WORK) { "Work tab selection failed" }
        tap("Private space")
        check(editing.launcher.appProfile == com.hui.launcher.AppProfile.PRIVATE && !editing.launcher.privateSpaceOpen)
        tap("Show apps")
        check(editing.launcher.privateSpaceOpen) { "Private space unlock failed" }
        tap("Personal")
        check(editing.launcher.appProfile == com.hui.launcher.AppProfile.PERSONAL && !editing.launcher.privateSpaceOpen)
        println("PASS phone touch: workspace reorder, folder move, restore, removal, page dots, popup shortcuts & All Apps profiles")
    }
    capture("C01_lock_notifications", phone(true))
    capture("C02_lock_large_clock", phone(true).apply { system.notifications.clear() })
    capture("C03_pin_bouncer", phone(true).apply { system.securityMode = SecurityMode.PIN; system.requestUnlock() })
    capture("C03b_pin_entered", phone(true).apply { system.securityMode = SecurityMode.PIN; system.requestUnlock(); system.credentialInput = "12345" })
    capture("C02b_lock_customize_menu", phone(true).apply { system.showLockMenu() })
    capture("C04_always_on", phone(true).apply { system.alwaysOn = true; system.lock(sleep = true) })
    run {
        // AuthenticationInteractor.shouldSkipAuthenticationAttempt: a pattern under 4 dots is SKIPPED, so it never counts toward lockout.
        val system = phone(true).system.apply { securityMode = SecurityMode.PATTERN; requestUnlock() }
        repeat(6) { listOf(1, 2, 3).forEach(system::addPatternPoint); check(!system.submitCredential(nowMillis = it * 1_000L)) }
        check(system.failedAttempts == 0 && system.credentialError != null) { "Short pattern counted as a failed attempt or showed no message" }
        listOf(1, 2, 3, 6, 9).forEach(system::addPatternPoint)
        check(system.submitCredential(nowMillis = 10_000L) && !system.locked) { "Full pattern did not unlock after short attempts" }
    }
    capture("C05_pattern_bouncer", phone(true).apply { system.securityMode = SecurityMode.PATTERN; system.requestUnlock() })
    capture("C06_lock_pin_notifications", phone(true).apply { system.securityMode = SecurityMode.PIN })
    capture("D01_quick_settings", phone().apply { system.openShade(ShadePanel.QUICK_SETTINGS) })
    // Dark shade captures sit over the dark wallpaper variant (style 2), like
    // the reference captures over the dark stock photo (batch 77 state alignment).
    capture("D01_quick_settings_dark", phone().apply { system.darkTheme = true; launcher.wallpaper = 2; system.openShade(ShadePanel.QUICK_SETTINGS) })
    capture("D02_notifications", phone().apply { system.openShade(ShadePanel.NOTIFICATIONS) })
    capture("D02_notifications_dark", phone().apply { system.darkTheme = true; launcher.wallpaper = 2; system.openShade(ShadePanel.NOTIFICATIONS) })
    // Motion evidence: shade mid-open frame (progress driven by the same state the drag gesture mutates).
    capture("D06_shade_mid_open", phone().apply { system.darkTheme = true; system.openShade(ShadePanel.NOTIFICATIONS); system.dragShade(-0.5f) })
    capture("D07_shade_quarter_open", phone().apply { system.darkTheme = true; system.openShade(ShadePanel.NOTIFICATIONS); system.dragShade(-0.75f) })
    capture("D08_shade_three_quarter_open", phone().apply { system.darkTheme = true; system.openShade(ShadePanel.NOTIFICATIONS); system.dragShade(-0.25f) })
    capture("D09_lock_shade_compact", phone(true).apply { system.securityMode = SecurityMode.PIN; system.openShade(ShadePanel.NOTIFICATIONS) })
    capture("D03_edit_tiles", phone().apply { system.openShade(ShadePanel.QUICK_SETTINGS); system.editingTiles = true })
    capture("D04_internet_detail", phone().apply { system.darkTheme = true; launcher.wallpaper = 2; system.openShade(ShadePanel.QUICK_SETTINGS); system.detailTile = "internet" })
    capture("D04b_bluetooth_detail", phone().apply { system.darkTheme = true; launcher.wallpaper = 2; system.openShade(ShadePanel.QUICK_SETTINGS); system.detailTile = "bluetooth" })
    capture("D05_volume", phone().apply { system.volumePanel = true })
    capture("D06_power", phone().apply { system.powerMenu = true })
    capture("D07_heads_up", phone().apply {
        system.postNotification(PhoneNotification("notice", "calendar", "Calendar", "calendar_month", "Design review", "Starts in ten minutes"))
    })
    capture("F13_incoming_call", phone(true).apply { simulateIncomingCall() })
    capture("F14_message_attachment", phone().apply {
        openApp("messages"); apps.openConversation("alex"); apps.messageAttachment = apps.photos.first(); apps.sendMessage()
    })
    capture("F15_bedtime", phone().apply { openApp("clock"); apps.clockTab = "Bedtime"; apps.saveBedtime() })

    val lockedCall = phone(true)
    HuiHeadlessHost(config.widthPx, config.heightPx, config.density) { HuiPhoneRoot(config, lockedCall) }.use { host ->
        var time = 2_000_000_000L
        fun frame() { repeat(2) { time += 50_000_000; host.renderFrame(time) } }
        fun tap(label: String) {
            val position = host.centerOfLabel(label)
            host.sendTouchDown(position.x, position.y); frame()
            host.sendTouchUp(position.x, position.y); frame()
        }
        lockedCall.simulateIncomingCall(); frame()
        tap("Answer")
        check(lockedCall.system.locked && lockedCall.apps.call?.connected == true)
        tap("End call")
        check(lockedCall.system.locked && lockedCall.apps.call == null)
        lockedCall.system.securityMode = SecurityMode.PATTERN
        lockedCall.system.requestUnlock(); frame()
        val center = host.centerOfLabel("Unlock pattern grid")
        val step = com.hui.tokens.keyguard.BouncerPatternTokens.VIEW_SIZE_DP / 3f * config.density  // grid spacing = biometric_auth_pattern_view_size / 3
        val x = center.x - step
        val y = center.y - step
        host.sendTouchDown(x, y); frame()
        for (point in listOf(x + step to y, x + step * 2 to y, x + step * 2 to y + step, x + step * 2 to y + step * 2)) {
            host.sendTouchMove(point.first, point.second); frame()
        }
        host.sendTouchUp(x + step * 2, y + step * 2); frame()
        // The pattern is submitted on finger lift (PatternBouncerViewModel.onDragEnd); there is no Unlock button.
        check(!lockedCall.system.locked)
        println("PASS phone touch: locked incoming call, end call and pattern unlock")
    }
    capture("E01_settings", phone().apply { openApp("settings") })
    capture("E02_display", phone().apply { openApp("settings"); settings.open("display") })
    capture("E03_developer", phone().apply { openApp("settings"); system.developerOptions = true; settings.open("developer") })
    for ((index, id) in listOf("calculator", "phone", "messages", "clock", "camera", "contacts", "files", "photos", "calendar", "mail", "maps", "browser").withIndex()) {
        val state = phone().apply { openApp(id) }
        if (id == "calculator") { state.apps.calculator.expression = "(12+8)×5"; state.apps.calculator.press("=") }
        if (id == "messages") state.apps.openConversation("alex")
        capture("F%02d_%s".format(index + 1, id), state)
    }
    capture("G01_settings_font20", phone().apply { system.fontScale = 2f; openApp("settings") })
    capture("G02_shade_landscape", phone().apply { system.openShade(ShadePanel.QUICK_SETTINGS) }, config.copy(isLandscape = true))
    capture("G03_shade_rtl_dark", phone().apply { system.rtl = true; system.darkTheme = true; system.openShade(ShadePanel.QUICK_SETTINGS) })

    val state = phone(true).apply { system.notifications.clear() }
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) { HuiPhoneRoot(config, state) }.use { host ->
        var time = 1_000_000_000L
        fun frame() { repeat(3) { time += 50_000_000; host.renderFrame(time) } }
        fun tap(x: Float, y: Float) { host.sendTouchDown(x, y); frame(); host.sendTouchUp(x, y); frame() }
        fun swipe(x: Float, from: Float, to: Float) {
            host.sendTouchDown(x, from); frame()
            repeat(6) { host.sendTouchMove(x, from + (to - from) * (it + 1) / 6); frame() }
            host.sendTouchUp(x, to); frame()
        }
        frame()
        // LockscreenTouchHandling: long press shows the Customize lock screen popup; a touch outside hides it.
        host.sendTouchDown(540f, 1500f); repeat(4) { frame() }; host.sendTouchUp(540f, 1500f); frame()
        check(state.system.lockMenuVisible) { "Lockscreen long-press did not show the Customize lock screen popup" }
        check(host.centerOfLabel("Customize lock screen").y > 1800f) { "Popup is not bottom-anchored" }
        tap(540f, 700f)
        check(!state.system.lockMenuVisible) { "Touch outside did not hide the popup" }
        swipe(540f, 2000f, 1200f)
        check(!state.system.locked) { "Lockscreen swipe failed to unlock" }
        swipe(1000f, 20f, 800f)
        check(state.system.shadePanel == ShadePanel.QUICK_SETTINGS && state.system.shadeProgress == 1f) { "Top-right pull did not open Quick Settings" }
        tap(130f, 555f)
        check(!state.system.wifi) { "Quick Settings Internet icon did not toggle Wi-Fi" }
        tap(800f, 330f)
        check(state.system.brightness > .75f) { "Brightness touch did not update shared state" }
        tap(954f, 178f)
        check(state.system.shadeProgress == 0f) { "Shade close action failed" }
        state.openApp("settings"); state.settings.open("display"); frame()
        // Display: brightness, adaptive brightness, dark-theme rows.
        swipe(540f, 1800f, 900f)
        host.centerOfLabel("Dark theme").let { tap(it.x, it.y) }; frame()
        host.centerOfLabel("Dark theme").let { tap(it.x, it.y) }
        check(state.system.darkTheme && state.launcher.darkTheme) { "Settings theme toggle did not update shared launcher theme" }
        check(state.launcher.addWidget(WidgetKind.CLOCK, 5, 5)); frame()
        val widget = state.launcher.widgets.first()
        val grid = LauncherProfile.create(config)
        val widgetCell = grid.cell(widget.column, widget.row, spanX = widget.spanX, spanY = widget.spanY)
        val handleX = widgetCell.x + widgetCell.width - 20 * config.density
        val handleY = widgetCell.y + widgetCell.height - 20 * config.density
        host.sendTouchDown(handleX, handleY); frame()
        repeat(5) { host.sendTouchMove(handleX + (grid.workspaceX.cell + grid.workspaceX.gutter) * (it + 1) / 5f, handleY); frame() }
        host.sendTouchUp(handleX + grid.workspaceX.cell + grid.workspaceX.gutter, handleY); frame()
        check(state.launcher.widgets.first().spanX == 3) { "Widget resize handle did not snap to the next column" }
        println("PASS phone touch: unlock, top-right shade, Wi-Fi, brightness, shade close, shared dark theme")
        println("PASS phone touch: widget resize handle snaps to grid")
    }
}
