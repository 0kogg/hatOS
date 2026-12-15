package com.hui.tokens.keyguard

import androidx.compose.animation.core.Easing
import com.hui.tokens.motion.AospInterpolators

/**
 * PIN bouncer pad constants.
 *
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 *  - `packages/SystemUI/compose/features/src/com/android/systemui/bouncer/ui/composable/PinBouncer.kt`
 *    (`PinPad`, `PinPadButton`, `showFailureAnimation`, file-level constants),
 *  - `packages/SystemUI/compose/features/src/com/android/systemui/bouncer/ui/composable/BouncerContent.kt`
 *    (`pinButtonRowVerticalSpacing`),
 *  - `packages/SystemUI/src/com/android/systemui/bouncer/shared/constants/KeyguardBouncerConstants.kt`
 *    (`PinBouncerConstants.Animation`, values of the `bouncerUiRevamp2` "new" branch) and
 *    `.../bouncer/ui/BouncerColors.kt`.
 * The revamp flag state in the QPR2 build is not verified; the "new" branch is used because the pinned composable code
 * (isAnimationEnabled, labelSmallEmphasized) is written against it. See FIDELITY.md.
 */
object BouncerPinTokens {
    const val COLUMNS = 3
    const val BUTTON_MAX_SIZE_DP = 84f              // pinButtonMaxSize
    const val GRID_WIDTH_DP = 300f                  // calculateHorizontalSpacingBetweenColumns(gridWidth = 300.dp)
    const val ROW_VERTICAL_SPACING_DP = 12f         // BouncerContent pinButtonRowVerticalSpacing (portrait content)
    const val DIGIT_TEXT_SIZE_SP = 32f              // labelSmallEmphasized.merge(fontSize = 32.sp)

    /** (gridWidth - buttonMax * columns) / (columns - 1). */
    val horizontalSpacingDp: Float get() = (GRID_WIDTH_DP - BUTTON_MAX_SIZE_DP * COLUMNS) / (COLUMNS - 1)

    // PinPadButton corner radius as a fraction of height: 0.5 = circle at rest, 0.25 while pressed.
    const val RADIUS_FRACTION_RESTING = 0.5f
    const val RADIUS_FRACTION_PRESSED = 0.25f

    // pinButtonPressedDuration/Easing, pinButtonReleasedDuration/Easing
    const val PRESSED_DURATION_MS = 100
    val pressedEasing: Easing = AospInterpolators.Linear
    const val RELEASED_DURATION_MS = 420
    val releasedEasing: Easing = AospInterpolators.Standard

    // PinBouncerConstants.Animation
    const val PRESSED_TEXT_SCALE_X = 1.35f
    const val NORMAL_TEXT_SCALE_X = 1.0f

    // Disabled alphas in PinPadButton
    const val DISABLED_CONTAINER_ALPHA = 0.18f
    const val DISABLED_CONTENT_ALPHA = 0.38f

    // showFailureAnimation
    const val ERROR_SHRINK_FACTOR = 67f / 84f       // 67.dp / pinButtonMaxSize
    const val ERROR_SHRINK_MS = 50
    const val ERROR_STAGGER_DELAY_MS = 33           // delayMillis = index * stagger, index over the 12 buttons
    const val ERROR_REVERT_MS = 617
    val errorShrinkEasing: Easing = AospInterpolators.Linear
    val errorRevertEasing: Easing = AospInterpolators.Legacy

    /** Number of buttons the failure animation staggers across (9 digits, backspace, 0, enter). */
    const val BUTTON_COUNT = 12
}
