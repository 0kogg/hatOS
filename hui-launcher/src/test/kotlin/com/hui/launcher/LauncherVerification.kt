package com.hui.launcher

import com.hui.launcher.profile.*
import com.hui.launcher.tokens.*
import com.hui.tokens.dimen.UiConfiguration
import kotlin.math.abs
import java.io.File
import com.hui.tokens.type.AndroidFontScaling
import com.hui.tokens.type.AndroidDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun main() {
    // Independent golden values from AOSP DeviceProfileBuilder / WorkspaceProfile / HotseatProfile (android17-qpr2-release).
    // Pixel 10 portrait: 1080x2424 @ 2.625f -> qsb_widget_height=63dp (165px) - 2*qsb_shadow_height=6dp (32px) = 133px.
    val pixel = LauncherProfile.create(UiConfiguration.Pixel10Primary)
    check(pixel.columns == 5 && pixel.rows == 5)
    check(pixel.workspaceX == CalculatedAxis(71, 71, 14, 176)) { "Unexpected horizontal fallback: ${pixel.workspaceX}" }
    check(pixel.workspacePadding == WorkspacePaddingPx(43, 0, 43, 424) && pixel.cellLayoutPadding == WorkspacePaddingPx(28, 19, 28, 28)) {
        "Unexpected insetPadding split: ${pixel.workspacePadding} / ${pixel.cellLayoutPadding}"
    }
    check(pixel.cellWidthPx == 176 && pixel.cellHeightPx == 330) { "Unexpected cellSize: ${pixel.cellWidthPx}x${pixel.cellHeightPx}" }
    check(pixel.iconSize == 150 && pixel.qsbHeight == 133) { "Unexpected icon/qsb: ${pixel.iconSize}/${pixel.qsbHeight}" }
    check(pixel.hotseatHeight == 409 && pixel.qsbTop == 2207 && pixel.qsbWidth == 898 && pixel.qsbLeft == 91) { "Hotseat/QSB placement: $pixel" }
    check(pixel.hotseatMetrics.borderSpacePx == 40 && pixel.hotseatMetrics.cellHeightPx == 169) { "Hotseat borderSpace/cell: ${pixel.hotseatMetrics}" }
    check(pixel.widgetPaddingX == 2 && pixel.widgetPaddingY == 0) { "Unexpected widgetPadding: ${pixel.widgetPaddingX}x${pixel.widgetPaddingY}" }
    check(pixel.allAppsMetrics.iconSizePx == 150 && pixel.folderMetrics.childIconSizePx == 150 && pixel.folderMetrics.folderIconSizePx == 138) {
        "Unexpected AllApps/Folder metrics: ${pixel.allAppsMetrics} / ${pixel.folderMetrics}"
    }
    val landscape = LauncherProfile.create(UiConfiguration.Pixel10Primary.copy(isLandscape = true))
    val seascape = LauncherProfile.create(UiConfiguration.Pixel10Primary.copy(isLandscape = true), isSeascape = true)
    check(landscape.isVerticalDock && landscape.workspacePadding.right > landscape.workspacePadding.left) { "Landscape hotseat margin expected on right" }
    check(seascape.isSeascape && seascape.workspacePadding.left > seascape.workspacePadding.right && seascape.hotseatLeft == seascape.insets.left) {
        "Seascape hotseat margin expected on left"
    }
    check(landscape.allAppsMetrics.iconDrawablePaddingPx >= 0 && landscape.cellLayoutPadding.top >= 0)
    check(abs(AndroidFontScaling.spToDp(12f, 1.3f) - 15.6f) < .0001f)
    check(AndroidFontScaling.spToDp(30f, 2f) == 38f && AndroidFontScaling.spToDp(100f, 2f) == 100f)
    check(abs(AndroidFontScaling.spToDp(14f, 1.4f) - 20.4f) < .0001f)
    for (scale in listOf(.85f, 1f, 1.04f, 1.05f, 1.1f, 1.3f, 1.4f, 1.5f, 1.8f, 2f, 2.5f)) {
        for (sp in listOf(-50f, -1f, 0f, 8f, 12f, 14f, 24f, 30f, 80f, 100f, 200f)) {
            check(abs(AndroidFontScaling.dpToSp(AndroidFontScaling.spToDp(sp, scale), scale) - sp) < .001f)
        }
    }
    with(AndroidDensity(2f, 2f)) { check(30.sp.toDp() == 38.dp); check(38.dp.toSp() == 30.sp); check(30.sp.toPx() == 76f) }
    val content = CellContentDimensions(60, 8, 16, 2)
    content.fit(50, IconSizeSteps(listOf(32, 40, 48, 60), 8)) { it }
    check(content.lines == 1 && content.icon == 32 && content.label == 14 && content.padding == 0)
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
        val totalW = profile.workspacePadding.left + profile.workspacePadding.right +
            profile.cellLayoutPadding.left + profile.cellLayoutPadding.right +
            profile.cellWidthPx * profile.columns + profile.workspaceX.gutter * (profile.columns - 1)
        val availW = profile.width - profile.insets.left - profile.insets.right
        check(abs(totalW - availW) <= profile.columns) { "Width budget mismatch on ${config.deviceName}: $totalW vs $availW" }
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
    state.clearRecents()
    state.launch("messages"); state.launch("phone"); state.launch("clock"); state.quickSwitch(1)
    check(state.activeApp?.id == "phone")
    state.quickSwitch(1)
    check(state.activeApp?.id == "messages")
    state.quickSwitch(-1)
    check(state.activeApp?.id == "phone")
    state.clearRecents()
    check(state.activeApp == null && state.recentApps.isEmpty() && state.surface == LauncherSurface.HOME)
    state.show(LauncherSurface.ALL_APPS)
    state.selectAppProfile(AppProfile.WORK)
    check(state.filteredApps.map { it.id } == listOf("calendar", "contacts", "files", "mail"))
    state.query = "calendar"
    state.selectAppProfile(AppProfile.PRIVATE)
    check(state.query.isEmpty() && state.filteredApps.isEmpty())
    state.togglePrivateSpace()
    check(state.filteredApps.map { it.id } == listOf("files", "photos"))
    state.home()
    check(!state.privateSpaceOpen)
    check(runCatching { LauncherProfile.create(UiConfiguration.Pixel10Primary, "unsupported") }.isFailure)
    check(runCatching { pixel.cell(5, 0) }.isFailure)
    val widgets = LauncherState()
    check(widgets.addWidget(WidgetKind.CLOCK, 5, 5))
    check(widgets.addWidget(WidgetKind.WEATHER, 5, 5))
    val firstWidget = widgets.widgets[0]; val secondWidget = widgets.widgets[1]
    check(!widgets.moveWidget(firstWidget.id, 1, 1, 5, 5))
    check(!widgets.resizeWidget(firstWidget.id, 3, 1, 5, 5))
    check(widgets.moveWidget(secondWidget.id, 2, 2, 5, 5))
    check(widgets.resizeWidget(firstWidget.id, 3, 1, 5, 5))
    check(!widgets.addWidget(WidgetKind.CALENDAR, 5, 5))
    check(!widgets.moveWidget(firstWidget.id, -1, 1, 5, 5))
    check(!widgets.resizeWidget(firstWidget.id, 1, 1, 5, 5))
    state.widgets.addAll(widgets.widgets)
    val storeFile = File("build/verification/launcher-test.properties")
    state.themedIcons = true; state.gridName = "4_by_4"; state.folderName = "Tiện ích"; state.wallpaper = 1
    val preferences = LauncherPreferences.from(state)
    LauncherPreferencesStore.save(storeFile, preferences)
    check(LauncherPreferences.from(LauncherPreferencesStore.load(storeFile)) == preferences)
    check(!File(storeFile.absolutePath + ".tmp").exists())

    // Section B2 token & state checks (android17-qpr2-release)
    check(abs(AppIconTokens.DOT_SIZE_PERCENTAGE - 0.228f) < 0.0001f)
    check(abs(LauncherDepthTokens.wallpaperScaleForDepth(0f) - 1.10f) < 0.0001f)
    check(abs(LauncherDepthTokens.wallpaperScaleForDepth(1f) - 1.00f) < 0.0001f)
    check(abs(LauncherDepthTokens.parallaxFraction(1f, 2, isRtl = false) - 1f / 3f) < 0.0001f)
    check(abs(LauncherDepthTokens.parallaxFraction(1f, 2, isRtl = true) - 2f / 3f) < 0.0001f)
    val (pos0, sz0) = FolderTokens.previewItemPlacement(0, 4, 100f)
    val (pos1, _) = FolderTokens.previewItemPlacement(1, 4, 100f)
    val (pos2, _) = FolderTokens.previewItemPlacement(2, 4, 100f)
    val (pos3, _) = FolderTokens.previewItemPlacement(3, 4, 100f)
    check(abs(sz0 - 44f) < 0.01f) { "Unexpected 4-item folder mini-icon size: $sz0" }
    check(pos0.x < pos1.x && pos0.y < pos2.y && pos2.x < pos3.x && pos1.y < pos3.y) {
        "4-item ClippedFolderIconLayoutRule reading order failed: $pos0 $pos1 $pos2 $pos3"
    }
    state.moveAppToPage("mail", 1, 0)
    check("mail" !in state.pinnedApps && state.pageTwoApps.first() == "mail")
    state.moveAppToPage("mail", 0, 0)
    check(state.pinnedApps.first() == "mail" && "mail" !in state.pageTwoApps)
    // Section B2.11 & B3 token checks
    check(WidgetPickerTokens.sheetHandleWidth == 32.dp && WidgetPickerTokens.sheetHandleHeight == 4.dp)
    check(AllAppsTokens.OPEN_DURATION_MS == 600 && AllAppsTokens.CLOSE_DURATION_MS == 300)
    check(AllAppsTokens.headerPillHeight == 48.dp && AllAppsTokens.privateSpaceHeaderHeight == 72.dp)
    check(AllAppsTokens.fastScrollPopupWidth == 75.dp && AllAppsTokens.fastScrollPopupHeight == 62.dp)
    // Section B4, B5, B6 token & bubble checks
    check(OverviewTokens.actionsHeight == 48.dp && OverviewTokens.splitDividerInnerCornerRadius == 12.dp)
    check(BubbleTokens.barSize == 72.dp && BubbleTokens.iconSize == 36.dp)
    check(QuickstepMotionTokens.APP_LAUNCH_DURATION_MS == 500 && QuickstepMotionTokens.NAV_FADE_IN_DURATION_MS == 266)
    state.toggleBubble("messages")
    check("messages" in state.bubbledApps && state.expandedBubbleApp == "messages")
    state.collapseBubble()
    check(state.expandedBubbleApp == null && "messages" in state.bubbledApps)
    state.removeBubble("messages")
    check(state.bubbledApps.isEmpty())
    println("Launcher profile and navigation verification passed")
}
