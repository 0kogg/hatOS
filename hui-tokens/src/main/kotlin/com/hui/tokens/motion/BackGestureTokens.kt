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
}
