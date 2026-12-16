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
                    // Shade header (reference, both panels): big clock + date at top-left.
                    Column(Modifier.weight(1f)) {
                        Text(state.timeText, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Light))
                        Text(state.shortDateText, style = MaterialTheme.typography.titleMedium)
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
                                    rowTiles.forEach { id -> QuickSettingTile(state, id, Modifier.weight(1f), showSubtitle = false) }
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
    Box(Modifier.fillMaxWidth().height(64.dp).semantics {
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
        // Reference brightness pill: light fill, sun/gear glyph at the right end.
        Box(Modifier.align(Alignment.CenterEnd).width(64.dp), contentAlignment = Alignment.Center) {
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
private fun QuickSettingTile(state: SystemUiState, id: String, modifier: Modifier, showSubtitle: Boolean = true) {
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
            .height(ShadeDimens.CommonTileHeight)
            .combinedClickable(onClick = { state.toggleTile(id) }, onLongClick = { state.detailTile = id })
            .semantics { contentDescription = "${tile.title}, ${if (active) "On" else "Off"}" },
        shape = tileShape,
        color = bg,
    ) {
        Row(
            Modifier.padding(
                start = ShadeDimens.CommonTileStartPadding,
                end = if (compact) ShadeDimens.CommonTileDualTargetEndPadding else CommonTileDimens.TileEndPadding,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CommonTileDimens.TileArrangementPadding),
        ) {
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


@Composable
fun PhonePanel(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f)).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
        Surface(Modifier.widthIn(max = 440.dp).fillMaxWidth(.9f).heightIn(max = 700.dp).pointerInput(Unit) { detectTapGestures {} },
            shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState())) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(16.dp)); content()
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Done") }
            }
        }
    }
}

@Composable
private fun TileDetail(state: SystemUiState, id: String, onOpenApp: (String) -> Unit = {}) {
    PhonePanel(QuickTiles.get(id).title, { state.detailTile = null }) {
        when (id) {
            "internet" -> {
                SystemToggle("Wi-Fi", state.wifi) { state.wifi = it }
                if (state.wifi) Text("Home Wi-Fi · Connected", Modifier.padding(16.dp))
                SystemToggle("Mobile data", state.mobileData && !state.airplane, enabled = !state.airplane) { state.mobileData = it }
                if (state.airplane) Text("Turn off Airplane mode to use mobile data")
            }
            "bluetooth" -> {
                SystemToggle("Use Bluetooth", state.bluetooth) { state.bluetooth = it }
                if (state.bluetooth) Text("Preview headphones · Available", Modifier.padding(16.dp))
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
