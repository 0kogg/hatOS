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
 * Google Camera bottom-bar metrics from Pixel Camera 9.8.102.738511538.14
 * (APKMirror `com.google.android.GoogleCamera`, Android 15+; research-only
 * bundle deleted after recording — see PORTING.md):
 * `bottom_bar_height` 200dp, `bottom_bar_content_size` 80dp (shutter),
 * `bottom_bar_side_button_diameter` 52dp, `capture_preview_image_width/height`
 * 56dp. Ring/inner shutter proportions are preview visual approximations of
 * the reference ring shutter (no dimen found at the pinned revision of the
 * 9.8 resources).
 */
object CameraTokens {
    const val SHUTTER_SIZE_DP = 80f
    const val SHUTTER_INNER_DP = 62f
    const val SHUTTER_RING_STROKE_DP = 4f
    const val SIDE_BUTTON_DP = 52f
    const val BOTTOM_BAR_HEIGHT_DP = 200f
    const val CAPTURE_PREVIEW_DP = 56f
}
