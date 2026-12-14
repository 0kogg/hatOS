@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.hui.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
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
import com.hui.tokens.HuiPlatformTheme
import com.hui.tokens.dimen.UiConfiguration
import com.hui.tokens.type.HuiSymbol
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
    val seed = if (state.wallpaper == 0) Color(0xFF627DAB) else Color(0xFF697D5B)
    HuiPlatformTheme(config.copy(isNightMode = state.darkTheme || config.isNightMode), seedColor = seed, animationScale = animationScale, contrastLevel = contrastLevel) {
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
                val wallpaperProgress by animateFloatAsState(if (state.surface == LauncherSurface.HOME) 1f else 1.07f,
                    HuiMotionTokens.expressiveDefaultSpatial(animScale = animationScale))
                Wallpaper(state.wallpaper, state.page, Modifier.fillMaxSize().graphicsLayer {
                    scaleX = wallpaperProgress; scaleY = wallpaperProgress
                })
                AnimatedContent(state.surface, transitionSpec = {
                    fadeIn(HuiMotionTokens.aospTween(200, animScale = animationScale)) togetherWith
                        fadeOut(HuiMotionTokens.aospTween(150, animScale = animationScale))
                }, label = "launcher surface") { surface ->
                    when (surface) {
                        LauncherSurface.HOME -> Workspace(state, profile, config.isRtl)
                        LauncherSurface.ALL_APPS -> AllApps(state, profile)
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
                if (showStatusBar) StatusBar(state.surface == LauncherSurface.HOME || state.surface == LauncherSurface.OVERVIEW)
                NavigationBar(state, config.gestureNav, onBack)
                if (state.folderOpen) Folder(state, profile)
                if (state.homeMenu) HomeMenu(state)
                state.shortcutsFor?.let { Shortcuts(state, it) }
            }
        }
    }
}

@Composable
private fun Wallpaper(style: Int, page: Int, modifier: Modifier) {
    val pageOffset by animateFloatAsState(page.toFloat(), HuiMotionTokens.expressiveDefaultSpatial(animScale = LocalAnimScale.current))
    Canvas(modifier) {
        val blue = style == 0
        drawRect(Brush.verticalGradient(if (blue) listOf(Color(0xFF142F4B), Color(0xFF6B8DAB), Color(0xFFC0CDD3))
            else listOf(Color(0xFF263E35), Color(0xFF799888), Color(0xFFD2D7B7))))
        val shift = pageOffset * size.width * .08f
        drawCircle(if (blue) Color(0xFF9AAFC7) else Color(0xFFBAC6A3), size.width * .92f,
            Offset(size.width * 1.02f - shift, size.height * .4f))
        drawCircle(Brush.radialGradient(listOf(if (blue) Color(0xFFC3D3E0) else Color(0xFFD8DFBE),
            if (blue) Color(0xFF728FAE) else Color(0xFF7B9881)), center = Offset(size.width * .5f, size.height * .7f), radius = size.height * .6f),
            size.width * 1.22f, Offset(size.width * .02f - shift, size.height * .88f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFF384F68), Color(0xFF162B40))), size.width * .84f,
            Offset(size.width * 1.1f - shift, size.height * 1.02f))
    }
}

@Composable
private fun Workspace(state: LauncherState, profile: LauncherProfile, rtl: Boolean) {
    val density = LocalDensity.current
    fun dp(px: Int) = with(density) { px.toDp() }
    val firstPageCapacity = profile.columns * 2 - 1
    val laterPageCapacity = profile.columns * profile.rows
    val overflowCount = (state.pinnedApps.size - firstPageCapacity).coerceAtLeast(0)
    val pageCount = 2 + (overflowCount + laterPageCapacity - 1) / laterPageCapacity
    val pager = rememberPagerState(initialPage = state.page.coerceIn(0, pageCount - 1), pageCount = { pageCount })
    val scope = rememberCoroutineScope()
    LaunchedEffect(pager.currentPage) { state.page = pager.currentPage }
    Box(Modifier.fillMaxSize().pointerInput(state, state.editingWorkspace) {
        if (state.editingWorkspace) return@pointerInput
        var drag = 0f
        detectVerticalDragGestures(onDragStart = { drag = 0f }, onVerticalDrag = { change, amount ->
            drag += amount; change.consume()
        }, onDragEnd = { if (drag < -64.dp.toPx()) state.show(LauncherSurface.ALL_APPS) })
    }, contentAlignment = AbsoluteAlignment.TopLeft) {
        HorizontalPager(pager, modifier = Modifier.fillMaxSize()) { page ->
            Box(Modifier.fillMaxSize().pointerInput(state) {
                detectTapGestures(onLongPress = { state.homeMenu = true })
            }, contentAlignment = AbsoluteAlignment.TopLeft) {
                if (page == 0) {
                    Column(Modifier.align(Alignment.TopStart).padding(start = dp(profile.workspacePadding.left + profile.cellLayoutPadding.left + profile.insets.left), top = 72.dp)) {
                    Text(state.homeDate, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HuiSymbol("sunny", size = 20.dp, tint = Color(0xFFFFDCA0))
                            Text("  28°", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    state.widgets.filter { it.column + it.spanX <= profile.columns && it.row + it.spanY <= profile.rows - 2 }.forEach { widget ->
                        val cell = profile.widgetCell(widget.column, widget.row, rtl, widget.spanX, widget.spanY)
                        WorkspaceWidgetView(widget, state, profile, rtl, Modifier.absoluteOffset { IntOffset(cell.x, cell.y) }.size(dp(cell.width), dp(cell.height)))
                    }
                    // A local folder is provided for interaction; Pixel default layout assets are not bundled.
                    val folderCell = profile.cell(0, (profile.rows - 2).coerceAtLeast(1), rtl)
                    Box(Modifier.absoluteOffset { IntOffset(folderCell.x, folderCell.y) }.size(dp(folderCell.width), dp(folderCell.height)),
                        contentAlignment = Alignment.Center) {
                        val fLabelSize = with(density) { profile.labelSize.toSp() }
                        val fPad = dp(profile.iconLabelPadding)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(dp(profile.iconSize)), contentAlignment = Alignment.Center) {
                                Surface(Modifier.size(dp(profile.iconSize) * .92f).semantics { contentDescription = "Open ${state.folderName} folder" }
                                    .clickable { state.folderOpen = true }, shape = CircleShape, color = Color(0xDDD6E4EF)) {
                                    Row(Modifier.padding(dp(profile.iconSize) * .12f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                        for (id in state.folderApps.take(2)) {
                                            val app = LauncherApps.get(id)
                                            HuiSymbol(app.symbol, size = dp(profile.iconSize) * .3f, tint = Color(app.color))
                                        }
                                    }
                                }
                            }
                            if (fPad > 0.dp) Spacer(Modifier.height(fPad))
                            Text(state.folderName, color = Color.White, fontSize = fLabelSize, lineHeight = fLabelSize * 1.15f, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    val cells = List(firstPageCapacity) { index ->
                        val onBottomRow = index < profile.columns
                        profile.cell(if (onBottomRow) index else index - profile.columns + 1,
                            if (onBottomRow) profile.rows - 1 else profile.rows - 2, rtl)
                    }
                    state.pinnedApps.take(firstPageCapacity).forEachIndexed { index, id ->
                        key(id) {
                            WorkspacePin(state, id, index, cells[index], profile) { position ->
                                when {
                                    position.y < with(density) { 102.dp.toPx() } &&
                                        position.x in profile.width * .28f..profile.width * .72f -> state.pinnedApps.remove(id)
                                    folderCell.contains(position) -> state.movePinToFolder(id)
                                    else -> {
                                        val target = cells.indexOfFirst { it.contains(position) }
                                        if (target >= 0) state.reorderPinned(id, target.coerceAtMost(state.pinnedApps.lastIndex))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val apps = if (page == 1) LauncherApps.all.take(profile.columns * minOf(3, profile.rows)) else
                        state.pinnedApps.drop(firstPageCapacity + (page - 2) * laterPageCapacity).take(laterPageCapacity).map { LauncherApps.get(it) }
                    apps.forEachIndexed { index, app ->
                        val cell = profile.cell(index % profile.columns, index / profile.columns, rtl)
                            AppCell(app, state, Modifier.absoluteOffset { IntOffset(cell.x, cell.y) }.size(dp(cell.width), dp(cell.height)),
                                iconSize = dp(profile.iconSize), labelSize = with(density) { profile.labelSize.toSp() },
                                labelPadding = dp(profile.iconLabelPadding))
                    }
                }
            }
        }
        if (state.editingWorkspace) {
            Row(Modifier.align(Alignment.TopCenter).padding(top = 42.dp).zIndex(2f),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.errorContainer) {
                    Text("Drop to remove", Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                }
                FilledTonalButton(onClick = { state.editingWorkspace = false }) { Text("Done editing") }
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = if (profile.isVerticalDock) 30.dp else dp(profile.hotseatHeight) + 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(pageCount) { page ->
                Box(Modifier.size(12.dp).clickable { scope.launch { pager.animateScrollToPage(page) } }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White.copy(alpha = if (state.page == page) 1f else .4f)))
                }
            }
        }
        val dock = (if (profile.invariant.grid.hotseat < 5) LauncherApps.dock.filter { it != "maps" } else LauncherApps.dock)
            .take(profile.invariant.grid.hotseat)
        dock.forEachIndexed { index, id ->
            val logical = if (rtl && !profile.isVerticalDock) dock.lastIndex - index else index
            val icon = profile.iconSize
            val dockX = if (profile.isVerticalDock) profile.hotseatLeft + (profile.hotseatWidth - icon) / 2 else
                profile.insets.left + profile.workspaceX.start + logical * (profile.workspaceX.cell + profile.workspaceX.gutter) + (profile.workspaceX.cell - icon) / 2
            val dockY = if (profile.isVerticalDock) profile.hotseatTop + (index * 2 + 1) * profile.hotseatHeight / (dock.size * 2) - icon / 2 else profile.hotseatTop
            AppCell(LauncherApps.get(id), state, Modifier.absoluteOffset { IntOffset(dockX, dockY) }.size(dp(icon)),
                showLabel = false, iconSize = dp(icon))
        }
        if (!profile.isVerticalDock) {
            SearchPill("", { state.show(LauncherSurface.ALL_APPS) }, Modifier
                .absoluteOffset { IntOffset(profile.qsbLeft, profile.qsbTop) }
                .width(dp(profile.qsbWidth))
                .height(dp(profile.qsbHeight)))
        } else {
            IconButton(onClick = { state.show(LauncherSurface.ALL_APPS) }, modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 24.dp)) {
                HuiSymbol("search", tint = Color.White)
            }
        }
    }
}

private fun CellRect.contains(point: Offset) =
    point.x >= x && point.x < x + width && point.y >= y && point.y < y + height

@Composable
private fun WorkspacePin(state: LauncherState, id: String, index: Int, cell: CellRect,
    profile: LauncherProfile, onDrop: (Offset) -> Unit) {
    val density = LocalDensity.current
    val app = LauncherApps.get(id)
    var offset by remember { mutableStateOf(Offset.Zero) }
    val drop by rememberUpdatedState(onDrop)
    val editor = if (state.editingWorkspace) {
        Modifier.pointerInput(id, cell) {
            detectDragGestures(onDragStart = { offset = Offset.Zero },
                onDragCancel = { offset = Offset.Zero },
                onDragEnd = {
                    val point = Offset(cell.x + cell.width / 2f, cell.y + cell.height / 2f) + offset
                    offset = Offset.Zero
                    drop(point)
                },
                onDrag = { change, delta -> change.consume(); offset += delta })
        }.semantics {
            customActions = buildList {
                if (index > 0) add(CustomAccessibilityAction("Move earlier") { state.reorderPinned(id, index - 1); true })
                if (index < state.pinnedApps.lastIndex) add(CustomAccessibilityAction("Move later") { state.reorderPinned(id, index + 1); true })
                add(CustomAccessibilityAction("Move to folder") { state.movePinToFolder(id); true })
                add(CustomAccessibilityAction("Remove pin") { state.pinnedApps.remove(id) })
            }
        }
    } else Modifier
    AppCell(app, state, Modifier.zIndex(if (offset != Offset.Zero) 1f else 0f)
        .absoluteOffset { IntOffset(cell.x, cell.y) }
        .size(with(density) { cell.width.toDp() }, with(density) { cell.height.toDp() })
        .then(editor).graphicsLayer { translationX = offset.x; translationY = offset.y },
        iconSize = with(density) { profile.iconSize.toDp() },
        labelSize = with(density) { profile.labelSize.toSp() },
        labelPadding = with(density) { profile.iconLabelPadding.toDp() },
        interactive = !state.editingWorkspace)
}

@Composable
private fun AppCell(app: LauncherApp, state: LauncherState, modifier: Modifier = Modifier,
    showLabel: Boolean = true, iconSize: Dp = 52.dp, labelSize: TextUnit = 12.sp, labelPadding: Dp = 0.dp,
    labelColor: Color = Color.White, interactive: Boolean = true) {
    Column(modifier.then(if (interactive) Modifier.combinedClickable(onClick = { state.launch(app.id) },
        onLongClick = { state.shortcutsFor = app.id }) else Modifier)
        .semantics { contentDescription = "Open ${app.label}" },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
        Surface(Modifier.size(iconSize * .92f), shape = CircleShape,
            color = if (state.themedIcons) MaterialTheme.colorScheme.primaryContainer else Color(0xFFF1F5FA), shadowElevation = 1.dp) {
            Box(contentAlignment = Alignment.Center) {
                HuiSymbol(app.symbol, size = iconSize * .55f, filled = true,
                    tint = if (state.themedIcons) MaterialTheme.colorScheme.onPrimaryContainer else Color(app.color))
                if (app.id == "messages" && state.notificationDots) Box(Modifier.align(Alignment.TopEnd).padding(5.dp)
                    .size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            }
        }
        }
        if (showLabel) {
            if (labelPadding > 0.dp) Spacer(Modifier.height(labelPadding))
            Text(app.label, color = labelColor, fontSize = labelSize, lineHeight = labelSize * 1.15f,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SearchPill(query: String, onClick: () -> Unit, modifier: Modifier = Modifier, onQuery: ((String) -> Unit)? = null) {
    Surface(modifier.clip(CircleShape).clickable(onClick = onClick), color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = CircleShape) {
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            HuiSymbol("search", size = 25.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            if (onQuery == null) Spacer(Modifier.weight(1f)) else BasicTextField(query, onQuery,
                Modifier.weight(1f).padding(horizontal = 12.dp).semantics { contentDescription = "Search apps" }, singleLine = true,
                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                decorationBox = { inner -> Box { if (query.isEmpty()) Text("Search apps", color = MaterialTheme.colorScheme.onSurfaceVariant); inner() } })
            if (query.isNotEmpty() && onQuery != null) IconButton(onClick = { onQuery("") }) { HuiSymbol("close") }
            else HuiSymbol("mic", size = 22.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AllApps(state: LauncherState, profile: LauncherProfile) {
    val density = LocalDensity.current
    fun dp(px: Int) = with(density) { px.toDp() }
    val groups = state.filteredApps.groupBy { it.label.first().uppercaseChar() }
    val searching = state.query.isNotBlank()
    val grid = key(state.appProfile) { rememberLazyGridState() }
    val scope = rememberCoroutineScope()
    val sectionPositions = buildMap {
        var item = 0
        for ((letter, apps) in groups) {
            put(letter, item)
            item += apps.size + 1
        }
    }
    LaunchedEffect(grid, state.query) { grid.scrollToItem(0) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(top = 48.dp, bottom = 32.dp)) {
            Box(Modifier.pointerInput(state) {
                var drag = 0f
                detectVerticalDragGestures(onDragStart = { drag = 0f }, onVerticalDrag = { change, amount -> drag += amount; change.consume() },
                    onDragEnd = { if (drag > 48.dp.toPx()) state.home() })
            }.padding(horizontal = 24.dp, vertical = 8.dp)) {
                SearchPill(state.query, {}, Modifier.fillMaxWidth().height(52.dp), onQuery = { state.query = it })
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(AppProfile.PERSONAL to "Personal", AppProfile.WORK to "Work").forEach { (appProfile, label) ->
                    FilterChip(state.appProfile == appProfile, { state.selectAppProfile(appProfile) }, label = { Text(label) })
                    Spacer(Modifier.width(8.dp))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { state.selectAppProfile(AppProfile.PRIVATE) },
                    modifier = Modifier.semantics { contentDescription = "Private space" }) { HuiSymbol("lock") }
            }
            if (state.appProfile == AppProfile.PRIVATE) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Private space preview", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = state::togglePrivateSpace) { Text(if (state.privateSpaceOpen) "Hide apps" else "Show apps") }
                }
            }
            if (groups.isEmpty()) {
                val message = if (state.appProfile == AppProfile.PRIVATE && !state.privateSpaceOpen) "Private apps are hidden" else "No apps found"
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                return@Column
            }
            Box(Modifier.fillMaxSize()) {
                val indexed = !searching && sectionPositions.size > 1
                val suggestions = !searching && state.appProfile == AppProfile.PERSONAL && state.suggestions
                LazyVerticalGrid(GridCells.Fixed(profile.columns), Modifier.fillMaxSize(), state = grid,
                    contentPadding = PaddingValues(start = dp(profile.allAppsMetrics.padding.left + profile.insets.left),
                        end = if (indexed) maxOf(38.dp, dp(profile.allAppsMetrics.padding.right + profile.insets.right)) else dp(profile.allAppsMetrics.padding.right + profile.insets.right),
                        top = 8.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(dp(profile.allAppsMetrics.gutterX)),
                    verticalArrangement = Arrangement.spacedBy(dp(profile.allAppsMetrics.gutterY))) {
                    if (suggestions) item(key = "suggestions", span = { GridItemSpan(maxLineSpan) }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            listOf("phone", "messages", "photos", "settings").forEach {
                                AppCell(LauncherApps.get(it), state, Modifier.weight(1f).height(84.dp),
                                    labelColor = MaterialTheme.colorScheme.onSurface, iconSize = 44.dp)
                            }
                        }
                    }
                    if (searching) item(key = "results", span = { GridItemSpan(maxLineSpan) }) {
                        Text("Apps", style = MaterialTheme.typography.titleSmall)
                    }
                    for ((letter, apps) in groups) {
                        if (!searching) item(key = "section-$letter", span = { GridItemSpan(maxLineSpan) }) {
                            Text(letter.toString(), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                        }
                        items(apps, key = { it.id }) { app ->
                            AppCell(app, state, Modifier.fillMaxWidth().heightIn(min = 76.dp),
                                labelColor = MaterialTheme.colorScheme.onSurface, iconSize = dp(profile.allAppsMetrics.iconSizePx))
                        }
                    }
                }
                if (indexed) {
                    AlphabetIndex(sectionPositions.keys.toList(), Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) { letter ->
                        scope.launch { grid.scrollToItem(sectionPositions.getValue(letter) + if (suggestions) 1 else 0) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlphabetIndex(letters: List<Char>, modifier: Modifier, onJump: (Char) -> Unit) {
    var draggingLetter by remember { mutableStateOf<Char?>(null) }
    val jump by rememberUpdatedState(onJump)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        draggingLetter?.let { letter ->
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(letter.toString(), Modifier.padding(14.dp), style = MaterialTheme.typography.titleLarge)
            }
        }
        Column(Modifier.width(30.dp).heightIn(max = 340.dp).pointerInput(letters) {
            fun select(y: Float) {
                val letter = letters[(y / size.height * letters.size).toInt().coerceIn(0, letters.lastIndex)]
                if (draggingLetter != letter) { draggingLetter = letter; jump(letter) }
            }
            detectVerticalDragGestures(onDragStart = { select(it.y) },
                onDragEnd = { draggingLetter = null }, onDragCancel = { draggingLetter = null },
                onVerticalDrag = { change, _ -> select(change.position.y); change.consume() })
        }, horizontalAlignment = Alignment.CenterHorizontally) {
            letters.forEach { letter ->
                Box(Modifier.fillMaxWidth().heightIn(min = 14.dp).weight(1f)
                    .semantics { contentDescription = "Jump to $letter" }.clickable { jump(letter) },
                    contentAlignment = Alignment.Center) {
                    Text(letter.toString(), fontSize = 11.sp, maxLines = 1, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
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
    val tint = if (state.surface == LauncherSurface.HOME || state.surface == LauncherSurface.OVERVIEW) Color.White else MaterialTheme.colorScheme.onSurface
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
                var started = 0L
                detectVerticalDragGestures(onDragStart = { drag = 0f; started = System.nanoTime() }, onVerticalDrag = { change, amount -> drag += amount; change.consume() },
                    onDragEnd = { if (drag < -24.dp.toPx()) {
                        if (state.surface == LauncherSurface.HOME) state.show(LauncherSurface.ALL_APPS)
                        else if (System.nanoTime() - started > 350_000_000L) state.show(LauncherSurface.OVERVIEW)
                        else state.home()
                    } })
            }.pointerInput(state, rtl) {
                var drag = 0f
                detectHorizontalDragGestures(onDragStart = { drag = 0f }, onHorizontalDrag = { change, amount -> drag += amount; change.consume() },
                    onDragEnd = {
                        if (kotlin.math.abs(drag) > 36.dp.toPx()) state.quickSwitch(if ((drag > 0f) != rtl) 1 else -1)
                    })
            }, contentAlignment = Alignment.Center) {
            Box(Modifier.width(108.dp).height(4.dp).clip(CircleShape).background(tint))
        }
    }
}

@Composable
private fun Folder(state: LauncherState, profile: LauncherProfile) {
    OverlayPanel(state.folderName, { state.folderOpen = false }) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.folderApps.isEmpty()) Text("This folder is empty")
                for (row in state.folderApps.toList().chunked(profile.invariant.grid.folderColumns.coerceAtMost(3))) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (id in row) Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            val app = LauncherApps.get(id)
                            AppCell(app, state, Modifier.fillMaxWidth().height(80.dp), iconSize = 42.dp, labelColor = MaterialTheme.colorScheme.onSurface)
                            if (state.editingWorkspace) TextButton(onClick = { state.moveFolderAppToHome(id) },
                                modifier = Modifier.semantics { contentDescription = "Move ${app.label} to Home" }) { Text("Move out") }
                        }
                    }
                }
                OutlinedTextField(state.folderName, { state.folderName = it.take(40) }, label = { Text("Folder name") }, singleLine = true)
                TextButton(onClick = { state.folderOpen = false }) { Text("Done") }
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
private fun Shortcuts(state: LauncherState, id: String) {
    val app = LauncherApps.get(id)
    OverlayPanel(app.label, { state.shortcutsFor = null }) {
        TextButton(onClick = { state.launch(id) }) { Text("Open ${app.label}") }
        TextButton(onClick = { state.pin(id) }) { Text("Add to Home screen") }
        if (id in state.pinnedApps) TextButton(onClick = { state.pinnedApps.remove(id); state.shortcutsFor = null }) { Text("Remove from Home screen") }
        TextButton(onClick = { state.shortcutsFor = null }) { Text("Done") }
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
        val gutter = if (maxWidth > 500.dp) (maxWidth - 320.dp) / 2 else 32.dp
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (tasks.isEmpty()) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text("No recent apps", color = Color.White) }
            } else {
                HorizontalPager(pager, modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
                    contentPadding = PaddingValues(horizontal = gutter), pageSpacing = 12.dp, key = { tasks[it] }) { page ->
                    RecentTask(LauncherApps.get(tasks[page]), state, appContent, taskText) {
                        review = it
                        state.overviewActionsOpen = true
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = state::home) { Text("Home") }
                if (tasks.isNotEmpty()) FilledTonalButton(onClick = state::clearRecents) { Text("Clear all") }
                if (state.splitPair != null && appContent != null) FilledTonalButton(
                    onClick = { state.show(LauncherSurface.SPLIT) },
                ) { Text("Resume split") }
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

@Composable
private fun RecentTask(
    app: LauncherApp, state: LauncherState, appContent: (@Composable (LauncherApp) -> Unit)?,
    taskText: (String) -> String, onReview: (TaskReview) -> Unit,
) {
    var lift by remember(app.id) { mutableStateOf(0f) }
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var taskMenu by remember { mutableStateOf(false) }
    val animatedLift by animateFloatAsState(lift, HuiMotionTokens.expressiveFastSpatial(animScale = LocalAnimScale.current))
    Column(Modifier.fillMaxSize().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                HuiSymbol(app.symbol, size = 20.dp, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(app.label, style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(8.dp))
        Surface(Modifier.fillMaxWidth().weight(1f).graphicsLayer {
            translationY = animatedLift
            alpha = (1f + animatedLift / 360.dp.toPx()).coerceIn(0f, 1f)
        }.pointerInput(app.id, state) {
            detectVerticalDragGestures(onDragStart = { lift = 0f },
                onDragCancel = { lift = 0f },
                onDragEnd = { if (lift < -72.dp.toPx()) state.removeRecent(app.id); lift = 0f },
                onVerticalDrag = { change, amount -> lift = (lift + amount).coerceAtMost(0f); change.consume() })
        }.semantics { contentDescription = "Open ${app.label} task" }.clickable { state.launch(app.id) },
            shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            if (appContent != null) Box(Modifier.fillMaxSize().drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            }) { LiveTaskPreview { appContent(app) } }
            else Box(contentAlignment = Alignment.Center) {
                HuiSymbol(app.symbol, size = 64.dp, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { state.removeRecent(app.id) }) { Text("Close ${app.label}", color = Color.White) }
            if (appContent != null) TextButton(onClick = { state.beginSplit(app.id) }) {
                Text("Split screen", color = Color.White)
            }
            if (appContent != null) Box {
                IconButton(onClick = { taskMenu = true },
                    modifier = Modifier.semantics { contentDescription = "Task actions for ${app.label}" }) {
                    HuiSymbol("more_vert", tint = Color.White)
                }
                DropdownMenu(taskMenu, { taskMenu = false }) {
                    DropdownMenuItem(text = { Text("Screenshot") }, onClick = {
                        taskMenu = false
                        scope.launch {
                            try {
                                onReview(TaskReview.Image(app.label, layer.toImageBitmap()))
                            } catch (_: IllegalStateException) {
                                onReview(TaskReview.Error(app.label, "This task preview could not be captured"))
                            }
                        }
                    })
                    DropdownMenuItem(text = { Text("Select text") }, onClick = {
                        taskMenu = false
                        onReview(TaskReview.TextSelection(app.label, taskText(app.id)))
                    })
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
    ToggleRow("Notification dots", state.notificationDots) { state.notificationDots = it }
    ToggleRow("Suggestions in All apps", state.suggestions) { state.suggestions = it }
    ToggleRow("Dark theme", state.darkTheme) { state.darkTheme = it }
    TextButton(onClick = { state.show(LauncherSurface.WALLPAPER) }, modifier = Modifier.padding(horizontal = 16.dp)) { Text("Wallpaper & style") }
}

@Composable
private fun WallpaperSettings(state: LauncherState) = SettingsPage("Wallpaper & style", state) {
    Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(2) { style ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Wallpaper(style, 0, Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(24.dp)).clickable { state.wallpaper = style })
                TextButton(onClick = { state.wallpaper = style }) { Text(if (state.wallpaper == style) "Selected" else "Select") }
            }
        }
    }
    ToggleRow("Themed icons", state.themedIcons) { state.themedIcons = it }
    ToggleRow("Dark theme", state.darkTheme) { state.darkTheme = it }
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
