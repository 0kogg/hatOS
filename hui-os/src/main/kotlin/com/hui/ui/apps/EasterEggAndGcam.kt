package com.hui.ui.apps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.state.HuiOsState
import com.hui.theme.ColdStartFontManager
import com.hui.theme.MaterialSymbol
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pixel Camera / CelsoAzevedo GCam Mod port (BSG / AGC / LMC style):
 * - Top quick controls (Settings gear, Flash, XML config, Close)
 * - Optical Canvas viewfinder with 3x3 framing grid, tap-to-focus reticle, EV exposure rail, Night Sight / AWB color grading
 * - GCam Mod quick toggles (HDR++, AWB, RAW+DNG, XML config loader on double-tap black deck!)
 * - Lens bar (0.5x, 1x, 2x, 5x), Mode switcher (Night Sight, Portrait, Camera, Video, Astro), Shutter animation
 */
@Composable
fun PixelCameraApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    var flashAnim by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var configPickerOpen by remember { mutableStateOf(false) }
    var lutPickerOpen by remember { mutableStateOf(false) }
    var hdrFrames by remember { mutableStateOf(18) }
    var frontFacing by remember { mutableStateOf(false) }
    var isoScale by remember { mutableStateOf(0.28f) }
    var shutterSpeedScale by remember { mutableStateOf(0.45f) }

    LaunchedEffect(flashAnim) {
        if (flashAnim) {
            delay(140)
            flashAnim = false
        }
    }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(1800)
            focusPoint = null
        }
    }

    val zoomFactor = when (state.gcamZoom) {
        "0.5x" -> 0.78f
        "2x" -> 1.38f
        "5x" -> 1.95f
        else -> 1f
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // BigKaka AGC 9.6 Top Control Bar (Settings, Profile/Config pill, Leica LUT badge, Flash, Close)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { state.gcamSettingsOpen = true },
                        shape = CircleShape,
                        color = Color(0xFF1E1F22),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol("settings", size = 17.dp, tint = Color.White)
                        }
                    }
                    // Leica / AGC Red Dot LUT & Color Matrix button (agc_btn_leica.xml)
                    Surface(
                        onClick = { lutPickerOpen = !lutPickerOpen },
                        shape = CircleShape,
                        color = if (lutPickerOpen || state.gcamLut != "Natural") Color(0xFF3F1D20) else Color(0xFF1E1F22),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(16.dp)) {
                                drawCircle(Color(0xFFED1C24), radius = size.minDimension * 0.44f)
                                drawCircle(Color.White, radius = size.minDimension * 0.16f)
                            }
                        }
                    }
                }

                // Active AGC .agc Config / Profile Pill (AmiX-AGC-9.6-v1.0.agc)
                Surface(
                    onClick = { configPickerOpen = true },
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF1E1F22),
                ) {
                    Text(
                        text = "${state.gcamProfile} · AmiX 9.6",
                        fontFamily = ColdStartFontManager.monoFamily,
                        fontSize = 8.5.sp,
                        color = Color(0xFF93C5FD),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = {
                            state.gcamFlashMode = when (state.gcamFlashMode) {
                                "Auto" -> "On"
                                "On" -> "Off"
                                else -> "Auto"
                            }
                            state.torchOn = state.gcamFlashMode == "On"
                        },
                        shape = CircleShape,
                        color = if (state.gcamFlashMode == "On") Color(0xFFFBBF24) else Color(0xFF1E1F22),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol(
                                "flashlight_on",
                                filled = state.gcamFlashMode != "Off",
                                size = 16.dp,
                                tint = if (state.gcamFlashMode == "On") Color.Black else Color.White,
                            )
                        }
                    }
                    Surface(
                        onClick = { state.navigateBack() },
                        shape = CircleShape,
                        color = Color(0xFF1E1F22),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol("close", size = 16.dp, tint = Color.White)
                        }
                    }
                }
            }

            // GCam Optical Viewfinder
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { pos -> focusPoint = pos }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val evShift = state.gcamEvOffset * 0.25f
                    val nightBoost = if (state.gcamMode == "Night Sight" || state.gcamMode == "Astro") 0.14f else 0f
                    val skyTop = if (state.gcamMode == "Night Sight" || state.gcamMode == "Astro") {
                        Color(0xFF0A1429)
                    } else if (state.gcamAwbEnabled) {
                        Color(0xFF1E3A5F)
                    } else {
                        Color(0xFF423225)
                    }
                    val skyBot = if (state.gcamMode == "Night Sight" || state.gcamMode == "Astro") {
                        Color(0xFF1B2B4B)
                    } else if (state.gcamAwbEnabled) {
                        Color(0xFF608DB8)
                    } else {
                        Color(0xFFB57F50)
                    }

                    drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)))

                    // Sun/Moon orb scaled by lens zoom
                    val orbCenter = Offset(size.width * 0.68f, size.height * (0.34f - evShift * 0.08f))
                    drawCircle(
                        color = Color(0xFFFDE68A).copy(alpha = (0.75f + evShift + nightBoost).coerceIn(0.25f, 1f)),
                        radius = 28.dp.toPx() * zoomFactor,
                        center = orbCenter,
                    )

                    // Distant mountain ridge scaled by lens focal crop
                    val baseY = size.height * 0.62f
                    val ridge = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(0f, baseY + 18f * zoomFactor)
                        lineTo(size.width * 0.28f, baseY - 36f * zoomFactor)
                        lineTo(size.width * 0.56f, baseY + 12f * zoomFactor)
                        lineTo(size.width * 0.82f, baseY - 48f * zoomFactor)
                        lineTo(size.width, baseY - 12f * zoomFactor)
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(ridge, Color(0xFF1A2530))

                    val foreground = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(0f, size.height * 0.78f)
                        lineTo(size.width * 0.45f, size.height * 0.71f)
                        lineTo(size.width, size.height * 0.81f)
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(foreground, Color(0xFF0E141B))

                    // Exposure compensation tint
                    if (evShift > 0.01f) {
                        drawRect(Color.White.copy(alpha = (evShift * 0.45f).coerceAtMost(0.35f)))
                    } else if (evShift < -0.01f) {
                        drawRect(Color.Black.copy(alpha = (-evShift * 0.65f).coerceAtMost(0.5f)))
                    }

                    // 3x3 Rule of thirds GCam Grid
                    if (state.gcamGridEnabled) {
                        val gridColor = Color.White.copy(alpha = 0.24f)
                        for (i in 1..2) {
                            val x = size.width * i / 3f
                            val y = size.height * i / 3f
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                        }
                    }

                    // Tap-to-focus AF ring
                    focusPoint?.let { pt ->
                        drawCircle(
                            color = Color(0xFFFACC15),
                            radius = 28.dp.toPx(),
                            center = pt,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                        drawCircle(color = Color(0xFFFACC15), radius = 3.dp.toPx(), center = pt)
                    }
                }

                // Vertical EV exposure pill on right side of viewfinder
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .background(Color(0x99000000), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MaterialSymbol("sunny", filled = true, size = 14.dp, tint = Color(0xFFFDE047))
                    Text("EV", fontSize = 8.sp, color = Color.White, fontFamily = ColdStartFontManager.monoFamily)
                    Surface(
                        onClick = { state.gcamEvOffset = (state.gcamEvOffset + 0.5f).coerceAtMost(1.5f) },
                        shape = CircleShape,
                        color = Color(0xFF27272A),
                        modifier = Modifier.size(22.dp),
                    ) { Box(contentAlignment = Alignment.Center) { Text("+", color = Color.White, fontSize = 12.sp) } }
                    Text(
                        text = if (state.gcamEvOffset >= 0f) "+${"%.1f".format(state.gcamEvOffset)}" else "${"%.1f".format(state.gcamEvOffset)}",
                        fontFamily = ColdStartFontManager.monoFamily,
                        fontSize = 8.sp,
                        color = Color(0xFFFDE047),
                    )
                    Surface(
                        onClick = { state.gcamEvOffset = (state.gcamEvOffset - 0.5f).coerceAtLeast(-1.5f) },
                        shape = CircleShape,
                        color = Color(0xFF27272A),
                        modifier = Modifier.size(22.dp),
                    ) { Box(contentAlignment = Alignment.Center) { Text("−", color = Color.White, fontSize = 12.sp) } }
                }

                // BigKaka AGC Quick Bar (HDR++, AWB, RAW, LUT, PRO, WM)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (state.gcamProMode) 104.dp else 54.dp)
                        .background(Color(0xB3121316), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    GcamQuickPill(state.gcamHdrMode, active = state.gcamHdrMode != "Off") {
                        state.gcamHdrMode = when (state.gcamHdrMode) {
                            "HDR++" -> "HDR+"
                            "HDR+" -> "Off"
                            else -> "HDR++"
                        }
                    }
                    GcamQuickPill("AWB", active = state.gcamAwbEnabled) { state.gcamAwbEnabled = !state.gcamAwbEnabled }
                    GcamQuickPill("LUT", active = state.gcamLut != "Natural") { lutPickerOpen = !lutPickerOpen }
                    GcamQuickPill("PRO", active = state.gcamProMode) { state.gcamProMode = !state.gcamProMode }
                    GcamQuickPill("WM", active = state.gcamWatermarkEnabled) { state.gcamWatermarkEnabled = !state.gcamWatermarkEnabled }
                    GcamQuickPill("RAW", active = state.gcamRawEnabled) { state.gcamRawEnabled = !state.gcamRawEnabled }
                }

                // AGC Pro Manual Controls Bar (agc_focal_control / agc_manual_controls)
                if (state.gcamProMode) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xCC111216),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 58.dp, start = 12.dp, end = 12.dp)
                            .fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "ISO ${(100 + (isoScale * 3100).roundToInt())}",
                                fontFamily = ColdStartFontManager.monoFamily,
                                fontSize = 9.sp,
                                color = Color(0xFFFBBF24),
                                modifier = Modifier.clickable { isoScale = ((isoScale + 0.25f) % 1.0f) },
                            )
                            Text(
                                "1/${(15 + (shutterSpeedScale * 985).roundToInt())}s",
                                fontFamily = ColdStartFontManager.monoFamily,
                                fontSize = 9.sp,
                                color = Color(0xFF93C5FD),
                                modifier = Modifier.clickable { shutterSpeedScale = ((shutterSpeedScale + 0.25f) % 1.0f) },
                            )
                            Text(
                                "MF ${(state.gcamManualFocus * 100).roundToInt()}cm",
                                fontFamily = ColdStartFontManager.monoFamily,
                                fontSize = 9.sp,
                                color = Color(0xFF34D399),
                                modifier = Modifier.clickable { state.gcamManualFocus = ((state.gcamManualFocus + 0.2f) % 1.0f) },
                            )
                            Text(
                                state.gcamProfile,
                                fontFamily = ColdStartFontManager.monoFamily,
                                fontSize = 9.sp,
                                color = Color.White,
                                modifier = Modifier.clickable {
                                    state.gcamProfile = when (state.gcamProfile) {
                                        "Main-Bright" -> "Leica Vibrant"
                                        "Leica Vibrant" -> "AmiX Natural"
                                        else -> "Main-Bright"
                                    }
                                },
                            )
                        }
                    }
                }

                // BigKaka Leica / AGC Watermark Preview Bar (agc_activity_custom_watermark)
                if (state.gcamWatermarkEnabled) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .background(Color(0x99000000), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.size(7.dp).background(Color(0xFFED1C24), CircleShape))
                        Text(
                            text = "HELLO PHONE K6 · AGC 9.6 · ${state.gcamLut.uppercase()}",
                            fontFamily = ColdStartFontManager.monoFamily,
                            fontSize = 8.sp,
                            color = Color.White,
                        )
                    }
                }

                // AGC LUT Selector Sheet (agc_lut_dialog.xml)
                if (lutPickerOpen) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .background(Color(0xE618181B), RoundedCornerShape(18.dp))
                            .padding(8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Natural", "Leica Vivid", "Kodak Portra", "Fuji Classic", "B&W Noir").forEach { lut ->
                            val selected = state.gcamLut == lut
                            Surface(
                                onClick = {
                                    state.gcamLut = lut
                                    lutPickerOpen = false
                                    state.showSnackbar("LUT applied: $lut")
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Color(0xFFED1C24) else Color(0xFF27272A),
                            ) {
                                Text(
                                    text = lut,
                                    fontFamily = ColdStartFontManager.monoFamily,
                                    fontSize = 9.5.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // Lens selector bar (0.5x, 1x, 2x, 5x)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .background(Color(0x9918181B), RoundedCornerShape(999.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("0.5x", "1x", "2x", "5x").forEach { z ->
                        val active = state.gcamZoom == z
                        Surface(
                            onClick = { state.gcamZoom = z },
                            shape = CircleShape,
                            color = if (active) Color.White else Color.Transparent,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = z,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.Black else Color.White,
                                )
                            }
                        }
                    }
                }

                if (flashAnim) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.65f)))
                }
            }

            // Mode strip + Shutter Deck (double-tap black space opens XML picker like real GCam!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { configPickerOpen = true })
                    }
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf("Night Sight", "Portrait", "Camera", "Video", "Astro").forEach { mode ->
                        val active = state.gcamMode == mode
                        Surface(
                            onClick = { state.gcamMode = mode },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) Color(0xFF272A30) else Color.Transparent,
                        ) {
                            Text(
                                text = mode,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) Color(0xFFA8C7FA) else Color(0xFF9CA3AF),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Thumbnail counter pill
                    Surface(
                        onClick = { state.openApp("files") },
                        shape = CircleShape,
                        color = Color(0xFF1F2937),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${state.gcamShotsTaken}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    // Pixel Shutter Ring
                    Surface(
                        onClick = {
                            flashAnim = true
                            state.gcamShotsTaken++
                            val tag = buildString {
                                append("${state.gcamMode} ${state.gcamZoom}")
                                if (state.gcamHdrMode != "Off") append(" · ${state.gcamHdrMode}")
                                if (state.gcamRawEnabled) append(" + DNG")
                            }
                            state.showSnackbar("Saved $tag (#${state.gcamShotsTaken})")
                        },
                        shape = CircleShape,
                        color = if (state.gcamMode == "Video") Color(0xFFEF4444) else Color.White,
                        modifier = Modifier.size(68.dp).border(3.dp, Color(0xFF52525B), CircleShape),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.gcamMode == "Night Sight" || state.gcamMode == "Astro") {
                                MaterialSymbol("dark_mode", filled = true, size = 24.dp, tint = Color(0xFF1E3A8A))
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            frontFacing = !frontFacing
                            state.showSnackbar(if (frontFacing) "Front selfie camera" else "Rear triple array")
                        },
                        shape = CircleShape,
                        color = Color(0xFF1E1F22),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol("cameraswitch", size = 21.dp, tint = Color.White)
                        }
                    }
                }
            }
        }

        // GCam Mod Settings Overlay
        AnimatedVisibility(
            visible = state.gcamSettingsOpen,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { state.gcamSettingsOpen = false }) { MaterialSymbol("arrow_back", size = 22.dp) }
                        Column {
                            Text("GCam Mod Settings", style = MaterialTheme.typography.titleLarge)
                            Text("Ported Pixel Camera · celsoazevedo style", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                    Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Google AWB", style = MaterialTheme.typography.titleSmall)
                                    Text("Auto white balance sensor profile", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                Switch(checked = state.gcamAwbEnabled, onCheckedChange = { state.gcamAwbEnabled = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("RAW + JPEG control", style = MaterialTheme.typography.titleSmall)
                                    Text("Save 12-bit DNG alongside JPEG", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                Switch(checked = state.gcamRawEnabled, onCheckedChange = { state.gcamRawEnabled = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Framing grid (3×3)", style = MaterialTheme.typography.titleSmall)
                                    Text("Rule of thirds viewfinder guide", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                Switch(checked = state.gcamGridEnabled, onCheckedChange = { state.gcamGridEnabled = it })
                            }
                            Text("HDR+ Enhanced frames: $hdrFrames", style = MaterialTheme.typography.titleSmall)
                            Slider(value = hdrFrames.toFloat(), onValueChange = { hdrFrames = it.roundToInt() }, valueRange = 6f..36f)
                        }
                    }
                    Button(onClick = { state.gcamSettingsOpen = false }, modifier = Modifier.fillMaxWidth()) { Text("Done") }
                }
            }
        }

        // CelsoAzevedo XML Config Loader Dialog
        if (configPickerOpen) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)).padding(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Load BigKaka AGC Config (.agc / .xml)", style = MaterialTheme.typography.titleMedium)
                        Text("/Download/AGC.9.6/configs/", style = MaterialTheme.typography.labelSmall.copy(fontFamily = ColdStartFontManager.monoFamily), color = cs.primary)
                        listOf(
                            "AmiX-AGC-9.6-v1.0.agc",
                            "AGC9.6_Pixel8Pro_Natural.agc",
                            "LMC8.4_Leica_Vibrant.xml",
                            "Shamim_NightAstro.xml",
                        ).forEach { xml ->
                            val selected = state.gcamConfigXml == xml
                            Surface(
                                onClick = {
                                    state.gcamConfigXml = xml
                                    configPickerOpen = false
                                    state.showSnackbar("Loaded $xml")
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) cs.primaryContainer else cs.surfaceBright,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = xml,
                                    fontFamily = ColdStartFontManager.monoFamily,
                                    fontSize = 11.sp,
                                    color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                        Button(onClick = { configPickerOpen = false }, modifier = Modifier.align(Alignment.End)) { Text("Cancel") }
                    }
                }
            }
        }
    }
}

@Composable
private fun GcamQuickPill(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (active) Color(0xFF1D4ED8) else Color(0xFF27272A),
    ) {
        Text(
            text = label,
            fontFamily = ColdStartFontManager.monoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/**
 * Interactive AOSP Android 15/16 Space Lander Easter Egg (PlatLogoActivity -> Rocket Game).
 */
@Composable
fun AndroidEasterEggScreen(state: HuiOsState) {
    val mono = ColdStartFontManager.monoFamily
    var launched by remember { mutableStateOf(false) }
    var chargeProgress by remember { mutableStateOf(0f) }
    var charging by remember { mutableStateOf(false) }

    // Rocket simulation state
    var shipX by remember { mutableStateOf(0.5f) }
    var shipY by remember { mutableStateOf(0.55f) }
    var velX by remember { mutableStateOf(0.08f) }
    var velY by remember { mutableStateOf(-0.04f) }
    var angleRad by remember { mutableStateOf(-PI.toFloat() / 2f) }
    var thrustTarget by remember { mutableStateOf<Offset?>(null) }

    val animatedCharge by animateFloatAsState(targetValue = chargeProgress)

    LaunchedEffect(charging, launched) {
        if (charging && !launched) {
            while (charging && chargeProgress < 1f) {
                delay(24)
                chargeProgress = (chargeProgress + 0.03f).coerceAtMost(1f)
                if (chargeProgress >= 1f) {
                    launched = true
                    charging = false
                }
            }
        } else if (!charging && !launched) {
            chargeProgress = 0f
        }
    }

    LaunchedEffect(launched) {
        if (!launched) return@LaunchedEffect
        var prevNanos = 0L
        while (launched) {
            withFrameNanos { now ->
                if (prevNanos != 0L) {
                    val dt = ((now - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val target = thrustTarget
                    if (target != null) {
                        val dx = target.x - shipX
                        val dy = target.y - shipY
                        angleRad = atan2(dy, dx)
                        velX += cos(angleRad) * 0.42f * dt
                        velY += sin(angleRad) * 0.42f * dt
                    }
                    // Gentle central star gravity well at (0.5, 0.35)
                    val gx = 0.5f - shipX
                    val gy = 0.35f - shipY
                    val dist = hypot(gx, gy).coerceAtLeast(0.08f)
                    velX += (gx / (dist * dist)) * 0.015f * dt
                    velY += (gy / (dist * dist)) * 0.015f * dt
                    // Soft drag + wrap around
                    velX *= 0.992f
                    velY *= 0.992f
                    shipX = (shipX + velX * dt + 1f) % 1f
                    shipY = (shipY + velY * dt + 1f) % 1f
                }
                prevNanos = now
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040710))
            .pointerInput(launched) {
                if (launched) {
                    detectDragGestures(
                        onDragStart = { pos -> thrustTarget = Offset(pos.x / size.width, pos.y / size.height) },
                        onDrag = { change, _ ->
                            change.consume()
                            thrustTarget = Offset(change.position.x / size.width, change.position.y / size.height)
                        },
                        onDragEnd = { thrustTarget = null },
                        onDragCancel = { thrustTarget = null },
                    )
                }
            },
    ) {
        // Twinkling procedural starfield + orbiting planet + ship canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stars = 75
            for (i in 0 until stars) {
                val sx = ((i * 193 + 47) % 997) / 997f * size.width
                val sy = ((i * 317 + 89) % 991) / 991f * size.height
                val r = if (i % 7 == 0) 2.dp.toPx() else 1.1.dp.toPx()
                drawCircle(Color.White.copy(alpha = 0.35f + (i % 5) * 0.13f), r, Offset(sx, sy))
            }

            if (launched) {
                val sun = Offset(size.width * 0.5f, size.height * 0.35f)
                drawCircle(Color(0xFFFBBF24), 26.dp.toPx(), sun)
                drawCircle(Color(0x44FBBF24), 48.dp.toPx(), sun)
                drawCircle(Color(0x3360A5FA), size.width * 0.28f, sun, style = Stroke(1.dp.toPx()))
                drawCircle(Color(0xFF38BDF8), 11.dp.toPx(), Offset(sun.x + size.width * 0.28f, sun.y))
                drawCircle(Color(0x33A78BFA), size.width * 0.42f, sun, style = Stroke(1.dp.toPx()))
                drawCircle(Color(0xFFA78BFA), 8.dp.toPx(), Offset(sun.x - size.width * 0.30f, sun.y + size.width * 0.29f))

                // Ship triangle + thruster flame
                val px = shipX * size.width
                val py = shipY * size.height
                rotate(degrees = (angleRad * 180f / PI.toFloat()) + 90f, pivot = Offset(px, py)) {
                    if (thrustTarget != null) {
                        val flame = Path().apply {
                            moveTo(px - 4.dp.toPx(), py + 10.dp.toPx())
                            lineTo(px, py + 24.dp.toPx())
                            lineTo(px + 4.dp.toPx(), py + 10.dp.toPx())
                            close()
                        }
                        drawPath(flame, Color(0xFFF97316))
                    }
                    val ship = Path().apply {
                        moveTo(px, py - 12.dp.toPx())
                        lineTo(px + 8.dp.toPx(), py + 10.dp.toPx())
                        lineTo(px, py + 6.dp.toPx())
                        lineTo(px - 8.dp.toPx(), py + 10.dp.toPx())
                        close()
                    }
                    drawPath(ship, Color.White)
                }
            }
        }

        if (!launched) {
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(190.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    charging = true
                                    tryAwaitRelease()
                                    charging = false
                                },
                                onTap = { launched = true },
                            )
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(Color(0xFF1E293B), style = Stroke(6.dp.toPx()))
                        drawArc(
                            color = Color(0xFF38BDF8),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedCharge,
                            useCenter = false,
                            style = Stroke(8.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Surface(shape = CircleShape, color = Color(0xFF0F172A), modifier = Modifier.size(144.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            MaterialSymbol("air", filled = true, size = 34.dp, tint = Color(0xFF38BDF8))
                            Text("ANDROID 16", fontFamily = mono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                            Text("HUI LANDER", fontFamily = mono, fontSize = 10.sp, color = Color(0xFF93C5FD))
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text("Hold or tap emblem to ignite thrusters", fontFamily = mono, fontSize = 11.sp, color = Color(0xFF94A3B8))
            }
        } else {
            // Live Space Telemetry HUD
            Column(
                modifier = Modifier.align(Alignment.TopStart).padding(top = 42.dp, start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("HUI-16 SPACECRAFT · PLATLOGO", fontFamily = mono, fontSize = 10.sp, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                Text("VEL   : ${"%.2f".format(hypot(velX, velY) * 100)} km/s", fontFamily = mono, fontSize = 10.sp, color = Color(0xFFE2E8F0))
                Text("POS   : (${"%.2f".format(shipX)}, ${"%.2f".format(shipY)})", fontFamily = mono, fontSize = 10.sp, color = Color(0xFFE2E8F0))
                Text("THRUST: ${if (thrustTarget != null) "ACTIVE" else "COAST"} (drag anywhere)", fontFamily = mono, fontSize = 9.5.sp, color = Color(0xFFFBBF24))
            }
        }

        Surface(
            onClick = { state.easterEggOpen = false },
            shape = CircleShape,
            color = Color(0x991E293B),
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 40.dp, end = 14.dp).size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                MaterialSymbol("close", size = 18.dp, tint = Color.White)
            }
        }
    }
}
