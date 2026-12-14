/*
 * Copyright (C) 2022 The Android Open Source Project
 * Modified for HUI OS. Licensed under the Apache License, Version 2.0.
 * https://www.apache.org/licenses/LICENSE-2.0
 * Port of FontScaleConverterFactory / FontScaleConverterImpl; pinned source in reference/aosp.
 */
package com.hui.tokens.type

import androidx.compose.ui.unit.*
import kotlin.math.abs
import kotlin.math.sign

object AndroidFontScaling {
    private val fromSp = floatArrayOf(8f, 10f, 12f, 14f, 18f, 20f, 24f, 30f, 100f)
    private val tables = sortedMapOf(
        105 to floatArrayOf(8.4f, 10.5f, 12.6f, 14.8f, 18.6f, 20.6f, 24.4f, 30f, 100f),
        110 to floatArrayOf(8.8f, 11f, 13.2f, 15.6f, 19.2f, 21.2f, 24.8f, 30f, 100f),
        115 to floatArrayOf(9.2f, 11.5f, 13.8f, 16.4f, 19.8f, 21.8f, 25.2f, 30f, 100f),
        120 to floatArrayOf(9.6f, 12f, 14.4f, 17.2f, 20.4f, 22.4f, 25.6f, 30f, 100f),
        130 to floatArrayOf(10.4f, 13f, 15.6f, 18.8f, 21.6f, 23.6f, 26.4f, 30f, 100f),
        150 to floatArrayOf(12f, 15f, 18f, 22f, 24f, 26f, 28f, 30f, 100f),
        180 to floatArrayOf(14.4f, 18f, 21.6f, 24.4f, 27.6f, 30.8f, 32.8f, 34.8f, 100f),
        200 to floatArrayOf(16f, 20f, 24f, 26f, 30f, 34f, 36f, 38f, 100f),
    )
    private fun table(scale: Float): FloatArray? {
        require(scale.isFinite() && scale > 0)
        if (scale < 1.04f) return null
        val key = (scale * 100).toInt()
        tables[key]?.let { return it }
        val lower = tables.keys.lastOrNull { it < key } ?: return null
        val higher = tables.keys.firstOrNull { it > key } ?: return null
        val fraction = ((scale - lower / 100f) / ((higher - lower) / 100f)).coerceIn(0f, 1f)
        return FloatArray(fromSp.size) { tables.getValue(lower)[it] + (tables.getValue(higher)[it] - tables.getValue(lower)[it]) * fraction }
    }
    private fun convert(value: Float, from: FloatArray, to: FloatArray): Float {
        val positive = abs(value)
        val index = from.binarySearch(positive)
        if (index >= 0) return sign(value) * to[index]
        val lower = -index - 2
        if (lower >= from.lastIndex) return value * to.last() / from.last()
        val start = if (lower < 0) 0f else from[lower]
        val targetStart = if (lower < 0) 0f else to[lower]
        val fraction = ((positive - start) / (from[lower + 1] - start)).coerceIn(0f, 1f)
        return sign(value) * (targetStart + (to[lower + 1] - targetStart) * fraction)
    }
    fun spToDp(sp: Float, scale: Float): Float = table(scale)?.let { convert(sp, fromSp, it) } ?: sp * scale
    fun dpToSp(dp: Float, scale: Float): Float = table(scale)?.let { convert(dp, it, fromSp) } ?: dp / scale
}

/** Desktop Compose otherwise uses linear SP conversion. Use the platform curve at this boundary. */
data class AndroidDensity(override val density: Float, override val fontScale: Float) : Density {
    override fun TextUnit.toDp(): Dp {
        require(type == TextUnitType.Sp) { "Only SP can be converted to DP" }
        return AndroidFontScaling.spToDp(value, fontScale).dp
    }
    override fun Dp.toSp(): TextUnit = AndroidFontScaling.dpToSp(value, fontScale).sp
}
