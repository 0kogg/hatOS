@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.os.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.tokens.HuiPlatformTheme
import com.hui.tokens.color.HuiDynamicColorEngine
import com.hui.tokens.color.HuiThemeStyle
import com.hui.tokens.color.LocalAndroidColors
import com.hui.tokens.components.HuiContainedLoadingIndicator
import com.hui.tokens.components.HuiExpressiveSplitButton
import com.hui.tokens.components.HuiExpressiveToggleButton
import com.hui.tokens.components.HuiLoadingIndicator
import com.hui.tokens.components.HuiWavyLinearProgress
import com.hui.tokens.dimen.ShadeDimens
import com.hui.tokens.dimen.UiConfiguration
import com.hui.tokens.effects.BlurTokens
import com.hui.tokens.effects.HuiShapes
import com.hui.tokens.effects.aospBlur
import com.hui.tokens.effects.aospSurfaceBlur
import com.hui.tokens.feedback.SystemSoundAsset
import com.hui.tokens.motion.AospInterpolators
import com.hui.tokens.type.HuiSymbol
import com.hui.tokens.type.HuiTypefaces

/**
 * Clean Section A token diagnostic surface (zero legacy code): displays resolved
 * Android 17 QPR2 dynamic color roles, typography & axis specimens, AOSP interpolators,
 * blur effect test, shapes, and fetched sound inventory.
 */
@Composable
fun TokenSpecimenScreen(
    config: UiConfiguration = UiConfiguration.Pixel10Primary,
    style: HuiThemeStyle = HuiThemeStyle.TONAL_SPOT,
) {
    HuiPlatformTheme(config = config, themeStyle = style) {
        val cs = MaterialTheme.colorScheme
        val acs = LocalAndroidColors.current
        val typo = MaterialTheme.typography

        Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ShadeDimens.LayoutHorizontalPadding, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            "Android 17 QPR2 · ${config.deviceName}",
                            style = typo.headlineSmallEmphasized,
                            color = cs.onSurface,
                        )
                        Text(
                            "${config.widthPx}x${config.heightPx} · ${config.density}x · ${style.label} · ${if (config.isNightMode) "Dark" else "Light"}",
                            style = typo.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    HuiSymbol("palette", filled = true, size = 28.dp, tint = cs.primary)
                }

                // Dynamic Color Swatch Strip (MaterialDynamicColors + AndroidColorSchemeTokens)
                Surface(shape = MaterialTheme.shapes.large, color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Monet ColorScheme (SPEC_2025)", style = typo.titleMediumEmphasized, color = cs.onSurface)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "Primary" to (cs.primary to cs.onPrimary),
                                "PrimC" to (cs.primaryContainer to cs.onPrimaryContainer),
                                "SecC" to (cs.secondaryContainer to cs.onSecondaryContainer),
                                "TertC" to (cs.tertiaryContainer to cs.onTertiaryContainer),
                                "Fixed" to (acs.primaryFixed to acs.onPrimaryFixed),
                            ).forEach { (name, pair) ->
                                Surface(shape = MaterialTheme.shapes.medium, color = pair.first, modifier = Modifier.weight(1f).height(44.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(name, style = typo.labelSmall, color = pair.second, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                // Typography + Variable Font Specimen (Google Sans + Google Sans Flex Emphasized)
                Surface(shape = MaterialTheme.shapes.large, color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Typography & Variable Axes", style = typo.titleMediumEmphasized, color = cs.onSurface)
                        Text(
                            text = "11:18",
                            fontFamily = HuiTypefaces.clockFamily(weight = 400, width = 100f),
                            fontSize = 64.sp,
                            lineHeight = 68.sp,
                            color = cs.primary,
                        )
                        Text("DisplaySmall · Google Sans", style = typo.displaySmall, color = cs.onSurface)
                        Text("HeadlineEmph · GSF", style = typo.headlineMediumEmphasized, color = cs.onSurface)
                        Text("BodyMedium · Roboto Regular 14sp", style = typo.bodyMedium, color = cs.onSurfaceVariant)
                    }
                }

                // AOSP Interpolator Curve Plot + QPR2 Blur Test Card
                Surface(shape = MaterialTheme.shapes.large, color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AOSP Interpolators & 34dp Blur", style = typo.titleMediumEmphasized, color = cs.onSurface)
                        Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                            val curves = listOf(
                                Color(0xFF1B6EF3) to AospInterpolators.Emphasized,
                                Color(0xFF16A34A) to AospInterpolators.EmphasizedDecelerate,
                                Color(0xFFEA580C) to AospInterpolators.Standard,
                            )
                            curves.forEach { (col, easing) ->
                                val p = Path()
                                val steps = 40
                                for (i in 0..steps) {
                                    val t = i / steps.toFloat()
                                    val y = easing.transform(t)
                                    val px = t * size.width
                                    val py = size.height * (1f - y)
                                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                                }
                                drawPath(p, color = col, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(cs.primary, MaterialTheme.shapes.medium)
                                    .aospBlur { BlurTokens.MaxWindowBlurRadiusPx * 0.6f },
                            )
                            Surface(color = cs.surface.copy(alpha = 0.78f), shape = MaterialTheme.shapes.medium) {
                                Text(
                                    "Skia RenderEffect Blur (${BlurTokens.MaxShadeWindowBlurRadius})",
                                    style = typo.labelLarge,
                                    color = cs.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // M3 Expressive Components & Shapes (QPR2 A2 Specimen)
                Surface(shape = HuiShapes.ExtraLarge, color = acs.surfaceEffect1, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Material 3 Expressive Controls", style = typo.titleMediumEmphasized, color = cs.onSurface)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HuiLoadingIndicator(modifier = Modifier.size(36.dp))
                            HuiContainedLoadingIndicator(modifier = Modifier.size(36.dp))
                            HuiWavyLinearProgress(progress = { 0.68f }, modifier = Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HuiExpressiveToggleButton(checked = true, onCheckedChange = {}, tonal = true) {
                                HuiSymbol("wifi", size = 18.dp)
                                Spacer(Modifier.size(6.dp))
                                Text("Toggle", style = typo.labelLargeEmphasized)
                            }
                            HuiExpressiveSplitButton(
                                onLeadingClick = {},
                                checked = false,
                                onCheckedChange = {},
                                leadingContent = { Text("Share", style = typo.labelLargeEmphasized) },
                                trailingContent = { HuiSymbol("expand_more", size = 18.dp) },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .background(cs.secondaryContainer, HuiShapes.Large)
                                .aospSurfaceBlur(progressProvider = { 0.7f }, supportsBlur = false, fallbackScrimColor = cs.scrim),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Blur Disabled -> Translucent Scrim Fallback", style = typo.labelMedium, color = cs.onSurface)
                        }
                    }
                }

                // Fetched System Sound Inventory + Pixel Shade Tokens
                Surface(shape = MaterialTheme.shapes.large, color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Shade Dimens & Sound Assets", style = typo.titleMediumEmphasized, color = cs.onSurface)
                        Text(
                            "Tile=${ShadeDimens.CommonTileHeight} Toggle=${ShadeDimens.CommonTileToggleTargetSize} SliderThumb=${ShadeDimens.BrightnessThumbHeight}",
                            style = typo.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        val soundsReady = SystemSoundAsset.entries.count { it.resolveExtractedFile().exists() }
                        Text(
                            "Extracted AOSP Audio: $soundsReady/${SystemSoundAsset.entries.size} OGG files ready",
                            style = typo.bodySmall,
                            color = cs.primary,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
