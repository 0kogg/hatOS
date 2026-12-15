package com.hui.tokens.motion

/**
 * Cross-activity predictive back (closing window) pre-commit geometry.
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 * `libs/WindowManager/Shell/src/com/android/wm/shell/back/CrossActivityBackAnimation.kt`
 * (`MAX_SCALE` 0.85, `gestureInterpolator = Interpolators.BACK_GESTURE` = PathInterpolator(0.1, 0.1, 0, 1), i.e. [AospInterpolators.PredictiveBack])
 * and `DefaultCrossActivityBackAnimation.preparePreCommitClosingRectMovement`: the closing rect is scaled about its centre to `MAX_SCALE`;
 * for a swipe from the LEFT edge it is also offset right by `start.right - target.right - displayBoundsMargin`
 * (`displayBoundsMargin` = `cross_task_back_vertical_margin` = 8dp, `libs/WindowManager/Shell/res/values/dimen.xml`);
 * for a swipe from the right edge it stays centred.
 */
object PredictiveBackTokens {
    const val MAX_SCALE = 0.85f
    const val DISPLAY_BOUNDS_MARGIN_DP = 8f
    const val INITIAL_ENTERING_SCALE = 0.95f              // entering window (not drawn by hatOS)
    const val ENTERING_START_OFFSET_DP = 96f              // cross_activity_back_entering_start_offset
    const val POST_COMMIT_DURATION_MS = 450L              // DefaultCrossActivityBackAnimation.POST_COMMIT_DURATION (Emphasized)

    const val MAX_SCRIM_ALPHA_DARK = 0.8f                 // CrossActivityBackAnimation.MAX_SCRIM_ALPHA_DARK
    const val MAX_SCRIM_ALPHA_LIGHT = 0.2f                // CrossActivityBackAnimation.MAX_SCRIM_ALPHA_LIGHT

    /** Black scrim layer drawn directly behind the closing window for the whole pre-commit phase (`ensureScrimLayer`, colour 0,0,0). */
    fun scrimAlpha(dark: Boolean) = if (dark) MAX_SCRIM_ALPHA_DARK else MAX_SCRIM_ALPHA_LIGHT

    /** Closing window scale for an eased gesture progress (0..1). */
    fun scale(easedProgress: Float) = 1f + (MAX_SCALE - 1f) * easedProgress

    /** Horizontal translation (px) for an eased progress; [fromLeftEdge] true when the swipe starts at the left edge. */
    fun translationX(easedProgress: Float, widthPx: Float, marginPx: Float, fromLeftEdge: Boolean): Float =
        if (!fromLeftEdge) 0f else (widthPx * (1f - MAX_SCALE) / 2f - marginPx) * easedProgress
}
