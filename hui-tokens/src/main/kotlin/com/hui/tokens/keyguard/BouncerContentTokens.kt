package com.hui.tokens.keyguard

/**
 * Bouncer content layout constants and en-US status messages.
 *
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 *  - `packages/SystemUI/compose/features/src/com/android/systemui/bouncer/ui/composable/BouncerContent.kt`
 *    (`StandardLayout`, `StatusMessage`, `DynamicSpacer`),
 *  - `packages/SystemUI/src/com/android/systemui/bouncer/shared/model/BouncerMessageStrings.kt` (message selection),
 *  - `packages/SystemUI/res-keyguard/values/strings.xml` (en-US strings: keyguard_enter_*, kg_wrong_*, kg_too_many_failed_*),
 *  - `packages/SystemUI/res-keyguard/values/dimens.xml` (`keyguard_password_field_*`).
 */
object BouncerContentTokens {
    const val ABOVE_FOLD_TOP_SPACER_DP = 92f        // DynamicSpacer(height = 92.dp) above the status message
    const val STATUS_MESSAGE_SPACING_DP = 10f       // StatusMessage Arrangement.spacedBy(10.dp)
    const val OUTPUT_SPACER_PATTERN_DP = 0f         // spacer under the status message for the pattern bouncer
    const val OUTPUT_SPACER_EXPANDED_DP = 96f       // otherwise, when the window height is >= HEIGHT_DP_EXPANDED_LOWER_BOUND
    const val OUTPUT_SPACER_DEFAULT_DP = 64f        // otherwise
    const val HEIGHT_DP_EXPANDED_LOWER_BOUND = 900f // WindowSizeClass.HEIGHT_DP_EXPANDED_LOWER_BOUND
    const val ACTION_AREA_TOP_SPACER_DP = 32f       // DynamicSpacer(32.dp) above ActionArea
    const val ACTION_AREA_BOTTOM_SPACER_DP = 48f    // DynamicSpacer(48.dp) below ActionArea
    const val PASSWORD_FIELD_HEIGHT_DP = 56f        // keyguard_password_field_height
    const val PASSWORD_FIELD_WIDTH_DP = 276f        // keyguard_password_field_width
    // Scene transition into the bouncer (non-delayed path): ToBouncerTransition.kt / FromBouncerTransition.kt @ pinned frameworks/base,
    // packages/SystemUI/compose/features/src/com/android/systemui/scene/ui/composable/transitions/
    const val TO_BOUNCER_DURATION_MS = 250          // BOUNCER_CONTENTS_ALPHA_IN_ANIMATION_DURATION; spec = tween(...) (default FastOutSlowInEasing)
    const val BOUNCER_INITIAL_TRANSLATION_DP = 48f  // translate(Bouncer.Elements.Content, y = BOUNCER_INITIAL_TRANSLATION)
    const val TO_BOUNCER_SWIPE_DISTANCE_FRACTION = 0.5f // user-action distance = from-content height * 0.5 (commit threshold not resolved)
    const val LOCKSCREEN_FADE_FRACTION = 0.3f       // FromLockscreenToBouncerTransition fractionRange(end = 0.3f, easing = Easings.PredictiveBack) fades the lockscreen elements
    const val LOCKSCREEN_UPPER_TRANSLATION_DP = 48f // translate(LockscreenElementKeys.Region.Upper, y = (-48).dp)
    const val LOCKSCREEN_STACK_TRANSLATION_DP = 72f // translate(LockscreenElementKeys.Notifications.Stack, y = (-72).dp)
    // FromLockscreenFadeOutTransition.lockscreenFadeOutTransition (also applied by lockscreenToBouncerTransition): Root fades over the first 20%, StatusBar over 5%.
    const val LOCKSCREEN_ROOT_FADE_FRACTION = 0.2f
    const val LOCKSCREEN_STATUS_BAR_FADE_FRACTION = 0.05f
    /** Combined lockscreen alpha at bouncer transition [progress] (0..1): Root fade (linear) x element fade (PredictiveBack over the first 0.3). */
    fun lockscreenAlpha(progress: Float, elementFade: Float): Float =
        (1f - (progress / LOCKSCREEN_ROOT_FADE_FRACTION).coerceIn(0f, 1f)) * (1f - elementFade)
    const val FROM_BOUNCER_FADE_FRACTION = 0.5f     // TO_BOUNCER_FADE_FRACTION: exit fractionRange(end=0.5) content/buttons, fractionRange(start=0.5) background
    const val FROM_BOUNCER_DURATION_MS = 500        // FromBouncerTransition / bouncerToGoneTransition spec = tween(500)
    const val PASSWORD_FIELD_CORNER_DP = 28f        // PasswordBouncer: shape = RoundedCornerShape(28.dp)
    const val PIN_FIELD_WIDTH_DP = 292f             // keyguard_pin_field_width
    const val PIN_FIELD_HEIGHT_DP = 56f             // keyguard_pin_field_height
    const val HALF_FOLD_HEIGHT_RATIO = 0.55f        // res-keyguard dimens motion_layout_half_fold_bouncer_height_ratio (weights aboveFold for the password bouncer)
    /** `LockPatternUtils.MIN_LOCK_PATTERN_SIZE` (core @ 008444ab), `AuthenticationRepository.minPatternLength`: shorter patterns are SKIPPED, not FAILED. */
    const val MIN_PATTERN_LENGTH = 4
    const val UNLOCK_HELP_SHORTLINK = "g.co/android/unlock" // example value of {shortlink} in strings.xml; real value not resolved

    fun outputSpacerDp(isPattern: Boolean, windowHeightDp: Float): Float = when {
        isPattern -> OUTPUT_SPACER_PATTERN_DP
        windowHeightDp >= HEIGHT_DP_EXPANDED_LOWER_BOUND -> OUTPUT_SPACER_EXPANDED_DP
        else -> OUTPUT_SPACER_DEFAULT_DP
    }

    enum class Method(val noun: String) { PIN("PIN"), PATTERN("pattern"), PASSWORD("password") }

    /** BouncerMessageStrings.defaultMessage without fingerprint: keyguard_enter_pin / keyguard_enter_pattern / keyguard_enter_password. */
    fun defaultMessage(method: Method): String = when (method) {
        Method.PIN -> "Enter PIN"
        Method.PATTERN -> "Draw pattern"
        Method.PASSWORD -> "Enter password"
    }

    /** BouncerMessageStrings.incorrectSecurityInput: kg_wrong_{pattern,password,pin}_try_again. */
    fun incorrectInputMessage(method: Method): String = when (method) {
        Method.PATTERN -> "Wrong pattern. Try again."
        Method.PASSWORD -> "Wrong password. Try again."
        Method.PIN -> "Wrong PIN. Try again."
    }

    /** primaryAuthLockedOut: primary = countdown (seconds/minutes/hours/days/years), secondary = kg_primary_auth_locked_out_*_shortlink. */
    data class Lockout(val primary: String, val secondary: String)

    fun lockoutMessage(method: Method, totalSeconds: Long): Lockout {
        val (unit, count) = when {
            totalSeconds <= 59 -> "second" to totalSeconds
            totalSeconds <= 90 * 60L -> "minute" to ceilDiv(totalSeconds, 60L)
            totalSeconds <= 36 * 3600L -> "hour" to ceilDiv(totalSeconds, 3600L)
            totalSeconds <= 364 * 86400L -> "day" to ceilDiv(totalSeconds, 86400L)
            else -> "year" to ceilDiv(totalSeconds, 365 * 86400L)
        }
        val primary = if (count == 1L) "Try again in $count $unit" else "Try again in $count ${unit}s"
        val secondary = "Too many attempts with incorrect ${method.noun}\\nLearn more at $UNLOCK_HELP_SHORTLINK".replace("\\n", "\n")
        return Lockout(primary, secondary)
    }

    private fun ceilDiv(a: Long, b: Long) = (a + b - 1) / b
}
