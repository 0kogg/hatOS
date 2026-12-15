package com.hui.tokens.navigation

import kotlin.math.abs

/**
 * Quickstep motion pause detection (pause-for-recents during a swipe up).
 * Source: `platform/packages/apps/Launcher3` @ 91b64952f67240db038e90bfeed2c7e297697d9c:
 * `quickstep/src/com/android/quickstep/util/MotionPauseDetector.java` (`checkMotionPaused`, `FORCE_PAUSE_TIMEOUT` 300ms,
 * `HARDER_TRIGGER_TIMEOUT` 400ms, `RAPID_DECELERATION_FACTOR` 0.6 / 0.85 trackpad) and `quickstep/res/values/dimens.xml`
 * (`motion_pause_detector_speed_*`, in dp/ms).
 */
object MotionPauseTokens {
    const val FORCE_PAUSE_TIMEOUT_MS = 300L
    const val HARDER_TRIGGER_TIMEOUT_MS = 400L
    const val RAPID_DECELERATION_FACTOR = 0.6f
    const val RAPID_DECELERATION_FACTOR_TRACKPAD = 0.85f
    const val SPEED_VERY_SLOW_DP_MS = 0.0285f
    const val SPEED_SLOW_DP_MS = 0.15f
    const val SPEED_SOMEWHAT_FAST_DP_MS = 0.285f
    const val SPEED_TRACKPAD_SOMEWHAT_FAST_DP_MS = 0.7f
    const val SPEED_FAST_DP_MS = 1.4f

    /** Pure port of `MotionPauseDetector`. Velocities are px/ms along the gesture axis; times are event times in ms. */
    class Detector(density: Float, private val makePauseHarderToTrigger: Boolean = false, private val isTrackpad: Boolean = false) {
        private val verySlow = SPEED_VERY_SLOW_DP_MS * density
        private val slow = SPEED_SLOW_DP_MS * density
        private val somewhatFast = SPEED_SOMEWHAT_FAST_DP_MS * density
        private val trackpadSomewhatFast = SPEED_TRACKPAD_SOMEWHAT_FAST_DP_MS * density
        private val fast = SPEED_FAST_DP_MS * density
        private var previousVelocity: Float? = null
        private var hasEverBeenPaused = false
        private var slowStartTime = 0L
        var paused = false
            private set
        /** Event time after which no further event means the pause is forced (`mForcePauseTimeout`). */
        val forcePauseTimeoutMs get() = if (makePauseHarderToTrigger) HARDER_TRIGGER_TIMEOUT_MS else FORCE_PAUSE_TIMEOUT_MS

        fun addVelocity(velocity: Float, timeMs: Long) {
            val prev = previousVelocity
            if (prev != null) check(velocity, prev, timeMs)
            previousVelocity = velocity
        }

        /** The force-pause alarm fired: no motion events for [forcePauseTimeoutMs]. */
        fun forcePause() { update(true) }

        private fun check(velocity: Float, prevVelocity: Float, time: Long) {
            val speed = abs(velocity)
            val previousSpeed = abs(prevVelocity)
            var isPaused: Boolean
            if (paused) {
                // Continue to be paused until moving at a fast speed.
                isPaused = speed < fast || previousSpeed < fast
            } else if ((velocity < 0) != (prevVelocity < 0)) {
                isPaused = false // changing directions, not necessarily stopping
            } else {
                isPaused = speed < verySlow && previousSpeed < verySlow
                if (!isPaused && !hasEverBeenPaused) {
                    val rapid = speed < previousSpeed * (if (isTrackpad) RAPID_DECELERATION_FACTOR_TRACKPAD else RAPID_DECELERATION_FACTOR)
                    val notSuperFast = speed < somewhatFast || (isTrackpad && speed < trackpadSomewhatFast)
                    isPaused = rapid && notSuperFast
                }
                if (makePauseHarderToTrigger) {
                    if (speed < slow) {
                        if (slowStartTime == 0L) slowStartTime = time
                        isPaused = time - slowStartTime >= HARDER_TRIGGER_TIMEOUT_MS
                    } else {
                        slowStartTime = 0
                        isPaused = false
                    }
                }
            }
            update(isPaused)
        }

        private fun update(isPaused: Boolean) {
            if (paused != isPaused) { paused = isPaused; if (isPaused) hasEverBeenPaused = true }
        }
    }

    enum class SwipeUpEndTarget { HOME, RECENTS, LAST_TASK }

    /** `quickstep_fling_threshold_speed` (quickstep/res/values/dimens.xml), dp/ms. */
    const val FLING_THRESHOLD_SPEED_DP_MS = 0.5f
    /** Platform `ViewConfiguration` touch slop (dp) that a vertical swipe must pass before the gesture is recognised. */
    const val TOUCH_SLOP_DP = 8f

    /**
     * End target of a (vertical) swipe-up from an app, from `AbsSwipeUpHandler.onGestureEnded` / `calculateEndTarget`
     * (`calculateEndTargetForFlingY`, `calculateEndTargetForNonFling`; quick-switch and angle cases excluded).
     * [endVelocityYPxPerMs] is positive downward; `mCanSlowSwipeGoHome` defaults to true.
     */
    fun swipeUpEndTarget(endVelocityYPxPerMs: Float, motionPaused: Boolean, density: Float): SwipeUpEndTarget {
        val isFling = !motionPaused && abs(endVelocityYPxPerMs) > FLING_THRESHOLD_SPEED_DP_MS * density
        return if (isFling) {
            if (endVelocityYPxPerMs < 0) SwipeUpEndTarget.HOME else SwipeUpEndTarget.LAST_TASK
        } else if (motionPaused) {
            SwipeUpEndTarget.RECENTS
        } else if (endVelocityYPxPerMs < 0) {
            SwipeUpEndTarget.HOME
        } else {
            SwipeUpEndTarget.LAST_TASK
        }
    }
}
