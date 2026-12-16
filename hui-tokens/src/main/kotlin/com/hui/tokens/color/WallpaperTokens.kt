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

package com.hui.tokens.color

import androidx.compose.ui.graphics.Color

/**
 * Procedural wallpaper tokens shared by the launcher and keyguard.
 * Original gradient art authored for this preview; stock wallpaper photos are
 * proprietary and never committed (see Aurora BUG-080). The dark variant
 * (batch 49) matches the reference dark-photo luminance profile by design.
 */
object WallpaperTokens {
    val darkSeed = Color(0xFF3E4A63)
    val darkGradient = listOf(Color(0xFF101A2C), Color(0xFF070B14), Color(0xFF0B101C))
    val darkGlowTop = Color(0xFF2A3A56)
    val darkGlowBottom = Color(0xFF16233A)
    val darkGlowDeep = Color(0xFF0D1626)
    val darkPaletteSeeds = listOf(Color(0xFF3E4A63), Color(0xFF232F47), Color(0xFF101A2C), Color(0xFF8FA3C4))
}
