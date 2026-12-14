@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.ui.chrome

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.api.RadioTech
import com.hui.state.HuiOsState
import com.hui.state.OsNotification
import com.hui.state.SoundMode
import com.hui.theme.ColdStartFontManager
import com.hui.theme.LocalHuiAnimScale
import com.hui.theme.MaterialSymbol
import com.hui.theme.huiSpringSpec
import com.hui.theme.huiTweenSpec
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 1:1 AOSP SystemUI Compose Quick Settings & Notifications port:
 * - PlatformSlider.kt: 64dp height, 32dp->8dp dragging corner radius, live % inside start icon box, 4dp end dot
 * - InfiniteTile / CommonTile.kt: 72dp height, 6dp arrangement padding, dual-target 56dp toggle box (50dp->16dp)
 *   on surfaceVariant vs single-target 24dp active fill + toggle squish bounce
 * - PaginatedGridLayout.kt & PagerDots.kt: 48dp footer bar with build label, 6dp->14dp dots, EditMode button
 * - EditTile.kt: CurrentTilesGrid bordered outline with reorder & remove + AvailableTileGrid add catalog
 * - ExpandableNotificationRow (28dp outer / 4dp inner) + Inline Reply field + Heads-Up Notification banner
 * - FooterActions.kt: HUI16 carrier pill + Edit/Settings/Power buttons
 */
@Composable
fun QuickSettingsShade(
    state: HuiOsState,
    onClose: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom
    val animScale = LocalHuiAnimScale.current

    val catalog = buildQsCatalog(state)
    val activeTiles = state.activeQsTileIds.mapNotNull { catalog[it] } + state.customTiles().map {
        ShadeTileModel(
            id = "custom_${it.id}",
            title = it.label,
            subtitle = it.subtitleProvider(),
            icon = it.iconName,
            active = it.isActive(),
            isDualTarget = it.hasChevron,
            onClick = it.onToggle,
        )
    }
    val availableExtras = catalog.values.filter { it.id !in state.activeQsTileIds }

    val tilePages = activeTiles.chunked(6).ifEmpty { listOf(emptyList()) }
    val qsPagerState = rememberPagerState(pageCount = { tilePages.size.coerceAtLeast(1) })

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(state.qsEditMode) {
                var totalDy = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDy = 0f },
                    onVerticalDrag = { _, dy ->
                        totalDy += dy
                        if (!state.qsEditMode && totalDy < 0f) {
                            state.shadeDragProgress = (1f + totalDy / 220f).coerceIn(0.15f, 1f)
                        }
                    },
                    onDragEnd = {
                        if (!state.qsEditMode && totalDy < -56f) {
                            onClose()
                        } else {
                            state.shadeDragProgress = 1f
                        }
                    },
                    onDragCancel = { state.shadeDragProgress = 1f },
                )
            },
        color = cs.surfaceContainer,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state.qsEditMode,
                transitionSpec = {
                    fadeIn(huiTweenSpec(220, animScale)) togetherWith fadeOut(huiTweenSpec(180, animScale))
                },
                modifier = Modifier.weight(1f),
            ) { editing ->
                if (editing) {
                    QsEditModeContent(
                        state = state,
                        activeTiles = activeTiles.filter { !it.id.startsWith("custom_") },
                        availableTiles = availableExtras,
                        onDone = { state.qsEditMode = false },
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(top = 34.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // ExpandedShadeHeader: time/date + carrier/signal cluster
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "11:18 · Mon, Dec 14",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = telecom.effectiveStatusLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            StatusBarTrailingIcons(state = state, telecom = telecom, foreground = cs.onSurface)
                        }

                        // AOSP PlatformSlider (64dp height, 8dp dragging radius, live %, 4dp end dot)
                        AospPlatformBrightnessSlider(
                            value = state.brightness,
                            onChange = { state.brightness = it.coerceIn(0.15f, 1.0f) },
                        )

                        // Paged AOSP InfiniteTile 2-column grid (TileHeight = 72dp, arrangement = 6dp)
                        HorizontalPager(
                            state = qsPagerState,
                            pageSpacing = 16.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) { pageIdx ->
                            val pageTiles = tilePages[pageIdx]
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                pageTiles.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        pair.forEach { tile ->
                                            AospInfiniteTile(tile = tile, modifier = Modifier.weight(1f))
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // AOSP PaginatedGridLayout FooterBar (FooterHeight = 48dp): BuildNumber + PagerDots + Edit button
                        Row(
                            modifier = Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "HUI16.PROTO",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = ColdStartFontManager.monoFamily),
                                color = cs.onSurfaceVariant.copy(alpha = 0.78f),
                                modifier = Modifier.clickable {
                                    state.openApp("settings")
                                    state.settingsSubPage = "about"
                                },
                            )
                            AospPagerDots(
                                pageCount = tilePages.size,
                                currentPage = qsPagerState.currentPage,
                            )
                            Surface(
                                onClick = { state.qsEditMode = true },
                                shape = CircleShape,
                                color = cs.surfaceBright,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MaterialSymbol("edit", size = 16.dp, tint = cs.onSurface)
                                }
                            }
                        }

                        // AOSP MediaControlView card
                        QsMediaPlayerCard(state)

                        // Notifications stack header
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (state.dndEnabled) "Notifications · DND on" else "Notifications",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = { state.triggerIncomingSms() },
                                    shape = RoundedCornerShape(999.dp),
                                    color = cs.surfaceBright,
                                ) {
                                    Text(
                                        text = "+ Sample SMS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                                if (state.notifications.isNotEmpty()) {
                                    Surface(
                                        onClick = { state.notifications.clear() },
                                        shape = RoundedCornerShape(999.dp),
                                        color = cs.surfaceContainerHighest,
                                    ) {
                                        Text(
                                            text = "Clear all",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cs.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (state.notifications.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = cs.surfaceBright,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "No notifications",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        } else {
                            // AOSP notification_corner_radius = 28dp outer, notification_corner_radius_small = 4dp inner
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                state.notifications.forEachIndexed { idx, notif ->
                                    val topR = if (idx == 0) 28.dp else 4.dp
                                    val botR = if (idx == state.notifications.lastIndex) 28.dp else 4.dp
                                    AospExpandableNotificationCard(
                                        notif = notif,
                                        shape = RoundedCornerShape(topR, topR, botR, botR),
                                        onOpen = { state.openApp(notif.appId) },
                                        onInlineReply = { text -> state.sendInlineReply(notif, text) },
                                        onDismiss = { state.notifications.removeAll { it.id == notif.id } },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Ported AOSP FooterActions.kt bottom bar
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        onClick = { state.openApp("settings"); state.settingsSubPage = "about" },
                        shape = RoundedCornerShape(999.dp),
                        color = cs.surfaceBright,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MaterialSymbol("verified_user", filled = true, size = 15.dp, tint = cs.primary)
                            Text(
                                text = "HUI16 · ${telecom.carrier}",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FooterCircleButton(if (state.qsEditMode) "check" else "edit") {
                            state.qsEditMode = !state.qsEditMode
                        }
                        FooterCircleButton("settings") {
                            state.openApp("settings")
                        }
                        FooterCircleButton("power_settings_new", highlight = true) {
                            state.powerMenuOpen = true
                        }
                    }
                }
            }
        }
    }
}

private data class ShadeTileModel(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val active: Boolean,
    val isDualTarget: Boolean,
    val onClick: () -> Unit,
    val onDetail: (() -> Unit)? = null,
)

private fun buildQsCatalog(state: HuiOsState): Map<String, ShadeTileModel> {
    val telecom = state.telecom
    return linkedMapOf(
        "internet" to ShadeTileModel(
            id = "internet",
            title = "Internet",
            subtitle = if (telecom.wifiConnected && !telecom.airplaneMode) telecom.wifiSsid else if (telecom.airplaneMode) "Off" else telecom.carrier,
            icon = "wifi",
            active = telecom.wifiConnected && !telecom.airplaneMode,
            isDualTarget = true,
            onClick = { state.setWifi(!telecom.wifiConnected) },
            onDetail = { state.openApp("settings"); state.settingsSubPage = "internet" },
        ),
        "bluetooth" to ShadeTileModel(
            id = "bluetooth",
            title = "Bluetooth",
            subtitle = if (telecom.bluetoothOn) telecom.bluetoothDevice else "Off",
            icon = "bluetooth",
            active = telecom.bluetoothOn,
            isDualTarget = true,
            onClick = { state.setBluetooth(!telecom.bluetoothOn) },
            onDetail = { state.openApp("settings"); state.settingsSubPage = "connected" },
        ),
        "mobile_data" to ShadeTileModel(
            id = "mobile_data",
            title = "Mobile data",
            subtitle = when {
                telecom.airplaneMode -> "Airplane"
                telecom.tech == RadioTech.NONE -> "No service"
                telecom.mobileDataEnabled -> "${telecom.tech.shortBadge} · ${telecom.carrier}"
                else -> "Paused"
            },
            icon = "signal_cellular_alt",
            active = telecom.mobileDataEnabled && telecom.hasVoiceService,
            isDualTarget = false,
            onClick = { state.setMobileData(!telecom.mobileDataEnabled) },
        ),
        "sound" to ShadeTileModel(
            id = "sound",
            title = "Sound",
            subtitle = state.soundMode.label,
            icon = state.soundMode.iconName,
            active = state.soundMode == SoundMode.RING,
            isDualTarget = false,
            onClick = {
                state.soundMode = when (state.soundMode) {
                    SoundMode.RING -> SoundMode.VIBRATE
                    SoundMode.VIBRATE -> SoundMode.SILENT
                    SoundMode.SILENT -> SoundMode.RING
                }
            },
        ),
        "torch" to ShadeTileModel(
            id = "torch",
            title = "Flashlight",
            subtitle = if (state.torchOn) "On" else "Off",
            icon = "flashlight_on",
            active = state.torchOn,
            isDualTarget = false,
            onClick = { state.torchOn = !state.torchOn },
        ),
        "airplane" to ShadeTileModel(
            id = "airplane",
            title = "Airplane mode",
            subtitle = if (telecom.airplaneMode) "On" else "Off",
            icon = "flight",
            active = telecom.airplaneMode,
            isDualTarget = false,
            onClick = { state.setAirplaneMode(!telecom.airplaneMode) },
        ),
        "battery_saver" to ShadeTileModel(
            id = "battery_saver",
            title = "Battery Saver",
            subtitle = if (state.batterySaver) "On · ${state.batteryPct}%" else "${state.batteryPct}%",
            icon = "battery_saver",
            active = state.batterySaver,
            isDualTarget = true,
            onClick = { state.batterySaver = !state.batterySaver },
            onDetail = { state.openApp("settings"); state.settingsSubPage = "battery" },
        ),
        "hotspot" to ShadeTileModel(
            id = "hotspot",
            title = "Hotspot",
            subtitle = if (state.hotspotOn) "Sharing 5G" else "Off",
            icon = "wifi_tethering",
            active = state.hotspotOn,
            isDualTarget = true,
            onClick = { state.hotspotOn = !state.hotspotOn },
            onDetail = { state.openApp("settings"); state.settingsSubPage = "network" },
        ),
        "dnd" to ShadeTileModel(
            id = "dnd",
            title = "Modes",
            subtitle = if (state.dndEnabled) "Do Not Disturb" else "Off",
            icon = "do_not_disturb_on",
            active = state.dndEnabled,
            isDualTarget = true,
            onClick = { state.dndEnabled = !state.dndEnabled },
            onDetail = { state.openApp("settings"); state.settingsSubPage = "notifications" },
        ),
        "location" to ShadeTileModel(
            id = "location",
            title = "Location",
            subtitle = if (state.locationEnabled) "On" else "Off",
            icon = "location_on",
            active = state.locationEnabled,
            isDualTarget = false,
            onClick = { state.locationEnabled = !state.locationEnabled },
        ),
        "dark_mode" to ShadeTileModel(
            id = "dark_mode",
            title = "Dark theme",
            subtitle = if (state.darkTheme) "On" else "Off",
            icon = "dark_mode",
            active = state.darkTheme,
            isDualTarget = false,
            onClick = { state.darkTheme = !state.darkTheme },
        ),
        "root" to ShadeTileModel(
            id = "root",
            title = "HelloSU",
            subtitle = if (state.rootEnabled) if (state.rootSafeMode) "Safe mode" else "Root (#)" else "Locked",
            icon = "admin_panel_settings",
            active = state.rootEnabled && !state.rootSafeMode,
            isDualTarget = true,
            onClick = { state.openApp("root") },
            onDetail = { state.openApp("root") },
        ),
        "night_light" to ShadeTileModel(
            id = "night_light",
            title = "Night Light",
            subtitle = if (state.nightLightEnabled) "Warm tint on" else "Off",
            icon = "nightlight",
            active = state.nightLightEnabled,
            isDualTarget = false,
            onClick = { state.nightLightEnabled = !state.nightLightEnabled },
        ),
        "auto_rotate" to ShadeTileModel(
            id = "auto_rotate",
            title = "Auto-rotate",
            subtitle = if (state.autoRotateEnabled) "On" else "Portrait",
            icon = "screen_rotation",
            active = state.autoRotateEnabled,
            isDualTarget = false,
            onClick = { state.autoRotateEnabled = !state.autoRotateEnabled },
        ),
        "nfc" to ShadeTileModel(
            id = "nfc",
            title = "NFC",
            subtitle = if (state.nfcEnabled) "Ready" else "Off",
            icon = "contactless",
            active = state.nfcEnabled,
            isDualTarget = false,
            onClick = { state.nfcEnabled = !state.nfcEnabled },
        ),
        "battery_share" to ShadeTileModel(
            id = "battery_share",
            title = "Battery Share",
            subtitle = if (state.batteryShareEnabled) "Sharing" else "Off",
            icon = "battery_charging_full",
            active = state.batteryShareEnabled,
            isDualTarget = false,
            onClick = { state.batteryShareEnabled = !state.batteryShareEnabled },
        ),
        "nearby_share" to ShadeTileModel(
            id = "nearby_share",
            title = "Quick Share",
            subtitle = if (state.nearbyShareEnabled) "Visible" else "Contacts",
            icon = "share",
            active = state.nearbyShareEnabled,
            isDualTarget = false,
            onClick = { state.nearbyShareEnabled = !state.nearbyShareEnabled },
        ),
        "screen_record" to ShadeTileModel(
            id = "screen_record",
            title = "Screen record",
            subtitle = if (state.screenRecordActive) "Recording" else "Start",
            icon = "screen_record",
            active = state.screenRecordActive,
            isDualTarget = false,
            onClick = { state.screenRecordActive = !state.screenRecordActive },
        ),
    )
}

/**
 * Exact port of AOSP InfiniteTile / CommonTile.kt:
 * - TileHeight = 72.dp, ToggleTargetSize = 56.dp, LargeTileIconSize = 28.dp
 * - Dual-target: surfaceVariant card (50dp->24dp) + nested 56dp toggle box (50dp->16dp, primary on / surfaceContainerHighest off)
 * - Single-target: primary card (24dp) when active, surfaceVariant (50dp) when inactive
 * - Bounce/squish scale spring on toggle
 */
@Composable
private fun AospInfiniteTile(
    tile: ShadeTileModel,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val animScale = LocalHuiAnimScale.current
    var squishTrigger by remember { mutableStateOf(false) }

    LaunchedEffect(squishTrigger) {
        if (squishTrigger) {
            delay(110)
            squishTrigger = false
        }
    }

    val scaleBounce by animateFloatAsState(
        targetValue = if (squishTrigger) 0.94f else 1f,
        animationSpec = huiSpringSpec(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium, animScale),
    )

    val outerCorner by animateDpAsState(
        targetValue = if (tile.active) 24.dp else 50.dp,
        animationSpec = huiSpringSpec(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow, animScale),
    )
    val toggleCorner by animateDpAsState(
        targetValue = if (tile.active) 16.dp else 50.dp,
        animationSpec = huiSpringSpec(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow, animScale),
    )

    val cardBg by animateColorAsState(
        targetValue = when {
            tile.isDualTarget -> cs.surfaceVariant
            tile.active -> cs.primary
            else -> cs.surfaceVariant
        },
        animationSpec = huiTweenSpec(180, animScale),
    )
    val labelFg by animateColorAsState(
        targetValue = when {
            tile.isDualTarget -> cs.onSurfaceVariant
            tile.active -> cs.onPrimary
            else -> cs.onSurfaceVariant
        },
        animationSpec = huiTweenSpec(180, animScale),
    )

    Surface(
        onClick = {
            squishTrigger = true
            if (tile.isDualTarget && tile.onDetail != null) tile.onDetail.invoke() else tile.onClick()
        },
        shape = RoundedCornerShape(outerCorner),
        color = cardBg,
        modifier = modifier
            .height(72.dp)
            .graphicsLayer {
                scaleX = scaleBounce
                scaleY = scaleBounce
            },
    ) {
        if (tile.isDualTarget) {
            val toggleBg by animateColorAsState(
                targetValue = if (tile.active) cs.primary else cs.surfaceContainerHighest,
                animationSpec = huiTweenSpec(180, animScale),
            )
            val iconTint by animateColorAsState(
                targetValue = if (tile.active) cs.onPrimary else cs.onSurfaceVariant,
                animationSpec = huiTweenSpec(180, animScale),
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 8.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = {
                        squishTrigger = true
                        tile.onClick()
                    },
                    shape = RoundedCornerShape(toggleCorner),
                    color = toggleBg,
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol(tile.icon, filled = tile.active, size = 26.dp, tint = iconTint)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tile.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tile.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = labelFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MaterialSymbol(tile.icon, filled = tile.active, size = 26.dp, tint = labelFg)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tile.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (tile.active) cs.onPrimary else cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tile.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = labelFg.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Port of AOSP PagerDots.kt (6dp dot, 4dp gap, morphing 14dp active capsule).
 */
@Composable
private fun AospPagerDots(
    pageCount: Int,
    currentPage: Int,
) {
    if (pageCount <= 1) return
    val cs = MaterialTheme.colorScheme
    val animScale = LocalHuiAnimScale.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { idx ->
            val active = currentPage == idx
            val w by animateDpAsState(
                targetValue = if (active) 14.dp else 6.dp,
                animationSpec = huiSpringSpec(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium, animScale),
            )
            Box(
                modifier = Modifier
                    .width(w)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (active) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.35f)),
            )
        }
    }
}

/**
 * Port of AOSP EditTile.kt (CurrentTilesGrid bordered frame + reorder/remove + AvailableTileGrid).
 */
@Composable
private fun QsEditModeContent(
    state: HuiOsState,
    activeTiles: List<ShadeTileModel>,
    availableTiles: List<ShadeTileModel>,
    onDone: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 34.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(onClick = onDone, shape = CircleShape, color = cs.surfaceBright, modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) { MaterialSymbol("arrow_back", size = 18.dp) }
                }
                Text("Edit tiles", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { state.resetQsTiles() }) { Text("Reset") }
                Surface(onClick = onDone, shape = RoundedCornerShape(999.dp), color = cs.primary) {
                    Text(
                        "Done",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }

        Text(
            text = "Current tiles · tap arrows to reorder or × to remove",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )

        // Bordered CurrentTilesGrid container from EditTile.kt (RoundedCornerShape(28dp), onBackground @ 50%)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, cs.onBackground.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            activeTiles.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pair.forEach { tile ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceBright,
                            modifier = Modifier.weight(1f).height(76.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    MaterialSymbol(tile.icon, filled = tile.active, size = 16.dp, tint = cs.primary)
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            onClick = { state.moveQsTile(tile.id, -1) },
                                            shape = CircleShape,
                                            color = cs.surfaceContainer,
                                            modifier = Modifier.size(24.dp),
                                        ) { Box(contentAlignment = Alignment.Center) { MaterialSymbol("arrow_upward", size = 13.dp) } }
                                        Surface(
                                            onClick = { state.moveQsTile(tile.id, 1) },
                                            shape = CircleShape,
                                            color = cs.surfaceContainer,
                                            modifier = Modifier.size(24.dp),
                                        ) { Box(contentAlignment = Alignment.Center) { MaterialSymbol("arrow_downward", size = 13.dp) } }
                                        Surface(
                                            onClick = { state.removeQsTile(tile.id) },
                                            shape = CircleShape,
                                            color = cs.errorContainer,
                                            modifier = Modifier.size(24.dp),
                                        ) { Box(contentAlignment = Alignment.Center) { MaterialSymbol("close", size = 13.dp, tint = cs.onErrorContainer) } }
                                    }
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (availableTiles.isNotEmpty()) {
            Text(
                text = "Tap + to add tiles",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                availableTiles.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { tile ->
                            Surface(
                                onClick = { state.addQsTile(tile.id) },
                                shape = RoundedCornerShape(24.dp),
                                color = cs.surfaceVariant,
                                modifier = Modifier.weight(1f).height(62.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    MaterialSymbol(tile.icon, size = 20.dp, tint = cs.onSurfaceVariant)
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(shape = CircleShape, color = cs.primaryContainer, modifier = Modifier.size(24.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            MaterialSymbol("add", size = 15.dp, tint = cs.onPrimaryContainer)
                                        }
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * Exact port of AOSP PlatformSlider.kt brightness container:
 * - height = 64.dp
 * - dragging corner radius = 8.dp (idle = 32.dp full pill)
 * - secondaryContainer track + primary active indicator + live % inside indicator while dragging + 4dp end dot
 */
@Composable
private fun AospPlatformBrightnessSlider(
    value: Float,
    onChange: (Float) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val animScale = LocalHuiAnimScale.current
    var isDragging by remember { mutableStateOf(false) }

    val animatedVal by animateFloatAsState(value, huiSpringSpec(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium, animScale))
    val indicatorCorner by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 32.dp,
        animationSpec = huiSpringSpec(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow, animScale),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(cs.secondaryContainer)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    onChange(offset.x / w)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                ) { change, _ ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    onChange(change.position.x / w)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Active fill bar with PlatformSlider morphing right corner (32dp -> 8dp while dragging)
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedVal.coerceIn(0.20f, 1f))
                .fillMaxHeight()
                .background(
                    color = cs.primary,
                    shape = RoundedCornerShape(
                        topStart = 32.dp,
                        bottomStart = 32.dp,
                        topEnd = indicatorCorner,
                        bottomEnd = indicatorCorner,
                    ),
                ),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Row(
                modifier = Modifier.padding(end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isDragging) {
                    Text(
                        text = "${(value * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = cs.onPrimary,
                    )
                }
                MaterialSymbol("sunny", filled = true, size = 22.dp, tint = cs.onPrimary)
            }
        }

        // Trailing 4.dp AOSP track end dot when slider is below max
        if (animatedVal < 0.94f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(cs.onSecondaryContainer.copy(alpha = 0.5f)),
            )
        }
    }
}

@Composable
private fun FooterCircleButton(
    icon: String,
    highlight: Boolean = false,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (highlight) cs.primaryContainer else cs.surfaceBright,
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            MaterialSymbol(icon, filled = highlight, size = 19.dp, tint = if (highlight) cs.onPrimaryContainer else cs.onSurface)
        }
    }
}

@Composable
private fun QsMediaPlayerCard(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val animScale = LocalHuiAnimScale.current
    val btnRadius by animateDpAsState(
        targetValue = if (state.mediaPlaying) 14.dp else 22.dp,
        animationSpec = huiSpringSpec(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium, animScale),
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            cs.primaryContainer.copy(alpha = 0.85f),
                            cs.tertiaryContainer.copy(alpha = 0.75f),
                        ),
                    ),
                )
                .padding(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaterialSymbol("music_note", filled = true, size = 16.dp, tint = cs.onPrimaryContainer)
                        Text("HelloMusic", style = MaterialTheme.typography.labelMedium, color = cs.onPrimaryContainer)
                    }
                    Surface(
                        onClick = { state.setBluetooth(!state.telecom.bluetoothOn) },
                        shape = RoundedCornerShape(999.dp),
                        color = cs.surfaceBright.copy(alpha = 0.85f),
                    ) {
                        Text(
                            text = if (state.telecom.bluetoothOn) state.telecom.bluetoothDevice else "Phone speaker",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Atmosphere (2026 Mix)", style = MaterialTheme.typography.titleSmall, color = cs.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("K6 Soundworks · HelloNet Hi-Res", style = MaterialTheme.typography.bodySmall, color = cs.onPrimaryContainer.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = { state.mediaPlaying = !state.mediaPlaying },
                            shape = RoundedCornerShape(btnRadius),
                            color = cs.primary,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MaterialSymbol(if (state.mediaPlaying) "pause" else "play_arrow", filled = true, size = 20.dp, tint = cs.onPrimary)
                            }
                        }
                        Surface(
                            onClick = { state.showSnackbar("Next track: Breeze Horizons") },
                            shape = CircleShape,
                            color = cs.surfaceBright.copy(alpha = 0.72f),
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MaterialSymbol("skip_next", filled = true, size = 18.dp, tint = cs.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AospExpandableNotificationCard(
    notif: OsNotification,
    shape: RoundedCornerShape,
    onOpen: () -> Unit,
    onInlineReply: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val animScale = LocalHuiAnimScale.current
    var expanded by remember(notif.id) { mutableStateOf(false) }
    var replying by remember(notif.id) { mutableStateOf(false) }
    var replyDraft by remember(notif.id) { mutableStateOf("") }
    var dragOffsetX by remember(notif.id) { mutableStateOf(0f) }
    val animatedX by animateFloatAsState(dragOffsetX, huiSpringSpec(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium, animScale))
    val alpha = (1f - abs(animatedX) / 220f).coerceIn(0.25f, 1f)

    Surface(
        onClick = onOpen,
        shape = shape,
        color = cs.surfaceBright,
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(animatedX.roundToInt(), 0) }
            .alpha(alpha)
            .pointerInput(notif.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dx -> dragOffsetX += dx },
                    onDragEnd = {
                        if (abs(dragOffsetX) > 130f) onDismiss() else dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f },
                )
            }
            .animateContentSize(huiSpringSpec(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow, animScale)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = CircleShape, color = cs.primaryContainer, modifier = Modifier.size(38.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol(notif.iconName, filled = true, size = 19.dp, tint = cs.onPrimaryContainer)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(notif.appTitle, style = MaterialTheme.typography.labelSmall, color = cs.primary)
                        Text("· ${notif.timeLabel}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                    Text(
                        text = notif.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = notif.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = if (expanded) 8 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    onClick = { expanded = !expanded },
                    shape = CircleShape,
                    color = cs.surfaceContainer,
                    modifier = Modifier.size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol(
                            name = if (expanded) "expand_less" else "expand_more",
                            size = 16.dp,
                            tint = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            if (expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 50.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (notif.appId == "messages") {
                        TextButton(onClick = { replying = !replying }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                            Text("Reply", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        TextButton(onClick = onOpen, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                            Text("Open", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    TextButton(onClick = onDismiss, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                        Text("Dismiss", style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (replying) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 50.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextField(
                            value = replyDraft,
                            onValueChange = { replyDraft = it },
                            singleLine = true,
                            placeholder = { Text("Type inline reply...", style = MaterialTheme.typography.bodySmall) },
                            shape = RoundedCornerShape(999.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = cs.surfaceContainer,
                                unfocusedContainerColor = cs.surfaceContainer,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = {
                                if (replyDraft.isNotBlank()) {
                                    onInlineReply(replyDraft)
                                    replyDraft = ""
                                    replying = false
                                }
                            },
                            shape = CircleShape,
                            color = cs.primary,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MaterialSymbol("send", filled = true, size = 18.dp, tint = cs.onPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating AOSP Heads-Up Notification (HUN) banner at top of screen when active app is running.
 */
@Composable
fun HeadsUpNotificationBanner(
    state: HuiOsState,
    notif: OsNotification,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var replying by remember(notif.id) { mutableStateOf(false) }
    var draft by remember(notif.id) { mutableStateOf("") }

    Surface(
        onClick = {
            state.dismissHeadsUp()
            state.openApp(notif.appId)
        },
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerHigh,
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 34.dp)
            .pointerInput(notif.id) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onVerticalDrag = { _, d ->
                        dy += d
                        if (dy < -24f) state.dismissHeadsUp()
                    },
                )
            },
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = CircleShape, color = cs.primaryContainer, modifier = Modifier.size(38.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol(notif.iconName, filled = true, size = 20.dp, tint = cs.onPrimaryContainer)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${notif.appTitle} · Now", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    Text(notif.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(notif.body, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Surface(
                    onClick = { state.dismissHeadsUp() },
                    shape = CircleShape,
                    color = cs.surfaceBright,
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) { MaterialSymbol("close", size = 15.dp) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 50.dp)) {
                TextButton(onClick = { replying = !replying }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                    Text(if (replying) "Cancel" else "Reply", style = MaterialTheme.typography.labelLarge)
                }
                TextButton(onClick = { state.dismissHeadsUp() }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                    Text("Dismiss", style = MaterialTheme.typography.labelLarge)
                }
            }
            if (replying) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 50.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        placeholder = { Text("Quick reply...", style = MaterialTheme.typography.bodySmall) },
                        shape = RoundedCornerShape(999.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = cs.surfaceBright,
                            unfocusedContainerColor = cs.surfaceBright,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = { if (draft.isNotBlank()) state.sendInlineReply(notif, draft) },
                        shape = CircleShape,
                        color = cs.primary,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol("send", filled = true, size = 17.dp, tint = cs.onPrimary)
                        }
                    }
                }
            }
        }
    }
}
