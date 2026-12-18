@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.tokens

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.hui.tokens.apps.ContactsTokens
import com.hui.tokens.apps.DialerTokens
import com.hui.tokens.apps.FilesTokens
import com.hui.tokens.apps.MessagesTokens
import com.hui.tokens.clock.ClockAlarmTokens
import com.hui.tokens.clock.ClockStopwatchTokens
import com.hui.tokens.clock.ClockTimerTokens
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
    fun clockAlarmTokensMatchGoogleClockResources() {
        // Google Clock 9.3 resources.arsc: list padding 16dp, extra-large corner 28dp.
        assertEquals(16f, ClockAlarmTokens.LIST_HORIZONTAL_PADDING_DP)
        assertEquals(28f, ClockAlarmTokens.CARD_CORNER_DP)
        // Reference-measured at 420dpi: 8dp card gap, 48sp time, 96dp FAB.
        assertEquals(8f, ClockAlarmTokens.CARD_GAP_DP)
        assertEquals(48f, ClockAlarmTokens.TIME_FONT_SP)
        assertEquals(96f, ClockAlarmTokens.FAB_SIZE_DP)
        assertTrue(ClockAlarmTokens.AMPM_FONT_SP < ClockAlarmTokens.TIME_FONT_SP)
        // Timer pad measured at 420dpi: 265px keys (101dp) at 105dp pitch, 34sp digits.
        assertEquals(101f, ClockTimerTokens.KEY_SIZE_DP)
        assertEquals(4f, ClockTimerTokens.KEY_GAP_DP)
        assertEquals(34f, ClockTimerTokens.KEY_FONT_SP)
        // Stopwatch measured at 420dpi: 10dp ring stroke, 47sp seconds.
        assertEquals(10f, ClockStopwatchTokens.RING_STROKE_DP)
        assertEquals(47f, ClockStopwatchTokens.SECONDS_FONT_SP)
        assertEquals(318f, ClockStopwatchTokens.RING_SIZE_DP)
        // Messages list measured at 420dpi: 40dp avatars, 16dp unread badge.
        assertEquals(40f, MessagesTokens.AVATAR_SIZE_DP)
        assertEquals(16f, MessagesTokens.BADGE_SIZE_DP)
        assertEquals(0xFFFA903E.toInt(), MessagesTokens.UNKNOWN_AVATAR_COLOR.toArgb())
        // Contacts seeded reference: teal #4ECDE6 avatars, 32dp section headers.
        assertEquals(0xFF4ECDE6.toInt(), ContactsTokens.AVATAR_COLOR.toArgb())
        assertEquals(32f, ContactsTokens.SECTION_HEADER_HEIGHT_DP)
        assertEquals(182f, ContactsTokens.DETAIL_AVATAR_DP)
        assertEquals(100f, ContactsTokens.DETAIL_INITIAL_FONT_SP)
        assertEquals(28f, ContactsTokens.AVATAR_INITIAL_FONT_SP)
        // Google Files category chip colors sampled from the reference capture.
        assertEquals(0xFFEA4335.toInt(), FilesTokens.chipIconColor("images")?.toArgb())
        assertEquals(0xFF34A853.toInt(), FilesTokens.chipIconColor("videos")?.toArgb())
        assertEquals(null, FilesTokens.chipIconColor("recent"))
        // Dialer keypad measured at 420dpi: 37sp digits, 96dp Call pill.
        assertEquals(37f, DialerTokens.KEY_FONT_SP)
        assertEquals(96f, DialerTokens.CALL_WIDTH_DP)
        assertEquals(64f, DialerTokens.KEY_HEIGHT_DP)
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

        // Proprietary audio is an optional, git-ignored local import (scripts/fetch-proprietary-assets.ps1);
        // the ordinary build must pass without it. Assert the catalog contract, and validate any file that is present.
        assertEquals(8, SystemSoundAsset.entries.size)
        SystemSoundAsset.entries.forEach { asset ->
            val file = asset.resolveExtractedFile()
            assertEquals(asset.filename, file.name)
            if (file.exists()) assertTrue(file.length() > 0L, "${asset.filename} is empty")
        }
    }

    @Test
    fun keyguardClockTokensMatchPinnedFlexClockSource() {
        val k = com.hui.tokens.keyguard.KeyguardClockTokens
        assertEquals(500f, k.lockscreenAxes.weight)
        assertEquals(100f, k.lockscreenAxes.width)
        assertEquals(200f, k.aodAxes.weight)
        assertEquals(85f, k.aodAxes.width)
        assertEquals(7, k.basePresets.size)
        assertEquals(600f to 80f, k.basePresets[2].let { it.weight to it.width })
        assertEquals(150f, k.fontSizeDp(large = true))
        assertEquals(86f * 0.98f, k.fontSizeDp(large = false), 1e-4f)
        assertEquals(120f, k.forSmallClock(k.lockscreenAxes.copy(width = 150f)).width)
        assertEquals(100f, k.forSmallClock(k.lockscreenAxes).width)
        assertEquals(300f, k.SMALL_CLOCK_WEIGHT)
        // CHARGE/FIDGET PathInterpolator(0.26873, 0, 0.45042, 1): endpoints and independently solved y(x=0.5)
        assertEquals(0f, k.chargeEasing.transform(0f), 1e-4f)
        assertEquals(1f, k.chargeEasing.transform(1f), 1e-4f)
        assertEquals(0.66538f, k.chargeEasing.transform(0.5f), 1e-3f)
        // step delays: digitOrder * 0.033 * scale
        assertEquals(listOf(0f, 0.033f, 0.066f, 0.099f), k.stepLeftDelays.map { Math.round(it * 1000f) / 1000f })
        assertEquals(0.198f, k.flexiStepLeftDelays.max(), 1e-4f)
        assertEquals(0.033f, k.stepRightDelays[0], 1e-6f)
        assertEquals(200f, k.chargeDists.first { it.tag == "wght" }.distance)
        assertEquals(10f, k.fidgetDists.first { it.tag == "wdth" }.distance)
        val mid = k.lerp(k.lockscreenAxes, k.aodAxes, 0.5f)
        assertEquals(350f, mid.weight)
        assertEquals(92.5f, mid.width)
    }

    @Test
    fun keyguardLayoutTokensMatchPinnedSystemUiDimens() {
        val k = com.hui.tokens.keyguard.KeyguardLayoutTokens
        assertEquals(48f, k.AFFORDANCE_SIZE_DP)
        assertEquals(24f, k.AFFORDANCE_RADIUS_DP)
        assertEquals(k.AFFORDANCE_SIZE_DP / 2f, k.AFFORDANCE_RADIUS_DP)
        // keyguard_indication_area_padding (82dp) must be at least affordance width + horizontal offset (source comment).
        assertTrue(k.INDICATION_AREA_PADDING_DP >= k.AFFORDANCE_SIZE_DP + k.AFFORDANCE_HORIZONTAL_OFFSET_DP)
        assertEquals(110f, k.MIN_SWIPE_AMOUNT_DP)
        assertEquals(32f, k.NOTIFICATION_SCRIM_CORNER_RADIUS_DP)
    }

    @Test
    fun flexClockLayoutMatchesViewGroupMath() {
        val L = com.hui.tokens.keyguard.KeyguardClockLayout
        val sizes = listOf(com.hui.tokens.keyguard.KeyguardClockLayout.Size(100f, 200f), com.hui.tokens.keyguard.KeyguardClockLayout.Size(80f, 190f), com.hui.tokens.keyguard.KeyguardClockLayout.Size(90f, 200f), com.hui.tokens.keyguard.KeyguardClockLayout.Size(60f, 180f))
        val g = L.groupSize(sizes, 8f)
        assertEquals(200f, g.w); assertEquals(408f, g.h)
        val f = L.childFrames(sizes, 8f)
        // first digit: column 0, centred in 100-wide cell (midX = 200/4 = 50): x = 50 - 50 = 0, y = 0
        assertEquals(0f, f[0].left); assertEquals(0f, f[0].top)
        // second hour digit: column 1 -> x = 100 + 50 - 40 = 110; vertically centred: (200-190)/2 = 5
        assertEquals(110f, f[1].left); assertEquals(5f, f[1].top)
        // minute row starts at maxH + yBuffer = 208, plus centring (200-180)/2 for the 4th digit
        assertEquals(208f, f[2].top); assertEquals(218f, f[3].top)
        assertEquals(100f + 50f - 30f, f[3].left)
        // digit pair mode: 2 children, xScale 1
        val pair = L.childFrames(listOf(com.hui.tokens.keyguard.KeyguardClockLayout.Size(150f, 200f), com.hui.tokens.keyguard.KeyguardClockLayout.Size(120f, 200f)), 8f)
        assertEquals(0f, pair[0].left); assertEquals(15f, pair[1].left); assertEquals(208f, pair[1].top)
        // step offsets: no offset outside (0,1); rightward travel starts with delays 1,0,3,2
        assertEquals(listOf(0f, 0f, 0f, 0f), L.flexiStepOffsets(0f, 100f, 0f))
        val o = L.flexiStepOffsets(0f, 100f, 0.5f)
        assertEquals(4, o.size)
        assertTrue(o[1] > o[0]) // digit with delay 0 has advanced further, so it is closer to currentX
    }

    @Test
    fun keyguardSceneLayoutMatchesLockscreenSceneLayout() {
        val L = com.hui.tokens.keyguard.KeyguardSceneLayout
        // Pixel 10: 1080x2424 @ 2.625: radius 36dp -> 95px (94.5 rounds up), margin 74dp -> 194px (194.25)
        val b = L.lockIconBounds(1080, 2424, 2.625f)
        assertEquals(540, (b.left + b.right) / 2)
        assertEquals(95 * 2, b.width)
        assertEquals(2424 - (194 + 95), (b.top + b.bottom) / 2)
        assertEquals(36 * 2.625f, 94.5f)
        assertEquals(b.top - 95, L.upperRegionMaxHeight(b, 95))
        assertEquals(2424 - b.bottom, L.lowerRegionMaxHeight(2424, b))
        // scaleFactor shrinks icon and margin together
        val half = L.lockIconBounds(1080, 2424, 2.625f, 0.5f)
        assertEquals(47 * 2, half.width)
        assertEquals(0, L.upperRegionMaxHeight(b, 5000))
    }

    @Test
    fun bouncerPinTokensMatchPinBouncerSource() {
        val k = com.hui.tokens.keyguard.BouncerPinTokens
        assertEquals(24f, k.horizontalSpacingDp)
        assertEquals(84f, k.BUTTON_MAX_SIZE_DP)
        assertEquals(67f / 84f, k.ERROR_SHRINK_FACTOR)
        assertEquals(0.5f, k.RADIUS_FRACTION_RESTING)
        assertEquals(0.25f, k.RADIUS_FRACTION_PRESSED)
        assertEquals(0f, k.pressedEasing.transform(0f)); assertEquals(0.5f, k.pressedEasing.transform(0.5f), 1e-6f)
        assertTrue(k.releasedEasing.transform(0.5f) > 0.5f) // standard easing is front-loaded
        assertEquals(12, k.BUTTON_COUNT)
        assertEquals(33 * 11, k.ERROR_STAGGER_DELAY_MS * (k.BUTTON_COUNT - 1))
    }

    @Test
    fun bouncerPatternTokensMatchPatternBouncerSource() {
        val k = com.hui.tokens.keyguard.BouncerPatternTokens
        assertEquals(1.5f, k.selectedDotScale)
        assertEquals(12, k.failureDotDiameterDp)
        assertEquals(0.75f, k.failureDotScale)
        assertEquals(450 + 33 * 2, k.entryMoveDurationMs(2))
        assertEquals(120f, k.entryInitialOffsetDp(2))
        // 348dp square at 2.625: 913.5px; spacing = 304.5, no offset when the grid fills the area.
        val sp = k.spacing(913.5f, 913.5f, 3, 3)
        assertEquals(304.5f, sp)
        assertEquals(0f, k.offset(913.5f, sp, 3, centered = true))
        assertEquals(304.5f / 2f, k.dotCenter(0, sp, 0f))
        // Non-centred axis pushes dots to the end.
        assertEquals(100f, k.offset(400f, 100f, 3, centered = false))
        assertEquals(50f, k.offset(400f, 100f, 3, centered = true))
        // lineAlpha curve: 0 under 0.3 spacing, 1 from 0.55 spacing.
        assertEquals(0f, k.lineAlpha(100f, 30f)); assertEquals(1f, k.lineAlpha(100f, 55f), 1e-6f)
        assertEquals(0.4f, k.lineAlpha(100f, 40f), 1e-6f)
        assertEquals(1f, k.lineAlpha(100f))
    }

    @Test
    fun patternHitTestMatchesViewModel() {
        val k = com.hui.tokens.keyguard.BouncerPatternTokens
        // 300px container -> 100px cells, hit radius 0.6 * 100 / 2 = 30px
        assertEquals(1, k.hitDot(50f, 50f, 300))
        assertEquals(1, k.hitDot(79f, 50f, 300))
        assertEquals(null, k.hitDot(81f, 50f, 300))
        assertEquals(5, k.hitDot(150f, 150f, 300))
        assertEquals(9, k.hitDot(250f, 270f, 300))
        assertEquals(null, k.hitDot(-1f, 50f, 300))
        assertEquals(null, k.hitDot(350f, 50f, 300))
        assertEquals(3, k.hitDot(250f + 5f, 50f, 300, horizontalOffsetPx = 0f))
        // offsets shift the grid
        assertEquals(1, k.hitDot(70f, 60f, 300, horizontalOffsetPx = 20f, verticalOffsetPx = 10f))
    }

    @Test
    fun bouncerContentTokensMatchStandardLayoutAndStrings() {
        val k = com.hui.tokens.keyguard.BouncerContentTokens
        assertEquals(0f, k.outputSpacerDp(isPattern = true, windowHeightDp = 923f))
        assertEquals(96f, k.outputSpacerDp(isPattern = false, windowHeightDp = 923f)) // Pixel 10: 2424px / 2.625 = 923dp
        assertEquals(64f, k.outputSpacerDp(isPattern = false, windowHeightDp = 800f))
        assertEquals("Enter PIN", k.defaultMessage(com.hui.tokens.keyguard.BouncerContentTokens.Method.PIN))
        assertEquals("Draw pattern", k.defaultMessage(com.hui.tokens.keyguard.BouncerContentTokens.Method.PATTERN))
        assertEquals("Wrong password. Try again.", k.incorrectInputMessage(com.hui.tokens.keyguard.BouncerContentTokens.Method.PASSWORD))
        assertEquals("Try again in 30 seconds", k.lockoutMessage(com.hui.tokens.keyguard.BouncerContentTokens.Method.PIN, 30).primary)
        assertEquals("Try again in 1 second", k.lockoutMessage(com.hui.tokens.keyguard.BouncerContentTokens.Method.PIN, 1).primary)
        assertEquals("Try again in 2 minutes", k.lockoutMessage(com.hui.tokens.keyguard.BouncerContentTokens.Method.PIN, 61).primary)
        assertEquals("Try again in 90 minutes", k.lockoutMessage(com.hui.tokens.keyguard.BouncerContentTokens.Method.PIN, 90 * 60L).primary)
        assertEquals("Try again in 2 hours", k.lockoutMessage(com.hui.tokens.keyguard.BouncerContentTokens.Method.PIN, 90 * 60L + 1).primary)
        assertEquals("Try again in 2 days", k.lockoutMessage(com.hui.tokens.keyguard.BouncerContentTokens.Method.PIN, 36 * 3600L + 1).primary)
        assertTrue(k.lockoutMessage(com.hui.tokens.keyguard.BouncerContentTokens.Method.PATTERN, 5).secondary.startsWith("Too many attempts with incorrect pattern\nLearn more at"))
    }

    @Test
    fun bouncerPinShapesMatchBouncerShapeAvds() {
        val k = com.hui.tokens.keyguard.BouncerPinShapes
        assertEquals(6, k.shapes.size)
        assertEquals(30f, k.SHAPE_SIZE_DP)
        k.shapes.forEach { sh ->
            val d = k.numbers(sh.dot); val p = k.numbers(sh.peak)
            assertEquals(d.size, p.size) // morphable: same command structure
            assertEquals(2 + 6 * ((d.size - 2) / 6), d.size)
        }
        assertEquals(-8.34f, k.numbers(k.shapes[0].dot)[0]) // bouncer_shape_1 static path start
        assertEquals(18.859f, k.shapes[4].centreY)
        assertEquals(k.shapes[1], k.shapeFor(7))
        assertEquals(0f, k.scaleIn(0f), 1e-4f); assertEquals(1f, k.scaleIn(67f), 1e-4f)
        assertEquals(0f, k.morphProgress(33f)); assertEquals(1f, k.morphProgress(67f)); assertEquals(0f, k.morphProgress(350f))
        assertEquals(0.5f, k.morphProgress(50f), 1e-4f)
    }

    @Test
    fun sceneSwipeCommitMatchesDraggableHandler() {
        val k = com.hui.tokens.keyguard.SceneSwipeCommit
        val d = 2.625f; val dist = -1212f // swipe up, 0.5 * 2424px
        assertEquals(false, k.shouldCommit(-100f, dist, 0f, d))            // < 56dp (147px), not closer
        assertEquals(true, k.shouldCommit(-150f, dist, 0f, d))             // >= 56dp
        assertEquals(true, k.shouldCommit(-20f, dist, -400f, d))           // fling up beyond 125dp/s
        assertEquals(false, k.shouldCommit(-300f, dist, 400f, d))          // fling down cancels
        assertEquals(false, k.shouldCommit(10f, dist, -1000f, d))          // offset in the wrong direction
        assertEquals(true, k.shouldCommit(-700f, dist, 0f, d, wasCommitted = true)) // closer to target
    }

    @Test
    fun aodBurnInMatchesBurnInHelperMath() {
        val k = com.hui.tokens.keyguard.AodBurnInTokens
        val minute = 60_000L
        assertEquals(0, k.offsetPx(0L, 21, true))
        assertEquals(21, k.offsetPx(43 * minute / 2, 21, true))           // half period -> full amplitude
        assertEquals(10, k.offsetPx(43 * minute / 4, 21, true))           // quarter period, truncated
        assertEquals(0, k.offsetPx(43 * minute, 21, true))                // full period -> back to 0
        assertEquals(0.75f, k.burnInScale(0L), 1e-6f)
        assertEquals(0.95f, k.burnInScale(181 * minute / 2), 1e-5f)
        val m0 = k.movement(0L, 2.625f)                                    // x = 0; y = 0*2 - 131 is floored by max(topInset - minViewY = 0, y)
        assertEquals(0, m0.translationX); assertEquals(0, m0.translationY); assertEquals(0.75f, m0.scale, 1e-6f)
        assertEquals(131, k.movement(271 * minute / 2, 2.625f).translationY) // half period: offset 131 -> 131*2-131
        val off = k.movement(0L, 2.625f, interpolated = 0f)                // leaving AOD: no burn-in shift, scale -> 0.9
        assertEquals(0, off.translationX); assertEquals(0, off.translationY); assertEquals(0.9f, off.scale, 1e-6f)
        assertEquals(40, k.movement(0L, 2.625f, 1f, topInsetPx = 100, minViewYPx = 60).translationY) // floor = topInset - minViewY
    }

    @Test
    fun clockSizeDecisionMatchesKeyguardClockInteractor() {
        val k = com.hui.tokens.keyguard.KeyguardClockTokens
        val S = com.hui.tokens.keyguard.KeyguardClockTokens.ClockSize.SMALL
        val L = com.hui.tokens.keyguard.KeyguardClockTokens.ClockSize.LARGE
        assertEquals(L, k.clockSize(isFullWidthShade = true, hasNotifications = false, hasMedia = false))
        assertEquals(S, k.clockSize(isFullWidthShade = true, hasNotifications = true, hasMedia = false))
        assertEquals(S, k.clockSize(isFullWidthShade = true, hasNotifications = false, hasMedia = true))
        assertEquals(L, k.clockSize(isFullWidthShade = false, hasNotifications = true, hasMedia = false))
        assertEquals(S, k.clockSize(isFullWidthShade = false, hasNotifications = false, hasMedia = true))
        assertEquals(L, k.clockSize(isFullWidthShade = false, hasNotifications = false, hasMedia = true, isDozing = true))
        assertEquals(S, k.clockSize(selectedSmall = true, isFullWidthShade = true, hasNotifications = false, hasMedia = false))
        assertEquals(L, k.clockSize(forced = L, isFullWidthShade = true, hasNotifications = true, hasMedia = true))
    }

    @Test
    fun keyguardIndicationStringsMatchResKeyguard() {
        val k = com.hui.tokens.keyguard.KeyguardIndicationTokens
        assertEquals(null, k.chargingText(false, 50))
        assertEquals("94% • Charging", k.chargingText(true, 94))
        assertEquals("Charged", k.chargingText(true, 100))
        assertEquals("20% • Charging wirelessly", k.chargingText(true, 20, wireless = true))
        assertEquals("20% • Charging rapidly", k.chargingText(true, 20, speed = com.hui.tokens.keyguard.KeyguardIndicationTokens.ChargeSpeed.FAST))
        assertEquals("Swipe up to open", k.UNLOCK_HINT)
    }

    @Test
    fun lockscreenFadeOutRootFractionMatchesTransition() {
        val k = com.hui.tokens.keyguard.BouncerContentTokens
        assertEquals(1f, k.lockscreenAlpha(0f, 0f))
        assertEquals(0f, k.lockscreenAlpha(0.2f, 0.3f), 1e-6f)  // Root fully faded by 20% of progress
        assertEquals(0.5f, k.lockscreenAlpha(0.1f, 0f), 1e-6f)
        assertEquals(0f, k.lockscreenAlpha(1f, 1f))
    }

    @Test
    fun notificationStackFitMatchesSizeCalculator() {
        val k = com.hui.tokens.keyguard.NotificationStackFit
        val h = listOf(100f, 100f, 100f); val g = listOf(2f, 2f, 2f)
        assertEquals(3, k.maxCount(h, gaps = g, notifSpace = 400f, shelfSpace = 0f, shelfHeight = 48f))   // all fit, no shelf
        assertEquals(2, k.maxCount(h, gaps = g, notifSpace = 300f, shelfSpace = 0f, shelfHeight = 48f))   // 2*102 + (2+48) shelf = 254 <= 300; 3*102=306 > 300
        assertEquals(1, k.maxCount(h, gaps = g, notifSpace = 160f, shelfSpace = 0f, shelfHeight = 48f))   // 102 + 50 = 152 <= 160; 2 -> 204+50 > 160
        assertEquals(0, k.maxCount(h, gaps = g, notifSpace = 0f, shelfSpace = 0f, shelfHeight = 48f))     // no space
        assertEquals(1, k.maxCount(h, gaps = g, notifSpace = 400f, shelfSpace = 0f, shelfHeight = 48f, maxKeyguard = 1)) // config cap
        assertEquals(3, k.maxCount(h, gaps = g, notifSpace = 306f, shelfSpace = 0f, shelfHeight = 48f))   // exact fit, no shelf for last
    }

    @Test
    fun bluetoothDetailDialogMatchesPinnedLayout() {
        val b = com.hui.tokens.statusbar.BluetoothDetailTokens
        assertEquals(152f, b.PROGRESS_WIDTH_DP); assertEquals(4f, b.PROGRESS_HEIGHT_DP); assertEquals(16f, b.PROGRESS_TOP_MARGIN_DP)
        assertEquals(21f, b.SCROLL_TOP_MARGIN_DP); assertEquals(145f, b.SCROLL_MIN_HEIGHT_DP); assertEquals(68f, b.TOGGLE_ROW_HEIGHT_DP)
        assertEquals(40f, b.TOGGLE_SWITCH_PADDING_END_DP); assertEquals(64f, b.DEVICE_ROW_HEIGHT_DP); assertEquals(26f, b.DEVICE_ROW_PADDING_START_DP)
        assertEquals(24f, b.DIALOG_SIDE_PADDING_DP); assertEquals(18f, b.DIALOG_BOTTOM_PADDING_DP); assertEquals(9f, b.DONE_MARGIN_TOP_DP)
    }

    @Test
    fun patternMinimumLengthMatchesLockPatternUtils() {
        assertEquals(4, com.hui.tokens.keyguard.BouncerContentTokens.MIN_PATTERN_LENGTH)
    }

    @Test
    fun keyguardSettingsPopupMatchesPinnedResources() {
        val k = com.hui.tokens.keyguard.KeyguardLayoutTokens
        assertEquals(48f, k.SETTINGS_MENU_MIN_HEIGHT_DP); assertEquals(24f, k.SETTINGS_MENU_RADIUS_DP)
        assertEquals(12f, k.SETTINGS_MENU_PADDING_DP); assertEquals(24f, k.SETTINGS_MENU_ICON_DP)
        assertEquals(8f, k.SETTINGS_MENU_ICON_END_MARGIN_DP); assertEquals(14f, k.SETTINGS_MENU_TEXT_SIZE_SP)
        assertEquals(5000L, k.SETTINGS_MENU_AUTO_HIDE_MS); assertEquals("Customize lock screen", k.SETTINGS_MENU_TEXT)
    }

    @Test
    fun notificationShelfIconLayoutFollowsIconContainer() {
        val k = com.hui.tokens.keyguard.NotificationStackFit
        // 100px wide, 10px padding, 20px icons: usable 80px. Icons 0..2 start at x=10,30,50 and need x+40<=90 -> 10,30,50 fit, 70 does not.
        assertEquals(3, k.visibleIcons(total = 6, widthPx = 100f, paddingPx = 10f, iconSizePx = 20f))
        // The last child only needs one icon width: 4 icons end exactly at 90.
        assertEquals(4, k.visibleIcons(total = 4, widthPx = 100f, paddingPx = 10f, iconSizePx = 20f))
        assertEquals(0, k.visibleIcons(total = 0, widthPx = 100f, paddingPx = 10f, iconSizePx = 20f))
        assertEquals(22f, k.SHELF_ICON_SLOT_SP); assertEquals(15f, k.SHELF_ICON_DRAWING_DP)
        assertEquals(2f, k.OVERFLOW_DOT_RADIUS_SP); assertEquals(3f, k.OVERFLOW_DOT_PADDING_SP)
    }

    @Test
    fun notificationStackGapsMatchStackScrollAlgorithm() {
        val k = com.hui.tokens.keyguard.NotificationStackFit
        assertEquals(2f, k.gapDp(0, beginsSection = true))   // first row: divider only
        assertEquals(2f, k.gapDp(1, beginsSection = false))  // same section: divider only
        assertEquals(6f, k.gapDp(2, beginsSection = true))   // new section: 4dp lockscreen gap + 2dp divider
    }

    @Test
    fun shadeTransitionFadesMatchToSingleShade() {
        val k = com.hui.tokens.keyguard.ShadeTransitionTokens
        assertEquals(0f, k.headerAlpha(0f)); assertEquals(0.5f, k.headerAlpha(0.25f), 1e-6f); assertEquals(1f, k.headerAlpha(0.5f)); assertEquals(1f, k.headerAlpha(1f))
        assertEquals(0f, k.footerAlpha(0.58f)); assertEquals(1f, k.footerAlpha(1f)); assertEquals(0f, k.footerAlpha(0.3f))
        assertEquals(0f, k.stackAlpha(0.42f), 1e-6f); assertEquals(1f, k.stackAlpha(1f), 1e-6f)
        assertEquals(true, k.stackAlpha(0.71f) > 0f && k.stackAlpha(0.71f) < 1f)
        assertEquals(500, k.DURATION_MS)
    }

    @Test
    fun unifiedBatteryMatchesBatteryLayersDrawable() {
        val b = com.hui.tokens.statusbar.UnifiedBatteryTokens
        val r = b.fillRect(b.fillInset(true))
        assertEquals(3.5f, r[0]); assertEquals(22.5f, r[2]); assertEquals(19f, r[2] - r[0])
        assertEquals(1.5f, b.fillInset(false)); assertEquals(4.5f, b.fillClearStrokeWidth(1.5f)); assertEquals(1.5f, b.fillClearStrokeWidth(0f))
        assertEquals(0, b.emptyWidth(100, 190f)); assertEquals(95, b.emptyWidth(50, 190f)); assertEquals(188, b.emptyWidth(1, 190f))
        assertEquals(2f + 10f - 1.5f + 0f, b.textBaselineY() - 0f, 1e-6f)
        assertEquals(com.hui.tokens.statusbar.UnifiedBatteryTokens.ColorProfile.Active, b.colorProfile(true, true, true)); assertEquals(com.hui.tokens.statusbar.UnifiedBatteryTokens.ColorProfile.Warning, b.colorProfile(false, true, true))
        assertEquals(true, b.isLow(20)); assertEquals(false, b.isLow(21))
        assertEquals(0xFF80868BL, b.light.fillFor(com.hui.tokens.statusbar.UnifiedBatteryTokens.ColorProfile.None, false)); assertEquals(0xFF9AA0A6L, b.light.fillFor(com.hui.tokens.statusbar.UnifiedBatteryTokens.ColorProfile.None, true))
    }

    @Test
    fun mobileSignalBarsMatchSettingsLibVectors() {
        val m = com.hui.tokens.statusbar.MobileSignalTokens
        assertEquals(4, m.barPaths.size)
        assertEquals(listOf(1f, 1f, 0.45f, 0.45f), (0..3).map { m.barAlpha(it, 2) })
        assertEquals(listOf(0.45f, 0.45f, 0.45f, 0.45f), (0..3).map { m.barAlpha(it, 0) })
        assertEquals(listOf(1f, 1f, 1f, 1f), (0..3).map { m.barAlpha(it, 4) })
    }

    @Test
    fun wifiSignalMatchesWifiIconsAndVectors() {
        val w = com.hui.tokens.statusbar.WifiSignalTokens
        assertEquals(listOf(0, 1, 2, 2, 3), (0..4).map { w.drawnLevel(it) })
        assertEquals(1f to 1f, w.arcAlphas(3)); assertEquals(0.45f to 0.45f, w.arcAlphas(1))
    }

    @Test
    fun predictiveBackMatchesCrossActivityBackAnimation() {
        val b = com.hui.tokens.motion.PredictiveBackTokens
        assertEquals(1f, b.scale(0f)); assertEquals(0.85f, b.scale(1f), 1e-6f)
        // 1080px wide, 8dp = 21px margin at 2.625: (1080 * 0.15 / 2) - 21 = 60
        assertEquals(60f, b.translationX(1f, 1080f, 21f, true), 1e-4f); assertEquals(0f, b.translationX(1f, 1080f, 21f, false))
        assertEquals(30f, b.translationX(.5f, 1080f, 21f, true), 1e-4f)
        assertEquals(0.8f, b.scrimAlpha(true)); assertEquals(0.2f, b.scrimAlpha(false))
    }

    @Test
    fun backGestureActivationMatchesBackPanelController() {
        val d = 2.625f
        fun tracker() = com.hui.tokens.motion.BackGestureTokens.Tracker(d, 1080f)
        // below the 16dp static threshold (42px) the gesture is not active
        tracker().apply { move(30f, 0f); assertEquals(false, active) }
        // past it: active, so release commits
        tracker().apply { move(30f, 0f); move(50f, 0f); assertEquals(true, active) }
        // reversing by 32dp (84px) deactivates
        tracker().apply { move(200f, 0f); move(150f, 0f); assertEquals(true, active); move(100f, 0f); assertEquals(false, active) }
        // vertical drift beyond 2x horizontal deactivates
        tracker().apply { move(100f, 0f); move(100f, 300f); assertEquals(false, active) }
        val ind = com.hui.tokens.motion.BackGestureTokens.Indicator
        assertEquals(1000f - 64f * d, ind.centerY(1000f, d), 1e-3f); assertEquals(64f * d, ind.centerY(100f, d), 1e-3f)
        assertEquals(20.8f, ind.arrowOffset(48f, 6.4f), 1e-4f)
        // progress is travel / min(width, 412dp = 1081px) -> 1080px wide
        tracker().apply { move(540f, 0f); assertEquals(0.5f, progress(), 1e-4f) }
    }

    @Test
    fun motionPauseDetectorMatchesQuickstep() {
        val d = 2.625f
        fun det() = com.hui.tokens.navigation.MotionPauseTokens.Detector(d)
        // two back-to-back very slow speeds (< 0.0285dp/ms = 0.0748px/ms) pause
        det().apply { addVelocity(-0.05f, 0); assertEquals(false, paused); addVelocity(-0.05f, 16); assertEquals(true, paused) }
        // first pause also triggers on rapid deceleration (< 0.6x previous) below the somewhat-fast speed (0.285dp/ms = 0.748px/ms)
        det().apply { addVelocity(-1.2f, 0); addVelocity(-0.5f, 16); assertEquals(true, paused) }
        // but not when still super fast
        det().apply { addVelocity(-3f, 0); addVelocity(-1.5f, 16); assertEquals(false, paused) }
        // a direction change is not a pause
        det().apply { addVelocity(-0.05f, 0); addVelocity(0.05f, 16); assertEquals(false, paused) }
        // paused stays paused until moving fast (1.4dp/ms = 3.675px/ms) twice
        det().apply { forcePause(); assertEquals(true, paused); addVelocity(-1f, 0); addVelocity(-1f, 16); assertEquals(true, paused); addVelocity(-4f, 32); addVelocity(-4f, 48); assertEquals(false, paused) }
        assertEquals(300L, det().forcePauseTimeoutMs)
    }

    @Test
    fun swipeUpEndTargetMatchesAbsSwipeUpHandler() {
        val m = com.hui.tokens.navigation.MotionPauseTokens
        val d = 2.625f
        assertEquals(com.hui.tokens.navigation.MotionPauseTokens.SwipeUpEndTarget.HOME, m.swipeUpEndTarget(-2f, false, d))      // fling up
        assertEquals(com.hui.tokens.navigation.MotionPauseTokens.SwipeUpEndTarget.LAST_TASK, m.swipeUpEndTarget(2f, false, d))  // fling down
        assertEquals(com.hui.tokens.navigation.MotionPauseTokens.SwipeUpEndTarget.RECENTS, m.swipeUpEndTarget(-0.2f, true, d))  // paused
        assertEquals(com.hui.tokens.navigation.MotionPauseTokens.SwipeUpEndTarget.RECENTS, m.swipeUpEndTarget(-3f, true, d))    // paused is never a fling
        assertEquals(com.hui.tokens.navigation.MotionPauseTokens.SwipeUpEndTarget.HOME, m.swipeUpEndTarget(-0.2f, false, d))    // slow upward, not paused: mCanSlowSwipeGoHome
        assertEquals(com.hui.tokens.navigation.MotionPauseTokens.SwipeUpEndTarget.LAST_TASK, m.swipeUpEndTarget(0.2f, false, d)) // slow downward
    }
}
