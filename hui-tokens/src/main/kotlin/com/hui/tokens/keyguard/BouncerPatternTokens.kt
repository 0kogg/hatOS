package com.hui.tokens.keyguard

import androidx.compose.animation.core.Easing
import com.hui.tokens.motion.AospInterpolators
import kotlin.math.min

/**
 * Pattern bouncer constants and math.
 *
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 * `packages/SystemUI/compose/features/src/com/android/systemui/bouncer/ui/composable/PatternBouncer.kt`
 * (file-level constants, `offset`, `pixelOffset`, `lineAlpha`, `showEntryAnimation`, `showFailureAnimation`) and
 * `packages/SystemUI/res/values/dimens.xml` (`biometric_auth_pattern_view_size`).
 * Not resolved: `R.integer.lock_pattern_line_fade_out_duration` / `_delay` (blocked, see FIDELITY.md "Pattern bouncer: open items").
 */
object BouncerPatternTokens {
    const val VIEW_SIZE_DP = 348f                   // biometric_auth_pattern_view_size
    const val DOT_DIAMETER_DP = 16f                 // DOT_DIAMETER_DP
    const val SELECTED_DOT_DIAMETER_DP = 24f        // SELECTED_DOT_DIAMETER_DP
    const val LINE_STROKE_WIDTH_DP = 32f            // LINE_STROKE_WIDTH_DP
    const val SELECTED_DOT_REACTION_MS = 83         // SELECTED_DOT_REACTION_ANIMATION_DURATION_MS
    const val SELECTED_DOT_RETRACT_MS = 750         // SELECTED_DOT_RETRACT_ANIMATION_DURATION_MS
    val selectedDotReactionEasing: Easing = AospInterpolators.StandardAccelerate
    val selectedDotRetractEasing: Easing = AospInterpolators.StandardDecelerate

    /** Target scale of the current dot: 24 / 16. */
    val selectedDotScale: Float get() = SELECTED_DOT_DIAMETER_DP / DOT_DIAMETER_DP

    // Failure animation: dots shrink to (16 * 0.81).toInt() = 12dp, staggered per row.
    val failureDotDiameterDp: Int get() = (DOT_DIAMETER_DP * 0.81f).toInt()
    val failureDotScale: Float get() = failureDotDiameterDp / DOT_DIAMETER_DP
    const val FAILURE_SHRINK_MS = 50
    const val FAILURE_STAGGER_MS = 33               // delay = rowIndex * stagger
    const val FAILURE_REVERT_MS = 617
    val failureShrinkEasing: Easing = AospInterpolators.Linear
    val failureRevertEasing: Easing = AospInterpolators.Standard

    // showEntryAnimation
    const val ENTRY_FADE_MS = 450
    val entryFadeEasing: Easing = AospInterpolators.LegacyDecelerate
    const val ENTRY_MOVE_BASE_MS = 450              // + 33 * dot.y
    const val ENTRY_MOVE_ROW_STAGGER_MS = 33
    val entryMoveEasing: Easing = AospInterpolators.StandardDecelerate
    fun entryMoveDurationMs(row: Int): Int = ENTRY_MOVE_BASE_MS + ENTRY_MOVE_ROW_STAGGER_MS * row
    /** Initial downward offset of a dot in dp: (80 + 20 * dot.y). */
    fun entryInitialOffsetDp(row: Int): Float = 80f + 20f * row

    /** Per-dot spacing: min(width / cols, height / rows). */
    fun spacing(widthPx: Float, heightPx: Float, cols: Int, rows: Int): Float = min(widthPx / cols, heightPx / rows)

    /** offset(): remaining space after the dots, halved when centred. */
    fun offset(availablePx: Float, spacingPx: Float, count: Int, centered: Boolean): Float {
        val d = availablePx - spacingPx * count
        return if (centered) d / 2f else d
    }

    /** pixelOffset(): dot centre = index * spacing + spacing / 2 + offset. */
    fun dotCenter(index: Int, spacingPx: Float, offsetPx: Float): Float = index * spacingPx + spacingPx / 2f + offsetPx

    /** lineAlpha(): ((length / spacing - 0.3) * 4) clamped to [0, 1]. */
    fun lineAlpha(spacingPx: Float, lengthPx: Float = spacingPx): Float = ((lengthPx / spacingPx - 0.3f) * 4f).coerceIn(0f, 1f)

    // frameworks/base core/res/res/values/dimens.xml lock_pattern_dot_hit_factor = 0.6; PatternBouncerViewModel clamps to [0.2, 1].
    const val DOT_HIT_FACTOR = 0.6f
    const val MIN_DOT_HIT_FACTOR = 0.2f

    /**
     * PatternBouncerViewModel.onDrag hit test on a 3x3 grid: returns the dot index (1..9, row-major) whose cell contains
     * the pointer and whose centre is within `hitFactor * min(cell) / 2`, or null.
     */
    fun hitDot(xPx: Float, yPx: Float, containerPx: Int, horizontalOffsetPx: Float = 0f, verticalOffsetPx: Float = 0f): Int? {
        val cell = (containerPx / 3).toFloat() // integer division in the source (Int / Int)
        val ax = xPx - horizontalOffsetPx
        val ay = yPx - verticalOffsetPx
        if (ax < 0 || ay < 0) return null
        val col = (ax / cell).toInt()
        val row = (ay / cell).toInt()
        if (col > 2 || row > 2) return null
        val cx = col * cell + cell / 2
        val cy = row * cell + cell / 2
        val distance = kotlin.math.sqrt((ax - cx) * (ax - cx) + (ay - cy) * (ay - cy))
        val hitRadius = DOT_HIT_FACTOR.coerceIn(MIN_DOT_HIT_FACTOR, 1f) * cell / 2
        return if (distance > hitRadius) null else row * 3 + col + 1
    }
}
