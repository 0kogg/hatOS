package com.hui.ui.chrome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.api.RadioTech
import com.hui.api.TelecomSnapshot
import com.hui.state.HuiOsState
import com.hui.state.SoundMode
import com.hui.theme.ColdStartFontManager
import com.hui.theme.MaterialSymbol

@Composable
fun AndroidStatusBar(
    state: HuiOsState,
    foreground: Color = MaterialTheme.colorScheme.onSurface,
    onExpandShade: () -> Unit,
) {
    val telecom = state.telecom
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(Unit) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dy += dragAmount
                        if (dy > 18f) {
                            dy = -999f
                            onExpandShade()
                        }
                    },
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onExpandShade,
            )
            .padding(horizontal = 18.dp)
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = "11:18",
                color = foreground,
                fontFamily = ColdStartFontManager.brandFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            )
            if (state.rootEnabled && !state.rootSafeMode && state.isModuleActive("status_root_pill")) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        text = "#",
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontFamily = ColdStartFontManager.monoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                    )
                }
            }
            if (state.dndEnabled) {
                MaterialSymbol("do_not_disturb_on", filled = true, size = 13.dp, tint = foreground.copy(alpha = 0.9f))
            }
            state.notifications.take(2).forEach { notif ->
                MaterialSymbol(
                    name = notif.iconName,
                    filled = false,
                    size = 13.dp,
                    tint = foreground.copy(alpha = 0.85f),
                )
            }
        }

        Spacer(Modifier.width(24.dp))

        StatusBarTrailingIcons(state = state, telecom = telecom, foreground = foreground)
    }
}

@Composable
fun StatusBarTrailingIcons(
    state: HuiOsState,
    telecom: TelecomSnapshot,
    foreground: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (state.soundMode != SoundMode.RING) {
            MaterialSymbol(
                name = state.soundMode.iconName,
                filled = false,
                size = 13.dp,
                tint = foreground.copy(alpha = 0.88f),
            )
        }

        if (telecom.wifiConnected && !telecom.airplaneMode) {
            MaterialSymbol(
                name = "signal_wifi_4_bar",
                filled = true,
                size = 14.dp,
                tint = foreground,
            )
        }

        if (telecom.airplaneMode) {
            MaterialSymbol(
                name = "flight",
                filled = true,
                size = 14.dp,
                tint = foreground,
            )
        } else {
            if (!telecom.wifiConnected && telecom.hasVoiceService) {
                // Keep status cluster clean like AOSP when on cellular only
            }
            AospSignalCluster(
                telecom = telecom,
                tint = foreground,
                errorColor = MaterialTheme.colorScheme.error,
                useTriangle = state.useClassicSignalTriangle,
            )
        }

        if (state.useUprightBattery) {
            AospThemedUprightBattery(
                percent = state.batteryPct,
                charging = state.charging,
                tint = foreground,
                chargeColor = Color(0xFF34A853),
                lowColor = MaterialTheme.colorScheme.error,
            )
        } else {
            AospUnifiedBattery(
                percent = state.batteryPct,
                charging = state.charging,
                tint = foreground,
                chargeColor = Color(0xFF34A853),
                lowColor = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun AospSignalCluster(
    telecom: TelecomSnapshot,
    tint: Color,
    errorColor: Color,
    useTriangle: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val badge = when {
            telecom.roaming -> "R"
            telecom.tech == RadioTech.SOS -> "SOS"
            telecom.tech != RadioTech.NONE -> telecom.tech.shortBadge
            else -> ""
        }
        if (badge.isNotEmpty()) {
            Text(
                text = badge,
                color = if (telecom.tech == RadioTech.SOS) errorColor else tint,
                fontFamily = ColdStartFontManager.plainFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                lineHeight = 9.sp,
            )
        }

        if (useTriangle) {
            Canvas(modifier = Modifier.size(13.dp)) {
                val w = size.width
                val h = size.height
                val pad = w * (2f / 24f)
                val fullTriangle = Path().apply {
                    moveTo(pad, h - pad)
                    lineTo(w - pad, pad)
                    lineTo(w - pad, h - pad)
                    close()
                }
                val noService = !telecom.simPresent || telecom.tech == RadioTech.NONE
                val activeColor = if (telecom.tech == RadioTech.SOS) errorColor else tint

                drawPath(fullTriangle, color = tint.copy(alpha = 0.25f))
                if (noService) {
                    // AOSP SignalDrawable DOT_SIZE = 3f / 24f indicator cut-out dot in bottom-right corner
                    val dotR = w * (3f / 24f) * 0.65f
                    drawCircle(
                        color = errorColor,
                        radius = dotR,
                        center = Offset(w - pad - dotR, h - pad - dotR),
                    )
                } else if (telecom.signalBars > 0) {
                    val ratio = telecom.signalBars.coerceIn(0, 4) / 4f
                    val levelWidth = pad + (w - 2f * pad) * ratio
                    val clipBox = Path().apply {
                        moveTo(pad, h - pad)
                        lineTo(levelWidth, pad)
                        lineTo(levelWidth, h - pad)
                        close()
                    }
                    clipPath(fullTriangle) {
                        drawPath(clipBox, color = activeColor)
                    }
                }
            }
        } else {
            Canvas(modifier = Modifier.size(width = 14.dp, height = 11.dp)) {
                val barCount = 4
                val gap = size.width * 0.12f
                val barW = (size.width - gap * (barCount - 1)) / barCount
                val noService = !telecom.simPresent || telecom.tech == RadioTech.NONE
                val activeColor = if (telecom.tech == RadioTech.SOS) errorColor else tint

                for (i in 0 until barCount) {
                    val hRatio = 0.34f + i * 0.22f
                    val bh = size.height * hRatio
                    val x = i * (barW + gap)
                    val y = size.height - bh
                    val lit = !noService && i < telecom.signalBars
                    drawRoundRect(
                        color = if (lit) activeColor else tint.copy(alpha = 0.24f),
                        topLeft = Offset(x, y),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AospUnifiedBattery(
    percent: Int,
    charging: Boolean,
    tint: Color,
    chargeColor: Color,
    lowColor: Color,
) {
    val pct = percent.coerceIn(0, 100)
    val fillTint = when {
        charging -> chargeColor
        pct <= 15 -> lowColor
        else -> tint
    }

    Box(
        modifier = Modifier.size(width = 27.dp, height = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val sx = size.width / 24f
            val sy = size.height / 14f

            val bodyLeft = 0.75f * sx
            val bodyTop = 0.75f * sy
            val bodyW = 20.5f * sx
            val bodyH = 12.5f * sy
            val bodyCorner = 3.25f * sy

            drawRoundRect(
                color = tint.copy(alpha = 0.28f),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(bodyCorner, bodyCorner),
            )

            val inset = 1.2f * sx
            val maxFillW = (bodyW - inset * 2f).coerceAtLeast(0f)
            val fillW = maxFillW * (pct / 100f)
            if (fillW > 0.5f) {
                drawRoundRect(
                    color = fillTint,
                    topLeft = Offset(bodyLeft + inset, bodyTop + inset),
                    size = Size(fillW, (bodyH - inset * 2f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius((bodyCorner - inset).coerceAtLeast(1f)),
                )
            }

            drawRoundRect(
                color = tint.copy(alpha = 0.72f),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(bodyCorner, bodyCorner),
                style = Stroke(width = 1.15f * sy, cap = StrokeCap.Round),
            )

            drawRoundRect(
                color = tint.copy(alpha = 0.65f),
                topLeft = Offset(22.1f * sx, 3.8f * sy),
                size = Size(1.6f * sx, 6.4f * sy),
                cornerRadius = CornerRadius(0.8f * sx, 0.8f * sx),
            )
        }

        val textColor = if (pct >= 45 || charging) {
            if (charging) Color.White else MaterialTheme.colorScheme.surface
        } else {
            tint
        }

        Box(modifier = Modifier.width(23.5.dp), contentAlignment = Alignment.Center) {
            Text(
                text = if (charging) "+$pct" else "$pct",
                color = textColor,
                fontFamily = ColdStartFontManager.brandFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                lineHeight = 8.sp,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            )
        }
    }
}

/**
 * Ported AOSP ThemedBatteryDrawable classic upright battery + % text.
 */
@Composable
private fun AospThemedUprightBattery(
    percent: Int,
    charging: Boolean,
    tint: Color,
    chargeColor: Color,
    lowColor: Color,
) {
    val pct = percent.coerceIn(0, 100)
    val fillTint = when {
        charging -> chargeColor
        pct <= 15 -> lowColor
        else -> tint
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = "$pct%",
            color = tint,
            fontFamily = ColdStartFontManager.plainFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        )
        Canvas(modifier = Modifier.size(width = 9.dp, height = 14.dp)) {
            val capH = 1.6.dp.toPx()
            val bodyTop = capH
            val bodyH = size.height - capH
            // Terminal cap
            drawRoundRect(
                color = tint.copy(alpha = 0.7f),
                topLeft = Offset(size.width * 0.25f, 0f),
                size = Size(size.width * 0.5f, capH + 0.5.dp.toPx()),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
            // Perimeter
            drawRoundRect(
                color = tint.copy(alpha = 0.26f),
                topLeft = Offset(0f, bodyTop),
                size = Size(size.width, bodyH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
            // Level fill from bottom up
            val fillH = bodyH * (pct / 100f)
            if (fillH > 0.5f) {
                drawRoundRect(
                    color = fillTint,
                    topLeft = Offset(0f, size.height - fillH),
                    size = Size(size.width, fillH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }
    }
}
