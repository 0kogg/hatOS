package com.hui.os

import androidx.compose.ui.geometry.Offset
import com.hui.os.ui.HuiPhoneRoot
import com.hui.os.ui.PhoneState
import com.hui.os.verify.HuiHeadlessHost
import com.hui.tokens.dimen.UiConfiguration
import java.io.File
import java.time.LocalDateTime
import javax.imageio.ImageIO

/**
 * Step 0 audit harness for the pre-existing Phone/Dialer (report only, bug team owns fixes).
 * Drives HuiPhoneRoot through HuiHeadlessHost with real keypad input; captures under
 * build/phone-audit/. Re-run after the port to mark BUG-035.. superseded.
 */
private val config = UiConfiguration.Pixel10Primary

private fun phone(clock: () -> LocalDateTime = { LocalDateTime.of(2026, 12, 14, 9, 41) }) = PhoneState(
    initiallyLocked = false,
    clock = clock,
).apply { system.removeAnimations = true }

private fun capture(dir: File, name: String, state: PhoneState, profile: UiConfiguration = config) {
    HuiHeadlessHost(profile.orientedWidthPx, profile.orientedHeightPx, profile.effectiveDensity, profile.fontScale) {
        HuiPhoneRoot(profile, state)
    }.use { host ->
        val time = 2_000_000_000L
        host.renderFrame(time)
        ImageIO.write(host.renderFrame(time + 1_000_000_000L), "PNG", File(dir, "$name.png"))
    }
    println("capture $name")
}

fun main() {
    val dir = File("build/phone-audit").apply { mkdirs() }
    println("== Phone Step 0 audit ==")

    capture(dir, "A_keypad", phone().apply { openApp("phone") })
    capture(dir, "A_favorites", phone().apply { openApp("phone"); apps.phoneTab = "Favorites" })
    capture(dir, "A_recents_empty", phone().apply { openApp("phone"); apps.phoneTab = "Recents" })
    capture(dir, "A_dark_keypad", phone().apply { system.darkTheme = true; openApp("phone") })
    capture(dir, "A_font20", phone().apply { system.fontScale = 2f; openApp("phone") }, config)
    capture(dir, "A_landscape", phone().apply { openApp("phone") }, config.copy(isLandscape = true))

    val state = phone()
    state.openApp("phone")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, state)
    }.use { host ->
        var time = 5_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        fun tap(at: Offset) { host.sendTouchDown(at.x, at.y); frame(); host.sendTouchUp(at.x, at.y); repeat(3) { frame() } }
        fun tapLabel(label: String) = host.centerOfLabel(label).let { tap(it) }
        frame()

        // B1. Long-press 0 inserts '+', then type digits via real keypad taps.
        runCatching {
            val zero = host.centerOfLabel("0")
            host.sendTouchDown(zero.x, zero.y)
            repeat(40) { frame() }
            host.sendTouchUp(zero.x, zero.y)
            repeat(3) { frame() }
        }
        println("B1 after long-press 0: dialed='${state.apps.dialedNumber}'")
        runCatching { tapLabel("Delete") }
        for (d in listOf("5", "5", "5", "0", "1", "0", "1")) {
            runCatching { tapLabel(d) }
        }
        repeat(3) { frame() }
        println("B1 after typing 5550101: dialed='${state.apps.dialedNumber}' formatted='${state.apps.formatDialedNumber()}' suggestions=${state.apps.smartDialSuggestions().map { it.name }}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B1_keypad_typed.png"))

        // B2. Place call -> auto-connects after the dialing delay via tick().
        val callPlaced = state.apps.placeCall()
        println("B2 placeCall() from dialed: $callPlaced call=${state.apps.call}")
        repeat(3) { frame() }
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B2_outgoing.png"))
        // B3. Auto-connect via tick past connectAt, backdate connectedAt 65s, end -> duration recorded.
        val active = state.apps.call
        if (active != null) {
            state.apps.tick(active.connectAtNanos + 2_000_000_000L)
        }
        println("B3 after tick past connectAt: connected=${state.apps.call?.connected} elapsedMs=${state.apps.callElapsedMillis}")
        state.apps.call = state.apps.call?.copy(connectedAtNanos = System.nanoTime() - 65_000_000_000L)
        state.apps.endCall()
        println("B3 after end: history=${state.apps.callHistory} firstDuration=${state.apps.callHistory.firstOrNull()?.durationSeconds}")
        // B4. Second call to same number (grouping probe) + incoming missed via tick timeout.
        state.apps.placeCall()
        state.apps.endCall()
        state.apps.endCall() // no-op guard print
        val recv = state.apps.receiveCall("+1 555 0102", now = 100_000L)
        state.apps.tick(100_000L + 31_000L)
        println("B4 receiveCall=$recv after timeout tick: call=${state.apps.call} history=${state.apps.callHistory.map { it.label + ":" + it.outcome }}")
        println("B4 notifications=${state.system.notifications.filter { it.appId == "phone" }.map { it.id }}")
        println("B4 grouped=${state.apps.groupedCallLog().map { it.first.number + "x" + it.second.size }}")
        // B5. Empty-number placeCall + plus handling.
        val emptyResult = state.apps.placeCall("")
        state.apps.dialedNumber = "12"
        println("B5 placeCall(empty)=$emptyResult; dialed='12' then '+' button appends mid-number (state-level check): dialedNow='${state.apps.dialedNumber}'")
        // B6. Recents tab render + tap row behavior (redial).
        state.apps.phoneTab = "Recents"; frame()
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B6_recents.png"))
        println("B6 recents tab entries=${state.apps.callHistory.size} phoneTab=${state.apps.phoneTab}")
        // B7. Persistence round-trip via CallLogPreferences.
        val props = com.hui.apps.CallLogPreferences.snapshot(state.apps)
        val fresh = phone()
        com.hui.apps.CallLogPreferences.restore(fresh.apps, props)
        println("B7 restored callHistory=${fresh.apps.callHistory.size} first=${fresh.apps.callHistory.firstOrNull()}")
        // B8. Incoming while locked.
        val locked = PhoneState(initiallyLocked = true, clock = { LocalDateTime.of(2026, 12, 14, 9, 41) })
            .apply { system.removeAnimations = true }
        locked.apps.receiveCall("+1 555 0101")
        capture(dir, "B8_incoming_locked", locked)
        println("B8 locked incoming: call=${locked.apps.call} locked=${locked.system.locked}")
    }

    println("== phone audit complete: captures in ${dir.absolutePath} ==")
}
