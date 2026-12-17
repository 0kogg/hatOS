/*
 * Copyright (C) 2024-2026 The Android Open Source Project
 * Modified for HUI OS (`:hui-tokens`) standalone JVM/Compose Multiplatform target.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.hui.tokens.apps

/**
 * Google Dialer keypad metrics measured on the API 36 reference capture at
 * 420dpi: digit glyphs 69px cap height (37sp at the observed cap ratio,
 * previous 28sp rendered 52px), key rows pitch 190px = 72.4dp (64dp pills
 * with 8dp vertical gaps, unchanged), Call pill 252x145px = 96x55dp
 * (previous minimum width 168dp). Panel/key fills are M3 roles
 * (`surfaceContainer` panel, `surfaceBright` pills) so the pills contrast
 * with the panel as in the reference (#EEEDF4 panel, #FAF8FF pills).
 */
object DialerTokens {
    /** Digit font size on the keypad keys. */
    const val KEY_FONT_SP = 37f

    /** Key pill height. */
    const val KEY_HEIGHT_DP = 64f

    /** Call pill width. */
    const val CALL_WIDTH_DP = 96f

    /** Call pill height. */
    const val CALL_HEIGHT_DP = 56f

    /**
     * Top padding above the backspace row (measured reference backspace zone
     * 153px from panel top to first pill). Combined with the reduced Call
     * top padding below, this moves digit rows +42px and the Call pill
     * +16px while keeping total panel height (bottom-anchored) near the
     * reference 1204px.
     */
    const val BACKSPACE_ROW_TOP_PADDING_DP = 16f

    /** Top padding above the Call pill row. */
    const val CALL_TOP_PADDING_DP = 2f

    /**
     * Bottom padding below the Call pill. The panel is bottom-anchored, so
     * this shifts the whole keypad block: 8dp lands digit rows, panel top
     * and the Call pill within ~8px of the reference measurements.
     */
    const val CALL_BOTTOM_PADDING_DP = 8f
}
