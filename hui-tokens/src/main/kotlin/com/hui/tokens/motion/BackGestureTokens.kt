package com.hui.tokens.motion

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/**
 * Edge back gesture activation logic.
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451, `packages/SystemUI`:
 * `res/values/dimens.xml` (`navigation_edge_action_drag_threshold` 16dp, `..._reactivation_drag_threshold` 32dp,
 * `..._deactivation_drag_threshold` 32dp, `navigation_edge_action_progress_threshold` 412dp) and
 * `navigation/gestural/BackPanelController.kt` (`updateArrowStateOnMove`, `handleMoveEvent`, `fullyStretchedThreshold = min(displayWidth, swipeProgressThreshold)`).
 * The back commits on release only while the arrow is ACTIVE.
 */
object BackGestureTokens {
    const val DRAG_THRESHOLD_DP = 16f
    const val REACTIVATION_THRESHOLD_DP = 32f
    const val DEACTIVATION_THRESHOLD_DP = 32f
    const val PROGRESS_THRESHOLD_DP = 412f
    /** `ViewConfiguration.getScaledTouchSlop` (platform default 8dp) used as the minimum of `totalTouchDeltaInactive`. */
    const val TOUCH_SLOP_DP = 8f

    /**
     * Pure port of the arrow state machine's activation rules (time-based minimum durations, `MIN_DURATION_ACTIVE_BEFORE_INACTIVE_ANIMATION`
     * 300ms and the entry/inactive-to-active delays, are not modelled).
     */
    class Tracker(private val density: Float, private val displayWidthPx: Float) {
        private val staticThreshold = DRAG_THRESHOLD_DP * density
        private val reactivation = REACTIVATION_THRESHOLD_DP * density
        private val deactivation = -DEACTIVATION_THRESHOLD_DP * density
        private val slop = TOUCH_SLOP_DP * density
        private enum class State { ENTRY, ACTIVE, INACTIVE }
        private var state = State.ENTRY
        private var previousX = 0f
        private var totalActive = 0f
        private var totalInactive = 0f
        val active get() = state == State.ACTIVE

        /** [xTranslation] = horizontal travel from the touch start toward the screen interior (>= 0); [yTranslation] = absolute vertical travel. */
        fun move(xTranslation: Float, yTranslation: Float) {
            val x = max(0f, xTranslation)
            val delta = x - previousX
            previousX = x
            if (abs(delta) > 0f) {
                // dynamicTriggerThresholdRange = reactivation..(-deactivation) is an empty range, so only direction continuity counts.
                if (sign(delta) == sign(totalActive)) totalActive += delta else totalActive = delta
                totalInactive = max(totalInactive + delta, -slop)
            }
            val withinY = x * 2 >= yTranslation
            val pastStatic = x > staticThreshold
            when (state) {
                State.ENTRY -> if (pastStatic) state = State.ACTIVE
                State.INACTIVE -> if (pastStatic && totalInactive >= reactivation && withinY) state = State.ACTIVE
                State.ACTIVE -> if (!withinY || totalActive <= deactivation) { state = State.INACTIVE; totalInactive = deactivation }
            }
        }

        /** Progress of the back animation (0..1): travel over `min(displayWidth, 412dp)`. */
        fun progress(): Float = min(1f, previousX / min(displayWidthPx, PROGRESS_THRESHOLD_DP * density))
    }

    /**
     * Edge back indicator (`BackPanel.kt` / `EdgePanelParams.kt`) resting geometry in the ACTIVE state.
     * Dimens: `packages/SystemUI/res/values/dimens.xml` `navigation_edge_active_*`, `navigation_edge_arrow_thickness`,
     * `navigation_edge_arrow_min_y`, `navigation_edge_finger_offset`.
     */
    object Indicator {
        const val MARGIN_DP = 14f              // navigation_edge_active_margin (horizontalTranslation)
        const val BACKGROUND_WIDTH_DP = 48f    // navigation_edge_active_background_width
        const val BACKGROUND_HEIGHT_DP = 48f   // navigation_edge_active_background_height
        const val EDGE_CORNER_DP = 24f         // navigation_edge_active_edge_corners
        const val FAR_CORNER_DP = 24f          // navigation_edge_active_far_corners
        const val ARROW_LENGTH_DP = 6.4f       // navigation_edge_active_arrow_length
        const val ARROW_HEIGHT_DP = 7.2f       // navigation_edge_active_arrow_height
        const val ARROW_THICKNESS_DP = 4f      // navigation_edge_arrow_thickness
        const val ARROW_MIN_Y_DP = 64f         // navigation_edge_arrow_min_y
        const val FINGER_OFFSET_DP = 64f       // navigation_edge_finger_offset

        /** `updateYStartPosition`: the indicator's vertical centre is `max(touchY - fingerOffset, minArrowY)`. */
        fun centerY(touchY: Float, density: Float) = max(touchY - FINGER_OFFSET_DP * density, ARROW_MIN_Y_DP * density)

        /** `BackPanel.onDraw`: the arrow's bounding box is centred in the background: offset from the background's near edge. */
        fun arrowOffset(backgroundWidth: Float, arrowLength: Float) = (backgroundWidth - arrowLength) / 2f
    }
}
