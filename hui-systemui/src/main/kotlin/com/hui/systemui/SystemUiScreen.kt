@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)
package com.hui.systemui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import com.hui.tokens.color.WallpaperTokens
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import com.hui.tokens.motion.AospInterpolators
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.tokens.keyguard.AodBurnInTokens
import com.hui.tokens.keyguard.BouncerContentTokens
import com.hui.tokens.statusbar.MobileSignalTokens
import com.hui.tokens.statusbar.StatusIconTokens
import com.hui.tokens.statusbar.StatusBarTokens
import com.hui.tokens.statusbar.WifiSignalTokens
import com.hui.tokens.statusbar.UnifiedBatteryTokens
import com.hui.tokens.keyguard.ShadeTransitionTokens
import com.hui.tokens.keyguard.NotificationStackFit
import com.hui.tokens.keyguard.KeyguardIndicationTokens
import com.hui.tokens.keyguard.SceneSwipeCommit
import com.hui.tokens.keyguard.BouncerPinShapes
import com.hui.tokens.keyguard.BouncerPatternTokens
import com.hui.tokens.keyguard.KeyguardClockTokens
import com.hui.tokens.statusbar.BluetoothDetailTokens
import com.hui.tokens.keyguard.KeyguardLayoutTokens
import com.hui.tokens.keyguard.KeyguardSceneLayout
import com.hui.tokens.color.LocalAndroidColors
import com.hui.tokens.dimen.CommonTileDimens
import com.hui.tokens.dimen.ShadeDimens
import com.hui.tokens.effects.HuiShapes
import com.hui.tokens.effects.animateExpressiveCornerShapeAsState
import com.hui.tokens.motion.HuiMotionTokens
import com.hui.tokens.motion.LocalAnimScale
import com.hui.tokens.type.HuiSymbol
import com.hui.tokens.type.HuiTypefaces
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.ceil

/** Shared chrome and overlays. Hardware behavior is simulated in SystemUiState. */
@Composable
fun SystemUiLayer(
    state: SystemUiState, onWallpaper: Boolean,
    onOpenApp: (String) -> Unit, onSettings: () -> Unit,
    onReply: (PhoneNotification, String) -> Unit = { _, _ -> },
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenHeightPx = constraints.maxHeight.toFloat()
        // Shade gesture settle: ToSingleShadeTransition / ToNotificationsShadeTransition spec = tween(500).
        val settleScale = LocalAnimScale.current
        LaunchedEffect(state.shadeSettleTarget) {
            val target = state.shadeSettleTarget ?: return@LaunchedEffect
            Animatable(state.shadeProgress).animateTo(target, tween((500 * settleScale).toInt(), easing = FastOutSlowInEasing)) { state.setShadeProgressForAnimation(value) }
            state.finishShadeSettle()
        }
        val bouncerProgress = remember { Animatable(if (state.bouncer) 1f else 0f) }
        if (state.locked) {
            if (!state.awake) {
                AlwaysOnDisplay(state)
            } else {
                // Bouncer is an overlay above the lockscreen (Overlays.Bouncer): lockscreen fades out over the first 30% of the transition.
                val animScale = LocalAnimScale.current
                val dragging = state.bouncerDragProgress != null
                LaunchedEffect(state.bouncerDragProgress) { state.bouncerDragProgress?.let { bouncerProgress.snapTo(it) } }
                LaunchedEffect(state.bouncer, dragging) {
                    if (dragging) return@LaunchedEffect // the finger drives the progress; settle on release
                    val ms = if (state.bouncer) BouncerContentTokens.TO_BOUNCER_DURATION_MS else BouncerContentTokens.FROM_BOUNCER_DURATION_MS
                    bouncerProgress.animateTo(if (state.bouncer) 1f else 0f, tween((ms * animScale).toInt(), easing = FastOutSlowInEasing))
                }
                val p = bouncerProgress.value
                // Root fade over the first 20% (lockscreenFadeOutTransition) on top of the per-element fades inside LockScreen.
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - (bouncerProgress.value / BouncerContentTokens.LOCKSCREEN_ROOT_FADE_FRACTION).coerceIn(0f, 1f) }) {
                    LockScreen(state, onOpenApp, bouncerProgress = { bouncerProgress.value })
                }
                if (p > 0f || state.bouncer) {
                    if (state.bouncer || dragging) CredentialScreen(state, contentAlpha = p, backgroundAlpha = p, translation = 1f - p) // ToBouncerTransition: full-range fade, content up from 48dp
                    else {
                        // FromBouncerTransition: content/buttons fade over the first half, background over the second; content translates down 48dp.
                        val t = 1f - p
                        CredentialScreen(state, contentAlpha = 1f - (t / BouncerContentTokens.FROM_BOUNCER_FADE_FRACTION).coerceIn(0f, 1f),
                            backgroundAlpha = 1f - ((t - BouncerContentTokens.FROM_BOUNCER_FADE_FRACTION) / (1f - BouncerContentTokens.FROM_BOUNCER_FADE_FRACTION)).coerceIn(0f, 1f), translation = t)
                    }
                }
            }
        }
        // bouncerToGoneTransition: tween(500), translateUpwards; the bouncer cross-fades out while the unlocked surface is already live underneath.
        val goneAnimScale = LocalAnimScale.current
        val goneProgress = remember { Animatable(1f) }
        var bouncerWasShown by remember { mutableStateOf(false) }
        SideEffect { if (state.locked && state.awake) bouncerWasShown = state.bouncer }
        LaunchedEffect(state.locked) {
            if (!state.locked && bouncerWasShown) {
                bouncerWasShown = false
                goneProgress.snapTo(0f)
                goneProgress.animateTo(1f, tween((BouncerContentTokens.FROM_BOUNCER_DURATION_MS * goneAnimScale).toInt(), easing = FastOutSlowInEasing))
            }
        }
        val gone = goneProgress.value
        if (!state.locked && gone < 1f) {
            val f = BouncerContentTokens.FROM_BOUNCER_FADE_FRACTION
            CredentialScreen(state, contentAlpha = 1f - (gone / f).coerceIn(0f, 1f), backgroundAlpha = 1f - ((gone - f) / (1f - f)).coerceIn(0f, 1f),
                translation = -gone, interactive = false)
        }
        if (state.shadeProgress > 0f && state.awake) Shade(state, onOpenApp, onSettings, onReply)
        if (state.awake) {
            // lockscreenFadeOutTransition: StatusBar fades over the first 5% of the lockscreen -> bouncer transition.
            val statusAlpha = if (state.locked) 1f - (bouncerProgress.value / BouncerContentTokens.LOCKSCREEN_STATUS_BAR_FADE_FRACTION).coerceIn(0f, 1f) else 1f
            Box(Modifier.graphicsLayer { alpha = statusAlpha }) { StatusStrip(state, if (state.locked) !state.bouncer else onWallpaper, screenHeightPx) }
        }
        if (!state.locked && !state.dnd && state.shadeProgress == 0f) {
            state.headsUp?.let { notice ->
                Box(Modifier.align(Alignment.TopCenter).widthIn(max = 520.dp).padding(top = 42.dp, start = 12.dp, end = 12.dp)) {
                    key(notice.id) { NotificationCard(notice, state, onOpenApp, onReply) }
                }
            }
        }
        if (state.volumePanel) VolumePanel(state)
        if (state.powerMenu) PowerPanel(state)
        state.detailTile?.let { TileDetail(state, it, onOpenApp) }
    }
}

@Composable
private fun StatusStrip(state: SystemUiState, onWallpaper: Boolean, screenHeightPx: Float) {
    val tint = if (onWallpaper && state.shadeProgress == 0f) Color.White else MaterialTheme.colorScheme.onSurface
    BoxWithConstraints(Modifier.fillMaxWidth().height(36.dp)) {
        val width = constraints.maxWidth.toFloat()
        Row(Modifier.fillMaxSize().pointerInput(state, width, screenHeightPx) {
            val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
            // Swipe distance = layout height (SceneTransitionLayout DefaultSwipeDistance); commit rule per SceneSwipeCommit.
            val end = { state.settleShadeAnimated(tracker.calculateVelocity().y, screenHeightPx, density) }
            detectVerticalDragGestures(onDragStart = { tracker.resetTracking(); state.beginShade(it.x / width) },
                onVerticalDrag = { change, amount -> change.consume(); tracker.addPosition(change.uptimeMillis, change.position); state.dragShade(amount / screenHeightPx) },
                onDragEnd = { end() }, onDragCancel = { end() })
        }.pointerInput(state) { detectTapGestures(onDoubleTap = { state.lock() }, onLongPress = { state.powerMenu = true }) }
            .padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            // Reference lockscreen/shade headers carry their own big clock; the status
            // strip time is hidden while locked or the shade is open (batch 47).
            if (!state.locked && state.shadeProgress == 0f) {
                Text(state.timeText, color = tint, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            if (state.dnd) { Spacer(Modifier.width(6.dp)); HuiSymbol("do_not_disturb_on", size = 14.dp, tint = tint) }
            if (state.screenRecording) { Spacer(Modifier.width(6.dp)); HuiSymbol("fiber_manual_record", size = 14.dp, tint = Color(0xFFE85F5F)) }
            Spacer(Modifier.weight(1f))
            if (state.wifi) WifiSignalIcon(signalLevel = 4, tint = tint) // no Wi-Fi strength state in hatOS (preview = full)
            if (state.airplane) AirplaneStatusIcon(tint) else MobileSignalIcon(level = 4, tint = tint) // level: no signal-strength state in hatOS (preview = full)
            Spacer(Modifier.width(4.dp))
            BatteryIcon(state.batteryPercent, state.charging, state.batterySaver, tint)
        }
    }
}

@Composable
fun WifiSignalIcon(signalLevel: Int, tint: Color) {
    val T = WifiSignalTokens
    val (middle, outer, dot) = remember { listOf(T.MIDDLE_ARC, T.OUTER_ARC, T.DOT).map { androidx.compose.ui.graphics.vector.PathParser().parsePathString(it).toPath() } }
    val (middleAlpha, outerAlpha) = T.arcAlphas(T.drawnLevel(signalLevel))
    Canvas(Modifier.size(T.WIDTH_DP.dp, T.HEIGHT_DP.dp).semantics { contentDescription = "Wi-Fi signal" }) {
        scale(size.width / T.VIEWPORT_WIDTH, size.height / T.VIEWPORT_HEIGHT, pivot = Offset.Zero) {
            drawPath(middle, tint, alpha = middleAlpha)
            drawPath(outer, tint, alpha = outerAlpha)
            drawPath(dot, tint)
        }
    }
}

@Composable
fun AirplaneStatusIcon(tint: Color) {
    val T = StatusIconTokens.Airplane
    val path = remember { androidx.compose.ui.graphics.vector.PathParser().parsePathString(T.PATH).toPath() }
    Canvas(Modifier.size(T.WIDTH_DP.dp, T.HEIGHT_DP.dp).semantics { contentDescription = "Airplane mode" }) {
        scale(size.width / T.VIEWPORT_WIDTH, size.height / T.VIEWPORT_HEIGHT, pivot = Offset.Zero) {
            clipRect(left = T.CLIP_LEFT, top = 0f, right = T.CLIP_RIGHT, bottom = T.VIEWPORT_HEIGHT) { drawPath(path, tint) }
        }
    }
}

@Composable
fun DndStatusIcon(tint: Color) {
    val T = StatusIconTokens.Dnd
    val path = remember { androidx.compose.ui.graphics.vector.PathParser().parsePathString(T.PATH).toPath() }
    Canvas(Modifier.size((T.ICON_SIZE_DP + 2 * T.INSET_HORIZONTAL_DP).dp, T.ICON_SIZE_DP.dp).semantics { contentDescription = "Do not disturb" }) {
        translate(left = T.INSET_HORIZONTAL_DP.dp.toPx()) {
            scale(T.ICON_SIZE_DP.dp.toPx() / T.VIEWPORT, pivot = Offset.Zero) { drawPath(path, tint, style = androidx.compose.ui.graphics.drawscope.Fill) }
        }
    }
}

@Composable
fun ScreenRecordStatusIcon() {
    val T = StatusIconTokens.ScreenRecord
    val path = remember { androidx.compose.ui.graphics.vector.PathParser().parsePathString(T.ICON_PATH).toPath() }
    val padding = with(LocalDensity.current) { T.HORIZONTAL_PADDING_SP.sp.toDp() }
    Canvas(Modifier.padding(horizontal = padding).size(T.WIDTH_DP.dp, T.HEIGHT_DP.dp).semantics { contentDescription = "Screen recording" }) {
        drawRoundRect(Color(T.COLOR.toInt()), cornerRadius = CornerRadius(T.BACKGROUND_RADIUS_DP.dp.toPx()))
        val iconSize = 2 * T.ICON_RADIUS_DP.dp.toPx()
        translate(left = (size.width - iconSize) / 2f, top = (size.height - iconSize) / 2f) {
            scale(iconSize / T.VIEWPORT, pivot = Offset.Zero) { drawPath(path, Color.White) }
        }
    }
}

@Composable
fun MobileSignalIcon(level: Int, tint: Color) {
    val T = MobileSignalTokens
    val paths = remember { T.barPaths.map { androidx.compose.ui.graphics.vector.PathParser().parsePathString(it).toPath() } }
    Canvas(Modifier.size(T.WIDTH_DP.dp, T.HEIGHT_DP.dp).semantics { contentDescription = "Signal $level of ${T.BAR_COUNT} bars" }) {
        scale(size.width / T.VIEWPORT_WIDTH, size.height / T.VIEWPORT_HEIGHT, pivot = Offset.Zero) {
            paths.forEachIndexed { i, path -> drawPath(path, tint, alpha = T.barAlpha(i, level)) }
        }
    }
}

@Composable
fun BatteryIcon(percent: Int, charging: Boolean, saver: Boolean, tint: Color) {
    // BatteryLayersDrawable (unified battery): frame bg, frame (stroke + cap), fill, percent inside; 24x14 viewport scaled to the icon size.
    val T = UnifiedBatteryTokens
    val colors = if (tint.luminance() > .5f) T.dark else T.light
    val level = percent.coerceIn(0, 100)
    val profile = T.colorProfile(charging, saver, low = T.isLow(level))
    val fillColor = Color(colors.fillFor(profile, hasForegroundContent = true).toInt())
    val bgColor = Color(colors.bg.toInt())
    val fgColor = Color(colors.fg.toInt())
    val frame = remember { androidx.compose.ui.graphics.vector.PathParser().parsePathString(T.FRAME_PATH).toPath() }
    val cap = remember { androidx.compose.ui.graphics.vector.PathParser().parsePathString(T.CAP_PATH).toPath() }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val width = with(density) { T.ICON_WIDTH_SP.sp.toDp() }
    val height = with(density) { T.ICON_HEIGHT_SP.sp.toDp() }
    Canvas(Modifier.size(width, height).graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .semantics { contentDescription = "Battery $percent percent${if (charging) ", charging" else ""}" }) {
        val hScale = size.width / T.VIEWPORT_WIDTH
        val vScale = size.height / T.VIEWPORT_HEIGHT
        scale(hScale, vScale, pivot = Offset.Zero) {
            drawPath(frame, bgColor)
            drawPath(frame, fgColor, style = Stroke(T.FRAME_STROKE_WIDTH))
            drawPath(cap, fgColor)
        }
        if (level > 0) {
            val r = T.fillRect(T.fillInset(true))
            val fillRect = androidx.compose.ui.geometry.Rect(r[0] * hScale, r[1] * vScale, r[2] * hScale, r[3] * vScale)
            val empty = T.emptyWidth(level, fillRect.width)
            val scaledFrame = androidx.compose.ui.graphics.Path().also { it.addPath(frame); it.transform(androidx.compose.ui.graphics.Matrix().also { m -> m.scale(hScale, vScale) }) }
            clipPath(scaledFrame) {
                clipRect(left = fillRect.left + empty, top = 0f, right = size.width, bottom = size.height, clipOp = androidx.compose.ui.graphics.ClipOp.Intersect) {
                    drawRect(fillColor, fillRect.topLeft, fillRect.size)
                }
            }
        }
        val label = measurer.measure(level.toString(), TextStyle(fontSize = (T.TEXT_SIZE * vScale).toSp(), fontWeight = FontWeight.Bold, color = fgColor))
        val x = (T.TEXT_INSET_LEFT + (T.TEXT_CANVAS_WIDTH - label.size.width / hScale) / 2f) * hScale
        drawText(label, topLeft = Offset(x, T.textBaselineY() * vScale - label.firstBaseline))
    }
}

@Composable
private fun Shade(state: SystemUiState, onOpenApp: (String) -> Unit, onSettings: () -> Unit, onReply: (PhoneNotification, String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .38f * state.shadeProgress))) {
        val height = constraints.maxHeight.toFloat()
        val panelColor = if (state.highContrast) {
            LocalAndroidColors.current.shadePanelFallback
        } else {
            LocalAndroidColors.current.shadePanelTranslucent
        }
        Surface(Modifier.align(Alignment.TopCenter).widthIn(max = ShadeDimens.OverlayPanelMaxWidth).fillMaxSize()
            .graphicsLayer { translationY = -height * (1f - state.shadeProgress) },
            shape = HuiShapes.PanelBottomExtraLarge, color = panelColor, contentColor = MaterialTheme.colorScheme.onSurface) {
            Column(Modifier.padding(top = 40.dp, bottom = 24.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).graphicsLayer { alpha = ShadeTransitionTokens.headerAlpha(state.shadeProgress) }.pointerInput(state) {
                    val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    val end = { state.settleShadeAnimated(tracker.calculateVelocity().y, height, density) }
                    detectVerticalDragGestures(onDragStart = { tracker.resetTracking(); state.shadeDragFromOpen = true },
                        onVerticalDrag = { change, delta -> change.consume(); tracker.addPosition(change.uptimeMillis, change.position); state.dragShade(delta / height) },
                        onDragEnd = { end() }, onDragCancel = { end() })
                }.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Shade headers differ per panel (reference captures): expanded
                    // QS stacks big clock over date; the compact notifications
                    // panel puts time and date on one baseline-aligned line.
                    // QS header clock glyphs measure 68px cap height at 420dpi
                    // (36sp displaySmall; headlineLarge 32sp rendered 60px).
                    if (state.shadePanel == ShadePanel.NOTIFICATIONS) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                            Text(state.timeText, style = MaterialTheme.typography.displaySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Light))
                            Spacer(Modifier.width(10.dp))
                            Text(state.shortDateText, Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        Column(Modifier.weight(1f)) {
                            Text(state.timeText, style = MaterialTheme.typography.displaySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Light))
                            Text(state.shortDateText, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    // Expanded-QS header carrier at top-right (fresh reference, batch 48).
                    if (state.shadePanel == ShadePanel.QUICK_SETTINGS) {
                        Text(state.carrierName, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(12.dp))
                    }
                    if (state.shadePanel == ShadePanel.NOTIFICATIONS) {
                        IconButton(onClick = { state.shadePanel = ShadePanel.QUICK_SETTINGS }) {
                            HuiSymbol("tune")
                        }
                    }
                    IconButton(onClick = { state.closeShade() }) { HuiSymbol("close") }
                }
                if (state.shadePanel == ShadePanel.QUICK_SETTINGS) {
                    if (state.editingTiles) TileEditor(state, Modifier.weight(1f)) else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                        BrightnessControl(state)
                        Spacer(Modifier.height(16.dp))
                        TileGrid(state)
                        // QS page dots directly below the tile grid, edit pencil at the
                        // dots row's right end (fresh expanded-QS reference, batch 44).
                        Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
                            Row(horizontalArrangement = Arrangement.Center) {
                                repeat(3) { index ->
                                    Box(
                                        Modifier.padding(horizontal = 3.dp).size(7.dp).clip(CircleShape)
                                            .background(if (index == 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)),
                                    )
                                }
                            }
                            IconButton(
                                onClick = { state.editingTiles = !state.editingTiles },
                                modifier = Modifier.align(Alignment.CenterEnd),
                            ) { HuiSymbol(if (state.editingTiles) "check" else "edit") }
                        }
                        // Media card only with an active session (reference expanded QS shows none here).
                        if (state.mediaPlaying) {
                            Spacer(Modifier.height(20.dp))
                            MediaCard(state)
                        }
                    }
                    Row(Modifier.fillMaxWidth().height(ShadeDimens.ToolbarHeight).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (state.airplane) Text("Airplane mode", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium) else Spacer(Modifier.weight(1f))
                        // Reference footer actions are filled circles (account/settings/power);
                        // power carries the accent fill, the others stay neutral dark.
                        Box(
                            Modifier.padding(horizontal = 4.dp).size(40.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Single-user preview: account circle opens Settings (no user switcher surface).
                            IconButton(onClick = { state.closeShade(); onSettings() }) { HuiSymbol("person") }
                        }
                        Box(
                            Modifier.padding(horizontal = 4.dp).size(40.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            IconButton(onClick = { state.closeShade(); onSettings() }) { HuiSymbol("settings") }
                        }
                        Box(
                            Modifier.padding(horizontal = 4.dp).size(40.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            IconButton(onClick = { state.powerMenu = true }) { HuiSymbol("power_settings_new", tint = MaterialTheme.colorScheme.onPrimaryContainer) }
                        }
                    }
                } else {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Compact QS row (reference compact shade): first four default
                        // tiles as wide pills above the notification sections.
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.tiles.take(4).chunked(2).forEach { rowTiles ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowTiles.forEach { id -> QuickSettingTile(state, id, Modifier.weight(1f), showSubtitle = false, compactShade = true) }
                                }
                            }
                        }
                        if (state.notifications.isEmpty()) Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                            Text("No notifications", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val sections = listOf(
                            "Conversations" to state.notifications.filter { !it.silent && it.kind == NotificationKind.MESSAGE },
                            "Notifications" to state.notifications.filter { !it.silent && it.kind != NotificationKind.MESSAGE },
                            "Silent" to state.notifications.filter { it.silent },
                        )
                        for ((title, notices) in sections) {
                            if (notices.isEmpty()) continue
                            Text(title, Modifier.padding(start = 8.dp, top = 8.dp), style = MaterialTheme.typography.titleSmall)
                            for ((app, group) in notices.groupBy { it.appId }) {
                                key(title, app) {
                                    var showAll by remember { mutableStateOf(false) }
                                    if (group.size > 1) {
                                        // Group count badge (reference shade): pill with count + expand affordance.
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier.clickable { showAll = !showAll }
                                                    .semantics { contentDescription = if (showAll) "Collapse ${group.first().appName}" else "${group.first().appName}, ${group.size} notifications" },
                                            ) {
                                                Row(
                                                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(group.size.toString(), style = MaterialTheme.typography.labelLarge)
                                                    Spacer(Modifier.width(2.dp))
                                                    HuiSymbol(if (showAll) "expand_less" else "expand_more", size = 16.dp)
                                                }
                                            }
                                        }
                                    }
                                    for (notification in if (showAll) group else group.take(1)) {
                                        key(notification.id) { NotificationCard(notification, state, onOpenApp, onReply) }
                                    }
                                }
                            }
                        }
                    }
                    // Reference shade footer: pill buttons Manage (left) / Clear all (right).
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(onClick = { state.closeShade(); onSettings() }, shape = RoundedCornerShape(50)) { Text("Manage") }
                        FilledTonalButton(onClick = { state.clearNotifications() }, shape = RoundedCornerShape(50)) { Text("Clear all") }
                    }
                }
            }
        }
    }
}

@Composable
fun BrightnessControl(state: SystemUiState) {
    var dragging by remember { mutableStateOf(false) }
    val animScale = LocalAnimScale.current
    val radius by animateFloatAsState(
        targetValue = if (dragging) HuiShapes.SmallValue.value else ShadeDimens.BrightnessRoundedCorner.value,
        animationSpec = HuiMotionTokens.expressiveFastSpatial(animScale),
    )
    val color = MaterialTheme.colorScheme.primaryContainer
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp).semantics {
        contentDescription = "Brightness"
        progressBarRangeInfo = ProgressBarRangeInfo(state.brightness, 0f..1f)
        setProgress { state.brightness = it.coerceIn(0f, 1f); true }
    }.pointerInput(state) {
        fun change(x: Float) { state.brightness = (x / size.width).coerceIn(.01f, 1f) }
        detectDragGestures(onDragStart = { dragging = true; change(it.x) },
            onDragEnd = { dragging = false }, onDragCancel = { dragging = false },
            onDrag = { event, _ -> event.consume(); change(event.position.x) })
    }.pointerInput(state) { detectTapGestures { state.brightness = (it.x / size.width).coerceIn(.01f, 1f) } }) {
        Canvas(Modifier.fillMaxSize().padding(vertical = ShadeDimens.BrightnessVerticalPadding)) {
            val trackHeight = ShadeDimens.BrightnessTrackHeight.toPx()
            val top = (size.height - trackHeight) / 2
            drawRoundRect(track, Offset(0f, top), Size(size.width, trackHeight), cornerRadius = CornerRadius(radius.dp.toPx()))
            val progressWidth = (size.width * state.brightness).coerceAtLeast(ShadeDimens.BrightnessThumbHeight.toPx())
            drawRoundRect(color, Offset(0f, top), size = Size(progressWidth, trackHeight), cornerRadius = CornerRadius(radius.dp.toPx()))
            drawCircle(content, radius = 2.dp.toPx(), center = Offset(size.width - 20.dp.toPx(), size.height / 2))
            if (dragging) drawRoundRect(content, Offset((progressWidth - 2.dp.toPx()).coerceAtMost(size.width - ShadeDimens.BrightnessThumbWidth.toPx()), 0f), Size(ShadeDimens.BrightnessThumbWidth.toPx(), size.height), cornerRadius = CornerRadius(2.dp.toPx()))
        }
        // Reference brightness pill: light fill, sun/gear glyph at the thumb
        // (end of the filled track), not fixed at the track end.
        Box(
            Modifier.align(Alignment.CenterStart)
                .offset(x = (maxWidth * state.brightness - 32.dp).coerceAtLeast(0.dp))
                .width(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (dragging) Text("${(state.brightness * 100).roundToInt()}%", color = content, style = MaterialTheme.typography.labelLargeEmphasized)
            else HuiSymbol("brightness_6", size = ShadeDimens.BrightnessIconSize, tint = content)
        }
    }
}

@Composable
private fun TileGrid(state: SystemUiState) {
    val rows = mutableListOf<MutableList<String>>()
    var current = mutableListOf<String>(); var used = 0
    for (id in state.tiles) {
        val span = if (id in state.compactTiles) 1 else 2
        if (used + span > 4) { rows.add(current); current = mutableListOf(); used = 0 }
        current.add(id); used += span
    }
    if (current.isNotEmpty()) rows.add(current)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { id -> QuickSettingTile(state, id, Modifier.weight(if (id in state.compactTiles) 1f else 2f)) }
            val remaining = 4 - row.sumOf { if (it in state.compactTiles) 1 else 2 }
            if (remaining > 0) Spacer(Modifier.weight(remaining.toFloat()))
        } }
    }
}

@Composable
private fun QuickSettingTile(state: SystemUiState, id: String, modifier: Modifier, showSubtitle: Boolean = true, compactShade: Boolean = false) {
    val tile = QuickTiles.get(id)
    val active = state.tileActive(id)
    val compact = id in state.compactTiles
    val animScale = LocalAnimScale.current
    val acs = LocalAndroidColors.current
    val cs = MaterialTheme.colorScheme
    val colorSpec = HuiMotionTokens.expressiveDefaultEffects<Color>(animScale)

    // Reference QS tiles (API 36 captures): bare tinted icon (no circle container),
    // light primary-container fill when active. Pinned AOSP Tile.kt icon-container
    // anatomy differs — logged in FIDELITY as a 16-vs-17 delta; reference wins here.
    val targetBg = if (active) cs.primaryContainer else acs.surfaceEffect1
    val targetIconBg = Color.Transparent
    val targetIconTint = if (active) cs.onPrimaryContainer else cs.onSurface
    val targetLabelColor = if (active) cs.onPrimaryContainer else cs.onSurface

    val bg by animateColorAsState(targetBg, colorSpec, label = "QSTileBackgroundColor")
    val iconBg by animateColorAsState(targetIconBg, colorSpec, label = "QSTileDualTargetBackgroundColor")
    val iconTint by animateColorAsState(targetIconTint, colorSpec, label = "QSTileIconColor")
    val labelColor by animateColorAsState(targetLabelColor, colorSpec, label = "QSTileLabelColor")

    val tileShape by animateExpressiveCornerShapeAsState(
        targetRadius = if (active) ShadeDimens.CommonTileActiveCornerRadius else ShadeDimens.CommonTileInactiveCornerRadius,
        label = "QSTileCornerRadius",
    )
    val iconShape by animateExpressiveCornerShapeAsState(
        targetRadius = if (active) ShadeDimens.CommonTileActiveIconCornerRadius else ShadeDimens.CommonTileInactiveCornerRadius,
        label = "QSTileIconCornerRadius",
    )

    Surface(
        modifier = modifier
            .height(if (compactShade) ShadeDimens.CommonTileCompactHeight else ShadeDimens.CommonTileHeight)
            .combinedClickable(onClick = { state.toggleTile(id) }, onLongClick = { state.detailTile = id })
            .semantics { contentDescription = "${tile.title}, ${if (active) "On" else "Off"}" },
        shape = tileShape,
        color = bg,
    ) {
        Row(
            Modifier.padding(
                start = if (compactShade) ShadeDimens.CommonTileCompactStartPadding else ShadeDimens.CommonTileStartPadding,
                end = if (compact) ShadeDimens.CommonTileDualTargetEndPadding else CommonTileDimens.TileEndPadding,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CommonTileDimens.TileArrangementPadding),
        ) {
            if (compactShade) {
                // Compact shade tiles: bare glyph at the tight measured offset
                // (the Surface itself is the toggle target).
                HuiSymbol(tile.symbol, size = ShadeDimens.CommonTileCompactIconSize, tint = iconTint)
            } else {
                Box(
                    Modifier
                        .size(ShadeDimens.CommonTileToggleTargetSize)
                        .clip(iconShape)
                        .background(iconBg)
                        .clickable { state.toggleTile(id) },
                    contentAlignment = Alignment.Center,
                ) {
                    HuiSymbol(
                        tile.symbol,
                        size = if (compact) ShadeDimens.CommonTileIconSize else ShadeDimens.CommonTileLargeIconSize,
                        tint = iconTint,
                    )
                }
            }
            if (!compact) Column(Modifier.weight(1f).clickable { state.detailTile = id }) {
                Text(tile.title, color = labelColor, style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (showSubtitle) Text(
                    when (id) {
                        "internet" -> if (state.wifi) "Home Wi-Fi" else if (active) "On" else "Off"
                        "alarm" -> state.nextAlarmText ?: "No alarm set"
                        "device", "wallet" -> "Unavailable"
                        else -> if (active) "On" else "Off"
                    },
                    color = labelColor, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (!compact && id in listOf("internet", "bluetooth", "dnd", "airplane", "alarm", "device", "wallet")) {
                HuiSymbol("chevron_right", size = 20.dp, tint = labelColor)
            }
        }
    }
}

@Composable
private fun TileEditor(state: SystemUiState, modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Text("Edit Quick Settings", style = MaterialTheme.typography.headlineSmall)
        Text("Move, resize or remove tiles", style = MaterialTheme.typography.bodyMedium)
        state.tiles.toList().forEach { id ->
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(QuickTiles.get(id).title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = { state.moveTile(id, -1) }, enabled = state.tiles.firstOrNull() != id) { HuiSymbol("arrow_upward", size = 18.dp) }
                IconButton(onClick = { state.moveTile(id, 1) }, enabled = state.tiles.lastOrNull() != id) { HuiSymbol("arrow_downward", size = 18.dp) }
                IconButton(onClick = { if (id in state.compactTiles) state.compactTiles.remove(id) else state.compactTiles.add(id) }) { HuiSymbol("aspect_ratio", size = 18.dp) }
                IconButton(onClick = { state.tiles.remove(id) }) { HuiSymbol("remove", size = 18.dp) }
            }
        }
        Text("Available tiles", Modifier.padding(vertical = 16.dp), style = MaterialTheme.typography.titleMedium)
        QuickTiles.all.filter { it.id !in state.tiles }.forEach { tile ->
            TextButton(onClick = { state.tiles.add(tile.id) }) { HuiSymbol("add"); Spacer(Modifier.width(12.dp)); Text(tile.title) }
        }
    }
}

@Composable
private fun MediaCard(state: SystemUiState) {
    Surface(shape = HuiShapes.ExtraLarge, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            HuiSymbol("music_note", size = 40.dp)
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text("A quiet afternoon", style = MaterialTheme.typography.titleMedium)
                Text("Local media preview", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { state.mediaPlaying = !state.mediaPlaying }) { HuiSymbol(if (state.mediaPlaying) "pause" else "play_arrow", size = 32.dp) }
        }
    }
}

@Composable
fun NotificationCard(notification: PhoneNotification, state: SystemUiState, onOpenApp: (String) -> Unit,
    onReply: (PhoneNotification, String) -> Unit = { _, _ -> }) {
    var expanded by remember { mutableStateOf(false) }
    var reply by remember { mutableStateOf("") }
    var replying by remember { mutableStateOf(false) }
    var drag by remember { mutableStateOf(0f) }
    Surface(Modifier.fillMaxWidth().graphicsLayer { translationX = drag }.pointerInput(notification.id, notification.ongoing) {
        detectHorizontalDragGestures(onHorizontalDrag = { change, amount -> change.consume(); if (!notification.ongoing) drag += amount },
            onDragEnd = { if (abs(drag) > 90.dp.toPx()) state.dismissNotification(notification.id); drag = 0f }, onDragCancel = { drag = 0f })
    }, shape = HuiShapes.ExtraLarge, color = LocalAndroidColors.current.surfaceEffect1, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Messaging template (reference): circular sender avatar with app badge dot.
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (notification.kind == NotificationKind.MESSAGE) {
                            Text(
                                notification.title.trim().firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        } else {
                            HuiSymbol(notification.symbol, size = 20.dp, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Box(
                        Modifier.size(14.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, LocalAndroidColors.current.surfaceEffect1, CircleShape),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text("${notification.appName} · now", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(36.dp)) { HuiSymbol(if (expanded) "expand_less" else "expand_more", size = 20.dp) }
            }
            Column(Modifier.fillMaxWidth().clickable { if (!state.locked) { state.closeShade(); onOpenApp(notification.appId) } else state.requestUnlock() }) {
                Text(notification.title, style = MaterialTheme.typography.titleSmall)
                Text(if (state.locked && !state.showNotificationContent) "Content hidden" else notification.body,
                    style = MaterialTheme.typography.bodyMedium, maxLines = if (expanded) 12 else 2, overflow = TextOverflow.Ellipsis)
            }
            notification.progress?.let { LinearProgressIndicator(progress = { it.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) }
            if (notification.kind == NotificationKind.MESSAGE && !state.locked) {
                // Messaging template actions are always visible (reference): Mark as read / Reply.
                if (replying) {
                    OutlinedTextField(reply, { reply = it }, label = { Text("Reply") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    TextButton(onClick = { val text = reply.trim(); if (text.isNotEmpty()) { onReply(notification, text); reply = ""; replying = false } }) { Text("Send") }
                } else {
                    Row {
                        TextButton(onClick = { state.dismissNotification(notification.id) }) { Text("Mark as read") }
                        TextButton(onClick = { replying = true }) { Text("Reply") }
                    }
                }
            }
            if (expanded && !notification.ongoing) Row {
                TextButton(onClick = { state.dismissNotification(notification.id) }) { Text("Dismiss") }
                if (!state.locked) TextButton(onClick = { state.snoozeNotification(notification.id) }) { Text("Snooze 1 min") }
            }
        }
    }
}


/** Keyguard bottom-area affordance: 48dp circle (keyguard_affordance_fixed_*). */
@Composable
private fun LockAffordance(onClick: () -> Unit, content: @Composable () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(KeyguardLayoutTokens.AFFORDANCE_SIZE_DP.dp)
        .background(Color.White.copy(alpha = .12f), RoundedCornerShape(KeyguardLayoutTokens.AFFORDANCE_RADIUS_DP.dp))) { content() }
}

@Composable
private fun LockScreen(state: SystemUiState, onOpenApp: (String) -> Unit, bouncerProgress: () -> Float = { 0f }) {
    // KeyguardClockInteractor.clockSize: phones are full-width-shade layouts; MEDIA cards stand in for hasActiveMedia (mapping unverified).
    val hasNotifications = KeyguardClockTokens.clockSize(isFullWidthShade = true,
        hasNotifications = state.notifications.any { it.kind != NotificationKind.MEDIA },
        hasMedia = state.notifications.any { it.kind == NotificationKind.MEDIA }) == KeyguardClockTokens.ClockSize.SMALL
    val clockSize by animateFloatAsState(KeyguardClockTokens.fontSizeDp(large = !hasNotifications), HuiMotionTokens.expressiveDefaultSpatial(animScale = LocalAnimScale.current))
    // clockStyle 0 = default axes (500/100), 1 = BASE_PRESETS[2] (600/80); both keep the default round axis.
    val targetAxes = remember(hasNotifications, state.clockStyle) {
        val base = if (state.clockStyle == 1) KeyguardClockTokens.basePresets[2] else KeyguardClockTokens.lockscreenAxes
        val axes = base.copy(round = KeyguardClockTokens.lockscreenAxes.round, slant = KeyguardClockTokens.lockscreenAxes.slant)
        if (hasNotifications) KeyguardClockTokens.forSmallClock(axes).copy(weight = KeyguardClockTokens.SMALL_CLOCK_WEIGHT) else axes
    }
    // FlexClockViewGroup AOD -> lockscreen font-axis transition: 800ms, Interpolators.EMPHASIZED.
    val animScale = LocalAnimScale.current
    val aodAxisProgress = remember { Animatable(if (state.aodWake) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (state.aodWake) {
            state.aodWake = false
            aodAxisProgress.animateTo(1f, tween((KeyguardClockTokens.AOD_TRANSITION_DURATION_MS * animScale).toInt(), easing = KeyguardClockTokens.aodTransitionEasing))
        }
    }
    val axisFraction = aodAxisProgress.value
    val clockAxes = if (axisFraction >= 1f) targetAxes else KeyguardClockTokens.lerp(KeyguardClockTokens.aodAxes, targetAxes, axisFraction)
    val clockFamily = remember(clockAxes) { HuiTypefaces.clockFamily(weight = clockAxes.weight.toInt(), width = clockAxes.width, rond = clockAxes.round) }
    val statusBarHeight = 36.dp // StatusStrip height (unsourced preview value, see FIDELITY.md)
    // LockscreenSceneLayout: status bar on top; upper region down to the lock icon's top; lower region bottom-anchored.
    var menuBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    // KeyguardTouchHandlingInteractor.scheduleAutomaticMenuHiding: hide 5s after the menu is shown.
    LaunchedEffect(state.lockMenuVisible, state.lockMenuTimerGeneration, state.lockMenuHeld) {
        if (state.lockMenuVisible && !state.lockMenuHeld) { kotlinx.coroutines.delay(KeyguardLayoutTokens.SETTINGS_MENU_AUTO_HIDE_MS); state.hideLockMenu() }
    }
    // Shared dark wallpaper gradient (WallpaperTokens, batch 50): matches the
    // reference lockscreen photo luminance profile; the pre-mega-commit
    // hardcoded light-mid gradient was lost with KeyguardAndBouncer.kt.
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(WallpaperTokens.darkGradient))
        .pointerInput(state) { detectTapGestures(onLongPress = { state.showLockMenu() }) }
        .pointerInput(state, menuBounds) {
            // LockscreenTouchHandling: a touch outside the popup hides it (observed without consuming).
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                if (state.lockMenuVisible && !menuBounds.contains(down.position)) state.hideLockMenu()
            }
        }
        .pointerInput(state) {
            // Swipe up to the bouncer: user-action distance = 0.5 * height; commit per SceneTransitionLayout shouldCommitSwipe.
            var drag = 0f
            val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
            detectVerticalDragGestures(onDragStart = { drag = 0f; tracker.resetTracking(); state.bouncerDragProgress = 0f },
                onDragCancel = { state.bouncerDragProgress = null },
                onVerticalDrag = { change, amount ->
                    change.consume(); drag += amount; tracker.addPosition(change.uptimeMillis, change.position)
                    state.bouncerDragProgress = (-drag / (size.height * BouncerContentTokens.TO_BOUNCER_SWIPE_DISTANCE_FRACTION)).coerceIn(0f, 1f)
                },
                onDragEnd = {
                    val distance = -size.height * BouncerContentTokens.TO_BOUNCER_SWIPE_DISTANCE_FRACTION
                    val commit = SceneSwipeCommit.shouldCommit(drag, distance, tracker.calculateVelocity().y, density)
                    state.bouncerDragProgress = null
                    if (commit) state.requestUnlock()
                })
        }) {
        val d = LocalDensity.current
        val lockIcon = remember(constraints.maxWidth, constraints.maxHeight, d.density) {
            KeyguardSceneLayout.lockIconBounds(constraints.maxWidth, constraints.maxHeight, d.density)
        }
        val statusBarPx = with(d) { statusBarHeight.roundToPx() }
        val upperHeight = with(d) { KeyguardSceneLayout.upperRegionMaxHeight(lockIcon, statusBarPx).toDp() }
        // FromLockscreenToBouncerTransition: fractionRange(end = 0.3, PredictiveBack) fades Region.Upper/LockIcon/Region.Lower and translates Upper -48dp, Notifications.Stack -72dp.
        val toBouncer = { AospInterpolators.PredictiveBack.transform((bouncerProgress() / BouncerContentTokens.LOCKSCREEN_FADE_FRACTION).coerceIn(0f, 1f)) }
        val regionPadding = KeyguardLayoutTokens.NOTIFICATION_SIDE_PADDING_DP.dp + KeyguardLayoutTokens.NOTIFICATION_PANEL_MARGIN_HORIZONTAL_DP.dp

        // Region.Upper (NarrowLayout): LargeClock scene or SmallClock scene, padded horizontally by notification side paddings.
        Column(Modifier.offset(y = statusBarHeight).graphicsLayer { val f = toBouncer(); alpha = 1f - f; translationY = -BouncerContentTokens.LOCKSCREEN_UPPER_TRANSLATION_DP.dp.toPx() * f }
            .fillMaxWidth().height(upperHeight).padding(horizontal = regionPadding)) {
            if (hasNotifications) {
                Column(Modifier.fillMaxSize()) {
                    // SmallClockRegionElement: Row(top = keyguard_clock_top_margin) { Clock.Small(horizontal = small_clock_horizontal_padding, max height small_clock_height) }
                    Row(Modifier.padding(top = KeyguardClockTokens.KEYGUARD_CLOCK_TOP_MARGIN_DP.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.padding(horizontal = KeyguardClockTokens.SMALL_CLOCK_HORIZONTAL_PADDING_DP.dp)
                            .heightIn(max = KeyguardClockTokens.SMALL_CLOCK_HEIGHT_DP.dp), contentAlignment = Alignment.CenterStart) {
                            Text("${state.hourText}:${state.minuteText}", color = Color(0xFFDCE5FF), fontFamily = clockFamily,
                                fontSize = clockSize.sp, style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = KeyguardClockTokens.SMALL_CLOCK_FONT_FEATURES), softWrap = false)
                        }
                    }
                    LockDateWeather(state)
                    // Notifications.Stack translates -72dp in total; the enclosing upper column already carries -48dp.
                    NotificationStackFitLayout(state.notifications, Modifier.weight(1f).fillMaxWidth()
                        .graphicsLayer { translationY = -(BouncerContentTokens.LOCKSCREEN_STACK_TRANSLATION_DP - BouncerContentTokens.LOCKSCREEN_UPPER_TRANSLATION_DP).dp.toPx() * toBouncer() }) {
                        NotificationCard(it, state, onOpenApp)
                    }
                }
            } else {
                // LargeClockRegionElement: Column(padding top = keyguard_clock_top_margin) { DWA above + reserved smartspace cards; clock centred in remaining height }
                Column(Modifier.fillMaxSize().padding(top = KeyguardClockTokens.KEYGUARD_CLOCK_TOP_MARGIN_DP.dp)) {
                    LockDateWeather(state)
                    Spacer(Modifier.heightIn(min = KeyguardClockTokens.ENHANCED_SMARTSPACE_HEIGHT_DP.dp))
                    Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        androidx.compose.runtime.CompositionLocalProvider(LocalClockAxes provides clockAxes) {
                            FlexLargeClock(state.hourText, state.minuteText, clockFamily, Color(0xFFDCE5FF))
                        }
                    }
                }
            }
        }

        // LockIcon: bounds from LockIconElementProvider (non-UDFPS fallback).
        // Bare glyph, no circle fill: open lock in SWIPE mode, closed lock for
        // credential modes (reference frames; the fingerprint glyph is only for
        // biometric/AOD states, see AlwaysOnDisplay). Ink measures ~21x23dp at
        // 420dpi, i.e. a 28dp symbol.
        IconButton(onClick = { state.requestUnlock() }, modifier = Modifier
            .offset { IntOffset(lockIcon.left, lockIcon.top) }.graphicsLayer { alpha = 1f - toBouncer() }
            .size(with(d) { lockIcon.width.toDp() }, with(d) { lockIcon.height.toDp() })) {
            HuiSymbol(
                if (state.securityMode == SecurityMode.SWIPE) "lock_open" else "lock",
                size = 28.dp, tint = Color.White,
            )
        }

        // Region.Lower: Row(start/end = keyguard_affordance_horizontal_offset, bottom = keyguard_affordance_vertical_offset) { Shortcut.Start, IndicationArea(weight 1), Shortcut.End }
        Row(Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = 1f - toBouncer() }.fillMaxWidth().padding(
            start = KeyguardLayoutTokens.AFFORDANCE_HORIZONTAL_OFFSET_DP.dp, end = KeyguardLayoutTokens.AFFORDANCE_HORIZONTAL_OFFSET_DP.dp,
            bottom = KeyguardLayoutTokens.AFFORDANCE_VERTICAL_OFFSET_DP.dp), verticalAlignment = Alignment.CenterVertically) {
            // Shortcut affordances show only in SWIPE mode (credential keyguard
            // hides them, per the reference PIN frame); indication always shows.
            if (state.securityMode == SecurityMode.SWIPE) {
                LockAffordance(onClick = { state.flashlight = !state.flashlight }) { HuiSymbol("flashlight_on", tint = Color.White) }
            } else {
                Spacer(Modifier.size(KeyguardLayoutTokens.AFFORDANCE_SIZE_DP.dp))
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                // Indication area: only the charging line (keyguard_plugged_in); the "Swipe up to open" hint is transient in the source and not shown while idle.
                KeyguardIndicationTokens.chargingText(state.charging, state.batteryPercent)?.let {
                    Text(it, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (state.securityMode == SecurityMode.SWIPE) {
                LockAffordance(onClick = { state.requestUnlock() }) { HuiSymbol("photo_camera", tint = Color.White) }
            } else {
                Spacer(Modifier.size(KeyguardLayoutTokens.AFFORDANCE_SIZE_DP.dp))
            }
        }
        // SettingsMenu element: bottom-centred in the lockscreen root (LockscreenContent layout).
        if (state.lockMenuVisible) {
            val fixed = LocalAndroidColors.current
            Row(Modifier.align(Alignment.BottomCenter).onGloballyPositioned { menuBounds = it.boundsInRoot() }
                .heightIn(min = KeyguardLayoutTokens.SETTINGS_MENU_MIN_HEIGHT_DP.dp)
                .background(fixed.secondaryFixed, RoundedCornerShape(KeyguardLayoutTokens.SETTINGS_MENU_RADIUS_DP.dp))
                .clip(RoundedCornerShape(KeyguardLayoutTokens.SETTINGS_MENU_RADIUS_DP.dp))
                .pointerInput(state) {
                    awaitEachGesture {
                        awaitFirstDown(); state.lockMenuHeld = true
                        val up = waitForUpOrCancellation()
                        state.lockMenuHeld = false
                        if (up == null) state.lockMenuTimerGeneration++ // onMenuTouchGestureEnded(isClick = false): reschedule hiding
                    }
                }
                .clickable { state.hideLockMenu(); onOpenApp("settings") }
                .padding(KeyguardLayoutTokens.SETTINGS_MENU_PADDING_DP.dp), verticalAlignment = Alignment.CenterVertically) {
                HuiSymbol(KeyguardLayoutTokens.SETTINGS_MENU_ICON, size = KeyguardLayoutTokens.SETTINGS_MENU_ICON_DP.dp, tint = fixed.onSecondaryFixed)
                Spacer(Modifier.width(KeyguardLayoutTokens.SETTINGS_MENU_ICON_END_MARGIN_DP.dp))
                Text(KeyguardLayoutTokens.SETTINGS_MENU_TEXT, color = fixed.onSecondaryFixed, fontSize = KeyguardLayoutTokens.SETTINGS_MENU_TEXT_SIZE_SP.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Date row (Smartspace.DWA.*). Structure from Google SystemUI 17 `date_plus_extras.xml` / `weather.xml`: a center-vertical row of at
 * least `date_weather_view_height` (48dp) with the ICU `EEEMMMd` date, 16sp (`DateWeatherText`), followed by an 8dp margin.
 * The weather element is omitted: this host has no weather data source, and
 * both reference keyguard frames show the date row without weather (the
 * previously fabricated "☀ 28°" text was invented preview content).
 */
@Composable
private fun LockDateWeather(state: SystemUiState) {
    val size = KeyguardClockTokens.SMARTSPACE_DATE_WEATHER_TEXT_SIZE_SP.sp
    Row(Modifier.fillMaxWidth().heightIn(min = KeyguardClockTokens.DATE_WEATHER_VIEW_HEIGHT_DP.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(state.shortDateText, color = Color.White, style = MaterialTheme.typography.titleMedium, fontSize = size)
    }
}

@Composable
private fun CredentialScreen(state: SystemUiState, contentAlpha: Float, backgroundAlpha: Float, translation: Float, interactive: Boolean = true) {
    val method = when (state.securityMode) {
        SecurityMode.PATTERN -> BouncerContentTokens.Method.PATTERN
        SecurityMode.PASSWORD -> BouncerContentTokens.Method.PASSWORD
        else -> BouncerContentTokens.Method.PIN
    }
    // Entry/exit progress comes from SystemUi (ToBouncerTransition / FromBouncerTransition): background, content fade, content translate up from 48dp.
    val initialTranslationPx = with(LocalDensity.current) { BouncerContentTokens.BOUNCER_INITIAL_TRANSLATION_DP.dp.toPx() }
    // Background (Bouncer.Elements.Background) and content (Bouncer.Elements.Content) animate separately; the exit ghost (bouncer -> gone) is not hit-testable.
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = backgroundAlpha }.background(MaterialTheme.colorScheme.surface)
        .then(if (interactive) Modifier.pointerInput(Unit) {} else Modifier)) {
      androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { alpha = if (backgroundAlpha > 0f) (contentAlpha / backgroundAlpha).coerceIn(0f, 1f) else 0f; translationY = translation * initialTranslationPx }) {
            val isPattern = method == BouncerContentTokens.Method.PATTERN
            val windowHeightDp = maxHeight.value
            // StandardLayout -> FoldAware -> FoldableScene (contiguous): aboveFold then belowFold; the password bouncer weights
            // aboveFold by motion_layout_half_fold_bouncer_height_ratio (0.55) so the spacers can collapse for the IME.
            val weightedAbove = method == BouncerContentTokens.Method.PASSWORD
            Column(Modifier.fillMaxSize()) {
                Column(if (weightedAbove) Modifier.fillMaxWidth().weight(BouncerContentTokens.HALF_FOLD_HEIGHT_RATIO) else Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    DynamicSpacer(BouncerContentTokens.ABOVE_FOLD_TOP_SPACER_DP.dp)
                    BouncerStatusMessage(state, method)
                    DynamicSpacer(BouncerContentTokens.outputSpacerDp(isPattern, windowHeightDp).dp)
                    when (method) {
                        BouncerContentTokens.Method.PIN -> BouncerPinOutput(state.credentialInput.length)
                        BouncerContentTokens.Method.PASSWORD -> {
                            // PasswordBouncer: OutlinedSecureTextField, 276dp wide, RoundedCornerShape(28dp), surfaceEffect1 container,
                            // secondary focus border / transparent unfocused border, onSurface text and cursor, centred (no trailing icons).
                            val c = LocalAndroidColors.current
                            val text = MaterialTheme.colorScheme.onSurface
                            val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
                            LaunchedEffect(Unit) { focusRequester.requestFocus() } // RequestFocus(isTextFieldFocusRequested)
                            OutlinedTextField(state.credentialInput, { state.credentialInput = it }, singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(autoCorrectEnabled = false,
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { state.submitCredential() }),
                                textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                                shape = RoundedCornerShape(BouncerContentTokens.PASSWORD_FIELD_CORNER_DP.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = c.surfaceEffect1, unfocusedContainerColor = c.surfaceEffect1, disabledContainerColor = c.surfaceEffect1,
                                    focusedTextColor = text, unfocusedTextColor = text,
                                    focusedBorderColor = MaterialTheme.colorScheme.secondary, unfocusedBorderColor = Color.Transparent,
                                    disabledBorderColor = Color.Transparent, cursorColor = text),
                                modifier = Modifier.width(BouncerContentTokens.PASSWORD_FIELD_WIDTH_DP.dp).focusRequester(focusRequester)
                                    .onKeyEvent { if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) { state.submitCredential(); true } else false })
                        }
                        BouncerContentTokens.Method.PATTERN -> Unit
                    }
                }
                Column(Modifier.fillMaxWidth().weight(if (weightedAbove) 1f - BouncerContentTokens.HALF_FOLD_HEIGHT_RATIO else 1f),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        Box(Modifier.align(Alignment.BottomCenter)) {
                            when (method) {
                                BouncerContentTokens.Method.PIN -> BouncerPinPad(state.failedAttempts,
                                    onDigit = { state.credentialInput += it },
                                    onBackspace = { state.credentialInput = state.credentialInput.dropLast(1) },
                                    onEnter = { state.submitCredential() })
                                BouncerContentTokens.Method.PATTERN -> PatternGrid(state)
                                BouncerContentTokens.Method.PASSWORD -> Button(onClick = { state.submitCredential() }) { Text("Unlock") }
                            }
                        }
                    }
                    // Nested, unweighted column as in StandardLayout: its spacers are measured before the weighted input area.
                    // ActionArea (emergency call / sign-in actions) has no content without telephony; its spacers still apply.
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        DynamicSpacer(BouncerContentTokens.ACTION_AREA_TOP_SPACER_DP.dp)
                        DynamicSpacer(BouncerContentTokens.ACTION_AREA_BOTTOM_SPACER_DP.dp)
                    }
                }
            }
            // Host affordance (the real bouncer is dismissed by gesture); see FIDELITY.md.
            TextButton(onClick = { state.credentialInput = ""; state.back() }, modifier = Modifier.align(Alignment.BottomStart)) { Text("Cancel") }
        }
      }
    }
}

/**
 * AOD: black surface; with always-on enabled the Flex clock is drawn with the AOD axes (wght 200 / wdth 85) and the anti-burn-in
 * translation/scale from AodBurnInViewModel (fully-AOD transition value). Display off (alwaysOn = false) is plain black.
 * Colour of the AOD clock is unverified (white); date/smartspace and notification icons are not ported (see FIDELITY.md).
 */
@Composable
private fun AlwaysOnDisplay(state: SystemUiState) {
    val density = LocalDensity.current.density
    val axes = KeyguardClockTokens.aodAxes
    val family = remember(axes) { HuiTypefaces.clockFamily(weight = axes.weight.toInt(), width = axes.width, rond = axes.round) }
    // doze time tick: movement recomputed at most once per minute from wall-clock time (BurnInHelper).
    val minute = System.currentTimeMillis() / 60_000L
    val movement = remember(minute, density) { AodBurnInTokens.movement(minute * 60_000L, density) }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable { state.wake() }, contentAlignment = Alignment.Center) {
        if (state.alwaysOn) {
            Box(Modifier.graphicsLayer { translationX = movement.translationX.toFloat(); translationY = movement.translationY.toFloat(); scaleX = movement.scale; scaleY = movement.scale }) {
                androidx.compose.runtime.CompositionLocalProvider(LocalClockAxes provides axes) {
                    FlexLargeClock(state.hourText, state.minuteText, family, Color.White)
                }
            }
        }
    }
}

/**
 * Lockscreen notification stack: shows the first N cards that fit the available height per NotificationStackSizeCalculator
 * (`NotificationStackFit`); cards are measured at their natural height. Hidden notifications are summarised by the shelf (NotificationShelfRow).
 */
@Composable
private fun NotificationStackFitLayout(items: List<PhoneNotification>, modifier: Modifier = Modifier, card: @Composable (PhoneNotification) -> Unit) {
    val density = LocalDensity.current
    androidx.compose.ui.layout.SubcomposeLayout(modifier) { constraints ->
        val loose = androidx.compose.ui.unit.Constraints(maxWidth = constraints.maxWidth)
        val measured = items.mapIndexed { i, n -> subcompose("m$i") { card(n) }.map { it.measure(loose) } }
        val heights = measured.map { ps -> ps.sumOf { it.height }.toFloat() }
        // Section buckets approximated from the notification kind (people / media / alerting); a new bucket begins a section.
        fun bucket(n: PhoneNotification) = when (n.kind) { NotificationKind.MESSAGE -> 0; NotificationKind.MEDIA -> 1; else -> 2 }
        val gaps = items.indices.map { with(density) { NotificationStackFit.gapDp(it, it > 0 && bucket(items[it]) != bucket(items[it - 1])).dp.toPx() } }
        val count = NotificationStackFit.maxCount(heights, gaps = gaps, notifSpace = constraints.maxHeight.toFloat(), shelfSpace = 0f,
            shelfHeight = with(density) { NotificationStackFit.SHELF_HEIGHT_DP.dp.toPx() })
        val placeables = (0 until count).flatMap { i -> subcompose("p$i") { card(items[i]) }.map { it.measure(loose) } }
        val hidden = items.drop(count)
        val shelf = if (hidden.isEmpty()) null else subcompose("shelf") { NotificationShelfRow(hidden) }
            .map { it.measure(androidx.compose.ui.unit.Constraints.fixed(constraints.maxWidth, with(density) { NotificationStackFit.SHELF_HEIGHT_DP.dp.roundToPx() })) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            var y = 0
            placeables.forEachIndexed { i, p -> y += gaps[i].toInt(); p.placeRelative(0, y); y += p.height }
            shelf?.forEach { it.placeRelative(0, y + with(density) { NotificationStackFit.DIVIDER_HEIGHT_DP.dp.roundToPx() }) }
        }
    }
}

/**
 * NotificationShelf: full-width 48dp row whose NotificationShelfIconContainer has 13dp start/end padding and centres the icons vertically. Icons
 * fill 22sp slots (`status_bar_icon_size_sp`), drawn at 15dp, tinted with textColorPrimary (setOverrideIconColor(true)); when they do not all fit, the last
 * visible slot becomes the overflow dot (2sp radius). The shelf background fill (NotificationBackgroundView) is not drawn (see FIDELITY.md).
 */
@Composable
private fun NotificationShelfRow(hidden: List<PhoneNotification>) {
    val density = LocalDensity.current
    val tint = MaterialTheme.colorScheme.onSurface
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = NotificationStackFit.SHELF_ICON_CONTAINER_PADDING_DP.dp), contentAlignment = Alignment.CenterStart) {
        val slot = with(density) { NotificationStackFit.SHELF_ICON_SLOT_SP.sp.toDp() }
        val shown = NotificationStackFit.visibleIcons(hidden.size, constraints.maxWidth.toFloat(), 0f, with(density) { slot.toPx() })
        Row(verticalAlignment = Alignment.CenterVertically) {
            hidden.take(shown).forEach { n ->
                Box(Modifier.size(slot), contentAlignment = Alignment.Center) { HuiSymbol(n.symbol, tint = tint, size = NotificationStackFit.SHELF_ICON_DRAWING_DP.dp) }
            }
            if (shown < hidden.size) {
                val r = with(density) { NotificationStackFit.OVERFLOW_DOT_RADIUS_SP.sp.toDp() }
                Spacer(Modifier.width(with(density) { NotificationStackFit.OVERFLOW_DOT_PADDING_SP.sp.toDp() }))
                Box(Modifier.size(r * 2).background(tint, androidx.compose.foundation.shape.CircleShape))
            }
        }
    }
}

/** DynamicSpacer: collapses first when vertical space is constrained. */
@Composable
private fun ColumnScope.DynamicSpacer(height: Dp) = Spacer(Modifier.weight(1f, fill = false).height(height))

/** StatusMessage: primary titleLargeEmphasized and secondary titleMediumEmphasized lines, centred, 10dp apart. */
@Composable
private fun BouncerStatusMessage(state: SystemUiState, method: BouncerContentTokens.Method) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(BouncerContentTokens.STATUS_MESSAGE_SPACING_DP.dp)) {
        Text(state.credentialError ?: BouncerContentTokens.defaultMessage(method), Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLargeEmphasized, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Text(state.credentialErrorSecondary ?: "", Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMediumEmphasized, overflow = TextOverflow.Ellipsis, maxLines = 2, textAlign = TextAlign.Center)
    }
}

/**
 * Entered-PIN display (PinInputDisplay.RegularPinInputDisplay): one 30dp shape per digit that grows the row width over 250ms Standard,
 * plays the bouncer_shape_N scale-in/morph, and on delete collapses (200ms StandardDecelerate) or on clear-all collapses staggered
 * 33ms apart (450ms Legacy). Modified for hatOS: Compose-drawn paths instead of AnimatedVectorDrawable.
 */
@Composable
private fun BouncerPinOutput(length: Int) {
    var clearAll by remember { mutableStateOf(false) }
    class Entry(val seq: Int) { var removing by mutableStateOf(false); var staggerMs by mutableStateOf(0L) }
    val entries = remember { mutableStateListOf<Entry>() }
    var nextSeq by remember { mutableStateOf(0) }
    val live = entries.count { !it.removing }
    if (live < length) { repeat(length - live) { entries.add(Entry(nextSeq++)) } }
    else if (live > length) {
        val victims = entries.filter { !it.removing }.takeLast(live - length)
        victims.forEachIndexed { i, e -> e.staggerMs = if (victims.size > 1) 33L * i else 0L; e.removing = true }
        clearAll = victims.size > 1
    }
    val colour = MaterialTheme.colorScheme.onSurface
    val sizeDp = BouncerPinShapes.SHAPE_SIZE_DP.dp
    Box(Modifier.width(BouncerContentTokens.PASSWORD_FIELD_WIDTH_DP.dp).height(BouncerContentTokens.PASSWORD_FIELD_HEIGHT_DP.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.height(sizeDp).wrapContentSize(unbounded = true), verticalAlignment = Alignment.CenterVertically) {
            entries.forEach { e -> key(e.seq) {
                val animScale = LocalAnimScale.current
                val width = remember { Animatable(0f) }
                val shape = remember { Animatable(1f) }
                val morph = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    launch { width.animateTo(1f, tween((250 * animScale).toInt(), easing = AospInterpolators.Standard)) }
                    morph.animateTo(BouncerPinShapes.SETTLE_END_MS.toFloat(), tween((BouncerPinShapes.SETTLE_END_MS * animScale).toInt(), easing = LinearEasing))
                }
                LaunchedEffect(e.removing) {
                    if (e.removing) {
                        delay(e.staggerMs)
                        launch { width.animateTo(0f, tween((250 * animScale).toInt(), easing = AospInterpolators.Standard)) }
                        shape.animateTo(0f, if (clearAll) tween((450 * animScale).toInt(), easing = AospInterpolators.Legacy)
                            else tween((200 * animScale).toInt(), easing = AospInterpolators.StandardDecelerate))
                        entries.remove(e)
                    }
                }
                val def = BouncerPinShapes.shapeFor(e.seq)
                val dot = remember(def) { BouncerPinShapes.numbers(def.dot) }
                val peak = remember(def) { BouncerPinShapes.numbers(def.peak) }
                Canvas(Modifier.width(sizeDp * width.value).height(sizeDp)) {
                    val t = morph.value
                    val scaleIn = BouncerPinShapes.scaleIn(t)
                    val k = BouncerPinShapes.morphProgress(t)
                    val unit = BouncerPinShapes.SHAPE_SIZE_DP.dp.toPx() / BouncerPinShapes.VIEWPORT_DP
                    val s = unit * scaleIn * shape.value
                    val path = androidx.compose.ui.graphics.Path()
                    val v = FloatArray(dot.size) { dot[it] + (peak[it] - dot[it]) * k }
                    path.moveTo(v[0], v[1])
                    var i = 2
                    while (i + 5 < v.size + 0) { path.cubicTo(v[i], v[i + 1], v[i + 2], v[i + 3], v[i + 4], v[i + 5]); i += 6 }
                    path.close()
                    translate(size.width / 2f, size.height / 2f + (def.centreY - BouncerPinShapes.VIEWPORT_DP / 2f) * unit) {
                        scale(s, s, androidx.compose.ui.geometry.Offset.Zero) { drawPath(path, colour) }
                    }
                }
            } }
        }
    }
}

@Composable
private fun PatternGrid(state: SystemUiState) {
    val colors = MaterialTheme.colorScheme
    val animScale = LocalAnimScale.current
    val dotsList = remember { (1..9).toList() }
    // Per-dot animatables as in PatternBouncer.kt: scale, entry fade-in, entry move-up.
    val scales = remember { dotsList.associateWith { Animatable(1f) } }
    val fadeIn = remember { dotsList.associateWith { Animatable(0f) } }
    val moveUp = remember { dotsList.associateWith { Animatable(0f) } }
    var pointer by remember { mutableStateOf<Offset?>(null) }
    val points = state.credentialInput.split('-').mapNotNull(String::toIntOrNull)
    val currentDot = points.lastOrNull()
    fun row(p: Int) = (p - 1) / 3
    LaunchedEffect(Unit) { // showEntryAnimation
        coroutineScope {
            dotsList.forEach { dot ->
                launch { fadeIn.getValue(dot).animateTo(1f, tween((BouncerPatternTokens.ENTRY_FADE_MS * animScale).toInt(), easing = BouncerPatternTokens.entryFadeEasing)) }
                launch { moveUp.getValue(dot).animateTo(1f, tween((BouncerPatternTokens.entryMoveDurationMs(row(dot)) * animScale).toInt(), easing = BouncerPatternTokens.entryMoveEasing)) }
            }
        }
    }
    LaunchedEffect(currentDot) { // the current dot scales up, the others retract
        coroutineScope {
            dotsList.forEach { dot ->
                val selected = dot == currentDot
                val ms = if (selected) BouncerPatternTokens.SELECTED_DOT_REACTION_MS else BouncerPatternTokens.SELECTED_DOT_RETRACT_MS
                val ease = if (selected) BouncerPatternTokens.selectedDotReactionEasing else BouncerPatternTokens.selectedDotRetractEasing
                launch { scales.getValue(dot).animateTo(if (selected) BouncerPatternTokens.selectedDotScale else 1f, tween((ms * animScale).toInt(), easing = ease)) }
            }
        }
    }
    LaunchedEffect(state.failedAttempts) { // showFailureAnimation: per-row staggered shrink then revert
        if (state.failedAttempts > 0) coroutineScope {
            dotsList.forEach { dot ->
                launch {
                    scales.getValue(dot).animateTo(BouncerPatternTokens.failureDotScale, tween(
                        (BouncerPatternTokens.FAILURE_SHRINK_MS * animScale).toInt(), delayMillis = (row(dot) * BouncerPatternTokens.FAILURE_STAGGER_MS * animScale).toInt(),
                        easing = BouncerPatternTokens.failureShrinkEasing))
                    scales.getValue(dot).animateTo(1f, tween((BouncerPatternTokens.FAILURE_REVERT_MS * animScale).toInt(), easing = BouncerPatternTokens.failureRevertEasing))
                }
            }
        }
    }
    // Fixed biometric_auth_pattern_view_size square, centred even when the parent is narrower.
    Canvas(Modifier.wrapContentSize(Alignment.Center, unbounded = true).size(BouncerPatternTokens.VIEW_SIZE_DP.dp).clipToBounds()
        .semantics {
            contentDescription = "Unlock pattern grid"
            customActions = (1..9).map { point ->
                CustomAccessibilityAction("Add dot $point") { state.addPatternPoint(point); true }
            } + CustomAccessibilityAction("Submit pattern") { if (state.credentialInput.isNotEmpty()) state.submitCredential(); true }
        }
        .pointerInput(state) {
            awaitEachGesture {
                // PatternBouncerViewModel.onDrag hit test; the grid fills the canvas, so the offsets are zero.
                fun sample(position: Offset) {
                    BouncerPatternTokens.hitDot(position.x, position.y, size.width)?.let(state::addPatternPoint)
                }
                val down = awaitFirstDown()
                down.consume()
                state.credentialInput = ""
                pointer = down.position
                sample(down.position)
                do {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    val delta = change.position - change.previousPosition
                    val steps = (ceil(delta.getDistance() / 8.dp.toPx()).toInt()).coerceAtLeast(1)
                    for (step in 1..steps) sample(change.previousPosition + delta * (step.toFloat() / steps))
                    pointer = change.position
                    change.consume()
                } while (change.pressed)
                pointer = null
                // onDragEnd: the pattern is evaluated as soon as the finger lifts.
                if (state.credentialInput.isNotEmpty()) state.submitCredential()
            }
        }) {
        val sp = BouncerPatternTokens.spacing(size.width, size.height, 3, 3)
        val ox = BouncerPatternTokens.offset(size.width, sp, 3, true)
        val oy = BouncerPatternTokens.offset(size.height, sp, 3, true)
        fun at(dot: Int, extraY: Float = 0f) = Offset(BouncerPatternTokens.dotCenter((dot - 1) % 3, sp, ox), BouncerPatternTokens.dotCenter((dot - 1) / 3, sp, oy + extraY))
        val stroke = BouncerPatternTokens.LINE_STROKE_WIDTH_DP.dp.toPx()
        // Lines between selected dots (the fade-out integers are not resolved; see FIDELITY.md), then the live line to the pointer.
        points.zipWithNext().forEach { (from, to) ->
            drawLine(colors.primary, at(from), at(to), stroke, StrokeCap.Round, alpha = BouncerPatternTokens.lineAlpha(sp))
        }
        pointer?.let { end -> currentDot?.let { dot ->
            val from = at(dot)
            drawLine(colors.primary, from, end, stroke, StrokeCap.Round, alpha = BouncerPatternTokens.lineAlpha(sp, (end - from).getDistance()))
        } }
        val radius = (BouncerPatternTokens.DOT_DIAMETER_DP / 2f).dp.toPx()
        dotsList.forEach { dot ->
            val appearOffset = (1f - moveUp.getValue(dot).value) * BouncerPatternTokens.entryInitialOffsetDp(row(dot)).dp.toPx()
            drawCircle((if (dot == currentDot) colors.onPrimary else colors.onSurface).copy(alpha = fadeIn.getValue(dot).value),
                radius * scales.getValue(dot).value, at(dot, appearOffset))
        }
    }
}

@Composable
fun PhonePanel(title: String, onDismiss: () -> Unit, showDoneButton: Boolean = true, lightDialog: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f)).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
        // QS detail dialogs are light cards even over dark QS (reference
        // Internet panel is white over the dark expanded QS), so TileDetail
        // forces the light scheme; Volume/Power panels follow the theme.
        val panelContent: @Composable () -> Unit = {
            Surface(Modifier.widthIn(max = 440.dp).fillMaxWidth(.82f).heightIn(max = 700.dp).pointerInput(Unit) { detectTapGestures {} },
                shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState())) {
                    // QS detail dialogs center their titles (reference Internet panel).
                    Text(title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Spacer(Modifier.height(16.dp)); content()
                    if (showDoneButton) TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Done") }
                }
            }
        }
        if (lightDialog) {
            val lightScheme = remember { com.hui.tokens.color.HuiDynamicColorEngine.resolve(isDark = false).colorScheme }
            MaterialTheme(colorScheme = lightScheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) { panelContent() }
        } else {
            panelContent()
        }
    }
}

@Composable
private fun TileDetail(state: SystemUiState, id: String, onOpenApp: (String) -> Unit = {}) {
    PhonePanel(QuickTiles.get(id).title, { state.detailTile = null }, showDoneButton = id != "internet" && id != "bluetooth", lightDialog = true) {
        when (id) {
            "internet" -> {
                // Reference Internet panel: centered subtitle + scan progress,
                // carrier row, Wi-Fi row, connected-network pill, Share/Done footer.
                Text(
                    "Tap a network to connect",
                    Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.fillMaxWidth(.6f).align(Alignment.CenterHorizontally).height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(.35f)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                    HuiSymbol("signal_cellular_alt", size = 24.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(state.carrierName, style = MaterialTheme.typography.titleMedium)
                        Text("5G", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        state.mobileData && !state.airplane, { state.mobileData = it },
                        enabled = !state.airplane,
                        modifier = Modifier.semantics { contentDescription = "Mobile data" },
                    )
                }
                if (state.airplane) {
                    Text(
                        "Turn off Airplane mode to use mobile data",
                        Modifier.padding(vertical = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Wi-Fi", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Switch(state.wifi, { state.wifi = it }, modifier = Modifier.semantics { contentDescription = "Wi-Fi" })
                }
                if (state.wifi) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HuiSymbol("wifi", filled = true, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Home Wi-Fi", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("Connected", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        IconButton(
                            onClick = { state.detailTile = null; onOpenApp("settings") },
                            modifier = Modifier.semantics { contentDescription = "Connected network settings" },
                        ) { HuiSymbol("settings", tint = MaterialTheme.colorScheme.onPrimaryContainer) }
                    }
                }
                // Empty network-list area (reference dialog is tall with the
                // footer pinned low; only the connected network is listed here).
                Spacer(Modifier.height(170.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(
                        onClick = { state.toast = "Wi-Fi sharing is unavailable in this preview" },
                        shape = RoundedCornerShape(50),
                    ) { Text("Share Wi-Fi") }
                    Button(
                        onClick = { state.detailTile = null },
                        shape = RoundedCornerShape(50),
                    ) { Text("Done") }
                }
            }
            "bluetooth" -> {
                // BluetoothTileDialogDelegate / bluetooth_tile_dialog.xml @ 008444ab: subtitle, a 152x4dp scan strip (the indeterminate
                // progress is idle), the "Use Bluetooth" 68dp row, the 64dp "Pair new device" row, and a filled Done with 24dp side margins.
                // Paired-device rows are omitted: the device catalog lives in SettingsState (hui-settings), which SystemUI cannot read.
                val bt = BluetoothDetailTokens
                Text(
                    "Tap to connect or disconnect a device",
                    Modifier.fillMaxWidth().padding(start = bt.SUBTITLE_PADDING_START_DP.dp, end = bt.SUBTITLE_PADDING_END_DP.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = bt.SUBTITLE_SIZE_SP.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Box(
                    Modifier.padding(top = bt.PROGRESS_TOP_MARGIN_DP.dp).align(Alignment.CenterHorizontally)
                        .size(width = bt.PROGRESS_WIDTH_DP.dp, height = bt.PROGRESS_HEIGHT_DP.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
                Spacer(Modifier.height(bt.SCROLL_TOP_MARGIN_DP.dp))
                Row(Modifier.fillMaxWidth().heightIn(min = bt.TOGGLE_ROW_HEIGHT_DP.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Use Bluetooth",
                        Modifier.weight(1f).padding(start = bt.TOGGLE_TEXT_PADDING_START_DP.dp, end = bt.TOGGLE_TEXT_PADDING_END_DP.dp),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = bt.TOGGLE_TEXT_SIZE_SP.sp),
                    )
                    Box(Modifier.padding(end = bt.TOGGLE_SWITCH_PADDING_END_DP.dp)) {
                        Switch(state.bluetooth, { state.bluetooth = it }, modifier = Modifier.semantics { contentDescription = "Use Bluetooth" })
                    }
                }
                if (state.bluetooth) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = bt.DEVICE_ROW_HEIGHT_DP.dp).clickable { state.toast = "Pairing is unavailable in this preview" }
                            .padding(start = bt.DEVICE_ROW_PADDING_START_DP.dp)
                            .semantics { contentDescription = "Pair new device" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HuiSymbol("add")
                        Spacer(Modifier.width(16.dp))
                        Text("Pair new device", style = MaterialTheme.typography.bodyLarge.copy(fontSize = bt.DEVICE_ROW_TEXT_SIZE_SP.sp))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = bt.DIALOG_SIDE_PADDING_DP.dp, end = bt.DIALOG_SIDE_PADDING_DP.dp,
                    top = bt.DONE_MARGIN_TOP_DP.dp, bottom = bt.DIALOG_BOTTOM_PADDING_DP.dp), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = { state.detailTile = null },
                        shape = RoundedCornerShape(50),
                    ) { Text("Done") }
                }
            }
            "record" -> {
                Text("Preview indicator only. No frames, desktop screen or microphone are recorded.")
                Button(onClick = { state.screenRecording = !state.screenRecording; state.detailTile = null }) { Text(if (state.screenRecording) "Stop indicator" else "Start preview indicator") }
            }
            "alarm" -> {
                Text(state.nextAlarmText ?: "No alarm set", Modifier.padding(16.dp))
                Button(onClick = { state.detailTile = null; onOpenApp("clock") }) { Text("Open Clock") }
            }
            "device", "wallet" -> {
                Text("Unavailable", Modifier.padding(16.dp))
            }
            else -> SystemToggle(QuickTiles.get(id).title, state.tileActive(id)) { state.toggleTile(id) }
        }
    }
}

@Composable
fun SystemToggle(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(enabled = enabled) { onChange(!checked) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked, onChange, enabled = enabled, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun VolumePanel(state: SystemUiState) {
    PhonePanel("Sound & vibration", { state.volumePanel = false }) {
        listOf("Media" to state.mediaVolume, "Ring" to state.ringVolume, "Alarm" to state.alarmVolume).forEach { (label, value) ->
            Text(label, style = MaterialTheme.typography.titleMedium)
            Slider(value, { when (label) { "Media" -> state.mediaVolume = it; "Ring" -> state.ringVolume = it; else -> state.alarmVolume = it } }, modifier = Modifier.semantics { contentDescription = "$label volume" })
        }
        Row { listOf("Ring", "Vibrate", "Silent").forEach { mode -> FilterChip(state.ringerMode == mode, { state.ringerMode = mode }, label = { Text(mode) }) } }
    }
}

@Composable
private fun PowerPanel(state: SystemUiState) {
    PhonePanel("Power", { state.powerMenu = false }) {
        TextButton(onClick = { state.lock() }) { HuiSymbol("lock"); Spacer(Modifier.width(12.dp)); Text("Lock") }
        TextButton(onClick = { state.lock(sleep = true) }) { HuiSymbol("power_settings_new"); Spacer(Modifier.width(12.dp)); Text("Power off preview") }
        TextButton(onClick = { state.lock(); state.toast = "Preview restarted" }) { HuiSymbol("restart_alt"); Spacer(Modifier.width(12.dp)); Text("Restart preview") }
        TextButton(onClick = { state.powerMenu = false; state.volumePanel = true }) { HuiSymbol("volume_up"); Spacer(Modifier.width(12.dp)); Text("Volume") }
    }
}
