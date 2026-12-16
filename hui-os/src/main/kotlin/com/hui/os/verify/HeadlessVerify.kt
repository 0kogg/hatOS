package com.hui.os.verify

import com.hui.os.ui.TokenSpecimenScreen
import com.hui.launcher.LauncherState
import com.hui.launcher.LauncherSurface
import com.hui.launcher.AppProfile
import com.hui.launcher.WidgetKind
import com.hui.launcher.ui.LauncherScreen
import com.hui.launcher.profile.LauncherProfile
import com.hui.tokens.color.HuiDynamicColorEngine
import com.hui.tokens.color.HuiThemeStyle
import com.hui.tokens.dimen.UiConfiguration
import com.hui.tokens.feedback.SystemSoundAsset
import com.hui.tokens.motion.AospInterpolators
import java.io.File
import javax.imageio.ImageIO
import androidx.compose.ui.graphics.toArgb

fun main(args: Array<String>) {
    val outDir = File(args.firstOrNull() ?: "build/verify-screens")
    outDir.mkdirs()

    // 1. Numerical & curve checks for Section A tokens
    val sampleWallpaper = IntArray(64) { i -> if (i % 3 == 0) 0xFF00796B.toInt() else 0xFF004D40.toInt() }
    val extractedSeed = HuiDynamicColorEngine.extractSeedFromPixels(sampleWallpaper)
    val lightTheme = HuiDynamicColorEngine.resolve(isDark = false, style = HuiThemeStyle.TONAL_SPOT)
    val darkTheme = HuiDynamicColorEngine.resolve(isDark = true, style = HuiThemeStyle.TONAL_SPOT)
    check(extractedSeed == 0xFF00796B.toInt()) { "Wallpaper seed extraction changed" }
    check(lightTheme.colorScheme.primary.toArgb() == 0xFF4C5E8B.toInt()) { "Default primary color changed" }
    check(AospInterpolators.Emphasized.transform(0f) == 0f && AospInterpolators.Emphasized.transform(1f) == 1f)
    println("ExtractedSeed=0x${extractedSeed.toUInt().toString(16)} DynamicSeed=0x${lightTheme.seedArgb.toUInt().toString(16)} LightPrimary=0x${lightTheme.colorScheme.primary.toArgb().toUInt().toString(16)} DarkPrimary=0x${darkTheme.colorScheme.primary.toArgb().toUInt().toString(16)}")

    val sampleTimes = listOf(0, 50, 100, 150, 200, 300)
    val emphasizedSamples = sampleTimes.joinToString { ms ->
        val t = (ms / 500f).coerceIn(0f, 1f)
        "${ms}ms=%.4f".format(AospInterpolators.Emphasized.transform(t))
    }
    println("EmphasizedInterpolator(500ms): $emphasizedSamples")

    val soundsFound = SystemSoundAsset.entries.count { it.resolveExtractedFile().exists() }
    println("SystemSoundAssets: $soundsFound/${SystemSoundAsset.entries.size} present in extracted/sounds/")

    // 2. Render reference Pixel 10 verification captures (1080x2424, 2.625f)
    fun captureProfile(name: String, config: UiConfiguration) {
        HuiHeadlessHost(
            pixelWidth = config.orientedWidthPx,
            pixelHeight = config.orientedHeightPx,
            densityScale = config.effectiveDensity,
            fontScale = config.fontScale,
        ) {
            TokenSpecimenScreen(config = config)
        }.use { host ->
            val nano = System.nanoTime()
            val img = host.renderFrame(nano)
            val dest = File(outDir, "$name.png")
            ImageIO.write(img, "PNG", dest)
            println("Captured ${dest.absolutePath} (${img.width}x${img.height})")
        }
    }

    captureProfile("A01_tokens_pixel10_light", UiConfiguration.Pixel10Primary)
    captureProfile("A02_tokens_pixel10_dark", UiConfiguration.Pixel10Primary.copy(isNightMode = true))
    captureProfile("A03_tokens_pixel10_font13", UiConfiguration.Pixel10Primary.copy(fontScale = 1.3f))

    fun captureLauncher(name: String, config: UiConfiguration, state: LauncherState = LauncherState()) {
        val profile = LauncherProfile.create(config, state.gridName)
        println("$name grid=${profile.columns}x${profile.rows} cell=${profile.workspaceX.cell}x${profile.workspaceY.cell} icon=${profile.iconSize}px")
        HuiHeadlessHost(config.orientedWidthPx, config.orientedHeightPx, config.effectiveDensity, config.fontScale) {
            LauncherScreen(config, state, animationScale = 0f)
        }.use { host ->
            val time = 1_000_000_000L
            host.renderFrame(time)
            val img = host.renderFrame(time + 1_000_000_000L)
            val dest = File(outDir, "$name.png")
            ImageIO.write(img, "PNG", dest)
            println("Captured ${dest.absolutePath} (${img.width}x${img.height})")
        }
    }
    captureLauncher("B01_home_pixel10", UiConfiguration.Pixel10Primary)
    captureLauncher("B02_all_apps_dark", UiConfiguration.Pixel10Primary.copy(isNightMode = true), LauncherState(LauncherSurface.ALL_APPS))
    captureLauncher("B03_home_font20", UiConfiguration.Pixel10Primary.copy(fontScale = 2f))
    captureLauncher("B04_home_landscape", UiConfiguration.Pixel10Primary.copy(isLandscape = true))
    captureLauncher("B05_home_rtl", UiConfiguration.Pixel10Primary.copy(isRtl = true))
    captureLauncher("B06_search_empty", UiConfiguration.Pixel10Primary, LauncherState(LauncherSurface.ALL_APPS).apply { query = "xyz" })
    captureLauncher("B07_wallpaper_style", UiConfiguration.Pixel10Primary, LauncherState(LauncherSurface.WALLPAPER))
    captureLauncher("B08_folder", UiConfiguration.Pixel10Primary, LauncherState().apply { folderOpen = true })
    captureLauncher("B09_shortcuts", UiConfiguration.Pixel10Primary, LauncherState().apply { shortcutsFor = "phone" })
    captureLauncher("B10_overview", UiConfiguration.Pixel10Primary, LauncherState().apply {
        launch("phone"); launch("messages"); show(LauncherSurface.OVERVIEW)
    })
    captureLauncher("B11_home_4x4", UiConfiguration.Pixel10Primary, LauncherState().apply { gridName = "4_by_4" })
    captureLauncher("B12_all_apps_font20", UiConfiguration.Pixel10Primary.copy(fontScale = 2f), LauncherState(LauncherSurface.ALL_APPS))
    captureLauncher("B13_widget_picker", UiConfiguration.Pixel10Primary, LauncherState(LauncherSurface.WIDGETS))
    captureLauncher("B14_home_widgets", UiConfiguration.Pixel10Primary, LauncherState().apply {
        addWidget(WidgetKind.CLOCK, 5, 5); addWidget(WidgetKind.WEATHER, 5, 5); selectedWidget = null
    })
    captureLauncher("B15_all_apps_work", UiConfiguration.Pixel10Primary, LauncherState(LauncherSurface.ALL_APPS).apply {
        selectAppProfile(AppProfile.WORK)
    })
    captureLauncher("B16_all_apps_private", UiConfiguration.Pixel10Primary, LauncherState(LauncherSurface.ALL_APPS).apply {
        selectAppProfile(AppProfile.PRIVATE); togglePrivateSpace()
    })
    // Matched reference state: personal-only device (no work profile -> pinned hides the tab strip).
    captureLauncher("B20_all_apps_light", UiConfiguration.Pixel10Primary, LauncherState(LauncherSurface.ALL_APPS).apply { hasWorkProfile = false })
    captureLauncher("B21_home_dark", UiConfiguration.Pixel10Primary.copy(isNightMode = true), LauncherState().apply { wallpaper = 2 })

    val touchState = LauncherState()
    val config = UiConfiguration.Pixel10Primary
    val profile = LauncherProfile.create(config)
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        LauncherScreen(config, touchState, animationScale = 0f)
    }.use { host ->
        var time = 10_000_000_000L
        fun frame() { time += 32_000_000L; host.renderFrame(time); time += 32_000_000L; host.renderFrame(time) }
        fun tap(x: Float, y: Float) {
            host.sendTouchDown(x, y); frame(); host.sendTouchUp(x, y); frame()
        }
        frame()
        tap(540f, profile.qsbTop + profile.qsbHeight / 2f)
        check(touchState.surface == LauncherSurface.ALL_APPS) { "QSB tap did not open drawer" }
        tap(540f, 2390f)
        check(touchState.surface == LauncherSurface.HOME) { "Navigation pill did not return home" }
        val cell = profile.cell(0, profile.rows - 1)
        tap(cell.x + cell.width / 2f, cell.y + cell.height / 2f)
        check(touchState.surface == LauncherSurface.APP && touchState.activeApp?.id == "mail") { "Home icon did not launch Mail" }
        tap(540f, 2390f)
        check(touchState.surface == LauncherSurface.HOME)
        val folder = profile.cell(0, profile.rows - 2)
        tap(folder.x + folder.width / 2f, folder.y + folder.height / 2f)
        check(touchState.folderOpen) { "Folder tap did not open folder" }
        tap(40f, 500f)
        check(!touchState.folderOpen) { "Outside tap did not dismiss folder" }
        host.sendTouchDown(540f, 1500f)
        frame()
        for (y in listOf(1400f, 1250f, 1050f, 850f)) { host.sendTouchMove(540f, y); frame() }
        host.sendTouchUp(540f, 850f); frame()
        check(touchState.surface == LauncherSurface.ALL_APPS) { "Upward workspace swipe did not open drawer" }
        touchState.launch("camera")
        touchState.show(LauncherSurface.OVERVIEW)
        frame()
        host.sendTouchDown(540f, 1300f); frame()
        for (y in listOf(1220f, 1130f, 1030f, 920f)) { host.sendTouchMove(540f, y); frame() }
        host.sendTouchUp(540f, 920f); frame()
        check(touchState.recentApps.toList() == listOf("mail")) { "Overview swipe did not close just the selected task" }
        println("PASS touch: Overview swipe closes the selected task")
        println("PASS touch: QSB -> drawer, navigation -> home, icon -> app, folder open/dismiss, swipe up -> drawer")
    }
    verifyPhoneScreens(outDir)
}
