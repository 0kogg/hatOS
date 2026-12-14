/*
 * Copyright (C) 2025-2026 The Android Open Source Project
 * Modified for HUI OS (`:hui-tokens`).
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

package com.hui.tokens.dimen

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Android configuration qualifier state (Section 3 reference profile & secondary verification profiles).
 * Primary: Google Pixel 10 (`1080 x 2424 px`, ~422 ppi / 420dpi-class = `2.625f` density -> `411.4 x 923.4 dp`, 120 Hz).
 */
@Immutable
data class UiConfiguration(
    val deviceName: String = "Pixel 10",
    val widthPx: Int = 1080,
    val heightPx: Int = 2424,
    val density: Float = 2.625f,
    val fontScale: Float = 1.0f,
    val displayScale: Float = 1.0f,
    val refreshRateHz: Int = 120,
    val isNightMode: Boolean = false,
    val isRtl: Boolean = false,
    val isLandscape: Boolean = false,
    val gestureNav: Boolean = true,
) {
    val effectiveDensity: Float get() = density * displayScale
    val orientedWidthPx: Int get() = if (isLandscape) maxOf(widthPx, heightPx) else widthPx
    val orientedHeightPx: Int get() = if (isLandscape) minOf(widthPx, heightPx) else heightPx
    val screenWidthDp: Float get() = orientedWidthPx / effectiveDensity
    val screenHeightDp: Float get() = orientedHeightPx / effectiveDensity

    companion object {
        val Pixel10Primary = UiConfiguration()
        val Pixel10ProXl = UiConfiguration(
            deviceName = "Pixel 10 Pro XL",
            widthPx = 1344,
            heightPx = 2992,
            density = 3.0f,
        )
    }
}

val LocalUiConfig = staticCompositionLocalOf { UiConfiguration.Pixel10Primary }

/**
 * Exact AOSP QPR2 Quick Settings & Shade dimens + config flags
 * (source: `packages/SystemUI/res/values/shade_dimens.xml` & `shade_config.xml`, `android17-qpr2-release`).
 */
object ShadeDimens {
    val OverlayPanelMaxWidth: Dp = 600.dp
    val OverlayPanelMarginHorizontal: Dp = 0.dp
    val OverlayPanelMarginFromMiddle: Dp = 8.dp
    val OverlayPanelShapeRadius: Dp = 46.dp

    // Common QS tile geometry (CommonTile / shade_dimens.xml lines 37-46)
    val CommonTileActiveIconCornerRadius: Dp = 16.dp
    val CommonTileActiveCornerRadius: Dp = 24.dp
    val CommonTileInactiveCornerRadius: Dp = 50.dp
    val CommonTileDualTargetEndPadding: Dp = 8.dp
    val CommonTileIconSize: Dp = 32.dp
    val CommonTileLargeIconSize: Dp = 28.dp
    val CommonTileStartPadding: Dp = 8.dp
    val CommonTileHeight: Dp = 72.dp
    val CommonTileToggleTargetSize: Dp = 56.dp

    // Brightness slider tokens (shade_dimens.xml lines 49-56 & PlatformSlider)
    val BrightnessIconSize: Dp = 28.dp
    val BrightnessThumbHeight: Dp = 52.dp
    val BrightnessThumbWidth: Dp = 4.dp
    val BrightnessTrackHeight: Dp = 40.dp
    val BrightnessVerticalPadding: Dp = 6.dp
    val BrightnessRoundedCorner: Dp = 24.dp

    // Shade paddings & toolbar
    val LayoutHorizontalPadding: Dp = 16.dp
    val LayoutVerticalPadding: Dp = 16.dp
    val ToolbarHeight: Dp = 48.dp
    val ToolbarBottomPadding: Dp = 8.dp
    val ToolbarButtonColoredSize: Dp = 36.dp
    val ToolbarButtonIconSize: Dp = 24.dp
    val ToolbarButtonSize: Dp = 48.dp
}

object ShadeConfig {
    // packages/SystemUI/res/values/shade_config.xml (android17-qpr2-release)
    const val IsFullWidthShade = true
    const val DualShadeEnabledByDefault = true
    const val InvocationGestureSplitRatio = 0.75f
}

/**
 * Exact framework dimens from `frameworks/base/core/res/res/values/dimens_material.xml` & `dimens.xml`.
 */
object SystemDimens {
    val ActionBarHeight: Dp = 56.dp
    val ActionBarContentInset: Dp = 16.dp
    val ActionBarContentInsetWithNav: Dp = 72.dp
    val ActionButtonMinWidth: Dp = 48.dp
    val ActionButtonMinHeight: Dp = 48.dp
}
