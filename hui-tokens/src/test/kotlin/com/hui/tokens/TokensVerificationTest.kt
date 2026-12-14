@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.tokens

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.hui.tokens.color.HuiDynamicColorEngine
import com.hui.tokens.color.HuiThemeStyle
import com.hui.tokens.dimen.CommonTileDimens
import com.hui.tokens.dimen.ShadeConfig
import com.hui.tokens.dimen.ShadeDimens
import com.hui.tokens.dimen.SpaSettingsDimens
import com.hui.tokens.dimen.UiConfiguration
import com.hui.tokens.effects.BlurTokens
import com.hui.tokens.effects.HuiShapes
import com.hui.tokens.effects.SpaSettingsShapes
import com.hui.tokens.feedback.SystemSoundAsset
import com.hui.tokens.motion.AospInterpolators
import com.hui.tokens.motion.HuiMotionTokens
import com.hui.tokens.motion.HuiScaledExpressiveMotionScheme
import com.hui.tokens.type.AndroidDensity
import com.hui.tokens.type.AndroidFontScaling
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class TokensVerificationTest {
    private val floatConverter = TwoWayConverter<Float, AnimationVector1D>(
        convertToVector = { AnimationVector1D(it) },
        convertFromVector = { it.value },
    )

    @Test
    fun dynamicColorMatchesAospSpec2025() {
        val light = HuiDynamicColorEngine.resolve(isDark = false, style = HuiThemeStyle.TONAL_SPOT)
        val dark = HuiDynamicColorEngine.resolve(isDark = true, style = HuiThemeStyle.TONAL_SPOT)
        assertEquals(0xFF4C5E8B.toInt(), light.colorScheme.primary.toArgb())
        assertNotEquals(light.colorScheme.primary.toArgb(), dark.colorScheme.primary.toArgb())
        assertNotEquals(light.androidColors.surfaceEffect1.toArgb(), light.androidColors.surfaceEffect2.toArgb())
        assertEquals(0xFF000000.toInt(), light.androidColors.underSurface.toArgb())
        assertTrue(light.androidColors.shadePanelFallback.red > 0.8f)
        assertTrue(dark.androidColors.shadePanelFallback.red < 0.25f)

        val highContrast = HuiDynamicColorEngine.resolve(isDark = false, contrastLevel = 0.7)
        assertNotEquals(light.colorScheme.primary.toArgb(), highContrast.colorScheme.primary.toArgb())

        val wallpaper = IntArray(64) { idx -> if (idx % 3 == 0) 0xFF00796B.toInt() else 0xFF004D40.toInt() }
        assertEquals(0xFF00796B.toInt(), HuiDynamicColorEngine.extractSeedFromPixels(wallpaper))
    }

    @Test
    fun expressiveMotionTokensAndInterpolatorsSampleAccurately() {
        assertEquals(0.8f, HuiMotionTokens.SPRING_DEFAULT_SPATIAL_DAMPING)
        assertEquals(380.0f, HuiMotionTokens.SPRING_DEFAULT_SPATIAL_STIFFNESS)
        assertEquals(0.6f, HuiMotionTokens.SPRING_FAST_SPATIAL_DAMPING)
        assertEquals(800.0f, HuiMotionTokens.SPRING_FAST_SPATIAL_STIFFNESS)
        assertEquals(0.8f, HuiMotionTokens.SPRING_SLOW_SPATIAL_DAMPING)
        assertEquals(200.0f, HuiMotionTokens.SPRING_SLOW_SPATIAL_STIFFNESS)
        assertEquals(1.0f, HuiMotionTokens.SPRING_DEFAULT_EFFECTS_DAMPING)
        assertEquals(1600.0f, HuiMotionTokens.SPRING_DEFAULT_EFFECTS_STIFFNESS)

        val defaultSpatial = HuiMotionTokens.expressiveDefaultSpatial<Float>() as SpringSpec<Float>
        assertEquals(0.8f, defaultSpatial.dampingRatio)
        assertEquals(380f, defaultSpatial.stiffness)

        val vec = defaultSpatial.vectorize(floatConverter)
        val initial = AnimationVector1D(0f)
        val target = AnimationVector1D(1f)
        val zeroVelocity = AnimationVector1D(0f)
        val samples = listOf(0, 50, 100, 150, 200, 300).map { ms ->
            vec.getValueFromNanos(ms * 1_000_000L, initial, target, zeroVelocity).value
        }
        assertEquals(0f, samples.first(), 1e-4f)
        assertTrue(samples[1] > 0f && samples[2] > samples[1] && samples.last() > 0.9f)

        val zeroScheme = HuiScaledExpressiveMotionScheme(0f)
        assertTrue(zeroScheme.defaultSpatialSpec<Float>() is SnapSpec)
        assertTrue(zeroScheme.fastEffectsSpec<Float>() is SnapSpec)

        assertEquals(0f, AospInterpolators.Emphasized.transform(0f))
        assertEquals(1f, AospInterpolators.Emphasized.transform(1f))
        assertTrue(AospInterpolators.PredictiveBack.transform(0.5f) > 0.5f)
    }

    @Test
    fun shapesSpaDimensAndBlurMathMatchAosp() {
        assertEquals(28.dp, HuiShapes.ExtraLargeValue)
        assertEquals(32.dp, HuiShapes.ExtraLargeIncreasedValue)
        assertEquals(48.dp, HuiShapes.ExtraExtraLargeValue)
        assertEquals(46.dp, HuiShapes.PanelExtraLargeValue)
        assertEquals(24.dp, SpaSettingsShapes.RadiusLarge3)
        assertEquals(72.dp, SpaSettingsDimens.PreferenceMinHeight)
        assertEquals(16.dp, SpaSettingsDimens.PaddingLarge)
        assertEquals(32.dp, CommonTileDimens.SideIconWidth)
        assertTrue(ShadeConfig.DualShadeEnabledByDefault)
        assertEquals(0.75f, ShadeConfig.InvocationGestureSplitRatio)
        assertEquals(72.dp, ShadeDimens.CommonTileHeight)

        assertEquals(0f, BlurTokens.blurRadiusOfRatio(0f))
        assertEquals(1f, BlurTokens.blurRadiusOfRatio(0.0001f), 0.01f)
        assertEquals(23f, BlurTokens.blurRadiusOfRatio(1f))
        assertEquals(11.5f, BlurTokens.blurRadiusOfRatioForAod(1f))
        assertEquals(0.dp, BlurTokens.shadeBlurRadiusDp(1f, supportsBlur = false))
        assertEquals(17.dp, BlurTokens.shadeBlurRadiusDp(0.5f, supportsBlur = true))
    }

    @Test
    fun fontScalingUiConfigAndExtractedAudioAreValid() {
        val px10 = UiConfiguration.Pixel10Primary
        assertEquals(1080, px10.widthPx)
        assertEquals(2424, px10.heightPx)
        assertEquals(2.625f, px10.density)

        val density = AndroidDensity(density = 2.625f, fontScale = 2.0f)
        val scaledPx = with(density) { androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp).toPx() }
        assertTrue(scaledPx < 30f * 2.0f * 2.625f)
        assertTrue(AndroidFontScaling.spToDp(30f, 2.0f) > 30f)

        val ready = SystemSoundAsset.entries.count { it.resolveExtractedFile().exists() }
        assertEquals(8, ready, "Expected all 8 AOSP QPR2 extracted sound assets on disk")
    }
}
