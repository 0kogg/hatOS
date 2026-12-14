/*
 * Copyright (C) 2021-2026 The Android Open Source Project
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

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.tokens.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.approachLayout
import kotlin.math.abs
import kotlin.math.roundToInt

val LocalAnimScale = staticCompositionLocalOf { 1f }

/**
 * Exact ports of AOSP interpolators from:
 * - `frameworks/base/core/res/res/interpolator/{*.xml}` (`android17-qpr2-release`)
 * - `frameworks/base/packages/SystemUI/compose/core/src/com/android/compose/animation/Easings.kt`
 */
object AospInterpolators {
    // core/res/res/interpolator/emphasized_accelerate.xml
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    // core/res/res/interpolator/emphasized_decelerate.xml
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    // core/res/res/interpolator/standard.xml & aggressive_ease.xml
    val Standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val AggressiveEase: Easing = Standard

    // core/res/res/interpolator/standard_accelerate.xml
    val StandardAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)

    // core/res/res/interpolator/standard_decelerate.xml
    val StandardDecelerate: Easing = CubicBezierEasing(0f, 0f, 0f, 1f)

    // core/res/res/interpolator/fast_out_slow_in.xml & Easings.Legacy
    val FastOutSlowIn: Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val Legacy: Easing = FastOutSlowIn
    val LegacyAccelerate: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    val LegacyDecelerate: Easing = CubicBezierEasing(0f, 0f, 0.2f, 1f)

    // Easings.kt: Linear & PredictiveBack
    val Linear: Easing = LinearEasing
    val PredictiveBack: Easing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

    // core/res/res/interpolator/emphasized.xml & fast_out_extra_slow_in.xml:
    // pathData="M 0,0 C 0.05, 0, 0.133333, 0.06, 0.166666, 0.4 C 0.208333, 0.82, 0.25, 1, 1, 1"
    private val seg1 = TwoSegmentCubic(
        x0 = 0f, y0 = 0f,
        c1x = 0.05f, c1y = 0f,
        c2x = 0.133333f, c2y = 0.06f,
        x1 = 0.166666f, y1 = 0.4f,
    )
    private val seg2 = TwoSegmentCubic(
        x0 = 0.166666f, y0 = 0.4f,
        c1x = 0.208333f, c1y = 0.82f,
        c2x = 0.25f, c2y = 1f,
        x1 = 1f, y1 = 1f,
    )

    val Emphasized: Easing = Easing { x ->
        when {
            x <= 0f -> 0f
            x >= 1f -> 1f
            x <= 0.166666f -> seg1.evalForX(x)
            else -> seg2.evalForX(x)
        }
    }
    val FastOutExtraSlowIn: Easing = Emphasized

    private class TwoSegmentCubic(
        val x0: Float, val y0: Float,
        val c1x: Float, val c1y: Float,
        val c2x: Float, val c2y: Float,
        val x1: Float, val y1: Float,
    ) {
        private fun sampleX(t: Float): Float {
            val u = 1f - t
            return u * u * u * x0 + 3f * u * u * t * c1x + 3f * u * t * t * c2x + t * t * t * x1
        }

        private fun sampleY(t: Float): Float {
            val u = 1f - t
            return u * u * u * y0 + 3f * u * u * t * c1y + 3f * u * t * t * c2y + t * t * t * y1
        }

        fun evalForX(targetX: Float): Float {
            var lo = 0f
            var hi = 1f
            repeat(18) {
                val mid = (lo + hi) * 0.5f
                val x = sampleX(mid)
                if (abs(x - targetX) < 1e-5f) return sampleY(mid)
                if (x < targetX) lo = mid else hi = mid
            }
            return sampleY((lo + hi) * 0.5f)
        }
    }
}

/**
 * Source constants from `androidx.compose.material3.tokens.ExpressiveMotionTokens`
 * (used by AOSP `PlatformTheme.kt` `MotionScheme.expressive()`) and AOSP `config.xml` + `Bounceable.kt`.
 */
object HuiMotionTokens {
    // frameworks/base/core/res/res/values/config.xml
    const val SHORT_ANIM_TIME_MS = 200
    const val MEDIUM_ANIM_TIME_MS = 400
    const val LONG_ANIM_TIME_MS = 500

    // androidx.compose.material3.tokens.ExpressiveMotionTokens
    const val SPRING_DEFAULT_SPATIAL_DAMPING = 0.8f
    const val SPRING_DEFAULT_SPATIAL_STIFFNESS = 380.0f
    const val SPRING_FAST_SPATIAL_DAMPING = 0.6f
    const val SPRING_FAST_SPATIAL_STIFFNESS = 800.0f
    const val SPRING_SLOW_SPATIAL_DAMPING = 0.8f
    const val SPRING_SLOW_SPATIAL_STIFFNESS = 200.0f

    const val SPRING_DEFAULT_EFFECTS_DAMPING = 1.0f
    const val SPRING_DEFAULT_EFFECTS_STIFFNESS = 1600.0f
    const val SPRING_FAST_EFFECTS_DAMPING = 1.0f
    const val SPRING_FAST_EFFECTS_STIFFNESS = 3800.0f
    const val SPRING_SLOW_EFFECTS_DAMPING = 1.0f
    const val SPRING_SLOW_EFFECTS_STIFFNESS = 800.0f

    // packages/SystemUI/compose/core/src/com/android/compose/animation/Bounceable.kt
    const val BOUNCE_MINIMUM_RATIO = 0.75f
    const val BOUNCE_MAX_WAIT_TIME_MS = 1_000L

    fun scaledDuration(baseMs: Int, animScale: Float): Int =
        if (animScale <= 0f) 0 else (baseMs * animScale).roundToInt().coerceAtLeast(1)

    fun scaledStiffness(baseStiffness: Float, animScale: Float): Float =
        (baseStiffness / (animScale * animScale)).coerceIn(20f, 16000f)

    fun <T> aospTween(
        durationMs: Int = MEDIUM_ANIM_TIME_MS,
        easing: Easing = AospInterpolators.Emphasized,
        delayMs: Int = 0,
        animScale: Float = 1f,
    ): FiniteAnimationSpec<T> = if (animScale <= 0f) {
        snap()
    } else {
        tween(
            durationMillis = scaledDuration(durationMs, animScale),
            delayMillis = if (delayMs == 0) 0 else scaledDuration(delayMs, animScale),
            easing = easing,
        )
    }

    fun <T> expressiveSpring(
        dampingRatio: Float,
        stiffness: Float,
        animScale: Float = 1f,
        visibilityThreshold: T? = null,
    ): FiniteAnimationSpec<T> = if (animScale <= 0f) {
        snap()
    } else {
        spring(
            dampingRatio = dampingRatio,
            stiffness = scaledStiffness(stiffness, animScale),
            visibilityThreshold = visibilityThreshold,
        )
    }

    fun <T> expressiveDefaultSpatial(animScale: Float = 1f, visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        expressiveSpring(SPRING_DEFAULT_SPATIAL_DAMPING, SPRING_DEFAULT_SPATIAL_STIFFNESS, animScale, visibilityThreshold)

    fun <T> expressiveFastSpatial(animScale: Float = 1f, visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        expressiveSpring(SPRING_FAST_SPATIAL_DAMPING, SPRING_FAST_SPATIAL_STIFFNESS, animScale, visibilityThreshold)

    fun <T> expressiveSlowSpatial(animScale: Float = 1f, visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        expressiveSpring(SPRING_SLOW_SPATIAL_DAMPING, SPRING_SLOW_SPATIAL_STIFFNESS, animScale, visibilityThreshold)

    fun <T> expressiveDefaultEffects(animScale: Float = 1f, visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        expressiveSpring(SPRING_DEFAULT_EFFECTS_DAMPING, SPRING_DEFAULT_EFFECTS_STIFFNESS, animScale, visibilityThreshold)

    fun <T> expressiveFastEffects(animScale: Float = 1f, visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        expressiveSpring(SPRING_FAST_EFFECTS_DAMPING, SPRING_FAST_EFFECTS_STIFFNESS, animScale, visibilityThreshold)

    fun <T> expressiveSlowEffects(animScale: Float = 1f, visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        expressiveSpring(SPRING_SLOW_EFFECTS_DAMPING, SPRING_SLOW_EFFECTS_STIFFNESS, animScale, visibilityThreshold)

    fun <T> expressiveSpatial(
        dampingRatio: Float = SPRING_DEFAULT_SPATIAL_DAMPING,
        stiffness: Float = SPRING_DEFAULT_SPATIAL_STIFFNESS,
        animScale: Float = 1f,
    ): FiniteAnimationSpec<T> = expressiveSpring(dampingRatio, stiffness, animScale)

    fun <T> expressiveEffects(animScale: Float = 1f): FiniteAnimationSpec<T> =
        expressiveDefaultEffects(animScale)
}

/**
 * Port of AOSP `MotionScheme.expressive()` scaled dynamically by Developer Options `animScale`
 * (and collapsing cleanly to `snap()` when `animScale <= 0f`).
 */
@Immutable
class HuiScaledExpressiveMotionScheme(private val animScale: Float) : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> =
        HuiMotionTokens.expressiveDefaultSpatial(animScale)

    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> =
        HuiMotionTokens.expressiveFastSpatial(animScale)

    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> =
        HuiMotionTokens.expressiveSlowSpatial(animScale)

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> =
        HuiMotionTokens.expressiveDefaultEffects(animScale)

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> =
        HuiMotionTokens.expressiveFastEffects(animScale)

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> =
        HuiMotionTokens.expressiveSlowEffects(animScale)

    override fun equals(other: Any?): Boolean =
        other is HuiScaledExpressiveMotionScheme && other.animScale == animScale

    override fun hashCode(): Int = animScale.hashCode()
}

/**
 * Exact port of AOSP `SquishTile.kt`:
 * `packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/infinitegrid/SquishTile.kt` (`android17-qpr2-release`).
 */
fun Modifier.verticalSquish(squishiness: () -> Float): Modifier {
    return approachLayout(
        isMeasurementApproachInProgress = { squishiness() < 1f },
        approachMeasure = { measurable, constraints ->
            val squishinessValue = if (isLookingAhead) 1f else squishiness()
            if (squishinessValue == 1f) {
                return@approachLayout measurable.measure(constraints).run {
                    layout(width, height) { place(0, 0) }
                }
            }
            val expectedHeight = lookaheadSize.height
            val placeable = measurable.measure(lookaheadConstraints)
            val squishedHeight = (expectedHeight * squishinessValue).roundToInt()
            val scroll = (squishedHeight - expectedHeight) / 2
            layout(placeable.width, squishedHeight) { placeable.place(0, scroll) }
        },
    )
}
