package com.hui.tokens.statusbar

/**
 * Status bar Wi-Fi icon under `newStatusBarIcons`.
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451: `SystemUI/.../statusbar/connectivity/WifiIcons.java`
 * (`WIFI_FULL_ICONS` = ic_wifi_0, 1, 2, 2, 3: signal levels 2 and 3 share the drawn level 2) and
 * `SettingsLib/res/drawable/ic_wifi_{n}.xml`: 17.0 x 12.58dp, viewport 16.21 x 12, a middle arc, an outer arc and a dot;
 * the dot is always solid, dimmed layers use `fillAlpha` 0.45.
 */
object WifiSignalTokens {
    const val WIDTH_DP = 17f
    const val HEIGHT_DP = 12.58f
    const val VIEWPORT_WIDTH = 16.21f
    const val VIEWPORT_HEIGHT = 12f
    const val DIM_ALPHA = 0.45f
    const val MIDDLE_ARC = "M12.659,7.45C13.199,6.91 13.149,6.01 12.479,5.64C11.179,4.92 9.689,4.51 8.109,4.51C6.529,4.51 5.029,4.92 3.739,5.64C3.069,6.01 3.019,6.91 3.559,7.45C3.999,7.89 4.699,7.94 5.259,7.66C6.119,7.24 7.089,7 8.109,7C9.129,7 10.099,7.24 10.959,7.66C11.519,7.94 12.219,7.89 12.659,7.45Z"
    const val OUTER_ARC = "M15.85,4.26C16.36,3.75 16.34,2.91 15.76,2.49C13.61,0.93 10.97,0 8.11,0C5.25,0 2.61,0.92 0.46,2.49C-0.12,2.91 -0.14,3.75 0.37,4.26C0.84,4.73 1.59,4.75 2.13,4.37C3.83,3.19 5.89,2.5 8.11,2.5C10.33,2.5 12.39,3.19 14.09,4.37C14.63,4.75 15.38,4.73 15.85,4.26Z"
    const val DOT = "M8.109,12C8.938,12 9.609,11.328 9.609,10.5C9.609,9.672 8.938,9 8.109,9C7.281,9 6.609,9.672 6.609,10.5C6.609,11.328 7.281,12 8.109,12Z"

    /** WifiIcons.WIFI_FULL_ICONS: signal level 0..4 -> drawn level 0..3 (`ic_wifi_N`). */
    fun drawnLevel(signalLevel: Int) = intArrayOf(0, 1, 2, 2, 3)[signalLevel.coerceIn(0, 4)]

    /** Alpha of the (middle arc, outer arc) for a drawn level. ic_wifi_1 and ic_wifi_3 were read; ic_wifi_2 (middle lit) is assumed. */
    fun arcAlphas(drawnLevel: Int): Pair<Float, Float> = when {
        drawnLevel >= 3 -> 1f to 1f
        drawnLevel == 2 -> 1f to DIM_ALPHA
        else -> DIM_ALPHA to DIM_ALPHA
    }
}
