@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.hui.launcher.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.launcher.*
import com.hui.launcher.profile.LauncherProfile
import com.hui.tokens.type.HuiSymbol
import kotlin.math.roundToInt

@Composable
internal fun WidgetPicker(state: LauncherState, profile: LauncherProfile) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(top = 40.dp, bottom = 36.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { state.home() }) { HuiSymbol("arrow_back") }
                Text("Widgets", style = MaterialTheme.typography.headlineMedium)
            }
            OutlinedTextField(state.widgetQuery, { state.widgetQuery = it }, label = { Text("Search widgets") }, modifier = Modifier.fillMaxWidth().padding(20.dp), singleLine = true)
            state.widgetMessage?.let { Text(it, Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.error) }
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(WidgetKind.entries.filter { it.title.contains(state.widgetQuery, true) }) { kind ->
                    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                HuiSymbol(kind.symbol)
                                Text("  ${kind.title} · ${kind.minWidth} × ${kind.minHeight}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            }
                            WidgetContent(kind, state, Modifier.fillMaxWidth().height(132.dp).padding(12.dp))
                            FilledTonalButton(onClick = { state.addWidget(kind, profile.columns, profile.rows) }, modifier = Modifier.align(Alignment.End)) { Text("Add to Home") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WorkspaceWidgetView(widget: WorkspaceWidget, state: LauncherState, profile: LauncherProfile, rtl: Boolean, modifier: Modifier) {
    var drag by remember { mutableStateOf(Offset.Zero) }
    var resize by remember { mutableStateOf(Offset.Zero) }
    val selected = state.selectedWidget == widget.id
    val color = MaterialTheme.colorScheme.primary
    Box(modifier.graphicsLayer { translationX = drag.x; translationY = drag.y }) {
        Surface(Modifier.fillMaxSize().padding(6.dp).then(if (selected) Modifier.border(2.dp, color, RoundedCornerShape(28.dp)) else Modifier)
            .pointerInput(widget, profile) {
                detectDragGesturesAfterLongPress(onDragStart = { state.selectedWidget = widget.id; drag = Offset.Zero },
                    onDrag = { event, delta -> event.consume(); drag += delta }, onDragCancel = { drag = Offset.Zero }, onDragEnd = {
                        val dx = (drag.x / (profile.workspaceX.cell + profile.workspaceX.gutter)).roundToInt() * if (rtl) -1 else 1
                        val dy = (drag.y / (profile.workspaceY.cell + profile.workspaceY.gutter)).roundToInt()
                        state.moveWidget(widget.id, widget.column + dx, widget.row + dy, profile.columns, profile.rows)
                        drag = Offset.Zero
                    })
            }.clickable { state.selectedWidget = if (selected) null else widget.id },
            shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .95f)) {
            WidgetContent(widget.kind, state, Modifier.fillMaxSize().padding(16.dp))
        }
        if (selected) {
            IconButton(onClick = { state.widgets.removeAll { it.id == widget.id }; state.selectedWidget = null },
                modifier = Modifier.align(Alignment.TopStart).size(32.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)) { HuiSymbol("close", size = 18.dp) }
            Box(Modifier.align(Alignment.BottomEnd).size(40.dp).clip(CircleShape).background(color)
                .semantics { contentDescription = "Resize ${widget.kind.title} widget; drag to snap to cells" }
                .pointerInput(widget, profile) {
                    detectDragGestures(onDragStart = { resize = Offset.Zero }, onDrag = { event, delta -> event.consume(); resize += delta },
                        onDragCancel = { resize = Offset.Zero }, onDragEnd = {
                            val dx = (resize.x / (profile.workspaceX.cell + profile.workspaceX.gutter)).roundToInt() * if (rtl) -1 else 1
                            val dy = (resize.y / (profile.workspaceY.cell + profile.workspaceY.gutter)).roundToInt()
                            state.resizeWidget(widget.id, widget.spanX + dx, widget.spanY + dy, profile.columns, profile.rows)
                            resize = Offset.Zero
                        })
                }, contentAlignment = Alignment.Center) { HuiSymbol("open_in_full", size = 20.dp, tint = MaterialTheme.colorScheme.onPrimary) }
        }
    }
}

@Composable
private fun WidgetContent(kind: WidgetKind, state: LauncherState, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        when (kind) {
            WidgetKind.CLOCK -> {
                Text(state.timeLabel, fontSize = 40.sp, lineHeight = 44.sp, maxLines = 1)
                Text(state.homeDate, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            WidgetKind.WEATHER -> {
                Row(verticalAlignment = Alignment.CenterVertically) { HuiSymbol("sunny", size = 36.dp); Text(" 28°", fontSize = 32.sp) }
                Text("Sunny · Preview weather", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            WidgetKind.CALENDAR -> {
                HuiSymbol("calendar_month", size = 28.dp)
                Text("Design review", style = MaterialTheme.typography.titleLarge)
                Text("Today · 10:00–10:30", style = MaterialTheme.typography.bodyMedium)
            }
            WidgetKind.MUSIC -> {
                HuiSymbol("music_note", size = 28.dp)
                Text("A quiet afternoon", style = MaterialTheme.typography.titleMedium)
                Text("Local media preview", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
