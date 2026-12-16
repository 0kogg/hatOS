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

import androidx.compose.ui.graphics.Color

/**
 * Google Files category-chip icon colors, sampled from the API 36 reference
 * capture at 420dpi (dominant saturated pixels in the chip row): Images
 * #EA4335, Audio #A142F4, Videos #34A853, Documents #24C1E0. These are
 * fixed category colors in Google Files, not dynamic-color roles.
 */
object FilesTokens {
    val IMAGES_ICON_COLOR = Color(0xFFEA4335)
    val AUDIO_ICON_COLOR = Color(0xFFA142F4)
    val VIDEOS_ICON_COLOR = Color(0xFF34A853)
    val DOCUMENTS_ICON_COLOR = Color(0xFF24C1E0)

    /** Chip leading-icon tint for a root id, or null for the default content color. */
    fun chipIconColor(rootId: String): Color? = when (rootId) {
        "images" -> IMAGES_ICON_COLOR
        "audio" -> AUDIO_ICON_COLOR
        "videos" -> VIDEOS_ICON_COLOR
        "documents" -> DOCUMENTS_ICON_COLOR
        else -> null
    }
}
