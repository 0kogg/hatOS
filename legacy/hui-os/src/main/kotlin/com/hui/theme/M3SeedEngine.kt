package com.hui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

data class SeedPreset(val name: String, val color: Color)

object M3SeedEngine {
    private val D65_WHITE = doubleArrayOf(0.95047, 1.0, 1.08883)

    val presets: List<SeedPreset> = listOf(
        SeedPreset("Hello Indigo", Color(0xFF0B57D0)),
        SeedPreset("Sage Pine", Color(0xFF2D6A4F)),
        SeedPreset("Moto Coral", Color(0xFFB45339)),
        SeedPreset("Violet Iris", Color(0xFF6750A4)),
        SeedPreset("Teal Ocean", Color(0xFF006A6A)),
    )

    val expressiveShapes = Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

    fun opticalInnerRadius(outer: Dp, padding: Dp): Dp = (outer - padding).coerceAtLeast(0.dp)

    private fun srgbToLinear(c255: Int): Double {
        val c = c255 / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun linearToSrgb(lin: Double): Int {
        val c = lin.coerceIn(0.0, 1.0)
        val out = if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1.0 / 2.4) - 0.055
        return (out * 255.0).roundToInt().coerceIn(0, 255)
    }

    private data class Lch(val l: Double, val c: Double, val h: Double)

    private fun colorToLch(color: Color): Lch {
        val r = srgbToLinear((color.red * 255f).roundToInt())
        val g = srgbToLinear((color.green * 255f).roundToInt())
        val b = srgbToLinear((color.blue * 255f).roundToInt())
        val x = 0.4124564 * r + 0.3575761 * g + 0.1804375 * b
        val y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b
        val z = 0.0193339 * r + 0.1191920 * g + 0.9503041 * b
        fun f(t: Double) = if (t > 216.0 / 24389.0) cbrt(t) else ((24389.0 / 27.0) * t + 16.0) / 116.0
        val fx = f(x / D65_WHITE[0])
        val fy = f(y / D65_WHITE[1])
        val fz = f(z / D65_WHITE[2])
        val l = 116.0 * fy - 16.0
        val a = 500.0 * (fx - fy)
        val bLab = 200.0 * (fy - fz)
        val h = ((atan2(bLab, a) * 180.0) / PI + 360.0) % 360.0
        return Lch(l, hypot(a, bLab), h)
    }

    private fun lchToLinearRgb(l: Double, c: Double, hDeg: Double): DoubleArray {
        val rad = hDeg * PI / 180.0
        val a = c * cos(rad)
        val bLab = c * sin(rad)
        val fy = (l + 16.0) / 116.0
        val fx = a / 500.0 + fy
        val fz = fy - bLab / 200.0
        fun invF(t: Double) = if (t.pow(3) > 216.0 / 24389.0) t.pow(3) else (116.0 * t - 16.0) / (24389.0 / 27.0)
        val x = D65_WHITE[0] * invF(fx)
        val y = D65_WHITE[1] * invF(fy)
        val z = D65_WHITE[2] * invF(fz)
        return doubleArrayOf(
            3.2404542 * x - 1.5371385 * y - 0.4985314 * z,
            -0.9692660 * x + 1.8760108 * y + 0.0415560 * z,
            0.0556434 * x - 0.2040259 * y + 1.0572252 * z,
        )
    }

    private fun isInGamut(rgb: DoubleArray): Boolean {
        val eps = 1e-4
        return rgb[0] >= -eps && rgb[0] <= 1.0 + eps &&
            rgb[1] >= -eps && rgb[1] <= 1.0 + eps &&
            rgb[2] >= -eps && rgb[2] <= 1.0 + eps
    }

    fun toneColor(hueDeg: Double, targetChroma: Double, tone: Double): Color {
        if (tone <= 0.0) return Color.Black
        if (tone >= 100.0) return Color.White
        val direct = lchToLinearRgb(tone, targetChroma, hueDeg)
        if (isInGamut(direct)) {
            return Color(linearToSrgb(direct[0]), linearToSrgb(direct[1]), linearToSrgb(direct[2]))
        }
        var low = 0.0
        var high = targetChroma
        repeat(24) {
            val mid = (low + high) / 2.0
            if (isInGamut(lchToLinearRgb(tone, mid, hueDeg))) low = mid else high = mid
        }
        val mapped = lchToLinearRgb(tone, low, hueDeg)
        return Color(linearToSrgb(mapped[0]), linearToSrgb(mapped[1]), linearToSrgb(mapped[2]))
    }

    fun generateScheme(seed: Color, dark: Boolean): ColorScheme {
        val (_, c, h) = colorToLch(seed)
        val pC = if (c < 4.0) c else min(max(c, 36.0), 56.0)
        val sC = if (c < 4.0) c else min(max(c * 0.38, 16.0), 24.0)
        val tC = if (c < 4.0) c else min(max(c * 0.55, 24.0), 38.0)
        val tH = (h + 60.0) % 360.0
        val nC = min(c * 0.08, 6.0)
        val nvC = min(c * 0.16, 10.0)

        return if (dark) {
            darkColorScheme(
                primary = toneColor(h, pC, 80.0),
                onPrimary = toneColor(h, pC, 20.0),
                primaryContainer = toneColor(h, pC, 30.0),
                onPrimaryContainer = toneColor(h, pC, 90.0),
                secondary = toneColor(h, sC, 80.0),
                onSecondary = toneColor(h, sC, 20.0),
                secondaryContainer = toneColor(h, sC, 30.0),
                onSecondaryContainer = toneColor(h, sC, 90.0),
                tertiary = toneColor(tH, tC, 80.0),
                onTertiary = toneColor(tH, tC, 20.0),
                tertiaryContainer = toneColor(tH, tC, 30.0),
                onTertiaryContainer = toneColor(tH, tC, 90.0),
                background = toneColor(h, nC, 6.0),
                onBackground = toneColor(h, nC, 90.0),
                surface = toneColor(h, nC, 6.0),
                onSurface = toneColor(h, nC, 90.0),
                surfaceVariant = toneColor(h, nvC, 30.0),
                onSurfaceVariant = toneColor(h, nvC, 80.0),
                surfaceContainerLowest = toneColor(h, nC, 4.0),
                surfaceContainerLow = toneColor(h, nC, 10.0),
                surfaceContainer = toneColor(h, nC, 12.0),
                surfaceContainerHigh = toneColor(h, nC, 17.0),
                surfaceContainerHighest = toneColor(h, nC, 22.0),
                surfaceBright = toneColor(h, nC, 24.0),
                surfaceDim = toneColor(h, nC, 6.0),
                outline = toneColor(h, nvC, 60.0),
                outlineVariant = toneColor(h, nvC, 30.0),
                inverseSurface = toneColor(h, nC, 90.0),
                inverseOnSurface = toneColor(h, nC, 20.0),
                inversePrimary = toneColor(h, pC, 40.0),
                error = Color(0xFFF2B8B5),
                onError = Color(0xFF601410),
                errorContainer = Color(0xFF8C1D18),
                onErrorContainer = Color(0xFFF9DEDC),
            )
        } else {
            lightColorScheme(
                primary = toneColor(h, pC, 40.0),
                onPrimary = Color.White,
                primaryContainer = toneColor(h, pC, 90.0),
                onPrimaryContainer = toneColor(h, pC, 10.0),
                secondary = toneColor(h, sC, 40.0),
                onSecondary = Color.White,
                secondaryContainer = toneColor(h, sC, 90.0),
                onSecondaryContainer = toneColor(h, sC, 10.0),
                tertiary = toneColor(tH, tC, 40.0),
                onTertiary = Color.White,
                tertiaryContainer = toneColor(tH, tC, 90.0),
                onTertiaryContainer = toneColor(tH, tC, 10.0),
                background = toneColor(h, nC, 98.0),
                onBackground = toneColor(h, nC, 10.0),
                surface = toneColor(h, nC, 98.0),
                onSurface = toneColor(h, nC, 10.0),
                surfaceVariant = toneColor(h, nvC, 90.0),
                onSurfaceVariant = toneColor(h, nvC, 30.0),
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = toneColor(h, nC, 96.0),
                surfaceContainer = toneColor(h, nC, 94.0),
                surfaceContainerHigh = toneColor(h, nC, 92.0),
                surfaceContainerHighest = toneColor(h, nC, 90.0),
                surfaceBright = Color.White,
                surfaceDim = toneColor(h, nC, 87.0),
                outline = toneColor(h, nvC, 50.0),
                outlineVariant = toneColor(h, nvC, 80.0),
                inverseSurface = toneColor(h, nC, 20.0),
                inverseOnSurface = toneColor(h, nC, 95.0),
                inversePrimary = toneColor(h, pC, 80.0),
                error = Color(0xFFB3261E),
                onError = Color.White,
                errorContainer = Color(0xFFF9DEDC),
                onErrorContainer = Color(0xFF410E0B),
            )
        }
    }
}
