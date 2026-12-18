/*
 * Copyright (C) 2026 The Android Open Source Project / hatOS
 *
 * Ported from AOSP Launcher3 & frameworks/libs/systemui (android17-qpr2-release)
 * Licensed under the Apache License, Version 2.0 (the "License");
 * modified for hatOS.
 */
package com.hui.launcher.tokens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Depth, blur, parallax, and state-transition tokens for Workspace/Wallpaper.
 * Sources (android17-qpr2-release):
 * - frameworks/base/core/res/res/values/config.xml: config_wallpaperMaxScale = 1.10
 * - packages/apps/Launcher3/res/values/dimens.xml: workspace_content_scale = 0.97
 * - packages/apps/Launcher3/quickstep/res/values/config.xml: max_depth_blur_radius_enhanced = 30dp
 * - packages/apps/Launcher3/src/com/android/launcher3/deviceprofile/BottomSheetProfile.kt
 * - packages/apps/Launcher3/quickstep/src/com/android/launcher3/statehandlers/DepthController.java
 * - packages/apps/Launcher3/src/com/android/launcher3/states/SpringLoadedState.java
 * - packages/apps/Launcher3/src/com/android/launcher3/states/EditModeState.kt
 * - packages/apps/Launcher3/src/com/android/launcher3/util/WallpaperOffsetInterpolator.java
 */
object LauncherDepthTokens {
    const val MAX_WALLPAPER_SCALE = 1.10f
    const val WORKSPACE_CONTENT_SCALE = 0.97f
    val bottomSheetDepth: Float =
        ((MAX_WALLPAPER_SCALE - (MAX_WALLPAPER_SCALE * WORKSPACE_CONTENT_SCALE)) / (MAX_WALLPAPER_SCALE - 1f))
            .coerceIn(0f, 1f)
    const val EDIT_MODE_DEPTH = 0.15f
    const val OVERVIEW_DEPTH = 0.7f
    val maxDepthBlurRadius = 30.dp
    const val EDIT_MODE_BACKGROUND_ALPHA = 0.2f
    const val EDIT_MODE_TRANSITION_MS = 150
    const val MIN_PARALLAX_PAGE_SPAN = 4
    const val WALLPAPER_OFFSET_ANIMATION_MS = 250

    fun wallpaperScaleForDepth(depth: Float): Float {
        val d = depth.coerceIn(0f, 1f)
        return MAX_WALLPAPER_SCALE + (1f - MAX_WALLPAPER_SCALE) * d
    }

    fun parallaxFraction(pageProgress: Float, pageCount: Int, isRtl: Boolean): Float {
        if (pageCount <= 1) return if (isRtl) 1f else 0f
        val span = max(MIN_PARALLAX_PAGE_SPAN, pageCount)
        val raw = (pageProgress / (span - 1).toFloat()).coerceIn(0f, 1f)
        return if (isRtl) 1f - raw else raw
    }
}

/**
 * PageIndicatorDots metrics and timing tokens.
 * Sources:
 * - packages/apps/Launcher3/res/values/dimens.xml:
 *   workspace_page_indicator_height=24dp, page_indicator_dot_size=6dp,
 *   page_indicator_gap_width=4dp, page_indicator_size=10dp
 * - packages/apps/Launcher3/src/com/android/launcher3/pageindicators/PageIndicatorDots.java:
 *   DOT_ALPHA=128, ANIMATION_DURATION=200, PAGINATION_FADE_IN_DURATION=83, PAGINATION_FADE_OUT_DURATION=167
 */
object PageIndicatorTokens {
    val barHeight = 24.dp
    val dotSize = 6.dp
    val gapWidth = 4.dp
    val slotSize = 10.dp
    const val INACTIVE_DOT_ALPHA = 128f / 255f
    const val ACTIVE_DOT_ALPHA = 1f
    const val ANIMATION_DURATION_MS = 200
    const val FADE_IN_DURATION_MS = 83
    const val FADE_OUT_DURATION_MS = 167
}

/**
 * App icon drop shadow & notification badge tokens.
 * Sources:
 * - frameworks/libs/systemui/iconloaderlib/src/com/android/launcher3/icons/ShadowGenerator.java
 * - frameworks/libs/systemui/iconloaderlib/src/com/android/launcher3/icons/DotRenderer.java
 * - packages/apps/Launcher3/res/values/colors.xml
 */
object AppIconTokens {
    const val SHADOW_BLUR_FACTOR = 1.68f / 48f
    const val KEY_SHADOW_DISTANCE_FACTOR = 1f / 48f
    const val KEY_SHADOW_ALPHA = 7f / 255f
    const val AMBIENT_SHADOW_ALPHA = 25f / 255f
    const val ICON_VISIBLE_AREA_FACTOR = 0.92f

    // Foreground glyph/art size as a fraction of iconSize (plate = 0.92x).
    // Measured on the API 36 reference: Camera glyph ink is 99px inside a
    // 158px plate (63%); at the previous 0.54 symbol size our ink rendered
    // ~44-50% of plate width. Preview proportions, BUG-077 stands for artwork.
    const val GLYPH_FRACTION = 0.64f
    const val ART_FRACTION = 0.72f

    const val DOT_SIZE_PERCENTAGE = 0.228f
    const val DOT_OUTLINE_WIDTH_PERCENTAGE = 0.15f
    val dotColorLight = Color(0xFF6DD58C)
    val dotColorDark = Color(0xFFC4EED0)
    val dotOutlineLight = Color(0x33000000)
    val dotOutlineDark = Color(0x44000000)

    val workspaceTextLight = Color(0xFFFFFFFF)
    val workspaceTextDark = Color(0xFF000000)

    /**
     * BUG-077 intermediate step: per-app adaptive-icon plate colors for apps whose
     * reference icons are colored-background (modal hues sampled from the API 36
     * ref36_allapps_light capture, 2026-12-16 — preview approximations, not pinned
     * constants; adaptive backgrounds are per-APK resources). Apps absent here keep
     * the light plate with a colored glyph, matching their white-background icons.
     * Classification of all 13 catalog apps completed batch 51: colored plates =
     * clock/camera/files/settings; white plates = calculator (absent from the
     * google_apis reference), calendar, contacts, mail, maps, messages, phone,
     * photos, browser. Multicolor foregrounds remain BUG-077 step 2 artwork.
     */
    val plateColors = mapOf(
        "clock" to Color(0xFF4285F4),
        "camera" to Color(0xFF4285F4),
        "files" to Color(0xFF4285F4),
        "settings" to Color(0xFF4285F4),
    )

    // BUG-077 step 2 (batch 52): original multicolor foreground hues for the
    // white-plate apps' vector artwork (hue families sampled from the API 36
    // reference captures; geometry is original, not traced from proprietary icons).
    val artRed = Color(0xFFEA4335)
    val artYellow = Color(0xFFFBBC04)
    val artGreen = Color(0xFF34A853)
    val artBlue = Color(0xFF4285F4)

    // BUG-077 step 3 (batch 87): single-hue foregrounds for phone/messages/contacts,
    // the sampled glyph blue already used as their per-app symbol tint.
    val artGlyphBlue = Color(0xFF1A73E8)
    val artIds = setOf("mail", "maps", "browser", "photos", "calendar", "phone", "messages", "contacts")
    val lightPlate = Color(0xFFF1F5FA)
}

/**
 * Procedural wallpaper style tokens live in `:hui-tokens` (shared with the keyguard,
 * batch 50); this alias keeps launcher call sites unchanged.
 */
typealias WallpaperTokens = com.hui.tokens.color.WallpaperTokens

/**
 * QSB search pill tokens.
 * Source: packages/apps/Launcher3/res/values/dimens.xml
 */
object QsbTokens {
    val widgetHeight = 63.dp
    val shadowHeight = 6.dp
    val searchIconTapSize = 48.dp
    val searchIconPaddingStart = 10.dp
    val searchIconPaddingEnd = 8.dp
}

/**
 * PopupContainerWithArrow / ArrowPopup tokens.
 * Sources:
 * - packages/apps/Launcher3/res/values/dimens.xml
 * - packages/apps/Launcher3/res/values/colors.xml
 * - packages/apps/Launcher3/src/com/android/launcher3/popup/ArrowPopup.java
 */
object PopupTokens {
    val itemWidth = 216.dp
    val itemHeight = 52.dp
    val itemGap = 2.dp
    val blurRadius = 34.dp
    val elevation = 2.dp
    val outerCornerRadius = 24.dp
    val innerCornerRadius = 4.dp
    val singleItemRadius = 100.dp
    val paddingStart = 10.dp
    val paddingEnd = 14.dp
    val verticalPadding = 4.dp
    val deepShortcutIconSize = 35.dp
    val deepShortcutTextPaddingStart = 54.dp
    val deepShortcutTextPaddingEnd = 48.dp

    val arrowWidth = 12.dp
    val arrowHeight = 10.dp
    val arrowVerticalOffset = (-1).dp
    val arrowHorizontalCenterOffset = 26.dp
    val arrowCornerRadius = 2.dp

    val systemShortcutIconSize = 20.dp
    val systemShortcutMarginStart = 16.dp
    val systemShortcutHeaderHeight = 52.dp
    val systemShortcutHeaderTouchSize = 48.dp
    val systemShortcutHeaderPaddingOuter = 16.dp
    val systemShortcutHeaderPaddingInner = 12.dp

    val shadeFirstLight = Color(0xFFF9F9F9)
    val shadeSecondLight = Color(0xFFF1F1F1)
    val shadeThirdLight = Color(0xFFE2E2E2)
    val shadeFirstDark = Color(0xFF303030)
    val shadeSecondDark = Color(0xFF262626)
    val shadeThirdDark = Color(0xFF1B1B1B)

    const val OPEN_DURATION_MS = 200
    const val CLOSE_DURATION_MS = 233
}

/**
 * Folder preview geometry & open folder popup tokens.
 * Sources:
 * - packages/apps/Launcher3/src/com/android/launcher3/folder/ClippedFolderIconLayoutRule.java
 * - packages/apps/Launcher3/src/com/android/launcher3/folder/FolderAnimationManager.java
 * - packages/apps/Launcher3/res/values/dimens.xml, colors.xml, config.xml
 */
object FolderTokens {
    const val MAX_NUM_ITEMS_IN_PREVIEW = 4
    private const val MIN_NUM_ITEMS_IN_PREVIEW = 2
    const val MIN_SCALE = 0.44f
    const val MAX_SCALE = 0.51f
    const val ITEM_RADIUS_SCALE_FACTOR_SHAPES = 1.2f
    const val RADIUS_DILATION_3_ITEMS = 0.15f
    const val RADIUS_DILATION_4_ITEMS = 0.12f

    val blurRadius = 34.dp
    val topPaddingDefault = 24.dp
    val contentPaddingHoriz = 8.dp
    val contentPaddingTop = 16.dp
    val cellXPadding = 9.dp
    val cellYPadding = 6.dp
    val footerHeightDefault = 56.dp
    val footerHorizPadding = 20.dp
    val titleMinWidth = 100.dp
    const val LABEL_TEXT_SCALE = 1.14f

    const val EXPAND_DURATION_MS = 200
    const val EXPAND_DELAY_MS = 30
    const val FOLDER_NAME_ALPHA_DURATION_MS = 32
    const val LARGE_FOLDER_FOOTER_DURATION_MS = 128

    val bgLight = Color(0xFFEFEDED)
    val bgDark = Color(0xFF1F2020)
    val textLight = Color(0xFF1F1F1F)
    val textDark = Color(0xFFE3E3E3)
    val hintTextLight = Color(0xFF444746)
    val hintTextDark = Color(0xFFC4C7C5)
    val previewLight = Color(0xFFDDE7F3)
    val previewDark = Color(0xFF1E1F20)

    fun scaleForItem(totalNumItems: Int, page: Int = 0): Float =
        if (page > 0 || totalNumItems > 3) MIN_SCALE else MAX_SCALE

    /**
     * Exact top-left offset and child size inside the circular folder preview container of size
     * [availableSpacePx] for item [index] out of [curNumItems] (matching AOSP
     * ClippedFolderIconLayoutRule.getPosition()).
     */
    fun previewItemPlacement(
        index: Int,
        curNumItems: Int,
        availableSpacePx: Float,
        isRtl: Boolean = false,
    ): Pair<Offset, Float> {
        val rawCount = curNumItems.coerceIn(1, MAX_NUM_ITEMS_IN_PREVIEW)
        val totalScale = scaleForItem(rawCount, page = 0)
        val childSize = availableSpacePx * totalScale

        // Case of 1 item uses 2-item circle angle placement (homomorphic in AOSP).
        val effectiveItems = rawCount.coerceAtLeast(MIN_NUM_ITEMS_IN_PREVIEW)
        val direction = if (isRtl) 1 else -1
        val thetaShift = when (effectiveItems) {
            3 -> PI / 2.0
            4 -> PI / 4.0
            else -> 0.0
        }
        val theta0 = (if (isRtl) 0.0 else PI) + direction * thetaShift

        val mappedIndex = if (effectiveItems == 4) {
            when (index) {
                2 -> 3
                3 -> 2
                else -> index
            }
        } else {
            index
        }

        val baseRadius = ITEM_RADIUS_SCALE_FACTOR_SHAPES * availableSpacePx / 2f
        val dilation = when (effectiveItems) {
            3 -> RADIUS_DILATION_3_ITEMS
            MAX_NUM_ITEMS_IN_PREVIEW -> RADIUS_DILATION_4_ITEMS
            else -> 0f
        }
        val radius = baseRadius * (1f + dilation)
        val theta = theta0 + mappedIndex * (2.0 * PI / effectiveItems) * direction
        val halfIcon = childSize / 2f
        val transX = availableSpacePx / 2f + (radius * cos(theta) / 2.0).toFloat() - halfIcon
        val transY = availableSpacePx / 2f + (-radius * sin(theta) / 2.0).toFloat() - halfIcon
        return Offset(transX, transY) to childSize
    }
}

/**
 * Workspace SpringLoaded / EditMode grid card tokens.
 * Sources:
 * - packages/apps/Launcher3/res/values/dimens.xml:
 *   spring_loaded_panel_border=2dp, grid_visualization_rounding_radius=16dp,
 *   dynamic_grid_spring_loaded_min_next_space_visible=48dp, spring_loaded_hotseat_top_margin=76dp
 */
object EditModeTokens {
    val panelBorderWidth = 2.dp
    val panelCornerRadius = 16.dp
    val minNextPageVisible = 48.dp
    val hotseatTopMargin = 76.dp
}

/**
 * Widget picker sheet & widget resize frame tokens.
 * Sources:
 * - packages/apps/Launcher3/res/values/dimens.xml, styles.xml
 */
object WidgetPickerTokens {
    val resizeFrameBackgroundPadding = 24.dp
    val resizeFrameTouchTargetSize = 48.dp
    val resizeFrameMargin = 23.dp
    val sheetHandleWidth = 32.dp
    val sheetHandleHeight = 4.dp
    val sheetHandleCornerRadius = 2.dp
    val sheetHandleMargin = 16.dp
    val sheetCornerRadius = 28.dp
    const val SEARCH_BAR_FONT_SIZE_SP = 20f
    const val HEADER_APP_TITLE_SIZE_SP = 16f
    const val HEADER_APP_SUBTITLE_SIZE_SP = 14f
    const val DESCRIPTION_FONT_SIZE_SP = 12f
}

/**
 * All Apps container, search pill, tabs, divider, Private Space & FastScroller tokens.
 * Sources:
 * - packages/apps/Launcher3/res/values/dimens.xml, config.xml, styles.xml
 * - packages/apps/Launcher3/res/layout/{all_apps_fast_scroller.xml, all_apps_personal_work_tabs.xml,
 *   floating_search_bar.xml, private_space_header.xml, search_container_all_apps.xml}
 */
object AllAppsTokens {
    const val OPEN_DURATION_MS = 600
    const val CLOSE_DURATION_MS = 300
    const val BOTTOM_SHEET_OPEN_DURATION_MS = 267
    const val BOTTOM_SHEET_CLOSE_DURATION_MS = 267

    // Resting sheet top inset: pinned has no static top-margin dimen (rest position is
    // animation/manager-driven via the container translation; the only fixed top metric
    // is the 36dp handle area) — preview approximation, batch 56.
    val sheetTopInset = 44.dp
    val sheetTopInsetDock = 32.dp

    val searchBarFieldHeight = 48.dp
    val searchBarBottomPadding = 16.dp
    val floatingSearchMarginHoriz = 12.dp
    val headerPillHeight = 48.dp
    val headerPillCornerRadius = 12.dp
    val tabsButtonHorizPadding = 4.dp
    val tabsMarginTop = 8.dp
    val headerBottomPadding = 14.dp
    val dividerHeight = 2.dp
    val dividerWidth = 128.dp
    val dividerMarginVertical = 8.dp
    val predictedIconVerticalPadding = 8.dp
    val emptySearchTopOffset = 40.dp

    val resultGroupRadius = 20.dp
    val resultItemRadius = 4.dp
    val resultDecoratorPadding = 2.dp

    val fastScrollWidth = 44.dp
    val fastScrollTrackMinWidth = 6.dp
    val fastScrollTrackMaxWidth = 8.dp
    val fastScrollThumbHeight = 52.dp
    val fastScrollPopupWidth = 75.dp
    val fastScrollPopupHeight = 62.dp
    val fastScrollPopupPadding = 13.dp
    val fastScrollPopupMargin = 19.dp
    const val FASTSCROLL_POPUP_TEXT_DP = 32f
    const val FASTSCROLL_LIST_LETTER_SP = 14f

    val privateSpaceHeaderHeight = 72.dp
    val privateSpaceHeaderMargin = 16.dp
    val privateSpaceLockCornerRadius = 20.dp
    val privateSpaceLockIconSize = 20.dp
    val privateSpaceButtonHeight = 40.dp
}

/**
 * Pixel At a Glance / enhanced Smartspace (home screen) tokens.
 * Sources: Pixel Launcher 17 (APKMirror com.google.android.apps.nexuslauncher,
 * research-only bundle deleted after recording — see PORTING.md):
 * `enhanced_smartspace_text_size_title` 18sp, `enhanced_smartspace_text_size_small`
 * 14sp, `enhanced_smartspace_height` 104dp, `smartspaceLetterSpacing` 0.01.
 * Top offset is reference-measured at 420dpi (date glyph top y340px vs 203px
 * at the previous 68dp offset; +52dp absorbed by the portrait top token).
 */
object SmartspaceTokens {
    const val TITLE_TEXT_SP = 18f
    const val SMALL_TEXT_SP = 14f
    const val HEIGHT_DP = 104f
    const val LETTER_SPACING_FRACTION = 0.01f
    val topPortrait = 120.dp
}

/**
 * Recents / Overview, Split Screen, Task Menu, and Bubble Bar tokens.
 * Sources (android17-qpr2-release):
 * - packages/apps/Launcher3/quickstep/res/values/dimens.xml
 * - packages/apps/Launcher3/res/values/config.xml (dismiss_task_trans_y_*)
 */
object OverviewTokens {
    val pageSpacing = 16.dp
    val taskMargin = 16.dp
    val taskCardMargin = 8.dp

    // Task card geometry measured on the API 36 reference recents capture at
    // 420dpi: card 733px wide (279dp), aspect w/h ~0.51, header app icon
    // 105px (40dp plate). Pinned quickstep task sizing is profile-driven;
    // these are the Pixel reference measurements for this profile.
    val taskCardWidth = 280.dp
    const val TASK_CARD_ASPECT = 0.51f
    val taskHeaderIconSize = 44.dp
    const val OVERVIEW_MAX_SCALE = 0.7f
    val actionsTopMargin = 24.dp
    val actionsHeight = 48.dp
    val actionsButtonSpacing = 16.dp
    val actionsButtonRadius = 28.dp
    val actionsButtonVertPadding = 10.dp
    val actionsButtonHorizPadding = 16.dp

    val clearAllOutlineRadius = 24.dp
    val emptyMessageIconSize = 60.dp
    val emptyMessageBackgroundSize = 190.dp
    const val EMPTY_MESSAGE_TEXT_SP = 14f

    val taskMenuWidth = 216.dp
    val taskMenuCornerRadius = 26.dp
    val taskMenuItemCornerRadius = 4.dp
    val taskMenuSpacing = 2.dp

    val splitDividerInnerCornerRadius = 12.dp

    const val DISMISS_TASK_DAMPING = 0.73f
    const val DISMISS_TASK_STIFFNESS = 800f
}

/**
 * Android 17 App Bubbles & Bubble Bar tokens.
 * Source: packages/apps/Launcher3/quickstep/res/values/dimens.xml (bubblebar_*, bubble_*)
 */
object BubbleTokens {
    val barSize = 72.dp
    val iconSize = 36.dp
    val iconSmallSize = 32.dp
    val iconSpacing = 6.dp
    val expandedIconSpacing = 12.dp
    val cornerRadius = 36.dp
    val expandedWindowCornerRadius = 28.dp
    val elevation = 1.dp
}

/**
 * Quickstep launch / close window transition specs.
 * Sources:
 * - packages/apps/Launcher3/quickstep/src/com/android/launcher3/QuickstepTransitionManager.java
 * - packages/apps/Launcher3/res/values/config.xml
 */
object QuickstepMotionTokens {
    const val APP_LAUNCH_DURATION_MS = 500
    const val APP_LAUNCH_ALPHA_DURATION_MS = 50
    const val APP_LAUNCH_ALPHA_DELAY_MS = 25
    const val STATUS_BAR_TRANSITION_DURATION_MS = 120
    const val NAV_FADE_IN_DURATION_MS = 266
    const val NAV_FADE_OUT_DURATION_MS = 133
    const val SWIPE_UP_SCALE_START = 0.88f
    val swipeBackWindowCornerRadius = 40.dp
}


