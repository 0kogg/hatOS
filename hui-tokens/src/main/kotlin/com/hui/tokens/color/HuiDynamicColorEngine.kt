/*
 * Copyright (C) 2024-2026 The Android Open Source Project
 * Modified for HUI OS (`:hui-tokens`) standalone JVM/Compose Multiplatform target.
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

package com.hui.tokens.color

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import dynamiccolor.ColorSpec
import dynamiccolor.DynamicScheme
import dynamiccolor.MaterialDynamicColors
import hct.Hct
import palettes.TonalPalette
import quantize.QuantizerCelebi
import scheme.SchemeContent
import scheme.SchemeExpressive
import scheme.SchemeFruitSalad
import scheme.SchemeMonochrome
import scheme.SchemeNeutral
import scheme.SchemeRainbow
import scheme.SchemeTonalSpot
import scheme.SchemeVibrant
import score.Score

/**
 * Mirrors AOSP `android.content.theming.ThemeStyle` & `com.android.systemui.monet.ColorScheme`
 * (source: `frameworks/libs/systemui/monet/src/com/android/systemui/monet/ColorScheme.java`,
 * `android17-qpr2-release`).
 */
enum class HuiThemeStyle(val label: String) {
    TONAL_SPOT("Tonal Spot"),
    EXPRESSIVE("Expressive"),
    VIBRANT("Vibrant"),
    SPRITZ("Neutral (Spritz)"),
    RAINBOW("Rainbow"),
    FRUIT_SALAD("Fruit Salad"),
    CONTENT("Content"),
    MONOCHROMATIC("Monochrome"),
}

/**
 * Port of `com.android.compose.theme.AndroidColorScheme`
 * (source: `frameworks/base/packages/SystemUI/compose/core/src/com/android/compose/theme/AndroidColorScheme.kt`,
 * `android17-qpr2-release`).
 */
@Immutable
data class AndroidColorSchemeTokens(
    // Fixed roles (system_*_fixed*)
    val primaryFixed: Color,
    val primaryFixedDim: Color,
    val onPrimaryFixed: Color,
    val onPrimaryFixedVariant: Color,
    val secondaryFixed: Color,
    val secondaryFixedDim: Color,
    val onSecondaryFixed: Color,
    val onSecondaryFixedVariant: Color,
    val tertiaryFixed: Color,
    val tertiaryFixedDim: Color,
    val onTertiaryFixed: Color,
    val onTertiaryFixedVariant: Color,
    // AOSP Monet Tonal Palettes (system_accent1..3, system_neutral1..2)
    val accent1_10: Color,
    val accent1_50: Color,
    val accent1_100: Color,
    val accent1_200: Color,
    val accent1_500: Color,
    val accent1_700: Color,
    val accent1_900: Color,
    val accent2_100: Color,
    val accent2_200: Color,
    val accent2_700: Color,
    val neutral1_50: Color,
    val neutral1_100: Color,
    val neutral1_900: Color,
    // Custom SystemUI tokens (AndroidColorScheme.kt lines 59-86)
    val brandA: Color,
    val brandB: Color,
    val brandC: Color,
    val brandD: Color,
    val clockHour: Color,
    val clockMinute: Color,
    val clockSecond: Color,
    val shadeActive: Color,
    val onShadeActive: Color,
    val onShadeActiveVariant: Color,
    val shadeInactive: Color,
    val onShadeInactive: Color,
    val onShadeInactiveVariant: Color,
    val shadeDisabled: Color,
    val themeApp: Color,
    val onThemeApp: Color,
    val themeAppRing: Color,
    val themeNotif: Color,
    val overviewBackground: Color,
    val underSurface: Color,
    val weatherTemp: Color,
    val widgetBackground: Color,
    val surfaceEffect0: Color,
    val surfaceEffect1: Color,
    val surfaceEffect2: Color,
    val surfaceEffect3: Color,
    val surfaceEffect4: Color,
    val surfaceEffect0Fallback: Color,
    val shadePanelTranslucent: Color,
    val shadePanelFallback: Color,
)

data class ResolvedDynamicTheme(
    val colorScheme: ColorScheme,
    val androidColors: AndroidColorSchemeTokens,
    val seedArgb: Int,
)

val LocalAndroidColors = staticCompositionLocalOf<AndroidColorSchemeTokens> {
    HuiDynamicColorEngine.resolve().androidColors
}

object HuiDynamicColorEngine {
    // Source: com.android.systemui.monet.ColorScheme.GOOGLE_BLUE
    const val GOOGLE_BLUE_ARGB: Int = 0xFF1B6EF3.toInt()
    val GoogleBlueSeed: Color = Color(GOOGLE_BLUE_ARGB)

    // Preset swatches matching Pixel Themes / ColorScheme defaults
    val defaultSeeds: List<Pair<String, Color>> = listOf(
        "Pixel Blue" to Color(0xFF1B6EF3),
        "Teal" to Color(0xFF006A6A),
        "Sage" to Color(0xFF386A20),
        "Orchid" to Color(0xFF8C4190),
        "Terracotta" to Color(0xFF9C4234),
    )

    private val mdc = MaterialDynamicColors()

    /**
     * Extracts ranked dynamic seed color from raw ARGB pixels using AOSP
     * `QuantizerCelebi.quantize` -> `Score.score`, falling back to [GOOGLE_BLUE_ARGB].
     */
    fun extractSeedFromPixels(pixels: IntArray): Int {
        if (pixels.isEmpty()) return GOOGLE_BLUE_ARGB
        val counts = QuantizerCelebi.quantize(pixels, 128)
        val ranked = Score.score(counts, 4, GOOGLE_BLUE_ARGB, true)
        return ranked.firstOrNull() ?: GOOGLE_BLUE_ARGB
    }

    fun resolve(
        seedColor: Color = GoogleBlueSeed,
        isDark: Boolean = false,
        style: HuiThemeStyle = HuiThemeStyle.TONAL_SPOT,
        contrastLevel: Double = 0.0,
    ): ResolvedDynamicTheme {
        val rawArgb = ((seedColor.alpha * 255f).toInt() shl 24) or
            ((seedColor.red * 255f).toInt() shl 16) or
            ((seedColor.green * 255f).toInt() shl 8) or
            (seedColor.blue * 255f).toInt()
        val proposedHct = Hct.fromInt(rawArgb)
        // ColorScheme.java: fallback to GOOGLE_BLUE when seed is transparent or chroma < 5 (except CONTENT)
        val effectiveArgb = when {
            rawArgb ushr 24 == 0 -> GOOGLE_BLUE_ARGB
            style != HuiThemeStyle.CONTENT && proposedHct.chroma < 5.0 -> GOOGLE_BLUE_ARGB
            else -> rawArgb
        }
        val hct = Hct.fromInt(effectiveArgb)
        val spec = ColorSpec.SpecVersion.SPEC_2025
        val platform = DynamicScheme.Platform.PHONE

        val scheme: DynamicScheme = when (style) {
            HuiThemeStyle.TONAL_SPOT -> SchemeTonalSpot(hct, isDark, contrastLevel, spec, platform)
            HuiThemeStyle.EXPRESSIVE -> SchemeExpressive(hct, isDark, contrastLevel, spec, platform)
            HuiThemeStyle.VIBRANT -> SchemeVibrant(hct, isDark, contrastLevel, spec, platform)
            HuiThemeStyle.SPRITZ -> SchemeNeutral(hct, isDark, contrastLevel, spec, platform)
            HuiThemeStyle.RAINBOW -> SchemeRainbow(hct, isDark, contrastLevel, spec, platform)
            HuiThemeStyle.FRUIT_SALAD -> SchemeFruitSalad(hct, isDark, contrastLevel, spec, platform)
            HuiThemeStyle.CONTENT -> SchemeContent(hct, isDark, contrastLevel, spec, platform)
            HuiThemeStyle.MONOCHROMATIC -> SchemeMonochrome(hct, isDark, contrastLevel, spec, platform)
        }

        fun DynamicScheme.c(dc: dynamiccolor.DynamicColor): Color = Color(dc.getArgb(this))
        fun TonalPalette.toneColor(tone: Int): Color = Color(this.tone(tone))

        val cs = ColorScheme(
            primary = scheme.c(mdc.primary()),
            onPrimary = scheme.c(mdc.onPrimary()),
            primaryContainer = scheme.c(mdc.primaryContainer()),
            onPrimaryContainer = scheme.c(mdc.onPrimaryContainer()),
            inversePrimary = scheme.c(mdc.inversePrimary()),
            secondary = scheme.c(mdc.secondary()),
            onSecondary = scheme.c(mdc.onSecondary()),
            secondaryContainer = scheme.c(mdc.secondaryContainer()),
            onSecondaryContainer = scheme.c(mdc.onSecondaryContainer()),
            tertiary = scheme.c(mdc.tertiary()),
            onTertiary = scheme.c(mdc.onTertiary()),
            tertiaryContainer = scheme.c(mdc.tertiaryContainer()),
            onTertiaryContainer = scheme.c(mdc.onTertiaryContainer()),
            background = scheme.c(mdc.background()),
            onBackground = scheme.c(mdc.onBackground()),
            surface = scheme.c(mdc.surface()),
            onSurface = scheme.c(mdc.onSurface()),
            surfaceVariant = scheme.c(mdc.surfaceVariant()),
            onSurfaceVariant = scheme.c(mdc.onSurfaceVariant()),
            surfaceTint = scheme.c(mdc.surfaceTint()),
            inverseSurface = scheme.c(mdc.inverseSurface()),
            inverseOnSurface = scheme.c(mdc.inverseOnSurface()),
            error = scheme.c(mdc.error()),
            onError = scheme.c(mdc.onError()),
            errorContainer = scheme.c(mdc.errorContainer()),
            onErrorContainer = scheme.c(mdc.onErrorContainer()),
            outline = scheme.c(mdc.outline()),
            outlineVariant = scheme.c(mdc.outlineVariant()),
            scrim = scheme.c(mdc.scrim()),
            surfaceBright = scheme.c(mdc.surfaceBright()),
            surfaceDim = scheme.c(mdc.surfaceDim()),
            surfaceContainer = scheme.c(mdc.surfaceContainer()),
            surfaceContainerHigh = scheme.c(mdc.surfaceContainerHigh()),
            surfaceContainerHighest = scheme.c(mdc.surfaceContainerHighest()),
            surfaceContainerLow = scheme.c(mdc.surfaceContainerLow()),
            surfaceContainerLowest = scheme.c(mdc.surfaceContainerLowest()),
            primaryFixed = scheme.c(mdc.primaryFixed()),
            primaryFixedDim = scheme.c(mdc.primaryFixedDim()),
            onPrimaryFixed = scheme.c(mdc.onPrimaryFixed()),
            onPrimaryFixedVariant = scheme.c(mdc.onPrimaryFixedVariant()),
            secondaryFixed = scheme.c(mdc.secondaryFixed()),
            secondaryFixedDim = scheme.c(mdc.secondaryFixedDim()),
            onSecondaryFixed = scheme.c(mdc.onSecondaryFixed()),
            onSecondaryFixedVariant = scheme.c(mdc.onSecondaryFixedVariant()),
            tertiaryFixed = scheme.c(mdc.tertiaryFixed()),
            tertiaryFixedDim = scheme.c(mdc.tertiaryFixedDim()),
            onTertiaryFixed = scheme.c(mdc.onTertiaryFixed()),
            onTertiaryFixedVariant = scheme.c(mdc.onTertiaryFixedVariant()),
        )

        val a1 = scheme.primaryPalette
        val a2 = scheme.secondaryPalette
        val a3 = scheme.tertiaryPalette
        val n1 = scheme.neutralPalette

        // Maps custom tokens matching AndroidColorScheme.kt + frameworks/base SystemUI color overlays
        val android = AndroidColorSchemeTokens(
            primaryFixed = cs.primaryFixed,
            primaryFixedDim = cs.primaryFixedDim,
            onPrimaryFixed = cs.onPrimaryFixed,
            onPrimaryFixedVariant = cs.onPrimaryFixedVariant,
            secondaryFixed = cs.secondaryFixed,
            secondaryFixedDim = cs.secondaryFixedDim,
            onSecondaryFixed = cs.onSecondaryFixed,
            onSecondaryFixedVariant = cs.onSecondaryFixedVariant,
            tertiaryFixed = cs.tertiaryFixed,
            tertiaryFixedDim = cs.tertiaryFixedDim,
            onTertiaryFixed = cs.onTertiaryFixed,
            onTertiaryFixedVariant = cs.onTertiaryFixedVariant,
            accent1_10 = a1.toneColor(99),
            accent1_50 = a1.toneColor(95),
            accent1_100 = a1.toneColor(90),
            accent1_200 = a1.toneColor(80),
            accent1_500 = a1.toneColor(50),
            accent1_700 = a1.toneColor(30),
            accent1_900 = a1.toneColor(10),
            accent2_100 = a2.toneColor(90),
            accent2_200 = a2.toneColor(80),
            accent2_700 = a2.toneColor(30),
            neutral1_50 = n1.toneColor(95),
            neutral1_100 = n1.toneColor(90),
            neutral1_900 = n1.toneColor(10),
            brandA = a1.toneColor(if (isDark) 80 else 40),
            brandB = a2.toneColor(if (isDark) 70 else 50),
            brandC = a3.toneColor(if (isDark) 80 else 40),
            brandD = a1.toneColor(if (isDark) 90 else 80),
            clockHour = a1.toneColor(if (isDark) 80 else 40),
            clockMinute = a2.toneColor(if (isDark) 90 else 60),
            clockSecond = a3.toneColor(if (isDark) 80 else 50),
            shadeActive = cs.surfaceContainerHighest,
            onShadeActive = cs.onSurface,
            onShadeActiveVariant = cs.onSurfaceVariant,
            shadeInactive = if (isDark) cs.surfaceContainerLow else cs.surfaceContainer,
            onShadeInactive = cs.onSurface,
            onShadeInactiveVariant = cs.onSurfaceVariant,
            shadeDisabled = cs.surfaceContainerLowest.copy(alpha = 0.38f),
            themeApp = a1.toneColor(if (isDark) 30 else 90),
            onThemeApp = a1.toneColor(if (isDark) 90 else 20),
            themeAppRing = a1.toneColor(if (isDark) 80 else 40),
            themeNotif = cs.primaryContainer,
            overviewBackground = if (isDark) n1.toneColor(12) else n1.toneColor(92),
            underSurface = Color.Black, // core/res/res/values/colors.xml: system_under_surface_* = #000000
            weatherTemp = a3.toneColor(if (isDark) 80 else 40),
            widgetBackground = cs.surfaceContainerHigh,
            surfaceEffect0 = if (isDark) a1.toneColor(30).copy(alpha = 0.50f) else a1.toneColor(90).copy(alpha = 0.50f),
            surfaceEffect1 = cs.surfaceContainerLow,
            surfaceEffect2 = if (isDark) cs.surfaceContainerHigh else Color.White.copy(alpha = 0.72f),
            surfaceEffect3 = if (isDark) a1.toneColor(90).copy(alpha = 0.10f) else a1.toneColor(40).copy(alpha = 0.15f),
            surfaceEffect4 = if (isDark) a1.toneColor(85).copy(alpha = 0.85f) else a1.toneColor(20).copy(alpha = 0.70f),
            surfaceEffect0Fallback = if (isDark) cs.surfaceContainer else a2.toneColor(80),
            shadePanelTranslucent = if (isDark) {
                cs.surfaceContainerLow.copy(alpha = 0.86f)
            } else {
                // ShadeColors.kt compositing shade_panel_fg (a1_100 @ 0.56) over neutral1 @ lStar=98 @ 0.56
                cs.surfaceContainer.copy(alpha = 0.88f)
            },
            shadePanelFallback = if (isDark) cs.surfaceContainerLow else cs.surfaceContainer,
        )

        return ResolvedDynamicTheme(
            colorScheme = cs,
            androidColors = android,
            seedArgb = effectiveArgb,
        )
    }
}
