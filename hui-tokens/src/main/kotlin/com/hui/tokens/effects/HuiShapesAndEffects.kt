/*
 * Copyright (C) 2022-2026 The Android Open Source Project
 * Modified for hatOS (`:hui-tokens`).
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

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hui.tokens.motion.HuiMotionTokens
import com.hui.tokens.motion.LocalAnimScale

/**
 * Port of AOSP M3 Expressive, SystemUI, and Spa shape, state layer, elevation, and real-time blur tokens:
 * - `androidx.compose.material3.tokens.ShapeTokens` (`4 / 8 / 12 / 16 / 20 / 28 / 32 / 48 dp`)
 * - `packages/SettingsLib/Spa/spa/src/com/android/settingslib/spa/framework/theme/{SettingsShape.kt, SettingsRadius.kt}`
 * - `packages/SystemUI/res/values/{dimens.xml, shade_dimens.xml, colors.xml}`
 * - `packages/SystemUI/src/com/android/systemui/statusbar/BlurUtils.kt`
 * - `packages/SystemUI/compose/features/src/com/android/systemui/blur/ui/composable/ComposeBlurUtils.kt`
 * (`android17-qpr2-release`).
 */
object HuiShapes {
    // ShapeTokens corner values (dp)
    val NoneValue: Dp = 0.dp
    val ExtraSmallValue: Dp = 4.dp
    val SmallValue: Dp = 8.dp
    val MediumValue: Dp = 12.dp
    val LargeValue: Dp = 16.dp
    val LargeIncreasedValue: Dp = 20.dp
    val ExtraLargeValue: Dp = 28.dp
    val ExtraLargeIncreasedValue: Dp = 32.dp
    val ExtraExtraLargeValue: Dp = 48.dp
    val PanelExtraLargeValue: Dp = 46.dp // shade_dimens.xml: overlay_panel_shape_radius

    val CornerNone: Shape = RectangleShape
    val ExtraSmall = RoundedCornerShape(ExtraSmallValue)
    val Small = RoundedCornerShape(SmallValue)
    val Medium = RoundedCornerShape(MediumValue)
    val MediumLarge = RoundedCornerShape(LargeValue)
    val Large = RoundedCornerShape(LargeValue)
    val LargeIncreased = RoundedCornerShape(LargeIncreasedValue)
    val ExtraLarge = RoundedCornerShape(ExtraLargeValue)
    val ExtraLargeIncreased = RoundedCornerShape(ExtraLargeIncreasedValue)
    val ExtraExtraLarge = RoundedCornerShape(ExtraExtraLargeValue)
    val PanelExtraLarge = RoundedCornerShape(PanelExtraLargeValue)
    val PanelBottomExtraLarge = RoundedCornerShape(bottomStart = PanelExtraLargeValue, bottomEnd = PanelExtraLargeValue)
    val Full = CircleShape

    // Directional variants from ShapeTokens
    val ExtraSmallTop = RoundedCornerShape(topStart = ExtraSmallValue, topEnd = ExtraSmallValue, bottomEnd = 0.dp, bottomStart = 0.dp)
    val LargeTop = RoundedCornerShape(topStart = LargeValue, topEnd = LargeValue, bottomEnd = 0.dp, bottomStart = 0.dp)
    val LargeStart = RoundedCornerShape(topStart = LargeValue, topEnd = 0.dp, bottomEnd = 0.dp, bottomStart = LargeValue)
    val LargeEnd = RoundedCornerShape(topStart = 0.dp, topEnd = LargeValue, bottomEnd = LargeValue, bottomStart = 0.dp)
    val ExtraLargeTop = RoundedCornerShape(topStart = ExtraLargeValue, topEnd = ExtraLargeValue, bottomEnd = 0.dp, bottomStart = 0.dp)

    val platformShapes = Shapes(
        extraSmall = ExtraSmall,
        small = Small,
        medium = Medium,
        large = Large,
        extraLarge = ExtraLarge,
    )
}

/**
 * Port of `SettingsRadius` & `SettingsShape` from `packages/SettingsLib/Spa` (`android17-qpr2-release`).
 */
object SpaSettingsShapes {
    val RadiusNone: Dp = 0.dp
    val RadiusExtraSmall2: Dp = 4.dp
    val RadiusMedium: Dp = 12.dp
    val RadiusLarge1: Dp = 16.dp
    val RadiusLarge2: Dp = 20.dp
    val RadiusLarge3: Dp = 24.dp
    val RadiusExtraLarge1: Dp = 28.dp

    val CornerFull = CircleShape
    val CornerExtraSmall2 = RoundedCornerShape(RadiusExtraSmall2)
    val CornerMedium = RoundedCornerShape(RadiusMedium)
    val CornerLarge1 = RoundedCornerShape(RadiusLarge1)
    val CornerLarge2 = RoundedCornerShape(RadiusLarge2)
    val CornerLarge3 = RoundedCornerShape(RadiusLarge3)
    val CornerExtraLarge1 = RoundedCornerShape(RadiusExtraLarge1)
}

/**
 * Morphs a corner radius with Material 3 Expressive spatial spring timing (matching `TileDefaults.animateShapeAsState`).
 */
@Composable
fun animateExpressiveCornerShapeAsState(
    targetRadius: Dp,
    label: String = "ExpressiveCornerShape",
    fast: Boolean = true,
): State<RoundedCornerShape> {
    val animScale = LocalAnimScale.current
    val spec = if (fast) {
        HuiMotionTokens.expressiveFastSpatial<Dp>(animScale)
    } else {
        HuiMotionTokens.expressiveDefaultSpatial<Dp>(animScale)
    }
    val animatedCornerRadius by animateDpAsState(targetValue = targetRadius, animationSpec = spec, label = label)
    return remember {
        val corner = object : CornerSize {
            override fun toPx(shapeSize: Size, density: Density): Float = with(density) { animatedCornerRadius.toPx() }
        }
        mutableStateOf(RoundedCornerShape(corner))
    }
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
    // keyguard_shortcuts_blur_radius: AOSP 34dp; Google System UI 17 (Pixel) overrides it to 15dp (PORTING.md)
    val KeyguardShortcutsBlurRadius: Dp = 15.dp
    val FingerprintIconBlurRadius: Dp = 34.dp
    val NotificationBackgroundBlurRadius: Dp = 34.dp
    val DreamOverlayAnimBlurRadius: Dp = 50.dp
    const val ScrimFallbackAlpha: Float = 0.88f

    /** Mirrors `BlurUtils.blurRadiusOfRatio(ratio)`: returns 0 when `ratio <= 0f`. */
    fun blurRadiusOfRatio(
        ratio: Float,
        minRadiusPx: Float = MinWindowBlurRadiusPx,
        maxRadiusPx: Float = MaxWindowBlurRadiusPx,
    ): Float {
        val clamped = ratio.coerceIn(0f, 1f)
        if (clamped == 0f) return 0f
        return minRadiusPx + (maxRadiusPx - minRadiusPx) * clamped
    }

    /** Mirrors `BlurUtils.blurRadiusOfRatioForAod(ratio)`: halves max radius for AOD transition. */
    fun blurRadiusOfRatioForAod(
        ratio: Float,
        minRadiusPx: Float = MinWindowBlurRadiusPx,
        maxRadiusPx: Float = MaxWindowBlurRadiusPx,
    ): Float {
        val clamped = ratio.coerceIn(0f, 1f)
        if (clamped == 0f) return 0f
        return minRadiusPx + ((maxRadiusPx * 0.5f) - minRadiusPx) * clamped
    }

    /** Shade Dp blur helper with accessibility/fallback gate (`supportsBlur == false` -> `0.dp`). */
    fun shadeBlurRadiusDp(
        progress: Float,
        maxRadiusDp: Dp = MaxShadeWindowBlurRadius,
        supportsBlur: Boolean = true,
    ): Dp {
        if (!supportsBlur) return 0.dp
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped == 0f) return 0.dp
        return maxRadiusDp * clamped
    }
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

/**
 * Applies `BlurEffect` when `supportsBlur` is true, or falls back to a solid/translucent scrim tint
 * when real-time blur is disabled (e.g. battery saver / high contrast / reduce transparency).
 */
@Composable
fun Modifier.aospSurfaceBlur(
    progressProvider: () -> Float,
    maxRadiusDp: Dp = BlurTokens.MaxShadeWindowBlurRadius,
    supportsBlur: Boolean = true,
    fallbackScrimColor: Color = Color.Black,
): Modifier {
    val progress = progressProvider().coerceIn(0f, 1f)
    return if (supportsBlur && progress > 0f) {
        val blurPx = with(androidx.compose.ui.platform.LocalDensity.current) {
            (maxRadiusDp * progress).toPx()
        }
        this.aospBlur { blurPx }
    } else if (!supportsBlur && progress > 0f) {
        this.background(fallbackScrimColor.copy(alpha = 0.45f * progress))
    } else {
        this
    }
}
