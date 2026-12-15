@file:OptIn(
    androidx.compose.ui.text.ExperimentalTextApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

/*
 * Copyright (C) 2022-2026 The Android Open Source Project
 * Modified for HUI OS (`:hui-tokens`) to load local SIL OFL Google Sans & Roboto variable fonts.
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

package com.hui.tokens.type

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import java.io.File

/**
 * Port of AOSP `TypefaceTokens.kt`, `TypeScaleTokens.kt`,
 * `VariableFontTypeScaleEmphasizedTokens.kt`, `TypographyTokens.kt`, `PlatformTypography.kt`
 * (source: `frameworks/base/packages/SystemUI/compose/core/src/com/android/compose/theme/typography/`,
 * `android17-qpr2-release`), backed by official Google Fonts OFL binaries bundled in `:hui-tokens`.
 */
object HuiTypefaces {
    private fun loadResourceBytes(path: String): ByteArray {
        val stream = HuiTypefaces::class.java.classLoader.getResourceAsStream(path)
            ?: File("hui-tokens/src/main/resources/$path").takeIf { it.exists() }?.inputStream()
            ?: error("Missing required font resource: $path")
        return stream.use { it.readBytes() }
    }

    private val googleSansBytes by lazy { loadResourceBytes("fonts/GoogleSans.ttf") }
    /** Raw Google Sans Flex variable font bytes (for glyph-ink measurement of the keyguard clock). */
    val googleSansFlexFontBytes: ByteArray get() = googleSansFlexBytes
    private val googleSansFlexBytes by lazy { loadResourceBytes("fonts/GoogleSansFlex.ttf") }
    private val robotoBytes by lazy { loadResourceBytes("fonts/Roboto.ttf") }
    private val materialSymbolsBytes by lazy { loadResourceBytes("fonts/MaterialSymbolsRounded.ttf") }

    private fun gsFont(weight: FontWeight, opsz: Float = 18f, grad: Float = 0f) = Font(
        identity = "GoogleSans-${weight.weight}-${opsz.toInt()}-${grad.toInt()}",
        data = googleSansBytes,
        weight = weight,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight.weight),
            FontVariation.Setting("opsz", opsz),
            FontVariation.Setting("GRAD", grad),
        ),
    )

    private fun gsfEmphasizedFamily(
        name: String,
        weight: Int,
        opsz: Float,
        rond: Float = 16f,
    ): FontFamily = FontFamily(
        Font(
            identity = name,
            data = googleSansFlexBytes,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight),
                FontVariation.Setting("opsz", opsz),
                FontVariation.Setting("ROND", rond),
            ),
        ),
    )

    private fun robotoFont(weight: FontWeight) = Font(
        identity = "Roboto-${weight.weight}",
        data = robotoBytes,
        weight = weight,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight.weight),
            FontVariation.Setting("wdth", 100f),
        ),
    )

    // TypefaceTokens.brand -> Google Sans (config_headlineFontFamily on Pixel)
    val brand: FontFamily by lazy {
        FontFamily(
            gsFont(FontWeight.Normal, opsz = 24f),
            gsFont(FontWeight.Medium, opsz = 24f),
            gsFont(FontWeight.SemiBold, opsz = 24f),
            gsFont(FontWeight.Bold, opsz = 24f),
        )
    }

    // TypefaceTokens.plain -> Roboto (config_bodyFontFamily in AOSP config.xml)
    val plain: FontFamily by lazy {
        FontFamily(
            robotoFont(FontWeight.Normal),
            robotoFont(FontWeight.Medium),
            robotoFont(FontWeight.SemiBold),
            robotoFont(FontWeight.Bold),
        )
    }

    // Clock expressive axis-capable font family (Google Sans Flex)
    fun clockFamily(weight: Int = 400, width: Float = 100f, rond: Float = 16f): FontFamily = FontFamily(
        Font(
            identity = "GSF-Clock-$weight-${width.toInt()}-${rond.toInt()}",
            data = googleSansFlexBytes,
            weight = FontWeight(weight.coerceIn(100, 900)),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight.coerceIn(100, 900)),
                FontVariation.Setting("wdth", width.coerceIn(75f, 125f)),
                FontVariation.Setting("ROND", rond.coerceIn(0f, 100f)),
                FontVariation.Setting("opsz", 72f),
            ),
        ),
    )

    // Emphatic variable-font families from TypefaceTokens.kt lines 38-85
    val displayLargeEmphasized by lazy { gsfEmphasizedFamily("variable-display-large-emphasized", 500, 57f) }
    val displayMediumEmphasized by lazy { gsfEmphasizedFamily("variable-display-medium-emphasized", 500, 45f) }
    val displaySmallEmphasized by lazy { gsfEmphasizedFamily("variable-display-small-emphasized", 500, 36f) }
    val headlineLargeEmphasized by lazy { gsfEmphasizedFamily("variable-headline-large-emphasized", 500, 32f) }
    val headlineMediumEmphasized by lazy { gsfEmphasizedFamily("variable-headline-medium-emphasized", 500, 28f) }
    val headlineSmallEmphasized by lazy { gsfEmphasizedFamily("variable-headline-small-emphasized", 500, 24f) }
    val titleLargeEmphasized by lazy { gsfEmphasizedFamily("variable-title-large-emphasized", 500, 22f) }
    val titleMediumEmphasized by lazy { gsfEmphasizedFamily("variable-title-medium-emphasized", 600, 16f) }
    val titleSmallEmphasized by lazy { gsfEmphasizedFamily("variable-title-small-emphasized", 600, 14f) }
    val bodyLargeEmphasized by lazy { gsfEmphasizedFamily("variable-body-large-emphasized", 500, 16f) }
    val bodyMediumEmphasized by lazy { gsfEmphasizedFamily("variable-body-medium-emphasized", 500, 14f) }
    val bodySmallEmphasized by lazy { gsfEmphasizedFamily("variable-body-small-emphasized", 500, 12f) }
    val labelLargeEmphasized by lazy { gsfEmphasizedFamily("variable-label-large-emphasized", 600, 14f) }
    val labelMediumEmphasized by lazy { gsfEmphasizedFamily("variable-label-medium-emphasized", 600, 12f) }
    val labelSmallEmphasized by lazy { gsfEmphasizedFamily("variable-label-small-emphasized", 600, 11f) }

    val symbolsOutlinedFamily: FontFamily by lazy {
        FontFamily(
            Font(
                identity = "MaterialSymbolsRounded-Out",
                data = materialSymbolsBytes,
                weight = FontWeight.Normal,
                variationSettings = FontVariation.Settings(
                    FontVariation.Setting("FILL", 0f),
                    FontVariation.weight(400),
                    FontVariation.Setting("opsz", 24f),
                ),
            ),
        )
    }

    val symbolsFilledFamily: FontFamily by lazy {
        FontFamily(
            Font(
                identity = "MaterialSymbolsRounded-Fill",
                data = materialSymbolsBytes,
                weight = FontWeight.Normal,
                variationSettings = FontVariation.Settings(
                    FontVariation.Setting("FILL", 1f),
                    FontVariation.weight(400),
                    FontVariation.Setting("opsz", 24f),
                ),
            ),
        )
    }

    val symbolCodepoints: Map<String, Int> by lazy {
        val stream = HuiTypefaces::class.java.classLoader.getResourceAsStream("fonts/MaterialSymbolsRounded.codepoints")
            ?: File("hui-tokens/src/main/resources/fonts/MaterialSymbolsRounded.codepoints").takeIf { it.exists() }?.inputStream()
            ?: return@lazy emptyMap()
        stream.bufferedReader().useLines { lines ->
            buildMap {
                for (line in lines) {
                    val parts = line.trim().split(' ')
                    if (parts.size == 2) {
                        parts[1].toIntOrNull(16)?.let { put(parts[0], it) }
                    }
                }
            }
        }
    }

    /**
     * Exact port of `PlatformTypography.kt` + `TypographyTokens.kt` + `TypeScaleTokens.kt`.
     */
    fun createPlatformTypography(): Typography = Typography(
        displayLarge = TextStyle(fontFamily = brand, fontWeight = FontWeight.Normal, fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = 0.sp),
        displayMedium = TextStyle(fontFamily = brand, fontWeight = FontWeight.Normal, fontSize = 45.sp, lineHeight = 52.sp, letterSpacing = 0.sp),
        displaySmall = TextStyle(fontFamily = brand, fontWeight = FontWeight.Normal, fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = 0.sp),
        headlineLarge = TextStyle(fontFamily = brand, fontWeight = FontWeight.Normal, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = 0.sp),
        headlineMedium = TextStyle(fontFamily = brand, fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = 0.sp),
        headlineSmall = TextStyle(fontFamily = brand, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = 0.sp),
        titleLarge = TextStyle(fontFamily = brand, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = 0.sp),
        titleMedium = TextStyle(fontFamily = plain, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
        titleSmall = TextStyle(fontFamily = plain, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
        bodyLarge = TextStyle(fontFamily = plain, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
        bodyMedium = TextStyle(fontFamily = plain, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
        bodySmall = TextStyle(fontFamily = plain, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp),
        labelLarge = TextStyle(fontFamily = plain, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
        labelMedium = TextStyle(fontFamily = plain, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp),
        labelSmall = TextStyle(fontFamily = plain, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp),
        // GSF emphasized tokens (TypographyTokens.kt lines 149-268)
        displayLargeEmphasized = TextStyle(fontFamily = displayLargeEmphasized, fontWeight = FontWeight.Medium, fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = 0.sp),
        displayMediumEmphasized = TextStyle(fontFamily = displayMediumEmphasized, fontWeight = FontWeight.Medium, fontSize = 45.sp, lineHeight = 52.sp, letterSpacing = 0.sp),
        displaySmallEmphasized = TextStyle(fontFamily = displaySmallEmphasized, fontWeight = FontWeight.Medium, fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = 0.sp),
        headlineLargeEmphasized = TextStyle(fontFamily = headlineLargeEmphasized, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = 0.sp),
        headlineMediumEmphasized = TextStyle(fontFamily = headlineMediumEmphasized, fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = 0.sp),
        headlineSmallEmphasized = TextStyle(fontFamily = headlineSmallEmphasized, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = 0.sp),
        titleLargeEmphasized = TextStyle(fontFamily = titleLargeEmphasized, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = 0.sp),
        titleMediumEmphasized = TextStyle(fontFamily = titleMediumEmphasized, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
        titleSmallEmphasized = TextStyle(fontFamily = titleSmallEmphasized, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
        bodyLargeEmphasized = TextStyle(fontFamily = bodyLargeEmphasized, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
        bodyMediumEmphasized = TextStyle(fontFamily = bodyMediumEmphasized, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
        bodySmallEmphasized = TextStyle(fontFamily = bodySmallEmphasized, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp),
        labelLargeEmphasized = TextStyle(fontFamily = labelLargeEmphasized, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
        labelMediumEmphasized = TextStyle(fontFamily = labelMediumEmphasized, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp),
        labelSmallEmphasized = TextStyle(fontFamily = labelSmallEmphasized, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.sp),
    )
}

@Composable
fun HuiSymbol(
    name: String,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Dp = 24.dp,
    tint: Color = Color.Unspecified,
) {
    val cp = HuiTypefaces.symbolCodepoints[name]
    val text = if (cp != null) String(Character.toChars(cp)) else name
    // Symbols have dp geometry. Font scale applies to text labels, not icon glyphs.
    val fontSize: TextUnit = with(LocalDensity.current) { size.toSp() }
    Text(
        text = text,
        color = tint,
        fontFamily = if (filled) HuiTypefaces.symbolsFilledFamily else HuiTypefaces.symbolsOutlinedFamily,
        fontSize = fontSize,
        lineHeight = fontSize,
        modifier = modifier,
    )
}
