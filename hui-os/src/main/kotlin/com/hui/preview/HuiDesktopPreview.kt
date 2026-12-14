@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.hui.api.RadioTech
import com.hui.render.HuiHeadlessHost
import com.hui.state.HuiOsState
import com.hui.theme.ColdStartFontManager
import com.hui.theme.M3SeedEngine
import com.hui.ui.HuiPhoneScreen

fun main() {
    ColdStartFontManager.initialize()
    application {
        val windowState = rememberWindowState(width = 1040.dp, height = 880.dp)
        val osState = remember { HuiOsState() }

        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = "HUI (HelloUI) Prototype · Android 16 Compose + Skia",
            onPreviewKeyEvent = { ev ->
                if (ev.type == KeyEventType.KeyDown) {
                    when (ev.key) {
                        Key.Escape -> { osState.navigateBack(); true }
                        Key.MoveHome -> { osState.goHome(); true }
                        Key.F1 -> { osState.shadeExpanded = !osState.shadeExpanded; true }
                        Key.F2 -> { osState.recentsOpen = !osState.recentsOpen; true }
                        Key.PageUp -> { osState.hwVolumeUp(); true }
                        Key.PageDown -> { osState.hwVolumeDown(); true }
                        else -> false
                    }
                } else false
            },
        ) {
            val benchScheme = M3SeedEngine.generateScheme(Color(0xFF0B57D0), dark = false)
            MaterialExpressiveTheme(
                colorScheme = benchScheme,
                motionScheme = MotionScheme.expressive(),
                typography = ColdStartFontManager.createTypography(),
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFEEF1F6),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Top,
                    ) {
                        PhoneHardwareColumn(osState)
                        WorkbenchColumn(osState)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhoneHardwareColumn(state: HuiOsState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.padding(end = 6.dp)) {
            Box(
                modifier = Modifier
                    .width(376.dp)
                    .height(770.dp)
                    .background(Color(0xFF18181B), RoundedCornerShape(46.dp))
                    .border(2.dp, Color(0xFF3F3F46), RoundedCornerShape(46.dp))
                    .padding(10.dp),
            ) {
                HuiPhoneScreen(
                    state = state,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(36.dp)),
                )
            }

            // Physical side buttons with properly clipped shapes
            Surface(
                onClick = { state.hwVolumeUp() },
                shape = RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp),
                color = Color(0xFF52525B),
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = 148.dp).width(4.dp).height(52.dp),
            ) {}
            Surface(
                onClick = { state.hwVolumeDown() },
                shape = RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp),
                color = Color(0xFF52525B),
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = 212.dp).width(4.dp).height(52.dp),
            ) {}
            Surface(
                onClick = { state.hwPower() },
                shape = RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp),
                color = Color(0xFFA1A1AA),
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = 284.dp).width(4.dp).height(64.dp),
            ) {}
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { state.enterBootloader() }, shape = RoundedCornerShape(999.dp)) {
                Text("Power + Vol- (Fastboot)", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(onClick = { state.shadeExpanded = !state.shadeExpanded }, shape = RoundedCornerShape(999.dp)) {
                Text("Quick settings", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(onClick = { state.recentsOpen = !state.recentsOpen }, shape = RoundedCornerShape(999.dp)) {
                Text("Recents", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(onClick = { state.triggerIncomingCall() }, shape = RoundedCornerShape(999.dp)) {
                Text("Incoming call", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkbenchColumn(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom
    var headlessStatus by remember { mutableStateOf("Ready (ImageComposeScene 720x1520 offscreen)") }

    Column(
        modifier = Modifier
            .width(410.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("HUI (HelloUI) Prototype", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                    Text(
                        text = if (state.bootloaderUnlocked) "Unlocked" else "Locked",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.bootloaderUnlocked) Color(0xFFB45309) else cs.primary,
                    )
                }
                Text(
                    text = "Pre-release prototype build · Ported AOSP SystemUI, Settings, Phone, Messages + working swipe gestures (${ColdStartFontManager.fontStatus}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        Surface(shape = RoundedCornerShape(24.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Cellular & battery wiring", style = MaterialTheme.typography.titleMedium)
                    Text("${telecom.tech.shortBadge.ifEmpty { "OFF" }} · ${telecom.signalBars} bars", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                }

                Text("Radio technology", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RadioTech.entries.forEach { tech ->
                        FilterChip(
                            selected = telecom.tech == tech,
                            onClick = { state.setTech(tech) },
                            label = { Text(tech.shortBadge.ifEmpty { "None" }) },
                        )
                    }
                }

                Text("Carrier preset", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("HelloNet", "AeroTel 5G", "Redstone", "northwind-municipal-5g.example").forEach { c ->
                        FilterChip(
                            selected = telecom.carrier == c,
                            onClick = { state.setCarrier(c) },
                            label = { Text(if (c.length > 14) "Long carrier" else c) },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Signal bars: ${telecom.signalBars}/4", style = MaterialTheme.typography.labelSmall)
                        Slider(value = telecom.signalBars.toFloat(), onValueChange = { state.setSignalBars(it.toInt()) }, valueRange = 0f..4f, steps = 3)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Battery: ${state.batteryPct}%", style = MaterialTheme.typography.labelSmall)
                        Slider(value = state.batteryPct.toFloat(), onValueChange = { state.batteryPct = it.toInt() }, valueRange = 5f..100f)
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = telecom.wifiConnected, onClick = { state.setWifi(!telecom.wifiConnected) }, label = { Text("Wi-Fi") })
                    FilterChip(selected = telecom.roaming, onClick = { state.setRoaming(!telecom.roaming) }, label = { Text("Roaming") })
                    FilterChip(selected = state.charging, onClick = { state.charging = !state.charging }, label = { Text("Charging") })
                    FilterChip(selected = state.darkTheme, onClick = { state.darkTheme = !state.darkTheme }, label = { Text("Dark mode") })
                    FilterChip(selected = state.useClassicSignalTriangle, onClick = { state.useClassicSignalTriangle = !state.useClassicSignalTriangle }, label = { Text("AOSP triangle") })
                    OutlinedButton(onClick = { state.triggerIncomingSms() }) { Text("Test SMS") }
                }
            }
        }

        Surface(shape = RoundedCornerShape(24.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Stress-test & Minecraft offscreen host", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("demo" to "Demo data", "worst" to "Worst case", "empty" to "Empty").forEach { (id, lbl) ->
                        FilterChip(selected = state.fixtureMode == id, onClick = { state.loadFixture(id) }, label = { Text(lbl) })
                    }
                }
                Button(
                    onClick = {
                        val t0 = System.nanoTime()
                        val host = HuiHeadlessHost(720, 1520, 2f) { HuiPhoneScreen(state = state) }
                        val img = host.use { it.renderFrame() }
                        val ms = (System.nanoTime() - t0) / 1_000_000.0
                        headlessStatus = "Rendered ${img.width}x${img.height} offscreen ARGB frame in ${"%.1f".format(ms)} ms"
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Test ImageComposeScene offscreen render")
                }
                Text(headlessStatus, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}
