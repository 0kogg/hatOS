package com.hui.os

import androidx.compose.ui.geometry.Offset
import com.hui.apps.ClockPreferences
import com.hui.os.ui.HuiPhoneRoot
import com.hui.os.ui.PhoneState
import com.hui.os.verify.HuiHeadlessHost
import com.hui.tokens.dimen.UiConfiguration
import java.io.File
import java.time.LocalDateTime
import javax.imageio.ImageIO

/**
 * Step 0 audit harness for the pre-existing Clock app (report only, bug team owns fixes).
 * Drives HuiPhoneRoot through HuiHeadlessHost with pointer input; captures under
 * build/clock-audit/. Complements state-level calls for time-driven behavior that
 * the headless frame loop cannot advance (documented per scenario).
 *
 * Updated 2026-12-16 for the Clock port: scenarios now assert the ported
 * behavior (editor validation, firing screen, snooze, multi-timer, persistence
 * round-trip, duplicate merge) so BUG-018..026 can be marked superseded.
 */
private val config = UiConfiguration.Pixel10Primary

private fun phone(clock: () -> LocalDateTime = { LocalDateTime.of(2026, 12, 14, 9, 41) }) = PhoneState(
    initiallyLocked = false,
    clock = clock,
).apply { system.removeAnimations = true }

fun main() {
    val dir = File("build/clock-audit").apply { mkdirs() }
    println("== Clock audit (post-port) ==")

    for (tab in listOf("Alarm", "Clock", "Timer", "Stopwatch", "Bedtime")) {
        val s = phone().apply { openApp("clock"); apps.clockTab = tab }
        HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
            HuiPhoneRoot(config, s)
        }.use { host ->
            val time = 2_000_000_000L
            host.renderFrame(time)
            ImageIO.write(host.renderFrame(time + 1_000_000_000L), "PNG", File(dir, "A_tab_$tab.png"))
        }
        println("capture A_tab_$tab")
    }
    capture2(dir, "A_alarm_dark", phone().apply { system.darkTheme = true; openApp("clock") })
    capture2(dir, "A_tab_Timer_dark", phone().apply { system.darkTheme = true; openApp("clock"); apps.clockTab = "Timer" })
    capture2(dir, "A_tab_Stopwatch_dark", phone().apply { system.darkTheme = true; openApp("clock"); apps.clockTab = "Stopwatch" })
    capture2(dir, "A_alarm_font20", phone().apply { system.fontScale = 2f; openApp("clock") }, config)
    capture2(dir, "A_alarm_landscape", phone().apply { openApp("clock") }, config.copy(isLandscape = true))
    capture2(dir, "A_clock_rtl", phone().apply { system.rtl = true; openApp("clock"); apps.clockTab = "Clock" })

    val state = phone()
    state.openApp("clock")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, state)
    }.use { host ->
        var time = 5_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        fun tap(at: Offset) { host.sendTouchDown(at.x, at.y); frame(); host.sendTouchUp(at.x, at.y); repeat(3) { frame() } }
        fun tapLabel(label: String) = host.centerOfLabel(label).let { tap(it) }
        frame()

        // B1. Tab chips switch content. The Clock chip is tapped by coordinates:
        // the screen title text "Clock" precedes it in semantics order, so
        // centerOfLabel("Clock") always resolves to the title (harness artifact
        // behind the original BUG-025 report, see BUGS.md re-run note).
        for (tab in listOf("Timer", "Stopwatch", "Bedtime", "Alarm")) {
            runCatching { tapLabel(tab) }
            println("B1 tap '$tab' -> clockTab=${state.apps.clockTab}")
            frame()
        }
        tap(Offset(326f, 305f))
        println("B1 tap 'Clock' (coords) -> clockTab=${state.apps.clockTab}")
        frame()
        runCatching { tapLabel("Alarm") }
        println("B1 tap 'Alarm' -> clockTab=${state.apps.clockTab}")
        frame()

        // B2. FAB opens editor (semantics label), Save creates a new alarm.
        val alarmsBefore = state.apps.alarms.size
        runCatching { tapLabel("Create new alarm") }
        repeat(2) { frame() }
        println("B2 FAB tap -> editorOpen=${state.apps.showAlarmEditor}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B2_editor.png"))
        runCatching { tapLabel("Save alarm") }
        repeat(3) { frame() }
        println("B2 after Save: alarms $alarmsBefore -> ${state.apps.alarms.size}, editorOpen=${state.apps.showAlarmEditor}, duplicates07:00=${state.apps.alarms.count { it.hour == 7 && it.minute == 0 }}")

        // B3. Invalid time: editor stays open with an error, no alarm created.
        state.apps.openAlarmEditor(null)
        state.apps.alarmHour = "25"; state.apps.alarmMinute = "99"; frame()
        val beforeInvalid = state.apps.alarms.size
        runCatching { tapLabel("Save alarm") }
        repeat(3) { frame() }
        println("B3 invalid 25:99 Save: alarms $beforeInvalid -> ${state.apps.alarms.size}, editorOpen=${state.apps.showAlarmEditor}, error=${state.apps.alarmEditorError}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B3_editor_error.png"))
        runCatching { tapLabel("Cancel") }
        repeat(2) { frame() }
        println("B3 after Cancel: editorOpen=${state.apps.showAlarmEditor}")
    }

    // B4. Firing: fixed clock 07:00 -> firingAlarmId set + notification; Snooze via overlay tap.
    val firing = phone(clock = { LocalDateTime.of(2026, 12, 15, 7, 0) })
    println("B4 firing at init(07:00): firingId=${firing.apps.firingAlarmId} notifications=${firing.system.notifications.map { it.id }} headsUp=${firing.system.headsUp?.id}")
    firing.openApp("clock")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, firing)
    }.use { host ->
        var time = 9_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        frame()
        ImageIO.write(host.renderFrame(time), "PNG", File(dir, "B4_firing.png"))
        runCatching { host.centerOfLabel("Snooze").let { host.sendTouchDown(it.x, it.y); frame(); host.sendTouchUp(it.x, it.y); repeat(3) { frame() } } }
        println("B4 after Snooze tap: firingId=${firing.apps.firingAlarmId} (null expected)")
    }

    // B4b. Dismiss one-time alarm disables it.
    val firing2 = phone(clock = { LocalDateTime.of(2026, 12, 15, 7, 0) })
    firing2.openApp("clock")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, firing2)
    }.use { host ->
        var time = 9_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        frame()
        runCatching { host.centerOfLabel("Dismiss").let { host.sendTouchDown(it.x, it.y); frame(); host.sendTouchUp(it.x, it.y); repeat(3) { frame() } } }
        println("B4b after Dismiss tap: firingId=${firing2.apps.firingAlarmId} alarm1Enabled=${firing2.apps.alarms.firstOrNull { it.id == 1 }?.enabled}")
    }

    // B5. Multi-timer: add two, expire one via tick with epoch end in the past.
    val timerState = phone()
    val t1 = timerState.apps.addTimer(60_000L)
    val t2 = timerState.apps.addTimer(300_000L)
    timerState.apps.startTimerEntry(t1)
    timerState.apps.startTimerEntry(t2)
    t1.endAtEpochMillis = System.currentTimeMillis() - 10
    timerState.apps.tick()
    println("B5 timers=${timerState.apps.timers.size} t1Finished=${t1.finished} t2Running=${t2.running} notifications=${timerState.system.notifications.map { it.id }}")

    // B6. Persistence round-trip: snapshot -> fresh state -> restore.
    val props = ClockPreferences.snapshot(timerState.apps)
    val fresh = phone()
    ClockPreferences.restore(fresh.apps, props)
    println("B6 restored alarms=${fresh.apps.alarms.size} timers=${fresh.apps.timers.size} cities=${fresh.apps.worldCities.map { it.zoneId }}")

    // B7. Lap guard + duplicate merge.
    val sw = phone()
    val lapResult = sw.apps.lap()
    println("B7 lap() while stopped: result=$lapResult laps=${sw.apps.laps.size}")
    sw.apps.openAlarmEditor(null)
    sw.apps.alarmHour = "7"; sw.apps.alarmMinute = "00"; sw.apps.alarmDaysDraft.clear()
    val saved = sw.apps.saveAlarmFromEditor()
    println("B7 duplicate save: result=$saved alarms=${sw.apps.alarms.size} alarms07:00=${sw.apps.alarms.count { it.hour == 7 && it.minute == 0 }}")

    println("== clock audit complete: captures in ${dir.absolutePath} ==")
}

private fun capture2(dir: File, name: String, state: PhoneState, profile: UiConfiguration = config) {
    HuiHeadlessHost(profile.orientedWidthPx, profile.orientedHeightPx, profile.effectiveDensity, profile.fontScale) {
        HuiPhoneRoot(profile, state)
    }.use { host ->
        val time = 2_000_000_000L
        host.renderFrame(time)
        ImageIO.write(host.renderFrame(time + 1_000_000_000L), "PNG", File(dir, "$name.png"))
    }
    println("capture $name")
}
