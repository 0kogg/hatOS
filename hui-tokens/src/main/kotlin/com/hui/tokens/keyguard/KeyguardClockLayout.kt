package com.hui.tokens.keyguard

import kotlin.math.max

/**
 * Pure layout math of the large Flex clock (hour row over minute row).
 *
 * Ported (algorithm only) from `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 * `packages/SystemUI/customization/src/com/android/systemui/shared/clocks/view/FlexClockViewGroup.kt`
 * (`calculateSize`, `getChildFrame`, `stepAnimationDelays`, `offsetGlyphsForStepClockAnimation`).
 */
object KeyguardClockLayout {
    data class Size(val w: Float, val h: Float)
    data class Frame(val left: Float, val top: Float, val w: Float, val h: Float)

    /** Digit slots in draw order: hour first, hour second, minute first, minute second. */
    const val DIGIT_COUNT = 4

    /** maxChildSize * (xScale, 2) + (0, yBuffer); xScale is 1 for digit pairs (<4 children) and 2 for single digits. */
    fun groupSize(childSizes: List<Size>, yBufferPx: Float): Size {
        val maxW = childSizes.maxOf { it.w }
        val maxH = childSizes.maxOf { it.h }
        val xScale = if (childSizes.size < DIGIT_COUNT) 1f else 2f
        return Size(maxW * xScale, maxH * 2f + yBufferPx)
    }

    /**
     * getChildFrame for each child. [childSizes] has 4 entries (single digits) or 2 (hour pair, minute pair).
     * Each child is centred in its max-sized cell; the minute row sits one max height plus [yBufferPx] below.
     */
    fun childFrames(childSizes: List<Size>, yBufferPx: Float): List<Frame> {
        val maxW = childSizes.maxOf { it.w }
        val maxH = childSizes.maxOf { it.h }
        val measuredWidth = groupSize(childSizes, yBufferPx).w
        val midX = if (childSizes.size < DIGIT_COUNT) measuredWidth / 2f else measuredWidth / 4f
        return childSizes.mapIndexed { i, s ->
            val column = if (childSizes.size < DIGIT_COUNT) 0 else i % 2
            val row = if (childSizes.size < DIGIT_COUNT) i else i / 2
            val x = column * maxW + midX - s.w / 2f
            val y = row * (maxH + yBufferPx) + (maxH - s.h) / 2f
            Frame(x, y, s.w, s.h)
        }
    }

    private fun delays(order: List<Int>, scale: Float) = order.map { it * 0.033f * scale }

    /**
     * Per-digit x offset during the step clock animation (compose variant, `offsetGlyphsForStepClockAnimation(startX,endX,progress)`).
     * [easing] is applied by the caller where the view version uses STEP_INTERPOLATOR; the compose variant is linear.
     */
    fun flexiStepOffsets(startX: Float, endX: Float, progress: Float): List<Float> {
        if (progress <= 0f || progress >= 1f) return List(DIGIT_COUNT) { 0f }
        val currentX = startX + (endX - startX) * progress
        val translation = endX - startX
        val d = if (translation > 0) delays(listOf(1, 0, 3, 2), 2f) else delays(listOf(0, 1, 2, 3), 2f)
        val animTime = 1f - delays(listOf(0, 1, 2, 3), 2f).max()
        return d.map { delay ->
            val f = ((progress - delay) / animTime).coerceIn(0f, 1f) // constrainedMap(0,1,delay,delay+time,progress)
            translation * f + startX - currentX
        }
    }

    /** Used for tests / callers needing the largest child dimension. */
    fun maxDimension(sizes: List<Size>): Float = sizes.fold(0f) { m, s -> max(m, max(s.w, s.h)) }
}
