@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.hui.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import kotlin.math.roundToInt

/**
 * AOSP WidgetsFullSheet bottom sheet + grouped widget cards.
 * Sources (android17-qpr2-release):
 * - packages/apps/Launcher3/res/layout/widget_picker_activity.xml
 * - packages/apps/Launcher3/res/layout/all_apps_bottom_sheet_background.xml
 * - packages/apps/Launcher3/res/values/dimens.xml (widget_picker_*, bottom_sheet_handle_*)
 */
@Composable
internal fun WidgetPicker(state: LauncherState, profile: LauncherProfile) {
    val filtered = remember(state.widgetQuery) {
        WidgetKind.entries.filter { it.title.contains(state.widgetQuery.trim(), ignoreCase = true) }
    }
    var expandedApp by remember { mutableStateOf<WidgetKind?>(WidgetKind.CLOCK) }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .clickable { state.home() },
        )
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 48.dp),
            shape = RoundedCornerShape(
                topStart = WidgetPickerTokens.sheetCornerRadius,
                topEnd = WidgetPickerTokens.sheetCornerRadius,
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(Modifier.fillMaxSize().padding(bottom = 32.dp)) {
                Box(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .width(WidgetPickerTokens.sheetHandleWidth)
                            .height(WidgetPickerTokens.sheetHandleHeight)
                            .clip(RoundedCornerShape(WidgetPickerTokens.sheetHandleCornerRadius))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { state.home() }) { HuiSymbol("arrow_back") }
                    Text(
                        text = "Widgets",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Normal,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                Spacer(Modifier.height(8.dp))
                // Pill search bar matching widget_picker_search_bar_font_size = 20sp
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(AllAppsTokens.searchBarFieldHeight),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HuiSymbol("search", size = 22.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        BasicTextField(
                            value = state.widgetQuery,
                            onValueChange = { state.widgetQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = WidgetPickerTokens.SEARCH_BAR_FONT_SIZE_SP.sp,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = "Search widgets" },
                            decorationBox = { inner ->
                                Box {
                                    if (state.widgetQuery.isEmpty()) {
                                        Text(
                                            text = "Search widgets",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = WidgetPickerTokens.SEARCH_BAR_FONT_SIZE_SP.sp,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                        if (state.widgetQuery.isNotEmpty()) {
                            IconButton(onClick = { state.widgetQuery = "" }, modifier = Modifier.size(32.dp)) {
                                HuiSymbol("close", size = 18.dp)
                            }
                        }
                    }
                }
                state.widgetMessage?.let {
                    Text(it, Modifier.padding(horizontal = 20.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.error)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.widgetQuery.isBlank()) {
                        item(key = "recommended-header") {
                            Text(
                                text = "Suggested widgets",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                        item(key = "recommended-row") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(vertical = 4.dp),
                            ) {
                                items(WidgetKind.entries.take(3), key = { "rec-${it.name}" }) { kind ->
                                    Surface(
                                        modifier = Modifier.width(210.dp),
                                        shape = RoundedCornerShape(24.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ) {
                                        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "${kind.title} · ${kind.minWidth} × ${kind.minHeight}",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.fillMaxWidth().height(92.dp),
                                            ) {
                                                WidgetContent(kind, state, Modifier.fillMaxSize().padding(10.dp))
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            FilledTonalButton(
                                                onClick = { state.addWidget(kind, profile.columns, profile.rows) },
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text("Add")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(filtered, key = { it.name }) { kind ->
                        val expanded = state.widgetQuery.isNotBlank() || expandedApp == kind
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedApp = if (expandedApp == kind) null else kind }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        modifier = Modifier.size(36.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) { HuiSymbol(kind.symbol, size = 20.dp) }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = kind.title,
                                            fontSize = WidgetPickerTokens.HEADER_APP_TITLE_SIZE_SP.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = "1 widget · ${kind.minWidth} × ${kind.minHeight}",
                                            fontSize = WidgetPickerTokens.HEADER_APP_SUBTITLE_SIZE_SP.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    HuiSymbol(if (expanded) "expand_less" else "expand_more", size = 22.dp)
                                }
                                AnimatedVisibility(visible = expanded) {
                                    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.fillMaxWidth().height(116.dp),
                                        ) {
                                            WidgetContent(kind, state, Modifier.fillMaxSize().padding(14.dp))
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        FilledTonalButton(
                                            onClick = { state.addWidget(kind, profile.columns, profile.rows) },
                                            modifier = Modifier.align(Alignment.End),
                                        ) {
                                            Text("Add to Home")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Workspace widget host view + AOSP AppWidgetResizeFrameCompose outline/handles.
 */
@Composable
internal fun WorkspaceWidgetView(
    widget: WorkspaceWidget,
    state: LauncherState,
    profile: LauncherProfile,
    rtl: Boolean,
    modifier: Modifier,
) {
    var drag by remember { mutableStateOf(Offset.Zero) }
    var resize by remember { mutableStateOf(Offset.Zero) }
    val selected = state.selectedWidget == widget.id
    val frameColor = MaterialTheme.colorScheme.primary

    Box(modifier.graphicsLayer { translationX = drag.x; translationY = drag.y }) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .then(if (selected) Modifier.border(2.dp, frameColor, RoundedCornerShape(28.dp)) else Modifier)
                .pointerInput(widget, profile) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { state.selectedWidget = widget.id; drag = Offset.Zero },
                        onDrag = { event, delta -> event.consume(); drag += delta },
                        onDragCancel = { drag = Offset.Zero },
                        onDragEnd = {
                            val dx = (drag.x / (profile.workspaceX.cell + profile.workspaceX.gutter)).roundToInt() * if (rtl) -1 else 1
                            val dy = (drag.y / (profile.workspaceY.cell + profile.workspaceY.gutter)).roundToInt()
                            state.moveWidget(widget.id, widget.column + dx, widget.row + dy, profile.columns, profile.rows)
                            drag = Offset.Zero
                        },
                    )
                }
                .clickable { state.selectedWidget = if (selected) null else widget.id },
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            WidgetContent(widget.kind, state, Modifier.fillMaxSize().padding(14.dp))
        }
        if (selected) {
            // Top / Left / Right directional resize edge dots from AppWidgetResizeFrame
            Box(Modifier.align(Alignment.TopCenter).offset(y = (-6).dp).size(12.dp).clip(CircleShape).background(frameColor))
            Box(Modifier.align(Alignment.CenterStart).offset(x = (-6).dp).size(12.dp).clip(CircleShape).background(frameColor))
            Box(Modifier.align(Alignment.BottomCenter).offset(y = 6.dp).size(12.dp).clip(CircleShape).background(frameColor))
            IconButton(
                onClick = { state.widgets.removeAll { it.id == widget.id }; state.selectedWidget = null },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
            ) {
                HuiSymbol("close", size = 18.dp, tint = MaterialTheme.colorScheme.onSurface)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(frameColor)
                    .semantics { contentDescription = "Resize ${widget.kind.title} widget; drag to snap to cells" }
                    .pointerInput(widget, profile) {
                        detectDragGestures(
                            onDragStart = { resize = Offset.Zero },
                            onDrag = { event, delta -> event.consume(); resize += delta },
                            onDragCancel = { resize = Offset.Zero },
                            onDragEnd = {
                                val dx = (resize.x / (profile.workspaceX.cell + profile.workspaceX.gutter)).roundToInt() * if (rtl) -1 else 1
                                val dy = (resize.y / (profile.workspaceY.cell + profile.workspaceY.gutter)).roundToInt()
                                state.resizeWidget(widget.id, widget.spanX + dx, widget.spanY + dy, profile.columns, profile.rows)
                                resize = Offset.Zero
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                HuiSymbol("open_in_full", size = 20.dp, tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
private fun WidgetContent(kind: WidgetKind, state: LauncherState, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        when (kind) {
            WidgetKind.CLOCK -> {
                Text(state.timeLabel, fontSize = 38.sp, lineHeight = 42.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(state.homeDate, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            WidgetKind.WEATHER -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HuiSymbol("sunny", size = 32.dp, filled = true)
                    Text(" 28°", fontSize = 30.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
                Text("Sunny · Preview weather", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            WidgetKind.CALENDAR -> {
                HuiSymbol("calendar_month", size = 26.dp, filled = true)
                Text("Design review", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Today · 10:00–10:30", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            WidgetKind.MUSIC -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HuiSymbol("music_note", size = 24.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("A quiet afternoon", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("Local media preview", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
