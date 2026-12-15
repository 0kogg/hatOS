package com.hui.tokens.keyguard

import kotlin.math.abs

/**
 * SceneTransitionLayout swipe commit rule (legacy path, `UserActionGestureFlag` disabled).
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 * `packages/SystemUI/compose/scene/src/com/android/compose/animation/scene/DraggableHandler.kt` (`shouldCommitSwipe`,
 * `positionalThreshold` = 56.dp) and `SwipeDetector.kt` (`SwipeDetectorDefaults.VelocityThreshold` = 125.dp/s).
 * The flag state of the user-action-gesture path is not resolved (see FIDELITY.md).
 */
object SceneSwipeCommit {
    const val POSITIONAL_THRESHOLD_DP = 56f
    const val VELOCITY_THRESHOLD_DP_PER_SEC = 125f

    /** [offset]/[distance]/[velocity] in px (px/s); [distance] < 0 means swiping up/left. */
    fun shouldCommit(offset: Float, distance: Float, velocity: Float, density: Float, wasCommitted: Boolean = false): Boolean {
        val vt = VELOCITY_THRESHOLD_DP_PER_SEC * density
        val pt = POSITIONAL_THRESHOLD_DP * density
        fun closerToTarget() = abs(offset - distance) < abs(offset)
        return if (distance < 0f) {
            if (offset > 0f || velocity >= vt) false
            else velocity <= -vt || (offset <= -pt && !wasCommitted) || closerToTarget()
        } else {
            if (offset < 0f || velocity <= -vt) false
            else velocity >= vt || (offset >= pt && !wasCommitted) || closerToTarget()
        }
    }
}
