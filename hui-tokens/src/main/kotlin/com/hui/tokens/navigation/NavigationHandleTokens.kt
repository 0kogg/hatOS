package com.hui.tokens.navigation

/**
 * Gesture navigation home handle.
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451, `packages/SystemUI/res/values/dimens.xml` and
 * `src/.../navigationbar/gestural/NavigationHandle.java` (`height = radius * 2 + additionalHeight`, `y = navHeight - bottom - height`).
 */
object NavigationHandleTokens {
    const val WIDTH_DP = 108f      // navigation_home_handle_width
    const val RADIUS_DP = 2f       // navigation_handle_radius
    const val HEIGHT_DP = RADIUS_DP * 2f
    const val BOTTOM_DP = 10f      // navigation_handle_bottom (gap between the handle and the bottom of the navigation bar)
    const val NAVIGATION_BAR_FRAME_HEIGHT_DP = 48f // core/res navigation_bar_frame_height = navigation_bar_height (AOSP default; Pixel overlay not read)
}
