/*
 * Copyright (C) 2026 The Android Open Source Project / hatOS
 *
 * Ported from AOSP SystemUI Keyguard & Bouncer Compose features (android17-qpr2-release)
 * Licensed under the Apache License, Version 2.0 (the "License");
 * modified for hatOS.
 */
package com.hui.systemui.tokens

import androidx.compose.ui.unit.dp

/**
 * Keyguard Lockscreen, FlexClock, Quick Affordance, Indication, and UDFPS tokens.
 * Sources (android17-qpr2-release):
 * - frameworks/base/packages/SystemUI/res/values/dimens.xml
 * - frameworks/base/packages/SystemUI/customization/src/com/android/systemui/shared/clocks/controller/FlexClockController.kt
 */
object KeyguardLayoutTokens {
    val clockTopMargin = 18.dp
    val clockSwitchYShift = 14.dp
    const val LARGE_CLOCK_SP = 148f
    // Reference-measured (API 36 keyguard capture bounds 299px line height @420dpi ≈ 96sp);
    // pinned FlexClock sizes live in clock-plugin configs not yet extracted — see FIDELITY batch 30.
    const val SMALL_CLOCK_SP = 96f
    const val AOD_CLOCK_SP = 64f
    const val AOD_CLOCK_ALPHA = 0.65f

    val affordanceWidth = 48.dp
    val affordanceHeight = 48.dp
    val affordanceRadius = 24.dp
    val affordancePadding = 12.dp
    val affordanceHorizontalOffset = 16.dp
    val affordanceVerticalOffset = 32.dp

    val indicationBottomPadding = 16.dp
    val indicationMarginBottom = 32.dp
    val indicationAreaPadding = 82.dp

    val udfpsButtonSize = 64.dp
    val udfpsIconSize = 36.dp
}

/**
 * PIN, Pattern, and Password Bouncer tokens.
 * Sources (android17-qpr2-release):
 * - packages/SystemUI/compose/features/src/com/android/systemui/bouncer/ui/composable/PinBouncer.kt
 * - packages/SystemUI/compose/features/src/com/android/systemui/bouncer/ui/composable/PinInputDisplay.kt
 * - packages/SystemUI/compose/features/src/com/android/systemui/bouncer/ui/composable/PatternBouncer.kt
 */
object BouncerTokens {
    const val PIN_COLUMNS = 3
    val pinButtonMaxSize = 84.dp
    const val PIN_ERROR_SHRINK_FACTOR = 67f / 84f
    const val PIN_ERROR_SHRINK_MS = 50
    const val PIN_ERROR_STAGGER_DELAY_MS = 33
    const val PIN_ERROR_REVERT_MS = 617

    const val PIN_PRESSED_DURATION_MS = 100
    const val PIN_RELEASED_DURATION_MS = 420
    const val PIN_REST_CORNER_FRACTION = 0.50f
    const val PIN_PRESSED_CORNER_FRACTION = 0.25f

    val pinInputShapeSize = 20.dp
    val pinInputRowHeight = 40.dp
    val pinInputGap = 12.dp
    const val PIN_INPUT_SHIFT_MS = 250
    const val PIN_DISMISS_STAGGER_DELAY_MS = 33

    val patternDotDiameter = 16.dp
    val patternSelectedDotDiameter = 24.dp
    val patternLineStrokeWidth = 28.dp
    const val PATTERN_DOT_REACTION_MS = 83
    const val PATTERN_DOT_RETRACT_MS = 750
    const val PATTERN_FAILURE_SCALE_FACTOR = 0.81f
}
