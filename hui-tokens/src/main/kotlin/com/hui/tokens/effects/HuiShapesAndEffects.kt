/*
 * Copyright (C) 2022-2026 The Android Open Source Project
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

package com.hui.tokens.effects

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Port of AOSP shape, state layer, elevation, and real-time blur tokens:
 * - `packages/SystemUI/res/values/dimens.xml`
 * - `packages/SystemUI/res/values/shade_dimens.xml`
 * - `frameworks/base/packages/SettingsLib/Spa/.../SettingsShape.kt`
 * - `packages/SystemUI/compose/features/src/com/android/systemui/blur/ui/composable/ComposeBlurUtils.kt`
 * (`android17-qpr2-release`).
 */
object HuiShapes {
    // M3 baseline + Expressive shapes
    val ExtraSmall = RoundedCornerShape(4.dp)
    val Small = RoundedCornerShape(8.dp)
    val Medium = RoundedCornerShape(12.dp)
    val MediumLarge = RoundedCornerShape(16.dp)
    val Large = RoundedCornerShape(24.dp)
    val ExtraLarge = RoundedCornerShape(28.dp)
    val PanelExtraLarge = RoundedCornerShape(46.dp) // shade_dimens.xml: overlay_panel_shape_radius

    val platformShapes = Shapes(
        extraSmall = ExtraSmall,
        small = Small,
        medium = Medium,
        large = Large,
        extraLarge = ExtraLarge,
    )
}

object StateLayerTokens {
    const val HoverOpacity = 0.08f
    const val FocusOpacity = 0.10f
    const val PressedOpacity = 0.10f
    const val DraggedOpacity = 0.16f
    const val DisabledContainerOpacity = 0.12f
    const val DisabledContentOpacity = 0.38f

    // SystemUI colors.xml lines 88-91
    val NotificationRippleUntinted = Color(0x28000000)
    val NotificationRippleTinted = Color(0x30FFFFFF)
}

object BlurTokens {
    // packages/SystemUI/res/values/dimens.xml
    const val MinWindowBlurRadiusPx: Float = 1f
    const val MaxWindowBlurRadiusPx: Float = 23f
    val MaxShadeWindowBlurRadius: Dp = 34.dp
    val BottomSheetBlurRadius: Dp = 34.dp
    val GlobalActionsBlurRadius: Dp = 34.dp
    val VolumeDialogSurfaceBlurRadius: Dp = 34.dp
    val KeyguardShortcutsBlurRadius: Dp = 34.dp
    val FingerprintIconBlurRadius: Dp = 34.dp
    val NotificationBackgroundBlurRadius: Dp = 34.dp
    val DreamOverlayAnimBlurRadius: Dp = 50.dp
}

/**
 * Port of `ComposeBlurUtils.kt` (`Modifier.blur(trackName, radiusProvider)`):
 * applies Skia `BlurEffect(radius, radius)` when `radius > 0f`, avoiding recompositions during animation.
 */
@Composable
fun Modifier.aospBlur(radiusProvider: () -> Float): Modifier = this then remember(radiusProvider) {
    Modifier.graphicsLayer {
        val r = radiusProvider()
        this.renderEffect = if (r > 0f) BlurEffect(r, r) else null
    }
}
