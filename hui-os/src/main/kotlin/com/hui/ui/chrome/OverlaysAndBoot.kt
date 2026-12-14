package com.hui.ui.chrome

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.state.CallPhase
import com.hui.state.HuiOsState
import com.hui.state.RootPromptState
import com.hui.theme.ColdStartFontManager
import com.hui.theme.MaterialSymbol

@Composable
fun CallHeroOverlay(state: HuiOsState) {
    val call = state.activeCall ?: return
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = if (call.sos) cs.errorContainer else cs.surfaceContainerHighest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = when {
                        call.sos -> "EMERGENCY CALL · SOS"
                        call.phase == CallPhase.RINGING -> "Incoming ${state.telecom.tech.shortBadge} voice call"
                        else -> "Connected · ${state.telecom.carrier}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (call.sos) cs.onErrorContainer else cs.primary,
                )
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = cs.primaryContainer,
                    modifier = Modifier.size(96.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol(
                            name = if (call.sos) "sos" else "call",
                            filled = true,
                            size = 42.dp,
                            tint = cs.onPrimaryContainer,
                        )
                    }
                }
                Text(
                    text = call.callerName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (call.sos) cs.onErrorContainer else cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = call.number,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ColdStartFontManager.monoFamily),
                    color = cs.onSurfaceVariant,
                )
            }

            if (call.phase == CallPhase.ACTIVE) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Surface(
                        onClick = { state.activeCall = call.copy(muted = !call.muted) },
                        shape = CircleShape,
                        color = if (call.muted) cs.primary else cs.surfaceBright,
                        modifier = Modifier.size(62.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol(
                                name = if (call.muted) "mic_off" else "mic",
                                filled = call.muted,
                                size = 24.dp,
                                tint = if (call.muted) cs.onPrimary else cs.onSurface,
                            )
                        }
                    }
                    Surface(
                        onClick = { state.activeCall = call.copy(speaker = !call.speaker) },
                        shape = CircleShape,
                        color = if (call.speaker) cs.primary else cs.surfaceBright,
                        modifier = Modifier.size(62.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol(
                                name = "volume_up",
                                filled = call.speaker,
                                size = 24.dp,
                                tint = if (call.speaker) cs.onPrimary else cs.onSurface,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { state.endCall() },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.weight(1f).height(58.dp),
                ) {
                    MaterialSymbol("call_end", filled = true, size = 20.dp, tint = cs.onError)
                    Spacer(Modifier.width(8.dp))
                    Text(if (call.phase == CallPhase.RINGING) "Decline" else "End call")
                }
                if (call.phase == CallPhase.RINGING) {
                    Button(
                        onClick = { state.answerIncomingCall() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E8E3E), contentColor = Color.White),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.weight(1f).height(58.dp),
                    ) {
                        MaterialSymbol("call", filled = true, size = 20.dp, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Answer")
                    }
                }
            }
        }
    }
}

@Composable
fun RecentsOverlay(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer.copy(alpha = 0.96f)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Recents", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                TextButton(onClick = {
                    state.recentApps.clear()
                    state.recentsOpen = false
                }) { Text("Clear all") }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                state.recentApps.forEach { id ->
                    val app = state.appSpec(id) ?: return@forEach
                    Surface(
                        onClick = { state.openApp(app.id) },
                        shape = RoundedCornerShape(28.dp),
                        color = cs.surfaceBright,
                        modifier = Modifier
                            .width(196.dp)
                            .height(340.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(shape = CircleShape, color = cs.primaryContainer, modifier = Modifier.size(34.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        MaterialSymbol(app.iconName, filled = true, size = 18.dp, tint = cs.onPrimaryContainer)
                                    }
                                }
                                Text(app.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            }
                            Text(
                                text = "Tap to resume ${app.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            Text(
                                text = state.telecom.effectiveStatusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.primary,
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { state.recentsOpen = false },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("Close overview")
            }
        }
    }
}

@Composable
fun SuperuserModal(prompt: RootPromptState) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .padding(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cs.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(shape = CircleShape, color = cs.tertiaryContainer, modifier = Modifier.size(38.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol("admin_panel_settings", filled = true, size = 20.dp, tint = cs.onTertiaryContainer)
                        }
                    }
                    Column {
                        Text("Superuser request", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(prompt.appTitle, style = MaterialTheme.typography.bodySmall, color = cs.primary)
                    }
                }
                Text(
                    text = "Allow ${prompt.appTitle} to execute root action: ${prompt.reason}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = { prompt.onDecision(false, false) }) { Text("Deny") }
                OutlinedButton(onClick = { prompt.onDecision(true, false) }) { Text("Once") }
                Button(onClick = { prompt.onDecision(true, true) }) { Text("Always") }
            }
        }
    }
}
}

@Composable
fun PowerMenuOverlay(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cs.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Power menu", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PowerActionTile("Emergency", "sos", cs.errorContainer, cs.onErrorContainer, Modifier.weight(1f)) {
                        state.powerMenuOpen = false
                        state.placeCall("911")
                    }
                    PowerActionTile("Lock", "lock", cs.surfaceBright, cs.onSurface, Modifier.weight(1f)) {
                        state.hwPower()
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PowerActionTile("Power off", "power_settings_new", cs.surfaceBright, cs.onSurface, Modifier.weight(1f)) {
                        state.powerMenuOpen = false
                        state.screenAwake = false
                    }
                    PowerActionTile("Restart", "restart_alt", cs.surfaceBright, cs.onSurface, Modifier.weight(1f)) {
                        state.powerMenuOpen = false
                        state.goHome()
                        state.showSnackbar("Restarted HUI system shell")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PowerActionTile("Bootloader", "terminal", cs.secondaryContainer, cs.onSecondaryContainer, Modifier.weight(1f)) {
                        state.enterBootloader()
                    }
                    PowerActionTile("Recovery", "build", cs.tertiaryContainer, cs.onTertiaryContainer, Modifier.weight(1f)) {
                        state.enterRecovery()
                    }
                }
                OutlinedButton(
                    onClick = { state.powerMenuOpen = false },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.align(Alignment.End),
                ) { Text("Cancel") }
            }
        }
    }
}

@Composable
private fun PowerActionTile(
    label: String,
    icon: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = bg, modifier = modifier.height(72.dp)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            MaterialSymbol(icon, filled = true, size = 20.dp, tint = fg)
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = fg)
        }
    }
}

@Composable
fun BootloaderFastbootScreen(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val mono = ColdStartFontManager.monoFamily
    val items = listOf(
        "START",
        "Recovery mode",
        if (state.bootloaderUnlocked) "Lock bootloader" else "Unlock bootloader",
        "Power off",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C10))
            .padding(horizontal = 20.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MaterialSymbol("air", filled = true, size = 20.dp, tint = Color(0xFF7DD3FC))
                Text(
                    text = "Fastboot Mode · HUI Prototype",
                    fontFamily = mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF141821), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF283042), RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text("PRODUCT_NAME : hello_k6_proto", fontFamily = mono, fontSize = 11.sp, color = Color(0xFFD1D5DB))
                Text("BOOTLOADER   : hui-16.0-proto", fontFamily = mono, fontSize = 11.sp, color = Color(0xFFD1D5DB))
                Text(
                    text = "DEVICE STATE : ${if (state.bootloaderUnlocked) "unlocked" else "locked"}",
                    fontFamily = mono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.bootloaderUnlocked) Color(0xFFFBBF24) else Color(0xFF34D399),
                )
                Text(
                    text = "OEM UNLOCK   : ${if (state.oemUnlockAllowed) "allowed" else "disabled"}",
                    fontFamily = mono,
                    fontSize = 11.sp,
                    color = Color(0xFF9CA3AF),
                )
            }

            if (state.fastbootConfirmUnlock) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF3F1515), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFFF87171), RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (state.bootloaderUnlocked) "Re-lock bootloader?" else "Unlock bootloader?",
                        fontFamily = mono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFFFECACA),
                    )
                    Text(
                        text = "Disables Verified Boot integrity check and enables custom Recovery & HelloSU flashing.",
                        fontFamily = mono,
                        fontSize = 11.sp,
                        color = Color(0xFFFEE2E2),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { state.fastbootConfirmUnlock = false }) {
                            Text("Cancel", fontFamily = mono, fontSize = 11.sp, color = Color.White)
                        }
                        Button(
                            onClick = { state.executeBootMenuConfirm() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        ) {
                            Text("Confirm", fontFamily = mono, fontSize = 11.sp, color = Color.White)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items.forEachIndexed { idx, label ->
                        val selected = idx == state.fastbootIndex
                        Surface(
                            onClick = {
                                state.fastbootIndex = idx
                                state.executeBootMenuConfirm()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(0xFF1D4ED8) else Color(0xFF141821),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = (if (selected) "> " else "  ") + label,
                                fontFamily = mono,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Vol+/Vol- to highlight · Power button or tap item to select",
            fontFamily = mono,
            fontSize = 10.sp,
            color = cs.outline,
        )
    }
}

@Composable
fun RecoveryScreen(state: HuiOsState) {
    val mono = ColdStartFontManager.monoFamily
    val items = listOf(
        "Install HelloSU_v2.1_systemless.zip",
        "Wipe /cache & ART shader cache",
        "Toggle Module Safe Mode (${if (state.rootSafeMode) "ON" else "OFF"})",
        "Reboot system now",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0F14))
            .padding(horizontal = 20.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MaterialSymbol("terminal", size = 18.dp, tint = Color(0xFF60A5FA))
                Text("HelloUI Recovery · Prototype", fontFamily = mono, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEachIndexed { idx, label ->
                    val selected = idx == state.recoveryIndex
                    Surface(
                        onClick = {
                            state.recoveryIndex = idx
                            state.executeBootMenuConfirm()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) Color(0xFF0E7490) else Color(0xFF131922),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = (if (selected) "> " else "  ") + label,
                            fontFamily = mono,
                            fontSize = 11.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF06090D), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF1F2937), RoundedCornerShape(10.dp))
                    .padding(12.dp),
            ) {
                Text(
                    text = state.recoveryOutput,
                    fontFamily = mono,
                    fontSize = 11.sp,
                    color = Color(0xFF86EFAC),
                )
            }
        }
        Text("Tap option or use Vol+/Vol- + Power", fontFamily = mono, fontSize = 10.sp, color = Color(0xFF6B7280))
    }
}
