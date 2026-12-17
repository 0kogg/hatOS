package com.hui.tokens.keyguard

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import com.hui.tokens.motion.AospInterpolators

/**
 * Keyguard clock constants for the QPR2 default clock (Flex clock, `google-sans-flex-clock` family).
 *
 * Source pins (see reference/aosp/SOURCES.json / PORTING.md), `platform/frameworks/base`
 * @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451, all under `packages/SystemUI/customization/`:
 *  - `src/com/android/systemui/shared/clocks/DefaultClockProvider.kt`
 *  - `src/com/android/systemui/shared/clocks/controller/FlexClockController.kt` (FONT_AXES)
 *  - `src/com/android/systemui/shared/clocks/controller/FlexClockFaceController.kt` (SMALL_LAYER_CONFIG)
 *  - `src/com/android/systemui/shared/clocks/controller/FlexClockViewGroupController.kt` (large layer)
 *  - `src/com/android/systemui/shared/clocks/view/FlexClockTextView.kt` (lockscreen/AOD axes)
 *  - `src/com/android/systemui/shared/clocks/view/FlexClockViewGroup.kt` (AOD_TRANSITION_DURATION, step delays)
 *  - `clocks/common/src/com/android/systemui/customization/clocks/view/DigitalClockTextView.kt` (charge/fidget)
 *  - `clocks/common/res/values/dimens.xml`
 */
object KeyguardClockTokens {
    /** Variation axis values for wght / wdth / ROND / slnt. */
    data class Axes(val weight: Float, val width: Float, val round: Float, val slant: Float)

    // FlexClockController.FONT_AXES currentValue defaults (non-legacy clock id): weight 500, width 100, round 100, slant 0.
    val lockscreenAxes = Axes(weight = 500f, width = 100f, round = 100f, slant = 0f)

    // FlexClockTextView.fixedAodAxes for the non-legacy clock: AOD_WEIGHT_AXIS 200, WIDTH_AXIS 85; round/slant follow lockscreen.
    val aodAxes = Axes(weight = 200f, width = 85f, round = lockscreenAxes.round, slant = lockscreenAxes.slant)

    // FlexClockController.BASE_PRESETS (weight, width); slant 0 for all. Round axis is 0 in the base list; the
    // round preset group (buildPresetGroup(isRound = true)) applies ROND 100.
    val basePresets = listOf(800f to 30f, 700f to 55f, 600f to 80f, 500f to 100f, 400f to 108f, 300f to 116f, 200f to 120f)
        .map { (w, wd) -> Axes(weight = w, width = wd, round = 0f, slant = 0f) }

    // FlexClockFaceController.SMALL_CLOCK_MAX_WIDTH: wdth is clamped to this for the small clock.
    const val SMALL_CLOCK_MAX_WIDTH = 120f

    // Small-clock stroke weight measured on the API 36 reference keyguard
    // captures (thin glyphs at the same 62dp cap height as the 86dp pinned
    // size; the preset weight 500 renders roughly twice the stroke width).
    // Applied at the LockScreen call site, not in forSmallClock (whose pinned
    // behavior is width-only). Restores the batch-29 measurement.
    const val SMALL_CLOCK_WEIGHT = 300f

    // clocks/common/res/values/dimens.xml
    const val LARGE_CLOCK_TEXT_SIZE_DP = 150f          // large_clock_text_size
    const val SMALL_CLOCK_TEXT_SIZE_DP = 86f           // small_clock_text_size
    const val LARGE_CLOCK_TOP_MARGIN_DP = -84f         // keyguard_large_clock_top_margin
    const val SMALL_CLOCK_HEIGHT_DP = 114f             // small_clock_height
    const val SMALL_CLOCK_PADDING_TOP_DP = 28f         // small_clock_padding_top
    const val CLOCK_PADDING_START_DP = 28f             // clock_padding_start (not used by the Compose clock regions)
    const val KEYGUARD_CLOCK_TOP_MARGIN_DP = 18f       // SystemUI res keyguard_clock_top_margin (used by Small/LargeClockRegionElement)
    const val ENHANCED_SMARTSPACE_HEIGHT_DP = 104f     // clocks/common enhanced_smartspace_height (reserved above the large clock)
    const val CLOCK_VERTICAL_DIGIT_BUFFER_DP = 8f      // clock_vertical_digit_buffer
    const val SMALL_CLOCK_HORIZONTAL_PADDING_DP = 6f   // small_clock_horizontal_padding
    const val DATE_WEATHER_VIEW_HEIGHT_DP = 48f        // date_weather_view_height
    // Google SystemUI 17 (APKMirror com.android.systemui June 16 2026, see PORTING.md): res/layout/date_plus_extras.xml + weather.xml
    const val SMARTSPACE_DATE_WEATHER_TEXT_SIZE_SP = 16f   // style/DateWeatherText textSize = dimen/enhanced_smartspace_text_size_medium
    const val SMARTSPACE_ELEMENT_END_MARGIN_DP = 8f        // dimen/enhanced_smartspace_base_action_icon_margin (layout_marginEnd of the date, alarm and weather text)
    const val SMARTSPACE_DATE_SKELETON = "EEEMMMd"         // string/abbrev_wday_month_day_no_year_alarm (ICU skeleton; en-US renders "Mon, Dec 14")
    const val KEYGUARD_CLOCK_LINE_SPACING_SCALE = 0.7f // keyguard_clock_line_spacing_scale

    // FlexClockFaceController.SMALL_LAYER_CONFIG style.fontSizeScale; large layer uses the default scale of 1f.
    const val SMALL_CLOCK_FONT_SIZE_SCALE = 0.98f
    const val LARGE_CLOCK_FONT_SIZE_SCALE = 1f
    // FlexClockViewGroupController large layer FontTextStyleImpl(lineHeight = 147.25f)
    const val LARGE_CLOCK_LINE_HEIGHT = 147.25f
    // FlexClockFaceController SMALL_LAYER_CONFIG fontFeatureSettings
    const val SMALL_CLOCK_FONT_FEATURES = "pnum"

    // FlexClockViewGroup.AOD_TRANSITION_DURATION (lockscreen <-> AOD font-axis transition, Interpolators.EMPHASIZED)
    const val AOD_TRANSITION_DURATION_MS = 800L
    val aodTransitionEasing: Easing = AospInterpolators.Emphasized

    // DigitalClockTextView.AXIS_CHANGE_ANIMATION_DURATION / AXIS_CHANGE_INTERPOLATOR (Interpolators.EMPHASIZED)
    const val AXIS_CHANGE_DURATION_MS = 400L
    val axisChangeEasing: Easing = AospInterpolators.Emphasized

    // DigitalClockTextView.CHARGE_ANIMATION_DURATION / CHARGE_INTERPOLATOR = PathInterpolator(0.26873f, 0f, 0.45042f, 1f)
    const val CHARGE_DURATION_MS = 400L
    val chargeEasing: Easing = CubicBezierEasing(0.26873f, 0f, 0.45042f, 1f)

    // DigitalClockTextView.FIDGET_ANIMATION_DURATION / FIDGET_INTERPOLATOR (same PathInterpolator as charge)
    const val FIDGET_DURATION_MS = 250L
    val fidgetEasing: Easing = CubicBezierEasing(0.26873f, 0f, 0.45042f, 1f)

    /** Axis target offsets used by the charge/fidget animations. */
    data class AxisAnimation(val tag: String, val distance: Float)

    // DigitalClockTextView.CHARGE_DISTS
    val chargeDists = listOf(
        AxisAnimation("wght", 200f), AxisAnimation("wdth", 0f), AxisAnimation("ROND", 0f), AxisAnimation("slnt", 0f),
    )

    // DigitalClockTextView.FIDGET_DISTS
    val fidgetDists = listOf(
        AxisAnimation("wght", 200f), AxisAnimation("wdth", 10f), AxisAnimation("ROND", 0f), AxisAnimation("slnt", 0f),
    )

    // FlexClockViewGroup step animation: delays are `digitOrder[i] * 0.033f * scale` as a fraction of the duration.
    private fun stepDelays(order: List<Int>, scale: Float) = order.map { it * 0.033f * scale }
    val stepLeftDelays = stepDelays(listOf(0, 1, 2, 3), 1f)
    val stepRightDelays = stepDelays(listOf(1, 0, 3, 2), 1f)
    val flexiStepLeftDelays = stepDelays(listOf(0, 1, 2, 3), 2f)
    val flexiStepRightDelays = stepDelays(listOf(1, 0, 3, 2), 2f)

    /** Interpolates two axis sets by [fraction] (already eased); used for lockscreen <-> AOD and charge/fidget. */
    fun lerp(from: Axes, to: Axes, fraction: Float): Axes = Axes(
        from.weight + (to.weight - from.weight) * fraction,
        from.width + (to.width - from.width) * fraction,
        from.round + (to.round - from.round) * fraction,
        from.slant + (to.slant - from.slant) * fraction,
    )

    /** The small clock clamps width to [SMALL_CLOCK_MAX_WIDTH] (FlexClockFaceController.onFontAxesChanged). */
    fun forSmallClock(axes: Axes): Axes = if (axes.width > SMALL_CLOCK_MAX_WIDTH) axes.copy(width = SMALL_CLOCK_MAX_WIDTH) else axes

    /** Font size in dp: base size multiplied by that layer's fontSizeScale. */
    fun fontSizeDp(large: Boolean): Float =
        if (large) LARGE_CLOCK_TEXT_SIZE_DP * LARGE_CLOCK_FONT_SIZE_SCALE else SMALL_CLOCK_TEXT_SIZE_DP * SMALL_CLOCK_FONT_SIZE_SCALE

    /**
     * Clock size decision: `KeyguardClockInteractor.clockSize` / `dynamicClockSize` (scene-container path) @ pinned frameworks/base,
     * `src/com/android/systemui/keyguard/domain/interactor/KeyguardClockInteractor.kt`:
     * a user-selected SMALL setting wins; otherwise a forced size; otherwise full-width shade (phones): notifications or media -> SMALL else LARGE;
     * wide shade (tablets/landscape split): media while not dozing -> SMALL else LARGE.
     */
    enum class ClockSize { SMALL, LARGE }
    fun clockSize(
        selectedSmall: Boolean = false, forced: ClockSize? = null, isFullWidthShade: Boolean,
        hasNotifications: Boolean, hasMedia: Boolean, isDozing: Boolean = false,
    ): ClockSize = when {
        selectedSmall -> ClockSize.SMALL
        forced != null -> forced
        isFullWidthShade && (hasNotifications || hasMedia) -> ClockSize.SMALL
        isFullWidthShade -> ClockSize.LARGE
        hasMedia && !isDozing -> ClockSize.SMALL
        else -> ClockSize.LARGE
    }
}
