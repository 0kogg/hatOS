package com.hui.render

import androidx.compose.runtime.snapshots.Snapshot
import com.hui.state.HuiOsState
import com.hui.state.OsSurface
import com.hui.theme.ColdStartFontManager
import com.hui.ui.HuiPhoneScreen
import java.io.File
import javax.imageio.ImageIO

fun main(args: Array<String>) {
    val outDir = File(args.firstOrNull() ?: "build/verify-screens")
    outDir.mkdirs()

    ColdStartFontManager.initialize()
    println("FontStatus=${ColdStartFontManager.fontStatus} ready=${ColdStartFontManager.fontsReady}")

    val state = HuiOsState()
    HuiHeadlessHost(pixelWidth = 720, pixelHeight = 1520, densityScale = 2f) {
        HuiPhoneScreen(state = state)
    }.use { host ->
        var nano = System.nanoTime()
        host.renderFrame(nano)

        fun capture(name: String, setup: () -> Unit) {
            Snapshot.withMutableSnapshot { setup() }
            Snapshot.sendApplyNotifications()
            repeat(45) {
                nano += 16_666_667L
                host.renderFrame(nano)
            }
            nano += 16_666_667L
            val img = host.renderFrame(nano)
            val dest = File(outDir, "$name.png")
            ImageIO.write(img, "PNG", dest)
            println("Captured ${dest.absolutePath} (${img.width}x${img.height})")
        }

        capture("01_lockscreen") {
            state.surface = OsSurface.LOCK
            state.closeShade()
        }
        capture("02_launcher") {
            state.unlockToHome()
        }
        capture("03_all_apps_az") {
            state.unlockToHome()
            state.surface = OsSurface.DRAWER
        }
        capture("04_settings") {
            state.openApp("settings")
        }
        capture("05_quicksettings_infinite") {
            state.openShade()
            state.qsEditMode = false
        }
        capture("06_qs_edit_mode") {
            state.openShade()
            state.qsEditMode = true
        }
        capture("07_camera_agc96") {
            state.openApp("camera")
            state.gcamProMode = true
        }
        capture("08_calculator_scientific") {
            state.openApp("calculator")
            state.calcSciOpen = true
        }
        capture("09_dialer") {
            state.openApp("dialer")
            state.dialpadSheetOpen = true
        }
        capture("10_easter_egg") {
            state.easterEggOpen = true
        }

        // Verify PointerEventPass.Initial continuous gestures end-to-end via HuiHeadlessHost
        Snapshot.withMutableSnapshot {
            state.easterEggOpen = false
            state.openApp("settings")
            state.settingsSubPage = "network"
        }
        Snapshot.sendApplyNotifications()
        repeat(10) { nano += 16_666_667L; host.renderFrame(nano) }

        // 1. Edge-back gesture from left bezel (x = 12px -> 180px at 2x density)
        host.sendTouchDown(12f, 700f)
        host.sendTouchMove(90f, 700f)
        host.sendTouchMove(180f, 700f)
        host.sendTouchUp(180f, 700f)
        repeat(5) { nano += 16_666_667L; host.renderFrame(nano) }
        println("Gesture EdgeBack -> settingsSubPage=${state.settingsSubPage} (expected null)")

        // 2. Bottom pill swipe-up gesture -> Go Home (y = 1495px -> 1380px)
        host.sendTouchDown(360f, 1495f)
        host.sendTouchMove(360f, 1430f)
        host.sendTouchMove(360f, 1380f)
        host.sendTouchUp(360f, 1380f)
        repeat(5) { nano += 16_666_667L; host.renderFrame(nano) }
        println("Gesture SwipeUpHome -> surface=${state.surface} (expected HOME)")

        // 3. Continuous Top bezel pull-down gesture -> Quick Settings (y = 16px -> 500px)
        host.sendTouchDown(360f, 16f)
        host.sendTouchMove(360f, 120f)
        host.sendTouchMove(360f, 300f)
        val midFrac = state.shadeDragProgress
        host.sendTouchMove(360f, 500f)
        host.sendTouchUp(360f, 500f)
        repeat(5) { nano += 16_666_667L; host.renderFrame(nano) }
        println("Gesture ContinuousShadePull -> midFrac=$midFrac shadeExpanded=${state.shadeExpanded} (expected >0f, true)")
    }
}
