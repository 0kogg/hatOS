@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

/*
 * Copyright (C) 2022-2026 The Android Open Source Project
 * Modified for HUI OS (`:hui-tokens`) mirroring `PlatformTheme.kt` (`android17-qpr2-release`).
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

package com.hui.tokens

import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.hui.tokens.color.HuiDynamicColorEngine
import com.hui.tokens.color.HuiThemeStyle
import com.hui.tokens.color.LocalAndroidColors
import com.hui.tokens.dimen.LocalUiConfig
import com.hui.tokens.dimen.UiConfiguration
import com.hui.tokens.effects.HuiShapes
import com.hui.tokens.motion.HuiScaledExpressiveMotionScheme
import com.hui.tokens.motion.LocalAnimScale
import com.hui.tokens.type.HuiTypefaces

/**
 * Port of AOSP `PlatformTheme.kt` using real `HuiDynamicColorEngine`,
 * `HuiTypefaces`, `HuiShapes`, and scale-aware `HuiScaledExpressiveMotionScheme` (`MotionScheme.expressive()`).
 */
@Composable
fun HuiPlatformTheme(
    config: UiConfiguration = UiConfiguration.Pixel10Primary,
    seedColor: Color = HuiDynamicColorEngine.GoogleBlueSeed,
    themeStyle: HuiThemeStyle = HuiThemeStyle.TONAL_SPOT,
    contrastLevel: Double = 0.0,
    animationScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val resolved = remember(seedColor, config.isNightMode, themeStyle, contrastLevel) {
        HuiDynamicColorEngine.resolve(
            seedColor = seedColor,
            isDark = config.isNightMode,
            style = themeStyle,
            contrastLevel = contrastLevel,
        )
    }
    val typography = remember { HuiTypefaces.createPlatformTypography() }
    val motionScheme = remember(animationScale) { HuiScaledExpressiveMotionScheme(animationScale) }

    MaterialExpressiveTheme(
        colorScheme = resolved.colorScheme,
        motionScheme = motionScheme,
        shapes = HuiShapes.platformShapes,
        typography = typography,
    ) {
        CompositionLocalProvider(
            LocalUiConfig provides config,
            LocalAndroidColors provides resolved.androidColors,
            LocalAnimScale provides animationScale,
            content = content,
        )
    }
}
