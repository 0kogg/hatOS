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
 * Google Messages conversation-list metrics, measured on the API 36
 * reference capture at 420dpi: avatar circle 104px = 40dp (the AOSP
 * Messaging 56dp icon does not apply to the Pixel surface), unread badge
 * 41px = 16dp, Start-chat FAB right margin 64px = 24dp, unknown-number
 * avatar fill sampled #FA903E. Header band and FAB/key colors use M3
 * surface roles (`surfaceContainer` band, `primaryContainer` FAB) whose
 * absolute values follow the dynamic-color seed (see FIDELITY batch 63).
 */
object MessagesTokens {
    /** Conversation avatar diameter. */
    const val AVATAR_SIZE_DP = 40f

    /** Avatar fill for conversations with no contact name (raw number). */
    val UNKNOWN_AVATAR_COLOR = Color(0xFFFA903E)

    /** Unread count badge diameter. */
    const val BADGE_SIZE_DP = 16f

    /** Start-chat FAB end (right) padding. */
    const val FAB_END_PADDING_DP = 24f
}
