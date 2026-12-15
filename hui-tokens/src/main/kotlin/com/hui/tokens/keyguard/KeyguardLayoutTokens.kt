package com.hui.tokens.keyguard

/**
 * Keyguard layout dimens, resolved at the Pixel 10 reference configuration.
 *
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 * `packages/SystemUI/res/values/dimens.xml` (resource names in the trailing comments).
 */
object KeyguardLayoutTokens {
    const val AFFORDANCE_SIZE_DP = 48f                 // keyguard_affordance_fixed_width / _height
    const val AFFORDANCE_RADIUS_DP = 24f               // keyguard_affordance_fixed_radius
    const val AFFORDANCE_PADDING_DP = 12f              // keyguard_affordance_fixed_padding
    const val AFFORDANCE_HORIZONTAL_OFFSET_DP = 16f    // keyguard_affordance_horizontal_offset
    const val AFFORDANCE_VERTICAL_OFFSET_DP = 32f      // keyguard_affordance_vertical_offset
    const val AFFORDANCE_SHAKE_AMPLITUDE_DP = 8f       // keyguard_affordance_shake_amplitude
    const val AFFORDANCE_MIN_BACKGROUND_RADIUS_DP = 30f // keyguard_affordance_min_background_radius
    const val INDICATION_AREA_PADDING_DP = 82f         // keyguard_indication_area_padding
    const val INDICATION_MARGIN_BOTTOM_DP = 32f        // keyguard_indication_margin_bottom
    const val INDICATION_TEXT_PADDING_DP = 16f         // keyguard_indication_text_padding
    const val INDICATION_TEXT_MIN_HEIGHT_DP = 48f      // keyguard_indication_text_min_height
    const val INDICATION_Y_TRANSLATION_DP = 40f        // keyguard_indication_y_translation
    const val MIN_SWIPE_AMOUNT_DP = 110f               // keyguard_min_swipe_amount (camera/phone side swipe)
    const val CLOCK_TOP_MARGIN_DP = 18f                // keyguard_clock_top_margin
    const val CLOCK_SWITCH_Y_SHIFT_DP = 14f            // keyguard_clock_switch_y_shift
    const val STATUS_VIEW_BOTTOM_MARGIN_DP = 20f       // keyguard_status_view_bottom_margin
    const val NOTIFICATION_SHELF_HEIGHT_DP = 48f       // notification_shelf_height
    const val NOTIFICATION_SCRIM_CORNER_RADIUS_DP = 32f // notification_scrim_corner_radius
    const val SECURITY_CONTAINER_PADDING_TOP_DP = 20f  // keyguard_security_container_padding_top
    const val TRANSLATE_DISTANCE_ON_SWIPE_UP_DP = -180f // keyguard_translate_distance_on_swipe_up
    const val ENTER_FROM_TOP_TRANSLATION_Y_DP = -100f  // keyguard_enter_from_top_translation_y
    const val NOTIFICATION_SIDE_PADDING_DP = 16f       // notification_side_paddings_single
    const val NOTIFICATION_PANEL_MARGIN_HORIZONTAL_DP = 0f // notification_panel_margin_horizontal
    // Lockscreen long-press settings popup: res/layout/keyguard_settings_popup_menu.xml, res/values/dimens.xml, core text_size_small_material @ 008444ab
    const val SETTINGS_MENU_MIN_HEIGHT_DP = 48f        // keyguard_affordance_fixed_height
    const val SETTINGS_MENU_RADIUS_DP = 24f            // keyguard_affordance_fixed_radius
    const val SETTINGS_MENU_PADDING_DP = 12f           // keyguard_settings_popup_menu_padding
    const val SETTINGS_MENU_ICON_DP = 24f              // keyguard_settings_popup_menu_icon_width/height
    const val SETTINGS_MENU_ICON_END_MARGIN_DP = 8f    // keyguard_settings_popup_menu_icon_end_margin
    const val SETTINGS_MENU_TEXT_SIZE_SP = 14f         // android:dimen/text_size_small_material (KeyguardSettingsMenuViewModel.textSize)
    const val SETTINGS_MENU_AUTO_HIDE_MS = 5000L       // KeyguardTouchHandlingInteractor.DEFAULT_POPUP_AUTO_HIDE_TIMEOUT_MS
    const val SETTINGS_MENU_TEXT = "Customize lock screen" // string/lock_screen_settings
    const val SETTINGS_MENU_ICON = "palette"           // drawable/ic_palette
    const val SHORTCUTS_BLUR_RADIUS_DP = 15f           // keyguard_shortcuts_blur_radius: AOSP 34dp, Pixel (Google System UI 17) 15dp
}
