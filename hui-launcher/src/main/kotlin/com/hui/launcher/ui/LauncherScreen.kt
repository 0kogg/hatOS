@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.hui.launcher.ui

import com.hui.tokens.navigation.MotionPauseTokens
import com.hui.tokens.navigation.NavigationHandleTokens
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.hui.launcher.*
import com.hui.launcher.profile.*
import com.hui.launcher.tokens.*
import com.hui.tokens.HuiPlatformTheme
import com.hui.tokens.color.HuiThemeStyle
import com.hui.tokens.dimen.UiConfiguration
import com.hui.tokens.effects.aospSurfaceBlur
import com.hui.tokens.type.HuiSymbol
import com.hui.tokens.motion.AospInterpolators
import com.hui.tokens.motion.HuiMotionTokens
import com.hui.tokens.motion.LocalAnimScale
import kotlinx.coroutines.launch

@Composable
fun LauncherScreen(
    config: UiConfiguration = UiConfiguration.Pixel10Primary,
    state: LauncherState = remember { LauncherState() },
    animationScale: Float = 1f,
    showStatusBar: Boolean = true,
    onBack: (() -> Unit)? = null,
    appContent: (@Composable (LauncherApp) -> Unit)? = null,
    contrastLevel: Double = 0.0,
    taskText: (String) -> String = { LauncherApps.get(it).label },
) {
    val hostDensity = LocalDensity.current
    val keyboardFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { keyboardFocus.requestFocus() }
    val seed = when (state.wallpaper) {
        0 -> Color(0xFF627DAB)
        2 -> com.hui.launcher.tokens.WallpaperTokens.darkSeed
        else -> Color(0xFF697D5B)
    }
    val themeStyle = listOf(
        HuiThemeStyle.TONAL_SPOT,
        HuiThemeStyle.EXPRESSIVE,
        HuiThemeStyle.VIBRANT,
        HuiThemeStyle.SPRITZ,
    ).getOrElse(state.colorPaletteVariant) { HuiThemeStyle.TONAL_SPOT }
    HuiPlatformTheme(
        config.copy(isNightMode = state.darkTheme || config.isNightMode),
        seedColor = seed,
        themeStyle = themeStyle,
        animationScale = animationScale,
        contrastLevel = contrastLevel,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides if (config.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxSize().focusRequester(keyboardFocus).focusable().onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyUp && it.key == Key.Escape) { if (onBack != null) onBack() else state.back(); true } else false
            }) {
                val width = with(hostDensity) { maxWidth.roundToPx() }
                val height = with(hostDensity) { maxHeight.roundToPx() }
                val profile = remember(width, height, hostDensity, config, state.gridName) {
                    LauncherProfile.create(config.copy(widthPx = width, heightPx = height, density = hostDensity.density,
                        displayScale = 1f, fontScale = hostDensity.fontScale, isLandscape = width > height), state.gridName)
                }
                val anchorRects = remember { mutableStateMapOf<String, Rect>() }
                var pageProgress by remember { mutableStateOf(state.page.toFloat()) }
                val firstPageCap = profile.columns * 2 - 1
                val laterPageCap = profile.columns * profile.rows
                val overflowCount = (state.pinnedApps.size - firstPageCap).coerceAtLeast(0)
                val totalPages = 2 + (overflowCount + laterPageCap - 1) / laterPageCap
                val wallpaperDepth = when {
                    state.surface == LauncherSurface.HOME && state.editingWorkspace -> LauncherDepthTokens.EDIT_MODE_DEPTH
                    state.surface == LauncherSurface.HOME && state.folderOpen -> 0.10f
                    state.surface == LauncherSurface.HOME -> 0f
                    state.surface == LauncherSurface.OVERVIEW -> LauncherDepthTokens.OVERVIEW_DEPTH
                    state.surface == LauncherSurface.ALL_APPS ||
                        state.surface == LauncherSurface.WIDGETS ||
                        state.surface == LauncherSurface.WALLPAPER ||
                        state.surface == LauncherSurface.HOME_SETTINGS -> LauncherDepthTokens.bottomSheetDepth
                    else -> 0f
                }
                val backdropBlurProgress = when {
                    state.folderOpen -> 0.85f
                    state.shortcutsFor != null -> 0.45f
                    else -> 0f
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .aospSurfaceBlur(
                            progressProvider = { backdropBlurProgress },
                            maxRadiusDp = FolderTokens.blurRadius,
                        ),
                ) {
                    ParallaxWallpaper(
                        style = state.wallpaper,
                        pageProgress = if (state.surface == LauncherSurface.HOME) pageProgress else state.page.toFloat(),
                        pageCount = totalPages,
                        depth = wallpaperDepth,
                        isRtl = config.isRtl,
                    )
                    AnimatedContent(state.surface, transitionSpec = {
                        when {
                            targetState == LauncherSurface.ALL_APPS ->
                                (slideInVertically(HuiMotionTokens.aospTween(AllAppsTokens.OPEN_DURATION_MS, AospInterpolators.Emphasized, animScale = animationScale)) { it / 2 } +
                                    fadeIn(HuiMotionTokens.aospTween(AllAppsTokens.CLOSE_DURATION_MS, AospInterpolators.Emphasized, animScale = animationScale))) togetherWith
                                    fadeOut(HuiMotionTokens.aospTween(AllAppsTokens.CLOSE_DURATION_MS, animScale = animationScale))
                            initialState == LauncherSurface.ALL_APPS ->
                                fadeIn(HuiMotionTokens.aospTween(AllAppsTokens.CLOSE_DURATION_MS, animScale = animationScale)) togetherWith
                                    (slideOutVertically(HuiMotionTokens.aospTween(AllAppsTokens.CLOSE_DURATION_MS, AospInterpolators.EmphasizedAccelerate, animScale = animationScale)) { it / 2 } +
                                        fadeOut(HuiMotionTokens.aospTween(AllAppsTokens.CLOSE_DURATION_MS, animScale = animationScale)))
                            targetState == LauncherSurface.APP ->
                                (scaleIn(
                                    animationSpec = HuiMotionTokens.aospTween(QuickstepMotionTokens.APP_LAUNCH_DURATION_MS, AospInterpolators.Emphasized, animScale = animationScale),
                                    initialScale = QuickstepMotionTokens.SWIPE_UP_SCALE_START,
                                ) + fadeIn(HuiMotionTokens.aospTween(QuickstepMotionTokens.APP_LAUNCH_ALPHA_DURATION_MS, AospInterpolators.Linear, delayMs = QuickstepMotionTokens.APP_LAUNCH_ALPHA_DELAY_MS, animScale = animationScale))) togetherWith
                                    fadeOut(HuiMotionTokens.aospTween(QuickstepMotionTokens.STATUS_BAR_TRANSITION_DURATION_MS, animScale = animationScale))
                            initialState == LauncherSurface.APP && targetState == LauncherSurface.HOME ->
                                fadeIn(HuiMotionTokens.aospTween(QuickstepMotionTokens.NAV_FADE_IN_DURATION_MS, AospInterpolators.EmphasizedDecelerate, animScale = animationScale)) togetherWith
                                    (scaleOut(
                                        animationSpec = HuiMotionTokens.aospTween(QuickstepMotionTokens.NAV_FADE_IN_DURATION_MS, AospInterpolators.EmphasizedAccelerate, animScale = animationScale),
                                        targetScale = QuickstepMotionTokens.SWIPE_UP_SCALE_START,
                                    ) + fadeOut(HuiMotionTokens.aospTween(QuickstepMotionTokens.NAV_FADE_OUT_DURATION_MS, animScale = animationScale)))
                            else ->
                                fadeIn(HuiMotionTokens.aospTween(200, animScale = animationScale)) togetherWith
                                    fadeOut(HuiMotionTokens.aospTween(150, animScale = animationScale))
                        }
                    }, label = "launcher surface") { surface ->
                        when (surface) {
                            LauncherSurface.HOME -> Workspace(
                                state = state,
                                profile = profile,
                                rtl = config.isRtl,
                                onPageProgress = { pageProgress = it },
                                onAnchorPositioned = { key, rect -> anchorRects[key] = rect },
                            )
                            LauncherSurface.ALL_APPS -> AllAppsDrawer(state, profile)
                            LauncherSurface.OVERVIEW -> Overview(state, appContent, taskText)
                            LauncherSurface.APP -> {
                                val app = state.activeApp
                                if (appContent != null && app != null) appContent(app) else AppLanding(state)
                            }
                            LauncherSurface.HOME_SETTINGS -> HomeSettings(state)
                            LauncherSurface.WALLPAPER -> WallpaperSettings(state)
                            LauncherSurface.WIDGETS -> WidgetPicker(state, profile)
                            LauncherSurface.SPLIT -> state.splitPair?.let { SplitWorkspace(state, it, appContent, config.gestureNav) }
                        }
                    }
                    if (showStatusBar) StatusBar(
                        state.splitCandidate == null && (
                            state.surface == LauncherSurface.HOME ||
                                state.surface == LauncherSurface.OVERVIEW ||
                                state.surface == LauncherSurface.ALL_APPS ||
                                state.surface == LauncherSurface.WIDGETS
                            ),
                    )
                    NavigationBar(state, config.gestureNav, onBack)
                }
                if (state.folderOpen) OpenFolderPopup(state, profile)
                if (state.homeMenu) HomeMenu(state)
                state.shortcutsFor?.let { appId ->
                    PopupContainerWithArrow(
                        state = state,
                        appId = appId,
                        anchorRect = anchorRects[appId] ?: fallbackAnchorRectForApp(appId, state, profile, config.isRtl),
                        parentSizePx = IntSize(width, height),
                        isRtl = config.isRtl,
                    )
                }
            }
        }
    }
}

private fun fallbackAnchorRectForApp(
    appId: String,
    state: LauncherState,
    profile: LauncherProfile,
    rtl: Boolean,
): Rect? {
    val dock = (if (profile.invariant.grid.hotseat < 5) LauncherApps.dock.filter { it != "maps" } else LauncherApps.dock)
        .take(profile.invariant.grid.hotseat)
    val dockIndex = dock.indexOf(appId)
    if (dockIndex >= 0 && !profile.isVerticalDock) {
        val logical = if (rtl) dock.lastIndex - dockIndex else dockIndex
        val icon = profile.iconSize
        val borderSpace = profile.hotseatMetrics.borderSpacePx
        val dockWidth = dock.size * icon + (dock.size - 1) * borderSpace
        val dockStartX = (profile.width - dockWidth) / 2
        val x = dockStartX + logical * (icon + borderSpace)
        val y = profile.hotseatTop
        return Rect(x.toFloat(), y.toFloat(), (x + icon).toFloat(), (y + icon).toFloat())
    }
    val pinIdx = state.pinnedApps.indexOf(appId)
    val firstPageCapacity = profile.columns * 2 - 1
    if (pinIdx in 0 until firstPageCapacity) {
        val onBottomRow = pinIdx < profile.columns
        val col = if (onBottomRow) pinIdx else pinIdx - profile.columns + 1
        val row = if (onBottomRow) profile.rows - 1 else profile.rows - 2
        val cell = profile.cell(col, row, rtl)
        return Rect(cell.x.toFloat(), cell.y.toFloat(), (cell.x + cell.width).toFloat(), (cell.y + cell.height).toFloat())
    }
    return null
}

@Composable
private fun Workspace(
    state: LauncherState,
    profile: LauncherProfile,
    rtl: Boolean,
    onPageProgress: (Float) -> Unit,
    onAnchorPositioned: (String, Rect) -> Unit,
) {
    val density = LocalDensity.current
    fun dp(px: Int) = with(density) { px.toDp() }
    val firstPageCapacity = profile.columns * 2 - 1
    val laterPageCapacity = profile.columns * profile.rows
    val overflowCount = (state.pinnedApps.size - firstPageCapacity).coerceAtLeast(0)
    val pageCount = 2 + (overflowCount + laterPageCapacity - 1) / laterPageCapacity
    val pager = rememberPagerState(initialPage = state.page.coerceIn(0, pageCount - 1), pageCount = { pageCount })
    val scope = rememberCoroutineScope()
    LaunchedEffect(pager.currentPage) { state.page = pager.currentPage }
    LaunchedEffect(pager.currentPage, pager.currentPageOffsetFraction) {
        onPageProgress(pager.currentPage + pager.currentPageOffsetFraction)
    }

    val animScale = LocalAnimScale.current
    val editScale by animateFloatAsState(
        targetValue = if (state.editingWorkspace) 0.80f else 1f,
        animationSpec = HuiMotionTokens.aospTween(LauncherDepthTokens.EDIT_MODE_TRANSITION_MS, animScale = animScale),
        label = "editWorkspaceScale",
    )
    var dropToRemoveRect by remember { mutableStateOf<Rect?>(null) }
    var folderRootRect by remember { mutableStateOf<Rect?>(null) }
    val page0CellRects = remember { mutableStateMapOf<Int, Rect>() }
    val page1CellRects = remember { mutableStateMapOf<Int, Rect>() }
    var activeDragHoverRemove by remember { mutableStateOf(false) }
    var lastEdgeFlipNs by remember { mutableStateOf(0L) }

    fun handleEditDragMove(rootPoint: Offset) {
        activeDragHoverRemove = dropToRemoveRect?.contains(rootPoint) == true
        val now = System.nanoTime()
        if (now - lastEdgeFlipNs < 550_000_000L) return
        val edgeMargin = profile.width * 0.08f
        if (rootPoint.x < edgeMargin && pager.currentPage > 0) {
            lastEdgeFlipNs = now
            scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
        } else if (rootPoint.x > profile.width - edgeMargin && pager.currentPage < pageCount - 1) {
            lastEdgeFlipNs = now
            scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
        }
    }

    Box(Modifier.fillMaxSize().pointerInput(state, state.editingWorkspace) {
        if (state.editingWorkspace) return@pointerInput
        var drag = 0f
        detectVerticalDragGestures(onDragStart = { drag = 0f }, onVerticalDrag = { change, amount ->
            drag += amount; change.consume()
        }, onDragEnd = { if (drag < -64.dp.toPx()) state.show(LauncherSurface.ALL_APPS) })
    }, contentAlignment = AbsoluteAlignment.TopLeft) {
        HorizontalPager(
            state = pager,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = editScale
                    scaleY = editScale
                    transformOrigin = TransformOrigin(0.5f, 0.46f)
                },
            contentPadding = if (state.editingWorkspace) PaddingValues(horizontal = 24.dp) else PaddingValues(0.dp),
            pageSpacing = if (state.editingWorkspace) 12.dp else 0.dp,
        ) { page ->
            Box(Modifier.fillMaxSize().pointerInput(state) {
                detectTapGestures(onLongPress = { state.homeMenu = true })
            }, contentAlignment = AbsoluteAlignment.TopLeft) {
                if (state.editingWorkspace) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(
                                top = if (profile.isVerticalDock) 36.dp else 44.dp,
                                bottom = if (profile.isVerticalDock) 28.dp else dp(profile.hotseatHeight) + 12.dp,
                            )
                            .clip(RoundedCornerShape(EditModeTokens.panelCornerRadius))
                            .background(Color.White.copy(alpha = LauncherDepthTokens.EDIT_MODE_BACKGROUND_ALPHA))
                            .border(
                                width = EditModeTokens.panelBorderWidth,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(EditModeTokens.panelCornerRadius),
                            ),
                    )
                }
                if (page == 0) {
                    val smartspaceStart = dp(profile.workspacePadding.left + profile.cellLayoutPadding.left + profile.insets.left)
                    val smartspaceTop = if (profile.isVerticalDock) dp(profile.insets.top + profile.cellLayoutPadding.top) + 4.dp else SmartspaceTokens.topPortrait
                    SmartspaceHeader(
                        dateLabel = state.homeDate,
                        isLandscape = profile.isVerticalDock,
                        modifier = Modifier.align(Alignment.TopStart).padding(start = smartspaceStart, top = smartspaceTop),
                        onOpenCalendar = { state.launch("calendar") },
                    )
                    state.widgets.filter { it.column + it.spanX <= profile.columns && it.row + it.spanY <= profile.rows - 2 }.forEach { widget ->
                        val cell = profile.widgetCell(widget.column, widget.row, rtl, widget.spanX, widget.spanY)
                        WorkspaceWidgetView(widget, state, profile, rtl, Modifier.absoluteOffset { IntOffset(cell.x, cell.y) }.size(dp(cell.width), dp(cell.height)))
                    }
                    val folderCell = profile.cell(0, (profile.rows - 2).coerceAtLeast(1), rtl)
                    FolderIconPreview(
                        state = state,
                        profile = profile,
                        isRtl = rtl,
                        modifier = Modifier
                            .absoluteOffset { IntOffset(folderCell.x, folderCell.y) }
                            .size(dp(folderCell.width), dp(folderCell.height))
                            .onGloballyPositioned { folderRootRect = it.boundsInRoot() },
                    )
                    val cells = List(firstPageCapacity) { index ->
                        val onBottomRow = index < profile.columns
                        profile.cell(if (onBottomRow) index else index - profile.columns + 1,
                            if (onBottomRow) profile.rows - 1 else profile.rows - 2, rtl)
                    }
                    state.pinnedApps.take(firstPageCapacity).forEachIndexed { index, id ->
                        key(id) {
                            WorkspacePin(
                                state = state,
                                id = id,
                                index = index,
                                cell = cells[index],
                                profile = profile,
                                onCellBounds = { page0CellRects[index] = it },
                                onAnchorPositioned = onAnchorPositioned,
                                onDragMove = ::handleEditDragMove,
                            ) { rootPoint ->
                                activeDragHoverRemove = false
                                when {
                                    dropToRemoveRect?.contains(rootPoint) == true ||
                                        (rootPoint.y < with(density) { 102.dp.toPx() } &&
                                            rootPoint.x in profile.width * .28f..profile.width * .72f) -> {
                                        state.pinnedApps.remove(id)
                                    }
                                    pager.currentPage == 0 && folderRootRect?.contains(rootPoint) == true -> {
                                        state.movePinToFolder(id)
                                    }
                                    pager.currentPage == 0 -> {
                                        val target = page0CellRects.entries
                                            .firstOrNull { (_, r) -> r.contains(rootPoint) }?.key
                                        if (target != null) {
                                            state.reorderPinned(id, target.coerceAtMost(state.pinnedApps.lastIndex))
                                        }
                                    }
                                    else -> {
                                        val target = page1CellRects.entries
                                            .firstOrNull { (_, r) -> r.contains(rootPoint) }?.key ?: -1
                                        state.moveAppToPage(id, pager.currentPage, target)
                                    }
                                }
                            }
                        }
                    }
                } else if (page == 1) {
                    val pageApps = state.pageTwoApps.take(profile.columns * minOf(3, profile.rows))
                    pageApps.forEachIndexed { index, id ->
                        val cell = profile.cell(index % profile.columns, index / profile.columns, rtl)
                        key("p2-$id") {
                            WorkspacePin(
                                state = state,
                                id = id,
                                index = index,
                                cell = cell,
                                profile = profile,
                                onCellBounds = { page1CellRects[index] = it },
                                onAnchorPositioned = onAnchorPositioned,
                                onDragMove = ::handleEditDragMove,
                            ) { rootPoint ->
                                activeDragHoverRemove = false
                                when {
                                    dropToRemoveRect?.contains(rootPoint) == true -> state.pageTwoApps.remove(id)
                                    pager.currentPage == 0 && folderRootRect?.contains(rootPoint) == true -> {
                                        state.movePinToFolder(id)
                                    }
                                    pager.currentPage == 0 -> {
                                        val target = page0CellRects.entries
                                            .firstOrNull { (_, r) -> r.contains(rootPoint) }?.key ?: -1
                                        state.moveAppToPage(id, 0, target)
                                    }
                                    else -> {
                                        val target = page1CellRects.entries
                                            .firstOrNull { (_, r) -> r.contains(rootPoint) }?.key
                                        if (target != null) {
                                            state.reorderPageTwo(id, target.coerceAtMost(state.pageTwoApps.lastIndex))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val apps = state.pinnedApps.drop(firstPageCapacity + (page - 2) * laterPageCapacity)
                        .take(laterPageCapacity).map { LauncherApps.get(it) }
                    apps.forEachIndexed { index, app ->
                        val cell = profile.cell(index % profile.columns, index / profile.columns, rtl)
                        AppCell(app, state, Modifier.absoluteOffset { IntOffset(cell.x, cell.y) }.size(dp(cell.width), dp(cell.height)),
                            iconSize = dp(profile.iconSize), labelSize = with(density) { profile.labelSize.toSp() },
                            labelPadding = dp(profile.iconLabelPadding), onAnchorPositioned = onAnchorPositioned)
                    }
                }
            }
        }
        if (state.editingWorkspace) {
            Row(Modifier.align(Alignment.TopCenter).padding(top = 42.dp).zIndex(2f),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.onGloballyPositioned { dropToRemoveRect = it.boundsInRoot() },
                    shape = CircleShape,
                    color = if (activeDragHoverRemove) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.errorContainer,
                    contentColor = if (activeDragHoverRemove) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
                ) {
                    Text("Drop to remove", Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                }
                FilledTonalButton(onClick = { state.editingWorkspace = false }) { Text("Done editing") }
            }
        }
        WorkspacePageIndicatorDots(
            pageCount = pageCount,
            pagePosition = pager.currentPage + pager.currentPageOffsetFraction,
            isRtl = rtl,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (profile.isVerticalDock) 10.dp else dp(profile.hotseatHeight)),
            onSelectPage = { page ->
                scope.launch {
                    if (animScale <= 0f) pager.scrollToPage(page) else pager.animateScrollToPage(page)
                }
            },
        )
        val dock = (if (profile.invariant.grid.hotseat < 5) LauncherApps.dock.filter { it != "maps" } else LauncherApps.dock)
            .take(profile.invariant.grid.hotseat)
        dock.forEachIndexed { index, id ->
            val logical = if (rtl && !profile.isVerticalDock) dock.lastIndex - index else index
            val icon = profile.iconSize
            val dockX = if (profile.isVerticalDock) {
                profile.hotseatLeft + (profile.hotseatWidth - icon) / 2
            } else {
                val borderSpace = profile.hotseatMetrics.borderSpacePx
                val dockSpanW = dock.size * icon + (dock.size - 1).coerceAtLeast(0) * borderSpace
                val startX = (profile.width - dockSpanW) / 2
                startX + logical * (icon + borderSpace)
            }
            val dockY = if (profile.isVerticalDock) profile.hotseatTop + (index * 2 + 1) * profile.hotseatHeight / (dock.size * 2) - icon / 2 else profile.hotseatTop
            AppCell(
                app = LauncherApps.get(id),
                state = state,
                modifier = Modifier.absoluteOffset { IntOffset(dockX, dockY) }.size(dp(icon)),
                showLabel = false,
                iconSize = dp(icon),
                onAnchorPositioned = onAnchorPositioned,
            )
        }
        if (!profile.isVerticalDock) {
            QsbSearchPill(
                onOpenSearch = { state.show(LauncherSurface.ALL_APPS) },
                onOpenCamera = { state.launch("camera") },
                modifier = Modifier
                    .absoluteOffset { IntOffset(profile.qsbLeft, profile.qsbTop) }
                    .width(dp(profile.qsbWidth))
                    .height(dp(profile.qsbHeight)),
            )
        } else {
            IconButton(onClick = { state.show(LauncherSurface.ALL_APPS) }, modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 24.dp)) {
                HuiSymbol("search", tint = Color.White)
            }
        }
    }
}

@Composable
private fun WorkspacePin(
    state: LauncherState,
    id: String,
    index: Int,
    cell: CellRect,
    profile: LauncherProfile,
    onCellBounds: (Rect) -> Unit,
    onAnchorPositioned: (String, Rect) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDropRoot: (Offset) -> Unit,
) {
    val density = LocalDensity.current
    val app = LauncherApps.get(id)
    var offset by remember { mutableStateOf(Offset.Zero) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val drop by rememberUpdatedState(onDropRoot)
    val moveCb by rememberUpdatedState(onDragMove)
    val editor = if (state.editingWorkspace) {
        Modifier.pointerInput(id, cell) {
            detectDragGestures(
                onDragStart = { offset = Offset.Zero },
                onDragCancel = { offset = Offset.Zero },
                onDragEnd = {
                    val rootPoint = coords?.localToRoot(
                        Offset(cell.width / 2f + offset.x, cell.height / 2f + offset.y),
                    ) ?: Offset(cell.x + cell.width / 2f, cell.y + cell.height / 2f) + offset
                    offset = Offset.Zero
                    drop(rootPoint)
                },
                onDrag = { change, delta ->
                    change.consume()
                    offset += delta
                    coords?.localToRoot(Offset(cell.width / 2f + offset.x, cell.height / 2f + offset.y))
                        ?.let(moveCb)
                },
            )
        }.semantics {
            customActions = buildList {
                if (index > 0) add(CustomAccessibilityAction("Move earlier") { state.reorderPinned(id, index - 1); true })
                if (index < state.pinnedApps.lastIndex) add(CustomAccessibilityAction("Move later") { state.reorderPinned(id, index + 1); true })
                add(CustomAccessibilityAction("Move to folder") { state.movePinToFolder(id); true })
                add(CustomAccessibilityAction("Remove pin") { state.pinnedApps.remove(id) })
            }
        }
    } else {
        Modifier
    }
    AppCell(
        app = app,
        state = state,
        modifier = Modifier
            .zIndex(if (offset != Offset.Zero) 1f else 0f)
            .absoluteOffset { IntOffset(cell.x, cell.y) }
            .size(with(density) { cell.width.toDp() }, with(density) { cell.height.toDp() })
            .onGloballyPositioned {
                coords = it
                onCellBounds(it.boundsInRoot())
            }
            .then(editor)
            .graphicsLayer {
                translationX = offset.x
                translationY = offset.y
                if (offset != Offset.Zero) {
                    scaleX = 1.08f
                    scaleY = 1.08f
                }
            },
        iconSize = with(density) { profile.iconSize.toDp() },
        labelSize = with(density) { profile.labelSize.toSp() },
        labelPadding = with(density) { profile.iconLabelPadding.toDp() },
        interactive = !state.editingWorkspace,
        onAnchorPositioned = onAnchorPositioned,
    )
}

@Composable
private fun StatusBar(onWallpaper: Boolean) {
    val tint = if (onWallpaper) Color.White else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("9:41", color = tint, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        HuiSymbol("wifi", size = 18.dp, tint = tint)
        Spacer(Modifier.width(4.dp))
        HuiSymbol("signal_cellular_alt", size = 18.dp, tint = tint)
        Spacer(Modifier.width(4.dp))
        HuiSymbol("battery_full", size = 20.dp, tint = tint)
    }
}

@Composable
private fun BoxScope.NavigationBar(state: LauncherState, gestures: Boolean, onBack: (() -> Unit)?) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tint = if (state.surface == LauncherSurface.HOME || (state.surface == LauncherSurface.OVERVIEW && state.splitCandidate == null) || state.surface == LauncherSurface.SPLIT) Color.White else MaterialTheme.colorScheme.onSurface
    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(if (gestures) 28.dp else 48.dp),
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        if (!gestures) {
            IconButton(onClick = { if (onBack != null) onBack() else state.back() }) { HuiSymbol("arrow_back", tint = tint) }
            IconButton(onClick = { state.home() }) { HuiSymbol("circle", tint = tint) }
            IconButton(onClick = { state.show(LauncherSurface.OVERVIEW) }) { HuiSymbol("crop_square", tint = tint) }
        } else Box(Modifier.fillMaxWidth(.45f).fillMaxHeight()
            .semantics { contentDescription = "Home; long press for recent apps; swipe up for all apps" }
            .combinedClickable(onClick = { state.home() }, onLongClick = { state.show(LauncherSurface.OVERVIEW) })
            .pointerInput(state) {
                var drag = 0f
                var detector = MotionPauseTokens.Detector(density)
                val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                var lastEventMs = 0L
                detectVerticalDragGestures(onDragStart = { drag = 0f; detector = MotionPauseTokens.Detector(density); tracker.resetTracking(); lastEventMs = System.nanoTime() / 1_000_000L },
                    onVerticalDrag = { change, amount ->
                        drag += amount; change.consume()
                        // MotionPauseDetector: velocity in px/ms along the gesture axis (VelocityTracker reports px/s).
                        tracker.addPosition(change.uptimeMillis, change.position)
                        detector.addVelocity(tracker.calculateVelocity().y / 1000f, change.uptimeMillis)
                        lastEventMs = System.nanoTime() / 1_000_000L
                    },
                    onDragEnd = { if (drag < -MotionPauseTokens.TOUCH_SLOP_DP.dp.toPx()) {
                        // FORCE_PAUSE_TIMEOUT: holding still for 300ms before lifting forces a pause (no motion events arrive while held).
                        val paused = detector.paused || System.nanoTime() / 1_000_000L - lastEventMs >= detector.forcePauseTimeoutMs
                        val target = MotionPauseTokens.swipeUpEndTarget(tracker.calculateVelocity().y / 1000f, paused, density)
                        if (state.surface == LauncherSurface.HOME) state.show(LauncherSurface.ALL_APPS)
                        else when (target) {
                            MotionPauseTokens.SwipeUpEndTarget.RECENTS -> state.show(LauncherSurface.OVERVIEW)
                            MotionPauseTokens.SwipeUpEndTarget.HOME -> state.home()
                            MotionPauseTokens.SwipeUpEndTarget.LAST_TASK -> Unit
                        }
                    } })
            }.pointerInput(state, rtl) {
                var drag = 0f
                detectHorizontalDragGestures(onDragStart = { drag = 0f }, onHorizontalDrag = { change, amount -> drag += amount; change.consume() },
                    onDragEnd = {
                        if (kotlin.math.abs(drag) > 36.dp.toPx()) state.quickSwitch(if ((drag > 0f) != rtl) 1 else -1)
                    })
            }, contentAlignment = Alignment.BottomCenter) {
            // NavigationHandle: 108 x 4dp (radius 2dp), its bottom edge navigation_handle_bottom (10dp) above the bar bottom.
            Box(Modifier.padding(bottom = NavigationHandleTokens.BOTTOM_DP.dp).width(NavigationHandleTokens.WIDTH_DP.dp)
                .height(NavigationHandleTokens.HEIGHT_DP.dp).clip(CircleShape).background(tint))
        }
    }
}

/** Render overlays inside the phone surface so input, clipping and headless captures agree. */
@Composable
private fun OverlayPanel(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .4f)).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
        Surface(Modifier.widthIn(max = 360.dp).fillMaxWidth(.9f).heightIn(max = 620.dp)
            .pointerInput(Unit) { detectTapGestures(onTap = {}) }, shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 12.dp) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                content()
            }
        }
    }
}

@Composable
private fun HomeMenu(state: LauncherState) {
    OverlayPanel("Home screen", { state.homeMenu = false }) {
        TextButton(onClick = { state.homeMenu = false; state.editingWorkspace = true }) { HuiSymbol("edit"); Spacer(Modifier.width(12.dp)); Text("Edit layout") }
        TextButton(onClick = { state.show(LauncherSurface.WALLPAPER) }) { HuiSymbol("palette"); Spacer(Modifier.width(12.dp)); Text("Wallpaper & style") }
        TextButton(onClick = { state.show(LauncherSurface.HOME_SETTINGS) }) { HuiSymbol("settings"); Spacer(Modifier.width(12.dp)); Text("Home settings") }
        TextButton(onClick = { state.show(LauncherSurface.WIDGETS) }) { HuiSymbol("widgets"); Spacer(Modifier.width(12.dp)); Text("Widgets") }
        TextButton(onClick = { state.show(LauncherSurface.ALL_APPS) }) { HuiSymbol("apps"); Spacer(Modifier.width(12.dp)); Text("All apps") }
        TextButton(onClick = { state.homeMenu = false }) { Text("Done") }
    }
}

@Composable
private fun Overview(state: LauncherState, appContent: (@Composable (LauncherApp) -> Unit)?, taskText: (String) -> String) {
    var review by remember { mutableStateOf<TaskReview?>(null) }
    LaunchedEffect(state.overviewActionsOpen) { if (!state.overviewActionsOpen) review = null }
    state.splitCandidate?.let { first ->
        SplitAppPicker(state, first)
        return
    }
    val tasks = state.recentApps.toList()
    val pager = rememberPagerState { tasks.size }
    BoxWithConstraints(Modifier.fillMaxSize().padding(top = 52.dp, bottom = 36.dp)) {
        val gutter = if (maxWidth > 320.dp) (maxWidth - OverviewTokens.taskCardWidth) / 2 else 16.dp
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (tasks.isEmpty()) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier.size(OverviewTokens.emptyMessageBackgroundSize),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.25f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                HuiSymbol(
                                    name = "history",
                                    size = OverviewTokens.emptyMessageIconSize,
                                    tint = Color.White.copy(alpha = 0.8f),
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "No recent apps",
                            color = Color.White,
                            fontSize = OverviewTokens.EMPTY_MESSAGE_TEXT_SP.sp,
                        )
                    }
                }
            } else {
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
                    contentPadding = PaddingValues(horizontal = gutter),
                    pageSpacing = OverviewTokens.pageSpacing,
                    key = { tasks[it] },
                ) { page ->
                    RecentTask(LauncherApps.get(tasks[page]), state, appContent, taskText) {
                        review = it
                        state.overviewActionsOpen = true
                    }
                }
            }
            // Stock recents has no Home button row: Screenshot/Select/Split live
            // under the focused card (RecentTask); Clear all is a text button at
            // the row end (visible with multiple tasks), Resume split likewise.
            Row(
                Modifier.fillMaxWidth().height(OverviewTokens.actionsHeight).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.splitPair != null && appContent != null) {
                    TextButton(onClick = { state.show(LauncherSurface.SPLIT) }) { Text("Resume split") }
                }
                if (tasks.size > 1) {
                    TextButton(onClick = state::clearRecents) { Text("Clear all") }
                }
            }
        }
        if (state.overviewActionsOpen) review?.let { result ->
            OverlayPanel(result.title, { state.overviewActionsOpen = false }) {
                TaskReviewContent(result)
                TextButton(onClick = { state.overviewActionsOpen = false }) { Text("Done") }
            }
        }
    }
}

/** Recents action under the focused card: icon with label beneath, one tap target. */
@Composable
private fun OverviewAction(icon: String, label: String, description: String, onClick: () -> Unit) {
    Column(
        Modifier.clickable(onClick = onClick).semantics { contentDescription = description }.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HuiSymbol(icon, size = 24.dp, tint = Color.White)
        Text(label, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

@Composable
private fun RecentTask(
    app: LauncherApp, state: LauncherState, appContent: (@Composable (LauncherApp) -> Unit)?,
    taskText: (String) -> String, onReview: (TaskReview) -> Unit,
) {
    var lift by remember(app.id) { mutableStateOf(0f) }
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var taskMenu by remember { mutableStateOf(false) }
    val animatedLift by animateFloatAsState(
        targetValue = lift,
        animationSpec = HuiMotionTokens.expressiveSpring(
            dampingRatio = OverviewTokens.DISMISS_TASK_DAMPING,
            stiffness = OverviewTokens.DISMISS_TASK_STIFFNESS,
            animScale = LocalAnimScale.current,
        ),
        label = "recentTaskDismiss",
    )
    Column(Modifier.fillMaxSize().padding(vertical = OverviewTokens.taskCardMargin), horizontalAlignment = Alignment.CenterHorizontally) {
        // Reference task header: the bare app icon above the card (no label pill).
        Box(
            Modifier.clickable { if (appContent != null) taskMenu = true else state.launch(app.id) }
                .semantics { contentDescription = "Task actions for ${app.label}" },
        ) {
            AppCell(app, state, showLabel = false, iconSize = OverviewTokens.taskHeaderIconSize, interactive = false)
        }
        Spacer(Modifier.height(8.dp))
        Surface(Modifier.width(OverviewTokens.taskCardWidth).aspectRatio(OverviewTokens.TASK_CARD_ASPECT).graphicsLayer {
            translationY = animatedLift
            alpha = (1f + animatedLift / 360.dp.toPx()).coerceIn(0f, 1f)
        }.pointerInput(app.id, state) {
            detectVerticalDragGestures(onDragStart = { lift = 0f },
                onDragCancel = { lift = 0f },
                onDragEnd = { if (lift < -72.dp.toPx()) state.removeRecent(app.id); lift = 0f },
                onVerticalDrag = { change, amount -> lift = (lift + amount).coerceAtMost(0f); change.consume() })
        }.semantics { contentDescription = "Open ${app.label} task" }.clickable { state.launch(app.id) },
            shape = RoundedCornerShape(OverviewTokens.actionsButtonRadius), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            if (appContent != null) Box(Modifier.fillMaxSize().drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            }) { LiveTaskPreview { appContent(app) } }
            else Box(contentAlignment = Alignment.Center) {
                HuiSymbol(app.symbol, size = 64.dp, tint = MaterialTheme.colorScheme.primary)
            }
        }
        // Reference actions under the focused card: Screenshot / Select /
        // Split screen icon+label pairs (dismissal is swipe-up, no Close button).
        Row(
            Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(36.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            fun captureScreenshot() {
                scope.launch {
                    try {
                        onReview(TaskReview.Image(app.label, layer.toImageBitmap()))
                    } catch (_: IllegalStateException) {
                        onReview(TaskReview.Error(app.label, "This task preview could not be captured"))
                    }
                }
            }
            OverviewAction("screenshot", "Screenshot", "Screenshot") { captureScreenshot() }
            OverviewAction("select_all", "Select", "Select") {
                onReview(TaskReview.TextSelection(app.label, taskText(app.id)))
            }
            if (appContent != null) {
                OverviewAction("splitscreen", "Split screen", "Split screen") { state.beginSplit(app.id) }
                Box {
                    IconButton(onClick = { taskMenu = true },
                        modifier = Modifier.semantics { contentDescription = "Task actions for ${app.label}" }) {
                        HuiSymbol("more_vert", tint = Color.White)
                    }
                    DropdownMenu(taskMenu, { taskMenu = false }) {
                        DropdownMenuItem(text = { Text("Screenshot") }, onClick = {
                            taskMenu = false
                            captureScreenshot()
                        })
                        DropdownMenuItem(text = { Text("Select text") }, onClick = {
                            taskMenu = false
                            onReview(TaskReview.TextSelection(app.label, taskText(app.id)))
                        })
                        DropdownMenuItem(text = { Text("Split screen") }, onClick = {
                            taskMenu = false
                            state.beginSplit(app.id)
                        })
                        DropdownMenuItem(text = { Text("Bubble") }, onClick = {
                            taskMenu = false
                            state.toggleBubble(app.id)
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLanding(state: LauncherState) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 28.dp).padding(top = 76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val app = state.activeApp
            HuiSymbol(app?.symbol ?: "apps", size = 64.dp, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(24.dp))
            Text(app?.label ?: "App", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(16.dp))
            Text("App screens are being ported in Section F.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            if (app?.id == "settings") FilledTonalButton(onClick = { state.show(LauncherSurface.HOME_SETTINGS) }) { Text("Home settings") }
            TextButton(onClick = { state.home() }) { Text("Back to Home") }
        }
    }
}

@Composable
private fun SettingsPage(title: String, state: LauncherState, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(top = 40.dp, bottom = 36.dp).verticalScroll(rememberScrollState())) {
            TextButton(onClick = { state.home() }) { HuiSymbol("arrow_back"); Spacer(Modifier.width(8.dp)); Text("Home") }
            Text(title, Modifier.padding(horizontal = 24.dp, vertical = 24.dp), style = MaterialTheme.typography.headlineLarge)
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable { onChange(!checked) }.padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked, onChange, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun HomeSettings(state: LauncherState) = SettingsPage("Home settings", state) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            ToggleRow("Notification dots", state.notificationDots) { state.notificationDots = it }
            HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.outlineVariant)
            ToggleRow("Suggestions in All apps", state.suggestions) { state.suggestions = it }
            HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.outlineVariant)
            ToggleRow("Allow Home screen rotation", state.autoRotateHome) { state.autoRotateHome = it }
            HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.outlineVariant)
            ToggleRow("Dark theme", state.darkTheme) { state.darkTheme = it }
        }
    }
    Spacer(Modifier.height(16.dp))
    FilledTonalButton(
        onClick = { state.show(LauncherSurface.WALLPAPER) },
        modifier = Modifier.padding(horizontal = 20.dp),
    ) {
        HuiSymbol("palette", size = 18.dp)
        Spacer(Modifier.width(8.dp))
        Text("Wallpaper & style")
    }
}

@Composable
private fun WallpaperSettings(state: LauncherState) = SettingsPage("Wallpaper & style", state) {
    var previewTab by remember { mutableStateOf(0) }
    val paletteSeeds = remember(state.wallpaper) {
        when (state.wallpaper) {
            0 -> listOf(Color(0xFF4C5E8B), Color(0xFF6B8DAB), Color(0xFF384F68), Color(0xFFD5E3FF))
            2 -> com.hui.launcher.tokens.WallpaperTokens.darkPaletteSeeds
            else -> listOf(Color(0xFF4B6656), Color(0xFF799888), Color(0xFF263E35), Color(0xFFD2E8D8))
        }
    }

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("Home screen", "Lock screen").forEachIndexed { idx, label ->
            FilterChip(
                selected = previewTab == idx,
                onClick = { previewTab = idx },
                label = { Text(label) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(3) { style ->
            val selected = state.wallpaper == style
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp)) else Modifier)
                        .clickable { state.wallpaper = style },
                ) {
                    ParallaxWallpaper(style, 0f, 1, 0f, false, Modifier.fillMaxSize())
                    if (previewTab == 1) {
                        Text(
                            text = state.timeLabel,
                            color = Color.White,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Light,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 28.dp),
                        )
                    } else {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
                                .fillMaxWidth()
                                .height(20.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f)),
                        )
                    }
                }
                TextButton(onClick = { state.wallpaper = style }) { Text(if (selected) "Selected" else "Select") }
            }
        }
    }
    Text("Color palette", Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
    Row(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        paletteSeeds.forEachIndexed { idx, swatch ->
            val active = state.colorPaletteVariant == idx
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .then(if (active) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                    .semantics { contentDescription = "Palette ${idx + 1}" }
                    .clickable { state.colorPaletteVariant = idx },
                contentAlignment = Alignment.Center,
            ) {
                if (active) HuiSymbol("check", size = 18.dp, tint = Color.White)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            ToggleRow("Themed icons", state.themedIcons) { state.themedIcons = it }
            HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.outlineVariant)
            ToggleRow("Dark theme", state.darkTheme) { state.darkTheme = it }
        }
    }
    Text("App grid", Modifier.padding(24.dp), style = MaterialTheme.typography.titleLarge)
    Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf("4_by_4" to "4 × 4", "5_by_5" to "5 × 5").forEach { (name, label) ->
            FilterChip(state.gridName == name, { state.gridName = name }, label = { Text(label) })
        }
    }
    if (state.gridName == "4_by_4" && state.widgets.any { it.column + it.spanX > 4 || it.row + it.spanY > 2 }) {
        Text("Some widgets need the 5 × 5 grid. Their placement is saved and will return when you switch back.",
            Modifier.padding(24.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
