package com.hui.ui.apps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.api.RadioTech
import com.hui.state.HuiOsState
import com.hui.state.KeepNoteItem
import com.hui.theme.ColdStartFontManager
import com.hui.theme.MaterialSymbol
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun NetMonsterApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom
    val rsrp = telecom.computedRsrpDbm()
    val strengthFraction = ((rsrp + 135f) / 70f).coerceIn(0.05f, 1f)
    val bandLockUnlocked = state.isModuleActive("netmonster_bandlock")

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("NetMonster", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                Surface(shape = RoundedCornerShape(999.dp), color = if (telecom.tech == RadioTech.SOS || telecom.tech == RadioTech.NONE) cs.errorContainer else cs.primaryContainer) {
                    Text(
                        text = telecom.tech.shortBadge.ifEmpty { "OFFLINE" },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (telecom.tech == RadioTech.SOS || telecom.tech == RadioTech.NONE) cs.onErrorContainer else cs.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$rsrp dBm", style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"), color = cs.primary)
                            Text("${telecom.servingTower} · PCI ${telecom.servingPci}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(cs.secondaryContainer, 135f, 270f, false, style = stroke)
                                drawArc(cs.primary, 135f, 270f * strengthFraction, false, style = stroke)
                            }
                            Text("${telecom.signalBars}/4", style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"))
                        }
                    }
                    Text("Active band: ${telecom.lockedBand ?: telecom.servingBand} · Azimuth ${telecom.sectorAzimuthDeg}°", style = MaterialTheme.typography.bodySmall.copy(fontFamily = ColdStartFontManager.monoFamily))
                }
            }

            Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Band Locking (Root module)", style = MaterialTheme.typography.titleSmall)
                        Text(if (bandLockUnlocked) "ACTIVE (#)" else "LOCKED", style = MaterialTheme.typography.labelSmall.copy(fontFamily = ColdStartFontManager.monoFamily), color = if (bandLockUnlocked) cs.primary else cs.error)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(null to "Auto", "n78 (3500)" to "n78", "B3 (1800)" to "B3", "B8 (900)" to "B8").forEach { (bandVal, label) ->
                            val selected = telecom.lockedBand == bandVal
                            Surface(
                                onClick = {
                                    if (!bandLockUnlocked) {
                                        state.showSnackbar("Enable Bootloader Unlock + HelloSU for Band Lock")
                                    } else {
                                        state.requestRoot("netmonster", "NetMonster", "Lock cellular band $label") {
                                            state.lockBand(bandVal)
                                            state.showSnackbar("Radio band -> $label")
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) cs.primaryContainer else cs.surfaceContainer,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) cs.onPrimaryContainer else cs.onSurface, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                            }
                        }
                    }
                }
            }

            Text("Neighbor cells", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                telecom.neighbors.forEach { n ->
                    Surface(shape = RoundedCornerShape(16.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${n.tech.shortBadge} · ${n.towerName}", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Band ${n.band} · PCI ${n.pci} · ${n.azimuthDeg}°", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            Text("${n.rsrpDbm} dBm", style = MaterialTheme.typography.labelMedium.copy(fontFamily = ColdStartFontManager.monoFamily), color = cs.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpeedtestApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom
    val theoreticalDown = if (telecom.airplaneMode || (!telecom.wifiConnected && !telecom.hasVoiceService)) {
        0f
    } else if (telecom.wifiConnected) {
        612.4f
    } else {
        telecom.tech.baseMbpsDown * (telecom.signalBars / 4f).coerceAtLeast(0.15f)
    }
    val arcRatio = (theoreticalDown / 700f).coerceIn(0f, 1f)

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Speedtest", style = MaterialTheme.typography.headlineSmall)
                Surface(shape = RoundedCornerShape(999.dp), color = cs.secondaryContainer) {
                    Text(if (telecom.wifiConnected && !telecom.airplaneMode) telecom.wifiSsid else telecom.tech.shortBadge.ifEmpty { "Offline" }, style = MaterialTheme.typography.labelSmall, color = cs.onSecondaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
            }

            Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(cs.secondaryContainer, 140f, 260f, false, style = stroke)
                    drawArc(cs.primary, 140f, 260f * arcRatio, false, style = stroke)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${theoreticalDown.roundToInt()}", style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"), color = cs.primary)
                    Text("Mbps download", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceBright, modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Upload", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(if (theoreticalDown == 0f) "0 Mbps" else "${(theoreticalDown * 0.21f).roundToInt()} Mbps", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"))
                    }
                }
                Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceBright, modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Ping", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(if (theoreticalDown == 0f) "—" else "${telecom.tech.baseLatencyMs} ms", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"))
                    }
                }
            }

            Button(
                onClick = {
                    state.measuredDownMbps = theoreticalDown
                    state.measuredUpMbps = theoreticalDown * 0.21f
                    state.measuredPingMs = telecom.tech.baseLatencyMs
                    state.showSnackbar(if (theoreticalDown == 0f) "No active link" else "Sampled ${theoreticalDown.roundToInt()} Mbps")
                },
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                MaterialSymbol("speed", filled = true, size = 20.dp, tint = cs.onPrimary)
                Spacer(Modifier.size(8.dp))
                Text("Run link test")
            }
        }
    }
}

@Composable
fun RootManagerApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MaterialSymbol("admin_panel_settings", filled = true, size = 22.dp, tint = cs.primary)
                    Text("HelloSU", style = MaterialTheme.typography.headlineSmall)
                }
                Surface(shape = RoundedCornerShape(999.dp), color = if (state.rootEnabled) cs.tertiaryContainer else cs.surfaceBright) {
                    Text(
                        text = if (state.rootEnabled) if (state.rootSafeMode) "SAFE MODE" else "ROOT ACTIVE" else "UNROOTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.rootEnabled) cs.onTertiaryContainer else cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            PrimaryTabRow(selectedTabIndex = state.rootTab, containerColor = Color.Transparent, modifier = Modifier.padding(top = 6.dp)) {
                Tab(selected = state.rootTab == 0, onClick = { state.rootTab = 0 }, text = { Text("Status") })
                Tab(selected = state.rootTab == 1, onClick = { state.rootTab = 1 }, text = { Text("Superuser") })
                Tab(selected = state.rootTab == 2, onClick = { state.rootTab = 2 }, text = { Text("Modules") })
            }

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (state.rootTab) {
                    0 -> Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Systemless Environment", style = MaterialTheme.typography.titleMedium)
                            Text("Bootloader: ${if (state.bootloaderUnlocked) "Unlocked" else "Locked"}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            Text("Root daemon: ${if (state.rootEnabled) "HelloSU v2.1" else "Not installed"}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                Button(onClick = { state.enterRecovery() }, modifier = Modifier.weight(1f)) {
                                    Text(if (state.rootEnabled) "Recovery" else "Flash in Recovery")
                                }
                                OutlinedButton(onClick = { state.enterBootloader() }, modifier = Modifier.weight(1f)) {
                                    Text("Fastboot")
                                }
                            }
                        }
                    }
                    1 -> if (state.suLogs.isEmpty()) {
                        Text("No superuser events yet", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    } else {
                        state.suLogs.forEach { log ->
                            Surface(shape = RoundedCornerShape(16.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(log.appTitle, style = MaterialTheme.typography.titleSmall)
                                        Text(log.status, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    }
                                    Text(log.timeLabel, style = MaterialTheme.typography.labelSmall, color = cs.primary)
                                }
                            }
                        }
                    }
                    else -> state.modules.forEach { handle ->
                        val m = handle.manifest
                        val active = state.isModuleActive(m.id)
                        Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(m.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (m.requiresRoot) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = cs.tertiaryContainer) {
                                                Text("ROOT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = cs.onTertiaryContainer, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                            }
                                        }
                                    }
                                    Text("${m.version} · ${m.summary}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(if (active) "Active" else if (handle.enabled) "Needs root" else "Disabled", style = MaterialTheme.typography.labelSmall, color = if (active) cs.primary else cs.onSurfaceVariant)
                                }
                                Switch(checked = handle.enabled, onCheckedChange = { state.toggleModule(m.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TerminalApp(state: HuiOsState) {
    val mono = ColdStartFontManager.monoFamily
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0C0E12)).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("HUI Terminal", fontFamily = mono, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF93C5FD))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("help", "su", "netinfo", "modctl list").forEach { quick ->
                        Surface(onClick = { state.runTerminalCommand(quick) }, shape = RoundedCornerShape(999.dp), color = Color(0xFF1A202C)) {
                            Text(quick, fontFamily = mono, fontSize = 10.sp, color = Color(0xFFE5E7EB), modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            state.terminalLines.forEach { line ->
                Text(
                    text = line.text,
                    fontFamily = mono,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = when {
                        line.isError -> Color(0xFFFCA5A5)
                        line.isCommand -> Color(0xFF6EE7B7)
                        else -> Color(0xFFD1D5DB)
                    },
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                placeholder = { Text("Enter command (help, su, netinfo)", fontFamily = mono, fontSize = 11.sp) },
                modifier = Modifier.weight(1f),
            )
            Button(onClick = {
                state.runTerminalCommand(input)
                input = ""
            }) {
                Text("Run", fontFamily = mono, fontSize = 12.sp)
            }
        }
    }
}

/**
 * Ported AOSP ExactCalculator (dual-line formula + toggleable Scientific Drawer: DEG/RAD, sin, cos, tan, ln, log, π, e, ^, √, x², 1/x).
 */
@Composable
fun CalculatorApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val sciRows = listOf(
        listOf(if (state.calcDegMode) "DEG" else "RAD", "sin", "cos", "tan"),
        listOf("ln", "log", "π", "e"),
        listOf("^", "√", "x²", "1/x"),
    )
    val rows = listOf(
        listOf("AC", "±", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "⌫", "="),
    )

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().height(if (state.calcSciOpen) 132.dp else 172.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    Surface(
                        onClick = { state.calcSciOpen = !state.calcSciOpen },
                        shape = RoundedCornerShape(999.dp),
                        color = if (state.calcSciOpen) cs.primaryContainer else cs.surfaceBright,
                        modifier = Modifier.align(Alignment.TopStart),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (state.calcDegMode) "DEG" else "RAD",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.calcSciOpen) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            )
                            MaterialSymbol(
                                name = if (state.calcSciOpen) "expand_less" else "expand_more",
                                size = 15.dp,
                                tint = if (state.calcSciOpen) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.align(Alignment.BottomEnd),
                        horizontalAlignment = Alignment.End,
                    ) {
                        if (state.calcFormula.isNotEmpty()) {
                            Text(
                                text = state.calcFormula,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = state.calcDisplay,
                            fontFamily = ColdStartFontManager.brandFamily,
                            fontSize = if (state.calcSciOpen) 40.sp else 48.sp,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = state.calcSciOpen) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    sciRows.forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { token ->
                                Surface(
                                    onClick = { state.calcPress(token) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = cs.tertiaryContainer.copy(alpha = 0.72f),
                                    modifier = Modifier.weight(1f).height(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(token, style = MaterialTheme.typography.labelLarge, color = cs.onTertiaryContainer)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(if (state.calcSciOpen) 7.dp else 10.dp)) {
                rows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { token ->
                            val isOp = token in setOf("÷", "×", "−", "+", "=")
                            val isAction = token == "AC" || token == "%" || token == "±"
                            val bg = when {
                                token == "=" -> cs.primary
                                isOp -> cs.secondaryContainer
                                isAction -> cs.tertiaryContainer
                                else -> cs.surfaceBright
                            }
                            val fg = when {
                                token == "=" -> cs.onPrimary
                                isOp -> cs.onSecondaryContainer
                                isAction -> cs.onTertiaryContainer
                                else -> cs.onSurface
                            }
                            Surface(
                                onClick = { state.calcPress(token) },
                                shape = CircleShape,
                                color = bg,
                                modifier = Modifier.weight(1f).height(if (state.calcSciOpen) 50.dp else 62.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(token, style = MaterialTheme.typography.headlineSmall, color = fg)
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
 * Ported AOSP DeskClock (Alarm / Clock / Timer / Stopwatch tabs + live ticking stopwatch/timer).
 */
@Composable
fun ClockApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme

    LaunchedEffect(state.stopwatchRunning) {
        while (state.stopwatchRunning) {
            delay(50)
            state.stopwatchMillis += 50L
        }
    }

    LaunchedEffect(state.timerRunning) {
        while (state.timerRunning && state.timerRemainingSec > 0) {
            delay(1000)
            state.timerRemainingSec = (state.timerRemainingSec - 1).coerceAtLeast(0)
            if (state.timerRemainingSec == 0) {
                state.timerRunning = false
                state.showSnackbar("Timer complete!")
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryTabRow(selectedTabIndex = state.clockTab, containerColor = Color.Transparent) {
                Tab(selected = state.clockTab == 0, onClick = { state.clockTab = 0 }, text = { Text("Alarm") })
                Tab(selected = state.clockTab == 1, onClick = { state.clockTab = 1 }, text = { Text("Clock") })
                Tab(selected = state.clockTab == 2, onClick = { state.clockTab = 2 }, text = { Text("Timer") })
                Tab(selected = state.clockTab == 3, onClick = { state.clockTab = 3 }, text = { Text("Stopwatch") })
            }

            when (state.clockTab) {
                0 -> Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.alarms.forEach { alarm ->
                        Surface(onClick = { state.toggleAlarm(alarm.id) }, shape = RoundedCornerShape(22.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(alarm.timeText, style = MaterialTheme.typography.headlineMedium, color = if (alarm.enabled) cs.onSurface else cs.onSurfaceVariant)
                                    Text(alarm.label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                Switch(checked = alarm.enabled, onCheckedChange = { state.toggleAlarm(alarm.id) })
                            }
                        }
                    }
                }

                1 -> Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(28.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("11:18", style = MaterialTheme.typography.displayLarge, color = cs.primary)
                            Text("Mon, Dec 14 · Local time", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                        }
                    }
                    listOf("Tokyo" to "13:18 · +2 hr", "London" to "04:18 · -7 hr", "New York" to "23:18 · Yesterday").forEach { (city, meta) ->
                        Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(city, style = MaterialTheme.typography.titleMedium)
                                    Text(meta, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                MaterialSymbol("public", size = 20.dp, tint = cs.primary)
                            }
                        }
                    }
                }

                2 -> Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    val m = state.timerRemainingSec / 60
                    val s = state.timerRemainingSec % 60
                    Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                        val frac = (state.timerRemainingSec.toFloat() / state.timerTotalSec.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(cs.secondaryContainer, -90f, 360f, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                            drawArc(cs.primary, -90f, 360f * frac, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                        }
                        Text("%02d:%02d".format(m, s), style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"), color = cs.onSurface)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = {
                            state.timerRunning = false
                            state.timerRemainingSec = state.timerTotalSec
                        }) { Text("Reset") }
                        Surface(
                            onClick = { state.timerRunning = !state.timerRunning },
                            shape = RoundedCornerShape(if (state.timerRunning) 18.dp else 32.dp),
                            color = cs.primaryContainer,
                            modifier = Modifier.size(width = 96.dp, height = 56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MaterialSymbol(if (state.timerRunning) "pause" else "play_arrow", filled = true, size = 28.dp, tint = cs.onPrimaryContainer)
                            }
                        }
                        OutlinedButton(onClick = {
                            state.timerTotalSec += 60
                            state.timerRemainingSec += 60
                        }) { Text("+1:00") }
                    }
                }

                else -> Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    val totalCs = (state.stopwatchMillis / 10L)
                    val csPart = totalCs % 100
                    val sec = (totalCs / 100) % 60
                    val min = totalCs / 6000
                    val formatted = "%02d:%02d.%02d".format(min, sec, csPart)
                    Surface(shape = CircleShape, color = cs.surfaceBright, modifier = Modifier.padding(top = 12.dp).size(190.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(formatted, style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"), color = cs.primary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.stopwatchLaps.forEachIndexed { idx, lap ->
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Lap ${state.stopwatchLaps.size - idx}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                Text(lap, style = MaterialTheme.typography.bodySmall.copy(fontFamily = ColdStartFontManager.monoFamily))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = {
                            state.stopwatchRunning = false
                            state.stopwatchMillis = 0L
                            state.stopwatchLaps.clear()
                        }) { Text("Reset") }
                        Surface(
                            onClick = { state.stopwatchRunning = !state.stopwatchRunning },
                            shape = RoundedCornerShape(if (state.stopwatchRunning) 18.dp else 32.dp),
                            color = cs.primaryContainer,
                            modifier = Modifier.size(width = 96.dp, height = 56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MaterialSymbol(if (state.stopwatchRunning) "pause" else "play_arrow", filled = true, size = 28.dp, tint = cs.onPrimaryContainer)
                            }
                        }
                        OutlinedButton(onClick = { if (state.stopwatchMillis > 0) state.stopwatchLaps.add(0, formatted) }) { Text("Lap") }
                    }
                }
            }
        }
    }
}

/**
 * Ported AOSP DocumentsUI (Files) browser with browsable GCam/Modules/DCIM folders.
 */
@Composable
fun FilesApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val folders = mapOf(
        "Downloads" to listOf("GCam_AGC_9.2.apk (148 MB)", "HUI_16_OTA_Proto.zip (1.8 GB)", "tower_sector_dump.csv (42 KB)"),
        "GCam Configs" to listOf("AGC_Pixel8Pro_Natural.xml", "BSG_MGC_9.2_Sharp.xml", "LMC8.4_Leica_Vibrant.xml", "Shamim_NightAstro.xml"),
        "HelloSU Modules" to listOf("carrier_tint_pro_v1.2.zip", "netmonster_bandlock_v2.0.zip", "status_root_pill_v1.0.zip"),
        "DCIM / Camera" to listOf("PXL_20261214_111801.jpg", "PXL_20261214_111644.dng", "PXL_20261213_220911_NIGHT.jpg"),
    )

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        val openFolder = state.filesFolder
        if (openFolder != null) {
            val items = folders[openFolder].orEmpty()
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { state.filesFolder = null }) { MaterialSymbol("arrow_back", size = 20.dp) }
                    Text(openFolder, style = MaterialTheme.typography.titleLarge)
                }
                items.forEach { fileName ->
                    Surface(
                        onClick = {
                            if (fileName.endsWith(".xml")) {
                                state.gcamConfigXml = fileName
                                state.showSnackbar("Selected GCam XML: $fileName")
                            } else {
                                state.showSnackbar("Opened $fileName")
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceBright,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MaterialSymbol(if (fileName.endsWith(".xml")) "code" else "description", size = 20.dp, tint = cs.primary)
                            Text(fileName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Files", style = MaterialTheme.typography.headlineSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Downloads", "GCam", "Modules").forEach { cat ->
                        val active = state.filesCategoryFilter == cat
                        Surface(
                            onClick = { state.filesCategoryFilter = cat },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) cs.primaryContainer else cs.surfaceBright,
                        ) {
                            Text(cat, style = MaterialTheme.typography.labelLarge, color = if (active) cs.onPrimaryContainer else cs.onSurface, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                        }
                    }
                }
                Surface(shape = RoundedCornerShape(22.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Internal storage · 74.2 GB free", style = MaterialTheme.typography.titleSmall)
                        Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(cs.secondaryContainer)) {
                            Box(modifier = Modifier.fillMaxWidth(0.42f).fillMaxHeight().background(cs.primary, CircleShape))
                        }
                        Text("/sdcard/HUI · HelloPhone K6", style = MaterialTheme.typography.bodySmall.copy(fontFamily = ColdStartFontManager.monoFamily), color = cs.onSurfaceVariant)
                    }
                }
                folders.entries.forEach { (name, items) ->
                    Surface(
                        onClick = { state.filesFolder = name },
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceBright,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(15.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MaterialSymbol("folder", filled = true, size = 22.dp, tint = cs.primary)
                                Column {
                                    Text(name, style = MaterialTheme.typography.titleSmall)
                                    Text("${items.size} items", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                            }
                            MaterialSymbol("chevron_right", size = 18.dp, tint = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotosApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val albums = listOf(
        "PXL_20261214_1118" to Pair(Color(0xFF1E3A8A), Color(0xFF38BDF8)),
        "PXL_NIGHT_SECTOR" to Pair(Color(0xFF0F172A), Color(0xFF818CF8)),
        "PXL_LEICA_LUT_03" to Pair(Color(0xFF7C2D12), Color(0xFFFB923C)),
        "PXL_PORTRAIT_HDR" to Pair(Color(0xFF065F46), Color(0xFF34D399)),
        "PXL_ASTRO_M31" to Pair(Color(0xFF1E1B4B), Color(0xFFA78BFA)),
        "PXL_DNG_RAW_06" to Pair(Color(0xFF312E81), Color(0xFF60A5FA)),
    )

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        val selectedIdx = state.photosSelectedIndex
        if (selectedIdx != null && selectedIdx in albums.indices) {
            val (name, pair) = albums[selectedIdx]
            Column(modifier = Modifier.fillMaxSize().background(Color.Black).padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { state.photosSelectedIndex = null }) {
                        MaterialSymbol("arrow_back", size = 22.dp, tint = Color.White)
                    }
                    Text(name, style = MaterialTheme.typography.labelLarge, color = Color.White)
                    IconButton(onClick = { state.openApp("camera") }) {
                        MaterialSymbol("photo_camera", size = 20.dp, tint = Color.White)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.verticalGradient(listOf(pair.first, pair.second))),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Text(
                        text = "${state.gcamConfigXml} · 50MP RAW+JPEG · ${state.gcamLut}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ColdStartFontManager.monoFamily),
                        color = Color.White,
                        modifier = Modifier.background(Color(0x88000000)).fillMaxWidth().padding(12.dp),
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Photos", style = MaterialTheme.typography.headlineSmall)
                    Text("${state.gcamShotsTaken} items", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
                Text("Today · HelloPhone K6 Camera", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                albums.chunked(2).forEachIndexed { rIdx, pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEachIndexed { cIdx, (label, grad) ->
                            val idx = rIdx * 2 + cIdx
                            Surface(
                                onClick = { state.photosSelectedIndex = idx },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.weight(1f).height(145.dp),
                            ) {
                                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(grad.first, grad.second)))) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                                    )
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
fun RecorderApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    LaunchedEffect(state.recordingActive) {
        while (state.recordingActive) {
            delay(1000)
            state.recordingSec++
        }
    }
    val mm = state.recordingSec / 60
    val ss = state.recordingSec % 60
    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recorder", style = MaterialTheme.typography.headlineSmall)
                Surface(shape = RoundedCornerShape(999.dp), color = if (state.recordingActive) cs.errorContainer else cs.secondaryContainer) {
                    Text(
                        if (state.recordingActive) "REC" else "48kHz PCM",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.recordingActive) cs.onErrorContainer else cs.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(shape = RoundedCornerShape(28.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth().height(210.dp)) {
                Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("%02d:%02d".format(mm, ss), style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"), color = cs.primary)
                    Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                        val bars = 28
                        val step = size.width / bars
                        for (i in 0 until bars) {
                            val amp = if (state.recordingActive) {
                                (0.25f + 0.7f * kotlin.math.abs(kotlin.math.sin((state.recordingSec * 1.4f + i * 0.55f).toDouble())).toFloat())
                            } else {
                                0.12f + (i % 5) * 0.08f
                            }
                            val bh = size.height * amp
                            drawLine(
                                color = if (state.recordingActive) Color(0xFFDC2626) else cs.primary,
                                start = Offset(i * step + step * 0.5f, (size.height - bh) / 2f),
                                end = Offset(i * step + step * 0.5f, (size.height + bh) / 2f),
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                    Text(
                        if (state.recordingActive) "Live waveform · Sector A ambient mic" else "Tower Check Audio Clip (Ready)",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { state.recordingActive = false; state.recordingSec = 0 }) {
                    Text("Reset")
                }
                Surface(
                    onClick = { state.recordingActive = !state.recordingActive },
                    shape = RoundedCornerShape(if (state.recordingActive) 20.dp else 999.dp),
                    color = if (state.recordingActive) cs.error else cs.primary,
                    modifier = Modifier.size(width = 96.dp, height = 60.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol(
                            name = if (state.recordingActive) "stop" else "mic",
                            filled = true,
                            size = 26.dp,
                            tint = if (state.recordingActive) cs.onError else cs.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotesApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    var newNote by remember { mutableStateOf("") }
    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Notes", style = MaterialTheme.typography.headlineSmall)
                Text("${state.notes.size} notes", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = newNote,
                    onValueChange = { newNote = it },
                    singleLine = true,
                    placeholder = { Text("Take a note...") },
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
                    onClick = {
                        if (newNote.isNotBlank()) {
                            state.notes.add(0, KeepNoteItem("n-${System.currentTimeMillis()}", "Quick Note", newNote.trim(), 0xFFE0E7FF))
                            newNote = ""
                        }
                    },
                    shape = CircleShape,
                    color = cs.primary,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) { MaterialSymbol("add", size = 20.dp, tint = cs.onPrimary) }
                }
            }
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.notes.forEach { note ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (state.darkTheme) cs.surfaceBright else Color(note.colorHex),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(note.title, style = MaterialTheme.typography.titleSmall, color = if (state.darkTheme) cs.onSurface else Color(0xFF1F2937))
                            Text(note.body, style = MaterialTheme.typography.bodySmall, color = if (state.darkTheme) cs.onSurfaceVariant else Color(0xFF374151))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom
    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(999.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MaterialSymbol(if (telecom.hasData) "lock" else "wifi_off", size = 17.dp, tint = if (telecom.hasData) cs.primary else cs.error)
                    Text(state.browserUrl, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }
            if (!telecom.hasData) {
                Surface(shape = RoundedCornerShape(24.dp), color = cs.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("You're offline", style = MaterialTheme.typography.titleMedium, color = cs.onErrorContainer)
                        Text("Check Wi-Fi or cellular signal in Quick Settings.", style = MaterialTheme.typography.bodySmall, color = cs.onErrorContainer)
                    }
                }
            } else {
                Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("HelloNet Telemetry Portal", style = MaterialTheme.typography.titleLarge, color = cs.primary)
                        Text("Connected via ${if (telecom.wifiConnected) telecom.wifiSsid else telecom.tech.displayLabel} · Latency ${telecom.tech.baseLatencyMs}ms", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
                listOf(
                    "https://hui.prototype.local/aosp-port" to "HUI Prototype Spec & AOSP Port Status",
                    "https://celsoazevedo.com/agc9.6" to "BigKaka AGC 9.6.19 Releases & Configs",
                    "https://cs.android.com/platform/superproject" to "AOSP SystemUI & Spa Reference",
                ).forEach { (url, label) ->
                    Surface(
                        onClick = { state.browserUrl = url },
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceBright,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                Text(url, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            MaterialSymbol("open_in_new", size = 18.dp, tint = cs.primary)
                        }
                    }
                }
            }
        }
    }
}
