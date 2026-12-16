@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.hui.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.launcher.*
import com.hui.launcher.profile.LauncherProfile
import com.hui.launcher.tokens.AllAppsTokens
import com.hui.launcher.tokens.WidgetPickerTokens
import com.hui.tokens.type.HuiSymbol
import kotlinx.coroutines.launch

private data class SettingsSearchHit(val title: String, val subtitle: String, val symbol: String)

private val searchSettingsShortcuts = listOf(
    SettingsSearchHit("Network & internet", "Wi-Fi, mobile data, hotspot", "wifi"),
    SettingsSearchHit("Display & touch", "Dark theme, brightness, smoothness", "brightness_6"),
    SettingsSearchHit("Wallpaper & style", "Colors, themed icons, app grid", "palette"),
    SettingsSearchHit("Sound & vibration", "Volume, haptics, do not disturb", "volume_up"),
    SettingsSearchHit("Battery", "Battery saver, usage details", "battery_full"),
    SettingsSearchHit("About phone", "Aurora 17 QPR2 · Pixel 10", "info"),
)

/**
 * AOSP ActivityAllAppsContainerView + FloatingSearchInputView + PersonalWorkSlidingTabStrip +
 * PrivateProfileManager + RecyclerViewFastScroller + SearchResultsUI.
 *
 * Sources (android17-qpr2-release):
 * - packages/apps/Launcher3/res/layout/{all_apps.xml, all_apps_bottom_sheet_background.xml,
 *   all_apps_fast_scroller.xml, all_apps_personal_work_tabs.xml, floating_search_bar.xml,
 *   private_space_header.xml, search_container_all_apps.xml, all_apps_empty_search.xml}
 * - packages/apps/Launcher3/src/com/android/launcher3/views/RecyclerViewFastScroller.java
 */
@Composable
internal fun AllAppsDrawer(state: LauncherState, profile: LauncherProfile) {
    val density = LocalDensity.current
    fun dp(px: Int) = with(density) { px.toDp() }
    val searching = state.query.isNotBlank()
    val groups = remember(state.filteredApps) {
        state.filteredApps.groupBy { it.label.first().uppercaseChar() }
    }
    val grid = key(state.appProfile) { rememberLazyGridState() }
    val scope = rememberCoroutineScope()
    var workPaused by remember { mutableStateOf(false) }
    var sheetDragY by remember { mutableStateOf(0f) }

    val suggestions = !searching && state.appProfile == AppProfile.PERSONAL && state.suggestions
    // Predicted row content: pinned Launcher3 fills this from the system AppPredictor;
    // the preview equivalent is launch recency (`recentApps`, recorded by `launch()`),
    // falling back to the authored cold-start seed until anything has been launched.
    val predictedIds = (state.recentApps.toList() + listOf("phone", "messages", "photos", "settings"))
        .filter { id -> LauncherApps.all.any { it.id == id } }
        .distinct()
        .take(4)
    val indexed = !searching && groups.size > 1 && state.appProfile == AppProfile.PERSONAL

    val sectionPositions = remember(groups, suggestions) {
        buildMap {
            var item = if (suggestions) 1 else 0
            for ((letter, apps) in groups) {
                put(letter, item)
                item += apps.size + 1
            }
        }
    }
    LaunchedEffect(grid, state.query) { grid.scrollToItem(0) }

    Box(Modifier.fillMaxSize()) {
        // Scrim behind AllApps sheet top margin
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.22f))
                .clickable { state.home() },
        )

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = if (profile.isVerticalDock) AllAppsTokens.sheetTopInsetDock else AllAppsTokens.sheetTopInset)
                .graphicsLayer { translationY = sheetDragY.coerceAtLeast(0f) },
            shape = RoundedCornerShape(topStart = WidgetPickerTokens.sheetCornerRadius, topEnd = WidgetPickerTokens.sheetCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(Modifier.fillMaxSize().padding(bottom = if (profile.isVerticalDock) 28.dp else 32.dp)) {
                // Drag handle & sticky search header supporting downward pull-to-home
                Column(
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(state) {
                            var drag = 0f
                            detectVerticalDragGestures(
                                onDragStart = { drag = 0f; sheetDragY = 0f },
                                onDragCancel = { sheetDragY = 0f },
                                onVerticalDrag = { change, amount ->
                                    drag += amount
                                    sheetDragY = (sheetDragY + amount).coerceAtLeast(0f)
                                    change.consume()
                                },
                                onDragEnd = {
                                    sheetDragY = 0f
                                    if (drag > 48.dp.toPx()) state.home()
                                },
                            )
                        }
                        .padding(horizontal = 16.dp),
                ) {
                    // Pinned bottom_sheet_handle_* metrics (36dp area: 16dp margins + 4dp handle).
                    Box(
                        Modifier.fillMaxWidth()
                            .padding(top = WidgetPickerTokens.sheetHandleMargin, bottom = WidgetPickerTokens.sheetHandleMargin),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .width(WidgetPickerTokens.sheetHandleWidth)
                                .height(WidgetPickerTokens.sheetHandleHeight)
                                .clip(RoundedCornerShape(WidgetPickerTokens.sheetHandleCornerRadius))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                        )
                    }

                    AllAppsSearchField(
                        query = state.query,
                        onQueryChange = { state.query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(AllAppsTokens.searchBarFieldHeight),
                    )
                }

                Spacer(Modifier.height(AllAppsTokens.tabsMarginTop))

                // PersonalWorkSlidingTabStrip + Private profile quick toggle.
                // Pinned shouldShowTabs() == mHasWorkApps: hidden entirely on
                // personal-only devices (single-adapter layout, pinned all_apps_rv_layout).
                if (state.hasWorkProfile) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AllAppsTokens.headerPillHeight)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AllAppsTokens.tabsButtonHorizPadding),
                ) {
                    ProfileTabPill(
                        label = "Personal",
                        selected = state.appProfile == AppProfile.PERSONAL,
                        onClick = { state.selectAppProfile(AppProfile.PERSONAL) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    ProfileTabPill(
                        label = "Work",
                        selected = state.appProfile == AppProfile.WORK,
                        onClick = { state.selectAppProfile(AppProfile.WORK) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    Spacer(Modifier.width(4.dp))
                    FilledTonalIconButton(
                        onClick = { state.selectAppProfile(AppProfile.PRIVATE) },
                        modifier = Modifier
                            .size(AllAppsTokens.headerPillHeight)
                            .semantics { contentDescription = "Private space" },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (state.appProfile == AppProfile.PRIVATE) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                        ),
                    ) {
                        HuiSymbol(if (state.privateSpaceOpen) "lock_open" else "lock", size = 20.dp)
                    }
                }

                Spacer(Modifier.height(6.dp))
                }

                if (state.appProfile == AppProfile.WORK) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HuiSymbol("work", size = 20.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (workPaused) "Work apps paused" else "Work profile active",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { workPaused = !workPaused }) {
                                Text(if (workPaused) "Turn on" else "Pause")
                            }
                        }
                    }
                }

                if (state.appProfile == AppProfile.PRIVATE) {
                    PrivateSpaceHeaderCard(
                        unlocked = state.privateSpaceOpen,
                        onToggle = state::togglePrivateSpace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }

                if (state.appProfile == AppProfile.WORK && workPaused) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                            HuiSymbol("work_off", size = 48.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            Text("Work apps are paused", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Turn on work profile above to access work calendar, contacts, files and mail.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    return@Column
                }

                if (searching) {
                    AllAppsSearchResults(
                        query = state.query,
                        matchingApps = state.filteredApps,
                        state = state,
                        profile = profile,
                    )
                    return@Column
                }

                if (groups.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (state.appProfile == AppProfile.PRIVATE && !state.privateSpaceOpen) {
                                "Private apps are hidden"
                            } else {
                                "No apps found"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    return@Column
                }

                Box(Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(profile.columns),
                        modifier = Modifier.fillMaxSize(),
                        state = grid,
                        contentPadding = PaddingValues(
                            start = dp(profile.allAppsMetrics.padding.left + profile.insets.left),
                            end = if (indexed) {
                                maxOf(AllAppsTokens.fastScrollWidth, dp(profile.allAppsMetrics.padding.right + profile.insets.right))
                            } else {
                                dp(profile.allAppsMetrics.padding.right + profile.insets.right)
                            },
                            top = 8.dp,
                            bottom = 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(dp(profile.allAppsMetrics.gutterX)),
                        verticalArrangement = Arrangement.spacedBy(dp(profile.allAppsMetrics.gutterY)),
                    ) {
                        if (suggestions) {
                            item(key = "suggestions", span = { GridItemSpan(maxLineSpan) }) {
                                Column(Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = AllAppsTokens.predictedIconVerticalPadding),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                    ) {
                                        predictedIds.forEach { id ->
                                            AppCell(
                                                app = LauncherApps.get(id),
                                                state = state,
                                                modifier = Modifier.weight(1f).height(84.dp),
                                                iconSize = dp(profile.allAppsMetrics.iconSizePx).coerceAtMost(54.dp),
                                                labelColor = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = AllAppsTokens.dividerMarginVertical),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            Modifier
                                                .width(AllAppsTokens.dividerWidth)
                                                .height(AllAppsTokens.dividerHeight)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.outlineVariant),
                                        )
                                    }
                                }
                            }
                        }

                        for ((letter, apps) in groups) {
                            item(key = "section-$letter", span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = letter.toString(),
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                )
                            }
                            items(apps, key = { it.id }) { app ->
                                AppCell(
                                    app = app,
                                    state = state,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp),
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    iconSize = dp(profile.allAppsMetrics.iconSizePx),
                                )
                            }
                        }

                        if (state.appProfile == AppProfile.PERSONAL) {
                            item(key = "ps-inline", span = { GridItemSpan(maxLineSpan) }) {
                                PrivateSpaceHeaderCard(
                                    unlocked = state.privateSpaceOpen,
                                    onToggle = {
                                        state.selectAppProfile(AppProfile.PRIVATE)
                                        state.togglePrivateSpace()
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                )
                            }
                        }
                    }

                    if (indexed) {
                        AospFastScrollerRail(
                            letters = sectionPositions.keys.toList(),
                            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                            onJump = { letter ->
                                sectionPositions[letter]?.let { idx -> scope.launch { grid.scrollToItem(idx) } }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllAppsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HuiSymbol("search", size = 24.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
                    .semantics { contentDescription = "Search apps" },
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) {
                            Text("Search apps", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(36.dp)) {
                    HuiSymbol("close", size = 20.dp)
                }
            } else {
                HuiSymbol("mic", size = 22.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ProfileTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(AllAppsTokens.headerPillCornerRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(AllAppsTokens.headerPillCornerRadius),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PrivateSpaceHeaderCard(
    unlocked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(AllAppsTokens.privateSpaceHeaderHeight),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = AllAppsTokens.privateSpaceHeaderMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Private",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
                Text(
                    text = if (unlocked) "Unlocked · Tap to lock hidden apps" else "Private space locked",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .height(AllAppsTokens.privateSpaceButtonHeight)
                    .clip(RoundedCornerShape(AllAppsTokens.privateSpaceLockCornerRadius))
                    .clickable(onClick = onToggle),
                shape = RoundedCornerShape(AllAppsTokens.privateSpaceLockCornerRadius),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HuiSymbol(if (unlocked) "lock" else "lock_open", size = AllAppsTokens.privateSpaceLockIconSize)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (unlocked) "Hide apps" else "Show apps",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun AllAppsSearchResults(
    query: String,
    matchingApps: List<LauncherApp>,
    state: LauncherState,
    profile: LauncherProfile,
) {
    val density = LocalDensity.current
    fun dp(px: Int) = with(density) { px.toDp() }
    val trimmed = query.trim()
    val settingsHits = remember(trimmed) {
        searchSettingsShortcuts.filter {
            it.title.contains(trimmed, ignoreCase = true) || it.subtitle.contains(trimmed, ignoreCase = true)
        }
    }

    if (matchingApps.isEmpty() && settingsHits.isEmpty()) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = AllAppsTokens.emptySearchTopOffset, start = 24.dp, end = 24.dp),
            contentAlignment = Alignment.TopStart,
        ) {
            Text(
                text = "No apps found matching \"$trimmed\"",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.outline,
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(profile.columns),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = dp(profile.allAppsMetrics.padding.left + profile.insets.left),
            vertical = 12.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(dp(profile.allAppsMetrics.gutterX)),
        verticalArrangement = Arrangement.spacedBy(dp(profile.allAppsMetrics.gutterY)),
    ) {
        if (matchingApps.isNotEmpty()) {
            item(key = "apps-hdr", span = { GridItemSpan(maxLineSpan) }) {
                Text("Apps", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            items(matchingApps, key = { "hit-${it.id}" }) { app ->
                AppCell(
                    app = app,
                    state = state,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp),
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    iconSize = dp(profile.allAppsMetrics.iconSizePx),
                )
            }
        }
        if (settingsHits.isNotEmpty()) {
            item(key = "settings-hdr", span = { GridItemSpan(maxLineSpan) }) {
                Text("Settings shortcuts", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            settingsHits.forEachIndexed { idx, hit ->
                item(key = "setting-${hit.title}", span = { GridItemSpan(maxLineSpan) }) {
                    val topR = if (idx == 0) AllAppsTokens.resultGroupRadius else AllAppsTokens.resultItemRadius
                    val botR = if (idx == settingsHits.lastIndex) AllAppsTokens.resultGroupRadius else AllAppsTokens.resultItemRadius
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = topR, topEnd = topR, bottomStart = botR, bottomEnd = botR))
                            .clickable { state.launch("settings") },
                        shape = RoundedCornerShape(topStart = topR, topEnd = topR, bottomStart = botR, bottomEnd = botR),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            HuiSymbol(hit.symbol, size = 22.dp, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(hit.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                                Text(hit.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        item(key = "web-search", span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AllAppsTokens.resultGroupRadius))
                    .clickable { state.launch("browser") },
                shape = RoundedCornerShape(AllAppsTokens.resultGroupRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    HuiSymbol("search", size = 22.dp, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text("Search web for \"$trimmed\"", style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun AospFastScrollerRail(
    letters: List<Char>,
    modifier: Modifier = Modifier,
    onJump: (Char) -> Unit,
) {
    var draggingLetter by remember { mutableStateOf<Char?>(null) }
    val jump by rememberUpdatedState(onJump)

    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        draggingLetter?.let { letter ->
            Surface(
                modifier = Modifier
                    .widthIn(min = AllAppsTokens.fastScrollPopupWidth)
                    .height(AllAppsTokens.fastScrollPopupHeight)
                    .padding(end = AllAppsTokens.fastScrollPopupMargin),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 32.dp, bottomEnd = 6.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shadowElevation = 4.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = letter.toString(),
                        fontSize = AllAppsTokens.FASTSCROLL_POPUP_TEXT_DP.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .width(AllAppsTokens.fastScrollWidth)
                .heightIn(max = 360.dp)
                .pointerInput(letters) {
                    fun select(y: Float) {
                        val letter = letters[(y / size.height * letters.size).toInt().coerceIn(0, letters.lastIndex)]
                        if (draggingLetter != letter) {
                            draggingLetter = letter
                            jump(letter)
                        }
                    }
                    detectVerticalDragGestures(
                        onDragStart = { select(it.y) },
                        onDragEnd = { draggingLetter = null },
                        onDragCancel = { draggingLetter = null },
                        onVerticalDrag = { change, _ -> select(change.position.y); change.consume() },
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEach { letter ->
                val active = draggingLetter == letter
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 16.dp)
                        .weight(1f)
                        .semantics { contentDescription = "Jump to $letter" }
                        .clickable { jump(letter) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = letter.toString(),
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
