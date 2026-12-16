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
 * Audit harness for Camera (Step 0 pre-port; post-port scenarios verify the
 * Camera2-structured controls/settings/modes).
 * Drives HuiPhoneRoot through HuiHeadlessHost; captures under build/camera-audit/.
 */
private val config = UiConfiguration.Pixel10Primary

private fun phone() = PhoneState(
    initiallyLocked = false,
    clock = { LocalDateTime.of(2026, 12, 14, 9, 41) },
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
    val dir = File("build/camera-audit").apply { mkdirs() }
    println("== Camera Step 0 audit ==")

    capture(dir, "A_camera", phone().apply { openApp("camera") })
    capture(dir, "A_countdown", phone().apply { openApp("camera"); apps.cameraTimerSeconds = 3 })
    capture(dir, "A_recording", phone().apply { openApp("camera"); apps.selectCameraMode("Video"); apps.recording = true })
    capture(dir, "A_dark", phone().apply { system.darkTheme = true; openApp("camera") })
    capture(dir, "A_font20", phone().apply { system.fontScale = 2f; openApp("camera") }, config)
    capture(dir, "A_landscape", phone().apply { openApp("camera") }, config.copy(isLandscape = true))

    val state = phone()
    state.openApp("camera")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, state)
    }.use { host ->
        var time = 5_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        fun tap(at: Offset) { host.sendTouchDown(at.x, at.y); frame(); host.sendTouchUp(at.x, at.y); repeat(3) { frame() } }
        fun tapLabel(label: String) = host.centerOfLabel(label).let { tap(it) }
        fun probe(label: String) = runCatching { host.centerOfLabel(label) }.isSuccess
        frame()

        // B1. Shutter tap captures a photo.
        val before = state.apps.photos.size
        runCatching { tapLabel("Shutter") }
        repeat(3) { frame() }
        println("B1 after shutter tap: photos $before -> ${state.apps.photos.size} first=${state.apps.photos.firstOrNull()?.title}")

        // B2. Mode switch + video record toggle.
        runCatching { tapLabel("Video") }
        repeat(3) { frame() }
        println("B2 after Video tap: mode=${state.apps.cameraMode}")
        runCatching { tapLabel("Shutter") }
        println("B2 after shutter in Video: recording=${state.apps.recording} photos=${state.apps.photos.size}")
        runCatching { tapLabel("Shutter") }
        println("B2 after shutter again: recording=${state.apps.recording}")

        // B3. Timer countdown: arm, cancel, re-arm, tick to capture.
        state.apps.selectCameraMode("Photo")
        state.apps.cameraTimerSeconds = 3
        val now = System.nanoTime() / 1_000_000
        state.apps.pressShutter(now)
        println("B3 after press with timer: countdown=${state.apps.cameraCountdown}")
        state.apps.pressShutter(now)
        println("B3 after second press (cancel?): countdown=${state.apps.cameraCountdown}")
        val beforeTimer = state.apps.photos.size
        state.apps.pressShutter(now)
        state.apps.tick(now + 3_100L)
        println("B3 after tick past deadline: countdown=${state.apps.cameraCountdown} photos $beforeTimer -> ${state.apps.photos.size}")

        // B4. Zoom/flash/ratio/front state (set via state; chips/buttons exercised in post-port B9).
        state.apps.cameraZoom = 2f
        state.apps.cameraFlash = true
        state.apps.cameraRatio = "16:9"
        state.apps.cameraFront = true
        println("B4 state: zoom=${state.apps.cameraZoom} flash=${state.apps.cameraFlash} ratio=${state.apps.cameraRatio} front=${state.apps.cameraFront} aspect=${state.apps.cameraAspectRatio}")

        // B5. Affordance probes on the camera surface.
        state.apps.selectCameraMode("Photo")
        frame()
        for (label in listOf("Camera options", "Shutter", "HDR", "Night", "Panorama", "Settings", "Switch camera")) {
            println("B5 affordance '$label' present: ${probe(label)}")
        }

        // B6. Persistence: fresh state defaults.
        val fresh = phone()
        println("B6 fresh: mode=${fresh.apps.cameraMode} zoom=${fresh.apps.cameraZoom} flash=${fresh.apps.cameraFlash} ratio=${fresh.apps.cameraRatio} front=${fresh.apps.cameraFront} grid=${fresh.apps.cameraGrid} timer=${fresh.apps.cameraTimerSeconds}")

        // ---- Post-port scenarios ----
        // B7. Settings model round-trip (mode/zoom/flash/front/ratio/grid/timer persisted).
        state.apps.cameraZoom = 5f
        state.apps.cameraTimerSeconds = 10
        val props = com.hui.apps.CameraPreferences.snapshot(state.apps)
        val restored = phone()
        com.hui.apps.CameraPreferences.restore(restored.apps, props)
        println("B7 restored: zoom=${restored.apps.cameraZoom} timer=${restored.apps.cameraTimerSeconds} ratio=${restored.apps.cameraRatio} grid=${restored.apps.cameraGrid}")

        // B8. HDR / night toggles exist in the model and persist.
        state.apps.cameraHdr = true
        state.apps.cameraGrid = true
        val props2 = com.hui.apps.CameraPreferences.snapshot(state.apps)
        val restored2 = phone()
        com.hui.apps.CameraPreferences.restore(restored2.apps, props2)
        println("B8 hdr=${state.apps.cameraHdr} restoredHdr=${restored2.apps.cameraHdr} restoredGrid=${restored2.apps.cameraGrid} nightAvailable=${state.apps.cameraNightAvailable()}")

        // B9. UI probes on the ported surface.
        state.openApp("camera")
        frame()
        for (label in listOf("Shutter", "Switch camera", "Camera options", "Flash", "HDR")) {
            println("B9 affordance '$label' present: ${probe(label)}")
        }
        runCatching { tapLabel("Camera options") }
        repeat(3) { frame() }
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B9_options_menu.png"))
        for (label in listOf("Countdown timer", "Aspect ratio", "Grid", "HDR", "Night Sight")) {
            println("B9 options item '$label' present: ${probe(label)}")
        }

    }

    println("== camera audit complete: captures in ${dir.absolutePath} ==")
}
