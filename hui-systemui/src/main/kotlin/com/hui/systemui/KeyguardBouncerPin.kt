@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.systemui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.tokens.color.LocalAndroidColors
import com.hui.tokens.keyguard.BouncerPinTokens
import com.hui.tokens.motion.LocalAnimScale
import com.hui.tokens.type.HuiSymbol
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * PIN pad of the bouncer, structured as `PinPad` / `PinPadButton` / `DigitButton` in PinBouncer.kt:
 * a 3-column grid of up-to-84dp buttons (digits 1-9, backspace, 0, enter), circle at rest morphing to a 0.25 radius
 * fraction while pressed, asymmetric press/release timing, 1.35x text stretch while pressed, and the staggered
 * shrink animation when authentication fails. Constants: [BouncerPinTokens].
 */
@Composable
internal fun BouncerPinPad(
    failureCount: Int,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAndroidColors.current
    val animScale = LocalAnimScale.current
    val scales = remember { List(BouncerPinTokens.BUTTON_COUNT) { Animatable(1f) } }
    LaunchedEffect(failureCount) {
        // showFailureAnimation: each button shrinks (linear, staggered by index) then reverts (legacy easing).
        if (failureCount > 0) coroutineScope {
            scales.forEachIndexed { index, a ->
                launch {
                    a.animateTo(BouncerPinTokens.ERROR_SHRINK_FACTOR, tween(
                        (BouncerPinTokens.ERROR_SHRINK_MS * animScale).toInt(),
                        delayMillis = (index * BouncerPinTokens.ERROR_STAGGER_DELAY_MS * animScale).toInt(),
                        easing = BouncerPinTokens.errorShrinkEasing))
                    a.animateTo(1f, tween((BouncerPinTokens.ERROR_REVERT_MS * animScale).toInt(), easing = BouncerPinTokens.errorRevertEasing))
                }
            }
        }
    }
    val digitBg = colors.surfaceEffect1                                   // BouncerColors.pinDigitBg (revamp2)
    val actionBg = if (isDarkBackground()) colors.surfaceEffect3 else colors.surfaceEffect0 // PinBouncerColors.actionButtonBg
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BouncerPinTokens.ROW_VERTICAL_SPACING_DP.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // Button order and stagger indices match PinPad: 0-8 digits 1-9, 9 backspace, 10 zero, 11 enter.
        for (row in 0 until 3) Row(horizontalArrangement = Arrangement.spacedBy(BouncerPinTokens.horizontalSpacingDp.dp)) {
            for (col in 0 until 3) {
                val digit = row * 3 + col + 1
                PinPadButton(digitBg, MaterialTheme.colorScheme.onSurface, { scales[digit - 1].value }, "key$digit", { onDigit(digit) }, stretchText = true) { c ->
                    Text(digit.toString(), color = c(), style = MaterialTheme.typography.labelSmallEmphasized.copy(fontSize = BouncerPinTokens.DIGIT_TEXT_SIZE_SP.sp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(BouncerPinTokens.horizontalSpacingDp.dp)) {
            PinPadButton(actionBg, MaterialTheme.colorScheme.onSurface, { scales[9].value }, "key_backspace", onBackspace, description = "Backspace") { c -> HuiSymbol("backspace", tint = c()) }
            PinPadButton(digitBg, MaterialTheme.colorScheme.onSurface, { scales[10].value }, "key0", { onDigit(0) }, stretchText = true) { c ->
                Text("0", color = c(), style = MaterialTheme.typography.labelSmallEmphasized.copy(fontSize = BouncerPinTokens.DIGIT_TEXT_SIZE_SP.sp))
            }
            PinPadButton(actionBg, MaterialTheme.colorScheme.onSurface, { scales[11].value }, "key_enter", onEnter, description = "Enter") { c -> HuiSymbol("check", tint = c()) }
        }
    }
}

@Composable
private fun isDarkBackground(): Boolean = MaterialTheme.colorScheme.surface.luminanceBelowHalf()

private fun Color.luminanceBelowHalf(): Boolean = (0.2126f * red + 0.7152f * green + 0.0722f * blue) < 0.5f

@Composable
private fun PinPadButton(
    background: Color,
    foreground: Color,
    scale: () -> Float,
    tag: String,
    onClick: () -> Unit,
    stretchText: Boolean = false,
    description: String? = null,
    content: @Composable (contentColor: () -> Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animScale = LocalAnimScale.current
    // Asymmetric spec: fast to pressed (100ms linear), slow on release (420ms standard).
    val easing = if (isPressed) BouncerPinTokens.pressedEasing else BouncerPinTokens.releasedEasing
    val duration = ((if (isPressed) BouncerPinTokens.PRESSED_DURATION_MS else BouncerPinTokens.RELEASED_DURATION_MS) * animScale).toInt()
    val radiusFraction by animateFloatAsState(if (isPressed) BouncerPinTokens.RADIUS_FRACTION_PRESSED else BouncerPinTokens.RADIUS_FRACTION_RESTING, tween(duration, easing = easing), label = "pin radius")
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(if (isPressed) colors.primaryContainer else background, tween(duration, easing = easing), label = "pin bg")
    val contentColor by animateColorAsState(if (isPressed) colors.onPrimaryContainer else foreground, tween(duration, easing = easing), label = "pin fg")
    val textScaleX by animateFloatAsState(if (isPressed && stretchText) BouncerPinTokens.PRESSED_TEXT_SCALE_X else BouncerPinTokens.NORMAL_TEXT_SCALE_X, label = "pin text")
    Box(
        Modifier.size(BouncerPinTokens.BUTTON_MAX_SIZE_DP.dp)
            .graphicsLayer { scaleX = scale(); scaleY = scale() }
            .drawBehind { drawRoundRect(container, cornerRadius = CornerRadius(radiusFraction * size.height)) }
            .clip(CircleShape)
            .semantics { role = Role.Button; contentDescription = description ?: tag.removePrefix("key") }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        val press = PressInteraction.Press(offset)
                        interactionSource.emit(press)
                        val start = System.nanoTime()
                        val released = tryAwaitRelease()
                        // isPressed stays true at least the press animation duration (pinPadButtonInput).
                        val elapsed = (System.nanoTime() - start) / 1_000_000
                        delay((BouncerPinTokens.PRESSED_DURATION_MS * animScale).toLong() - elapsed)
                        interactionSource.emit(if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                    },
                    onTap = { onClick() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.graphicsLayer { scaleX = textScaleX }) { content { contentColor } }
    }
}
