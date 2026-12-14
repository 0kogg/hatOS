@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.ui.chrome

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.api.HuiAppSpec
import com.hui.state.HuiOsState
import com.hui.state.NavBarMode
import com.hui.state.OsSurface
import com.hui.state.WallpaperPreset
import com.hui.theme.ColdStartFontManager
import com.hui.theme.IconMaskShape
import com.hui.theme.LocalHuiAnimScale
import com.hui.theme.MaterialSymbol
import com.hui.theme.huiSpringSpec
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun iconMaskShape(kind: IconMaskShape): Shape = when (kind) {
    IconMaskShape.CIRCLE -> CircleShape
    IconMaskShape.SQUIRCLE -> RoundedCornerShape(18.dp)
    IconMaskShape.CLOVER -> RoundedCornerShape(topStart = 24.dp, topEnd = 10.dp, bottomEnd = 24.dp, bottomStart = 10.dp)
    IconMaskShape.GEM -> GenericShape { size, _ ->
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rOuter = minOf(cx, cy) * 0.98f
        val rInner = rOuter * 0.78f
        val steps = 8
        for (i in 0 until steps) {
            val a = i * (2.0 * PI / steps) - PI / 8.0
            val r = if (i % 2 == 0) rOuter else rInner
            val x = cx + (r * cos(a)).toFloat()
            val y = cy + (r * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

/**
 * Curated Pixel / HelloUI layered silk & bloom wallpaper renderer driven by [WallpaperPreset].
 */
@Composable
fun HuiWallpaperBackdrop(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val dark = state.darkTheme
    val preset = state.wallpaperPreset

    val gradColors = when (preset) {
        WallpaperPreset.OCEAN_PLUME -> if (dark) {
            listOf(Color(0xFF0A192F), Color(0xFF102A43), Color(0xFF0F172A))
        } else {
            listOf(cs.primaryContainer.copy(alpha = 0.85f), Color(0xFFE0ECFF), cs.secondaryContainer.copy(alpha = 0.75f))
        }
        WallpaperPreset.COBALT_SILK -> listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF172554))
        WallpaperPreset.TERRACOTTA_DUNE -> if (dark) {
            listOf(Color(0xFF2B1810), Color(0xFF5C2B18), Color(0xFF1C1917))
        } else {
            listOf(Color(0xFFFDE6D8), Color(0xFFF5C7B0), Color(0xFFE7A98B))
        }
        WallpaperPreset.MIDNIGHT_AURORA -> listOf(Color(0xFF06201E), Color(0xFF0F4C46), Color(0xFF0B1120))
    }

    val rib1 = when (preset) {
        WallpaperPreset.OCEAN_PLUME -> cs.primary.copy(alpha = if (dark) 0.24f else 0.16f)
        WallpaperPreset.COBALT_SILK -> Color(0xFF60A5FA).copy(alpha = 0.24f)
        WallpaperPreset.TERRACOTTA_DUNE -> Color(0xFFC2410C).copy(alpha = 0.22f)
        WallpaperPreset.MIDNIGHT_AURORA -> Color(0xFF2DD4BF).copy(alpha = 0.20f)
    }

    val rib2 = when (preset) {
        WallpaperPreset.OCEAN_PLUME -> cs.tertiaryContainer.copy(alpha = if (dark) 0.34f else 0.45f)
        WallpaperPreset.COBALT_SILK -> Color(0xFF818CF8).copy(alpha = 0.26f)
        WallpaperPreset.TERRACOTTA_DUNE -> Color(0xFFFB923C).copy(alpha = 0.28f)
        WallpaperPreset.MIDNIGHT_AURORA -> Color(0xFF34D399).copy(alpha = 0.22f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = Brush.verticalGradient(colors = gradColors))

            val wave1 = Path().apply {
                moveTo(0f, size.height * 0.32f)
                cubicTo(
                    size.width * 0.36f, size.height * 0.18f,
                    size.width * 0.68f, size.height * 0.46f,
                    size.width, size.height * 0.28f,
                )
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(wave1, color = rib1)

            val wave2 = Path().apply {
                moveTo(0f, size.height * 0.60f)
                cubicTo(
                    size.width * 0.24f, size.height * 0.50f,
                    size.width * 0.66f, size.height * 0.78f,
                    size.width, size.height * 0.56f,
                )
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(wave2, color = rib2)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cs.primary.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.80f, size.height * 0.16f),
                    radius = size.width * 0.65f,
                ),
                center = Offset(size.width * 0.80f, size.height * 0.16f),
                radius = size.width * 0.65f,
            )
        }
    }
}

/**
 * Port of AOSP Keyguard (DefaultClockSection.kt + BottomAreaSection.kt + Smartspace + UDPS).
 * Clock shrinks gracefully when notifications are dense or continuous unlock gesture advances.
 */
@Composable
fun HuiLockScreen(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom
    val animScale = LocalHuiAnimScale.current
    val compactClock = state.notifications.size >= 3
    val clockFontSize by animateFloatAsState(
        targetValue = if (compactClock) 54f else 82f,
        animationSpec = huiSpringSpec(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow, animScale),
    )

    val liftPx = -(state.lockUnlockProgress * 160f)
    val liftAlpha = (1f - state.lockUnlockProgress * 0.85f).coerceIn(0.15f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = liftPx
                alpha = liftAlpha
            }
            .pointerInput(Unit) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        dy = 0f
                        state.lockUnlockProgress = 0f
                    },
                    onVerticalDrag = { _, dragAmount ->
                        dy += dragAmount
                        if (dy < 0f) {
                            state.lockUnlockProgress = (-dy / 140f).coerceIn(0f, 1.1f)
                        } else if (dy > 32f) {
                            val prog = ((dy - 32f) / 180f).coerceIn(0f, 1f)
                            state.shadeDragProgress = prog
                            if (prog >= 0.45f) {
                                state.openShade()
                            }
                        }
                    },
                    onDragEnd = {
                        if (state.lockUnlockProgress >= 0.48f) {
                            state.unlockToHome()
                        } else {
                            state.lockUnlockProgress = 0f
                            if (!state.shadeExpanded) state.shadeDragProgress = 0f
                        }
                    },
                    onDragCancel = { state.lockUnlockProgress = 0f },
                )
            }
            .padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.padding(top = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MaterialSymbol("lock", filled = true, size = 18.dp, tint = cs.onSurface.copy(alpha = 0.72f))

            Text(
                text = if (compactClock) "11:18" else "11\n18",
                fontFamily = ColdStartFontManager.brandFamily,
                fontWeight = FontWeight.Normal,
                fontSize = clockFontSize.sp,
                lineHeight = (clockFontSize * 0.92f).sp,
                color = cs.primary,
                textAlign = TextAlign.Center,
            )

            // Keyguard Smartspace
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MaterialSymbol("partly_cloudy_day", filled = true, size = 18.dp, tint = cs.onSurfaceVariant)
                Text(
                    text = "Mon, Dec 14 · 22°C",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (telecom.sosOnly) cs.errorContainer else cs.secondaryContainer.copy(alpha = 0.92f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MaterialSymbol(
                        name = "air",
                        filled = true,
                        size = 15.dp,
                        tint = if (telecom.sosOnly) cs.onErrorContainer else cs.onSecondaryContainer,
                    )
                    Text(
                        text = telecom.effectiveStatusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (telecom.sosOnly) cs.onErrorContainer else cs.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            state.notifications.take(2).forEachIndexed { idx, notif ->
                val topR = if (idx == 0) 24.dp else 4.dp
                val botR = if (idx == minOf(1, state.notifications.lastIndex)) 24.dp else 4.dp
                val shape = RoundedCornerShape(topR, topR, botR, botR)
                Surface(
                    onClick = {
                        state.unlockToHome()
                        state.openApp(notif.appId)
                    },
                    shape = shape,
                    color = cs.surfaceBright.copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MaterialSymbol(notif.iconName, filled = true, size = 18.dp, tint = cs.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = notif.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // AOSP BottomAreaSection.kt: keyguard_affordance_fixed_width = 48.dp + 64.dp UDPS fingerprint
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = { state.torchOn = !state.torchOn },
                    shape = CircleShape,
                    color = if (state.torchOn) cs.primaryContainer else cs.surfaceBright.copy(alpha = 0.88f),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol(
                            "flashlight_on",
                            filled = state.torchOn,
                            size = 20.dp,
                            tint = if (state.torchOn) cs.onPrimaryContainer else cs.onSurface,
                        )
                    }
                }

                Surface(
                    onClick = { state.unlockToHome() },
                    shape = CircleShape,
                    color = cs.primaryContainer,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol("fingerprint", filled = false, size = 30.dp, tint = cs.onPrimaryContainer)
                    }
                }

                Surface(
                    onClick = {
                        state.unlockToHome()
                        state.openApp("camera")
                    },
                    shape = CircleShape,
                    color = cs.surfaceBright.copy(alpha = 0.88f),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol("photo_camera", filled = true, size = 20.dp, tint = cs.onSurface)
                    }
                }
            }
            Text(
                text = "Swipe up or touch fingerprint to unlock",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant.copy(alpha = 0.78f),
            )
        }
    }
}

/**
 * Port of AOSP Launcher3 / Pixel Launcher (launcher_profiles.xml 4x5 workspace +
 * transparent Smartspace At a Glance + Pixel Search Pill + long-press App Shortcuts + All Apps drawer trigger).
 */
@Composable
fun HuiLauncherHome(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val allApps = state.allApps()
    val dockApps = state.dockApps()
    val dockIds = dockApps.map { it.id }.toSet()
    val page0Apps = allApps.filter { it.id !in dockIds && it.pageIndex == 0 }
    val page1Apps = allApps.filter { it.id !in dockIds && it.pageIndex > 0 }
    val pagerState = rememberPagerState(pageCount = { 2 })

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var dy = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dy = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            dy += dragAmount
                            if (dy < -42f) {
                                dy = 999f
                                state.surface = OsSurface.DRAWER
                            } else if (dy > 42f) {
                                state.shadeDragProgress = ((dy - 42f) / 180f).coerceIn(0f, 1f)
                                if (dy > 80f) {
                                    dy = -999f
                                    state.openShade()
                                }
                            }
                        },
                        onDragEnd = {
                            if (!state.shadeExpanded) state.shadeDragProgress = 0f
                        },
                    )
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                if (page == 0) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // AOSP Smartspace ("At a Glance") right over wallpaper
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { state.openApp("clock") }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Mon, Dec 14",
                                fontFamily = ColdStartFontManager.brandFamily,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Normal,
                                color = cs.onSurface,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MaterialSymbol("partly_cloudy_day", filled = true, size = 18.dp, tint = cs.primary)
                                Text(
                                    text = "22°C · ${state.telecom.effectiveStatusLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // 4x5 Workspace App Rows on Page 0 (up to 3 rows above dock)
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            page0Apps.chunked(4).forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    rowApps.forEach { app ->
                                        LauncherAppIcon(
                                            app = app,
                                            shape = iconMaskShape(state.iconShape),
                                            themed = state.themedIcons,
                                            showLabel = true,
                                            onClick = { state.openApp(app.id) },
                                            onLongClick = { state.launcherPopupAppId = app.id },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            onClick = { state.openApp("netmonster") },
                            shape = RoundedCornerShape(28.dp),
                            color = cs.surfaceBright.copy(alpha = 0.92f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Cellular Radio Widget", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                                    Text(state.telecom.tech.shortBadge.ifEmpty { "OFF" }, style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                                }
                                Text(
                                    text = "${state.telecom.computedRsrpDbm()} dBm · ${state.telecom.servingBand}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface,
                                )
                                Text(
                                    text = "${state.telecom.servingTower} · PCI ${state.telecom.servingPci}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            page1Apps.chunked(4).forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    rowApps.forEach { app ->
                                        LauncherAppIcon(
                                            app = app,
                                            shape = iconMaskShape(state.iconShape),
                                            themed = state.themedIcons,
                                            showLabel = true,
                                            onClick = { state.openApp(app.id) },
                                            onLongClick = { state.launcherPopupAppId = app.id },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }

            // Pager dots + 52dp Pixel Search Pill (all_apps_search.xml) + 4-slot Dock
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(2) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .width(if (active) 16.dp else 6.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(if (active) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.35f)),
                        )
                    }
                }

                Surface(
                    onClick = { state.surface = OsSurface.DRAWER },
                    shape = RoundedCornerShape(999.dp),
                    color = cs.surfaceBright.copy(alpha = 0.94f),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MaterialSymbol("air", filled = true, size = 20.dp, tint = cs.primary)
                            Text(
                                text = "Search HelloUI apps...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MaterialSymbol("mic", size = 19.dp, tint = cs.onSurfaceVariant)
                            MaterialSymbol("photo_camera", size = 19.dp, tint = cs.onSurfaceVariant)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    dockApps.forEach { app ->
                        LauncherAppIcon(
                            app = app,
                            shape = iconMaskShape(state.iconShape),
                            themed = state.themedIcons,
                            showLabel = false,
                            onClick = { state.openApp(app.id) },
                            onLongClick = { state.launcherPopupAppId = app.id },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Long-press App Shortcuts Popup Menu (Launcher3 PopupContainerWithArrow)
        val popupApp = state.launcherPopupAppId?.let { state.appSpec(it) }
        AnimatedVisibility(
            visible = popupApp != null,
            enter = scaleIn(initialScale = 0.88f) + fadeIn(),
            exit = scaleOut(targetScale = 0.88f) + fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            if (popupApp != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.32f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { state.launcherPopupAppId = null },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cs.surfaceContainerHigh,
                        shadowElevation = 12.dp,
                        modifier = Modifier.padding(horizontal = 36.dp).fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(bottom = 6.dp),
                            ) {
                                MaterialSymbol(popupApp.iconName, filled = true, size = 20.dp, tint = cs.primary)
                                Text(popupApp.title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                            }
                            LauncherShortcutRow("App info", "info") {
                                val id = popupApp.id
                                state.launcherPopupAppId = null
                                state.openApp("settings")
                                state.settingsAppInfoId = id
                            }
                            when (popupApp.id) {
                                "camera" -> LauncherShortcutRow("Night Sight HDR++", "nights_stay") {
                                    state.gcamMode = "Night Sight"
                                    state.openApp("camera")
                                }
                                "messages" -> LauncherShortcutRow("Start new conversation", "edit_square") {
                                    state.openApp("messages")
                                    state.messagesNewChatPicker = true
                                }
                                "dialer" -> LauncherShortcutRow("Open dialpad", "dialpad") {
                                    state.openApp("dialer")
                                    state.dialpadSheetOpen = true
                                }
                                "settings" -> LauncherShortcutRow("Network & internet", "wifi") {
                                    state.openApp("settings")
                                    state.settingsSubPage = "network"
                                }
                                else -> LauncherShortcutRow("Open app", "open_in_new") {
                                    state.openApp(popupApp.id)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LauncherShortcutRow(title: String, icon: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceBright,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MaterialSymbol(icon, size = 18.dp, tint = cs.primary)
            Text(title, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
        }
    }
}

@Composable
private fun LauncherAppIcon(
    app: HuiAppSpec,
    shape: Shape,
    themed: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            HuiAdaptiveAppIcon(
                app = app,
                shape = shape,
                themed = themed,
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = Modifier.size(54.dp),
            )
            if (app.badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = cs.error,
                    modifier = Modifier.size(18.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (app.badgeCount > 9) "9+" else "${app.badgeCount}",
                            color = cs.onError,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        if (showLabel) {
            Text(
                text = app.title,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Port of AOSP Launcher3 All Apps drawer (all_apps_search.xml + Suggested Apps + Alphabetical A-Z Index Rail).
 */
@Composable
fun HuiAppDrawer(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val sortedApps = state.allApps().sortedBy { it.title.uppercase() }
    val filtered = sortedApps.filter { app ->
        val matchesQuery = query.isBlank() || app.title.contains(query, ignoreCase = true) || app.id.contains(query, ignoreCase = true)
        val matchesLetter = activeLetter == null || app.title.firstOrNull()?.uppercaseChar() == activeLetter
        matchesQuery && matchesLetter
    }
    val suggested = state.recentApps.mapNotNull { state.appSpec(it) }.take(4)
    val availableLetters = sortedApps.mapNotNull { it.title.firstOrNull()?.uppercaseChar() }.distinct()

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        var dy = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dy = 0f },
                            onVerticalDrag = { _, d ->
                                dy += d
                                if (dy > 75f && scrollState.value == 0) {
                                    dy = -999f
                                    state.surface = OsSurface.HOME
                                }
                            },
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextField(
                    value = query,
                    onValueChange = {
                        query = it
                        activeLetter = null
                    },
                    singleLine = true,
                    placeholder = { Text("Search apps", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { MaterialSymbol("search", size = 19.dp) },
                    trailingIcon = {
                        if (query.isNotEmpty() || activeLetter != null) {
                            IconButton(onClick = { query = ""; activeLetter = null }) {
                                MaterialSymbol("close", size = 18.dp)
                            }
                        }
                    },
                    shape = RoundedCornerShape(28.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = cs.surfaceBright,
                        unfocusedContainerColor = cs.surfaceBright,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                )

                Column(
                    modifier = Modifier.weight(1f).padding(end = 18.dp).verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (query.isEmpty() && activeLetter == null && suggested.isNotEmpty()) {
                        Text("Suggested", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            suggested.forEach { app ->
                                LauncherAppIcon(
                                    app = app,
                                    shape = iconMaskShape(state.iconShape),
                                    themed = state.themedIcons,
                                    showLabel = true,
                                    onClick = { state.openApp(app.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(4 - suggested.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }

                    Text(
                        text = if (activeLetter != null) "Apps · $activeLetter" else "All apps (${filtered.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant,
                    )

                    filtered.chunked(4).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { app ->
                                LauncherAppIcon(
                                    app = app,
                                    shape = iconMaskShape(state.iconShape),
                                    themed = state.themedIcons,
                                    showLabel = true,
                                    onClick = { state.openApp(app.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            // AOSP AllApps Fast-Scroller A-Z Index Rail
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp, top = 74.dp, bottom = 16.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(cs.surfaceContainerHigh.copy(alpha = 0.72f))
                    .padding(vertical = 6.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Surface(
                    onClick = {
                        activeLetter = null
                        scope.launch { scrollState.animateScrollTo(0) }
                    },
                    shape = CircleShape,
                    color = if (activeLetter == null) cs.primary else Color.Transparent,
                    modifier = Modifier.size(16.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "*",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeLetter == null) cs.onPrimary else cs.onSurfaceVariant,
                        )
                    }
                }
                availableLetters.forEach { letter ->
                    val selected = activeLetter == letter
                    Surface(
                        onClick = { activeLetter = if (selected) null else letter },
                        shape = CircleShape,
                        color = if (selected) cs.primary else Color.Transparent,
                        modifier = Modifier.size(16.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = letter.toString(),
                                fontSize = 8.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Real Gesture Navigation bar with continuous gesture pill lift + horizontal scrub feedback.
 */
@Composable
fun AndroidNavBar(
    state: HuiOsState,
    foreground: Color = MaterialTheme.colorScheme.onSurface,
) {
    if (state.navMode == NavBarMode.GESTURE) {
        val pillOffsetX = (state.horizontalScrubDeltaPx * 0.25f).coerceIn(-36f, 36f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { state.goHome() },
                        onLongPress = { state.recentsOpen = !state.recentsOpen },
                    )
                }
                .pointerInput(Unit) {
                    var totalDx = 0f
                    var totalDy = 0f
                    detectDragGestures(
                        onDragStart = {
                            totalDx = 0f
                            totalDy = 0f
                            state.homeGestureProgress = 0f
                            state.horizontalScrubDeltaPx = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                            if (totalDy < 0f) {
                                state.homeGestureProgress = (-totalDy / 90f).coerceIn(0f, 1.1f)
                            }
                            if (abs(totalDx) > abs(totalDy)) {
                                state.horizontalScrubDeltaPx = totalDx
                            }
                        },
                        onDragEnd = {
                            when {
                                totalDy < -68f -> state.recentsOpen = true
                                totalDy < -18f -> state.goHome()
                                abs(totalDx) > 46f -> state.switchRecentByDelta(if (totalDx < 0) 1 else -1)
                            }
                            state.homeGestureProgress = 0f
                            state.horizontalScrubDeltaPx = 0f
                        },
                        onDragCancel = {
                            state.homeGestureProgress = 0f
                            state.horizontalScrubDeltaPx = 0f
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(pillOffsetX.roundToInt(), -(state.homeGestureProgress * 6f).roundToInt()) }
                    .width(108.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(foreground.copy(alpha = 0.50f)),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .padding(horizontal = 36.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { state.navigateBack() }, modifier = Modifier.size(32.dp)) {
                MaterialSymbol("arrow_back", size = 18.dp, tint = foreground.copy(alpha = 0.78f))
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable { state.goHome() },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(foreground.copy(alpha = 0.72f)),
                )
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { state.recentsOpen = !state.recentsOpen },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(foreground.copy(alpha = 0.72f)),
                )
            }
        }
    }
}
