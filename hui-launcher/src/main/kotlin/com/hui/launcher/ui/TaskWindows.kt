package com.hui.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.hui.launcher.*
import com.hui.tokens.type.AndroidDensity
import com.hui.tokens.type.HuiSymbol
import kotlin.math.roundToInt

val LocalSplitPane = compositionLocalOf { false }

/** Recompose the running app model in a scaled viewport, with input routed to the task card. */
@Composable
internal fun LiveTaskPreview(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().clipToBounds().background(MaterialTheme.colorScheme.surfaceContainer)) {
        Layout(
            content = {
                Box(Modifier.fillMaxSize().clearAndSetSemantics { }.onPreviewKeyEvent { true }
                    .focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()) {
                    content()
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, constraints ->
            val width = 400.dp.roundToPx()
            val height = 860.dp.roundToPx()
            val preview = measurables.single().measure(Constraints.fixed(width, height))
            val scale = minOf(constraints.maxWidth.toFloat() / width, constraints.maxHeight.toFloat() / height)
            layout(constraints.maxWidth, constraints.maxHeight) {
                preview.placeWithLayer(
                    ((constraints.maxWidth - width * scale) / 2).roundToInt(),
                    ((constraints.maxHeight - height * scale) / 2).roundToInt(),
                ) {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                }
            }
        }
        // A sibling above the app blocks hit-testing on its controls. The card still sees gestures.
        Box(Modifier.matchParentSize().pointerInput(Unit) {
            awaitPointerEventScope { while (true) awaitPointerEvent() }
        })
    }
}

@Composable
internal fun SplitAppPicker(state: LauncherState, first: String) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(top = 40.dp, bottom = 48.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = state::cancelSplit, modifier = Modifier.semantics { contentDescription = "Cancel split selection" }) {
                    HuiSymbol("arrow_back")
                }
                Text("Choose an app to pair", style = MaterialTheme.typography.titleLarge)
            }
            Text("First app · ${LauncherApps.get(first).label}", Modifier.padding(start = 20.dp, bottom = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            val choices = (state.recentApps + LauncherApps.all.map { it.id }).distinct().filter { it != first }
            LazyColumn {
                items(choices, key = { it }) { id ->
                    val app = LauncherApps.get(id)
                    TextButton(onClick = { state.completeSplit(id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            HuiSymbol(app.symbol, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(16.dp))
                            Text(app.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SplitWorkspace(
    state: LauncherState,
    pair: SplitPair,
    appContent: (@Composable (LauncherApp) -> Unit)?,
    gestureNav: Boolean,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)
        .padding(top = 36.dp, bottom = if (gestureNav) 30.dp else 48.dp)) {
        val horizontal = maxWidth > maxHeight
        val available = with(LocalDensity.current) { ((if (horizontal) maxWidth else maxHeight) - 24.dp).toPx().coerceAtLeast(1f) }
        if (horizontal) {
            Row(Modifier.fillMaxSize()) {
                SplitPane(state, pair.first, Modifier.weight(state.splitFraction), appContent)
                SplitDivider(state, horizontal = true, available)
                SplitPane(state, pair.second, Modifier.weight(1f - state.splitFraction), appContent)
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                SplitPane(state, pair.first, Modifier.weight(state.splitFraction), appContent)
                SplitDivider(state, horizontal = false, available)
                SplitPane(state, pair.second, Modifier.weight(1f - state.splitFraction), appContent)
            }
        }
    }
}

@Composable
private fun SplitPane(
    state: LauncherState,
    id: String,
    modifier: Modifier,
    appContent: (@Composable (LauncherApp) -> Unit)?,
) {
    val app = LauncherApps.get(id)
    val focused = state.focusedPane == id
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds().pointerInput(state, id) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            state.focusPane(id)
        }
    }) {
        val scale = minOf(maxWidth / 320.dp, maxHeight / 390.dp).coerceIn(.55f, 1f)
        val density = LocalDensity.current
        Column(Modifier.fillMaxSize()) {
            Surface(color = if (focused) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(Modifier.fillMaxWidth().height(36.dp).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(app.label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    IconButton(onClick = { state.exitSplit(id) },
                        modifier = Modifier.semantics { contentDescription = "Expand ${app.label}" }) {
                        HuiSymbol("open_in_full", size = 17.dp)
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                CompositionLocalProvider(
                    LocalDensity provides AndroidDensity(density.density * scale, density.fontScale),
                    LocalSplitPane provides true,
                ) {
                    key(id) {
                        if (appContent != null) appContent(app)
                        else Text(app.label, Modifier.padding(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitDivider(state: LauncherState, horizontal: Boolean, available: Float) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dimensions = if (horizontal) Modifier.fillMaxHeight().width(24.dp) else Modifier.fillMaxWidth().height(24.dp)
    Box(dimensions.background(MaterialTheme.colorScheme.surfaceContainerHighest)
        .semantics {
            contentDescription = "Split screen divider"
            progressBarRangeInfo = ProgressBarRangeInfo(state.splitFraction, .3f.. .7f)
            setProgress { state.resizeSplit(it); true }
            customActions = listOf(CustomAccessibilityAction("Reset divider") { state.resizeSplit(.5f); true })
        }
        .pointerInput(state, horizontal, rtl, available) {
            detectDragGestures { change, amount ->
                change.consume()
                val delta = if (horizontal) amount.x * if (rtl) -1 else 1 else amount.y
                state.resizeSplit(state.splitFraction + delta / available)
            }
        }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(if (horizontal) 4.dp else 44.dp, if (horizontal) 44.dp else 4.dp)
            .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
    }
}
