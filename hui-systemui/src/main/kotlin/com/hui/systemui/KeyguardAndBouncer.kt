@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.hui.systemui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.systemui.tokens.BouncerTokens
import com.hui.systemui.tokens.KeyguardLayoutTokens
import com.hui.tokens.effects.aospSurfaceBlur
import com.hui.tokens.motion.AospInterpolators
import com.hui.tokens.motion.HuiMotionTokens
import com.hui.tokens.motion.LocalAnimScale
import com.hui.tokens.type.HuiSymbol
import com.hui.tokens.type.HuiTypefaces
import kotlin.math.ceil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Always-On Display (AOD) & Sleep screen with dimmed thin FlexClock axis and UDFPS affordance.
 */
@Composable
internal fun AodScreen(state: SystemUiState) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { state.wake() }
            .padding(vertical = 72.dp, horizontal = 24.dp),
    ) {
        if (state.alwaysOn) {
            Column(
                Modifier.align(Alignment.TopCenter).padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.shortDateText,
                    color = Color.White.copy(alpha = KeyguardLayoutTokens.AOD_CLOCK_ALPHA),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (state.clockStyle == 0) "${state.hourText}\n${state.minuteText}" else "${state.hourText}:${state.minuteText}",
                    color = Color.White.copy(alpha = KeyguardLayoutTokens.AOD_CLOCK_ALPHA),
                    fontFamily = remember(state.clockStyle) {
                        HuiTypefaces.clockFamily(weight = 300, width = if (state.clockStyle == 1) 80f else 100f)
                    },
                    fontSize = (if (state.clockStyle == 0) 96f else KeyguardLayoutTokens.AOD_CLOCK_SP).sp,
                    lineHeight = (if (state.clockStyle == 0) 92f else KeyguardLayoutTokens.AOD_CLOCK_SP).sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (state.charging) "Charging · ${state.batteryPercent}%" else "${state.batteryPercent}%",
                    color = Color.White.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 128.dp)
                    .size(KeyguardLayoutTokens.udfpsButtonSize)
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HuiSymbol("fingerprint", size = KeyguardLayoutTokens.udfpsIconSize, tint = Color.White.copy(alpha = 0.65f))
            }
        } else {
            Text(
                text = "Tap to wake",
                color = Color(0xFF777777),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

/**
 * Keyguard Lockscreen (LockscreenContent + FlexClock + Notification Shelf + Quick Affordances + UDFPS).
 */
@Composable
internal fun LockScreen(state: SystemUiState, onOpenApp: (String) -> Unit) {
    val hasNotifications = state.notifications.isNotEmpty()
    val animScale = LocalAnimScale.current
    val clockSize by animateFloatAsState(
        targetValue = if (hasNotifications) KeyguardLayoutTokens.SMALL_CLOCK_SP else KeyguardLayoutTokens.LARGE_CLOCK_SP,
        animationSpec = HuiMotionTokens.expressiveDefaultSpatial(animScale = animScale),
        label = "keyguardClockSize",
    )
    var pullUpDrag by remember { mutableStateOf(0f) }
    val pullProgress = ((-pullUpDrag) / 360f).coerceIn(0f, 1f)

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(com.hui.tokens.color.WallpaperTokens.darkGradient))
            .aospSurfaceBlur(progressProvider = { pullProgress * 0.4f })
            .pointerInput(state) {
                var drag = 0f
                detectVerticalDragGestures(
                    onDragStart = { drag = 0f; pullUpDrag = 0f },
                    onDragCancel = { pullUpDrag = 0f },
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        drag += amount
                        pullUpDrag = drag.coerceAtMost(0f)
                    },
                    onDragEnd = {
                        pullUpDrag = 0f
                        if (drag < -64.dp.toPx()) state.requestUnlock()
                    },
                )
            },
    ) {
        // Carrier label top-left (fresh PIN reference, batch 45).
        Text(
            state.carrierName,
            Modifier.align(Alignment.TopStart).padding(start = 24.dp, top = 8.dp),
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = pullUpDrag * 0.2f
                    alpha = (1f - pullProgress * 0.35f).coerceIn(0.4f, 1f)
                }
                .padding(top = 56.dp, bottom = 110.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = if (hasNotifications) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            if (!hasNotifications) {
                // Large clock centered layout (C02_lock_large_clock)
                Text(state.dateText, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(54.dp))
                Text(
                    text = if (state.clockStyle == 0) "${state.hourText}\n${state.minuteText}" else "${state.hourText}:${state.minuteText}",
                    color = Color(0xFFDCE5FF),
                    fontFamily = remember(state.clockStyle) {
                        HuiTypefaces.clockFamily(weight = 600, width = if (state.clockStyle == 1) 80f else 100f)
                    },
                    fontSize = clockSize.sp,
                    lineHeight = (clockSize * 0.94f).sp,
                    letterSpacing = (-2).sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HuiSymbol("sunny", size = 18.dp, filled = true, tint = Color(0xFFFFDCA0))
                    Spacer(Modifier.width(6.dp))
                    Text("28°", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
            } else {
                // Compact top-start aligned FlexClock + At a Glance above notification stack (C01_lock_notifications)
                Column(Modifier.padding(horizontal = 24.dp)) {
                    Text(
                        text = "${state.hourText}:${state.minuteText}",
                        color = Color(0xFFDCE5FF),
                        fontFamily = remember(state.clockStyle) {
                            // Reference compact clock is thin-weight.
                            HuiTypefaces.clockFamily(weight = 300, width = if (state.clockStyle == 1) 80f else 100f)
                        },
                        fontSize = clockSize.sp,
                        lineHeight = (clockSize * 0.98f).sp,
                        letterSpacing = (-1).sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(state.dateText, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(12.dp))
                        HuiSymbol("sunny", size = 18.dp, filled = true, tint = Color(0xFFFFDCA0))
                        Spacer(Modifier.width(4.dp))
                        Text("28°", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.notifications.take(3).forEach { NotificationCard(it, state, onOpenApp) }
                    if (state.notifications.size > 3) {
                        Surface(
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.20f),
                            contentColor = Color.White,
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                state.notifications.drop(3).take(4).forEach { extra ->
                                    HuiSymbol(extra.symbol, size = 16.dp, tint = Color.White)
                                }
                                Text("+${state.notifications.size - 3}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Bottom UDFPS ring, indication area, and Quick Affordance pills
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = KeyguardLayoutTokens.indicationMarginBottom),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.securityMode == SecurityMode.SWIPE) {
                // Swipe lockscreen (fresh reference, batch 47): open-lock glyph +
                // charging indication only — no fingerprint ring or hint text when
                // no biometric is enrolled on this device state.
                IconButton(onClick = { state.requestUnlock() }) {
                    HuiSymbol("lock_open", size = 24.dp, tint = Color.White)
                }
                Spacer(Modifier.height(6.dp))
                if (state.charging) {
                    Text(
                        if (state.batteryPercent >= 100) "Charged" else "Charging · ${state.batteryPercent}%",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            } else {
                // Credential lockscreen (reference): small lock glyph + charging indication only.
                IconButton(onClick = { state.requestUnlock() }) {
                    HuiSymbol("lock", size = 24.dp, tint = Color.White)
                }
                Spacer(Modifier.height(6.dp))
                if (state.charging) {
                    Text(
                        if (state.batteryPercent >= 100) "Charged" else "Charging · ${state.batteryPercent}%",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (state.securityMode == SecurityMode.SWIPE) Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    horizontal = KeyguardLayoutTokens.affordanceHorizontalOffset + 8.dp,
                    vertical = KeyguardLayoutTokens.affordanceVerticalOffset,
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .size(KeyguardLayoutTokens.affordanceWidth, KeyguardLayoutTokens.affordanceHeight)
                    .clip(RoundedCornerShape(KeyguardLayoutTokens.affordanceRadius))
                    .clickable { state.flashlight = !state.flashlight }
                    .semantics { contentDescription = if (state.flashlight) "Turn off flashlight" else "Turn on flashlight" },
                shape = RoundedCornerShape(KeyguardLayoutTokens.affordanceRadius),
                color = if (state.flashlight) MaterialTheme.colorScheme.primaryContainer else Color.Black.copy(alpha = 0.38f),
                contentColor = if (state.flashlight) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    HuiSymbol(if (state.flashlight) "flashlight_on" else "flashlight_off", size = 22.dp)
                }
            }
            Surface(
                modifier = Modifier
                    .size(KeyguardLayoutTokens.affordanceWidth, KeyguardLayoutTokens.affordanceHeight)
                    .clip(RoundedCornerShape(KeyguardLayoutTokens.affordanceRadius))
                    .clickable { state.requestUnlock() }
                    .semantics { contentDescription = "Open camera" },
                shape = RoundedCornerShape(KeyguardLayoutTokens.affordanceRadius),
                color = Color.Black.copy(alpha = 0.38f),
                contentColor = Color.White,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    HuiSymbol("photo_camera", size = 22.dp)
                }
            }
        }
    }
}

/**
 * Bouncer Screen (PinBouncer + PinInputDisplay shapes, PatternBouncer, PasswordBouncer).
 */
@Composable
internal fun CredentialScreen(state: SystemUiState) {
    val animScale = LocalAnimScale.current
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 60.dp, bottom = 32.dp)
                .padding(horizontal = 32.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HuiSymbol("lock", size = 32.dp, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text(
                text = when (state.securityMode) {
                    SecurityMode.PIN -> "Enter PIN"
                    SecurityMode.PATTERN -> "Draw unlock pattern"
                    SecurityMode.PASSWORD -> "Enter password"
                    SecurityMode.SWIPE -> "Unlock"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            state.credentialError?.let { errorMsg ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = errorMsg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }

            when (state.securityMode) {
                SecurityMode.PIN -> {
                    Spacer(Modifier.height(20.dp))
                    PinInputDisplay(inputLength = state.credentialInput.length)
                    Spacer(Modifier.height(24.dp))
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("⌫", "0", "✓"),
                    )
                    rows.forEachIndexed { rowIdx, row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        ) {
                            row.forEach { digit ->
                                val isAction = digit == "⌫" || digit == "✓"
                                PinPadExpressiveButton(
                                    label = digit,
                                    rowIndex = rowIdx,
                                    isAction = isAction,
                                    isConfirm = digit == "✓",
                                    hasError = state.credentialError != null,
                                    animScale = animScale,
                                    onClick = {
                                        when (digit) {
                                            "⌫" -> state.credentialInput = state.credentialInput.dropLast(1)
                                            "✓" -> state.submitCredential()
                                            else -> if (state.credentialInput.length < 16) state.credentialInput += digit
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                SecurityMode.PATTERN -> {
                    Spacer(Modifier.height(24.dp))
                    PatternBouncerGrid(state)
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { state.credentialInput = "" }) { Text("Clear pattern") }
                    Button(onClick = { state.submitCredential() }) { Text("Unlock") }
                }
                SecurityMode.PASSWORD -> {
                    var hidden by remember { mutableStateOf(true) }
                    Spacer(Modifier.height(32.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(
                                value = state.credentialInput,
                                onValueChange = { state.credentialInput = it.take(64) },
                                singleLine = true,
                                visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None,
                                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.weight(1f).semantics { contentDescription = "Password" },
                                decorationBox = { inner ->
                                    Box {
                                        if (state.credentialInput.isEmpty()) {
                                            Text("Password", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                                        }
                                        inner()
                                    }
                                },
                            )
                            IconButton(onClick = { hidden = !hidden }) {
                                HuiSymbol(if (hidden) "visibility" else "visibility_off", size = 20.dp)
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { state.submitCredential() }) { Text("Unlock") }
                }
                SecurityMode.SWIPE -> Unit
            }

            Spacer(Modifier.height(16.dp))
            TextButton(onClick = { state.credentialInput = ""; state.back() }) { Text("Cancel") }
        }
    }
}

/**
 * Animated Expressive shape sequence matching AOSP PinInputDisplay.kt / PinShapeAdapter.
 */
@Composable
private fun PinInputDisplay(inputLength: Int) {
    val dotColor = MaterialTheme.colorScheme.onSurface
    val emptyOutlineColor = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(BouncerTokens.pinInputRowHeight)
            .semantics { contentDescription = "PIN entry: $inputLength digits" },
        horizontalArrangement = Arrangement.spacedBy(BouncerTokens.pinInputGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (inputLength == 0) {
            Box(
                Modifier
                    .width(64.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(emptyOutlineColor),
            )
        } else {
            for (idx in 0 until inputLength.coerceAtMost(12)) {
                val shapeKind = idx % 5
                Canvas(Modifier.size(BouncerTokens.pinInputShapeSize)) {
                    val s = size.minDimension
                    val c = Offset(size.width / 2f, size.height / 2f)
                    when (shapeKind) {
                        0 -> drawCircle(color = dotColor, radius = s * 0.42f, center = c)
                        1 -> {
                            val path = Path().apply {
                                moveTo(c.x, c.y - s * 0.46f)
                                lineTo(c.x + s * 0.46f, c.y)
                                lineTo(c.x, c.y + s * 0.46f)
                                lineTo(c.x - s * 0.46f, c.y)
                                close()
                            }
                            drawPath(path, dotColor)
                        }
                        2 -> drawRoundRect(
                            color = dotColor,
                            topLeft = Offset(s * 0.1f, s * 0.1f),
                            size = Size(s * 0.8f, s * 0.8f),
                            cornerRadius = CornerRadius(s * 0.24f),
                        )
                        3 -> {
                            val r = s * 0.26f
                            drawCircle(dotColor, r, c + Offset(0f, -s * 0.18f))
                            drawCircle(dotColor, r, c + Offset(0f, s * 0.18f))
                            drawCircle(dotColor, r, c + Offset(-s * 0.18f, 0f))
                            drawCircle(dotColor, r, c + Offset(s * 0.18f, 0f))
                        }
                        else -> {
                            val path = Path().apply {
                                moveTo(c.x, c.y - s * 0.46f)
                                lineTo(c.x + s * 0.46f, c.y + s * 0.36f)
                                lineTo(c.x - s * 0.46f, c.y + s * 0.36f)
                                close()
                            }
                            drawPath(path, dotColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinPadExpressiveButton(
    label: String,
    rowIndex: Int,
    isAction: Boolean,
    isConfirm: Boolean,
    hasError: Boolean,
    animScale: Float,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val easing = if (isPressed) AospInterpolators.Linear else AospInterpolators.Standard
    val durationMs = if (isPressed) BouncerTokens.PIN_PRESSED_DURATION_MS else BouncerTokens.PIN_RELEASED_DURATION_MS

    val cornerFraction by animateFloatAsState(
        targetValue = if (isPressed) BouncerTokens.PIN_PRESSED_CORNER_FRACTION else BouncerTokens.PIN_REST_CORNER_FRACTION,
        animationSpec = HuiMotionTokens.aospTween(durationMs, easing, animScale = animScale),
        label = "pinCorner",
    )

    val errorScale = remember { Animatable(1f) }
    LaunchedEffect(hasError) {
        if (hasError && animScale > 0f) {
            errorScale.animateTo(
                targetValue = BouncerTokens.PIN_ERROR_SHRINK_FACTOR,
                animationSpec = tween(
                    durationMillis = BouncerTokens.PIN_ERROR_SHRINK_MS,
                    delayMillis = rowIndex * BouncerTokens.PIN_ERROR_STAGGER_DELAY_MS,
                    easing = AospInterpolators.Linear,
                ),
            )
            errorScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = BouncerTokens.PIN_ERROR_REVERT_MS,
                    easing = AospInterpolators.Standard,
                ),
            )
        } else {
            errorScale.snapTo(1f)
        }
    }

    val restBg = when {
        isConfirm -> MaterialTheme.colorScheme.primaryContainer
        isAction -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val restFg = when {
        isConfirm -> MaterialTheme.colorScheme.onPrimaryContainer
        isAction -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val containerColor by animateColorAsState(
        targetValue = if (isPressed) MaterialTheme.colorScheme.primary else restBg,
        animationSpec = HuiMotionTokens.aospTween(durationMs, easing, animScale = animScale),
        label = "pinBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isPressed) MaterialTheme.colorScheme.onPrimary else restFg,
        animationSpec = HuiMotionTokens.aospTween(durationMs, easing, animScale = animScale),
        label = "pinFg",
    )

    Box(
        modifier = Modifier
            .size(BouncerTokens.pinButtonMaxSize)
            .graphicsLayer {
                scaleX = errorScale.value
                scaleY = errorScale.value
            }
            .drawBehind {
                drawRoundRect(
                    color = containerColor,
                    cornerRadius = CornerRadius(cornerFraction * size.height),
                )
            }
            .clip(CircleShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .semantics {
                contentDescription = when (label) {
                    "⌫" -> "Backspace"
                    "✓" -> "Enter"
                    else -> label
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        when (label) {
            "⌫" -> HuiSymbol("backspace", size = 26.dp, tint = contentColor)
            "✓" -> HuiSymbol("check", size = 28.dp, tint = contentColor)
            else -> Text(label, color = contentColor, fontSize = 32.sp, fontWeight = FontWeight.Normal)
        }
    }
}

/**
 * PatternBouncer matching AOSP PatternBouncer.kt dot diameters (16dp -> 24dp) and wide stroke lines (28dp).
 */
@Composable
private fun PatternBouncerGrid(state: SystemUiState) {
    val activeDot = MaterialTheme.colorScheme.primary
    val activeInner = MaterialTheme.colorScheme.onPrimary
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val coreLineColor = MaterialTheme.colorScheme.primary
    val idleDot = MaterialTheme.colorScheme.onSurfaceVariant

    fun center(point: Int, width: Float, height: Float) =
        Offset(((point - 1) % 3 + 0.5f) * width / 3f, ((point - 1) / 3 + 0.5f) * height / 3f)

    Canvas(
        Modifier
            .widthIn(max = 252.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics {
                contentDescription = "Unlock pattern grid"
                customActions = (1..9).map { point ->
                    CustomAccessibilityAction("Add dot $point") { state.addPatternPoint(point); true }
                }
            }
            .pointerInput(state) {
                awaitEachGesture {
                    fun sample(position: Offset) {
                        val radius = minOf(size.width, size.height) / 9f
                        (1..9).firstOrNull {
                            (center(it, size.width.toFloat(), size.height.toFloat()) - position).getDistance() <= radius
                        }?.let(state::addPatternPoint)
                    }
                    val down = awaitFirstDown()
                    down.consume()
                    val priorPattern = state.credentialInput
                    state.credentialInput = ""
                    sample(down.position)
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val delta = change.position - change.previousPosition
                        val steps = (ceil(delta.getDistance() / 8.dp.toPx()).toInt()).coerceAtLeast(1)
                        for (step in 1..steps) sample(change.previousPosition + delta * (step.toFloat() / steps))
                        if (!change.pressed && delta == Offset.Zero && state.credentialInput.length == 1 && priorPattern.isNotBlank() &&
                            (change.position - down.position).getDistance() < 8.dp.toPx()
                        ) {
                            val point = state.credentialInput.toInt()
                            state.credentialInput = priorPattern
                            state.addPatternPoint(point)
                        }
                        change.consume()
                    } while (change.pressed)
                }
            },
    ) {
        val points = state.credentialInput.split('-').mapNotNull(String::toIntOrNull)
        val haloWidth = BouncerTokens.patternLineStrokeWidth.toPx()
        val idleRadius = (BouncerTokens.patternDotDiameter / 2).toPx()
        val activeRadius = (BouncerTokens.patternSelectedDotDiameter / 2).toPx()

        points.zipWithNext().forEach { (from, to) ->
            val a = center(from, size.width, size.height)
            val b = center(to, size.width, size.height)
            drawLine(lineColor, a, b, haloWidth, cap = StrokeCap.Round)
            drawLine(coreLineColor, a, b, 4.dp.toPx(), cap = StrokeCap.Round)
        }
        for (point in 1..9) {
            val selected = point in points
            val c = center(point, size.width, size.height)
            if (selected) {
                drawCircle(activeDot, activeRadius, c)
                drawCircle(activeInner, idleRadius * 0.55f, c)
            } else {
                drawCircle(idleDot, idleRadius, c)
            }
        }
    }
}
