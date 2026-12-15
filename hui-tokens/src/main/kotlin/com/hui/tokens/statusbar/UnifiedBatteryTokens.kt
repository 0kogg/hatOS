package com.hui.tokens.statusbar

import kotlin.math.floor

/**
 * Unified battery icon (`NewStatusBarIcons`) geometry and colours.
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451, `packages/SystemUI`:
 * `battery/unified/BatteryLayersDrawable.kt` (`Metrics`), `BatteryFillDrawable.kt`, `BatteryPercentTextOnlyDrawable.kt`,
 * `BatteryDrawableState.kt` (`BatteryColors`), `res/drawable/battery_unified_frame{,_bg}.xml`,
 * `res/values/strings.xml` (`battery_unified_frame_path_string`), `res/values/dimens.xml`
 * (`status_bar_battery_unified_icon_width/height`). Colours are ARGB ints.
 */
object UnifiedBatteryTokens {
    const val VIEWPORT_WIDTH = 24f
    const val VIEWPORT_HEIGHT = 14f
    const val ICON_WIDTH_SP = 20.6f   // status_bar_battery_unified_icon_width
    const val ICON_HEIGHT_SP = 12f    // status_bar_battery_unified_icon_height

    // battery_unified_frame_path_string (body outline); battery_unified_frame.xml draws it with a 1.5 stroke.
    const val FRAME_PATH = "M2.75,3C2.75,1.757 3.757,0.75 5,0.75H20C21.795,0.75 23.25,2.205 23.25,4V10C23.25,11.795 21.795,13.25 20,13.25H5C3.757,13.25 2.75,12.243 2.75,11V3Z"
    const val FRAME_STROKE_WIDTH = 1.5f
    // battery_unified_frame.xml cap path (filled).
    const val CAP_PATH = "M0,4C0,3.448 0.448,3 1,3H1.5V11H1C0.448,11 0,10.552 0,10V4Z"

    // BatteryFillDrawable.companion
    const val LEFT_FILL_OFFSET = 3.5f
    const val RIGHT_FILL_INSET = 1.5f
    /** BatteryLayersDrawable.setFillInsets: extra padding when nothing is drawn in the foreground. */
    fun fillInset(hasForegroundContent: Boolean) = if (hasForegroundContent) 0f else 1.5f
    fun fillClearStrokeWidth(fillInset: Float) = FRAME_STROKE_WIDTH + 2 * fillInset

    /** Unscaled fill rect (left, top, right, bottom) in viewport units. */
    fun fillRect(fillInset: Float) = floatArrayOf(LEFT_FILL_OFFSET + fillInset, 0f, VIEWPORT_WIDTH - (RIGHT_FILL_INSET + fillInset), VIEWPORT_HEIGHT)

    /**
     * Width of the empty (clipped-out) part measured from the fill rect's left edge, in scaled pixels:
     * `floor(scaledFillWidth * (1 - level / 100))`, or 0 when full (BatteryFillDrawable.draw). The fill drains from the left in LTR.
     */
    fun emptyWidth(level: Int, scaledFillWidth: Float): Int = if (level == 100) 0 else floor(scaledFillWidth * (1f - level / 100f)).toInt()

    // BatteryPercentTextOnlyDrawable.companion (18x10 canvas inside the 24x14 viewport)
    const val TEXT_INSET_LEFT = 4f
    const val TEXT_INSET_RIGHT = 2f
    const val TEXT_INSET_TOP = 2f
    const val TEXT_CANVAS_WIDTH = 18f
    const val TEXT_CANVAS_HEIGHT = 10f
    const val TEXT_VERTICAL_NUDGE = 1.5f
    const val TEXT_SIZE = 10f
    /** Baseline y offset in viewport units: `(canvasHeight + textSize) / 2 - nudge`, plus the top inset. */
    fun textBaselineY(): Float = TEXT_INSET_TOP + (TEXT_CANVAS_HEIGHT + TEXT_SIZE) / 2f - TEXT_VERTICAL_NUDGE

    /** BatteryMeterView.getCurrentColorProfile passes `mLevel <= 20` as isLowBattery (hard-coded in the view). */
    const val LOW_BATTERY_LEVEL = 20
    fun isLow(level: Int) = level <= LOW_BATTERY_LEVEL

    enum class ColorProfile { None, Active, Warning, Error }

    /** BatteryMeterView.getColorProfile order: charging, power save, (defender), low battery, else none. */
    fun colorProfile(charging: Boolean, powerSave: Boolean, low: Boolean) = when {
        charging -> ColorProfile.Active
        powerSave -> ColorProfile.Warning
        low -> ColorProfile.Error
        else -> ColorProfile.None
    }

    data class Colors(val fg: Long, val bg: Long, val fill: Long, val fillOnly: Long, val active: Long, val warn: Long, val error: Long) {
        fun fillFor(profile: ColorProfile, hasForegroundContent: Boolean) = when (profile) {
            ColorProfile.None -> if (hasForegroundContent) fill else fillOnly
            ColorProfile.Active -> active
            ColorProfile.Warning -> warn
            ColorProfile.Error -> error
        }
    }
    // BatteryColors.LightThemeColors: bg 22% white; GM Gray 500/600, Green 500, Yellow 500, Red 500
    val light = Colors(0xFF000000, 0x38FFFFFF, 0xFF9AA0A6, 0xFF80868B, 0xFF34A853, 0xFFFBBC04, 0xFFEA4335)
    // BatteryColors.DarkThemeColors: bg 18% black; GM Gray 700/400, Green 700, Yellow 700, Red 700
    val dark = Colors(0xFFFFFFFF, 0x2E000000, 0xFF5F6368, 0xFFBDC1C6, 0xFF188038, 0xFFF29900, 0xFFC5221F)
}
