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

package com.hui.tokens.clock

/**
 * Google Clock (Pixel) alarm-list card metrics.
 *
 * Sources (factual values only):
 * - `alarm_fragment_recycler_view_padding_horizontal` 16dp and
 *   `gm3_sys_shape_corner_value_extra_large` 28dp from Google Clock 9.3
 *   (1003616371, 480-640dpi) `resources.arsc` (APKMirror, research-only;
 *   no resources copied into this repository).
 * - Reference capture measurements at 420dpi (2.625 density): card corner
 *   radius ~28dp, inter-card gap 8dp, time glyphs 35.4dp cap height (48sp
 *   scaled against the 36sp DeskClock render), AM/PM glyphs ~40% of digit
 *   cap height (20sp), days glyphs 11.4dp cap height (16sp), FAB diameter
 *   250px = 95.2dp (96dp, also the stopwatch FAB size verified in batch 59).
 */
object ClockAlarmTokens {
    /** Card corner radius (extra-large shape). */
    const val CARD_CORNER_DP = 28f

    /** Alarm list horizontal padding around the cards. */
    const val LIST_HORIZONTAL_PADDING_DP = 16f

    /** Vertical gap between stacked alarm cards. */
    const val CARD_GAP_DP = 8f

    /** Card content horizontal padding (measured text inset ~19-21dp). */
    const val CONTENT_HORIZONTAL_PADDING_DP = 20f

    /** Card content top padding (above the time row). */
    const val CONTENT_TOP_PADDING_DP = 20f

    /** Card content bottom padding (below the days/switch row). */
    const val CONTENT_BOTTOM_PADDING_DP = 16f

    /** Alarm time font size. */
    const val TIME_FONT_SP = 48f

    /** AM/PM suffix font size (baseline-aligned, smaller span). */
    const val AMPM_FONT_SP = 20f

    /** Days/label line font size. */
    const val DAYS_FONT_SP = 16f

    /** Expand chevron container size in the card corner. */
    const val CHEVRON_CONTAINER_DP = 36f

    /** Alarm-tab FAB diameter (circular). */
    const val FAB_SIZE_DP = 96f

    /**
     * FAB bottom padding from the Clock content-box bottom. The previous 56dp
     * FAB used 104dp and its center matched the reference (1982px at 420dpi);
     * -20dp (radius delta to the 96dp FAB) preserves that center.
     */
    const val FAB_BOTTOM_PADDING_DP = 84f

    /**
     * Alarm list top padding: measured title-to-card gap 32.8dp at 420dpi
     * (title bottom padding 8dp + this 18dp + ~7dp glyph leading).
     */
    const val LIST_TOP_PADDING_DP = 18f
}

/**
 * Google Clock timer setup-pad metrics, measured on the API 36 reference
 * capture at 420dpi: key chord 265px = 101dp diameter (centers at
 * 264/540/815px, pitch 275px = 105dp, gaps ~10px = 4dp), digit glyphs
 * 63px cap height vs 49px for the previous 26sp render (scaled to 34sp).
 * Supersedes the batch-59 scan (80dp) whose chord was taken off-center.
 */
object ClockTimerTokens {
    /** Circular digit-key diameter. */
    const val KEY_SIZE_DP = 101f

    /** Gap between keys (105dp pitch - 101dp diameter). */
    const val KEY_GAP_DP = 4f

    /** Digit-key label font size. */
    const val KEY_FONT_SP = 34f

    /** Vertical padding applied above and below each key row (gap/2 each side). */
    const val KEY_ROW_PADDING_DP = 2f

    /**
     * Spacer above the h/m/s display. Measured: reference display glyphs sit
     * 33px (12.6dp) lower than the previous 48dp spacer produced at 420dpi.
     */
    const val PAD_TOP_SPACER_DP = 60f

    /**
     * Spacer between the display and the first key row. Measured: reference
     * display-bottom to first-row-center is 292px vs 249px previously (+16dp).
     */
    const val DISPLAY_TO_PAD_SPACER_DP = 48f
}

/**
 * Google Clock stopwatch metrics, measured on the API 36 reference capture
 * at 420dpi: ring stroke 25px = 10dp (left edge span), ring top 637px
 * (previous 160dp spacer placed it 30px low), FAB top-to-ring-bottom gap
 * 383px = 146dp (previous 103dp spacer), seconds glyphs 89px cap height vs
 * 76px at 40sp (scaled to 47sp, same ink color as minutes #E2E2E9), play
 * glyph ink 27x34px (previous 40dp symbol rendered 44x54px ink).
 */
object ClockStopwatchTokens {
    /** Ring diameter (837px at 420dpi = 319dp; batch-59 measurement 318dp). */
    const val RING_SIZE_DP = 318f

    /** Ring stroke width. */
    const val RING_STROKE_DP = 10f

    /** Spacer above the ring. */
    const val TOP_SPACER_DP = 149f

    /** Spacer between ring bottom and the FAB row. */
    const val FAB_GAP_DP = 146f

    /** Seconds font size. */
    const val SECONDS_FONT_SP = 47f

    /** Centiseconds span size when running. */
    const val CENTIS_FONT_SP = 28f

    /** Play/pause FAB icon size. */
    const val FAB_ICON_DP = 28f
}
