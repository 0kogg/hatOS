package com.hui.launcher

import com.hui.launcher.profile.*
import com.hui.tokens.dimen.UiConfiguration
import kotlin.math.abs
import java.io.File

fun main() {
    // Independent golden values from the fallback XML and Android integer rounding.
    val pixel = LauncherProfile.create(UiConfiguration.Pixel10Primary)
    check(pixel.columns == 5 && pixel.rows == 5)
    check(pixel.workspaceX == CalculatedAxis(71, 71, 14, 176)) { "Unexpected horizontal fallback: ${pixel.workspaceX}" }
    check(pixel.iconSize == 137 && pixel.qsbHeight == 134)
    check(pixel.hotseatHeight == 397 && pixel.qsbTop == 2206) { "Hotseat/QSB placement: $pixel" }
    val axis = AxisSpec(SizeSpec(ofAvailableSpace = .1f), SizeSpec(ofAvailableSpace = .1f),
        SizeSpec(fixedSize = 10f), SizeSpec(ofRemainderSpace = 1f)).calculate(1000, 4)
    check(axis == CalculatedAxis(100, 100, 10, 193))
    val matched = AxisSpec(SizeSpec(ofRemainderSpace = .5f), SizeSpec(ofRemainderSpace = .5f),
        SizeSpec(matchWorkspace = true), SizeSpec(matchWorkspace = true)).calculate(1100, 4, axis)
    check(matched == CalculatedAxis(149, 149, 10, 193))
    val single = AxisSpec(SizeSpec(), SizeSpec(), SizeSpec(), SizeSpec(ofRemainderSpace = 1f)).calculate(101, 1)
    check(single.cell == 101)

    val configs = listOf(
        UiConfiguration.Pixel10Primary, UiConfiguration.Pixel10ProXl,
        UiConfiguration.Pixel10Primary.copy(isLandscape = true),
        UiConfiguration.Pixel10Primary.copy(fontScale = 1.3f),
        UiConfiguration.Pixel10Primary.copy(fontScale = 2f),
        UiConfiguration.Pixel10Primary.copy(displayScale = 1.25f),
        UiConfiguration.Pixel10Primary.copy(isRtl = true),
        UiConfiguration.Pixel10Primary.copy(gestureNav = false),
        UiConfiguration(widthPx = 720, heightPx = 1280, density = 2f),
    )
    for (config in configs) for (grid in listOf(null, "4_by_4", "5_by_5")) {
        val profile = LauncherProfile.create(config, grid)
        check(profile.iconSize > 0 && profile.workspaceX.cell > 0 && profile.workspaceY.cell > 0)
        val workspaceWidth = profile.width - if (profile.isVerticalDock) profile.hotseatWidth else 0
        check(abs(profile.workspaceX.used(profile.columns) - workspaceWidth) <= profile.columns)
        if (!profile.isVerticalDock) {
            check(profile.hotseatTop + profile.iconSize < profile.qsbTop)
            check(profile.qsbTop + profile.qsbHeight <= profile.height - profile.insets.bottom)
        }
        for (row in 0 until profile.rows) for (col in 0 until profile.columns) {
            val rect = profile.cell(col, row)
            check(rect.x >= 0 && rect.y >= 0 && rect.x + rect.width <= profile.width + profile.columns)
            check(rect.y + rect.height <= (if (profile.isVerticalDock) profile.height - profile.insets.bottom else profile.hotseatTop) + profile.rows)
            check(profile.cell(profile.columns - 1 - col, row, rtl = true) == rect)
        }
        println("PASS ${config.deviceName} ${profile.width}x${profile.height} font=${config.fontScale} display=${config.displayScale} grid=${profile.columns}x${profile.rows}")
    }
    val state = LauncherState()
    state.show(LauncherSurface.ALL_APPS)
    state.query = "  phO  "
    check(state.filteredApps.map { it.id } == listOf("phone", "photos"))
    state.back()
    check(state.query.isEmpty() && state.surface == LauncherSurface.ALL_APPS)
    state.launch("phone"); state.launch("messages"); state.launch("phone")
    check(state.recentApps.toList() == listOf("phone", "messages"))
    state.show(LauncherSurface.OVERVIEW)
    state.removeRecent("phone")
    check(state.recentApps.toList() == listOf("messages") && state.activeApp == null)
    state.pin("clock"); state.pin("clock")
    check(state.pinnedApps.count { it == "clock" } == 1 && state.surface == LauncherSurface.HOME)
    state.folderOpen = true; state.back(); check(!state.folderOpen)
    state.shortcutsFor = "phone"; state.back(); check(state.shortcutsFor == null)
    check(runCatching { LauncherProfile.create(UiConfiguration.Pixel10Primary, "unsupported") }.isFailure)
    check(runCatching { pixel.cell(5, 0) }.isFailure)
    val storeFile = File("build/verification/launcher-test.properties")
    state.themedIcons = true; state.gridName = "4_by_4"; state.folderName = "Tiện ích"; state.wallpaper = 1
    val preferences = LauncherPreferences.from(state)
    LauncherPreferencesStore.save(storeFile, preferences)
    check(LauncherPreferences.from(LauncherPreferencesStore.load(storeFile)) == preferences)
    check(!File(storeFile.absolutePath + ".tmp").exists())
    println("Launcher profile and navigation verification passed")
}
