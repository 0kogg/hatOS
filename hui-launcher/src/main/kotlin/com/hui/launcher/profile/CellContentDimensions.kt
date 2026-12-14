/*
 * Copyright (C) 2023 The Android Open Source Project
 * Modified for HUI OS. Licensed under the Apache License, Version 2.0.
 * https://www.apache.org/licenses/LICENSE-2.0
 */
package com.hui.launcher.profile

import kotlin.math.max

class IconSizeSteps(val steps: List<Int>, val minimumLabel: Int) {
    init { require(steps.isNotEmpty() && steps.all { it > 0 } && steps == steps.sorted()) }
    fun smallerThan(cell: Int) = steps.lastOrNull { it <= cell } ?: steps.first()
    fun nextLower(icon: Int): Int {
        val index = max(0, steps.indexOfFirst { icon <= it })
        return steps[max(0, index - 1)]
    }
}

data class CellContentDimensions(var icon: Int, var padding: Int, var label: Int, var lines: Int = 1) {
    fun height(textHeight: (Int) -> Int) = icon + padding + textHeight(label) * lines
    fun fit(cellHeight: Int, steps: IconSizeSteps, textHeight: (Int) -> Int) {
        while (height(textHeight) > cellHeight && lines >= 2) lines--
        if (height(textHeight) > cellHeight) padding = max(0, padding - (height(textHeight) - cellHeight))
        while ((label > steps.minimumLabel || icon > steps.steps.first()) && height(textHeight) > cellHeight) {
            icon = steps.nextLower(icon)
            if (height(textHeight) > cellHeight && label > steps.minimumLabel) label = max(steps.minimumLabel, label - 1)
        }
        while (height(textHeight) > cellHeight && icon > 2) icon -= 2
    }
}
