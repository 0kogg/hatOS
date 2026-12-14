@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import com.hui.api.HuiAppSpec
import com.hui.state.BootMode
import com.hui.state.HuiOsState
import com.hui.state.OsSurface
import com.hui.theme.ColdStartFontManager
import com.hui.theme.HuiExpressiveTheme
import com.hui.theme.LocalHuiAnimScale
import com.hui.theme.MaterialSymbol
import com.hui.theme.huiSpringSpec
import com.hui.theme.huiTweenSpec
import com.hui.ui.apps.AndroidEasterEggScreen
import com.hui.ui.apps.BrowserApp
import com.hui.ui.apps.CalculatorApp
import com.hui.ui.apps.ClockApp
import com.hui.ui.apps.DialerApp
import com.hui.ui.apps.FilesApp
import com.hui.ui.apps.MessagesApp
import com.hui.ui.apps.NetMonsterApp
import com.hui.ui.apps.NotesApp
import com.hui.ui.apps.PhotosApp
import com.hui.ui.apps.PixelCameraApp
import com.hui.ui.apps.RecorderApp
import com.hui.ui.apps.RootManagerApp
import com.hui.ui.apps.SettingsApp
import com.hui.ui.apps.SpeedtestApp
import com.hui.ui.apps.TerminalApp
import com.hui.ui.chrome.AndroidNavBar
import com.hui.ui.chrome.AndroidStatusBar
import com.hui.ui.chrome.BootloaderFastbootScreen
import com.hui.ui.chrome.CallHeroOverlay
import com.hui.ui.chrome.HeadsUpNotificationBanner
import com.hui.ui.chrome.HuiAppDrawer
import com.hui.ui.chrome.HuiLauncherHome
import com.hui.ui.chrome.HuiLockScreen
import com.hui.ui.chrome.HuiWallpaperBackdrop
import com.hui.ui.chrome.PowerMenuOverlay
import com.hui.ui.chrome.QuickSettingsShade
import com.hui.ui.chrome.RecentsOverlay
import com.hui.ui.chrome.RecoveryScreen
import com.hui.ui.chrome.SuperuserModal
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

fun registerDefaultApps(state: HuiOsState) {
    state.registerApp(HuiAppSpec("dialer", "Phone", "call", 0xFF1A73E8, inDock = true) { DialerApp(state) })
    state.registerApp(HuiAppSpec("messages", "Messages", "chat", 0xFF00897B, badgeCount = state.smsThreads.count { it.unread }, inDock = true) { MessagesApp(state) })
    state.registerApp(HuiAppSpec("browser", "Chrome", "public", 0xFF1A73E8, inDock = true) { BrowserApp(state) })
    state.registerApp(HuiAppSpec("camera", "Pixel Cam", "photo_camera", 0xFF374151, inDock = true) { PixelCameraApp(state) })

    state.registerApp(HuiAppSpec("settings", "Settings", "settings", 0xFF5F6368, pageIndex = 0) { SettingsApp(state) })
    state.registerApp(HuiAppSpec("clock", "Clock", "schedule", 0xFF4F46E5, pageIndex = 0) { ClockApp(state) })
    state.registerApp(HuiAppSpec("calculator", "Calculator", "calculate", 0xFF0284C7, pageIndex = 0) { CalculatorApp(state) })
    state.registerApp(HuiAppSpec("files", "Files", "folder", 0xFFD97706, pageIndex = 0) { FilesApp(state) })
    state.registerApp(HuiAppSpec("photos", "Photos", "photo_library", 0xFF1A73E8, pageIndex = 0) { PhotosApp(state) })
    state.registerApp(HuiAppSpec("recorder", "Recorder", "graphic_eq", 0xFFEA580C, pageIndex = 0) { RecorderApp(state) })
    state.registerApp(HuiAppSpec("notes", "Notes", "sticky_note_2", 0xFFD97706, pageIndex = 0) { NotesApp(state) })
    state.registerApp(HuiAppSpec("netmonster", "NetMonster", "cell_tower", 0xFF059669, pageIndex = 0) { NetMonsterApp(state) })

    state.registerApp(HuiAppSpec("speedtest", "Speedtest", "speed", 0xFF7C3AED, pageIndex = 1) { SpeedtestApp(state) })
    state.registerApp(HuiAppSpec("root", "HelloSU", "admin_panel_settings", 0xFF0F766E, pageIndex = 1) { RootManagerApp(state) })
    state.registerApp(HuiAppSpec("terminal", "Terminal", "terminal", 0xFF18181B, pageIndex = 1) { TerminalApp(state) })
}

@Composable
fun HuiPhoneScreen(
    state: HuiOsState,
    modifier: Modifier = Modifier,
) {
    remember(state) {
        registerDefaultApps(state)
        true
    }

    LaunchedEffect(state.snackbarMessage) {
        if (state.snackbarMessage != null) {
            delay(2800)
            state.clearSnackbar()
        }
    }

    HuiExpressiveTheme(
        seedColor = state.effectiveSeedColor(),
        darkTheme = state.darkTheme,
        motionFlavor = state.motionFlavor,
        animationScale = state.animationScale,
    ) {
        val cs = MaterialTheme.colorScheme
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(cs.surfaceContainer),
        ) {
            if (!state.screenAwake) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .clickable { state.screenAwake = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Tap or press Power to wake", style = MaterialTheme.typography.bodySmall, color = Color(0xFF71717A))
                }
            } else {
                when (state.bootMode) {
                    BootMode.BOOTLOADER -> BootloaderFastbootScreen(state)
                    BootMode.RECOVERY -> RecoveryScreen(state)
                    BootMode.NORMAL -> NormalOsViewport(state)
                }
            }

            // Developer Options: Visual "Show layout bounds" wireframe overlay
            if (state.showLayoutBounds && state.devOptionsUnlocked && state.devOptionsEnabled) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Color(0x55EF4444)
                    val s = 32.dp.toPx()
                    var x = 0f
                    while (x < size.width) {
                        drawLine(c, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.6f)
                        x += s
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(c, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.6f)
                        y += s
                    }
                }
            }

            // In-product corner prototype warning (bottom-right beside gesture pill)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xCC18181B),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 5.dp, end = 12.dp)
                    .border(0.8.dp, Color(0x99F59E0B), RoundedCornerShape(999.dp)),
            ) {
                Text(
                    text = "HUI PROTOTYPE",
                    fontFamily = ColdStartFontManager.monoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 6.8.sp,
                    color = Color(0xFFFCD34D),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            // Camera punch-hole
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .size(12.dp)
                    .background(Color.Black, CircleShape),
            )
        }
    }
}

@Composable
private fun NormalOsViewport(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val animScale = LocalHuiAnimScale.current
    val dimAlpha = (1f - state.brightness).coerceIn(0f, 0.7f) * 0.65f
    val backShrink = (state.edgeBackProgress * 0.05f).coerceIn(0f, 0.06f)
    val homeShrink = (state.homeGestureProgress * 0.14f).coerceIn(0f, 0.16f)
    val activeScale = (1f - maxOf(backShrink, homeShrink)).coerceIn(0.82f, 1f)

    val shadeFracTarget = if (state.shadeExpanded) state.shadeDragProgress.coerceIn(0.15f, 1f) else state.shadeDragProgress.coerceIn(0f, 1f)
    val animatedShadeFrac by animateFloatAsState(
        targetValue = shadeFracTarget,
        animationSpec = huiSpringSpec(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow, animScale),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(state.navMode, state.surface, state.shadeExpanded, state.easterEggOpen) {
                val topZonePx = 54.dp.toPx()
                val bottomZonePx = 46.dp.toPx()
                val edgeZonePx = 30.dp.toPx()
                val homeThreshPx = 28.dp.toPx()
                val recentsThreshPx = 88.dp.toPx()
                val backThreshPx = 46.dp.toPx()
                val shadePullSpanPx = 220.dp.toPx()

                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent(PointerEventPass.Initial)
                        val first = down.changes.firstOrNull { it.pressed && !it.previousPressed } ?: continue
                        val startPos = first.position
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()

                        val isTopShadeDrag = startPos.y <= topZonePx && !state.shadeExpanded
                        val isBottomNavDrag = startPos.y >= h - bottomZonePx && state.surface != OsSurface.LOCK
                        val isLeftEdgeDrag = startPos.x <= edgeZonePx && startPos.y > topZonePx && startPos.y < h - bottomZonePx
                        val isRightEdgeDrag = startPos.x >= w - edgeZonePx && startPos.y > topZonePx && startPos.y < h - bottomZonePx

                        if (!isTopShadeDrag && !isBottomNavDrag && !isLeftEdgeDrag && !isRightEdgeDrag) continue

                        var totalDx = 0f
                        var totalDy = 0f
                        var lockedEdge = false
                        var lockedBottom = false
                        var lockedTopShade = false

                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == first.id } ?: ev.changes.firstOrNull() ?: break
                            val delta = ch.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y

                            if (!ch.pressed) {
                                when {
                                    isTopShadeDrag && totalDy > 24.dp.toPx() -> state.openShade()
                                    isTopShadeDrag -> state.closeShade()
                                    lockedBottom -> when {
                                        totalDy < -recentsThreshPx -> state.recentsOpen = true
                                        totalDy < -homeThreshPx -> state.goHome()
                                        abs(totalDx) > 42.dp.toPx() -> state.switchRecentByDelta(if (totalDx < 0) 1 else -1)
                                    }
                                    lockedEdge -> {
                                        if (state.edgeBackProgress >= 0.75f) state.navigateBack() else state.edgeBackProgress = 0f
                                    }
                                }
                                state.edgeBackProgress = 0f
                                state.homeGestureProgress = 0f
                                state.horizontalScrubDeltaPx = 0f
                                break
                            }

                            if (isTopShadeDrag && (lockedTopShade || totalDy > 10.dp.toPx())) {
                                lockedTopShade = true
                                ch.consume()
                                state.shadeDragProgress = (totalDy / shadePullSpanPx).coerceIn(0f, 1f)
                            }

                            if (isBottomNavDrag && (lockedBottom || abs(totalDy) > 10f || abs(totalDx) > 12f)) {
                                lockedBottom = true
                                ch.consume()
                                if (totalDy < 0f) {
                                    state.homeGestureProgress = (-totalDy / recentsThreshPx).coerceIn(0f, 1.1f)
                                }
                                if (abs(totalDx) > abs(totalDy)) {
                                    state.horizontalScrubDeltaPx = totalDx
                                }
                            }

                            if ((isLeftEdgeDrag || isRightEdgeDrag) && !lockedEdge && abs(totalDx) > 10f && abs(totalDx) > abs(totalDy) * 1.15f) {
                                val inward = if (isLeftEdgeDrag) totalDx else -totalDx
                                if (inward > 8f) {
                                    lockedEdge = true
                                    state.edgeBackFromLeft = isLeftEdgeDrag
                                }
                            }
                            if (lockedEdge) {
                                ch.consume()
                                val inward = if (isLeftEdgeDrag) totalDx else -totalDx
                                state.edgeBackProgress = (inward / backThreshPx).coerceIn(0f, 1.1f)
                            }
                        }
                    }
                }
            },
    ) {
        if (state.surface == OsSurface.LOCK || state.surface == OsSurface.HOME || state.homeGestureProgress > 0.02f) {
            HuiWallpaperBackdrop(state)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            AndroidStatusBar(
                state = state,
                foreground = cs.onSurface,
                onExpandShade = { state.openShade() },
            )

            // Continuous Predictive Back & Home Lift/Corner Physics
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = activeScale
                        scaleY = activeScale
                        translationY = -(state.homeGestureProgress * 36.dp.toPx())
                        translationX = (state.horizontalScrubDeltaPx * 0.25f).coerceIn(-64f, 64f)
                    }
                    .clip(RoundedCornerShape(maxOf(state.edgeBackProgress * 22f, state.homeGestureProgress * 28f).dp))
                    .clipToBounds(),
            ) {
                val fadeSpec = huiTweenSpec<Float>(180, animScale)
                val spatial = huiSpringSpec<Float>(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow, animScale)
                AnimatedContent(
                    targetState = state.surface to state.activeAppId,
                    transitionSpec = {
                        val openingApp = targetState.first == OsSurface.APP && initialState.first != OsSurface.APP
                        if (openingApp) {
                            (scaleIn(spatial, initialScale = 0.90f) + fadeIn(fadeSpec)) togetherWith fadeOut(fadeSpec)
                        } else {
                            fadeIn(fadeSpec) togetherWith (scaleOut(spatial, targetScale = 0.94f) + fadeOut(fadeSpec))
                        }
                    },
                ) { (surf, appId) ->
                    when (surf) {
                        OsSurface.LOCK -> HuiLockScreen(state)
                        OsSurface.HOME -> HuiLauncherHome(state)
                        OsSurface.DRAWER -> HuiAppDrawer(state)
                        OsSurface.APP -> {
                            val app = state.appSpec(appId)
                            if (app != null) app.screen() else SettingsApp(state)
                        }
                    }
                }
            }

            if (state.surface != OsSurface.LOCK) {
                AndroidNavBar(state = state, foreground = cs.onSurface)
            }
        }

        // Predictive Left & Right Edge-Back Gesture Strips
        if (state.surface != OsSurface.LOCK && state.surface != OsSurface.HOME) {
            EdgeBackStrip(fromLeft = true, state = state, modifier = Modifier.align(Alignment.CenterStart))
            EdgeBackStrip(fromLeft = false, state = state, modifier = Modifier.align(Alignment.CenterEnd))
        }

        if (state.edgeBackProgress > 0.05f) {
            val offsetPx = ((state.edgeBackProgress * 36f).roundToInt()) * (if (state.edgeBackFromLeft) 1 else -1)
            Surface(
                shape = CircleShape,
                color = if (state.edgeBackProgress >= 0.75f) cs.primary else cs.surfaceContainerHighest,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(if (state.edgeBackFromLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .offset { IntOffset(offsetPx, 0) }
                    .size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MaterialSymbol(
                        name = if (state.edgeBackFromLeft) "arrow_back" else "chevron_right",
                        size = 20.dp,
                        tint = if (state.edgeBackProgress >= 0.75f) cs.onPrimary else cs.onSurface,
                    )
                }
            }
        }

        // Continuous-pull Quick Settings Shade + Scrim
        if (animatedShadeFrac > 0.01f || state.shadeExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (animatedShadeFrac * 0.48f).coerceIn(0f, 0.55f))),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = -(1f - animatedShadeFrac) * size.height
                        alpha = (animatedShadeFrac * 1.4f).coerceIn(0f, 1f)
                    },
            ) {
                QuickSettingsShade(state = state, onClose = { state.closeShade() })
            }
        }

        // Floating Heads-Up Notification (HUN) Banner
        val hun = state.headsUpNotification
        AnimatedVisibility(
            visible = hun != null && !state.shadeExpanded,
            enter = slideInVertically(huiTweenSpec(220, animScale)) { -it } + fadeIn(),
            exit = slideOutVertically(huiTweenSpec(180, animScale)) { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            if (hun != null) {
                HeadsUpNotificationBanner(state = state, notif = hun)
            }
        }

        // Recents Overview
        AnimatedVisibility(
            visible = state.recentsOpen,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            RecentsOverlay(state)
        }

        // Power Menu Overlay
        AnimatedVisibility(
            visible = state.powerMenuOpen,
            enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec(), initialScale = 0.94f) + fadeIn(),
            exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.94f) + fadeOut(),
        ) {
            PowerMenuOverlay(state)
        }

        // Android 16 Space Easter Egg Overlay
        AnimatedVisibility(
            visible = state.easterEggOpen,
            enter = scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.88f) + fadeIn(),
            exit = fadeOut(),
        ) {
            AndroidEasterEggScreen(state)
        }

        // Call Overlay
        AnimatedVisibility(
            visible = state.activeCall != null,
            enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 3 } + fadeIn(),
            exit = slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 3 } + fadeOut(),
        ) {
            CallHeroOverlay(state)
        }

        state.rootPrompt?.let { prompt ->
            SuperuserModal(prompt)
        }

        // M3 Snackbar / System Toast
        val msg = state.snackbarMessage
        if (msg != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.inverseSurface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 34.dp)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.inverseOnSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (dimAlpha > 0.01f) {
            Box(modifier = Modifier.fillMaxSize().alpha(dimAlpha).background(Color.Black))
        }
    }
}

@Composable
private fun EdgeBackStrip(
    fromLeft: Boolean,
    state: HuiOsState,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(18.dp)
            .fillMaxHeight(0.75f)
            .pointerInput(fromLeft) {
                var dx = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        dx = 0f
                        state.edgeBackFromLeft = fromLeft
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dx += dragAmount
                        val inward = if (fromLeft) dx else -dx
                        state.edgeBackProgress = (inward / 48f).coerceIn(0f, 1.1f)
                    },
                    onDragEnd = {
                        if (state.edgeBackProgress >= 0.75f) {
                            state.navigateBack()
                        } else {
                            state.edgeBackProgress = 0f
                        }
                    },
                    onDragCancel = { state.edgeBackProgress = 0f },
                )
            },
    )
}
