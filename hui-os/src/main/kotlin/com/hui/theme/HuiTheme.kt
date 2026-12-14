@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

val LocalHuiAnimScale = staticCompositionLocalOf { 1f }

fun huiScaledDuration(baseMs: Int, scale: Float): Int =
    if (scale <= 0f) 0 else (baseMs * scale).roundToInt().coerceAtLeast(1)

fun <T> huiTweenSpec(baseMs: Int, scale: Float): FiniteAnimationSpec<T> =
    if (scale <= 0f) snap() else tween(durationMillis = huiScaledDuration(baseMs, scale))

fun <T> huiSpringSpec(
    dampingRatio: Float = Spring.DampingRatioLowBouncy,
    stiffness: Float = Spring.StiffnessMediumLow,
    scale: Float = 1f,
): FiniteAnimationSpec<T> = when {
    scale <= 0f -> snap()
    scale == 1f -> spring(dampingRatio = dampingRatio, stiffness = stiffness)
    else -> spring(
        dampingRatio = dampingRatio,
        stiffness = (stiffness / (scale * scale)).coerceIn(80f, 5000f),
    )
}

enum class MotionFlavor(val label: String) {
    EXPRESSIVE("Expressive"),
    STANDARD("Standard"),
}

enum class IconMaskShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    CLOVER("Clover"),
    GEM("Gem"),
}

val LocalHuiColorScheme = staticCompositionLocalOf<ColorScheme> {
    M3SeedEngine.generateScheme(Color(0xFF0B57D0), dark = false)
}

@Composable
fun HuiExpressiveTheme(
    seedColor: Color,
    darkTheme: Boolean,
    motionFlavor: MotionFlavor = MotionFlavor.EXPRESSIVE,
    animationScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val fontRev = ColdStartFontManager.revision

    val scheme = M3SeedEngine.generateScheme(seedColor, darkTheme)
    val motion = when (motionFlavor) {
        MotionFlavor.EXPRESSIVE -> MotionScheme.expressive()
        MotionFlavor.STANDARD -> MotionScheme.standard()
    }

    CompositionLocalProvider(
        LocalHuiColorScheme provides scheme,
        LocalHuiAnimScale provides animationScale,
    ) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = motion,
            shapes = M3SeedEngine.expressiveShapes,
            typography = ColdStartFontManager.createTypography(),
            content = content,
        )
    }
}
