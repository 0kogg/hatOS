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
 * Google Contacts list metrics measured on the API 36 seeded reference
 * capture at 420dpi: all three seeded avatars share the teal fill
 * #4ECDE6 with a white initial (glyph cap height 59px in a 102px circle,
 * scaled to 28sp); section pitch is 231px = 88dp = 32dp letter header +
 * 56dp row (the pinned AOSP 48dp header does not apply to this surface);
 * letter glyphs measure 21px cap height (12sp).
 */
object ContactsTokens {
    /** Contact avatar fill (no-photo contacts in the reference capture). */
    val AVATAR_COLOR = Color(0xFF4ECDE6)

    /** Avatar initial font size. */
    const val AVATAR_INITIAL_FONT_SP = 28f

    /** Letter section header height. */
    const val SECTION_HEADER_HEIGHT_DP = 32f

    /** Letter section header font size. */
    const val SECTION_LETTER_FONT_SP = 12f

    /** Detail-screen avatar diameter (measured 477px at 420dpi). */
    const val DETAIL_AVATAR_DP = 182f

    /** Detail-screen avatar initial font size (measured 190px cap height). */
    const val DETAIL_INITIAL_FONT_SP = 100f
}
