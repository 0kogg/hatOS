package com.hui.tokens.keyguard

/**
 * AOD burn-in prevention movement.
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 *  - `src/com/android/systemui/doze/util/BurnInHelper.kt` (zigzag, periods, `getBurnInScale` base 0.75 + zigzag(0.2, 181)),
 *  - `src/com/android/systemui/keyguard/domain/interactor/BurnInInteractor.kt` (`burnIn`: x = offset(maxX), y = offset(maxY) * 2 - maxY),
 *  - `src/com/android/systemui/keyguard/ui/viewmodel/AodBurnInViewModel.kt` (lerp by FAST_OUT_SLOW_IN transition value, scale lerp to MAX_LARGE_CLOCK_SCALE, `max(topInset - minViewY, y)`),
 *  - `src/com/android/systemui/keyguard/shared/model/BurnInModel.kt` (`MAX_LARGE_CLOCK_SCALE` = 0.9),
 *  - `packages/SystemUI/res/values/dimens.xml` (`burn_in_prevention_offset_x` 8dp, `burn_in_prevention_offset_y` 50dp, `burn_in_prevention_offset_y_clock` 42dp).
 */
object AodBurnInTokens {
    const val OFFSET_X_DP = 8f
    const val OFFSET_Y_DP = 50f
    const val OFFSET_Y_CLOCK_DP = 42f           // used by the legacy clock-view path; not consumed here
    const val PERIOD_X = 43f
    const val PERIOD_Y = 271f
    const val PERIOD_SCALE = 181f
    const val PERIOD_PROGRESS = 89f
    const val BASE_SCALE = 0.75f
    const val SCALE_AMPLITUDE = 0.2f
    const val MAX_LARGE_CLOCK_SCALE = 0.9f
    private const val MILLIS_PER_MINUTE = 1000 * 60f

    private fun zigzag(x: Float, amplitude: Float, period: Float): Float {
        val xprime = x % period / (period / 2)
        val t = if (xprime <= 1) xprime else 2 - xprime
        return amplitude * t // MathUtils.lerp(0, amplitude, t)
    }

    /** BurnInHelper.getBurnInOffset: truncated to Int like the source. */
    fun offsetPx(epochMillis: Long, amplitudePx: Int, xAxis: Boolean): Int =
        zigzag(epochMillis / MILLIS_PER_MINUTE, amplitudePx.toFloat(), if (xAxis) PERIOD_X else PERIOD_Y).toInt()

    fun burnInScale(epochMillis: Long): Float = BASE_SCALE + zigzag(epochMillis / MILLIS_PER_MINUTE, SCALE_AMPLITUDE, PERIOD_SCALE)

    data class Movement(val translationX: Int, val translationY: Int, val scale: Float)

    /**
     * AodBurnInViewModel.burnIn for a transition value [interpolated] (FAST_OUT_SLOW_IN applied: 1 = fully AOD).
     * [topInsetPx] - [minViewYPx] is the floor on y (`max(topInset - minViewY, burnInY)`).
     */
    fun movement(epochMillis: Long, density: Float, interpolated: Float = 1f, topInsetPx: Int = 0, minViewYPx: Int = 0): Movement {
        val maxX = (OFFSET_X_DP * density).toInt()   // getDimensionPixelSize truncates/rounds; kept as toInt
        val maxY = (OFFSET_Y_DP * density).toInt()
        val x = offsetPx(epochMillis, maxX, true)
        val y = offsetPx(epochMillis, maxY, false) * 2 - maxY
        val burnInY = (y * interpolated).toInt()
        val scale = burnInScale(epochMillis).let { it + (MAX_LARGE_CLOCK_SCALE - it) * (1f - interpolated) }
        return Movement((x * interpolated).toInt(), maxOf(topInsetPx - minViewYPx, burnInY), scale)
    }
}
