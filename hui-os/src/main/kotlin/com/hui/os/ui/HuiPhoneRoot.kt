package com.hui.os.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.*
import com.hui.apps.*
import com.hui.launcher.*
import com.hui.launcher.profile.LauncherProfile
import com.hui.launcher.ui.BubbleBarOverlay
import com.hui.launcher.ui.LauncherScreen
import com.hui.launcher.ui.LocalSplitPane
import com.hui.settings.*
import com.hui.systemui.*
import com.hui.tokens.HuiPlatformTheme
import com.hui.tokens.color.HuiThemeStyle
import com.hui.tokens.dimen.UiConfiguration
import com.hui.tokens.effects.HuiShapes
import com.hui.tokens.effects.aospSurfaceBlur
import com.hui.tokens.motion.BackGestureTokens
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.translate
import com.hui.tokens.motion.AospInterpolators
import com.hui.tokens.motion.PredictiveBackTokens
import com.hui.tokens.type.HuiSymbol
import com.hui.tokens.type.AndroidDensity
import com.hui.tokens.motion.HuiMotionTokens
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

class PhoneState(val launcher: LauncherState = LauncherState(), initiallyLocked: Boolean = true,
    val clock: () -> LocalDateTime = { LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")) }) {
    val system = SystemUiState(launcher.darkThemeState, initiallyLocked)
    val settings = SettingsState()
    val apps = AppsState { notice ->
        system.postNotification(PhoneNotification(notice.id, notice.appId, notice.appId.replaceFirstChar { it.uppercase() },
            if (notice.appId == "messages") "chat_bubble" else "notifications", notice.title, notice.text,
            if (notice.appId == "messages") NotificationKind.MESSAGE else NotificationKind.BIG_TEXT))
    }
    init { updateClock() }
    fun updateClock() {
        val time = system.effectiveNow(clock())
        system.hourText = time.format(DateTimeFormatter.ofPattern("h", Locale.US))
        system.minuteText = time.format(DateTimeFormatter.ofPattern("mm", Locale.US))
        system.timeText = time.format(DateTimeFormatter.ofPattern("h:mm", Locale.US))
        system.dateText = time.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US))
        system.shortDateText = time.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
        launcher.homeDate = time.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US))
        launcher.timeLabel = system.timeText
        apps.clockTime = "${system.hourText}:${system.minuteText}"; apps.clockDate = system.dateText
        apps.clockNow = time
        apps.checkAlarms(time)
        // QS Alarm tile subtitle sync (touchpoint): next enabled alarm label or null.
        system.nextAlarmText = apps.alarms.filter { it.enabled }
            .minByOrNull { apps.nextOccurrence(it, time) }
            ?.let { java.time.LocalTime.of(it.hour, it.minute).format(DateTimeFormatter.ofPattern("h:mm a", Locale.US)) }
    }
    fun back() {
        if (system.back()) return
        val app = when (launcher.surface) {
            LauncherSurface.APP -> launcher.activeApp?.id
            LauncherSurface.SPLIT -> launcher.focusedPane
            else -> null
        }
        if (app != null) {
            if (app == "settings" && settings.back()) return
            if (apps.back(app)) return
        }
        launcher.back()
    }

    fun leaveApp(id: String) {
        if (launcher.surface == LauncherSurface.SPLIT) launcher.exitSplit(id)
        else launcher.home()
    }
    fun openApp(id: String) {
        if (system.locked) { system.requestUnlock(); return }
        system.closeShade()
        system.hideHeadsUp()
        launcher.launch(id)
    }

    fun simulateIncomingCall() {
        val contact = apps.contacts.firstOrNull() ?: return
        if (apps.receiveCall(contact.number) && !system.dnd) system.wake()
    }

    fun taskText(id: String): String = when (id) {
        "calculator" -> listOf(apps.calculator.expression, apps.calculator.error ?: apps.calculator.result)
            .filter(String::isNotBlank).joinToString("\n").ifBlank { "0" }
        "messages" -> apps.conversations.firstOrNull { it.id == apps.conversationId }?.let { thread ->
            (listOf(thread.name) + thread.messages.takeLast(12).map { message ->
                listOfNotNull(message.text.takeIf(String::isNotBlank), message.attachment?.title).joinToString(" · ")
            }).joinToString("\n")
        } ?: apps.matchingConversations.joinToString("\n") { it.name }
        "phone" -> apps.call?.let { apps.callerName(it.number) } ?: apps.dialedNumber.ifBlank { "Phone" }
        "clock" -> "${apps.clockTime}\n${apps.clockDate}"
        "contacts" -> apps.contacts.firstOrNull { it.id == apps.selectedContact }?.let { "${it.name}\n${it.number}" }
            ?: apps.contacts.filter { it.name.contains(apps.contactQuery, ignoreCase = true) }.joinToString("\n") { it.name }
        else -> LauncherApps.get(id).label
    }
}

@Composable
fun HuiPhoneRoot(config: UiConfiguration = UiConfiguration.Pixel10Primary, state: PhoneState = remember { PhoneState() }) {
    val system = state.system
    val hostDensity = LocalDensity.current
    val density = AndroidDensity(hostDensity.density * system.displayScale, hostDensity.fontScale * system.fontScale)
    val effectiveConfig = config.copy(isNightMode = system.darkTheme || config.isNightMode, gestureNav = system.gestureNavigation,
        isRtl = system.rtl || config.isRtl)
    val seed = when (state.launcher.wallpaper) {
        0 -> Color(0xFF627DAB)
        2 -> com.hui.tokens.color.WallpaperTokens.darkSeed
        else -> Color(0xFF697D5B)
    }
    val themeStyle = listOf(
        HuiThemeStyle.TONAL_SPOT,
        HuiThemeStyle.EXPRESSIVE,
        HuiThemeStyle.VIBRANT,
        HuiThemeStyle.SPRITZ,
    ).getOrElse(state.launcher.colorPaletteVariant) { HuiThemeStyle.TONAL_SPOT }
    LaunchedEffect(state) { while (true) { state.apps.tick(); system.tickNotifications(); state.updateClock(); delay(100) } }
    CompositionLocalProvider(LocalDensity provides density, LocalLayoutDirection provides if (effectiveConfig.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        HuiPlatformTheme(
            effectiveConfig,
            seedColor = seed,
            themeStyle = themeStyle,
            animationScale = system.effectiveAnimationScale,
            contrastLevel = if (system.highContrast) .7 else 0.0,
        ) {
            var pointer by remember { mutableStateOf(Offset.Zero) }
            var backProgress by remember { mutableStateOf(0f) }
            val canPreviewBack = !system.locked && system.shadeProgress == 0f && !system.powerMenu &&
                !system.volumePanel && system.detailTile == null && state.launcher.surface != LauncherSurface.HOME
            val backVisual by animateFloatAsState(
                if (canPreviewBack && !system.removeAnimations) backProgress else 0f,
                if (backProgress == 0f) HuiMotionTokens.expressiveFastSpatial(animScale = system.effectiveAnimationScale) else snap(),
            )
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest).onPreviewKeyEvent {
                if (it.type != KeyEventType.KeyUp) false else when (it.key) {
                    Key.Escape -> { state.back(); true }
                    Key.F2 -> { system.lock(); true }
                    Key.F3 -> { system.powerMenu = true; true }
                    Key.F4 -> { system.volumePanel = true; true }
                    Key.F6 -> { state.simulateIncomingCall(); true }
                    else -> false
                }
            }.pointerInput(system.pointerLocation) {
                if (system.pointerLocation) awaitPointerEventScope {
                    while (true) { val event = awaitPointerEvent(); event.changes.firstOrNull()?.let { pointer = it.position } }
                }
            }) {
                // CrossActivityBackAnimation scrim layer: black, 0.2 (light) / 0.8 (dark) alpha, directly behind the closing window.
                if (backVisual != 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = PredictiveBackTokens.scrimAlpha(system.darkTheme))))
                Box(Modifier.fillMaxSize().graphicsLayer {
                    val rawAmount = abs(backVisual)
                    if (rawAmount > 0f) {
                        val eased = AospInterpolators.PredictiveBack.transform(rawAmount)
                        // CrossActivityBackAnimation pre-commit closing window: scale to 0.85, slide right (left-edge swipe) to an 8dp margin.
                        scaleX = PredictiveBackTokens.scale(eased)
                        scaleY = scaleX
                        translationX = PredictiveBackTokens.translationX(eased, size.width, PredictiveBackTokens.DISPLAY_BOUNDS_MARGIN_DP.dp.toPx(), fromLeftEdge = backVisual >= 0f)
                        shape = RoundedCornerShape(HuiShapes.ExtraLargeValue * eased)
                        clip = true
                    }
                }.aospSurfaceBlur(progressProvider = { system.shadeProgress }, supportsBlur = !system.highContrast)) {
                    LauncherScreen(effectiveConfig, state.launcher, system.effectiveAnimationScale, showStatusBar = false,
                        onBack = { state.back() }, contrastLevel = if (system.highContrast) .7 else 0.0,
                        appContent = { app ->
                            val embedded = LocalSplitPane.current
                            if (app.id == "settings") SettingsScreen(state.settings, system, { state.leaveApp(app.id) },
                                { state.launcher.show(LauncherSurface.WALLPAPER) }, embedded)
                            else AppsScreen(app.id, state.apps, { state.leaveApp(app.id) }, { state.openApp(it) }, embedded)
                        }, taskText = state::taskText)
                }
                SystemUiLayer(
                    system,
                    state.launcher.splitCandidate == null &&
                        state.launcher.surface in listOf(
                            LauncherSurface.HOME,
                            LauncherSurface.OVERVIEW,
                            LauncherSurface.ALL_APPS,
                            LauncherSurface.WIDGETS,
                            LauncherSurface.SPLIT,
                        ),
                    onOpenApp = { state.openApp(it) },
                    onSettings = { state.openApp("settings") },
                    onReply = { notification, text ->
                        if (state.apps.replyToNotification(notification.id, text)) system.dismissNotification(notification.id)
                    },
                )
                if (!system.locked && system.shadeProgress == 0f) {
                    BubbleBarOverlay(state.launcher) { app ->
                        val embedded = LocalSplitPane.current
                        if (app.id == "settings") SettingsScreen(state.settings, system, { state.launcher.collapseBubble() },
                            { state.launcher.collapseBubble(); state.launcher.show(LauncherSurface.WALLPAPER) }, embedded)
                        else AppsScreen(app.id, state.apps, { state.launcher.collapseBubble() }, { state.openApp(it) }, embedded)
                    }
                }
                val call = state.apps.call
                if (system.awake && call != null && call.incoming && !system.bouncer && (!call.connected || system.locked)) {
                    val answer = {
                        if (state.apps.answerCall() && !system.locked) state.openApp("phone")
                    }
                    IncomingCall(state.apps.callerName(call.number), call.connected, system.locked, answer, state.apps::endCall) {
                        system.requestUnlock()
                        if (!system.locked) state.openApp("phone")
                    }
                }
                // Clock alarm firing overlay (DeskClock alarm activity) over any surface
                // except the Clock app itself, which renders it in-place.
                if (state.apps.firingAlarmId != null && state.launcher.activeApp?.id != "clock") {
                    AlarmFiringOverlay(state.apps)
                }
                if (system.brightness < .5f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (.5f - system.brightness) * .5f)))
                if (system.gestureNavigation) {
                    BackEdge(true, { backProgress = it }) { state.back() }
                    BackEdge(false, { backProgress = -it }) { state.back() }
                }
                if (system.layoutBounds) Canvas(Modifier.fillMaxSize()) {
                    val profile = LauncherProfile.create(effectiveConfig.copy(widthPx = size.width.toInt(), heightPx = size.height.toInt(),
                        density = density.density, displayScale = 1f, isLandscape = size.width > size.height), state.launcher.gridName)
                    for (row in 0 until profile.rows) for (col in 0 until profile.columns) {
                        val cell = profile.cell(col, row, effectiveConfig.isRtl)
                        drawRect(Color.Magenta.copy(alpha = .65f), Offset(cell.x.toFloat(), cell.y.toFloat()),
                            androidx.compose.ui.geometry.Size(cell.width.toFloat(), cell.height.toFloat()), style = Stroke(1.dp.toPx()))
                    }
                }
                if (system.pointerLocation) {
                    Canvas(Modifier.fillMaxSize()) { drawLine(Color.Red, Offset(pointer.x, 0f), Offset(pointer.x, size.height)); drawLine(Color.Red, Offset(0f, pointer.y), Offset(size.width, pointer.y)) }
                    Text("x=${pointer.x.toInt()} y=${pointer.y.toInt()}", Modifier.align(Alignment.TopCenter).padding(top = 36.dp), color = Color.Red)
                }
                system.toast?.let { message ->
                    LaunchedEffect(message) { delay(2500); system.toast = null }
                    Surface(Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp, start = 24.dp, end = 24.dp), shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.inverseSurface) { Text(message, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.inverseOnSurface) }
                }
            }
        }
    }
}

@Composable
private fun IncomingCall(caller: String, connected: Boolean, locked: Boolean, answer: () -> Unit,
    end: () -> Unit, unlock: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = if (locked) Alignment.Center else Alignment.TopCenter) {
        Surface(
            if (locked) Modifier.fillMaxSize() else Modifier.widthIn(max = 520.dp).padding(horizontal = 12.dp, vertical = 42.dp),
            shape = if (locked) androidx.compose.ui.graphics.RectangleShape else MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            val arrangement = if (locked) Arrangement.spacedBy(24.dp, Alignment.CenterVertically) else Arrangement.spacedBy(8.dp)
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = arrangement) {
                HuiSymbol("call", size = if (locked) 52.dp else 24.dp, tint = MaterialTheme.colorScheme.primary)
                Text(caller, style = if (locked) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge)
                Text(if (connected) "Preview call connected" else "Incoming preview call")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = end) { Text(if (connected) "End call" else "Decline") }
                    if (!connected) Button(onClick = answer) { Text("Answer") }
                    else if (locked) Button(onClick = unlock) { Text("Unlock") }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.BackEdge(left: Boolean, onProgress: (Float) -> Unit, onBack: () -> Unit) {
    var distance by remember { mutableStateOf(0f) }
    var active by remember { mutableStateOf(false) }
    var touchY by remember { mutableStateOf(0f) }
    var stripTop by remember { mutableStateOf(0f) }
    val progress by rememberUpdatedState(onProgress)
    val back by rememberUpdatedState(onBack)
    val windowWidthPx = LocalWindowInfo.current.containerSize.width.toFloat()
    Box(Modifier.align(if (left) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight).width(16.dp).fillMaxHeight(.8f).onGloballyPositioned { stripTop = it.positionInWindow().y }.pointerInput(left, windowWidthPx) {
        // BackPanelController: activates past 16dp, deactivates on a 32dp reversal or when |dy| > 2|dx|; commits on release only while active.
        var tracker = BackGestureTokens.Tracker(density, windowWidthPx)
        var dy = 0f
        detectDragGestures(onDragStart = { touchY = stripTop + it.y; distance = 0f; dy = 0f; active = false; tracker = BackGestureTokens.Tracker(density, windowWidthPx) }, onDrag = { change, delta ->
            change.consume()
            distance = (distance + if (left) delta.x else -delta.x).coerceAtLeast(0f)
            dy += abs(delta.y)
            tracker.move(distance, dy)
            active = tracker.active
            progress(tracker.progress())
        }, onDragEnd = {
            if (active) back()
            distance = 0f; active = false
            progress(0f)
        }, onDragCancel = { distance = 0f; active = false; progress(0f) })
    }, contentAlignment = Alignment.Center) {
    }
    if (active) BackIndicator(left, touchY)
}

/** BackPanel.onDraw in the ACTIVE state: secondary-container pill with a 4dp-stroke arrow pointing away from the edge. */
@Composable
private fun BoxScope.BackIndicator(left: Boolean, touchY: Float) {
    val T = BackGestureTokens.Indicator
    val dark = isSystemInDarkTheme()
    // BackPanel.kt: night -> materialColorSecondaryContainer / OnSecondaryContainer; day -> SecondaryFixedDim / OnSecondaryFixed.
    val background = if (dark) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.secondaryFixedDim
    val arrow = if (dark) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSecondaryFixed
    Canvas(Modifier.fillMaxSize()) {
        val d = density
        val centerY = T.centerY(touchY, d)
        val w = T.BACKGROUND_WIDTH_DP * d
        val h = T.BACKGROUND_HEIGHT_DP * d
        val margin = T.MARGIN_DP * d
        val dx = T.ARROW_LENGTH_DP * d
        val dy = T.ARROW_HEIGHT_DP * d
        // Mirror for the right panel (canvas.scale(-1, 1) about the screen centre).
        withTransform({ if (!left) scale(-1f, 1f, pivot = Offset(size.width / 2f, 0f)); translate(margin, centerY) }) {
            val corners = androidx.compose.ui.geometry.CornerRadius(T.EDGE_CORNER_DP * d)
            val far = androidx.compose.ui.geometry.CornerRadius(T.FAR_CORNER_DP * d)
            drawPath(androidx.compose.ui.graphics.Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, -h / 2f, w, h / 2f, corners, far, far, corners))
            }, background)
            // arrowsPointLeft = isLayoutRtl (false in LTR): the arrow points away from the edge on the left panel.
            val offset = T.arrowOffset(w, dx)
            // calculateArrowPath is a "<" (tip at x = 0). In LTR the arrow is only mirrored for the right panel (arrowPointsAwayFromEdge), which
            // cancels the canvas mirror, so the on-screen arrow is "<" on both edges; in the mirrored right-panel space that is a ">" (tip at dx).
            val path = androidx.compose.ui.graphics.Path().apply {
                if (left) { moveTo(dx, -dy); lineTo(0f, 0f); lineTo(dx, dy) } else { moveTo(0f, -dy); lineTo(dx, 0f); lineTo(0f, dy) }
            }
            translate(offset, 0f) { drawPath(path, arrow, style = Stroke(T.ARROW_THICKNESS_DP * d, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)) }
        }
    }
}
