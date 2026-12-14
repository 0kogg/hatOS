@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)
package com.hui.systemui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    Box(Modifier.fillMaxSize()) {
        if (state.locked) {
            if (!state.awake) {
                Box(Modifier.fillMaxSize().background(Color.Black).clickable { state.wake() }, contentAlignment = Alignment.Center) {
                    if (state.alwaysOn) Text("${state.hourText}:${state.minuteText}\n${state.shortDateText}", color = Color(0xFF888888), fontSize = 48.sp, textAlign = TextAlign.Center)
                    else Text("Tap to wake", color = Color(0xFF777777), style = MaterialTheme.typography.bodySmall)
                }
            } else if (state.bouncer) CredentialScreen(state) else LockScreen(state, onOpenApp)
        }
        if (state.shadeProgress > 0f && state.awake) Shade(state, onOpenApp, onSettings, onReply)
        if (state.awake) StatusStrip(state, if (state.locked) !state.bouncer else onWallpaper)
        if (!state.locked && !state.dnd && state.shadeProgress == 0f) {
            state.headsUp?.let { notice ->
                Box(Modifier.align(Alignment.TopCenter).widthIn(max = 520.dp).padding(top = 42.dp, start = 12.dp, end = 12.dp)) {
                    key(notice.id) { NotificationCard(notice, state, onOpenApp, onReply) }
                }
            }
        }
        if (state.volumePanel) VolumePanel(state)
        if (state.powerMenu) PowerPanel(state)
        state.detailTile?.let { TileDetail(state, it) }
    }
}

@Composable
private fun StatusStrip(state: SystemUiState, onWallpaper: Boolean) {
    val tint = if (onWallpaper && state.shadeProgress == 0f) Color.White else MaterialTheme.colorScheme.onSurface
    BoxWithConstraints(Modifier.fillMaxWidth().height(36.dp)) {
        val width = constraints.maxWidth.toFloat()
        Row(Modifier.fillMaxSize().pointerInput(state, width) {
            detectVerticalDragGestures(onDragStart = { state.beginShade(it.x / width) },
                onVerticalDrag = { change, amount -> change.consume(); state.dragShade(amount / (500.dp.toPx())) },
                onDragEnd = { state.settleShade() }, onDragCancel = { state.settleShade() })
        }.pointerInput(state) { detectTapGestures(onDoubleTap = { state.lock() }, onLongPress = { state.powerMenu = true }) }
            .padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(state.timeText, color = tint, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (state.dnd) { Spacer(Modifier.width(6.dp)); HuiSymbol("do_not_disturb_on", size = 14.dp, tint = tint) }
            if (state.screenRecording) { Spacer(Modifier.width(6.dp)); HuiSymbol("fiber_manual_record", size = 14.dp, tint = Color(0xFFE85F5F)) }
            Spacer(Modifier.weight(1f))
            if (state.wifi) HuiSymbol("wifi", size = 18.dp, tint = tint)
            HuiSymbol(if (state.airplane) "airplanemode_active" else "signal_cellular_alt", size = 18.dp, tint = tint)
            Spacer(Modifier.width(4.dp))
            BatteryIcon(state.batteryPercent, state.charging, state.batterySaver, tint)
        }
    }
}

@Composable
fun BatteryIcon(percent: Int, charging: Boolean, saver: Boolean, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics { contentDescription = "Battery $percent percent${if (charging) ", charging" else ""}" }) {
        Text("$percent", color = tint, fontSize = 11.sp)
        Canvas(Modifier.size(21.dp, 13.dp).padding(start = 2.dp)) {
            val w = size.width * .88f
            drawRoundRect(tint.copy(alpha = .3f), size = Size(w, size.height), cornerRadius = CornerRadius(3.dp.toPx()))
            drawRoundRect(if (saver) Color(0xFFFFB870) else tint, size = Size(w * percent.coerceIn(0, 100) / 100f, size.height), cornerRadius = CornerRadius(3.dp.toPx()))
            drawRect(tint, Offset(w + 1.dp.toPx(), size.height * .3f), Size(size.width - w - 1.dp.toPx(), size.height * .4f))
        }
        if (charging) HuiSymbol("bolt", size = 14.dp, tint = tint)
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
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).pointerInput(state) {
                    detectVerticalDragGestures(onVerticalDrag = { change, delta -> change.consume(); state.dragShade(delta / height) },
                        onDragEnd = { state.settleShade() }, onDragCancel = { state.settleShade() })
                }.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(state.shortDateText, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { state.shadePanel = if (state.shadePanel == ShadePanel.NOTIFICATIONS) ShadePanel.QUICK_SETTINGS else ShadePanel.NOTIFICATIONS }) {
                        HuiSymbol(if (state.shadePanel == ShadePanel.NOTIFICATIONS) "tune" else "notifications")
                    }
                    IconButton(onClick = { state.closeShade() }) { HuiSymbol("close") }
                }
                if (state.shadePanel == ShadePanel.QUICK_SETTINGS) {
                    if (state.editingTiles) TileEditor(state, Modifier.weight(1f)) else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                        BrightnessControl(state)
                        Spacer(Modifier.height(16.dp))
                        TileGrid(state)
                        Spacer(Modifier.height(20.dp))
                        MediaCard(state)
                    }
                    Row(Modifier.fillMaxWidth().height(ShadeDimens.ToolbarHeight).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (state.airplane) "Airplane mode" else "Preview network", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = { state.editingTiles = !state.editingTiles }) { HuiSymbol(if (state.editingTiles) "check" else "edit") }
                        IconButton(onClick = { state.closeShade(); onSettings() }) { HuiSymbol("settings") }
                        IconButton(onClick = { state.powerMenu = true }) { HuiSymbol("power_settings_new") }
                    }
                } else {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        TextButton(onClick = { showAll = !showAll }) {
                                            Text(if (showAll) "Collapse ${group.first().appName}" else "${group.first().appName} · ${group.size} notifications")
                                        }
                                    }
                                    for (notification in if (showAll) group else group.take(1)) {
                                        key(notification.id) { NotificationCard(notification, state, onOpenApp, onReply) }
                                    }
                                }
                            }
                        }
                        TextButton(onClick = { state.clearNotifications() }, modifier = Modifier.align(Alignment.End)) { Text("Clear all") }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { state.closeShade(); onSettings() }) { Text("Manage") }
                        TextButton(onClick = { state.shadePanel = ShadePanel.QUICK_SETTINGS }) { Text("Quick Settings") }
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
    val track = LocalAndroidColors.current.surfaceEffect1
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
        Box(Modifier.align(Alignment.CenterStart).width(64.dp), contentAlignment = Alignment.Center) {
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
private fun QuickSettingTile(state: SystemUiState, id: String, modifier: Modifier) {
    val tile = QuickTiles.get(id)
    val active = state.tileActive(id)
    val compact = id in state.compactTiles
    val animScale = LocalAnimScale.current
    val acs = LocalAndroidColors.current
    val cs = MaterialTheme.colorScheme
    val colorSpec = HuiMotionTokens.expressiveDefaultEffects<Color>(animScale)

    // Matches TileDefaults.getColorForState() in AOSP Tile.kt
    val targetBg = if (active && compact) cs.primary else acs.surfaceEffect1
    val targetIconBg = when {
        compact -> Color.Transparent
        active -> cs.primary
        else -> acs.surfaceEffect2
    }
    val targetIconTint = when {
        active -> cs.onPrimary
        else -> cs.onSurface
    }
    val targetLabelColor = if (active && compact) cs.onPrimary else cs.onSurface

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
                Text(if (id == "internet" && state.wifi) "Home Wi-Fi" else if (active) "On" else "Off", color = labelColor, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                HuiSymbol(notification.symbol, size = 18.dp, tint = MaterialTheme.colorScheme.primary)
                Text("  ${notification.appName} · now", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(36.dp)) { HuiSymbol(if (expanded) "expand_less" else "expand_more", size = 20.dp) }
            }
            Column(Modifier.fillMaxWidth().clickable { if (!state.locked) { state.closeShade(); onOpenApp(notification.appId) } else state.requestUnlock() }) {
                Text(notification.title, style = MaterialTheme.typography.titleSmall)
                Text(if (state.locked && !state.showNotificationContent) "Content hidden" else notification.body,
                    style = MaterialTheme.typography.bodyMedium, maxLines = if (expanded) 12 else 2, overflow = TextOverflow.Ellipsis)
            }
            notification.progress?.let { LinearProgressIndicator(progress = { it.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) }
            if (expanded && notification.kind == NotificationKind.MESSAGE && !state.locked) {
                if (replying) {
                    OutlinedTextField(reply, { reply = it }, label = { Text("Reply") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    TextButton(onClick = { val text = reply.trim(); if (text.isNotEmpty()) { onReply(notification, text); reply = ""; replying = false } }) { Text("Send") }
                } else TextButton(onClick = { replying = true }) { Text("Reply") }
            }
            if (expanded && !notification.ongoing) Row {
                TextButton(onClick = { state.dismissNotification(notification.id) }) { Text("Dismiss") }
                if (!state.locked) TextButton(onClick = { state.snoozeNotification(notification.id) }) { Text("Snooze 1 min") }
            }
        }
    }
}

@Composable
private fun LockScreen(state: SystemUiState, onOpenApp: (String) -> Unit) {
    val hasNotifications = state.notifications.isNotEmpty()
    val clockSize by animateFloatAsState(if (hasNotifications) 72f else 148f, HuiMotionTokens.expressiveDefaultSpatial(animScale = LocalAnimScale.current))
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF152E49), Color(0xFF7891AA), Color(0xFF263D56))))
        .pointerInput(state) {
            var drag = 0f
            detectVerticalDragGestures(onDragStart = { drag = 0f }, onVerticalDrag = { change, amount -> change.consume(); drag += amount },
                onDragEnd = { if (drag < -64.dp.toPx()) state.requestUnlock() })
        }.padding(top = 64.dp, bottom = 28.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(state.dateText, color = Color.White, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(if (hasNotifications) 24.dp else 72.dp))
        Text(if (state.clockStyle == 0 && !hasNotifications) "${state.hourText}\n${state.minuteText}" else "${state.hourText}:${state.minuteText}", color = Color(0xFFDCE5FF),
            fontFamily = remember(hasNotifications, state.clockStyle) { HuiTypefaces.clockFamily(weight = if (hasNotifications) 450 else 600, width = if (state.clockStyle == 1) 80f else 100f) },
            fontSize = clockSize.sp, lineHeight = (clockSize * .95f).sp, textAlign = TextAlign.Center)
        Text("☀ 28°", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(28.dp))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.notifications.take(3).forEach { NotificationCard(it, state, onOpenApp) }
        }
        Spacer(Modifier.height(32.dp))
        IconButton(onClick = { state.requestUnlock() }, modifier = Modifier.size(64.dp).background(Color.White.copy(alpha = .12f), CircleShape)) {
            HuiSymbol("fingerprint", size = 40.dp, tint = Color.White)
        }
        Text("Swipe up to unlock", Modifier.padding(16.dp), color = Color.White, style = MaterialTheme.typography.bodyMedium)
        Text(if (state.charging) "Charging · ${state.batteryPercent}%" else "${state.batteryPercent}%", color = Color.White.copy(alpha = .8f), style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = { state.flashlight = !state.flashlight }) { HuiSymbol("flashlight_on", tint = Color.White) }
            IconButton(onClick = { state.requestUnlock() }) { HuiSymbol("photo_camera", tint = Color.White) }
        }
    }
}

@Composable
private fun CredentialScreen(state: SystemUiState) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(top = 64.dp, bottom = 32.dp).padding(horizontal = 36.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            HuiSymbol("lock", size = 32.dp, tint = MaterialTheme.colorScheme.primary)
            Text("Enter ${state.securityMode.name.lowercase()}", Modifier.padding(vertical = 20.dp), style = MaterialTheme.typography.headlineSmall)
            if (state.securityMode == SecurityMode.PATTERN) {
                PatternGrid(state)
                TextButton(onClick = { state.credentialInput = "" }) { Text("Clear pattern") }
            } else {
                OutlinedTextField(state.credentialInput, { state.credentialInput = it.take(64) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), label = { Text(if (state.securityMode == SecurityMode.PIN) "PIN" else "Password") })
                if (state.securityMode == SecurityMode.PIN) {
                    Spacer(Modifier.height(24.dp))
                    listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "✓")).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { digit -> FilledTonalButton(onClick = {
                                when (digit) { "⌫" -> state.credentialInput = state.credentialInput.dropLast(1); "✓" -> state.submitCredential(); else -> state.credentialInput += digit }
                            }, modifier = Modifier.size(72.dp), contentPadding = PaddingValues(0.dp), shape = CircleShape) { Text(digit, fontSize = 28.sp) } }
                        }
                    }
                }
            }
            state.credentialError?.let { Text(it, Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
            if (state.securityMode != SecurityMode.PIN) Button(onClick = { state.submitCredential() }) { Text("Unlock") }
            TextButton(onClick = { state.credentialInput = ""; state.back() }) { Text("Cancel") }
        }
    }
}

@Composable
private fun PatternGrid(state: SystemUiState) {
    val active = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.outline
    fun center(point: Int, width: Float, height: Float) =
        Offset(((point - 1) % 3 + .5f) * width / 3, ((point - 1) / 3 + .5f) * height / 3)
    Canvas(Modifier.widthIn(max = 252.dp).fillMaxWidth().aspectRatio(1f)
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
                    (1..9).firstOrNull { (center(it, size.width.toFloat(), size.height.toFloat()) - position).getDistance() <= radius }
                        ?.let(state::addPatternPoint)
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
                        (change.position - down.position).getDistance() < 8.dp.toPx()) {
                        val point = state.credentialInput.toInt()
                        state.credentialInput = priorPattern
                        state.addPatternPoint(point)
                    }
                    change.consume()
                } while (change.pressed)
            }
        }) {
        val points = state.credentialInput.split('-').mapNotNull(String::toIntOrNull)
        points.zipWithNext().forEach { (from, to) ->
            drawLine(active, center(from, size.width, size.height), center(to, size.width, size.height), 3.dp.toPx())
        }
        for (point in 1..9) {
            val selected = point in points
            drawCircle(if (selected) active else inactive, if (selected) 9.dp.toPx() else 5.dp.toPx(),
                center(point, size.width, size.height))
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
private fun TileDetail(state: SystemUiState, id: String) {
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
