package com.hui.tokens.statusbar

/**
 * Mobile signal bars (`newStatusBarIcons`, `SignalDrawable.getDrawableResForLevel`).
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451, `packages/SettingsLib/res/drawable/ic_mobile_{0..4}_4_bar.xml`:
 * 17x12dp vector, viewport 16x12; four rounded bars, the first N (level) at full tint and the rest at `fillAlpha` 0.45.
 */
object MobileSignalTokens {
    const val WIDTH_DP = 17f
    const val HEIGHT_DP = 12f
    const val VIEWPORT_WIDTH = 16f
    const val VIEWPORT_HEIGHT = 12f
    const val DIM_ALPHA = 0.45f
    const val BAR_COUNT = 4
    /** Bar paths left to right (shortest to tallest). */
    val barPaths = listOf(
        "M1.249,7C1.939,7 2.499,7.56 2.499,8.25L2.499,10.75C2.499,11.44 1.939,12 1.249,12C0.559,12 -0.001,11.44 -0.001,10.75L-0.001,8.25C-0.001,7.56 0.559,7 1.249,7Z",
        "M5.749,4.5C6.439,4.5 6.999,5.06 6.999,5.75L6.999,10.75C6.999,11.44 6.439,12 5.749,12C5.059,12 4.499,11.44 4.499,10.75L4.499,5.75C4.499,5.06 5.059,4.5 5.749,4.5Z",
        "M10.249,2C10.939,2 11.499,2.56 11.499,3.25L11.499,10.75C11.499,11.44 10.939,12 10.249,12C9.559,12 8.999,11.44 8.999,10.75L8.999,3.25C8.999,2.56 9.559,2 10.249,2Z",
        "M14.749,0C15.439,0 15.999,0.56 15.999,1.25L15.999,10.75C15.999,11.44 15.439,12 14.749,12C14.059,12 13.499,11.44 13.499,10.75L13.499,1.25C13.499,0.56 14.059,0 14.749,0Z",
    )
    fun barAlpha(bar: Int, level: Int) = if (bar < level.coerceIn(0, BAR_COUNT)) 1f else DIM_ALPHA
}
