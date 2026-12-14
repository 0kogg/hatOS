/*
 * Copyright (C) 2021-2026 The Android Open Source Project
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

package com.hui.tokens.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.abs
import kotlin.math.roundToInt

val LocalAnimScale = staticCompositionLocalOf { 1f }

/**
 * Exact ports of AOSP interpolator XMLs in `frameworks/base/core/res/res/interpolator/` (`android17-qpr2-release`).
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

    // core/res/res/interpolator/fast_out_slow_in.xml
    val FastOutSlowIn: Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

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
 * AOSP duration & M3 Expressive spring tokens (`config.xml` lines `config_*AnimTime` + `MotionScheme.expressive()`).
 */
object HuiMotionTokens {
    // frameworks/base/core/res/res/values/config.xml
    const val SHORT_ANIM_TIME_MS = 200
    const val MEDIUM_ANIM_TIME_MS = 400
    const val LONG_ANIM_TIME_MS = 500

    fun scaledDuration(baseMs: Int, animScale: Float): Int =
        if (animScale <= 0f) 0 else (baseMs * animScale).roundToInt().coerceAtLeast(1)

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

    // M3 Expressive spatial & effects springs scaled by Developer Options animator duration scale
    fun <T> expressiveSpatial(
        dampingRatio: Float = 0.6f, // Expressive default spatial damping
        stiffness: Float = Spring.StiffnessMediumLow,
        animScale: Float = 1f,
    ): FiniteAnimationSpec<T> = if (animScale <= 0f) {
        snap()
    } else {
        val scaledStiffness = (stiffness / (animScale * animScale)).coerceIn(80f, 8000f)
        spring(dampingRatio = dampingRatio, stiffness = scaledStiffness)
    }

    fun <T> expressiveFastSpatial(animScale: Float = 1f): FiniteAnimationSpec<T> =
        expressiveSpatial(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium, animScale = animScale)

    fun <T> expressiveEffects(animScale: Float = 1f): FiniteAnimationSpec<T> =
        expressiveSpatial(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium, animScale = animScale)
}
