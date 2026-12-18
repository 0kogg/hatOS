package com.hui.os

import com.hui.apps.*
import com.hui.launcher.LauncherSurface
import com.hui.os.ui.PhoneState
import com.hui.systemui.*
import kotlin.math.abs
import java.io.File
import java.util.Properties
import java.time.LocalDateTime

fun main() {
    val phone = PhoneState()
    val system = phone.system
    check(system.locked)
    phone.openApp("calculator")
    check(phone.launcher.surface == LauncherSurface.HOME && !system.locked)
    phone.openApp("calculator")
    check(phone.launcher.activeApp?.id == "calculator")
    system.lock()
    system.securityMode = SecurityMode.PIN
    system.requestUnlock()
    repeat(5) { system.credentialInput = "0000"; check(!system.submitCredential(1000L)) }
    check(system.failedAttempts == 5 && system.lockoutUntil == 31_000L && system.locked)
    system.credentialInput = "1234"; check(!system.submitCredential(2000L))
    system.credentialInput = "1234"; check(system.submitCredential(31_001L) && !system.locked)
    for ((mode, credential) in listOf(SecurityMode.PATTERN to "1-2-3-6-9", SecurityMode.PASSWORD to "android")) {
        system.securityMode = mode; system.lock(); system.requestUnlock(); system.credentialInput = credential
        check(system.submitCredential(40_000L) && !system.locked)
    }
    system.securityMode = SecurityMode.SWIPE
    system.lock(sleep = true); check(!system.awake && system.locked); system.wake(); system.requestUnlock(); check(!system.locked)
    system.beginShade(.749f); check(system.shadePanel == ShadePanel.NOTIFICATIONS)
    system.dragShade(.03f); system.settleShade(); check(system.shadeProgress == 0f) // 0.04 * 2424px = 97px < 56dp (147px) positional threshold
    system.beginShade(.75f); check(system.shadePanel == ShadePanel.QUICK_SETTINGS)
    system.dragShade(.6f); system.settleShade(); check(system.shadeProgress == 1f)
    system.detailTile = "bluetooth"; system.back(); check(system.detailTile == null && system.shadeProgress == 1f)
    system.back(); check(system.shadeProgress == 0f)
    system.toggleTile("dark"); check(system.darkTheme && phone.launcher.darkTheme)
    phone.launcher.darkTheme = false; check(!system.darkTheme)
    system.toggleTile("airplane"); check(system.airplane && system.mobileData)
    system.wifi = false; check(!system.tileActive("internet"))
    check(system.bluetooth) // D1.5: default on
    system.toggleTile("bluetooth"); check(!system.bluetooth)
    val previous = system.tiles.toList(); system.moveTile(previous[1], -1); check(system.tiles[0] == previous[1])
    system.moveTile("not-a-tile", 1)
    system.notifications.add(PhoneNotification("ongoing", "files", "Files", "download", "Download", "Working", ongoing = true))
    system.dismissNotification("ongoing"); check(system.notifications.any { it.id == "ongoing" })
    system.clearNotifications(); check(system.notifications.map { it.id } == listOf("ongoing"))
    phone.apps.receiveMessage("alex", "A new local message")
    check(system.notifications.any { it.id == "message-alex" && it.body == "A new local message" })
    check(phone.apps.replyToNotification("message-alex", "On my way"))
    // Messages port stamps time/timestamp on replies; compare the stable fields.
    val alexReply = phone.apps.conversations.first { it.id == "alex" }.messages.last()
    check(alexReply.text == "On my way" && alexReply.fromMe)
    val alert = PhoneNotification("snooze", "clock", "Clock", "schedule", "Reminder", "Original")
    system.postNotification(alert, 100)
    check(system.headsUp == alert)
    system.tickNotifications(5100)
    check(system.headsUp == null)
    system.snoozeNotification(alert.id, 6000)
    system.postNotification(alert.copy(body = "Updated"), 7000)
    system.tickNotifications(65_999)
    check(system.notifications.none { it.id == alert.id })
    system.tickNotifications(66_000)
    check(system.notifications.single { it.id == alert.id }.body == "Updated")
    phone.openApp("settings"); phone.settings.open("system"); phone.settings.open("developer")
    phone.back(); check(phone.settings.page == "system")
    phone.back(); phone.back(); check(phone.launcher.surface == LauncherSurface.HOME)
    repeat(7) { system.tapBuild() }; check(system.developerOptions)
    system.removeAnimations = true; check(system.effectiveAnimationScale == 0f)

    val store = File("build/verification/system-test.properties")
    system.fontScale = 1.3f; system.compactTiles.add("internet")
    val snapshot = SystemPreferences.snapshot(system)
    SystemPreferences.save(store, snapshot)
    val restored = SystemUiState(initiallyLocked = true)
    SystemPreferences.load(store, restored)
    check(SystemPreferences.snapshot(restored) == snapshot)
    check(restored.locked && restored.failedAttempts == 0)
    SystemPreferences.restore(restored, Properties().apply { setProperty("brightness", "NaN"); setProperty("fontScale", "500"); setProperty("tiles", "internet,bad,internet,dark") })
    check(restored.brightness.isFinite() && restored.fontScale == 2f && restored.tiles.toList() == listOf("internet", "dark"))

    val notices = mutableListOf<AppNotice>()
    val apps = AppsState { notices.add(it) }
    check(!apps.sendMessage())
    apps.openConversation("alex"); apps.messageDraft = "  Hello  "; check(apps.sendMessage())
    check(apps.conversations.first { it.id == "alex" }.messages.last().text == "Hello")
    check(apps.messageDraft.isEmpty()); check(!apps.composeTo("  "))
    check(apps.composeTo("+1 555 9999")); apps.messageDraft = "New chat"; check(apps.sendMessage())
    check(!apps.placeCall("no number")); check(apps.placeCall("1234")); apps.endCall(); check(apps.call == null && apps.callHistory.first().number == "1234")
    check(apps.receiveCall("555", 1000))
    check(!apps.placeCall("1234") && !apps.receiveCall("777", 1001))
    apps.tick(31_000)
    check(apps.call == null && apps.callHistory.first().outcome == "Missed" && notices.any { it.title == "Missed call" })
    check(apps.receiveCall("555", 40_000) && apps.answerCall())
    apps.endCall()
    check(apps.callHistory.first().outcome == "Incoming")
    apps.messageAttachment = apps.photos.first()
    check(apps.sendMessage())
    apps.messageSearch = "Morning light"
    val matching = apps.matchingConversations.single()
    val messageIndex = matching.messages.lastIndex
    check(matching.messages.last().attachment?.title == "Morning light" && apps.messageAttachment == null)
    apps.reactToMessage(matching.id, messageIndex, "👍")
    check(apps.matchingConversations.single().messages.last().reaction == "👍")
    apps.reactToMessage(matching.id, messageIndex, "👍")
    check(apps.matchingConversations.single().messages.last().reaction == null)
    apps.openAlarmEditor(null); apps.alarmHour = "25"; check(!apps.saveAlarmFromEditor()); apps.alarmHour = "8"; apps.alarmMinute = "45"; check(apps.saveAlarmFromEditor())
    apps.toggleStopwatch(1000); apps.tick(2500); check(apps.stopwatchMillis == 1500L)
    apps.toggleStopwatch(2600); check(apps.stopwatchMillis == 1600L)
    apps.tick(4000); check(apps.stopwatchMillis == 1600L)
    apps.toggleStopwatch(5000); apps.tick(5500); check(apps.stopwatchMillis == 2100L)
    apps.resetStopwatch(); check(apps.stopwatchMillis == 0L && !apps.stopwatchRunning)
    val timerEntry = apps.addTimer(2000); apps.startTimerEntry(timerEntry); check(timerEntry.running)
    timerEntry.endAtEpochMillis = System.currentTimeMillis() + 1000; apps.tick(); check(timerEntry.remainingMillis in 1..1000)
    timerEntry.endAtEpochMillis = System.currentTimeMillis() - 1; apps.tick(); apps.tick()
    check(notices.count { it.id == "timer-${timerEntry.id}" } == 1 && !timerEntry.running)
    check(apps.addTimer(0).durationMillis == 1000L)
    val alarmTime = LocalDateTime.of(2026, 12, 14, 7, 0)
    apps.checkAlarms(alarmTime); apps.checkAlarms(alarmTime.plusSeconds(30))
    check(notices.count { it.id == "alarm-1" } == 1)
    apps.checkAlarms(alarmTime.plusDays(1)); check(notices.count { it.id == "alarm-1" } == 2)
    apps.bedtimeDraft = "25:00"
    check(!apps.saveBedtime())
    apps.bedtimeDraft = "22:30"; apps.wakeDraft = "07:00"; check(apps.saveBedtime())
    val bedtime = LocalDateTime.of(2026, 12, 14, 22, 30)
    apps.checkAlarms(bedtime); apps.checkAlarms(bedtime.plusSeconds(5))
    check(notices.count { it.id == "bedtime" } == 1)
    val photoCount = apps.photos.size; apps.takePhoto(); check(apps.photos.size == photoCount + 1)
    apps.cameraMode = "Video"; apps.takePhoto(); check(apps.recording && apps.photos.size == photoCount + 1)
    apps.selectCameraMode("Photo")
    apps.cameraTimerSeconds = 3
    apps.cameraRatio = "1:1"
    apps.cameraZoom = 2f
    apps.cameraFront = true
    apps.pressShutter(100_000)
    apps.tick(102_999)
    check(apps.cameraCountdown == 1 && apps.photos.size == photoCount + 1)
    apps.tick(103_000); apps.tick(104_000)
    check(apps.photos.size == photoCount + 2 && apps.photos.first().let { it.zoom == 2f && it.mirrored && it.aspectRatio == 1f })
    apps.pressShutter(110_000); apps.pressShutter(111_000); apps.tick(114_000)
    check(apps.cameraCountdown == 0 && apps.photos.size == photoCount + 2)

    val goldens = mapOf("2+3*4" to 14.0, "(2+3)*4" to 20.0, "2^3^2" to 512.0, "-2^2" to -4.0,
        "2^-2" to .25, "5!" to 120.0, "0!" to 1.0, "50%*8" to 4.0, "sin(π/2)" to 1.0,
        "cos(0)" to 1.0, "sqrt(81)+log(100)" to 11.0, "ln(e)" to 1.0, "1E-3+2" to 2.001,
        "12÷4×3−1" to 8.0, "abs(-7)" to 7.0, "2(3)" to 6.0, "200+10%" to 220.0)
    goldens.forEach { (expression, expected) -> check(abs(Calculator.evaluate(expression) - expected) < 1e-8) { "Calculator: $expression" } }
    listOf("1/0", "sqrt(-1)", "5+", "unknown(2)", "171!", "", "1..2", "((2)", "2^99999").forEach {
        check(runCatching { Calculator.evaluate(it) }.isFailure) { "Invalid expression accepted: $it" }
    }
    val calculator = CalculatorState()
    listOf("2", "+", "3", "=").forEach(calculator::press); check(calculator.result == "5")
    listOf("×", "4", "=").forEach(calculator::press); check(calculator.result == "20" && calculator.history.size == 2)
    calculator.press("9"); check(calculator.expression == "9")
    println("PASS phone security, shared state, shade, tiles, notifications, settings and persistence")
    println("PASS local messages, calls, alarms, monotonic timers, camera/gallery and calculator goldens/errors")
}
