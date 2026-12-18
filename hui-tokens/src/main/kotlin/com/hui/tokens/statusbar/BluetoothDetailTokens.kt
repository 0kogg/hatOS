package com.hui.tokens.statusbar

/**
 * Bluetooth Quick Settings detail dialog geometry.
 *
 * Source (frameworks/base @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451):
 *  - `packages/SystemUI/src/com/android/systemui/bluetooth/qsdialog/BluetoothTileDialogDelegate.kt` (hosts `R.layout.bluetooth_tile_dialog`)
 *  - `packages/SystemUI/res/layout/bluetooth_tile_dialog.xml`
 *  - `packages/SystemUI/res/values/dimens.xml` (`bluetooth_dialog_layout_margin`, `bluetooth_dialog_scroll_view_min_height`,
 *    `dialog_bottom_padding`, `dialog_side_padding`, `tile_details_button_tappable_height`, `settingslib_switch_track_width`)
 *  - Official Google System UI 17 APK dimen values match these (PORTING.md "Google System UI 17"; the APK is a June 2026 build, not QPR2).
 */
object BluetoothDetailTokens {
    const val TITLE_SIZE_SP = 24f            // bluetooth_tile_dialog_title textSize 24sp
    const val TITLE_PADDING_TOP_DP = 24f     // bluetooth_tile_dialog_title paddingTop 24dp
    const val SUBTITLE_SIZE_SP = 14f         // bluetooth_tile_dialog_subtitle textSize 14sp
    const val SUBTITLE_PADDING_START_DP = 36f // paddingStart 36dp
    const val SUBTITLE_PADDING_END_DP = 15f   // paddingEnd 15dp
    const val PROGRESS_WIDTH_DP = 152f       // bluetooth_tile_dialog_progress_animation width 152dp
    const val PROGRESS_HEIGHT_DP = 4f        // height 4dp
    const val PROGRESS_TOP_MARGIN_DP = 16f   // marginTop 16dp below the subtitle
    const val SCROLL_TOP_MARGIN_DP = 21f     // scroll_view marginTop 21dp below the progress
    const val SCROLL_MIN_HEIGHT_DP = 145f    // bluetooth_dialog_scroll_view_min_height
    const val LAYOUT_MARGIN_DP = 16f         // bluetooth_dialog_layout_margin
    const val TOGGLE_ROW_HEIGHT_DP = 68f     // bluetooth_toggle_title / bluetooth_toggle height 68dp
    const val TOGGLE_TEXT_SIZE_SP = 16f      // bluetooth_toggle_title textSize 16sp
    const val TOGGLE_TEXT_PADDING_START_DP = 36f
    const val TOGGLE_TEXT_PADDING_END_DP = 15f
    const val TOGGLE_SWITCH_PADDING_END_DP = 40f // bluetooth_toggle paddingEnd 40dp
    const val SWITCH_TRACK_WIDTH_DP = 52f    // settingslib_switch_track_width
    const val DEVICE_ROW_HEIGHT_DP = 64f     // see_all_button / pair_new_device_button height 64dp
    const val DEVICE_ROW_PADDING_START_DP = 26f // paddingStart 26dp
    const val DEVICE_ROW_TEXT_SIZE_SP = 14f  // textSize 14sp
    const val DONE_MARGIN_TOP_DP = 9f        // done_button marginTop 9dp
    const val DIALOG_SIDE_PADDING_DP = 24f   // dialog_side_padding
    const val DIALOG_BOTTOM_PADDING_DP = 18f // dialog_bottom_padding
}
